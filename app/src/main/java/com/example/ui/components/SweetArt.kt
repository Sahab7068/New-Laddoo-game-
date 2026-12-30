package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.game.SpecialType
import com.example.game.SweetType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-gloss translucent Match-3 candy pieces styled with crisp highlights,
 * juicy inner rims, colorblind-friendly distinct silhouettes, and clear booster overlays.
 */
@Composable
fun SweetIcon(
    type: SweetType,
    special: SpecialType = SpecialType.NONE,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.43f

        // Crisp soft drop shadow underneath every candy piece
        drawOval(
            color = Color.Black.copy(alpha = 0.28f),
            topLeft = Offset(center.x - r * 0.78f, center.y + r * 0.65f),
            size = Size(r * 1.56f, r * 0.36f)
        )

        if (special == SpecialType.DIYA_COLOR_BOMB) {
            drawSprinkleColorBomb(center, r)
            return@Canvas
        }

        // Translucent wrapper aura for Wrapped Bomb candies
        if (special == SpecialType.WRAPPED_BOMB) {
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.85f), Color(0xFFFFF59D).copy(alpha = 0.35f)),
                    center = center,
                    radius = r * 1.18f
                ),
                topLeft = Offset(center.x - r * 1.06f, center.y - r * 1.06f),
                size = Size(r * 2.12f, r * 2.12f),
                cornerRadius = CornerRadius(r * 0.38f, r * 0.38f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.9f),
                topLeft = Offset(center.x - r * 1.02f, center.y - r * 1.02f),
                size = Size(r * 2.04f, r * 2.04f),
                cornerRadius = CornerRadius(r * 0.36f, r * 0.36f),
                style = Stroke(width = r * 0.12f)
            )
        }

        when (type) {
            SweetType.LADDOO -> drawYellowLemonDrop(center, r)
            SweetType.GULAB_JAMUN -> drawRedJellyBean(center, r)
            SweetType.PISTA_BARFI -> drawGreenPillowSquare(center, r)
            SweetType.ROSE_KATLI -> drawPurpleFlowerCluster(center, r)
            SweetType.COCONUT_MODAK -> drawBlueCandySphere(center, r)
            SweetType.MANGO_JALEBI -> drawOrangeLozengeOval(center, r)
        }

        // Crisp glossy white candy stripes for Striped Boosters
        when (special) {
            SpecialType.STRIPED_HORIZONTAL -> {
                val h = r * 0.18f
                listOf(-0.46f, 0f, 0.46f).forEach { oy ->
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.92f),
                        topLeft = Offset(center.x - r * 0.88f, center.y + oy * r - h / 2f),
                        size = Size(r * 1.76f, h),
                        cornerRadius = CornerRadius(h, h)
                    )
                }
            }
            SpecialType.STRIPED_VERTICAL -> {
                val w = r * 0.18f
                listOf(-0.46f, 0f, 0.46f).forEach { ox ->
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.92f),
                        topLeft = Offset(center.x + ox * r - w / 2f, center.y - r * 0.88f),
                        size = Size(w, r * 1.76f),
                        cornerRadius = CornerRadius(w, w)
                    )
                }
            }
            else -> Unit
        }
    }
}

private fun DrawScope.drawYellowLemonDrop(center: Offset, r: Float) {
    val drop = Path().apply {
        moveTo(center.x, center.y - r * 1.02f)
        cubicTo(
            center.x + r * 0.56f, center.y - r * 0.25f,
            center.x + r * 0.92f, center.y + r * 0.22f,
            center.x + r * 0.72f, center.y + r * 0.68f
        )
        quadraticTo(center.x, center.y + r * 1.12f, center.x - r * 0.72f, center.y + r * 0.68f)
        cubicTo(
            center.x - r * 0.92f, center.y + r * 0.22f,
            center.x - r * 0.56f, center.y - r * 0.25f,
            center.x, center.y - r * 1.02f
        )
        close()
    }
    drawPath(
        path = drop,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFF59D), Color(0xFFFFD600), Color(0xFFF59E0B), Color(0xFFB45309)),
            center = Offset(center.x - r * 0.18f, center.y - r * 0.18f),
            radius = r * 1.45f
        )
    )
    // Glossy inner rim
    val inner = Path().apply {
        moveTo(center.x, center.y - r * 0.66f)
        cubicTo(
            center.x + r * 0.36f, center.y - r * 0.14f,
            center.x + r * 0.56f, center.y + r * 0.22f,
            center.x + r * 0.44f, center.y + r * 0.52f
        )
        quadraticTo(center.x, center.y + r * 0.78f, center.x - r * 0.44f, center.y + r * 0.52f)
        cubicTo(
            center.x - r * 0.56f, center.y + r * 0.22f,
            center.x - r * 0.36f, center.y - r * 0.14f,
            center.x, center.y - r * 0.66f
        )
        close()
    }
    drawPath(inner, color = Color(0xFFFFFDE7).copy(alpha = 0.42f), style = Stroke(width = r * 0.1f))
    // Curved white shine
    drawArc(
        color = Color.White.copy(alpha = 0.85f),
        startAngle = 210f,
        sweepAngle = 55f,
        useCenter = false,
        topLeft = Offset(center.x - r * 0.46f, center.y - r * 0.42f),
        size = Size(r * 0.62f, r * 0.88f),
        style = Stroke(width = r * 0.12f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawRedJellyBean(center: Offset, r: Float) {
    rotate(degrees = -34f, pivot = center) {
        val bean = Path().apply {
            moveTo(center.x - r * 0.92f, center.y - r * 0.08f)
            cubicTo(
                center.x - r * 0.88f, center.y - r * 0.68f,
                center.x + r * 0.88f, center.y - r * 0.68f,
                center.x + r * 0.92f, center.y - r * 0.05f
            )
            cubicTo(
                center.x + r * 0.92f, center.y + r * 0.62f,
                center.x + r * 0.28f, center.y + r * 0.66f,
                center.x, center.y + r * 0.38f
            )
            cubicTo(
                center.x - r * 0.28f, center.y + r * 0.66f,
                center.x - r * 0.92f, center.y + r * 0.62f,
                center.x - r * 0.92f, center.y - r * 0.08f
            )
            close()
        }
        drawPath(
            path = bean,
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFF8A80), Color(0xFFEF1D1D), Color(0xFFB71C1C), Color(0xFF7F0000)),
                center = Offset(center.x - r * 0.25f, center.y - r * 0.3f),
                radius = r * 1.45f
            )
        )
        drawPath(bean, color = Color(0xFFFFCDD2).copy(alpha = 0.25f), style = Stroke(width = r * 0.06f))
        // Glossy bean highlight
        drawOval(
            color = Color.White.copy(alpha = 0.72f),
            topLeft = Offset(center.x - r * 0.56f, center.y - r * 0.36f),
            size = Size(r * 0.68f, r * 0.2f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.82f),
            radius = r * 0.09f,
            center = Offset(center.x + r * 0.32f, center.y - r * 0.24f)
        )
    }
}

private fun DrawScope.drawGreenPillowSquare(center: Offset, r: Float) {
    val pillow = Path().apply {
        moveTo(center.x - r * 0.78f, center.y - r * 0.84f)
        quadraticTo(center.x, center.y - r * 0.72f, center.x + r * 0.78f, center.y - r * 0.84f)
        quadraticTo(center.x + r * 0.9f, center.y - r * 0.74f, center.x + r * 0.86f, center.y)
        quadraticTo(center.x + r * 0.9f, center.y + r * 0.74f, center.x + r * 0.78f, center.y + r * 0.84f)
        quadraticTo(center.x, center.y + r * 0.76f, center.x - r * 0.78f, center.y + r * 0.84f)
        quadraticTo(center.x - r * 0.9f, center.y + r * 0.74f, center.x - r * 0.86f, center.y)
        quadraticTo(center.x - r * 0.9f, center.y - r * 0.74f, center.x - r * 0.78f, center.y - r * 0.84f)
        close()
    }
    drawPath(
        path = pillow,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF9BFF3E), Color(0xFF34C715), Color(0xFF15803D), Color(0xFF0A4D1E)),
            startY = center.y - r,
            endY = center.y + r
        )
    )
    drawPath(pillow, color = Color(0xFFDCFCE7).copy(alpha = 0.42f), style = Stroke(width = r * 0.08f))
    // Top glossy strip
    drawRoundRect(
        color = Color.White.copy(alpha = 0.56f),
        topLeft = Offset(center.x - r * 0.58f, center.y - r * 0.62f),
        size = Size(r * 1.16f, r * 0.2f),
        cornerRadius = CornerRadius(r * 0.12f, r * 0.12f)
    )
}

private fun DrawScope.drawPurpleFlowerCluster(center: Offset, r: Float) {
    val petalCount = 6
    val petalRadius = r * 0.44f
    val ringDist = r * 0.5f

    // Base shadow body
    drawCircle(
        color = Color(0xFF6B21A8),
        radius = r * 0.88f,
        center = center
    )
    for (i in 0 until petalCount) {
        val angle = i * (2.0 * PI / petalCount)
        val px = center.x + (ringDist * cos(angle)).toFloat()
        val py = center.y + (ringDist * sin(angle)).toFloat()
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFF0ABFC), Color(0xFFC026D3), Color(0xFF7E22CE)),
                center = Offset(px - petalRadius * 0.22f, py - petalRadius * 0.22f),
                radius = petalRadius * 1.35f
            ),
            radius = petalRadius,
            center = Offset(px, py)
        )
    }
    // Glossy flower center
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFDF4FF), Color(0xFFD946EF), Color(0xFF9333EA)),
            center = Offset(center.x - r * 0.14f, center.y - r * 0.14f),
            radius = r * 0.55f
        ),
        radius = r * 0.42f,
        center = center
    )
    // Specular sparkles
    drawCircle(
        color = Color.White.copy(alpha = 0.78f),
        radius = r * 0.13f,
        center = Offset(center.x - r * 0.36f, center.y - r * 0.38f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.55f),
        radius = r * 0.08f,
        center = Offset(center.x + r * 0.3f, center.y - r * 0.25f)
    )
}

private fun DrawScope.drawBlueCandySphere(center: Offset, r: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF93C5FD), Color(0xFF2563EB), Color(0xFF1D4ED8), Color(0xFF1E3A8A)),
            center = Offset(center.x - r * 0.28f, center.y - r * 0.34f),
            radius = r * 1.48f
        ),
        radius = r * 0.94f,
        center = center
    )
    // Equatorial candy ridge
    drawArc(
        color = Color(0xFFBFDBFE).copy(alpha = 0.55f),
        startAngle = 10f,
        sweepAngle = 160f,
        useCenter = false,
        topLeft = Offset(center.x - r * 0.92f, center.y - r * 0.24f),
        size = Size(r * 1.84f, r * 0.5f),
        style = Stroke(width = r * 0.1f, cap = StrokeCap.Round)
    )
    // Bright dome specular highlight
    drawOval(
        color = Color.White.copy(alpha = 0.78f),
        topLeft = Offset(center.x - r * 0.48f, center.y - r * 0.68f),
        size = Size(r * 0.64f, r * 0.32f)
    )
}

private fun DrawScope.drawOrangeLozengeOval(center: Offset, r: Float) {
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFED7AA), Color(0xFFFF8C00), Color(0xFFEA580C), Color(0xFF9A3412)),
            center = Offset(center.x - r * 0.2f, center.y - r * 0.26f),
            radius = r * 1.45f
        ),
        topLeft = Offset(center.x - r * 0.74f, center.y - r * 0.98f),
        size = Size(r * 1.48f, r * 1.96f)
    )
    // Inner translucent lozenge indentation
    drawOval(
        color = Color(0xFFFFEDD5).copy(alpha = 0.45f),
        topLeft = Offset(center.x - r * 0.42f, center.y - r * 0.64f),
        size = Size(r * 0.84f, r * 1.28f),
        style = Stroke(width = r * 0.1f)
    )
    // Crisp specular shine
    drawArc(
        color = Color.White.copy(alpha = 0.8f),
        startAngle = 200f,
        sweepAngle = 70f,
        useCenter = false,
        topLeft = Offset(center.x - r * 0.54f, center.y - r * 0.78f),
        size = Size(r * 0.68f, r * 1.0f),
        style = Stroke(width = r * 0.11f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawSprinkleColorBomb(center: Offset, r: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF6D4C41), Color(0xFF3E2723), Color(0xFF1B0F0B)),
            center = Offset(center.x - r * 0.28f, center.y - r * 0.3f),
            radius = r * 1.45f
        ),
        radius = r * 0.96f,
        center = center
    )
    // Colorful sugar sprinkles dusted all over the chocolate sphere
    val sprinkles = listOf(
        Triple(Offset(-0.48f, -0.35f), Color(0xFFFFEB3B), 25f),
        Triple(Offset(0.05f, -0.62f), Color(0xFF40C4FF), -15f),
        Triple(Offset(0.48f, -0.28f), Color(0xFFFF5252), 40f),
        Triple(Offset(-0.18f, -0.05f), Color(0xFFFFFFFF), -35f),
        Triple(Offset(0.28f, 0.18f), Color(0xFF69F0AE), 12f),
        Triple(Offset(-0.52f, 0.28f), Color(0xFFE040FB), -50f),
        Triple(Offset(-0.08f, 0.52f), Color(0xFFFFAB40), 30f),
        Triple(Offset(0.45f, 0.52f), Color(0xFF40C4FF), -20f),
        Triple(Offset(0.0f, 0.22f), Color(0xFFFFEB3B), 60f)
    )
    sprinkles.forEach { (off, color, deg) ->
        val px = center.x + off.x * r
        val py = center.y + off.y * r
        rotate(degrees = deg, pivot = Offset(px, py)) {
            drawRoundRect(
                color = color,
                topLeft = Offset(px - r * 0.14f, py - r * 0.075f),
                size = Size(r * 0.28f, r * 0.15f),
                cornerRadius = CornerRadius(r * 0.08f, r * 0.08f)
            )
        }
    }
    drawCircle(
        color = Color.White.copy(alpha = 0.45f),
        radius = r * 0.18f,
        center = Offset(center.x - r * 0.36f, center.y - r * 0.4f)
    )
}
