package com.example

import com.example.ads.AdConfig
import com.example.ads.AdFrequencyController
import com.example.ads.AdPlacement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdFrequencyControllerTest {

    @Test
    fun `exact production AdMob credentials are preserved`() {
        assertEquals("ca-app-pub-4223271609836011~9826160062", AdConfig.ADMOB_APP_ID)
        assertEquals("ca-app-pub-4223271609836011/3069180022", AdConfig.PROD_INTERSTITIAL_ID)
        assertEquals("ca-app-pub-4223271609836011/7773665617", AdConfig.PROD_REWARDED_INTERSTITIAL_ID)
        assertEquals("ca-app-pub-4223271609836011/7363648255", AdConfig.PROD_APP_OPEN_ID)
    }

    @Test
    fun `first level is protected from forced interstitial and cold start app open`() {
        var now = 1_000_000L
        val controller = AdFrequencyController(clock = { now })

        assertFalse(controller.canShowInterstitial(AdPlacement.LEVEL_COMPLETE).allowed)
        assertFalse(controller.canShowAppOpen(isColdStart = true).allowed)

        // Complete 3 levels to become eligible for interstitial
        controller.onLevelCompleted()
        assertFalse(controller.canShowInterstitial(AdPlacement.LEVEL_COMPLETE).allowed)
        controller.onLevelCompleted()
        assertFalse(controller.canShowInterstitial(AdPlacement.LEVEL_COMPLETE).allowed)
        controller.onLevelCompleted()
        assertTrue(controller.canShowInterstitial(AdPlacement.LEVEL_COMPLETE).allowed)
    }

    @Test
    fun `interstitial enforces cooldown and blocks active gameplay or overlap`() {
        var now = 1_000_000L
        val controller = AdFrequencyController(clock = { now })
        repeat(3) { controller.onLevelCompleted() }

        controller.setActiveGameplay(true)
        assertFalse(controller.canShowInterstitial(AdPlacement.LEVEL_COMPLETE).allowed)
        controller.setActiveGameplay(false)

        controller.setShowingFullScreenAd(true)
        assertFalse(controller.canShowInterstitial(AdPlacement.LEVEL_COMPLETE).allowed)
        controller.setShowingFullScreenAd(false)

        assertTrue(controller.canShowInterstitial(AdPlacement.LEVEL_COMPLETE).allowed)
        controller.recordInterstitialShown()

        // Even after 3 more levels, cooldown blocks until 90 seconds pass
        repeat(3) { controller.onLevelCompleted() }
        now += 30_000L
        assertFalse(controller.canShowInterstitial(AdPlacement.RETURN_TO_LEVELS).allowed)

        now += 65_000L
        assertTrue(controller.canShowInterstitial(AdPlacement.RETURN_TO_LEVELS).allowed)
    }

    @Test
    fun `app open respects interstitial buffer background duration and cooldown`() {
        var now = 1_000_000L
        val controller = AdFrequencyController(clock = { now })
        repeat(3) { controller.onLevelCompleted() }
        controller.recordInterstitialShown()

        // Immediately after interstitial -> blocked
        controller.onAppBackgrounded()
        now += 40_000L
        assertFalse(controller.canShowAppOpen(isColdStart = false).allowed)

        // Past 60s buffer and >= 30s background -> allowed
        now += 30_000L
        assertTrue(controller.canShowAppOpen(isColdStart = false).allowed)
        controller.recordAppOpenShown(isColdStart = false)

        // App Open cooldown (240s) enforced
        controller.onAppBackgrounded()
        now += 60_000L
        assertFalse(controller.canShowAppOpen(isColdStart = false).allowed)

        now += 200_000L
        assertTrue(controller.canShowAppOpen(isColdStart = false).allowed)
    }

    @Test
    fun `rewarded interstitial requires opt in and prevents duplicate reward grants`() {
        val controller = AdFrequencyController()
        assertFalse(controller.canShowRewardedInterstitial(userExplicitlyOptedIn = false).allowed)
        assertTrue(controller.canShowRewardedInterstitial(userExplicitlyOptedIn = true).allowed)

        val token = "bonus_123"
        assertTrue(controller.verifyAndClaimRewardToken(token))
        assertFalse(controller.verifyAndClaimRewardToken(token))
        assertEquals(1, controller.snapshot().rewardedVerifiedCount)
        assertEquals(1, controller.snapshot().duplicateRewardsBlocked)
    }
}
