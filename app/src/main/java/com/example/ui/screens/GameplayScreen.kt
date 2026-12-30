package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Hardware
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.SavedProgress
import com.example.game.GamePhase
import com.example.game.GameUiState
import com.example.game.GridPos
import com.example.game.LevelGoal
import com.example.ui.components.BlastShockwaveOverlay
import com.example.ui.components.BurstParticlesOverlay
import com.example.ui.components.CourtyardBackdrop
import com.example.ui.components.GoldenCtaButton
import com.example.ui.components.SweetIcon
import com.example.ui.components.VictoryConfettiOverlay
import com.example.ui.theme.BrassTrim
import com.example.ui.theme.CourtyardDeep
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.EspressoText
import com.example.ui.theme.PistaEmerald
import com.example.ui.theme.RoyalMaroon
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronLight
import com.example.ui.theme.SoftIvory
import com.example.ui.theme.WarmCream
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun GameplayScreen(
    state: GameUiState,
    progress: SavedProgress,
    onCellTap: (GridPos) -> Unit,
    onSwipe: (GridPos, GridPos) -> Unit,
    onTogglePause: () -> Unit,
    onToggleHammer: () -> Unit,
    onToggleSoundQuick: () -> Unit,
    onToggleMusicQuick: () -> Unit,
    onToggleHapticsQuick: () -> Unit,
    onRequestFreeHammerAd: () -> Unit,
    onRequestPostLevelRewardAd: () -> Unit,
    onNextLevel: () -> Unit,
    onRetryLevel: () -> Unit,
    onReturnToLevels: () -> Unit,
    onReturnHome: () -> Unit
) {
    val haptics = LocalHapticFeedback.current

    BackHandler {
        if (state.phase == GamePhase.PLAYING) {
            onTogglePause()
        } else {
            onReturnToLevels()
        }
    }

    CourtyardBackdrop(darkenAlpha = 0.48f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Maroon & Golden Upgraded HUD with animated score & star progression meter
            GameplayHud(
                state = state,
                onPause = onTogglePause
            )

            // Dynamic Combo Counter Badge
            Box(modifier = Modifier.height(34.dp), contentAlignment = Alignment.Center) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.combo >= 2 && state.comboLabel.isNotEmpty(),
                    enter = scaleIn(spring(Spring.DampingRatioMediumBouncy)) + fadeIn(),
                    exit = scaleOut() + fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = SaffronGold,
                        border = BorderStroke(1.5.dp, WarmCream)
                    ) {
                        Text(
                            text = state.comboLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = EspressoText,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Interactive 7x7 Glossy Candy Board with Particles & Blast Shockwaves
            Match3BoardView(
                state = state,
                onCellTap = { pos ->
                    if (progress.hapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onCellTap(pos)
                },
                onSwipe = { from, to ->
                    if (progress.hapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onSwipe(from, to)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .aspectRatio(1f)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Maroon & Golden Booster Tray with bouncy selection & clear quantity badge
            BoosterTray(
                hammerArmed = state.hammerArmed,
                hammerCount = progress.hammers,
                onToggleHammer = onToggleHammer,
                onGetHammerAd = onRequestFreeHammerAd
            )
        }

        // Auto-shuffle banner
        AnimatedVisibility(
            visible = state.shuffleBanner,
            enter = scaleIn() + fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CourtyardDeep.copy(alpha = 0.94f),
                border = BorderStroke(2.dp, SaffronLight)
            ) {
                Text(
                    text = "Shuffling Candies…",
                    style = MaterialTheme.typography.titleLarge,
                    color = SaffronLight,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp)
                )
            }
        }

        when (state.phase) {
            GamePhase.PAUSED -> PauseDialog(
                levelTitle = "Level ${state.level.number} • ${state.level.title}",
                soundEnabled = progress.soundEnabled,
                musicEnabled = progress.musicEnabled,
                hapticsEnabled = progress.hapticsEnabled,
                onToggleSound = onToggleSoundQuick,
                onToggleMusic = onToggleMusicQuick,
                onToggleHaptics = onToggleHapticsQuick,
                onResume = onTogglePause,
                onRestart = onRetryLevel,
                onLevels = onReturnToLevels,
                onHome = onReturnHome
            )
            GamePhase.WON -> LevelWonDialog(
                state = state,
                onWatchBonusAd = onRequestPostLevelRewardAd,
                onNextLevel = onNextLevel,
                onLevels = onReturnToLevels
            )
            GamePhase.OUT_OF_MOVES -> OutOfMovesDialog(
                state = state,
                onRetry = onRetryLevel,
                onLevels = onReturnToLevels
            )
            GamePhase.PLAYING -> Unit
        }
    }
}

@Composable
private fun GameplayHud(
    state: GameUiState,
    onPause: () -> Unit
) {
    val animatedScore by animateIntAsState(
        targetValue = state.score,
        animationSpec = tween(durationMillis = 360),
        label = "rolling_score"
    )
    val progressFrac by animateFloatAsState(
        targetValue = (state.score.toFloat() / state.level.threeStarScore.toFloat()).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "star_meter"
    )

    val star1Pos = (state.level.targetScore.toFloat() / state.level.threeStarScore).coerceIn(0.15f, 0.85f)
    val star2Pos = (state.level.twoStarScore.toFloat() / state.level.threeStarScore).coerceIn(0.35f, 0.92f)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = RoyalMaroon.copy(alpha = 0.94f),
        border = BorderStroke(2.dp, BrassTrim),
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.level.isBonusChallenge) state.level.title else "Level ${state.level.number} • ${state.level.title}",
                        style = MaterialTheme.typography.titleMedium,
                        color = SaffronLight
                    )
                    Text(
                        text = "Score: $animatedScore",
                        style = MaterialTheme.typography.titleLarge,
                        color = WarmCream
                    )
                }

                // Moves pill with low-moves warning glow
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (state.movesRemaining <= 5) ErrorCrimson else CourtyardDeep,
                    border = BorderStroke(1.8.dp, if (state.movesRemaining <= 5) SaffronLight else BrassTrim)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = state.movesRemaining.toString(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = WarmCream
                        )
                        Text(
                            text = "MOVES",
                            style = MaterialTheme.typography.labelSmall,
                            color = SaffronLight
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                IconButton(
                    onClick = onPause,
                    modifier = Modifier.testTag("gameplay_pause_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = stringResource(R.string.cd_pause_game),
                        tint = SaffronLight
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Clearer Target Objectives row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("GOAL:", style = MaterialTheme.typography.labelSmall, color = BrassTrim)
                state.level.goals.forEach { goal ->
                    when (goal) {
                        is LevelGoal.CollectSweet -> {
                            val have = state.collectedCounts[goal.sweet] ?: 0
                            val done = have >= goal.targetCount
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CourtyardDeep.copy(alpha = 0.85f),
                                border = BorderStroke(1.2.dp, if (done) PistaEmerald else BrassTrim.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    SweetIcon(type = goal.sweet, modifier = Modifier.size(20.dp))
                                    if (done) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Completed", tint = PistaEmerald, modifier = Modifier.size(16.dp))
                                    } else {
                                        Text("$have/${goal.targetCount}", style = MaterialTheme.typography.labelSmall, color = WarmCream)
                                    }
                                }
                            }
                        }
                        is LevelGoal.ReachScore -> {
                            val done = state.score >= goal.targetScore
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CourtyardDeep.copy(alpha = 0.85f),
                                border = BorderStroke(1.2.dp, if (done) PistaEmerald else BrassTrim.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = if (done) "Score ✓" else "${goal.targetScore} pts",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (done) PistaEmerald else SoftIvory,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Animated Star Progression Meter with 3 threshold markers!
            BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(20.dp)) {
                val trackW = maxWidth
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(50))
                        .background(CourtyardDeep.copy(alpha = 0.82f))
                        .border(0.8.dp, BrassTrim.copy(alpha = 0.5f), RoundedCornerShape(50))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFrac)
                            .height(10.dp)
                            .background(Brush.horizontalGradient(listOf(SaffronGold, SaffronLight)))
                    )
                }
                StarMilestone(
                    reached = state.score >= state.level.targetScore,
                    modifier = Modifier.align(Alignment.CenterStart).offset(x = (trackW * star1Pos) - 10.dp)
                )
                StarMilestone(
                    reached = state.score >= state.level.twoStarScore,
                    modifier = Modifier.align(Alignment.CenterStart).offset(x = (trackW * star2Pos) - 10.dp)
                )
                StarMilestone(
                    reached = state.score >= state.level.threeStarScore,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
        }
    }
}

@Composable
private fun StarMilestone(reached: Boolean, modifier: Modifier = Modifier) {
    val scale by animateFloatAsState(
        targetValue = if (reached) 1.22f else 0.92f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "milestone_star"
    )
    Box(
        modifier = modifier
            .size(20.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(if (reached) SaffronGold else CourtyardDeep)
            .border(1.dp, if (reached) WarmCream else BrassTrim.copy(alpha = 0.5f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Star,
            contentDescription = null,
            tint = if (reached) EspressoText else SoftIvory.copy(alpha = 0.4f),
            modifier = Modifier.size(13.dp)
        )
    }
}

@Composable
private fun Match3BoardView(
    state: GameUiState,
    onCellTap: (GridPos) -> Unit,
    onSwipe: (GridPos, GridPos) -> Unit,
    modifier: Modifier = Modifier
) {
    val grid = state.board.cells
    if (grid.isEmpty()) return
    val size = state.board.size

    val glowTransition = rememberInfiniteTransition(label = "selection_glow")
    val pulseGlow by glowTransition.animateFloat(
        initialValue = 1.05f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(460), RepeatMode.Reverse),
        label = "glow_scale"
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF284B73).copy(alpha = 0.88f),
        border = BorderStroke(3.dp, Color(0xFF93C5FD).copy(alpha = 0.85f)),
        shadowElevation = 14.dp,
        modifier = modifier
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        ) {
            val cellSize = maxWidth / size
            var dragAccumulated by remember { mutableStateOf(Offset.Zero) }
            var dragTriggered by remember { mutableStateOf(false) }

            Column(modifier = Modifier.fillMaxSize()) {
                for (r in 0 until size) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (c in 0 until size) {
                            val pos = GridPos(r, c)
                            val cell = grid.getOrNull(r)?.getOrNull(c)
                            val isSelected = state.board.selectedPos == pos
                            val isMatched = pos in state.board.matchedPositions
                            val isHint = pos in state.board.hintPositions
                            val isFalling = pos in state.board.fallingPositions
                            val isInvalid = pos in state.board.invalidSwapPositions

                            val scale by animateFloatAsState(
                                targetValue = when {
                                    isMatched -> 0.15f
                                    isSelected -> pulseGlow
                                    isHint -> 1.08f
                                    else -> 1f
                                },
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "sweet_scale"
                            )
                            val alpha by animateFloatAsState(
                                targetValue = if (isMatched) 0.1f else 1f,
                                animationSpec = tween(180),
                                label = "sweet_alpha"
                            )
                            val shakeX by animateFloatAsState(
                                targetValue = if (isInvalid) 7f else 0f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessHigh),
                                label = "invalid_shake"
                            )
                            val dropY by animateFloatAsState(
                                targetValue = if (isFalling) -18f else 0f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                                label = "drop_bounce"
                            )

                            val tileBg = if ((r + c) % 2 == 0) {
                                Color(0xFF4A78A8).copy(alpha = 0.72f)
                            } else {
                                Color(0xFF39618C).copy(alpha = 0.72f)
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .padding(2.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(tileBg)
                                    .border(0.6.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(10.dp))
                                    .then(
                                        when {
                                            isSelected -> Modifier
                                                .background(SaffronLight.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                                                .border(2.5.dp, SaffronLight, RoundedCornerShape(10.dp))
                                            isHint -> Modifier.border(2.dp, PistaEmerald, RoundedCornerShape(10.dp))
                                            state.hammerArmed -> Modifier.border(1.2.dp, SaffronGold.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                                            else -> Modifier
                                        }
                                    )
                                    .clickable(enabled = !state.isAnimating) { onCellTap(pos) }
                                    .pointerInput(pos, state.isAnimating, state.hammerArmed) {
                                        if (state.isAnimating || state.hammerArmed) return@pointerInput
                                        detectDragGestures(
                                            onDragStart = {
                                                dragAccumulated = Offset.Zero
                                                dragTriggered = false
                                            },
                                            onDrag = { change, dragAmount ->
                                                if (dragTriggered) return@detectDragGestures
                                                change.consume()
                                                dragAccumulated += dragAmount
                                                val threshold = cellSize.toPx() * 0.28f
                                                if (abs(dragAccumulated.x) > threshold || abs(dragAccumulated.y) > threshold) {
                                                    dragTriggered = true
                                                    val target = if (abs(dragAccumulated.x) >= abs(dragAccumulated.y)) {
                                                        GridPos(pos.row, pos.col + if (dragAccumulated.x > 0) 1 else -1)
                                                    } else {
                                                        GridPos(pos.row + if (dragAccumulated.y > 0) 1 else -1, pos.col)
                                                    }
                                                    onSwipe(pos, target)
                                                }
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (cell != null) {
                                    SweetIcon(
                                        type = cell.type,
                                        special = cell.special,
                                        modifier = Modifier
                                            .fillMaxSize(0.92f)
                                            .offset { IntOffset(shakeX.roundToInt(), dropY.roundToInt()) }
                                            .scale(scale)
                                            .alpha(alpha)
                                    )
                                }
                                if (isMatched) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(SaffronLight.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Particle Bursts & Shockwave Beams
            BlastShockwaveOverlay(blasts = state.blastEffects, boardSize = size)
            BurstParticlesOverlay(bursts = state.bursts, boardSize = size)

            // Animated rising score / combo callout popups
            state.floatingCallouts.forEach { callout ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (callout.isBig) SaffronGold else CourtyardDeep.copy(alpha = 0.88f),
                    border = BorderStroke(1.2.dp, WarmCream.copy(alpha = 0.8f)),
                    modifier = Modifier.offset {
                        IntOffset(
                            x = ((callout.col.coerceIn(1, size - 2)) * cellSize.toPx() * 0.78f).roundToInt(),
                            y = ((callout.row.coerceIn(0, size - 1)) * cellSize.toPx() - 10f).roundToInt()
                        )
                    }
                ) {
                    Text(
                        text = callout.text,
                        style = if (callout.isBig) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelSmall,
                        color = if (callout.isBig) EspressoText else SaffronLight,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BoosterTray(
    hammerArmed: Boolean,
    hammerCount: Int,
    onToggleHammer: () -> Unit,
    onGetHammerAd: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (hammerArmed) 1.05f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "booster_scale"
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = RoyalMaroon.copy(alpha = 0.94f),
        border = BorderStroke(1.8.dp, BrassTrim),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(modifier = Modifier.scale(scale)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (hammerArmed) SaffronGold else CourtyardDeep.copy(alpha = 0.82f))
                        .border(1.5.dp, if (hammerArmed) WarmCream else BrassTrim.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                        .clickable(onClick = onToggleHammer)
                        .heightIn(min = 50.dp)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("booster_hammer_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Hardware,
                        contentDescription = stringResource(R.string.cd_hammer_booster),
                        tint = if (hammerArmed) EspressoText else SaffronLight,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = if (hammerArmed) "Tap Any Candy!" else "Hammer Booster",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (hammerArmed) EspressoText else WarmCream
                        )
                        Text(
                            text = if (hammerCount > 0) "Ready to smash" else "Get more →",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hammerArmed) EspressoText.copy(alpha = 0.8f) else SoftIvory
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (hammerArmed) CourtyardDeep else SaffronGold,
                        border = BorderStroke(1.dp, WarmCream)
                    ) {
                        Text(
                            text = hammerCount.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (hammerArmed) SaffronLight else EspressoText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onGetHammerAd,
                border = BorderStroke(1.2.dp, PistaEmerald),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .heightIn(min = 50.dp)
                    .testTag("booster_watch_ad_button")
            ) {
                Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = PistaEmerald, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("+1 (Ad)", style = MaterialTheme.typography.labelLarge, color = WarmCream)
            }
        }
    }
}

@Composable
private fun PauseDialog(
    levelTitle: String,
    soundEnabled: Boolean,
    musicEnabled: Boolean,
    hapticsEnabled: Boolean,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleHaptics: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onLevels: () -> Unit,
    onHome: () -> Unit
) {
    Dialog(onDismissRequest = onResume) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = RoyalMaroon,
            border = BorderStroke(2.2.dp, BrassTrim)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Paused", style = MaterialTheme.typography.displaySmall, color = SaffronLight)
                Text(levelTitle, style = MaterialTheme.typography.bodyMedium, color = SoftIvory)

                // Quick Audio & Haptics controls right inside Pause Menu
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    IconButton(onClick = onToggleSound, modifier = Modifier.testTag("pause_sound_toggle")) {
                        Icon(
                            if (soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = "Toggle Sound",
                            tint = if (soundEnabled) PistaEmerald else SoftIvory.copy(alpha = 0.45f)
                        )
                    }
                    IconButton(onClick = onToggleMusic, modifier = Modifier.testTag("pause_music_toggle")) {
                        Icon(
                            if (musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                            contentDescription = "Toggle Music",
                            tint = if (musicEnabled) PistaEmerald else SoftIvory.copy(alpha = 0.45f)
                        )
                    }
                    IconButton(onClick = onToggleHaptics, modifier = Modifier.testTag("pause_haptics_toggle")) {
                        Icon(
                            Icons.Rounded.Vibration,
                            contentDescription = "Toggle Haptics",
                            tint = if (hapticsEnabled) PistaEmerald else SoftIvory.copy(alpha = 0.45f)
                        )
                    }
                }

                GoldenCtaButton(
                    text = stringResource(R.string.action_resume),
                    icon = Icons.Rounded.PlayArrow,
                    onClick = onResume,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "pause_resume_button"
                )
                OutlinedButton(
                    onClick = onRestart,
                    border = BorderStroke(1.2.dp, BrassTrim),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = SaffronLight)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Restart Level", color = WarmCream)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onLevels,
                        border = BorderStroke(1.dp, SoftIvory.copy(alpha = 0.45f)),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("Levels", color = WarmCream)
                    }
                    OutlinedButton(
                        onClick = onHome,
                        border = BorderStroke(1.dp, SoftIvory.copy(alpha = 0.45f)),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Home, contentDescription = null, tint = WarmCream, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Home", color = WarmCream)
                    }
                }
            }
        }
    }
}

@Composable
private fun LevelWonDialog(
    state: GameUiState,
    onWatchBonusAd: () -> Unit,
    onNextLevel: () -> Unit,
    onLevels: () -> Unit
) {
    // Sequential animated star collection reveal
    var revealedStars by remember { mutableIntStateOf(0) }
    LaunchedEffect(state.earnedStars) {
        revealedStars = 0
        repeat(state.earnedStars) { idx ->
            delay(220L + idx * 140L)
            revealedStars = idx + 1
        }
    }
    val finalScoreAnimated by animateIntAsState(
        targetValue = state.score,
        animationSpec = tween(durationMillis = 650),
        label = "win_score"
    )

    Dialog(onDismissRequest = {}) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            VictoryConfettiOverlay(modifier = Modifier.fillMaxWidth().height(360.dp))
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = RoyalMaroon.copy(alpha = 0.96f),
                border = BorderStroke(2.5.dp, BrassTrim)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (state.level.isBonusChallenge) "Bonus Complete!" else "Sweet Victory!",
                        style = MaterialTheme.typography.displaySmall,
                        color = SaffronLight,
                        textAlign = TextAlign.Center
                    )
                    // Animated sequential stars
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(3) { idx ->
                            val active = idx < revealedStars
                            val s by animateFloatAsState(
                                targetValue = if (active) 1.2f else 0.78f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "win_star_$idx"
                            )
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = if (active) "Earned star" else "Empty star",
                                tint = if (active) SaffronLight else WarmCream.copy(alpha = 0.25f),
                                modifier = Modifier.size(40.dp).scale(s)
                            )
                        }
                    }
                    Text(
                        text = "Score: $finalScoreAnimated  •  +${state.earnedCoins} Coins",
                        style = MaterialTheme.typography.titleMedium,
                        color = WarmCream
                    )

                    if (!state.bonusRewardClaimedThisLevel) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = CourtyardDeep.copy(alpha = 0.85f),
                            border = BorderStroke(1.2.dp, PistaEmerald.copy(alpha = 0.8f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = SaffronLight, modifier = Modifier.size(18.dp))
                                    Text("Reward Chest (Optional Ad)", style = MaterialTheme.typography.labelLarge, color = SaffronLight)
                                }
                                Text(
                                    text = "Watch a short video ad to open the chest (+150 Coins & +1 Hammer).",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SoftIvory,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = onWatchBonusAd,
                                    colors = ButtonDefaults.buttonColors(containerColor = PistaEmerald, contentColor = CourtyardDeep),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("won_bonus_reward_ad_button")
                                ) {
                                    Text("Open Chest (Watch Ad)", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    } else {
                        Text("Bonus reward claimed!", style = MaterialTheme.typography.labelLarge, color = PistaEmerald)
                    }

                    GoldenCtaButton(
                        text = if (state.level.isBonusChallenge || state.level.number >= 15) "Back to Levels" else stringResource(R.string.action_next_level),
                        onClick = if (state.level.isBonusChallenge || state.level.number >= 15) onLevels else onNextLevel,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "won_next_level_button"
                    )
                    OutlinedButton(
                        onClick = onLevels,
                        border = BorderStroke(1.dp, SoftIvory.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("Level Select", color = WarmCream)
                    }
                }
            }
        }
    }
}

@Composable
private fun OutOfMovesDialog(
    state: GameUiState,
    onRetry: () -> Unit,
    onLevels: () -> Unit
) {
    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = RoyalMaroon,
            border = BorderStroke(2.dp, BrassTrim)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Out of Moves", style = MaterialTheme.typography.displaySmall, color = SaffronLight)
                Text(
                    text = "Score: ${state.score}. Try another run to beat Level ${state.level.number}!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftIvory,
                    textAlign = TextAlign.Center
                )
                GoldenCtaButton(
                    text = stringResource(R.string.action_retry),
                    icon = Icons.Rounded.Refresh,
                    onClick = onRetry,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "lose_retry_button"
                )
                OutlinedButton(
                    onClick = onLevels,
                    border = BorderStroke(1.dp, SoftIvory.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Level Select", color = WarmCream)
                }
            }
        }
    }
}
