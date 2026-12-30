package com.example.ads

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import com.google.ads.mediation.admob.AdMobAdapter
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Centralized AdMob orchestration manager for Laddoo Blast.
 *
 * Coordinates:
 * - Google UMP Consent flow before requesting ads
 * - Official Google Mobile Ads SDK initialization + RequestConfiguration (Families / age rating)
 * - Interstitial (Interstitial 1), Rewarded Interstitial (Rewards 1), and App Open (Candy) controllers
 * - AdFrequencyController for cooldowns, caps, active gameplay locks, and reward deduplication
 * - Offline / failure resilience so gameplay is never dependent on ads
 * - Live telemetry state for the in-app AdMob Integration Report
 */
class AdManager(private val appContext: Context) {

    val frequencyController = AdFrequencyController()
    private val consentManager = ConsentManager(appContext)
    private val isSdkInitializing = AtomicBoolean(false)
    private var currentActivityRef: WeakReference<Activity>? = null
    private var onPersistFrequency: ((Int, Long, Long, Int) -> Unit)? = null

    private val _state = MutableStateFlow(AdSystemSnapshot())
    val state: StateFlow<AdSystemSnapshot> = _state.asStateFlow()

    private val interstitialController = InterstitialAdController(
        appContext = appContext,
        buildAdRequest = ::buildAdRequest,
        onStatusChange = { loadState, error ->
            _state.update {
                it.copy(
                    interstitialStatus = it.interstitialStatus.copy(
                        loadState = loadState,
                        lastError = error
                    )
                )
            }
        },
        onEvent = { event, detail -> logEvent(AdFormat.INTERSTITIAL, event, detail) },
        onImpression = {
            _state.update {
                it.copy(
                    interstitialStatus = it.interstitialStatus.copy(
                        impressionsThisSession = it.interstitialStatus.impressionsThisSession + 1
                    )
                )
            }
        },
        onClick = {
            _state.update {
                it.copy(
                    interstitialStatus = it.interstitialStatus.copy(
                        clicksThisSession = it.interstitialStatus.clicksThisSession + 1
                    )
                )
            }
        },
        onPaidEvent = { micros, currency ->
            _state.update {
                it.copy(
                    interstitialStatus = it.interstitialStatus.copy(
                        paidEventsThisSession = it.interstitialStatus.paidEventsThisSession + 1,
                        lastPaidValueMicros = micros,
                        lastPaidCurrency = currency
                    )
                )
            }
        },
        onFullScreenState = ::updateFullScreenAdState
    )

    private val rewardedController = RewardedInterstitialAdController(
        appContext = appContext,
        buildAdRequest = ::buildAdRequest,
        onStatusChange = { loadState, error ->
            _state.update {
                it.copy(
                    rewardedStatus = it.rewardedStatus.copy(
                        loadState = loadState,
                        lastError = error
                    )
                )
            }
        },
        onEvent = { event, detail -> logEvent(AdFormat.REWARDED_INTERSTITIAL, event, detail) },
        onImpression = {
            _state.update {
                it.copy(
                    rewardedStatus = it.rewardedStatus.copy(
                        impressionsThisSession = it.rewardedStatus.impressionsThisSession + 1
                    )
                )
            }
        },
        onClick = {
            _state.update {
                it.copy(
                    rewardedStatus = it.rewardedStatus.copy(
                        clicksThisSession = it.rewardedStatus.clicksThisSession + 1
                    )
                )
            }
        },
        onPaidEvent = { micros, currency ->
            _state.update {
                it.copy(
                    rewardedStatus = it.rewardedStatus.copy(
                        paidEventsThisSession = it.rewardedStatus.paidEventsThisSession + 1,
                        lastPaidValueMicros = micros,
                        lastPaidCurrency = currency
                    )
                )
            }
        },
        onFullScreenState = ::updateFullScreenAdState
    )

    private val appOpenController = AppOpenAdController(
        appContext = appContext,
        buildAdRequest = ::buildAdRequest,
        onStatusChange = { loadState, error, loadedAt ->
            _state.update {
                it.copy(
                    appOpenStatus = it.appOpenStatus.copy(
                        loadState = loadState,
                        lastError = error,
                        loadedAtMs = loadedAt
                    )
                )
            }
        },
        onEvent = { event, detail -> logEvent(AdFormat.APP_OPEN, event, detail) },
        onImpression = {
            _state.update {
                it.copy(
                    appOpenStatus = it.appOpenStatus.copy(
                        impressionsThisSession = it.appOpenStatus.impressionsThisSession + 1
                    )
                )
            }
        },
        onClick = {
            _state.update {
                it.copy(
                    appOpenStatus = it.appOpenStatus.copy(
                        clicksThisSession = it.appOpenStatus.clicksThisSession + 1
                    )
                )
            }
        },
        onPaidEvent = { micros, currency ->
            _state.update {
                it.copy(
                    appOpenStatus = it.appOpenStatus.copy(
                        paidEventsThisSession = it.appOpenStatus.paidEventsThisSession + 1,
                        lastPaidValueMicros = micros,
                        lastPaidCurrency = currency
                    )
                )
            }
        },
        onFullScreenState = ::updateFullScreenAdState
    )

    fun setPersistenceCallback(callback: (totalCompleted: Int, lastInterstitialAt: Long, lastAppOpenAt: Long, completedAtLastInterstitial: Int) -> Unit) {
        onPersistFrequency = callback
    }

    fun restoreFrequency(
        totalCompletedLevels: Int,
        lastInterstitialAtMs: Long,
        lastAppOpenAtMs: Long,
        completedAtLastInterstitial: Int
    ) {
        frequencyController.restorePersisted(
            totalCompletedLevels,
            lastInterstitialAtMs,
            lastAppOpenAtMs,
            completedAtLastInterstitial
        )
        refreshFrequencySnapshot()
    }

    fun attachActivity(activity: Activity) {
        currentActivityRef = WeakReference(activity)
    }

    fun detachActivity(activity: Activity) {
        if (currentActivityRef?.get() === activity) {
            currentActivityRef = null
        }
    }

    fun setActiveGameplay(active: Boolean) {
        frequencyController.setActiveGameplay(active)
        refreshFrequencySnapshot()
    }

    fun onAppBackgrounded() {
        frequencyController.onAppBackgrounded()
        logEvent(AdFormat.APP_OPEN, "lifecycleBackground", "Recorded background timestamp")
    }

    fun onAppForegrounded(onDone: () -> Unit = {}) {
        val activity = currentActivityRef?.get() ?: run {
            onDone()
            return
        }
        maybeShowAppOpen(activity = activity, isColdStart = false, onDone = onDone)
    }

    fun setAudienceMode(mode: AudienceMode) {
        _state.update { it.copy(audienceMode = mode) }
        applyRequestConfiguration(mode)
        logEvent(null, "audienceUpdated", "Mode=${mode.label}, maxRating=${mode.maxAdContentRatingLabel}")
        // Reload ads cleanly when audience policy changes
        interstitialController.clear()
        rewardedController.clear()
        appOpenController.clear()
        if (_state.value.sdkInitialized && _state.value.canRequestAds) {
            preloadAll()
        }
    }

    fun setOfflineSimulation(enabled: Boolean) {
        _state.update { it.copy(offlineSimulationEnabled = enabled, isOnline = checkOnline(enabled)) }
        logEvent(null, "offlineSimulation", if (enabled) "QA Offline Mode ENABLED" else "QA Offline Mode DISABLED")
        if (enabled) {
            interstitialController.clear()
            rewardedController.clear()
            appOpenController.clear()
        } else {
            preloadAll()
        }
    }

    /**
     * Entry point called from MainActivity onCreate. Never blocks gameplay.
     */
    fun startConsentAndInitialize(
        activity: Activity,
        audienceMode: AudienceMode,
        onColdStartComplete: () -> Unit = {}
    ) {
        attachActivity(activity)
        val online = checkOnline(_state.value.offlineSimulationEnabled)
        _state.update { it.copy(audienceMode = audienceMode, isOnline = online) }

        val isUnderAge = audienceMode != AudienceMode.GENERAL
        applyRequestConfiguration(audienceMode)

        logEvent(null, "consentStart", "Requesting UMP consent (online=$online, underAge=$isUnderAge)")

        consentManager.gatherConsent(
            activity = activity,
            isUnderAgeOfConsent = isUnderAge,
            isOnline = online
        ) { consentState, canRequest, privacyRequired, detail ->
            _state.update {
                it.copy(
                    consentState = consentState,
                    canRequestAds = canRequest,
                    privacyOptionsRequired = privacyRequired
                )
            }
            logEvent(null, "consentResult", detail)
            if (canRequest) {
                initializeMobileAdsIfNeeded {
                    preloadAll()
                    maybeShowAppOpen(activity, isColdStart = true, onDone = onColdStartComplete)
                }
            } else {
                // Still initialize gracefully if offline/unavailable? No, wait for consent before ad requests.
                _state.update {
                    it.copy(
                        initializationNote = if (online) "Waiting for user consent" else "Offline — gameplay ready"
                    )
                }
                onColdStartComplete()
            }
        }
    }

    fun openPrivacyOptionsForm(activity: Activity, onMessage: (String) -> Unit) {
        if (!consentManager.isPrivacyOptionsRequired()) {
            onMessage("Privacy options form is not required in your current region, or device is offline.")
            return
        }
        consentManager.showPrivacyOptionsForm(activity) { status, canRequest, detail ->
            _state.update {
                it.copy(
                    consentState = status,
                    canRequestAds = canRequest,
                    privacyOptionsRequired = consentManager.isPrivacyOptionsRequired()
                )
            }
            logEvent(null, "privacyFormUpdated", detail)
            if (canRequest) {
                initializeMobileAdsIfNeeded { preloadAll() }
            }
            onMessage(detail)
        }
    }

    private fun initializeMobileAdsIfNeeded(onReady: () -> Unit) {
        if (_state.value.sdkInitialized) {
            onReady()
            return
        }
        if (!isSdkInitializing.compareAndSet(false, true)) {
            onReady()
            return
        }
        val online = checkOnline(_state.value.offlineSimulationEnabled)
        _state.update { it.copy(isOnline = online) }
        if (!online) {
            isSdkInitializing.set(false)
            _state.update { it.copy(initializationNote = "Offline — MobileAds init deferred") }
            logEvent(null, "sdkInitDeferred", "No internet connection; game continues normally")
            onReady()
            return
        }

        try {
            applyRequestConfiguration(_state.value.audienceMode)
            MobileAds.initialize(appContext) { initStatus ->
                isSdkInitializing.set(false)
                val adapters = initStatus.adapterStatusMap.keys.size
                _state.update {
                    it.copy(
                        sdkInitialized = true,
                        initializationNote = "Initialized ($adapters adapter(s), ${if (AdConfig.isTestMode) "TEST units" else "PROD units"})"
                    )
                }
                logEvent(null, "sdkInitialized", "AdMob SDK ready (${AdConfig.ADMOB_APP_ID})")
                onReady()
            }
        } catch (t: Throwable) {
            isSdkInitializing.set(false)
            _state.update {
                it.copy(
                    sdkInitialized = false,
                    initializationNote = "Init failed gracefully: ${t.message}"
                )
            }
            logEvent(null, "sdkInitFailed", t.message ?: "Unknown error")
            onReady()
        }
    }

    private fun applyRequestConfiguration(mode: AudienceMode) {
        val builder = RequestConfiguration.Builder()
        when (mode) {
            AudienceMode.GENERAL -> {
                builder.setTagForChildDirectedTreatment(RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_FALSE)
                builder.setTagForUnderAgeOfConsent(RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_FALSE)
                builder.setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_PG)
            }
            AudienceMode.TEENS -> {
                builder.setTagForChildDirectedTreatment(RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_FALSE)
                builder.setTagForUnderAgeOfConsent(RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_TRUE)
                builder.setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_PG)
            }
            AudienceMode.FAMILIES_MIXED -> {
                builder.setTagForChildDirectedTreatment(RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_TRUE)
                builder.setTagForUnderAgeOfConsent(RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_TRUE)
                builder.setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G)
            }
        }
        try {
            MobileAds.setRequestConfiguration(builder.build())
        } catch (_: Throwable) {
            // Safe fallback if invoked in JVM/Robolectric environment
        }
    }

    private fun buildAdRequest(): AdRequest {
        val builder = AdRequest.Builder()
        if (_state.value.audienceMode == AudienceMode.FAMILIES_MIXED) {
            val extras = Bundle().apply { putString("npa", "1") }
            builder.addNetworkExtrasBundle(AdMobAdapter::class.java, extras)
        }
        return builder.build()
    }

    fun preloadAll() {
        val snap = _state.value
        val online = checkOnline(snap.offlineSimulationEnabled)
        _state.update { it.copy(isOnline = online) }
        val canRequest = snap.canRequestAds && snap.sdkInitialized
        interstitialController.load(canRequest, online)
        rewardedController.load(canRequest, online)
        appOpenController.load(canRequest, online)
    }

    fun recordLevelCompleted() {
        frequencyController.onLevelCompleted()
        persistFrequency()
        refreshFrequencySnapshot()
    }

    fun maybeShowInterstitial(
        placement: AdPlacement,
        onComplete: (shown: Boolean, reason: String) -> Unit
    ) {
        val activity = currentActivityRef?.get()
        if (activity == null) {
            onComplete(false, "No active window")
            return
        }
        val online = checkOnline(_state.value.offlineSimulationEnabled)
        _state.update { it.copy(isOnline = online) }
        if (!online) {
            logEvent(AdFormat.INTERSTITIAL, "showSkipped", "Offline mode — gameplay continues")
            onComplete(false, "Offline")
            return
        }
        val gate = frequencyController.canShowInterstitial(placement)
        if (!gate.allowed) {
            logEvent(AdFormat.INTERSTITIAL, "frequencyCapped", gate.reason)
            refreshFrequencySnapshot()
            onComplete(false, gate.reason)
            return
        }
        if (!interstitialController.isReady()) {
            logEvent(AdFormat.INTERSTITIAL, "notReady", "Preloading for next transition")
            interstitialController.load(_state.value.canRequestAds && _state.value.sdkInitialized, online)
            onComplete(false, "Ad not ready yet")
            return
        }
        interstitialController.show(
            activity = activity,
            onShown = {
                frequencyController.recordInterstitialShown()
                persistFrequency()
                refreshFrequencySnapshot()
            },
            onFinished = { shown ->
                preloadAll()
                refreshFrequencySnapshot()
                onComplete(shown, if (shown) "Shown" else "Failed to show")
            }
        )
    }

    fun isRewardedAdReady(): Boolean {
        val online = checkOnline(_state.value.offlineSimulationEnabled)
        return online && rewardedController.isReady()
    }

    fun showRewardedInterstitial(
        offer: RewardOffer,
        userExplicitlyOptedIn: Boolean,
        onRewardEarned: (RewardOffer) -> Unit,
        onClosed: (rewardGranted: Boolean, notice: String?) -> Unit
    ) {
        val gate = frequencyController.canShowRewardedInterstitial(userExplicitlyOptedIn)
        if (!gate.allowed) {
            logEvent(AdFormat.REWARDED_INTERSTITIAL, "blocked", gate.reason)
            onClosed(false, gate.reason)
            return
        }
        val online = checkOnline(_state.value.offlineSimulationEnabled)
        _state.update { it.copy(isOnline = online) }
        if (!online) {
            logEvent(AdFormat.REWARDED_INTERSTITIAL, "offlineSkipped", "No internet — no penalty applied")
            onClosed(false, "You're offline. Reward ads require an internet connection — keep playing with no penalty!")
            return
        }
        val activity = currentActivityRef?.get() ?: run {
            onClosed(false, "Unable to present ad right now.")
            return
        }
        if (!rewardedController.isReady()) {
            rewardedController.load(_state.value.canRequestAds && _state.value.sdkInitialized, online)
            logEvent(AdFormat.REWARDED_INTERSTITIAL, "notReady", "Loading Rewards 1 in background")
            onClosed(false, "Reward ad is loading — please try again in a moment.")
            return
        }
        rewardedController.show(
            activity = activity,
            offer = offer,
            verifyToken = { token -> frequencyController.verifyAndClaimRewardToken(token) },
            onRewardEarned = { earnedOffer ->
                _state.update {
                    it.copy(
                        rewardedStatus = it.rewardedStatus.copy(
                            rewardsGrantedThisSession = it.rewardedStatus.rewardsGrantedThisSession + 1
                        )
                    )
                }
                refreshFrequencySnapshot()
                onRewardEarned(earnedOffer)
            },
            onClosed = { granted, err ->
                rewardedController.load(_state.value.canRequestAds && _state.value.sdkInitialized, checkOnline(_state.value.offlineSimulationEnabled))
                refreshFrequencySnapshot()
                onClosed(granted, err)
            }
        )
    }

    fun maybeShowAppOpen(
        activity: Activity,
        isColdStart: Boolean,
        onDone: () -> Unit = {}
    ) {
        val online = checkOnline(_state.value.offlineSimulationEnabled)
        _state.update { it.copy(isOnline = online) }
        if (!online || !_state.value.canRequestAds || !_state.value.sdkInitialized) {
            onDone()
            return
        }
        val gate = frequencyController.canShowAppOpen(isColdStart)
        if (!gate.allowed) {
            logEvent(AdFormat.APP_OPEN, "frequencyCapped", gate.reason)
            refreshFrequencySnapshot()
            onDone()
            return
        }
        if (!appOpenController.isAvailableAndFresh()) {
            appOpenController.load(_state.value.canRequestAds, online)
            onDone()
            return
        }
        appOpenController.show(
            activity = activity,
            onShown = {
                frequencyController.recordAppOpenShown(isColdStart)
                persistFrequency()
                refreshFrequencySnapshot()
            },
            onFinished = {
                appOpenController.load(_state.value.canRequestAds, checkOnline(_state.value.offlineSimulationEnabled))
                refreshFrequencySnapshot()
                onDone()
            }
        )
    }

    fun refreshSnapshot() {
        _state.update { it.copy(isOnline = checkOnline(it.offlineSimulationEnabled)) }
        refreshFrequencySnapshot()
    }

    private fun refreshFrequencySnapshot() {
        _state.update { it.copy(frequency = frequencyController.snapshot()) }
    }

    private fun updateFullScreenAdState(showing: Boolean) {
        frequencyController.setShowingFullScreenAd(showing)
        refreshFrequencySnapshot()
    }

    private fun persistFrequency() {
        onPersistFrequency?.invoke(
            frequencyController.getCompletedLevelsTotal(),
            frequencyController.getLastInterstitialShownAtMs(),
            frequencyController.getLastAppOpenShownAtMs(),
            frequencyController.getCompletedLevelsAtLastInterstitial()
        )
    }

    private fun logEvent(format: AdFormat?, event: String, detail: String) {
        val entry = AdEventLog(
            timestampMs = System.currentTimeMillis(),
            format = format,
            event = event,
            detail = detail
        )
        _state.update { current ->
            val updated = (listOf(entry) + current.eventLogs).take(35)
            current.copy(eventLogs = updated)
        }
    }

    private fun checkOnline(simulatedOffline: Boolean): Boolean {
        if (simulatedOffline) return false
        return try {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } catch (_: Throwable) {
            false
        }
    }
}
