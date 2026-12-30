package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BluetoothDeviceInfo
import com.example.data.HudWidgetType
import com.example.data.LauncherSettings
import com.example.data.ObdConnectionStatus
import com.example.data.TelemetryState
import com.example.ui.components.Octavia360Inspector
import com.example.ui.components.TelemetryWidgetCard
import com.example.ui.theme.LocalHudPalette
import com.example.ui.theme.StatusAlert
import com.example.ui.theme.StatusConnected
import com.example.ui.theme.StatusWarning

private enum class ObdTab { DIAGNOSTICS, VEHICLE_360 }

private data class BodyHotspot(
    val key: String,
    val labelCs: String,
    val subtitleCs: String,
    val opensEngineBay: Boolean = false
)

private val BODY_HOTSPOTS = listOf(
    BodyHotspot("front", "Přední / Motor", "Otevře holografické schéma kapoty", opensEngineBay = true),
    BodyHotspot("side", "Bok / Podvozek", "Kola, brzdy, tlumiče, karoserie"),
    BodyHotspot("rear", "Zadní / Kufr", "Světla, výfuk, subwoofer"),
    BodyHotspot("interior", "Interiér / Rádio", "Podofo, DSP, OBD2, elektrika")
)

@Composable
fun ObdHudScreen(
    telemetry: TelemetryState,
    settings: LauncherSettings,
    pairedDevices: List<BluetoothDeviceInfo>,
    onRefreshDevices: () -> Unit,
    onConnectObd: (BluetoothDeviceInfo) -> Unit,
    onDisconnectObd: () -> Unit,
    onReadFaults: () -> Unit,
    onClearFaults: () -> Unit,
    onToggleDemoPreview: () -> Unit,
    onResetTrip: () -> Unit,
    onSaveBodyNote: (String, String) -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    var activeTab by remember { mutableStateOf(ObdTab.DIAGNOSTICS) }
    var selectedHotspot by remember { mutableStateOf(BODY_HOTSPOTS.first()) }
    var showEngineHologram by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Clean Sub-Tab Toggle: DIAGNOSTIKA vs INFO & 360°
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ObdTabButton(
                label = "DIAGNOSTIKA OBD2",
                icon = Icons.Default.Speed,
                selected = activeTab == ObdTab.DIAGNOSTICS,
                onClick = { activeTab = ObdTab.DIAGNOSTICS },
                modifier = Modifier
                    .weight(1f)
                    .testTag("obd_tab_diagnostics")
            )
            ObdTabButton(
                label = "INFO & 360° KAROSERIE",
                icon = Icons.Default.DirectionsCar,
                selected = activeTab == ObdTab.VEHICLE_360,
                onClick = { activeTab = ObdTab.VEHICLE_360 },
                modifier = Modifier
                    .weight(1f)
                    .testTag("obd_tab_vehicle_360")
            )
        }

        if (activeTab == ObdTab.DIAGNOSTICS) {
            DiagnosticsContent(
                telemetry = telemetry,
                settings = settings,
                pairedDevices = pairedDevices,
                onRefreshDevices = onRefreshDevices,
                onConnectObd = onConnectObd,
                onDisconnectObd = onDisconnectObd,
                onReadFaults = onReadFaults,
                onClearFaults = onClearFaults,
                onToggleDemoPreview = onToggleDemoPreview,
                onResetTrip = onResetTrip,
                onOpenBluetoothSettings = onOpenBluetoothSettings,
                onOpenEngineBay = { showEngineHologram = true },
                modifier = Modifier.weight(1f)
            )
        } else {
            VehicleInfo360Content(
                telemetry = telemetry,
                settings = settings,
                selectedHotspot = selectedHotspot,
                onSelectHotspot = { spot ->
                    selectedHotspot = spot
                    if (spot.opensEngineBay) {
                        showEngineHologram = true
                    }
                },
                onOpenEngineHologram = { showEngineHologram = true },
                onSaveBodyNote = onSaveBodyNote,
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (showEngineHologram) {
        EngineBayHologramDialog(
            telemetry = telemetry,
            settings = settings,
            onSaveEngineNote = { note -> onSaveBodyNote("front", note) },
            onDismiss = { showEngineHologram = false }
        )
    }
}

@Composable
private fun ObdTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) palette.accent.copy(alpha = 0.22f) else palette.panelBg.copy(alpha = 0.72f),
        border = BorderStroke(
            if (selected) 1.4.dp else 0.8.dp,
            if (selected) palette.accent else palette.panelBorder
        ),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) palette.accent else palette.textMuted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = if (selected) palette.accent else palette.textPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DiagnosticsContent(
    telemetry: TelemetryState,
    settings: LauncherSettings,
    pairedDevices: List<BluetoothDeviceInfo>,
    onRefreshDevices: () -> Unit,
    onConnectObd: (BluetoothDeviceInfo) -> Unit,
    onDisconnectObd: () -> Unit,
    onReadFaults: () -> Unit,
    onClearFaults: () -> Unit,
    onToggleDemoPreview: () -> Unit,
    onResetTrip: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onOpenEngineBay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left: 360° Quick Preview + DTC Fault Actions + Maintenance Strip
        Surface(
            modifier = Modifier
                .weight(0.45f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(16.dp),
            color = palette.panelBg,
            border = BorderStroke(1.dp, palette.panelBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    Octavia360Inspector(modifier = Modifier.fillMaxSize())
                    // Quick button to pop open the engine bay hologram from diagnostics too
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.accent.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, palette.accent),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenEngineBay)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("obd_quick_engine_bay_btn")
                    ) {
                        Text(
                            text = "MOTOR 3D",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.accent
                        )
                    }
                }

                // Maintenance readout strip (Oil / STK / Odo from Settings)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.bgDeep.copy(alpha = 0.65f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MaintBadge("Olej za", settings.maintenanceOilKm.ifBlank { "—" })
                    MaintBadge("STK", settings.maintenanceStkDate.ifBlank { "—" })
                    MaintBadge("Nájezd", settings.vehicleOdometerKm.ifBlank { "—" })
                }

                // DTC summary + Read/Clear buttons
                val noFaults = telemetry.faultCodes.isEmpty()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            (if (noFaults) StatusConnected else StatusAlert).copy(alpha = 0.14f)
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (noFaults) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = "Stav chyb",
                        tint = if (noFaults) StatusConnected else StatusAlert,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            telemetry.obdStatus == ObdConnectionStatus.DISCONNECTED ->
                                "Připojte ELM327 pro čtení a mazání chyb"
                            noFaults -> "Všechny systémy OK (0 chybových kódů)"
                            else -> "Chyby DTC: ${telemetry.faultCodes.joinToString(", ")}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onReadFaults,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("obd_read_dtc_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Číst chyby", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    Button(
                        onClick = onClearFaults,
                        colors = ButtonDefaults.buttonColors(containerColor = StatusAlert.copy(alpha = 0.88f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("obd_clear_dtc_btn")
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Smazat chyby", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }

        // Right: Live Gauges + ELM327 Bluetooth Panel
        Column(
            modifier = Modifier
                .weight(0.55f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.panelBg,
                border = BorderStroke(
                    1.dp,
                    when (telemetry.obdStatus) {
                        ObdConnectionStatus.CONNECTED -> StatusConnected.copy(alpha = 0.6f)
                        ObdConnectionStatus.DEMO_PREVIEW -> StatusWarning.copy(alpha = 0.7f)
                        else -> palette.panelBorder
                    }
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (telemetry.obdStatus == ObdConnectionStatus.CONNECTED)
                                    Icons.Default.BluetoothConnected else Icons.Default.Bluetooth,
                                contentDescription = "OBD2 Bluetooth",
                                tint = when (telemetry.obdStatus) {
                                    ObdConnectionStatus.CONNECTED -> StatusConnected
                                    ObdConnectionStatus.DEMO_PREVIEW -> StatusWarning
                                    else -> palette.accent
                                },
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "OBD2 · ${telemetry.obdStatus.labelCs}",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                        }
                        Text(
                            text = telemetry.obdMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = onToggleDemoPreview,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("obd_demo_toggle")
                        ) {
                            Text(
                                text = if (telemetry.isDemoPreview) "Vypnout náhled" else "Test náhled",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        if (telemetry.obdStatus == ObdConnectionStatus.CONNECTED) {
                            Button(
                                onClick = onDisconnectObd,
                                colors = ButtonDefaults.buttonColors(containerColor = StatusAlert),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Odpojit", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                items(HudWidgetType.entries) { w ->
                    TelemetryWidgetCard(
                        widget = w,
                        telemetry = telemetry,
                        onClick = { if (w == HudWidgetType.TRIP_KM) onResetTrip() }
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.panelBg,
                border = BorderStroke(1.dp, palette.panelBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "SPÁROVANÉ ADAPTÉRY ELM327",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.accent
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onRefreshDevices) {
                                Icon(Icons.Default.Refresh, contentDescription = "Obnovit BT", tint = palette.accent, modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = "Nastavení BT",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable(onClick = onOpenBluetoothSettings)
                                    .padding(horizontal = 8.dp, vertical = 10.dp)
                            )
                        }
                    }
                    if (pairedDevices.isEmpty()) {
                        Text(
                            text = "Žádný spárovaný ELM327 adaptér. Spárujte jej v nastavení Bluetooth rádia.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textMuted,
                            maxLines = 2
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(pairedDevices) { dev ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onConnectObd(dev) }
                                        .background(palette.bgDeep.copy(alpha = 0.5f))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = dev.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "PŘIPOJIT",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.accent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VehicleInfo360Content(
    telemetry: TelemetryState,
    settings: LauncherSettings,
    selectedHotspot: BodyHotspot,
    onSelectHotspot: (BodyHotspot) -> Unit,
    onOpenEngineHologram: () -> Unit,
    onSaveBodyNote: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    val savedNote = when (selectedHotspot.key) {
        "front" -> settings.noteFrontEngine
        "side" -> settings.noteSideChassis
        "rear" -> settings.noteRearTrunk
        else -> settings.noteInterior
    }
    var draftNote by remember(selectedHotspot.key, savedNote) { mutableStateOf(savedNote) }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left: 360° Octavia Model + Clickable Body Hotspot Pins
        Surface(
            modifier = Modifier
                .weight(0.50f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(16.dp),
            color = palette.panelBg,
            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.4f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp)
            ) {
                Octavia360Inspector(modifier = Modifier.fillMaxSize())

                // Interactive Holographic Hotspot Badges around the 360° Octavia
                HotspotPin(
                    label = "MOTOR",
                    subtitle = "Otevřít kapotu",
                    selected = selectedHotspot.key == "front",
                    highlight = true,
                    onClick = { onSelectHotspot(BODY_HOTSPOTS[0]) },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .testTag("hotspot_front_engine")
                )
                HotspotPin(
                    label = "PODVOZEK",
                    subtitle = "Kola & brzdy",
                    selected = selectedHotspot.key == "side",
                    highlight = false,
                    onClick = { onSelectHotspot(BODY_HOTSPOTS[1]) },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .testTag("hotspot_side_chassis")
                )
                HotspotPin(
                    label = "KUFR",
                    subtitle = "Audio & zadní část",
                    selected = selectedHotspot.key == "rear",
                    highlight = false,
                    onClick = { onSelectHotspot(BODY_HOTSPOTS[2]) },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .testTag("hotspot_rear_trunk")
                )
                HotspotPin(
                    label = "INTERIÉR",
                    subtitle = "Rádio & OBD2",
                    selected = selectedHotspot.key == "interior",
                    highlight = false,
                    onClick = { onSelectHotspot(BODY_HOTSPOTS[3]) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("hotspot_interior")
                )
            }
        }

        // Right: Vehicle Info Card + Selected Hotspot Editable Notes
        Surface(
            modifier = Modifier
                .weight(0.50f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(16.dp),
            color = palette.panelBg,
            border = BorderStroke(1.dp, palette.panelBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
                    Text(
                        text = settings.vehicleModel.ifBlank { "Škoda Octavia Mk1 (1U)" },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                }

                // Key Vehicle Specs Grid
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.bgDeep.copy(alpha = 0.65f))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MaintBadge("Motor", settings.vehicleEngine.ifBlank { "1.9 TDI" })
                    MaintBadge("SPZ", settings.vehiclePlate.ifBlank { "Neuvedeno" })
                    MaintBadge("Nájezd", settings.vehicleOdometerKm.ifBlank { "Neuvedeno" })
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.bgDeep.copy(alpha = 0.65f))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MaintBadge("VIN", settings.vehicleVin.ifBlank { "Doplňte v nastavení" })
                    MaintBadge("Olej za", settings.maintenanceOilKm.ifBlank { "—" })
                    MaintBadge("STK", settings.maintenanceStkDate.ifBlank { "—" })
                }

                // Open Holographic Engine Bay Action Card
                if (selectedHotspot.opensEngineBay) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.accent.copy(alpha = 0.16f),
                        border = BorderStroke(1.2.dp, palette.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenEngineHologram)
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                            .testTag("open_engine_hologram_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Build, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
                                Column {
                                    Text(
                                        text = "Otevřít kapotu · Hologram motoru",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = palette.accent
                                    )
                                    Text(
                                        text = "Interaktivní schéma motorového prostoru + OBD2 data",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                            Text(
                                text = telemetry.coolantTempC?.let { "$it °C" } ?: "X-RAY",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.accent
                            )
                        }
                    }
                }

                // Selected Body Zone Editable Notes
                Text(
                    text = "POZNÁMKY: ${selectedHotspot.labelCs.uppercase()}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.accent
                )
                OutlinedTextField(
                    value = draftNote,
                    onValueChange = { draftNote = it },
                    placeholder = { Text("Zapište si vlastní popis nebo servisní úkon...") },
                    minLines = 3,
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.panelBorder,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("body_note_input")
                )
                Button(
                    onClick = { onSaveBodyNote(selectedHotspot.key, draftNote) },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_body_note_btn")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Uložit popis části karoserie", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun HotspotPin(
    label: String,
    subtitle: String,
    selected: Boolean,
    highlight: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    val borderColor = when {
        selected -> palette.accent
        highlight -> Color(0xFF4CF0D0)
        else -> palette.panelBorder
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = palette.bgDeep.copy(alpha = if (selected) 0.92f else 0.78f),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(borderColor)
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (selected) palette.accent else palette.textPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = palette.textMuted,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun MaintBadge(label: String, value: String) {
    val palette = LocalHudPalette.current
    Column {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = palette.textMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EngineBayHologramDialog(
    telemetry: TelemetryState,
    settings: LauncherSettings,
    onSaveEngineNote: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalHudPalette.current
    val isPreview = LocalInspectionMode.current
    var engineNote by remember(settings.noteFrontEngine) { mutableStateOf(settings.noteFrontEngine) }
    var selectedPart by remember { mutableStateOf("Motor / Turbo") }

    val partHints = mapOf(
        "Motor / Turbo" to "Otáčky: ${telemetry.rpm?.let { "$it ot/min" } ?: "—"} · Zátěž: ${telemetry.engineLoadPercent?.let { "$it %" } ?: "—"}",
        "Chlazení" to "Teplota kapaliny: ${telemetry.coolantTempC?.let { "$it °C" } ?: "—"} (provozní 88–92 °C)",
        "Baterie" to "Napětí palubní sítě: ${telemetry.batteryVoltage?.let { "$it V" } ?: "—"} (dobíjení ~14.2 V)",
        "Sání / Filtr" to "Teplota sání: ${telemetry.intakeTempC?.let { "$it °C" } ?: "—"} · Kontrola filtru každých 15 000 km",
        "Olej / Servis" to "Interval do výměny: ${settings.maintenanceOilKm.ifBlank { "Neuvedeno v nastavení" }}"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.bgDeep,
            border = BorderStroke(1.5.dp, palette.accent.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.92f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "HOLOGRAFICKÉ SCHÉMA MOTORU · ${settings.vehicleModel.uppercase()}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.accent
                        )
                        Text(
                            text = "Motor: ${settings.vehicleEngine.ifBlank { "1.9 TDI 81 kW" }} · Živá data z OBD2",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_engine_hologram_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Zavřít hologram", tint = palette.textPrimary)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Left: Generated Open-Hood Holographic Engine Bay Image via Coil 2.7.0
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF040B16),
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(0.60f)
                            .fillMaxHeight()
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (isPreview) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color(0xFF040B16)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Hologram motoru · Náhled", color = palette.accent)
                                }
                            } else {
                                AsyncImage(
                                    model = R.drawable.img_octavia_engine_hologram_1798329866614,
                                    contentDescription = "Holografické schéma motorového prostoru Škoda Octavia",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            // Subtle bottom gradient for readable live diagnostic overlay
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp)
                                    .align(Alignment.BottomCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color(0xDD040B16))
                                        )
                                    )
                            )
                            Text(
                                text = partHints[selectedPart].orEmpty(),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.accent,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(12.dp)
                            )
                        }
                    }

                    // Right: Selectable Engine Component Chips + Live OBD2 Readouts + Editable Note
                    Column(
                        modifier = Modifier
                            .weight(0.40f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "VYBERTE KOMPONENTU",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textMuted
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            partHints.keys.forEach { part ->
                                val isSel = part == selectedPart
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSel) palette.accent else palette.panelBg,
                                    border = BorderStroke(1.dp, if (isSel) palette.accent else palette.panelBorder),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedPart = part }
                                ) {
                                    Text(
                                        text = part,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSel) MaterialTheme.colorScheme.onPrimary else palette.textPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "POZNÁMKA K MOTORU",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.accent
                        )
                        OutlinedTextField(
                            value = engineNote,
                            onValueChange = { engineNote = it },
                            minLines = 3,
                            maxLines = 4,
                            placeholder = { Text("Např. výměna rozvodů, oleje, turba...") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.panelBorder,
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("engine_note_input")
                        )
                        Button(
                            onClick = { onSaveEngineNote(engineNote) },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_engine_note_btn")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Uložit poznámku motoru", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}
