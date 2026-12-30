package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.ads.RewardOffer
import com.example.ui.theme.BrassDark
import com.example.ui.theme.BrassTrim
import com.example.ui.theme.CourtyardDeep
import com.example.ui.theme.CourtyardPlum
import com.example.ui.theme.EspressoText
import com.example.ui.theme.MarigoldOrange
import com.example.ui.theme.PistaEmerald
import com.example.ui.theme.RoyalMaroon
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronLight
import com.example.ui.theme.SoftIvory
import com.example.ui.theme.WarmCream

@Composable
fun CourtyardBackdrop(
    darkenAlpha: Float = 0.35f,
    content: @Composable BoxScope.() -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_courtyard_bg)
    } else {
        null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CourtyardPlum)
    ) {
        AsyncImage(
            model = R.drawable.img_courtyard_bg,
            contentDescription = stringResource(R.string.cd_courtyard_bg),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            CourtyardDeep.copy(alpha = darkenAlpha * 0.85f),
                            CourtyardPlum.copy(alpha = darkenAlpha),
                            CourtyardDeep.copy(alpha = (darkenAlpha + 0.35f).coerceAtMost(0.9f))
                        )
                    )
                )
        )
        content()
    }
}

@Composable
fun CurrencyPill(
    icon: ImageVector,
    tint: Color,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = CourtyardDeep.copy(alpha = 0.85f),
        border = BorderStroke(1.2.dp, BrassTrim.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = WarmCream
            )
        }
    }
}

@Composable
fun GoldenCtaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    testTag: String = "cta_button"
) {
    Box(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(
                if (enabled) {
                    Brush.verticalGradient(listOf(SaffronLight, SaffronGold, MarigoldOrange))
                } else {
                    Brush.verticalGradient(listOf(BrassDark.copy(alpha = 0.6f), BrassDark.copy(alpha = 0.5f)))
                }
            )
            .border(2.dp, WarmCream.copy(alpha = if (enabled) 0.7f else 0.25f), RoundedCornerShape(28.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 28.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = EspressoText,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleLarge,
                color = EspressoText,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun StarRow(
    earnedStars: Int,
    maxStars: Int = 3,
    starSizeDp: Int = 20
) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(maxStars) { idx ->
            val filled = idx < earnedStars
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = if (filled) "Earned star" else "Empty star",
                tint = if (filled) SaffronLight else WarmCream.copy(alpha = 0.25f),
                modifier = Modifier.size(starSizeDp.dp)
            )
        }
    }
}

/**
 * Mandatory Rewarded Interstitial opt-in introduction dialog.
 *
 * Complies with Google AdMob Rewarded Interstitial policy:
 * - Clearly labels the placement as an optional advertisement ("AD").
 * - Explains the exact reward before launching the ad.
 * - Offers a prominent "No Thanks, Continue" button so the player can always decline.
 * - Never disguises the ad as a free gameplay reward or button.
 */
@Composable
fun RewardedOptInDialog(
    offer: RewardOffer,
    adReady: Boolean,
    isOnline: Boolean,
    onWatchAd: () -> Unit,
    onDecline: () -> Unit
) {
    Dialog(onDismissRequest = onDecline) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = RoyalMaroon,
            border = BorderStroke(2.dp, BrassTrim),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BrassTrim.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, BrassTrim)
                    ) {
                        Text(
                            text = "OPTIONAL AD",
                            style = MaterialTheme.typography.labelSmall,
                            color = SaffronLight,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(
                        onClick = onDecline,
                        modifier = Modifier.testTag("reward_opt_in_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Decline and close",
                            tint = SoftIvory,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(SaffronGold.copy(alpha = 0.2f))
                        .border(2.dp, SaffronLight, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayCircle,
                        contentDescription = null,
                        tint = SaffronLight,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = offer.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = WarmCream,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = offer.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftIvory,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CourtyardDeep.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, PistaEmerald.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "You will receive after completing the video:",
                            style = MaterialTheme.typography.labelSmall,
                            color = SoftIvory
                        )
                        val rewardSummary = buildList {
                            if (offer.bonusCoins > 0) add("+${offer.bonusCoins} Coins")
                            if (offer.bonusHammers > 0) add("+${offer.bonusHammers} Hammer Booster")
                            if (offer.bonusEventPoints > 0) add("+${offer.bonusEventPoints} Event Points")
                        }.joinToString("  •  ")
                        Text(
                            text = rewardSummary,
                            style = MaterialTheme.typography.titleMedium,
                            color = SaffronLight,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                if (!isOnline) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "You appear offline. Ads require internet — feel free to continue without penalty.",
                        style = MaterialTheme.typography.labelSmall,
                        color = SaffronLight,
                        textAlign = TextAlign.Center
                    )
                } else if (!adReady) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Video ad is preloading in the background. You can continue playing right away.",
                        style = MaterialTheme.typography.labelSmall,
                        color = SoftIvory,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onWatchAd,
                    enabled = isOnline && adReady,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SaffronGold,
                        contentColor = EspressoText,
                        disabledContainerColor = BrassDark.copy(alpha = 0.5f),
                        disabledContentColor = SoftIvory.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("reward_opt_in_watch_button")
                ) {
                    Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Watch Ad for Reward", style = MaterialTheme.typography.labelLarge)
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onDecline,
                    border = BorderStroke(1.dp, SoftIvory.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("reward_opt_in_decline_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_no_thanks),
                        style = MaterialTheme.typography.labelLarge,
                        color = WarmCream
                    )
                }
            }
        }
    }
}
