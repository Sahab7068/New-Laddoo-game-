package com.example.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.OnPaidEventListener
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback
import java.util.UUID

/**
 * Handles Rewarded Interstitial (Rewards 1) with strict opt-in flow and
 * duplicate-proof reward token verification.
 */
class RewardedInterstitialAdController(
    private val appContext: Context,
    private val buildAdRequest: () -> AdRequest,
    private val onStatusChange: (AdLoadState, String?) -> Unit,
    private val onEvent: (String, String) -> Unit,
    private val onImpression: () -> Unit,
    private val onClick: () -> Unit,
    private val onPaidEvent: (Long, String) -> Unit,
    private val onFullScreenState: (Boolean) -> Unit
) {
    private var rewardedAd: RewardedInterstitialAd? = null
    private var isLoading = false

    fun isReady(): Boolean = rewardedAd != null

    fun load(canRequestAds: Boolean, isOnline: Boolean) {
        if (isLoading || rewardedAd != null) return
        if (!canRequestAds) {
            onStatusChange(AdLoadState.SKIPPED_CONSENT, "Consent required before loading Rewarded Interstitial")
            return
        }
        if (!isOnline) {
            onStatusChange(AdLoadState.SKIPPED_OFFLINE, "Offline — Rewarded Interstitial preload skipped")
            return
        }

        isLoading = true
        onStatusChange(AdLoadState.LOADING, null)
        onEvent("onAdLoading", "Requesting ${AdConfig.PLACEMENT_REWARDED_INTERSTITIAL} (${AdConfig.rewardedInterstitialAdUnitId})")

        RewardedInterstitialAd.load(
            appContext,
            AdConfig.rewardedInterstitialAdUnitId,
            buildAdRequest(),
            object : RewardedInterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedInterstitialAd) {
                    isLoading = false
                    rewardedAd = ad
                    onStatusChange(AdLoadState.LOADED, null)
                    onEvent("onAdLoaded", "${AdConfig.PLACEMENT_REWARDED_INTERSTITIAL} ready")
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    isLoading = false
                    rewardedAd = null
                    val err = "${loadAdError.code}: ${loadAdError.message}"
                    onStatusChange(AdLoadState.FAILED, err)
                    onEvent("onAdFailedToLoad", err)
                }
            }
        )
    }

    /**
     * Shows the Rewarded Interstitial strictly after explicit user opt-in.
     * Grants reward ONLY inside OnUserEarnedRewardListener using a unique single-use token.
     */
    fun show(
        activity: Activity,
        offer: RewardOffer,
        verifyToken: (String) -> Boolean,
        onRewardEarned: (RewardOffer) -> Unit,
        onClosed: (rewardGranted: Boolean, error: String?) -> Unit
    ) {
        val ad = rewardedAd
        if (ad == null) {
            onClosed(false, "Reward video is currently unavailable. Please try again later.")
            return
        }

        val showToken = "${offer.id}_${UUID.randomUUID()}"
        var earned = false

        ad.onPaidEventListener = OnPaidEventListener { adValue ->
            onPaidEvent(adValue.valueMicros, adValue.currencyCode)
            onEvent("onPaidEvent", "${adValue.valueMicros} micros ${adValue.currencyCode} (p=${adValue.precisionType})")
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                onFullScreenState(true)
                onStatusChange(AdLoadState.SHOWING, null)
                onEvent("onAdFullScreenContentOpened", AdConfig.PLACEMENT_REWARDED_INTERSTITIAL)
            }

            override fun onAdImpression() {
                onImpression()
                onEvent("onAdImpression", AdConfig.PLACEMENT_REWARDED_INTERSTITIAL)
            }

            override fun onAdClicked() {
                onClick()
                onEvent("onAdClicked", AdConfig.PLACEMENT_REWARDED_INTERSTITIAL)
            }

            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                onFullScreenState(false)
                onStatusChange(AdLoadState.IDLE, null)
                onEvent("onAdFullScreenContentClosed", "earned=$earned")
                onClosed(earned, null)
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                rewardedAd = null
                onFullScreenState(false)
                val err = "${adError.code}: ${adError.message}"
                onStatusChange(AdLoadState.FAILED, err)
                onEvent("onAdFullScreenContentFailed", err)
                onClosed(false, "Ad could not be shown right now. No penalty applied.")
            }
        }

        ad.show(activity) { rewardItem ->
            // Verify token so duplicate SDK callbacks cannot grant double rewards
            if (verifyToken(showToken)) {
                earned = true
                onEvent(
                    "onUserEarnedReward",
                    "${rewardItem.amount} ${rewardItem.type} verified -> ${offer.title}"
                )
                onRewardEarned(offer)
            } else {
                onEvent("duplicateRewardBlocked", "Ignored duplicate reward callback for $showToken")
            }
        }
    }

    fun clear() {
        rewardedAd = null
        isLoading = false
        onStatusChange(AdLoadState.IDLE, null)
    }
}
