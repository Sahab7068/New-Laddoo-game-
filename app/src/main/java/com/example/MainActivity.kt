package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ads.AdPlacement
import com.example.ads.RewardOffer
import com.example.audio.MusicTrack
import com.example.audio.SoundEvent
import com.example.data.SavedProgress
import com.example.game.GamePhase
import com.example.game.GameViewModel
import com.example.game.LevelCatalog
import com.example.game.LevelDefinition
import com.example.ui.components.AnimatedRewardChestDialog
import com.example.ui.components.RewardedOptInDialog
import com.example.ui.screens.AdMobReportScreen
import com.example.ui.screens.GameplayScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LevelSelectScreen
import com.example.ui.screens.SettingsPrivacyScreen
import com.example.ui.theme.LaddooBlastTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class AppScreen {
    HOME,
    LEVELS,
    GAMEPLAY,
    SETTINGS,
    ADMOB_REPORT
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as LaddooBlastApp

        app.appScope.launch {
            val saved = app.progressStore.progress.first()
            app.adManager.startConsentAndInitialize(
                activity = this@MainActivity,
                audienceMode = saved.audienceMode
            )
        }

        setContent {
            LaddooBlastTheme {
                LaddooBlastRoot(
                    activity = this,
                    app = app
                )
            }
        }
    }
}

@Composable
private fun LaddooBlastRoot(
    activity: ComponentActivity,
    app: LaddooBlastApp,
    gameViewModel: GameViewModel = viewModel()
) {
    val progress by app.progressStore.progress.collectAsStateWithLifecycle(initialValue = SavedProgress())
    val adSnapshot by app.adManager.state.collectAsStateWithLifecycle()
    val gameState by gameViewModel.uiState.collectAsStateWithLifecycle()
    val currentMusic by app.audioManager.currentTrack.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentScreen by remember { mutableStateOf(AppScreen.HOME) }
    var pendingRewardOffer by remember { mutableStateOf<RewardOffer?>(null) }
    var pendingBonusLaunchAfterReward by remember { mutableStateOf(false) }
    var showDailyChestDialog by remember { mutableStateOf(false) }

    val todayEpochDay = remember { System.currentTimeMillis() / 86_400_000L }
    val dailyRewardAvailable = progress.lastDailyRewardDay < todayEpochDay

    // Wire GameViewModel to centralized GameAudioManager, DataStore & AdMob frequency counter
    LaunchedEffect(Unit) {
        gameViewModel.bindDependencies(
            audio = app.audioManager,
            onLevelWon = { level, stars, coins ->
                scope.launch {
                    app.progressStore.recordLevelWin(
                        levelNumber = level.number,
                        stars = stars,
                        coinsEarned = coins,
                        isBonusChallenge = level.isBonusChallenge
                    )
                    app.adManager.recordLevelCompleted()
                }
            },
            onConsumeHammer = {
                app.progressStore.consumeHammer()
            }
        )
    }

    // Strict active gameplay lock for AdMob
    LaunchedEffect(currentScreen, gameState.phase) {
        val isActivePuzzle = currentScreen == AppScreen.GAMEPLAY && gameState.phase == GamePhase.PLAYING
        app.adManager.setActiveGameplay(isActivePuzzle)
    }

    // Automatic dynamic Background Music routing for all 6 tracks!
    LaunchedEffect(currentScreen, gameState.phase, gameState.level.number, gameState.level.isBonusChallenge) {
        val desiredTrack = when (currentScreen) {
            AppScreen.HOME, AppScreen.LEVELS, AppScreen.SETTINGS, AppScreen.ADMOB_REPORT -> MusicTrack.MAIN_MENU
            AppScreen.GAMEPLAY -> when (gameState.phase) {
                GamePhase.WON -> MusicTrack.VICTORY
                GamePhase.OUT_OF_MOVES -> MusicTrack.GAME_OVER
                else -> when {
                    gameState.level.isBonusChallenge -> MusicTrack.SPECIAL_EVENTS
                    gameState.level.number >= 11 -> MusicTrack.DIFFICULT_LEVELS
                    else -> MusicTrack.NORMAL_GAMEPLAY
                }
            }
        }
        app.audioManager.playMusic(desiredTrack)
    }

    fun tapFeedback() {
        app.audioManager.play(SoundEvent.BUTTON_TAP)
        app.audioManager.haptics.buttonTap()
    }

    fun openLevel(level: LevelDefinition) {
        tapFeedback()
        gameViewModel.startLevel(level)
        currentScreen = AppScreen.GAMEPLAY
    }

    fun navigateAfterLevelTransition(
        placement: AdPlacement,
        targetAction: () -> Unit
    ) {
        app.adManager.maybeShowInterstitial(placement) { _, _ ->
            targetAction()
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding() * 0f)
        ) {
            when (currentScreen) {
                AppScreen.HOME -> HomeScreen(
                    progress = progress,
                    adSnapshot = adSnapshot,
                    dailyRewardAvailable = dailyRewardAvailable,
                    onPlayNext = {
                        openLevel(LevelCatalog.byNumber(progress.highestUnlockedLevel))
                    },
                    onOpenLevels = {
                        tapFeedback()
                        currentScreen = AppScreen.LEVELS
                    },
                    onOpenDailyChest = {
                        if (dailyRewardAvailable) {
                            app.audioManager.play(SoundEvent.REWARD_CHEST)
                            app.audioManager.haptics.largeCombo()
                            showDailyChestDialog = true
                        }
                    },
                    onOpenBonusChallenge = {
                        tapFeedback()
                        pendingBonusLaunchAfterReward = true
                        pendingRewardOffer = RewardOffer(
                            id = "bonus_challenge_${System.currentTimeMillis()}",
                            placement = AdPlacement.BONUS_CHALLENGE_OPT_IN,
                            title = "Golden Bonus Thali",
                            description = "Optional Rewarded Interstitial ad. Watch to unlock a Hammer booster and enter the high-reward Bonus Thali challenge!",
                            bonusCoins = 0,
                            bonusHammers = 1,
                            bonusEventPoints = 50
                        )
                    },
                    onOpenSettings = {
                        tapFeedback()
                        currentScreen = AppScreen.SETTINGS
                    },
                    onOpenAdMobReport = {
                        tapFeedback()
                        app.adManager.refreshSnapshot()
                        currentScreen = AppScreen.ADMOB_REPORT
                    }
                )

                AppScreen.LEVELS -> LevelSelectScreen(
                    progress = progress,
                    onSelectLevel = { level -> openLevel(level) },
                    onBack = {
                        tapFeedback()
                        currentScreen = AppScreen.HOME
                    }
                )

                AppScreen.GAMEPLAY -> GameplayScreen(
                    state = gameState,
                    progress = progress,
                    onCellTap = gameViewModel::onCellTapped,
                    onSwipe = gameViewModel::onSwipe,
                    onTogglePause = gameViewModel::togglePause,
                    onToggleHammer = {
                        val toggled = gameViewModel.toggleHammerMode(progress.hammers)
                        if (!toggled && progress.hammers <= 0) {
                            scope.launch {
                                snackbarHostState.showSnackbar("No hammers left! Tap +1 (Ad) for an optional free booster.")
                            }
                        }
                    },
                    onToggleSoundQuick = {
                        val updated = progress.toAudioSettings().copy(soundEnabled = !progress.soundEnabled)
                        app.audioManager.applySettings(updated)
                        scope.launch { app.progressStore.saveAudioSettings(updated) }
                    },
                    onToggleMusicQuick = {
                        val updated = progress.toAudioSettings().copy(musicEnabled = !progress.musicEnabled)
                        app.audioManager.applySettings(updated)
                        scope.launch { app.progressStore.saveAudioSettings(updated) }
                    },
                    onToggleHapticsQuick = {
                        val updated = progress.toAudioSettings().copy(hapticsEnabled = !progress.hapticsEnabled)
                        app.audioManager.applySettings(updated)
                        if (updated.hapticsEnabled) app.audioManager.haptics.buttonTap()
                        scope.launch { app.progressStore.saveAudioSettings(updated) }
                    },
                    onRequestFreeHammerAd = {
                        tapFeedback()
                        pendingBonusLaunchAfterReward = false
                        pendingRewardOffer = RewardOffer(
                            id = "hammer_${System.currentTimeMillis()}",
                            placement = AdPlacement.FREE_BOOSTER_OPT_IN,
                            title = "Free Hammer Booster",
                            description = "Optional Rewarded Interstitial ad. Complete the short video to collect +1 Hammer booster.",
                            bonusCoins = 0,
                            bonusHammers = 1
                        )
                    },
                    onRequestPostLevelRewardAd = {
                        app.audioManager.play(SoundEvent.REWARD_CHEST)
                        pendingBonusLaunchAfterReward = false
                        pendingRewardOffer = RewardOffer(
                            id = "post_level_${gameState.level.number}_${System.currentTimeMillis()}",
                            placement = AdPlacement.POST_LEVEL_REWARD,
                            title = "Victory Reward Chest",
                            description = "Optional Rewarded Interstitial ad. Open the chest to claim bonus coins and a Hammer booster!",
                            bonusCoins = 150,
                            bonusHammers = 1,
                            bonusEventPoints = 25
                        )
                    },
                    onNextLevel = {
                        val nextNum = (gameState.level.number + 1).coerceAtMost(LevelCatalog.levels.size)
                        navigateAfterLevelTransition(AdPlacement.LEVEL_COMPLETE) {
                            openLevel(LevelCatalog.byNumber(nextNum))
                        }
                    },
                    onRetryLevel = {
                        openLevel(gameState.level)
                    },
                    onReturnToLevels = {
                        tapFeedback()
                        if (gameState.phase == GamePhase.WON) {
                            navigateAfterLevelTransition(AdPlacement.RETURN_TO_LEVELS) {
                                currentScreen = AppScreen.LEVELS
                            }
                        } else {
                            currentScreen = AppScreen.LEVELS
                        }
                    },
                    onReturnHome = {
                        tapFeedback()
                        currentScreen = AppScreen.HOME
                    }
                )

                AppScreen.SETTINGS -> SettingsPrivacyScreen(
                    progress = progress,
                    adSnapshot = adSnapshot,
                    currentMusicName = currentMusic?.displayName ?: "Courtyard Welcome",
                    onUpdateAudioSettings = { updated ->
                        app.audioManager.applySettings(updated)
                        scope.launch { app.progressStore.saveAudioSettings(updated) }
                    },
                    onSelectAudienceMode = { mode ->
                        tapFeedback()
                        app.adManager.setAudienceMode(mode)
                        scope.launch { app.progressStore.setAudienceMode(mode) }
                    },
                    onOpenPrivacyOptions = {
                        tapFeedback()
                        app.adManager.openPrivacyOptionsForm(activity) { message ->
                            scope.launch { snackbarHostState.showSnackbar(message) }
                        }
                    },
                    onOpenAdMobReport = {
                        tapFeedback()
                        app.adManager.refreshSnapshot()
                        currentScreen = AppScreen.ADMOB_REPORT
                    },
                    onAuditionSound = { event, comboTier ->
                        app.audioManager.play(event, comboTier = comboTier, cascadeStep = (comboTier - 1).coerceAtLeast(0))
                        app.audioManager.haptics.match()
                    },
                    onBack = {
                        tapFeedback()
                        currentScreen = AppScreen.HOME
                    }
                )

                AppScreen.ADMOB_REPORT -> AdMobReportScreen(
                    snapshot = adSnapshot,
                    onToggleOfflineSim = { enabled ->
                        tapFeedback()
                        app.adManager.setOfflineSimulation(enabled)
                    },
                    onRefreshAndPreload = {
                        tapFeedback()
                        app.adManager.preloadAll()
                        app.adManager.refreshSnapshot()
                        scope.launch { snackbarHostState.showSnackbar("Ad preload requested.") }
                    },
                    onBack = {
                        tapFeedback()
                        currentScreen = AppScreen.HOME
                    }
                )
            }
        }
    }

    // Animated Free Daily Reward Chest dialog
    if (showDailyChestDialog) {
        AnimatedRewardChestDialog(
            title = "Daily Reward Chest",
            subtitle = "Welcome back to Laddoo Blast! Open your festive daily gift.",
            rewardText = "+100 Coins  •  +1 Hammer Booster",
            onClaim = {
                showDailyChestDialog = false
                scope.launch {
                    val claimed = app.progressStore.claimDailyReward(todayEpochDay, coins = 100, hammers = 1)
                    if (claimed) {
                        app.audioManager.play(SoundEvent.DAILY_REWARD)
                        app.audioManager.haptics.victory()
                        snackbarHostState.showSnackbar("Daily reward claimed! +100 Coins & +1 Hammer.")
                    }
                }
            },
            onDismiss = { showDailyChestDialog = false }
        )
    }

    // Mandatory Rewarded Interstitial Opt-In Intro Dialog
    val offer = pendingRewardOffer
    if (offer != null) {
        RewardedOptInDialog(
            offer = offer,
            adReady = app.adManager.isRewardedAdReady(),
            isOnline = adSnapshot.isOnline,
            onWatchAd = {
                val launchBonus = pendingBonusLaunchAfterReward
                pendingRewardOffer = null
                pendingBonusLaunchAfterReward = false

                app.adManager.showRewardedInterstitial(
                    offer = offer,
                    userExplicitlyOptedIn = true,
                    onRewardEarned = { earned ->
                        scope.launch {
                            when {
                                earned.bonusHammers > 0 && earned.bonusCoins > 0 -> app.audioManager.play(SoundEvent.REWARD_CHEST)
                                earned.bonusHammers > 0 -> app.audioManager.play(SoundEvent.BOOSTER_COLLECT)
                                else -> app.audioManager.play(SoundEvent.COIN_COLLECT)
                            }
                            app.audioManager.haptics.victory()
                            app.progressStore.grantBonusReward(
                                coins = earned.bonusCoins,
                                hammers = earned.bonusHammers,
                                eventPoints = earned.bonusEventPoints
                            )
                            if (offer.placement == AdPlacement.POST_LEVEL_REWARD) {
                                gameViewModel.markBonusClaimed()
                            }
                            snackbarHostState.showSnackbar("Reward unlocked! Thank you for watching.")
                        }
                    },
                    onClosed = { granted, notice ->
                        if (granted && launchBonus) {
                            openLevel(LevelCatalog.bonusChallenge)
                        } else if (!granted && notice != null) {
                            scope.launch { snackbarHostState.showSnackbar(notice) }
                        }
                    }
                )
            },
            onDecline = {
                pendingRewardOffer = null
                pendingBonusLaunchAfterReward = false
                scope.launch { snackbarHostState.showSnackbar("Skipped optional ad — enjoy the game!") }
            }
        )
    }
}
