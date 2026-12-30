package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.EqBandInfo
import com.example.ui.theme.LocalHudPalette
import kotlin.math.roundToInt

/**
 * Clean holographic vertical DSP equalizer columns (NO clunky horizontal sliders!).
 * Tap or gently drag vertically on any column to set that frequency band (-12..+12 dB).
 */
@Composable
fun HoloVerticalEqMatrix(
    bands: List<EqBandInfo>,
    onSetBandLevel: (index: Int, levelDb: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    val columnColors = listOf(
        Color(0xFF00F0FF), // 60Hz Cyan
        Color(0xFF3399FF), // 230Hz Blue
        Color(0xFF7B61FF), // 910Hz Indigo
        Color(0xFFBA55FF), // 3.6kHz Violet
        Color(0xFFFF4DA6)  // 14kHz Neon Rose
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        bands.forEachIndexed { idx, band ->
            val accent = columnColors.getOrElse(idx) { palette.accent }
            val normalized = ((band.levelDb + 12) / 24f).coerceIn(0f, 1f)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${if (band.levelDb > 0) "+" else ""}${band.levelDb}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    ),
                    color = accent
                )
                Spacer(Modifier.height(4.dp))

                // Interactive LED-segmented vertical hologram column
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.bgDeep.copy(alpha = 0.55f))
                        .pointerInput(band.index) {
                            detectTapGestures { offset ->
                                val h = size.height.coerceAtLeast(1)
                                val frac = (1f - (offset.y / h)).coerceIn(0f, 1f)
                                val db = ((frac * 24f) - 12f).roundToInt()
                                onSetBandLevel(band.index, db)
                            }
                        }
                        .pointerInput(band.index) {
                            detectVerticalDragGestures { change, _ ->
                                change.consume()
                                val h = size.height.coerceAtLeast(1)
                                val frac = (1f - (change.position.y / h)).coerceIn(0f, 1f)
                                val db = ((frac * 24f) - 12f).roundToInt()
                                onSetBandLevel(band.index, db)
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(5.dp)) {
                        val segments = 10
                        val gap = 4f
                        val segH = ((size.height - gap * (segments - 1)) / segments).coerceAtLeast(3f)
                        val activeCount = (normalized * segments).roundToInt()

                        for (s in 0 until segments) {
                            val fromBottom = segments - 1 - s
                            val isLit = fromBottom < activeCount
                            val y = s * (segH + gap)
                            val color = if (isLit) {
                                accent.copy(alpha = 0.60f + 0.40f * (fromBottom.toFloat() / segments))
                            } else {
                                palette.panelBorder.copy(alpha = 0.25f)
                            }
                            drawRoundRect(
                                brush = if (isLit) {
                                    Brush.horizontalGradient(listOf(color, Color.White.copy(alpha = 0.55f), color))
                                } else {
                                    Brush.horizontalGradient(listOf(color, color))
                                },
                                topLeft = Offset(0f, y),
                                size = Size(size.width, segH),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = band.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted
                )
            }
        }
    }
}

/**
 * Sleek holographic circular volume gauge with +/- step buttons (replaces standard slider).
 */
@Composable
fun HoloVolumeDial(
    volumePercent: Int,
    isMuted: Boolean,
    onVolumeDown: () -> Unit,
    onVolumeUp: () -> Unit,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    val ringColor = if (isMuted) Color(0xFFFF4D5A) else palette.accent

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = palette.bgDeep.copy(alpha = 0.6f),
            border = BorderStroke(1.dp, palette.panelBorder),
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onVolumeDown)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("−", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
            }
        }

        Spacer(Modifier.width(12.dp))

        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .clickable(onClick = onToggleMute),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(
                    color = palette.panelBorder.copy(alpha = 0.45f),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    style = Stroke(width = 5f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = ringColor,
                    startAngle = 135f,
                    sweepAngle = 270f * (volumePercent / 100f).coerceIn(0f, 1f),
                    useCenter = false,
                    style = Stroke(width = 5.5f, cap = StrokeCap.Round)
                )
            }
            Text(
                text = if (isMuted) "MUTE" else "$volumePercent%",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isMuted) ringColor else palette.textPrimary
            )
        }

        Spacer(Modifier.width(12.dp))

        Surface(
            shape = CircleShape,
            color = palette.bgDeep.copy(alpha = 0.6f),
            border = BorderStroke(1.dp, palette.panelBorder),
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onVolumeUp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("+", style = MaterialTheme.typography.headlineMedium, color = palette.accent)
            }
        }
    }
}
