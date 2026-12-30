package com.example.ads

enum class AdFormat(val displayName: String, val placementName: String) {
    INTERSTITIAL("Interstitial", AdConfig.PLACEMENT_INTERSTITIAL),
    REWARDED_INTERSTITIAL("Rewarded Interstitial", AdConfig.PLACEMENT_REWARDED_INTERSTITIAL),
    APP_OPEN("App Open", AdConfig.PLACEMENT_APP_OPEN)
}

enum class AdLoadState(val label: String) {
    IDLE("Idle"),
    LOADING("Loading…"),
    LOADED("Ready"),
    SHOWING("Showing"),
    EXPIRED("Expired"),
    FAILED("Failed"),
    SKIPPED_OFFLINE("Offline — Skipped"),
    SKIPPED_CONSENT("Waiting for Consent")
}

enum class ConsentState(val label: String) {
    UNKNOWN("Not Checked"),
    OBTAINED("Consent Ready"),
    NOT_REQUIRED("Not Required"),
    REQUIRED_PENDING("Form Pending"),
    UNAVAILABLE("Unavailable / Offline")
}

enum class AudienceMode(
    val label: String,
    val subtitle: String,
    val maxAdContentRatingLabel: String
) {
    GENERAL(
        label = "General Audience (13+)",
        subtitle = "Standard G/PG-rated ads with UMP privacy controls.",
        maxAdContentRatingLabel = "PG"
    ),
    TEENS(
        label = "Teens (13–17)",
        subtitle = "Under age of consent flag enabled with PG max rating.",
        maxAdContentRatingLabel = "PG"
    ),
    FAMILIES_MIXED(
        label = "Families / Child-Directed",
        subtitle = "Strict G-rated non-personalized Families compliant ads.",
        maxAdContentRatingLabel = "G"
    )
}

enum class AdPlacement(val label: String) {
    COLD_START("App Launch (Cold Start)"),
    APP_RESUME("App Resume (Background)"),
    LEVEL_COMPLETE("Post-Level Transition"),
    RETURN_TO_LEVELS("Return to Level Select"),
    SESSION_END("Completed Gameplay Session"),
    BONUS_CHALLENGE_OPT_IN("Bonus Challenge Opt-In"),
    POST_LEVEL_REWARD("Post-Level Optional Reward"),
    FREE_BOOSTER_OPT_IN("Free Hammer Booster Opt-In")
}

data class FrequencyConfig(
    val levelsPerInterstitial: Int = 3,
    val interstitialCooldownMs: Long = 90_000L,      // 90 seconds
    val maxInterstitialsPerSession: Int = 6,
    val appOpenCooldownMs: Long = 240_000L,          // 4 minutes
    val appOpenMinBackgroundMs: Long = 30_000L,      // 30 seconds in background
    val maxAppOpenPerSession: Int = 4,
    val appOpenAfterInterstitialBufferMs: Long = 60_000L, // 60s gap after interstitial
    val blockAdsBeforeFirstLevelCompleted: Boolean = true
)

data class RewardOffer(
    val id: String,
    val placement: AdPlacement,
    val title: String,
    val description: String,
    val bonusCoins: Int,
    val bonusHammers: Int,
    val bonusEventPoints: Int = 0
)

data class AdEventLog(
    val timestampMs: Long,
    val format: AdFormat?,
    val event: String,
    val detail: String
)

data class AdFormatStatus(
    val format: AdFormat,
    val activeAdUnitId: String,
    val productionAdUnitId: String,
    val loadState: AdLoadState = AdLoadState.IDLE,
    val lastError: String? = null,
    val loadedAtMs: Long = 0L,
    val impressionsThisSession: Int = 0,
    val clicksThisSession: Int = 0,
    val rewardsGrantedThisSession: Int = 0,
    val paidEventsThisSession: Int = 0,
    val lastPaidValueMicros: Long = 0L,
    val lastPaidCurrency: String = "USD"
)

data class FrequencySnapshot(
    val completedLevelsTotal: Int = 0,
    val levelsSinceLastInterstitial: Int = 0,
    val interstitialsShownSession: Int = 0,
    val interstitialCooldownRemainingSec: Int = 0,
    val appOpenShownSession: Int = 0,
    val appOpenCooldownRemainingSec: Int = 0,
    val rewardedVerifiedCount: Int = 0,
    val duplicateRewardsBlocked: Int = 0,
    val activeGameplayLock: Boolean = false,
    val showingFullScreenAd: Boolean = false,
    val firstLevelProtected: Boolean = true
)

data class AdSystemSnapshot(
    val appId: String = AdConfig.ADMOB_APP_ID,
    val isTestMode: Boolean = AdConfig.isTestMode,
    val sdkInitialized: Boolean = false,
    val initializationNote: String = "Pending initialization",
    val isOnline: Boolean = true,
    val offlineSimulationEnabled: Boolean = false,
    val consentState: ConsentState = ConsentState.UNKNOWN,
    val canRequestAds: Boolean = false,
    val privacyOptionsRequired: Boolean = false,
    val audienceMode: AudienceMode = AudienceMode.GENERAL,
    val interstitialStatus: AdFormatStatus = AdFormatStatus(
        format = AdFormat.INTERSTITIAL,
        activeAdUnitId = AdConfig.interstitialAdUnitId,
        productionAdUnitId = AdConfig.PROD_INTERSTITIAL_ID
    ),
    val rewardedStatus: AdFormatStatus = AdFormatStatus(
        format = AdFormat.REWARDED_INTERSTITIAL,
        activeAdUnitId = AdConfig.rewardedInterstitialAdUnitId,
        productionAdUnitId = AdConfig.PROD_REWARDED_INTERSTITIAL_ID
    ),
    val appOpenStatus: AdFormatStatus = AdFormatStatus(
        format = AdFormat.APP_OPEN,
        activeAdUnitId = AdConfig.appOpenAdUnitId,
        productionAdUnitId = AdConfig.PROD_APP_OPEN_ID
    ),
    val frequency: FrequencySnapshot = FrequencySnapshot(),
    val eventLogs: List<AdEventLog> = emptyList()
)
