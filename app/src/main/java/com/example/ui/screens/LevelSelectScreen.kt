package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SavedProgress
import com.example.game.LevelCatalog
import com.example.game.LevelDefinition
import com.example.ui.components.CourtyardBackdrop
import com.example.ui.components.CurrencyPill
import com.example.ui.components.StarRow
import com.example.ui.theme.BrassTrim
import com.example.ui.theme.CourtyardDeep
import com.example.ui.theme.MarigoldOrange
import com.example.ui.theme.RoyalMaroon
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronLight
import com.example.ui.theme.SoftIvory
import com.example.ui.theme.WarmCream

@Composable
fun LevelSelectScreen(
    progress: SavedProgress,
    onSelectLevel: (LevelDefinition) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    CourtyardBackdrop(darkenAlpha = 0.42f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("levels_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = WarmCream
                        )
                    }
                    Text(
                        text = "Sweet Trail",
                        style = MaterialTheme.typography.headlineMedium,
                        color = SaffronLight
                    )
                }
                CurrencyPill(
                    icon = Icons.Rounded.MonetizationOn,
                    tint = SaffronLight,
                    value = progress.coins.toString()
                )
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 112.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(LevelCatalog.levels, key = { it.number }) { level ->
                    val unlocked = level.number <= progress.highestUnlockedLevel
                    val stars = progress.levelStars[level.number] ?: 0
                    LevelTile(
                        level = level,
                        unlocked = unlocked,
                        stars = stars,
                        onClick = { if (unlocked) onSelectLevel(level) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LevelTile(
    level: LevelDefinition,
    unlocked: Boolean,
    stars: Int,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (unlocked) RoyalMaroon.copy(alpha = 0.94f) else CourtyardDeep.copy(alpha = 0.72f),
        border = BorderStroke(
            width = if (unlocked) 2.dp else 1.dp,
            color = if (unlocked) BrassTrim else SoftIvory.copy(alpha = 0.25f)
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(enabled = unlocked, onClick = onClick)
            .testTag("level_tile_${level.number}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (unlocked) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.verticalGradient(listOf(SaffronLight, SaffronGold, MarigoldOrange))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = level.number.toString(),
                        style = MaterialTheme.typography.titleLarge,
                        color = CourtyardDeep
                    )
                }
                Text(
                    text = level.title,
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmCream,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                StarRow(earnedStars = stars, starSizeDp = 16)
            } else {
                Spacer(modifier = Modifier.height(6.dp))
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Locked level ${level.number}",
                    tint = SoftIvory.copy(alpha = 0.45f),
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = "Level ${level.number}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftIvory.copy(alpha = 0.45f)
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}
