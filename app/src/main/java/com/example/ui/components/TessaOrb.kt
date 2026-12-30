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
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.TessaUiState
import com.example.ui.theme.LocalHudPalette
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun TessaOrb(
    state: TessaUiState,
    amplitude: Float = 0f,
    size: Dp = 112.dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    val active = state is TessaUiState.Listening ||
        state is TessaUiState.Thinking ||
        state is TessaUiState.Streaming ||
        state is TessaUiState.Speaking

    val transition = rememberInfiniteTransition(label = "tessa_orb")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (active) 1400 else 3800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (active) 750 else 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    val coreColor = when (state) {
        is TessaUiState.Listening -> Color(0xFF4CF0FF)
        is TessaUiState.Thinking -> Color(0xFF7B8BFF)
        is TessaUiState.Speaking -> Color(0xFF3BF0B8)
        is TessaUiState.Streaming -> Color(0xFF56E6FF)
        is TessaUiState.Error -> Color(0xFFFF5C6C)
        is TessaUiState.Idle -> palette.accent
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val baseR = minOf(w, h) * 0.42f * (if (active) pulse else (0.94f + (pulse - 0.88f) * 0.35f))

            // Outer ambient halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        coreColor.copy(alpha = if (active) 0.42f else 0.22f),
                        palette.accentSecondary.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = minOf(w, h) * 0.50f
                ),
                center = Offset(cx, cy),
                radius = minOf(w, h) * 0.50f
            )

            // Outer segmented telemetry ring
            drawCircle(
                color = coreColor.copy(alpha = 0.38f),
                center = Offset(cx, cy),
                radius = baseR * 1.06f,
                style = Stroke(width = 2f)
            )
            drawArc(
                color = coreColor,
                startAngle = (phase * 57.3f) % 360f,
                sweepAngle = 70f,
                useCenter = false,
                topLeft = Offset(cx - baseR * 1.12f, cy - baseR * 1.12f),
                size = androidx.compose.ui.geometry.Size(baseR * 2.24f, baseR * 2.24f),
                style = Stroke(width = 3.2f, cap = StrokeCap.Round)
            )
            drawArc(
                color = palette.accentSecondary.copy(alpha = 0.85f),
                startAngle = ((phase * 57.3f) + 180f) % 360f,
                sweepAngle = 55f,
                useCenter = false,
                topLeft = Offset(cx - baseR * 1.12f, cy - baseR * 1.12f),
                size = androidx.compose.ui.geometry.Size(baseR * 2.24f, baseR * 2.24f),
                style = Stroke(width = 2.6f, cap = StrokeCap.Round)
            )

            // Inner glowing core circle
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        coreColor.copy(alpha = 0.32f),
                        palette.bgDeep.copy(alpha = 0.88f)
                    ),
                    center = Offset(cx, cy),
                    radius = baseR
                ),
                center = Offset(cx, cy),
                radius = baseR
            )

            // Three flowing voice waveform ribbons inspired by user's AI assistant video
            val waveHeight = baseR * (if (active) 0.34f + amplitude * 0.25f else 0.16f)
            val waves = listOf(
                Triple(1.0f, 0f, coreColor),
                Triple(0.75f, 1.3f, Color(0xFF6EF5D8).copy(alpha = 0.85f)),
                Triple(0.55f, 2.5f, palette.accentSecondary.copy(alpha = 0.8f))
            )
            waves.forEach { (scale, offsetPhase, color) ->
                val path = Path()
                val startX = cx - baseR * 0.78f
                val endX = cx + baseR * 0.78f
                val steps = 36
                for (i in 0..steps) {
                    val t = i.toFloat() / steps
                    val x = startX + (endX - startX) * t
                    val envelope = sin(t * PI).toFloat()
                    val y = cy + sin((t * 3.5f * PI + phase + offsetPhase).toDouble()).toFloat() * waveHeight * scale * envelope
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(width = if (scale == 1f) 3.4f else 2.2f, cap = StrokeCap.Round)
                )
            }
        }
    }
}
