package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import com.example.ui.theme.LocalHudPalette

@Composable
fun HudBackground(
    speedKmh: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val palette = LocalHudPalette.current
    val transition = rememberInfiniteTransition(label = "hud_bg")
    val sweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scan_sweep"
    )
    val roadPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (speedKmh > 20) (1800 - (speedKmh * 8)).coerceIn(450, 1800) else 3200,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "road_phase"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Base atmospheric gradient
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        palette.bgDeep,
                        palette.bgGradientEnd,
                        palette.bgDeep
                    )
                )
            )

            // Subtle radial spotlight behind center hologram car
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = if (palette.isDark) 0.16f else 0.10f),
                        palette.accentSecondary.copy(alpha = if (palette.isDark) 0.06f else 0.03f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.46f),
                    radius = maxOf(w, h) * 0.48f
                ),
                center = Offset(w * 0.5f, h * 0.46f),
                radius = maxOf(w, h) * 0.48f
            )

            // Fine cockpit perspective floor grid
            val horizonY = h * 0.62f
            val vpX = w * 0.5f
            val rayCount = 12
            for (i in 0..rayCount) {
                val frac = i.toFloat() / rayCount
                val bottomX = -w * 0.15f + (w * 1.3f * frac)
                drawLine(
                    color = palette.gridLine,
                    start = Offset(vpX + (bottomX - vpX) * 0.18f, horizonY),
                    end = Offset(bottomX, h),
                    strokeWidth = 1.2f
                )
            }
            val horizLines = 6
            for (i in 0 until horizLines) {
                val p = ((i.toFloat() / horizLines) + (if (speedKmh > 0) roadPhase else 0f) / horizLines) % 1f
                val curved = p * p
                val y = horizonY + (h - horizonY) * curved
                drawLine(
                    color = palette.gridLine.copy(alpha = palette.gridLine.alpha * (0.35f + curved)),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1f + curved
                )
            }

            // Corner HUD framing brackets
            val m = 18f
            val len = 34f
            val cornerColor = palette.accent.copy(alpha = 0.45f)
            val cornerPath = Path().apply {
                // Top-left
                moveTo(m, m + len); lineTo(m, m); lineTo(m + len, m)
                // Top-right
                moveTo(w - m - len, m); lineTo(w - m, m); lineTo(w - m, m + len)
                // Bottom-left
                moveTo(m, h - m - len); lineTo(m, h - m); lineTo(m + len, h - m)
                // Bottom-right
                moveTo(w - m - len, h - m); lineTo(w - m, h - m); lineTo(w - m, h - m - len)
            }
            drawPath(
                path = cornerPath,
                color = cornerColor,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.2f)
            )

            // Gentle ambient radar scan line
            val scanY = h * sweep
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        palette.accent.copy(alpha = 0.10f),
                        palette.accent.copy(alpha = 0.22f),
                        palette.accent.copy(alpha = 0.10f),
                        Color.Transparent
                    )
                ),
                start = Offset(0f, scanY),
                end = Offset(w, scanY),
                strokeWidth = 2f
            )
        }
        content()
    }
}
