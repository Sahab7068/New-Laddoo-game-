package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LaddooColorScheme = darkColorScheme(
    primary = SaffronGold,
    onPrimary = EspressoText,
    primaryContainer = SaffronDeep,
    onPrimaryContainer = WarmCream,
    secondary = PistaEmerald,
    onSecondary = CourtyardDeep,
    secondaryContainer = PistaDeep,
    onSecondaryContainer = WarmCream,
    tertiary = RoseGulab,
    onTertiary = WarmCream,
    background = CourtyardPlum,
    onBackground = WarmCream,
    surface = RoyalMaroon,
    onSurface = WarmCream,
    surfaceVariant = ColorTokens.CardSurface,
    onSurfaceVariant = SoftIvory,
    outline = BrassTrim,
    error = ErrorCrimson,
    onError = WarmCream
)

private object ColorTokens {
    val CardSurface = androidx.compose.ui.graphics.Color(0xFF4E1522)
}

val LaddooShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun LaddooBlastTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LaddooColorScheme,
        typography = LaddooTypography,
        shapes = LaddooShapes,
        content = content
    )
}
