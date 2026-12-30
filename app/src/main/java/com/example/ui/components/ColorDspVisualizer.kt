package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Multi-color holographic DSP spectrum equalizer visualizer for the Music Hub and Radio screen.
 * Reacts to active playback state and shapes bar energy profile using the selected EQ bands.
 */
@Composable
fun ColorDspVisualizer(
    isPlaying: Boolean,
    bandLevelsDb: List<Int>,
    height: Dp = 66.dp,
    barCount: Int = 18,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "dsp_viz")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dsp_phase"
    )
    val energy by transition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dsp_energy"
    )

    val rainbowStops = listOf(
        Color(0xFF00F0FF), // Cyan
        Color(0xFF338BFF), // Electric Blue
        Color(0xFF9C4DFF), // Violet
        Color(0xFFFF3DA5), // Neon Magenta
        Color(0xFFFFB020), // Amber
        Color(0xFF2EE59D)  // Emerald
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val w = size.width
        val h = size.height
        val baseline = h * 0.74f
        val gap = 3.5f
        val barWidth = ((w - gap * (barCount - 1)) / barCount).coerceAtLeast(3f)

        // Subtle baseline glow
        drawLine(
            brush = Brush.horizontalGradient(rainbowStops),
            start = Offset(0f, baseline),
            end = Offset(w, baseline),
            strokeWidth = 1.4f,
            alpha = 0.55f
        )

        for (i in 0 until barCount) {
            val frac = i.toFloat() / (barCount - 1).coerceAtLeast(1)
            val eqIdx = ((frac * (bandLevelsDb.size - 1)).toInt()).coerceIn(0, (bandLevelsDb.size - 1).coerceAtLeast(0))
            val eqBoost = if (bandLevelsDb.isNotEmpty()) {
                ((bandLevelsDb[eqIdx] + 12) / 24f).coerceIn(0.25f, 1.0f)
            } else {
                0.65f
            }

            val wave = abs(
                sin((phase + i * 0.58f).toDouble()).toFloat() * 0.65f +
                    sin((phase * 1.9f - i * 0.42f).toDouble()).toFloat() * 0.35f
            )

            val barFrac = if (isPlaying) {
                (0.18f + wave * eqBoost * energy * 0.85f).coerceIn(0.12f, 0.98f)
            } else {
                0.08f
            }

            val barH = baseline * barFrac
            val x = i * (barWidth + gap)
            val y = baseline - barH

            val barColor = interpolateSpectrum(rainbowStops, frac)
            val topColor = Color.White.copy(alpha = 0.85f)

            // Main luminous bar
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(topColor, barColor, barColor.copy(alpha = 0.45f)),
                    startY = y,
                    endY = baseline
                ),
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )

            // Holographic mirror reflection underneath baseline
            val reflectH = (h - baseline) * barFrac * 0.82f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(barColor.copy(alpha = 0.35f), Color.Transparent),
                    startY = baseline + 2f,
                    endY = baseline + 2f + reflectH
                ),
                topLeft = Offset(x, baseline + 2f),
                size = Size(barWidth, reflectH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

private fun interpolateSpectrum(colors: List<Color>, fraction: Float): Color {
    val clamped = fraction.coerceIn(0f, 1f)
    val scaled = clamped * (colors.size - 1)
    val i = scaled.toInt().coerceIn(0, colors.size - 2)
    val t = scaled - i
    val c1 = colors[i]
    val c2 = colors[i + 1]
    return Color(
        red = c1.red + (c2.red - c1.red) * t,
        green = c1.green + (c2.green - c1.green) * t,
        blue = c1.blue + (c2.blue - c1.blue) * t,
        alpha = 1f
    )
}
