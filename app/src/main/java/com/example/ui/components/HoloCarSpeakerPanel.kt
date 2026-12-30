package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SpeakerZone
import com.example.ui.theme.LocalHudPalette
import com.example.ui.theme.StatusConnected
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Scrollable right-hand DSP & car speaker fader/balance panel:
 * - Shows a top-down Škoda Octavia cabin silhouette with 4 clickable speaker icons (LP, PP, LZ, PZ)
 * - Drag the glowing acoustic crosshair anywhere inside the cabin to steer radio sound focus
 * - Includes quick seat presets (Všichni, Řidič, Vpředu, Vzadu) & direct link to hardware radio DSP
 */
@Composable
fun HoloCarSpeakerPanel(
    balanceX: Float,
    faderY: Float,
    mutedSpeakers: Set<SpeakerZone>,
    sourceLabel: String,
    onSetSoundStage: (balanceX: Float, faderY: Float) -> Unit,
    onFocusSpeaker: (SpeakerZone) -> Unit,
    onResetSoundStage: () -> Unit,
    onOpenSystemDsp: () -> Unit,
    onOpenPodofoPlayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    val scrollState = rememberScrollState()
    val balVal = (balanceX * 10f).roundToInt()
    val fadVal = (faderY * 10f).roundToInt()

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = palette.panelBg.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.38f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "REPRODUKTORY VOZU",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = palette.accent
                    )
                    Text(
                        text = "L/P ${if (balVal > 0) "+$balVal" else balVal} · P/Z ${if (fadVal > 0) "+$fadVal" else fadVal}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.bgDeep.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, palette.panelBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onResetSoundStage)
                        .testTag("speaker_reset_center")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.CenterFocusStrong,
                            contentDescription = "Vycentrovat zvuk",
                            tint = palette.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "STŘED",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                    }
                }
            }

            // Quick seating focus chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                val presets = listOf(
                    Triple("Všichni", 0f, 0f),
                    Triple("Řidič", -0.55f, 0.50f),
                    Triple("Vpředu", 0f, 0.72f),
                    Triple("Vzadu", 0f, -0.72f)
                )
                presets.forEach { (label, tx, ty) ->
                    val active = absDiff(balanceX, tx) < 0.14f && absDiff(faderY, ty) < 0.14f
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (active) palette.accent.copy(alpha = 0.25f)
                                else palette.bgDeep.copy(alpha = 0.50f)
                            )
                            .clickable { onSetSoundStage(tx, ty) }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 10.sp
                            ),
                            color = if (active) palette.accent else palette.textMuted,
                            maxLines = 1
                        )
                    }
                }
            }

            // Interactive top-down Škoda Octavia cabin + 4 clickable speaker icons + draggable focus point
            CarCabinSoundStage(
                balanceX = balanceX,
                faderY = faderY,
                mutedSpeakers = mutedSpeakers,
                onSetSoundStage = onSetSoundStage,
                onFocusSpeaker = onFocusSpeaker,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(232.dp)
            )

            // Bottom Podofo radio DSP integration actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF9C4DFF).copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, Color(0xFFC58AFF).copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenSystemDsp)
                        .testTag("open_system_dsp_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Tune,
                            contentDescription = "DSP Rádia",
                            tint = Color(0xFFC58AFF),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.size(5.dp))
                        Text(
                            text = "DSP RÁDIA",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.accent.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenPodofoPlayer)
                        .testTag("open_podofo_hw_btn")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = sourceLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.accent,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CarCabinSoundStage(
    balanceX: Float,
    faderY: Float,
    mutedSpeakers: Set<SpeakerZone>,
    onSetSoundStage: (Float, Float) -> Unit,
    onFocusSpeaker: (SpeakerZone) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    val density = LocalDensity.current
    var boxSize by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(palette.bgDeep.copy(alpha = 0.62f))
            .onSizeChanged { boxSize = it }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val (bx, fy) = offsetToSoundStage(offset, size)
                    onSetSoundStage(bx, fy)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val (bx, fy) = offsetToSoundStage(change.position, size)
                    onSetSoundStage(bx, fy)
                }
            }
            .testTag("car_speaker_soundstage"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f

            // Subtle crosshairs for balance/fader axes
            drawLine(
                color = palette.panelBorder.copy(alpha = 0.4f),
                start = Offset(cx, 12f),
                end = Offset(cx, h - 12f),
                strokeWidth = 1.5f
            )
            drawLine(
                color = palette.panelBorder.copy(alpha = 0.4f),
                start = Offset(20f, cy),
                end = Offset(w - 20f, cy),
                strokeWidth = 1.5f
            )

            // Top-down Škoda Octavia body silhouette
            val carW = w * 0.48f
            val carH = h * 0.84f
            val carLeft = cx - carW / 2f
            val carTop = cy - carH / 2f

            // Outer glowing chassis
            drawRoundRect(
                color = palette.accent.copy(alpha = 0.08f),
                topLeft = Offset(carLeft, carTop),
                size = Size(carW, carH),
                cornerRadius = CornerRadius(carW * 0.36f, carH * 0.16f)
            )
            drawRoundRect(
                color = palette.accent.copy(alpha = 0.55f),
                topLeft = Offset(carLeft, carTop),
                size = Size(carW, carH),
                cornerRadius = CornerRadius(carW * 0.36f, carH * 0.16f),
                style = Stroke(width = 2.4f)
            )

            // Windshield & rear window shapes
            val roofW = carW * 0.72f
            val roofLeft = cx - roofW / 2f
            val frontWindshield = Path().apply {
                moveTo(roofLeft - 4f, carTop + carH * 0.28f)
                lineTo(roofLeft + roofW + 4f, carTop + carH * 0.28f)
                lineTo(roofLeft + roofW, carTop + carH * 0.40f)
                lineTo(roofLeft, carTop + carH * 0.40f)
                close()
            }
            drawPath(frontWindshield, color = palette.accent.copy(alpha = 0.20f))

            val rearWindow = Path().apply {
                moveTo(roofLeft, carTop + carH * 0.67f)
                lineTo(roofLeft + roofW, carTop + carH * 0.67f)
                lineTo(roofLeft + roofW + 4f, carTop + carH * 0.78f)
                lineTo(roofLeft - 4f, carTop + carH * 0.78f)
                close()
            }
            drawPath(rearWindow, color = palette.accent.copy(alpha = 0.16f))

            // Side mirrors
            drawRoundRect(
                color = palette.accent.copy(alpha = 0.5f),
                topLeft = Offset(carLeft - 10f, carTop + carH * 0.30f),
                size = Size(10f, 16f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawRoundRect(
                color = palette.accent.copy(alpha = 0.5f),
                topLeft = Offset(carLeft + carW, carTop + carH * 0.30f),
                size = Size(10f, 16f),
                cornerRadius = CornerRadius(4f, 4f)
            )

            // Front headlight indicators (top = front of car)
            drawLine(
                color = StatusConnected.copy(alpha = 0.85f),
                start = Offset(carLeft + carW * 0.14f, carTop + 5f),
                end = Offset(carLeft + carW * 0.34f, carTop + 3f),
                strokeWidth = 3f
            )
            drawLine(
                color = StatusConnected.copy(alpha = 0.85f),
                start = Offset(carLeft + carW * 0.66f, carTop + 3f),
                end = Offset(carLeft + carW * 0.86f, carTop + 5f),
                strokeWidth = 3f
            )

            // Acoustic focus waves centered at (balanceX, faderY)
            val focusX = cx + balanceX * (carW * 0.42f)
            val focusY = cy - faderY * (carH * 0.34f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFC58AFF).copy(alpha = 0.48f),
                        palette.accent.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(focusX, focusY),
                    radius = carW * 0.72f
                ),
                radius = carW * 0.72f,
                center = Offset(focusX, focusY)
            )
            drawCircle(
                color = Color(0xFFC58AFF).copy(alpha = 0.45f),
                radius = 28f,
                center = Offset(focusX, focusY),
                style = Stroke(width = 1.6f)
            )
            drawCircle(
                color = Color(0xFFC58AFF),
                radius = 8f,
                center = Offset(focusX, focusY)
            )
            drawCircle(
                color = Color.White,
                radius = 3.5f,
                center = Offset(focusX, focusY)
            )
        }

        // 4 clickable Speaker Icons flanking the car cabin corners
        SpeakerIconButton(
            zone = SpeakerZone.FRONT_LEFT,
            intensity = speakerGain(SpeakerZone.FRONT_LEFT, balanceX, faderY, mutedSpeakers),
            onClick = { onFocusSpeaker(SpeakerZone.FRONT_LEFT) },
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 10.dp, top = 26.dp)
        )
        SpeakerIconButton(
            zone = SpeakerZone.FRONT_RIGHT,
            intensity = speakerGain(SpeakerZone.FRONT_RIGHT, balanceX, faderY, mutedSpeakers),
            onClick = { onFocusSpeaker(SpeakerZone.FRONT_RIGHT) },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 10.dp, top = 26.dp)
        )
        SpeakerIconButton(
            zone = SpeakerZone.REAR_LEFT,
            intensity = speakerGain(SpeakerZone.REAR_LEFT, balanceX, faderY, mutedSpeakers),
            onClick = { onFocusSpeaker(SpeakerZone.REAR_LEFT) },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 10.dp, bottom = 26.dp)
        )
        SpeakerIconButton(
            zone = SpeakerZone.REAR_RIGHT,
            intensity = speakerGain(SpeakerZone.REAR_RIGHT, balanceX, faderY, mutedSpeakers),
            onClick = { onFocusSpeaker(SpeakerZone.REAR_RIGHT) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 10.dp, bottom = 26.dp)
        )

        // Subtle direction label markers
        Text(
            text = "PŘEDEK",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 1.sp),
            color = palette.textMuted,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 4.dp)
        )
        Text(
            text = "ZADEK",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 1.sp),
            color = palette.textMuted,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 4.dp)
        )

        // Non-interactive accessibility cue dot position kept in sync via Canvas above;
        // silent empty offset helper avoids lint warning on unused density/boxSize if needed
        if (boxSize.width > 0 && boxSize.height > 0) {
            val dotPx = with(density) { 1.dp.toPx() }
            if (dotPx > 0f) {
                Box(
                    modifier = Modifier.offset {
                        IntOffset(0, 0)
                    }
                )
            }
        }
    }
}

@Composable
private fun SpeakerIconButton(
    zone: SpeakerZone,
    intensity: Int, // 0..100%
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    val strong = intensity >= 65
    val accent = if (strong) palette.accent else Color(0xFFC58AFF).copy(alpha = 0.72f)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("speaker_${zone.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = accent.copy(alpha = 0.14f + (intensity / 100f) * 0.24f),
            border = BorderStroke(if (strong) 1.5.dp else 1.dp, accent),
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = zone.labelCs,
                    tint = if (intensity > 20) accent else palette.textMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = "${zone.shortLabel} $intensity%",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            ),
            color = if (strong) palette.accent else palette.textMuted
        )
    }
}

private fun offsetToSoundStage(offset: Offset, size: IntSize): Pair<Float, Float> {
    if (size.width <= 0 || size.height <= 0) return 0f to 0f
    val cx = size.width / 2f
    val cy = size.height / 2f
    val bx = ((offset.x - cx) / (size.width * 0.22f)).coerceIn(-1f, 1f)
    val fy = -((offset.y - cy) / (size.height * 0.30f)).coerceIn(-1f, 1f)
    return bx to fy
}

private fun speakerGain(
    zone: SpeakerZone,
    balanceX: Float,
    faderY: Float,
    muted: Set<SpeakerZone>
): Int {
    if (muted.contains(zone)) return 0
    val dist = hypot((zone.targetX - balanceX).toDouble(), (zone.targetY - faderY).toDouble()).toFloat()
    val norm = (1f - dist / 2.2f).coerceIn(0.15f, 1f)
    return (norm * 100f).roundToInt()
}

private fun absDiff(a: Float, b: Float): Float = kotlin.math.abs(a - b)
