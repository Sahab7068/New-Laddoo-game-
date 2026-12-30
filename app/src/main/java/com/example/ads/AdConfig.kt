package com.example.ads

import com.example.BuildConfig

/**
 * Centralized Google AdMob credential configuration for Laddoo Blast.
 *
 * Production IDs match the exact credentials supplied for Laddoo Blast.
 * In DEBUG builds, Google's official Android test ad unit IDs are used automatically
 * to protect the production AdMob account from invalid traffic during development/QA.
 */
object AdConfig {
    // Official Laddoo Blast AdMob App ID (also configured in AndroidManifest.xml)
    const val ADMOB_APP_ID = "ca-app-pub-4223271609836011~9826160062"

    // Exact Production Ad Unit IDs (do NOT modify, truncate, replace, or mix)
    const val PROD_INTERSTITIAL_ID = "ca-app-pub-4223271609836011/3069180022"        // Interstitial 1
    const val PROD_REWARDED_INTERSTITIAL_ID = "ca-app-pub-4223271609836011/7773665617" // Rewards 1
    const val PROD_APP_OPEN_ID = "ca-app-pub-4223271609836011/7363648255"            // Candy

    // Official Google Mobile Ads SDK Android Test Ad Unit IDs
    const val TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
    const val TEST_REWARDED_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/5354046379"
    const val TEST_APP_OPEN_ID = "ca-app-pub-3940256099942544/9257395921"

    // Active ad unit IDs resolved by build type (test IDs in debug, production IDs in release)
    val isTestMode: Boolean
        get() = BuildConfig.DEBUG

    val interstitialAdUnitId: String
        get() = if (isTestMode) TEST_INTERSTITIAL_ID else PROD_INTERSTITIAL_ID

    val rewardedInterstitialAdUnitId: String
        get() = if (isTestMode) TEST_REWARDED_INTERSTITIAL_ID else PROD_REWARDED_INTERSTITIAL_ID

    val appOpenAdUnitId: String
        get() = if (isTestMode) TEST_APP_OPEN_ID else PROD_APP_OPEN_ID

    // Placement Names
    const val PLACEMENT_INTERSTITIAL = "Interstitial 1"
    const val PLACEMENT_REWARDED_INTERSTITIAL = "Rewards 1"
    const val PLACEMENT_APP_OPEN = "Candy"

    // App Open ads expire 4 hours after load per Google Mobile Ads documentation
    const val APP_OPEN_EXPIRY_MS = 4L * 60L * 60L * 1000L

    // Cold-start splash guard so player is never trapped waiting for an ad
    const val COLD_START_WAIT_MS = 2_400L

    // Public legal URL placeholder (also shown verbatim inside the in-app Privacy Policy view)
    const val PRIVACY_POLICY_URL = "https://laddooblast.example.com/privacy-policy"
}
