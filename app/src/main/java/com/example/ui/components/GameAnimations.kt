package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.game.BlastEffect
import com.example.game.BlastEffectKind
import com.example.game.BurstEffect
import com.example.game.SweetType
import com.example.ui.theme.BrassTrim
import com.example.ui.theme.CourtyardDeep
import com.example.ui.theme.EspressoText
import com.example.ui.theme.PistaEmerald
import com.example.ui.theme.RoyalMaroon
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronLight
import com.example.ui.theme.SoftIvory
import com.example.ui.theme.WarmCream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Radial candy sparkle particle bursts synchronized with match clears.
 */
@Composable
fun BurstParticlesOverlay(
    bursts: List<BurstEffect>,
    boardSize: Int,
    modifier: Modifier = Modifier
) {
    if (bursts.isEmpty()) return
    val progress = remember(bursts) { Animatable(0f) }
    LaunchedEffect(bursts) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing))
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val cellW = size.width / boardSize
        val cellH = size.height / boardSize
        val p = progress.value
        val alpha = (1f - p).coerceIn(0f, 1f)

        bursts.forEach { burst ->
            val cx = (burst.col + 0.5f) * cellW
            val cy = (burst.row + 0.5f) * cellH
            val baseColor = candyParticleColor(burst.sweetType)

            for (i in 0 until 8) {
                val angle = i * (2.0 * PI / 8.0) + (burst.id % 5) * 0.15
                val dist = cellW * (0.18f + 0.65f * p)
                val px = cx + (cos(angle) * dist).toFloat()
                val py = cy + (sin(angle) * dist).toFloat()
                val r = (cellW * 0.13f * (1f - p * 0.6f)).coerceAtLeast(2f)
                drawCircle(
                    color = (if (i % 2 == 0) baseColor else Color.White).copy(alpha = alpha),
                    radius = r,
                    center = Offset(px, py)
                )
            }
        }
    }
}

/**
 * Expanding shockwaves & beams for Rockets, Laddoo Bombs, Rainbow Bursts, and Hammer smashes.
 */
@Composable
fun BlastShockwaveOverlay(
    blasts: List<BlastEffect>,
    boardSize: Int,
    modifier: Modifier = Modifier
) {
    if (blasts.isEmpty()) return
    val progress = remember(blasts) { Animatable(0f) }
    LaunchedEffect(blasts) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 290, easing = FastOutSlowInEasing))
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val cellW = size.width / boardSize
        val cellH = size.height / boardSize
        val p = progress.value
        val alpha = (1f - p).coerceIn(0f, 1f)

        blasts.forEach { blast ->
            val cx = (blast.col + 0.5f) * cellW
            val cy = (blast.row + 0.5f) * cellH

            when (blast.kind) {
                BlastEffectKind.ROW_ROCKET -> {
                    val beamH = cellH * (0.72f * (1f - p * 0.5f))
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            listOf(Color.White.copy(alpha = alpha * 0.2f), SaffronLight.copy(alpha = alpha), Color.White.copy(alpha = alpha * 0.2f))
                        ),
                        topLeft = Offset(0f, cy - beamH / 2f),
                        size = Size(size.width, beamH),
                        cornerRadius = CornerRadius(beamH, beamH)
                    )
                }
                BlastEffectKind.COL_ROCKET -> {
                    val beamW = cellW * (0.72f * (1f - p * 0.5f))
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = alpha * 0.2f), SaffronLight.copy(alpha = alpha), Color.White.copy(alpha = alpha * 0.2f))
                        ),
                        topLeft = Offset(cx - beamW / 2f, 0f),
                        size = Size(beamW, size.height),
                        cornerRadius = CornerRadius(beamW, beamW)
                    )
                }
                BlastEffectKind.LADDOO_BOMB -> {
                    val radius = cellW * (0.4f + 1.85f * p)
                    drawCircle(
                        color = SaffronGold.copy(alpha = alpha * 0.85f),
                        radius = radius,
                        center = Offset(cx, cy),
                        style = Stroke(width = 14f * (1f - p * 0.5f))
                    )
                }
                BlastEffectKind.RAINBOW_BURST -> {
                    val radius = size.minDimension * (0.1f + 0.72f * p)
                    val colors = listOf(Color(0xFFFF5252), SaffronLight, PistaEmerald, Color(0xFF40C4FF), Color(0xFFE040FB))
                    colors.forEachIndexed { idx, color ->
                        drawCircle(
                            color = color.copy(alpha = alpha * 0.65f),
                            radius = (radius - idx * 14f).coerceAtLeast(10f),
                            center = Offset(cx, cy),
                            style = Stroke(width = 9f)
                        )
                    }
                }
                BlastEffectKind.HAMMER_SMASH -> {
                    val radius = cellW * (0.25f + 0.85f * p)
                    drawCircle(
                        color = Color.White.copy(alpha = alpha),
                        radius = radius,
                        center = Offset(cx, cy)
                    )
                }
            }
        }
    }
}

/**
 * Festive falling confetti shower rendered on Level Victory.
 */
@Composable
fun VictoryConfettiOverlay(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "confetti")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "confetti_phase"
    )
    val pieces = remember {
        val rng = Random(2026)
        List(36) {
            Triple(
                rng.nextFloat(),
                rng.nextFloat(),
                listOf(SaffronLight, SaffronGold, PistaEmerald, Color(0xFFF472B6), Color(0xFF60A5FA), Color(0xFFFF8A80))[it % 6]
            )
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        pieces.forEachIndexed { i, (xFrac, ySeed, color) ->
            val y = ((ySeed + phase * (0.85f + (i % 4) * 0.18f)) % 1f) * size.height
            val x = xFrac * size.width + sin((phase * 2 * PI + i).toDouble()).toFloat() * 18f
            drawRoundRect(
                color = color.copy(alpha = 0.88f),
                topLeft = Offset(x, y),
                size = Size(12f, 18f),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }
    }
}

/**
 * Interactive animated Daily / Bonus Reward Chest dialog.
 */
@Composable
fun AnimatedRewardChestDialog(
    title: String,
    subtitle: String,
    rewardText: String,
    onClaim: () -> Unit,
    onDismiss: () -> Unit
) {
    val pulse = rememberInfiniteTransition(label = "chest_pulse")
    val wiggle by pulse.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(380), RepeatMode.Reverse),
        label = "chest_wiggle"
    )
    val glowScale by pulse.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(720), RepeatMode.Reverse),
        label = "chest_glow"
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = RoyalMaroon,
            border = BorderStroke(2.5.dp, BrassTrim)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(title, style = MaterialTheme.typography.headlineMedium, color = SaffronLight, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(6.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = SoftIvory, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(18.dp))

                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(104.dp)
                            .scale(glowScale)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(SaffronLight.copy(alpha = 0.85f), SaffronGold.copy(alpha = 0.1f))
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .size(78.dp)
                            .rotate(wiggle)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Brush.verticalGradient(listOf(SaffronLight, SaffronGold)))
                            .border(2.5.dp, WarmCream, RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = "Reward chest",
                            tint = EspressoText,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CourtyardDeep.copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, PistaEmerald)
                ) {
                    Text(
                        text = rewardText,
                        style = MaterialTheme.typography.titleMedium,
                        color = SaffronLight,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onClaim,
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = EspressoText),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("reward_chest_claim_button")
                ) {
                    Text("Open Chest & Claim!", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

private fun candyParticleColor(type: SweetType): Color = when (type) {
    SweetType.LADDOO -> Color(0xFFFFEA00)
    SweetType.GULAB_JAMUN -> Color(0xFFFF5252)
    SweetType.PISTA_BARFI -> Color(0xFF69F0AE)
    SweetType.ROSE_KATLI -> Color(0xFFE040FB)
    SweetType.COCONUT_MODAK -> Color(0xFF40C4FF)
    SweetType.MANGO_JALEBI -> Color(0xFFFF9100)
}
