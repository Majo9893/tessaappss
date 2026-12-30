package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CenterStageMode
import com.example.data.GpsPoint
import com.example.data.SpeedLimitZone
import com.example.ui.theme.LocalHudPalette
import com.example.ui.theme.StatusConnected
import com.example.ui.theme.StatusWarning
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val OCTAVIA_ANGLES = listOf(0, 45, 90, 135, 180, 225, 270, 315)

private fun drawableForAngle(deg: Int): Int = when (deg) {
    0 -> R.drawable.octavia_angle_0
    45 -> R.drawable.octavia_angle_45
    90 -> R.drawable.octavia_angle_90
    135 -> R.drawable.octavia_angle_135
    180 -> R.drawable.octavia_angle_180
    225 -> R.drawable.octavia_angle_225
    270 -> R.drawable.octavia_angle_270
    else -> R.drawable.octavia_angle_315
}

/**
 * Center hero stage for Podofo 1024×600 cockpit:
 * - KNIGHT_RIDER_360: Auto-rotating 360° Škoda Octavia hologram + Knight Rider red scanner
 * - GPS_DRIVE_RADAR: Tesla-style live vector map with houses/buildings/trees flanking the road
 *   and centered km/h readout colored by Czech speed limits (Obec 50 / Mimo 90 / Dálnice 130)
 */
@Composable
fun OctaviaHeroStage(
    speedKmh: Int,
    tripDistanceKm: Float,
    bearingDegrees: Float,
    compassDirectionCs: String,
    gpsTrack: List<GpsPoint>,
    stageMode: CenterStageMode,
    speedLimitZone: SpeedLimitZone,
    isDemoPreview: Boolean,
    gpsConnected: Boolean,
    speedEffectEnabled: Boolean = true,
    speedTextEnabled: Boolean = true,
    adasEnabled: Boolean = false,
    tpmsEnabled: Boolean = false,
    onSelectMode: (CenterStageMode) -> Unit,
    onCycleSpeedLimitZone: () -> Unit,
    onTapCar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top header: Speed on left for 360° mode, mode switchers cleanly on right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (stageMode == CenterStageMode.GPS_DRIVE_RADAR) {
                Arrangement.End
            } else {
                Arrangement.SpaceBetween
            }
        ) {
            if (stageMode != CenterStageMode.GPS_DRIVE_RADAR) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = speedKmh.toString(),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 42.sp,
                            lineHeight = 44.sp
                        ),
                        color = palette.textPrimary
                    )
                    Spacer(Modifier.width(6.dp))
                    Column(modifier = Modifier.padding(bottom = 5.dp)) {
                        Text(
                            text = "km/h",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                            color = palette.accent
                        )
                        Text(
                            text = if (isDemoPreview) "DEMO · ${String.format("%.1f", tripDistanceKm)} km"
                            else if (gpsConnected) "$compassDirectionCs · ${String.format("%.1f", tripDistanceKm)} km"
                            else "${String.format("%.1f", tripDistanceKm)} km",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDemoPreview) StatusWarning else palette.textMuted
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CenterStageMode.entries.forEach { mode ->
                    val selected = stageMode == mode
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) palette.accent.copy(alpha = 0.24f) else palette.panelBg,
                        border = BorderStroke(1.dp, if (selected) palette.accent else palette.panelBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectMode(mode) }
                            .testTag("stage_mode_${mode.name.lowercase()}")
                    ) {
                        Text(
                            text = mode.labelCs,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = if (selected) palette.accent else palette.textMuted,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Main Animated Center Stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clickable(onClick = onTapCar),
            contentAlignment = Alignment.Center
        ) {
            when (stageMode) {
                CenterStageMode.KNIGHT_RIDER_360 -> KnightRider360Stage(speedKmh = speedKmh)
                CenterStageMode.GPS_DRIVE_RADAR -> GpsDriveRadarStage(
                    speedKmh = speedKmh,
                    tripDistanceKm = tripDistanceKm,
                    bearingDegrees = bearingDegrees,
                    compassDirectionCs = compassDirectionCs,
                    gpsTrack = gpsTrack,
                    speedLimitZone = speedLimitZone,
                    gpsConnected = gpsConnected,
                    isDemoPreview = isDemoPreview,
                    speedEffectEnabled = speedEffectEnabled,
                    speedTextEnabled = speedTextEnabled,
                    adasEnabled = adasEnabled,
                    tpmsEnabled = tpmsEnabled,
                    onCycleSpeedLimitZone = onCycleSpeedLimitZone
                )
            }
        }
    }
}

@Composable
private fun KnightRider360Stage(speedKmh: Int) {
    val palette = LocalHudPalette.current
    val transition = rememberInfiniteTransition(label = "kitt_360")

    val spinFloat by transition.animateFloat(
        initialValue = 0f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (speedKmh > 25) 7500 else 12000,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin_360"
    )
    val kittSweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "kitt_sweep"
    )
    val scanProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "chassis_scan"
    )

    val angleIndex = (spinFloat.toInt() % 8).coerceIn(0, 7)
    val currentDeg = OCTAVIA_ANGLES[angleIndex]
    val kittRed = Color(0xFFFF2A3C)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxSize()
        ) {
            val cx = size.width / 2f
            val cy = size.height * 0.72f
            val rx = size.width * 0.43f
            val ry = size.height * 0.19f

            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = 0.24f),
                        palette.accentSecondary.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = rx
                ),
                topLeft = Offset(cx - rx, cy - ry * 1.4f),
                size = Size(rx * 2f, ry * 2.8f)
            )

            drawOval(
                color = palette.accent.copy(alpha = 0.28f),
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = 2.2f)
            )
            drawArc(
                color = palette.accent,
                startAngle = currentDeg.toFloat() - 25f,
                sweepAngle = 50f,
                useCenter = false,
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = 4.5f, cap = StrokeCap.Round)
            )
            drawArc(
                color = StatusConnected.copy(alpha = 0.65f),
                startAngle = (spinFloat * 45f + 180f) % 360f,
                sweepAngle = 40f,
                useCenter = false,
                topLeft = Offset(cx - rx * 0.84f, cy - ry * 0.82f),
                size = Size(rx * 1.68f, ry * 1.64f),
                style = Stroke(width = 3f, cap = StrokeCap.Round)
            )

            val scanX = size.width * (0.14f + scanProgress * 0.72f)
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        palette.accent.copy(alpha = 0.55f),
                        Color.Transparent
                    )
                ),
                start = Offset(scanX, size.height * 0.08f),
                end = Offset(scanX, size.height * 0.82f),
                strokeWidth = 2.5f
            )
        }

        Crossfade(
            targetState = currentDeg,
            animationSpec = tween(durationMillis = 360),
            label = "octavia_angle_cf",
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 26.dp, top = 4.dp)
        ) { deg ->
            Image(
                painter = painterResource(id = drawableForAngle(deg)),
                contentDescription = stringResource(R.string.cd_car_model),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth(0.58f)
                .height(14.dp)
                .align(Alignment.BottomCenter)
                .padding(bottom = 4.dp)
        ) {
            val segments = 9
            val segW = size.width / segments
            val activePos = kittSweep * (segments - 1)
            for (i in 0 until segments) {
                val dist = abs(i - activePos)
                val alpha = (1f - dist * 0.34f).coerceIn(0.10f, 1f)
                val color = if (dist < 1.5f) kittRed else kittRed.copy(alpha = alpha)
                drawRoundRect(
                    color = color,
                    topLeft = Offset(i * segW + 2f, 2f),
                    size = Size(segW - 4f, size.height - 4f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 10.dp, bottom = 20.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(palette.bgDeep.copy(alpha = 0.72f))
                .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SKEN ${currentDeg}° · OK",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.accent
            )
        }
    }
}

/**
 * Realistic City-Cruise GPS Driving Boulevard:
 * - Uses photorealistic cropped glass-skyscraper boulevard highway backdrop with subtle motion zoom
 * - Overlays animated perspective road dashes, wet-asphalt reflections, speed streaks & taillight glow
 * - Slightly more compact Škoda Octavia Mk1 rear-view cutout showing more road ahead
 * - Speed km/h readout positioned cleanly higher in the sky area (color-reactive to 50/90/130 limits)
 */
@Composable
private fun GpsDriveRadarStage(
    speedKmh: Int,
    tripDistanceKm: Float,
    bearingDegrees: Float,
    compassDirectionCs: String,
    gpsTrack: List<GpsPoint>,
    speedLimitZone: SpeedLimitZone,
    gpsConnected: Boolean,
    isDemoPreview: Boolean,
    speedEffectEnabled: Boolean,
    speedTextEnabled: Boolean,
    adasEnabled: Boolean,
    tpmsEnabled: Boolean,
    onCycleSpeedLimitZone: () -> Unit
) {
    val palette = LocalHudPalette.current
    val transition = rememberInfiniteTransition(label = "city_cruise_real")

    val roadScroll by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (speedKmh > 6) (1450 - speedKmh * 8).coerceIn(220, 1450) else 2800,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "road_scroll_real"
    )
    val streakPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (speedKmh > 40) 460 else 950, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "speed_streaks_real"
    )
    val roadBreath by transition.animateFloat(
        initialValue = 1.01f,
        targetValue = if (speedKmh > 15) 1.065f else 1.025f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (speedKmh > 45) 1400 else 3000,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "road_zoom_breath"
    )
    val subtleSway by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "car_sway_real"
    )

    val effectiveLimit = when (speedLimitZone) {
        SpeedLimitZone.AUTO -> when {
            speedKmh <= 60 -> 50
            speedKmh <= 105 -> 90
            else -> 130
        }
        else -> speedLimitZone.limitKmh
    }
    val overLimit = speedKmh > effectiveLimit
    val nearLimit = speedKmh in (effectiveLimit - 5)..effectiveLimit
    val speedColor = when {
        overLimit -> Color(0xFFFF2F43)
        nearLimit -> Color(0xFFFFC145)
        else -> Color(0xFFFFFFFF)
    }
    val laneGlow = if (overLimit) Color(0xFFFF3B4D) else Color(0xFF39E8FF)
    val swayPx = if (speedKmh > 8) subtleSway * 4.5f else 0f
    // Cool midnight color matrix so the boulevard photo reads cleanly as Night Mode
    val nightColorFilter = remember {
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.34f, 0f,    0f,    0f, -10f,
                    0f,    0.42f, 0f,    0f, -4f,
                    0f,    0f,    0.72f, 0f, 18f,
                    0f,    0f,    0f,    1f, 0f
                )
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF020814))
    ) {
        // 1. Night-Mode photorealistic boulevard road & glass skyscrapers backdrop with subtle speed zoom
        Image(
            painter = painterResource(id = R.drawable.octavia_city_boulevard_clean),
            contentDescription = "Noční dálniční scenérie",
            contentScale = ContentScale.Crop,
            colorFilter = nightColorFilter,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = if (speedEffectEnabled) roadBreath else 1.01f,
                    scaleY = if (speedEffectEnabled) roadBreath else 1.01f,
                    translationX = if (gpsConnected) ((bearingDegrees % 360f) - 180f) * 0.05f else 0f
                )
        )

        // 2. Night atmospheric overlay + glowing neon wet-asphalt lane dashes + speed streaks + taillight reflections
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val horizonY = h * 0.56f

            // Deep midnight sky gradient & city glow horizon
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xD8020714), Color(0x8806142B), Color(0x330B2342)),
                    startY = 0f,
                    endY = h * 0.58f
                ),
                size = Size(w, h * 0.58f)
            )
            // Soft bottom depth vignette grounding the car tires on dark wet asphalt
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color(0xB802060E)),
                    startY = h * 0.68f,
                    endY = h
                ),
                topLeft = Offset(0f, h * 0.68f),
                size = Size(w, h * 0.32f)
            )

            // Faint glowing stars in the midnight upper sky
            val starCoords = listOf(
                0.08f to 0.08f, 0.19f to 0.14f, 0.31f to 0.06f,
                0.69f to 0.07f, 0.78f to 0.13f, 0.90f to 0.09f,
                0.14f to 0.21f, 0.85f to 0.20f
            )
            starCoords.forEach { (sx, sy) ->
                drawCircle(
                    color = Color(0xFFBFE9FF).copy(alpha = 0.55f),
                    radius = 1.6f,
                    center = Offset(w * sx, h * sy)
                )
            }

            // Animated glowing neon perspective center-lane dashes
            val dashCount = 6
            val laneOffsets = listOf(-0.18f, 0f, 0.18f)
            laneOffsets.forEach { frac ->
                for (i in 0 until dashCount) {
                    val t0 = ((i.toFloat() / dashCount) + roadScroll / dashCount) % 1f
                    val t1 = (t0 + 0.065f).coerceAtMost(1f)
                    val p0 = t0 * t0
                    val p1 = t1 * t1
                    val y0 = horizonY + (h - horizonY) * p0
                    val y1 = horizonY + (h - horizonY) * p1
                    val x0 = cx + frac * w * (0.14f + p0 * 1.15f)
                    val x1 = cx + frac * w * (0.14f + p1 * 1.15f)
                    val alpha = (0.28f + t0 * 0.70f) * if (frac == 0f) 1f else 0.72f
                    val col = if (overLimit) Color(0xFFFF3B4D) else Color(0xFF47E8FF)
                    // Outer neon halo
                    drawLine(
                        color = col.copy(alpha = alpha * 0.35f),
                        start = Offset(x0, y0),
                        end = Offset(x1, y1),
                        strokeWidth = 5.0f + t0 * 6.5f,
                        cap = StrokeCap.Round
                    )
                    // Crisp neon core
                    drawLine(
                        color = if (overLimit) Color(0xFFFF9CA6).copy(alpha = alpha) else Color(0xFFE6FCFF).copy(alpha = alpha),
                        start = Offset(x0, y0),
                        end = Offset(x1, y1),
                        strokeWidth = 1.8f + t0 * 3.0f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Speed Effect aerodynamic neon side motion streaks
            if (speedEffectEnabled && (speedKmh > 10 || gpsConnected)) {
                val streakAlpha = (speedKmh / 95f).coerceIn(0.24f, 0.85f)
                for (s in 0 until 6) {
                    val p = ((s / 6f) + streakPhase) % 1f
                    val sy = horizonY - 22f + (h - horizonY + 22f) * (p * p)
                    val sxOff = (w * 0.17f) + (w * 0.34f) * p
                    val len = 20f + 50f * p
                    drawLine(
                        color = laneGlow.copy(alpha = streakAlpha * (1f - p * 0.32f)),
                        start = Offset(cx - sxOff, sy),
                        end = Offset(cx - sxOff - len * 0.65f, sy + len),
                        strokeWidth = 2.0f * p + 0.9f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = laneGlow.copy(alpha = streakAlpha * (1f - p * 0.32f)),
                        start = Offset(cx + sxOff, sy),
                        end = Offset(cx + sxOff + len * 0.65f, sy + len),
                        strokeWidth = 2.0f * p + 0.9f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Grounded night shadow, subtle headlight spill ahead, & bright red taillight reflections
            val carY = h * 0.90f
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x557CE2FF), Color.Transparent),
                    center = Offset(cx + swayPx, carY - h * 0.12f),
                    radius = w * 0.24f
                ),
                topLeft = Offset(cx + swayPx - w * 0.24f, carY - h * 0.24f),
                size = Size(w * 0.48f, h * 0.22f)
            )
            drawOval(
                color = Color.Black.copy(alpha = 0.78f),
                topLeft = Offset(cx + swayPx - w * 0.155f, carY - 12f),
                size = Size(w * 0.31f, 30f)
            )
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFF1E38).copy(alpha = 0.82f), Color(0xFFFF1E38).copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(cx + swayPx - w * 0.085f, carY + 7f),
                    radius = w * 0.11f
                ),
                topLeft = Offset(cx + swayPx - w * 0.195f, carY - 10f),
                size = Size(w * 0.22f, 38f)
            )
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFF1E38).copy(alpha = 0.82f), Color(0xFFFF1E38).copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(cx + swayPx + w * 0.085f, carY + 7f),
                    radius = w * 0.11f
                ),
                topLeft = Offset(cx + swayPx - w * 0.025f, carY - 10f),
                size = Size(w * 0.22f, 38f)
            )

            // Compact live GPS mini-track box top-right
            val mapBoxW = 78f
            val mapBoxH = 54f
            val mapBoxX = w - mapBoxW - 10f
            val mapBoxY = 10f
            drawRoundRect(
                color = Color(0xBB09182D),
                topLeft = Offset(mapBoxX, mapBoxY),
                size = Size(mapBoxW, mapBoxH),
                cornerRadius = CornerRadius(10f, 10f)
            )
            drawRoundRect(
                color = Color(0x8870D7FF),
                topLeft = Offset(mapBoxX, mapBoxY),
                size = Size(mapBoxW, mapBoxH),
                cornerRadius = CornerRadius(10f, 10f),
                style = Stroke(width = 1.2f)
            )
            if (gpsTrack.size >= 2) {
                val minLat = gpsTrack.minOf { it.latitude }
                val maxLat = gpsTrack.maxOf { it.latitude }
                val minLon = gpsTrack.minOf { it.longitude }
                val maxLon = gpsTrack.maxOf { it.longitude }
                val latSpan = (maxLat - minLat).coerceAtLeast(0.0002)
                val lonSpan = (maxLon - minLon).coerceAtLeast(0.0002)
                val trackPath = Path()
                gpsTrack.forEachIndexed { idx, pt ->
                    val px = mapBoxX + 8f + ((pt.longitude - minLon) / lonSpan).toFloat() * (mapBoxW - 16f)
                    val py = mapBoxY + mapBoxH - 8f - ((pt.latitude - minLat) / latSpan).toFloat() * (mapBoxH - 16f)
                    if (idx == 0) trackPath.moveTo(px, py) else trackPath.lineTo(px, py)
                }
                drawPath(trackPath, color = StatusConnected, style = Stroke(width = 2.6f, cap = StrokeCap.Round))
            } else {
                val mcx = mapBoxX + mapBoxW / 2f
                val mcy = mapBoxY + mapBoxH / 2f
                val rad = Math.toRadians((bearingDegrees - 90f).toDouble())
                drawCircle(Color(0x6670D7FF), 13f, Offset(mcx, mcy), style = Stroke(1.2f))
                drawLine(
                    color = if (gpsConnected) StatusConnected else Color(0xFF70D7FF),
                    start = Offset(mcx, mcy),
                    end = Offset(mcx + (cos(rad) * 12f).toFloat(), mcy + (sin(rad) * 12f).toFloat()),
                    strokeWidth = 2.6f,
                    cap = StrokeCap.Round
                )
            }
        }

        // 3. Speed readout positioned HIGHER up in the bright sky area above the horizon
        if (speedTextEnabled) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = speedKmh.toString(),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 60.sp,
                        lineHeight = 56.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = speedColor
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xB806182C),
                    border = BorderStroke(
                        1.dp,
                        (if (overLimit) Color(0xFFFF3B4D) else Color(0xFF7BE3FF)).copy(alpha = 0.65f)
                    )
                ) {
                    Text(
                        text = if (isDemoPreview) {
                            "km/h · DEMO · ${String.format("%.1f", tripDistanceKm)} km"
                        } else if (gpsConnected) {
                            "km/h · ${String.format("%.1f", tripDistanceKm)} km · $compassDirectionCs"
                        } else {
                            "km/h · ${String.format("%.1f", tripDistanceKm)} km"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (overLimit) Color(0xFFFF6B7A) else Color(0xFFEAF7FF),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                    )
                }
            }
        }

        // 4. Slightly smaller photorealistic rear-view Škoda Octavia Mk1 planted squarely on the wet highway
        Image(
            painter = painterResource(id = R.drawable.octavia_city_rear_cutout),
            contentDescription = stringResource(R.string.cd_car_model),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth(0.35f)
                .height(94.dp)
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
                .graphicsLayer(translationX = swayPx)
        )

        // 5. Left top: Optional ADAS/TPMS badges (round speed-limit warning circle removed per user request)
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 10.dp, top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (adasEnabled) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xBB07182E),
                    border = BorderStroke(1.dp, StatusConnected.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = "ADAS · DVR",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                        color = StatusConnected,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            if (tpmsEnabled) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xBB07182E),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = "TPMS · DOFUN",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                        color = palette.accent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun Octavia360Inspector(
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    var angleDegrees by remember { mutableFloatStateOf(45f) }

    val snappedDeg = (((angleDegrees % 360f) + 360f) % 360f).let { deg ->
        OCTAVIA_ANGLES.minByOrNull { s ->
            val diff = abs(deg - s)
            minOf(diff, 360f - diff)
        } ?: 45
    }

    val zoneLabel = when (snappedDeg) {
        0 -> "PŘEDNÍ ČÁST · SVĚTLOMETY A MASKA"
        45 -> "PŘEDNÍ LEVÝ POHLED · MOTOR A KOLA"
        90 -> "BOČNÍ PROFIL · KAROSERIE A PODVOZEK"
        135 -> "ZADNÍ LEVÝ POHLED · BRZDY A KUFR"
        180 -> "ZADNÍ ČÁST · VÝFUK A SVĚTLA"
        225 -> "ZADNÍ PRAVÝ POHLED · NÁPRAVA"
        270 -> "PRAVÝ PROFIL · DVEŘE A SLOUPKY"
        else -> "PŘEDNÍ PRAVÝ POHLED · CHLAZENÍ"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectHorizontalDragGestures { _, dragAmount ->
                    angleDegrees = (angleDegrees - dragAmount * 0.45f) % 360f
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = palette.bgDeep.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "360° 3D HOLOGRAM · ŠKODA OCTAVIA",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp
                    ),
                    color = palette.accent
                )
                Text(
                    text = "Posuňte prstem pro otočení 3D modelu",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = palette.textMuted
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .height(124.dp)
                    .align(Alignment.BottomCenter)
            ) {
                val cx = size.width / 2f
                val cy = size.height * 0.64f
                val rx = size.width * 0.46f
                val ry = size.height * 0.30f

                // Ambient 3D turntable glow
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.accent.copy(alpha = 0.28f),
                            palette.accentSecondary.copy(alpha = 0.09f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = rx
                    ),
                    topLeft = Offset(cx - rx, cy - ry * 1.35f),
                    size = Size(rx * 2f, ry * 2.7f)
                )
                // Inner and outer 3D turntable rings
                drawOval(
                    color = palette.accent.copy(alpha = 0.22f),
                    topLeft = Offset(cx - rx * 0.78f, cy - ry * 0.78f),
                    size = Size(rx * 1.56f, ry * 1.56f),
                    style = Stroke(width = 1.6f)
                )
                drawOval(
                    color = palette.accent.copy(alpha = 0.34f),
                    topLeft = Offset(cx - rx, cy - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(width = 2.6f)
                )
                // Compass tick marks around the 3D ring
                for (i in 0 until 24) {
                    val rad = Math.toRadians((i * 15).toDouble())
                    val innerScale = if (i % 3 == 0) 0.87f else 0.93f
                    drawLine(
                        color = palette.accent.copy(alpha = if (i % 3 == 0) 0.68f else 0.30f),
                        start = Offset(cx + (cos(rad) * rx * innerScale).toFloat(), cy + (sin(rad) * ry * innerScale).toFloat()),
                        end = Offset(cx + (cos(rad) * rx).toFloat(), cy + (sin(rad) * ry).toFloat()),
                        strokeWidth = if (i % 3 == 0) 2.2f else 1.2f
                    )
                }
                drawArc(
                    color = palette.accent,
                    startAngle = snappedDeg.toFloat() - 22f,
                    sweepAngle = 44f,
                    useCenter = false,
                    topLeft = Offset(cx - rx, cy - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(width = 5.5f, cap = StrokeCap.Round)
                )
            }

            Image(
                painter = painterResource(id = drawableForAngle(snappedDeg)),
                contentDescription = "360 hologram $snappedDeg stupňů",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 14.dp, top = 4.dp)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = palette.accent.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.6f))
            ) {
                Text(
                    text = "${snappedDeg}°",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Text(
                text = zoneLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
        }
    }
}
