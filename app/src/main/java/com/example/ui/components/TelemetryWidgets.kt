package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.HudWidgetType
import com.example.data.TelemetryState
import com.example.ui.theme.LocalHudPalette
import com.example.ui.theme.StatusAlert
import com.example.ui.theme.StatusConnected
import com.example.ui.theme.StatusWarning

@Composable
fun BottomTelemetryWidgetsRow(
    widgets: List<HudWidgetType>,
    telemetry: TelemetryState,
    onWidgetClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        widgets.forEach { widget ->
            TelemetryWidgetCard(
                widget = widget,
                telemetry = telemetry,
                onClick = onWidgetClick,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun TelemetryWidgetCard(
    widget: HudWidgetType,
    telemetry: TelemetryState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    val (valueText, progress, icon, tint) = widgetData(widget, telemetry, palette.accent)

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = palette.panelBg,
        border = BorderStroke(1.dp, palette.panelBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = icon,
                        contentDescription = widget.labelCs,
                        tint = tint,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = widget.labelCs,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                        maxLines = 1
                    )
                }
                Text(
                    text = widget.unit,
                    style = MaterialTheme.typography.labelSmall,
                    color = tint.copy(alpha = 0.85f)
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = valueText,
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 19.sp),
                color = palette.textPrimary,
                maxLines = 1
            )
            Spacer(Modifier.height(5.dp))
            // Thin HUD progress indicator bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(palette.panelBorder.copy(alpha = 0.55f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(tint)
                )
            }
        }
    }
}

private data class WidgetDisplay(
    val value: String,
    val progress: Float,
    val icon: ImageVector,
    val tint: Color
)

private fun widgetData(
    widget: HudWidgetType,
    t: TelemetryState,
    defaultAccent: Color
): WidgetDisplay = when (widget) {
    HudWidgetType.RPM -> {
        val rpm = t.rpm
        WidgetDisplay(
            value = rpm?.toString() ?: "--",
            progress = ((rpm ?: 0) / 6000f),
            icon = Icons.Outlined.Speed,
            tint = if ((rpm ?: 0) > 4500) StatusAlert else defaultAccent
        )
    }
    HudWidgetType.COOLANT -> {
        val temp = t.coolantTempC
        WidgetDisplay(
            value = temp?.let { "$it" } ?: "--",
            progress = ((temp ?: 0) / 120f),
            icon = Icons.Outlined.Thermostat,
            tint = when {
                temp == null -> defaultAccent
                temp >= 102 -> StatusAlert
                temp >= 94 -> StatusWarning
                else -> StatusConnected
            }
        )
    }
    HudWidgetType.BATTERY -> {
        val v = t.batteryVoltage
        WidgetDisplay(
            value = v?.let { String.format("%.1f", it) } ?: "--",
            progress = v?.let { ((it - 10.5f) / 4.5f) } ?: 0f,
            icon = Icons.Outlined.BatteryChargingFull,
            tint = when {
                v == null -> defaultAccent
                v < 12.0f -> StatusAlert
                v < 12.6f -> StatusWarning
                else -> StatusConnected
            }
        )
    }
    HudWidgetType.FUEL -> {
        val f = t.fuelPercent
        WidgetDisplay(
            value = f?.toString() ?: "--",
            progress = (f ?: 0) / 100f,
            icon = Icons.Outlined.LocalGasStation,
            tint = when {
                f == null -> defaultAccent
                f < 15 -> StatusAlert
                f < 25 -> StatusWarning
                else -> defaultAccent
            }
        )
    }
    HudWidgetType.TRIP_KM -> WidgetDisplay(
        value = String.format("%.1f", t.tripDistanceKm),
        progress = (t.tripDistanceKm / 100f).coerceIn(0f, 1f),
        icon = Icons.Outlined.Route,
        tint = defaultAccent
    )
    HudWidgetType.ENGINE_LOAD -> {
        val l = t.engineLoadPercent
        WidgetDisplay(
            value = l?.toString() ?: "--",
            progress = (l ?: 0) / 100f,
            icon = Icons.Outlined.Tune,
            tint = if ((l ?: 0) > 85) StatusWarning else defaultAccent
        )
    }
    HudWidgetType.COMPASS -> WidgetDisplay(
        value = "${t.compassDirectionCs} ${t.bearingDegrees.toInt()}°",
        progress = (((t.bearingDegrees % 360f) + 360f) % 360f) / 360f,
        icon = Icons.Outlined.Explore,
        tint = defaultAccent
    )
    HudWidgetType.INTAKE_TEMP -> {
        val i = t.intakeTempC
        WidgetDisplay(
            value = i?.toString() ?: "--",
            progress = (((i ?: 0) + 20) / 90f),
            icon = Icons.Outlined.Air,
            tint = defaultAccent
        )
    }
}
