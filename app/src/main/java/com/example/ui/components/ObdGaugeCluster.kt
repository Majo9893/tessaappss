package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ObdConnectionStatus
import com.example.data.TelemetryState
import com.example.ui.theme.LocalHudPalette
import com.example.ui.theme.StatusAlert
import com.example.ui.theme.StatusConnected
import com.example.ui.theme.StatusWarning
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Live analog/arc HUD gauge cluster for OBD2 diagnostics on 1024×600 car radio displays.
 * Shows honest "—" values and dimmed arcs whenever OBD2 is disconnected (never fake telemetry).
 */
@Composable
fun ObdGaugeCluster(
    telemetry: TelemetryState,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    val obdLive = telemetry.obdStatus == ObdConnectionStatus.CONNECTED || telemetry.isDemoPreview
    val speedLive = telemetry.gpsConnected || obdLive

    val rpmValue = if (obdLive) telemetry.rpm?.toFloat() else null
    val speedValue = if (speedLive) telemetry.activeSpeedKmh.toFloat() else null
    val coolantValue = if (obdLive) telemetry.coolantTempC?.toFloat() else null
    val voltValue = if (obdLive) telemetry.batteryVoltage else null
    val loadValue = if (obdLive) telemetry.engineLoadPercent?.toFloat() else null

    val coolantColor = when {
        coolantValue == null -> palette.textMuted
        coolantValue >= 108f -> StatusAlert
        coolantValue >= 100f -> StatusWarning
        coolantValue < 70f -> Color(0xFF4FB8FF)
        else -> StatusConnected
    }
    val voltColor = when {
        voltValue == null -> palette.textMuted
        voltValue < 11.8f || voltValue > 15.0f -> StatusAlert
        voltValue < 12.6f -> StatusWarning
        else -> StatusConnected
    }
    val rpmColor = when {
        rpmValue == null -> palette.textMuted
        rpmValue >= 4500f -> StatusAlert
        rpmValue >= 3600f -> StatusWarning
        else -> palette.accent
    }
    val loadColor = when {
        loadValue == null -> palette.textMuted
        loadValue >= 85f -> StatusWarning
        else -> Color(0xFF4CF0D0)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Primary large pair: RPM + Speed
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.15f),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HudArcGaugeCard(
                label = "OTÁČKY",
                valueText = rpmValue?.toInt()?.toString() ?: "—",
                unit = "ot/min",
                rawValue = rpmValue,
                minValue = 0f,
                maxValue = 6000f,
                accentColor = rpmColor,
                warnFraction = 0.72f,
                redlineFraction = 0.80f,
                isActive = rpmValue != null,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .testTag("obd_gauge_rpm")
            )
            HudArcGaugeCard(
                label = if (telemetry.gpsConnected) "RYCHLOST (GPS)" else "RYCHLOST",
                valueText = speedValue?.toInt()?.toString() ?: "—",
                unit = "km/h",
                rawValue = speedValue,
                minValue = 0f,
                maxValue = 220f,
                accentColor = if (speedValue != null) palette.accent else palette.textMuted,
                warnFraction = 0.65f,
                redlineFraction = 0.82f,
                isActive = speedValue != null,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .testTag("obd_gauge_speed")
            )
        }

        // Secondary trio: Coolant Temp + Battery Voltage + Engine Load
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HudArcGaugeCard(
                label = "CHLAD. KAP.",
                valueText = coolantValue?.toInt()?.toString() ?: "—",
                unit = "°C",
                rawValue = coolantValue,
                minValue = 40f,
                maxValue = 130f,
                accentColor = coolantColor,
                warnFraction = 0.69f,
                redlineFraction = 0.76f,
                isActive = coolantValue != null,
                compact = true,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .testTag("obd_gauge_coolant")
            )
            HudArcGaugeCard(
                label = "BATERIE",
                valueText = voltValue?.let { String.format(Locale.forLanguageTag("cs-CZ"), "%.1f", it) } ?: "—",
                unit = "V",
                rawValue = voltValue,
                minValue = 10.0f,
                maxValue = 15.5f,
                accentColor = voltColor,
                warnFraction = null,
                redlineFraction = null,
                isActive = voltValue != null,
                compact = true,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .testTag("obd_gauge_voltage")
            )
            HudArcGaugeCard(
                label = "ZÁTĚŽ",
                valueText = loadValue?.toInt()?.toString() ?: "—",
                unit = "%",
                rawValue = loadValue,
                minValue = 0f,
                maxValue = 100f,
                accentColor = loadColor,
                warnFraction = 0.80f,
                redlineFraction = 0.92f,
                isActive = loadValue != null,
                compact = true,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .testTag("obd_gauge_load")
            )
        }
    }
}

@Composable
private fun HudArcGaugeCard(
    label: String,
    valueText: String,
    unit: String,
    rawValue: Float?,
    minValue: Float,
    maxValue: Float,
    accentColor: Color,
    warnFraction: Float?,
    redlineFraction: Float?,
    isActive: Boolean,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    val targetFraction = if (rawValue != null && maxValue > minValue) {
        ((rawValue - minValue) / (maxValue - minValue)).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 360),
        label = "gauge_sweep_$label"
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = palette.panelBg.copy(alpha = 0.90f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isActive) accentColor.copy(alpha = 0.55f) else palette.panelBorder
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (isActive) 0.14f else 0.03f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 8.dp, vertical = if (compact) 5.dp else 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeW = if (compact) 7.dp.toPx() else 10.dp.toPx()
                val diameter = minOf(size.width, size.height) - strokeW * 1.4f
                if (diameter <= 10f) return@Canvas
                val radius = diameter / 2f
                val cx = size.width / 2f
                val cy = size.height / 2f + (if (compact) 6.dp.toPx() else 10.dp.toPx())
                val topLeft = Offset(cx - radius, cy - radius)
                val arcSize = Size(diameter, diameter)

                val startAngle = 140f
                val sweepTotal = 260f

                // Track background arc
                drawArc(
                    color = palette.bgDeep.copy(alpha = 0.9f),
                    startAngle = startAngle,
                    sweepAngle = sweepTotal,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )

                // Subtle warn & redline guide segments on track
                if (warnFraction != null) {
                    val wStart = startAngle + sweepTotal * warnFraction
                    val wEnd = redlineFraction ?: 1f
                    val wSweep = sweepTotal * (wEnd - warnFraction).coerceAtLeast(0.02f)
                    drawArc(
                        color = StatusWarning.copy(alpha = 0.28f),
                        startAngle = wStart,
                        sweepAngle = wSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW * 0.45f, cap = StrokeCap.Butt)
                    )
                }
                if (redlineFraction != null) {
                    drawArc(
                        color = StatusAlert.copy(alpha = 0.35f),
                        startAngle = startAngle + sweepTotal * redlineFraction,
                        sweepAngle = sweepTotal * (1f - redlineFraction),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW * 0.45f, cap = StrokeCap.Butt)
                    )
                }

                // Active value arc
                if (animatedFraction > 0.005f) {
                    drawArc(
                        color = accentColor,
                        startAngle = startAngle,
                        sweepAngle = sweepTotal * animatedFraction,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }

                // Outer tick marks
                val ticks = if (compact) 8 else 12
                val innerR = radius - strokeW * 0.95f
                val outerR = radius - strokeW * 0.58f
                for (i in 0..ticks) {
                    val frac = i.toFloat() / ticks
                    val angleRad = ((startAngle + sweepTotal * frac) * PI / 180.0)
                    val sx = cx + innerR * cos(angleRad).toFloat()
                    val sy = cy + innerR * sin(angleRad).toFloat()
                    val ex = cx + outerR * cos(angleRad).toFloat()
                    val ey = cy + outerR * sin(angleRad).toFloat()
                    drawLine(
                        color = if (isActive && frac <= animatedFraction) accentColor.copy(alpha = 0.85f)
                        else palette.textMuted.copy(alpha = 0.35f),
                        start = Offset(sx, sy),
                        end = Offset(ex, ey),
                        strokeWidth = if (i % 2 == 0) 2.dp.toPx() else 1.dp.toPx()
                    )
                }

                // Crisp indicator dot on arc tip when active
                if (isActive && animatedFraction > 0f) {
                    val tipRad = ((startAngle + sweepTotal * animatedFraction) * PI / 180.0)
                    val tx = cx + radius * cos(tipRad).toFloat()
                    val ty = cy + radius * sin(tipRad).toFloat()
                    drawCircle(
                        color = Color.White,
                        radius = if (compact) 3.5.dp.toPx() else 4.8.dp.toPx(),
                        center = Offset(tx, ty)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(top = if (compact) 8.dp else 12.dp)
            ) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = if (compact) 20.sp else 28.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = if (isActive) palette.textPrimary else palette.textMuted,
                    maxLines = 1
                )
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (compact) 9.sp else 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = accentColor.copy(alpha = if (isActive) 0.95f else 0.55f),
                    maxLines = 1
                )
            }

            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 9.sp else 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                ),
                color = palette.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 1.dp)
            )
        }
    }
}
