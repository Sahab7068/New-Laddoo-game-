package com.example.ads

import kotlin.math.ceil
import kotlin.math.max

/**
 * Pure, deterministic frequency capping and ad-safety controller.
 *
 * Guarantees:
 * - No forced ad before the first playable level is completed.
 * - No overlapping full-screen ads.
 * - No ads during active puzzle interactions or level completion animations.
 * - Interstitial: max 1 per N completed levels (default 3), subject to cooldown & session cap.
 * - App Open: max 1 per eligible session/resume window, min background duration & interstitial gap.
 * - Rewarded Interstitial: opt-in only, with idempotent grant token protection against duplicates.
 */
class AdFrequencyController(
    val config: FrequencyConfig = FrequencyConfig(),
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    private var completedLevelsTotal = 0
    private var completedLevelsAtLastInterstitial = 0
    private var lastInterstitialShownAtMs = 0L
    private var lastAppOpenShownAtMs = 0L
    private var appWentBackgroundAtMs = 0L
    private var interstitialsShownSession = 0
    private var appOpenShownSession = 0
    private var rewardedVerifiedCount = 0
    private var duplicateRewardsBlocked = 0

    private var isInActiveGameplay = false
    private var isShowingFullScreenAd = false
    private var hasShownColdStartAppOpen = false

    private val grantedRewardTokens = mutableSetOf<String>()

    fun restorePersisted(
        totalCompletedLevels: Int,
        lastInterstitialAtMs: Long,
        lastAppOpenAtMs: Long,
        completedAtLastInterstitial: Int
    ) {
        completedLevelsTotal = totalCompletedLevels
        lastInterstitialShownAtMs = lastInterstitialAtMs
        lastAppOpenShownAtMs = lastAppOpenAtMs
        completedLevelsAtLastInterstitial = completedAtLastInterstitial
    }

    fun setActiveGameplay(active: Boolean) {
        isInActiveGameplay = active
    }

    fun isInActiveGameplay(): Boolean = isInActiveGameplay

    fun setShowingFullScreenAd(showing: Boolean) {
        isShowingFullScreenAd = showing
    }

    fun isShowingFullScreenAd(): Boolean = isShowingFullScreenAd

    fun onAppBackgrounded() {
        appWentBackgroundAtMs = clock()
    }

    fun onLevelCompleted(): Int {
        completedLevelsTotal += 1
        return completedLevelsTotal
    }

    fun getLastInterstitialShownAtMs(): Long = lastInterstitialShownAtMs
    fun getLastAppOpenShownAtMs(): Long = lastAppOpenShownAtMs
    fun getCompletedLevelsAtLastInterstitial(): Int = completedLevelsAtLastInterstitial
    fun getCompletedLevelsTotal(): Int = completedLevelsTotal

    data class GateResult(val allowed: Boolean, val reason: String)

    fun canShowInterstitial(placement: AdPlacement): GateResult {
        if (isShowingFullScreenAd) {
            return GateResult(false, "Blocked: another full-screen ad is active")
        }
        if (isInActiveGameplay) {
            return GateResult(false, "Blocked: player is in active gameplay")
        }
        if (config.blockAdsBeforeFirstLevelCompleted && completedLevelsTotal < 1) {
            return GateResult(false, "Blocked: first playable level is protected")
        }
        if (interstitialsShownSession >= config.maxInterstitialsPerSession) {
            return GateResult(false, "Blocked: session interstitial cap reached (${config.maxInterstitialsPerSession})")
        }
        val levelsSince = completedLevelsTotal - completedLevelsAtLastInterstitial
        if (levelsSince < config.levelsPerInterstitial) {
            return GateResult(
                false,
                "Capped: $levelsSince/${config.levelsPerInterstitial} levels since last interstitial"
            )
        }
        val now = clock()
        if (lastInterstitialShownAtMs > 0L) {
            val elapsed = now - lastInterstitialShownAtMs
            if (elapsed < config.interstitialCooldownMs) {
                val remain = ceil((config.interstitialCooldownMs - elapsed) / 1000.0).toInt()
                return GateResult(false, "Cooldown: ${remain}s remaining for interstitial")
            }
        }
        return GateResult(true, "Eligible for ${placement.label}")
    }

    fun recordInterstitialShown() {
        lastInterstitialShownAtMs = clock()
        interstitialsShownSession += 1
        completedLevelsAtLastInterstitial = completedLevelsTotal
    }

    fun canShowAppOpen(isColdStart: Boolean): GateResult {
        if (isShowingFullScreenAd) {
            return GateResult(false, "Blocked: another full-screen ad is active")
        }
        if (isInActiveGameplay) {
            return GateResult(false, "Blocked: never show App Open over active gameplay")
        }
        if (appOpenShownSession >= config.maxAppOpenPerSession) {
            return GateResult(false, "Blocked: App Open session cap reached (${config.maxAppOpenPerSession})")
        }
        if (isColdStart && hasShownColdStartAppOpen) {
            return GateResult(false, "Blocked: cold-start App Open already shown")
        }
        if (isColdStart && completedLevelsTotal < 1 && config.blockAdsBeforeFirstLevelCompleted) {
            return GateResult(false, "Blocked: no forced ad before player experiences Level 1")
        }
        val now = clock()
        if (lastInterstitialShownAtMs > 0L &&
            now - lastInterstitialShownAtMs < config.appOpenAfterInterstitialBufferMs
        ) {
            return GateResult(false, "Blocked: too soon after an interstitial")
        }
        if (lastAppOpenShownAtMs > 0L) {
            val elapsed = now - lastAppOpenShownAtMs
            if (elapsed < config.appOpenCooldownMs) {
                val remain = ceil((config.appOpenCooldownMs - elapsed) / 1000.0).toInt()
                return GateResult(false, "Cooldown: ${remain}s remaining for App Open")
            }
        }
        if (!isColdStart) {
            if (appWentBackgroundAtMs == 0L) {
                return GateResult(false, "Blocked: no background period recorded")
            }
            val backgroundDuration = now - appWentBackgroundAtMs
            if (backgroundDuration < config.appOpenMinBackgroundMs) {
                return GateResult(false, "Blocked: background period too short (${backgroundDuration / 1000}s)")
            }
        }
        return GateResult(true, if (isColdStart) "Eligible cold-start App Open" else "Eligible resume App Open")
    }

    fun recordAppOpenShown(isColdStart: Boolean) {
        lastAppOpenShownAtMs = clock()
        appOpenShownSession += 1
        if (isColdStart) {
            hasShownColdStartAppOpen = true
        }
        appWentBackgroundAtMs = 0L
    }

    fun canShowRewardedInterstitial(userExplicitlyOptedIn: Boolean): GateResult {
        if (!userExplicitlyOptedIn) {
            return GateResult(false, "Blocked: rewarded interstitial requires explicit opt-in")
        }
        if (isShowingFullScreenAd) {
            return GateResult(false, "Blocked: another full-screen ad is active")
        }
        return GateResult(true, "Eligible: player opted in to reward")
    }

    /**
     * Prevents duplicate reward grants for the same rewarded ad show token.
     * Returns true ONLY the first time a verified reward token is redeemed.
     */
    fun verifyAndClaimRewardToken(token: String): Boolean {
        if (token.isBlank()) return false
        return if (grantedRewardTokens.add(token)) {
            rewardedVerifiedCount += 1
            true
        } else {
            duplicateRewardsBlocked += 1
            false
        }
    }

    fun snapshot(): FrequencySnapshot {
        val now = clock()
        val interstitialRemain = if (lastInterstitialShownAtMs == 0L) 0 else {
            max(0, ceil((config.interstitialCooldownMs - (now - lastInterstitialShownAtMs)) / 1000.0).toInt())
        }
        val appOpenRemain = if (lastAppOpenShownAtMs == 0L) 0 else {
            max(0, ceil((config.appOpenCooldownMs - (now - lastAppOpenShownAtMs)) / 1000.0).toInt())
        }
        return FrequencySnapshot(
            completedLevelsTotal = completedLevelsTotal,
            levelsSinceLastInterstitial = max(0, completedLevelsTotal - completedLevelsAtLastInterstitial),
            interstitialsShownSession = interstitialsShownSession,
            interstitialCooldownRemainingSec = interstitialRemain,
            appOpenShownSession = appOpenShownSession,
            appOpenCooldownRemainingSec = appOpenRemain,
            rewardedVerifiedCount = rewardedVerifiedCount,
            duplicateRewardsBlocked = duplicateRewardsBlocked,
            activeGameplayLock = isInActiveGameplay,
            showingFullScreenAd = isShowingFullScreenAd,
            firstLevelProtected = config.blockAdsBeforeFirstLevelCompleted && completedLevelsTotal < 1
        )
    }
}
