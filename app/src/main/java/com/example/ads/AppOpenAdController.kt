package com.example.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.OnPaidEventListener
import com.google.android.gms.ads.appopen.AppOpenAd

/**
 * Handles App Open (Candy) ads including the official 4-hour expiration check,
 * full-screen lifecycle callbacks, paid events, and automatic reload.
 */
class AppOpenAdController(
    private val appContext: Context,
    private val buildAdRequest: () -> AdRequest,
    private val onStatusChange: (AdLoadState, String?, Long) -> Unit,
    private val onEvent: (String, String) -> Unit,
    private val onImpression: () -> Unit,
    private val onClick: () -> Unit,
    private val onPaidEvent: (Long, String) -> Unit,
    private val onFullScreenState: (Boolean) -> Unit
) {
    private var appOpenAd: AppOpenAd? = null
    private var isLoading = false
    private var loadedAtMs = 0L

    fun isAvailableAndFresh(nowMs: Long = System.currentTimeMillis()): Boolean {
        val ad = appOpenAd ?: return false
        val expired = (nowMs - loadedAtMs) >= AdConfig.APP_OPEN_EXPIRY_MS
        if (expired) {
            appOpenAd = null
            loadedAtMs = 0L
            onStatusChange(AdLoadState.EXPIRED, "App Open ad expired (>4h)", 0L)
            onEvent("onAdExpired", AdConfig.PLACEMENT_APP_OPEN)
            return false
        }
        return ad != null
    }

    fun load(canRequestAds: Boolean, isOnline: Boolean) {
        if (isLoading || isAvailableAndFresh()) return
        if (!canRequestAds) {
            onStatusChange(AdLoadState.SKIPPED_CONSENT, "Consent required before loading App Open", 0L)
            return
        }
        if (!isOnline) {
            onStatusChange(AdLoadState.SKIPPED_OFFLINE, "Offline — App Open preload skipped", 0L)
            return
        }

        isLoading = true
        onStatusChange(AdLoadState.LOADING, null, 0L)
        onEvent("onAdLoading", "Requesting ${AdConfig.PLACEMENT_APP_OPEN} (${AdConfig.appOpenAdUnitId})")

        AppOpenAd.load(
            appContext,
            AdConfig.appOpenAdUnitId,
            buildAdRequest(),
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    isLoading = false
                    appOpenAd = ad
                    loadedAtMs = System.currentTimeMillis()
                    onStatusChange(AdLoadState.LOADED, null, loadedAtMs)
                    onEvent("onAdLoaded", "${AdConfig.PLACEMENT_APP_OPEN} ready")
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    isLoading = false
                    appOpenAd = null
                    loadedAtMs = 0L
                    val err = "${loadAdError.code}: ${loadAdError.message}"
                    onStatusChange(AdLoadState.FAILED, err, 0L)
                    onEvent("onAdFailedToLoad", err)
                }
            }
        )
    }

    fun show(activity: Activity, onShown: () -> Unit, onFinished: (Boolean) -> Unit) {
        if (!isAvailableAndFresh()) {
            onFinished(false)
            return
        }
        val ad = appOpenAd ?: run {
            onFinished(false)
            return
        }

        ad.onPaidEventListener = OnPaidEventListener { adValue ->
            onPaidEvent(adValue.valueMicros, adValue.currencyCode)
            onEvent("onPaidEvent", "${adValue.valueMicros} micros ${adValue.currencyCode} (p=${adValue.precisionType})")
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                onFullScreenState(true)
                onStatusChange(AdLoadState.SHOWING, null, loadedAtMs)
                onEvent("onAdFullScreenContentOpened", AdConfig.PLACEMENT_APP_OPEN)
                onShown()
            }

            override fun onAdImpression() {
                onImpression()
                onEvent("onAdImpression", AdConfig.PLACEMENT_APP_OPEN)
            }

            override fun onAdClicked() {
                onClick()
                onEvent("onAdClicked", AdConfig.PLACEMENT_APP_OPEN)
            }

            override fun onAdDismissedFullScreenContent() {
                appOpenAd = null
                loadedAtMs = 0L
                onFullScreenState(false)
                onStatusChange(AdLoadState.IDLE, null, 0L)
                onEvent("onAdFullScreenContentClosed", AdConfig.PLACEMENT_APP_OPEN)
                onFinished(true)
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                appOpenAd = null
                loadedAtMs = 0L
                onFullScreenState(false)
                val err = "${adError.code}: ${adError.message}"
                onStatusChange(AdLoadState.FAILED, err, 0L)
                onEvent("onAdFullScreenContentFailed", err)
                onFinished(false)
            }
        }

        ad.show(activity)
    }

    fun clear() {
        appOpenAd = null
        loadedAtMs = 0L
        isLoading = false
        onStatusChange(AdLoadState.IDLE, null, 0L)
    }
}
