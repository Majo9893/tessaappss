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
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DayNightMode
import com.example.services.WeatherConditionKind
import com.example.services.WeatherState
import com.example.ui.theme.LocalHudPalette
import com.example.viewmodel.ClockState
import com.example.viewmodel.PAGE_SETTINGS

@Composable
fun TopRadioBar(
    weather: WeatherState,
    gpsConnected: Boolean,
    clock: ClockState,
    dayNightMode: DayNightMode,
    currentPage: Int,
    onHomeClick: () -> Unit,
    onDayNightClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // LEFT: Clean Project Title "OCTAVIA" (tappable -> Home HUD)
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onHomeClick)
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .testTag("top_octavia_brand"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(24.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(palette.accent)
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = "OCTAVIA",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.2.sp
                    ),
                    color = palette.textPrimary,
                    maxLines = 1
                )
                Text(
                    text = "PODOFO · HUD MK1",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        letterSpacing = 1.2.sp
                    ),
                    color = palette.accent,
                    maxLines = 1
                )
            }
        }

        // CENTER: Compact live Weather widget (replaces GPS & OBD chips)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = palette.panelBg.copy(alpha = 0.78f),
            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
            modifier = Modifier.testTag("top_weather_chip")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val (icon, tint) = when (weather.kind) {
                    WeatherConditionKind.CLEAR -> Icons.Default.WbSunny to Color(0xFFFFC847)
                    WeatherConditionKind.CLOUDY -> Icons.Default.Cloud to palette.accent
                    WeatherConditionKind.RAIN -> Icons.Default.WaterDrop to Color(0xFF4CAEFF)
                    WeatherConditionKind.SNOW -> Icons.Outlined.AcUnit to Color(0xFFD6F3FF)
                    WeatherConditionKind.STORM -> Icons.Default.Thunderstorm to Color(0xFFC58AFF)
                    WeatherConditionKind.FOG -> Icons.Outlined.Cloud to palette.textMuted
                    WeatherConditionKind.UNKNOWN -> Icons.Outlined.Cloud to palette.textMuted
                }
                Icon(
                    imageVector = icon,
                    contentDescription = "Počasí",
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = weather.tempC?.let { "$it°C" } ?: "--°C",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = palette.textPrimary
                )
                Text(
                    text = if (weather.isLoaded) weather.conditionCs
                    else if (gpsConnected) "Načítám..."
                    else "Čeká na GPS",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // RIGHT: Day/Night + GPS-synced Clock & Date + Settings
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onDayNightClick,
                modifier = Modifier.testTag("day_night_button")
            ) {
                val icon = when (dayNightMode) {
                    DayNightMode.DAY -> Icons.Default.LightMode
                    DayNightMode.NIGHT -> Icons.Default.DarkMode
                    DayNightMode.AUTO -> Icons.Outlined.BrightnessAuto
                }
                Icon(
                    imageVector = icon,
                    contentDescription = stringResource(R.string.cd_day_night),
                    tint = palette.accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = clock.timeText,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = palette.textPrimary
                )
                Text(
                    text = if (gpsConnected) "${clock.dateText} · GPS" else clock.dateText,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                    maxLines = 1
                )
            }
            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier.testTag("top_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = stringResource(R.string.cd_settings),
                    tint = if (currentPage == PAGE_SETTINGS) palette.accent else palette.textMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
