package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Hardware
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ads.AdSystemSnapshot
import com.example.data.SavedProgress
import com.example.ui.components.CourtyardBackdrop
import com.example.ui.components.CurrencyPill
import com.example.ui.components.GoldenCtaButton
import com.example.ui.theme.BrassTrim
import com.example.ui.theme.CourtyardDeep
import com.example.ui.theme.PistaEmerald
import com.example.ui.theme.RoyalMaroon
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronLight
import com.example.ui.theme.SoftIvory
import com.example.ui.theme.WarmCream

@Composable
fun HomeScreen(
    progress: SavedProgress,
    adSnapshot: AdSystemSnapshot,
    dailyRewardAvailable: Boolean,
    onPlayNext: () -> Unit,
    onOpenLevels: () -> Unit,
    onOpenDailyChest: () -> Unit,
    onOpenBonusChallenge: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAdMobReport: () -> Unit
) {
    val previewBanner = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_home_banner)
    } else null

    val totalStars = progress.levelStars.values.sum()

    CourtyardBackdrop(darkenAlpha = 0.28f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: Currency pills + Settings button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CurrencyPill(
                        icon = Icons.Rounded.MonetizationOn,
                        tint = SaffronLight,
                        value = progress.coins.toString()
                    )
                    CurrencyPill(
                        icon = Icons.Rounded.Hardware,
                        tint = PistaEmerald,
                        value = progress.hammers.toString()
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("home_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PrivacyTip,
                        contentDescription = stringResource(R.string.cd_settings),
                        tint = SaffronLight,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Brand Title
            Surface(
                shape = RoundedCornerShape(50),
                color = CourtyardDeep.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, BrassTrim.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Star, contentDescription = null, tint = SaffronLight, modifier = Modifier.size(16.dp))
                    Text(
                        text = "$totalStars / 45 Stars  •  Level ${progress.highestUnlockedLevel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SaffronLight
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Laddoo Blast",
                style = MaterialTheme.typography.displayLarge,
                color = SaffronLight,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Match 3 Festive Sweet Puzzle",
                style = MaterialTheme.typography.titleMedium,
                color = SoftIvory,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Hero Artwork Card
            Card(
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(2.5.dp, BrassTrim),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = R.drawable.img_home_banner,
                        contentDescription = stringResource(R.string.cd_home_banner),
                        placeholder = previewBanner,
                        error = previewBanner,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Primary Play Button (no forced ad before first level!)
            GoldenCtaButton(
                text = "Play Level ${progress.highestUnlockedLevel}",
                icon = Icons.Rounded.PlayArrow,
                onClick = onPlayNext,
                modifier = Modifier.fillMaxWidth(),
                testTag = "home_play_button"
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenLevels,
                    border = BorderStroke(1.5.dp, BrassTrim),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .testTag("home_levels_button")
                ) {
                    Icon(Icons.Rounded.GridView, contentDescription = null, tint = SaffronLight, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_levels),
                        style = MaterialTheme.typography.labelLarge,
                        color = WarmCream
                    )
                }

                OutlinedButton(
                    onClick = onOpenAdMobReport,
                    border = BorderStroke(1.5.dp, SoftIvory.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .testTag("home_admob_report_button")
                ) {
                    Icon(Icons.Rounded.Assessment, contentDescription = null, tint = PistaEmerald, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_admob_report),
                        style = MaterialTheme.typography.labelLarge,
                        color = WarmCream
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Optional Bonus Challenge Card (Explicit opt-in Rewarded Interstitial)
            Surface(
                onClick = onOpenBonusChallenge,
                shape = RoundedCornerShape(22.dp),
                color = RoyalMaroon.copy(alpha = 0.92f),
                border = BorderStroke(1.5.dp, SaffronGold.copy(alpha = 0.75f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp)
                    .testTag("home_bonus_challenge_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = SaffronLight,
                        modifier = Modifier.size(30.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Golden Bonus Thali",
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmCream
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = BrassTrim.copy(alpha = 0.25f),
                                border = BorderStroke(0.8.dp, BrassTrim)
                            ) {
                                Text(
                                    text = "OPTIONAL AD",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SaffronLight,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Watch an optional video ad to unlock +1 Hammer & enter for 250 bonus coins.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftIvory
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Free Daily Reward Chest card (no ad required!)
            Surface(
                onClick = onOpenDailyChest,
                enabled = dailyRewardAvailable,
                shape = RoundedCornerShape(22.dp),
                color = if (dailyRewardAvailable) RoyalMaroon.copy(alpha = 0.96f) else CourtyardDeep.copy(alpha = 0.72f),
                border = BorderStroke(
                    1.5.dp,
                    if (dailyRewardAvailable) PistaEmerald else SoftIvory.copy(alpha = 0.25f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .testTag("home_daily_chest_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Rounded.Star,
                        contentDescription = null,
                        tint = if (dailyRewardAvailable) SaffronLight else SoftIvory.copy(alpha = 0.45f),
                        modifier = Modifier.size(28.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (dailyRewardAvailable) "Daily Reward Chest Ready!" else "Daily Chest Claimed",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (dailyRewardAvailable) WarmCream else SoftIvory.copy(alpha = 0.65f)
                        )
                        Text(
                            text = if (dailyRewardAvailable) "Tap to open for +100 Coins & +1 Hammer." else "Come back tomorrow for another gift.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftIvory.copy(alpha = if (dailyRewardAvailable) 0.95f else 0.55f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Compact non-intrusive status strip (offline-safe notice)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CourtyardDeep.copy(alpha = 0.65f)
            ) {
                Text(
                    text = buildString {
                        append(if (adSnapshot.isOnline) "Online" else "Offline Play Ready")
                        append("  •  ")
                        append(if (adSnapshot.isTestMode) "AdMob Test Mode" else "AdMob Live")
                        append("  •  ")
                        append(adSnapshot.consentState.label)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftIvory.copy(alpha = 0.9f),
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
    }
}
