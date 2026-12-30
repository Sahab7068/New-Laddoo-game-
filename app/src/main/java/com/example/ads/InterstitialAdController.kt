package com.example.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.OnPaidEventListener
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

/**
 * Handles loading, caching, lifecycle callbacks, paid events, and reloading for Interstitial 1.
 */
class InterstitialAdController(
    private val appContext: Context,
    private val buildAdRequest: () -> AdRequest,
    private val onStatusChange: (AdLoadState, String?) -> Unit,
    private val onEvent: (String, String) -> Unit,
    private val onImpression: () -> Unit,
    private val onClick: () -> Unit,
    private val onPaidEvent: (Long, String) -> Unit,
    private val onFullScreenState: (Boolean) -> Unit
) {
    private var interstitialAd: InterstitialAd? = null
    private var isLoading = false

    fun isReady(): Boolean = interstitialAd != null

    fun load(canRequestAds: Boolean, isOnline: Boolean) {
        if (isLoading || interstitialAd != null) return
        if (!canRequestAds) {
            onStatusChange(AdLoadState.SKIPPED_CONSENT, "Consent required before loading Interstitial")
            return
        }
        if (!isOnline) {
            onStatusChange(AdLoadState.SKIPPED_OFFLINE, "Offline — Interstitial preload skipped")
            return
        }

        isLoading = true
        onStatusChange(AdLoadState.LOADING, null)
        onEvent("onAdLoading", "Requesting ${AdConfig.PLACEMENT_INTERSTITIAL} (${AdConfig.interstitialAdUnitId})")

        InterstitialAd.load(
            appContext,
            AdConfig.interstitialAdUnitId,
            buildAdRequest(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    isLoading = false
                    interstitialAd = ad
                    attachCallbacks(ad)
                    onStatusChange(AdLoadState.LOADED, null)
                    onEvent("onAdLoaded", "${AdConfig.PLACEMENT_INTERSTITIAL} ready")
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    isLoading = false
                    interstitialAd = null
                    val err = "${loadAdError.code}: ${loadAdError.message}"
                    onStatusChange(AdLoadState.FAILED, err)
                    onEvent("onAdFailedToLoad", err)
                }
            }
        )
    }

    private fun attachCallbacks(ad: InterstitialAd) {
        ad.onPaidEventListener = OnPaidEventListener { adValue ->
            onPaidEvent(adValue.valueMicros, adValue.currencyCode)
            onEvent("onPaidEvent", "${adValue.valueMicros} micros ${adValue.currencyCode} (p=${adValue.precisionType})")
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                onFullScreenState(true)
                onStatusChange(AdLoadState.SHOWING, null)
                onEvent("onAdFullScreenContentOpened", AdConfig.PLACEMENT_INTERSTITIAL)
            }

            override fun onAdImpression() {
                onImpression()
                onEvent("onAdImpression", AdConfig.PLACEMENT_INTERSTITIAL)
            }

            override fun onAdClicked() {
                onClick()
                onEvent("onAdClicked", AdConfig.PLACEMENT_INTERSTITIAL)
            }

            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                onFullScreenState(false)
                onStatusChange(AdLoadState.IDLE, null)
                onEvent("onAdFullScreenContentClosed", AdConfig.PLACEMENT_INTERSTITIAL)
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                interstitialAd = null
                onFullScreenState(false)
                val err = "${adError.code}: ${adError.message}"
                onStatusChange(AdLoadState.FAILED, err)
                onEvent("onAdFullScreenContentFailed", err)
            }
        }
    }

    fun show(activity: Activity, onShown: () -> Unit, onFinished: (wasShown: Boolean) -> Unit) {
        val ad = interstitialAd
        if (ad == null) {
            onFinished(false)
            return
        }
        val prevCallback = ad.fullScreenContentCallback
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                prevCallback?.onAdShowedFullScreenContent()
                onShown()
            }

            override fun onAdImpression() {
                prevCallback?.onAdImpression()
            }

            override fun onAdClicked() {
                prevCallback?.onAdClicked()
            }

            override fun onAdDismissedFullScreenContent() {
                prevCallback?.onAdDismissedFullScreenContent()
                onFinished(true)
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                prevCallback?.onAdFailedToShowFullScreenContent(adError)
                onFinished(false)
            }
        }
        ad.show(activity)
    }

    fun clear() {
        interstitialAd = null
        isLoading = false
        onStatusChange(AdLoadState.IDLE, null)
    }
}
