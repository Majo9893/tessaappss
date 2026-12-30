package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Memory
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LauncherSettings
import com.example.services.HeadUnitHardwareInfo
import com.example.ui.theme.LocalHudPalette
import com.example.ui.theme.StatusConnected

private enum class FeaturesSubTab { VLASTNOSTI, HARDWARE }

private data class HeadUnitFeatureItem(
    val key: String,
    val label: String,
    val detailCs: String,
    val checked: Boolean
)

/**
 * Dedicated standalone top-level VLASTNOSTI page directly modeled after the user's reference photo
 * (`vlastnosti_do_autoradia_3ee1fac6.jfif`):
 * - Header tabs: `Vlastnosti` | `Hardware` with glowing cyan underline indicator
 * - Glowing cyan circular checkmark toggles for the 7 head-unit features
 * - Right side shows a clean real-time Podofo hardware readout card
 */
@Composable
fun FeaturesScreen(
    settings: LauncherSettings,
    headUnitHardwareInfo: HeadUnitHardwareInfo,
    onToggleFeature: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    var activeTab by remember { mutableStateOf(FeaturesSubTab.VLASTNOSTI) }
    val cyanCheck = Color(0xFF1BB8F0)

    val features = listOf(
        HeadUnitFeatureItem("medias", "Medias", "Rádio, USB, BT a YouTube widgety", settings.featMediasEnabled),
        HeadUnitFeatureItem("speed_effect", "Speed Effect (Requires good GPS signal)", "Dynamické efekty rychlosti v City-Cruise HUD", settings.featSpeedEffectEnabled),
        HeadUnitFeatureItem("adas", "ADAS Safe Driving Assistance Tips(Need DOFUN DVR)", "Indikátor asistence bezpečné jízdy ADAS", settings.featAdasEnabled),
        HeadUnitFeatureItem("tpms", "Tire pressure(Need dofun tire pressure)", "Zobrazení podpory TPMS tlaku pneumatik", settings.featTpmsEnabled),
        HeadUnitFeatureItem("speed_text", "Speed Text", "Velký číselný tachometr nad cestou v HUD", settings.featSpeedTextEnabled),
        HeadUnitFeatureItem("user", "User", "Profil vozu Škoda Octavia a vlastní poznámky", settings.featUserEnabled),
        HeadUnitFeatureItem("time", "Time", "Hodiny a datum synchronizované přes GPS", settings.featTimeEnabled)
    )

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Left Panel matching the user's photo: `Vlastnosti | Hardware` + cyan checkmark list
        Surface(
            modifier = Modifier
                .weight(0.56f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xE8163252),
            border = BorderStroke(1.2.dp, cyanCheck.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF1D3F68), Color(0xFF0E213A))
                        )
                    )
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                // Header row with Heart icon + underlined tabs matching reference screenshot
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(22.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FavoriteBorder,
                        contentDescription = "Oblíbené vlastnosti",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                    FeatureTabText(
                        text = "Vlastnosti",
                        selected = activeTab == FeaturesSubTab.VLASTNOSTI,
                        accent = cyanCheck,
                        onClick = { activeTab = FeaturesSubTab.VLASTNOSTI },
                        modifier = Modifier.testTag("features_subtab_vlastnosti")
                    )
                    FeatureTabText(
                        text = "Hardware",
                        selected = activeTab == FeaturesSubTab.HARDWARE,
                        accent = cyanCheck,
                        onClick = { activeTab = FeaturesSubTab.HARDWARE },
                        modifier = Modifier.testTag("features_subtab_hardware")
                    )
                }

                Spacer(Modifier.height(10.dp))

                if (activeTab == FeaturesSubTab.VLASTNOSTI) {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(features, key = { it.key }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (item.checked) Color.White.copy(alpha = 0.08f) else Color.Transparent
                                    )
                                    .clickable { onToggleFeature(item.key, !item.checked) }
                                    .padding(horizontal = 8.dp)
                                    .testTag("feat_row_${item.key}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // Glowing cyan circular checkmark icon matching photo
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(if (item.checked) cyanCheck else Color.Transparent)
                                        .border(2.dp, cyanCheck.copy(alpha = if (item.checked) 1f else 0.55f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (item.checked) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Aktivní",
                                            tint = Color.White,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 15.sp
                                        ),
                                        color = if (item.checked) Color.White else Color.White.copy(alpha = 0.65f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.detailCs,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = cyanCheck.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                } else {
                    HardwareReadoutList(info = headUnitHardwareInfo, modifier = Modifier.weight(1f))
                }
            }
        }

        // Right Summary Card: Live Podofo System Readout & Active Features Count
        Surface(
            modifier = Modifier
                .weight(0.44f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(18.dp),
            color = palette.panelBg,
            border = BorderStroke(1.dp, palette.panelBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Memory, contentDescription = null, tint = cyanCheck, modifier = Modifier.size(22.dp))
                    Column {
                        Text(
                            text = "STAV SYSTÉMU AUTORÁDIA",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "${features.count { it.checked }} / ${features.size} funkcí aktivních",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusConnected
                        )
                    }
                }

                HardwareReadoutList(info = headUnitHardwareInfo, modifier = Modifier.weight(1f))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cyanCheck.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, cyanCheck.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = null, tint = cyanCheck, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Změny vlastností se okamžitě promítají do hlavního okna OCTAVIA HUD.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureTabText(
    text: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                fontSize = 18.sp
            ),
            color = if (selected) Color.White else Color.White.copy(alpha = 0.62f)
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 56.dp else 0.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accent)
        )
    }
}

@Composable
private fun HardwareReadoutList(info: HeadUnitHardwareInfo, modifier: Modifier = Modifier) {
    val rows = listOf(
        "Model" to info.deviceModel,
        "Procesor" to info.processorType,
        "Android" to info.androidVersion,
        "Displej" to info.screenResolution,
        "Paměť RAM" to info.memorySummary,
        "Úložiště" to info.storageSummary,
        "Verze systému" to info.systemVersion,
        "MCU" to info.mcuVersion,
        "CAN" to info.canVersion,
        "Audio DSP" to info.audioEffectsSummary,
        "Síť" to info.networkStatus
    )
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        items(rows) { (label, value) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.24f))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF8CD8FA)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
