package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SettingsBluetooth
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BluetoothDeviceInfo
import com.example.data.HudWidgetType
import com.example.data.LauncherSettings
import com.example.data.ObdConnectionStatus
import com.example.data.ObdFaultHistoryEntry
import com.example.data.TelemetryState
import com.example.services.Obd2BluetoothManager
import com.example.ui.components.ObdGaugeCluster
import com.example.ui.components.TelemetryWidgetCard
import com.example.ui.theme.LocalHudPalette
import com.example.ui.theme.StatusAlert
import com.example.ui.theme.StatusConnected
import com.example.ui.theme.StatusWarning

/**
 * Pure dedicated OBD2 Diagnostika screen (completely separated from Info vozu & 360° Hologram).
 * Supports real Bluetooth discovery, in-app pairing (`createBond()`), resilient 3-tier RFCOMM
 * connection for Podofo/ELM327 adapters, live PID gauges, and Mode 03/04 DTC reading & clearing
 * with Czech fault descriptions.
 */
@Composable
fun ObdDiagnosticsScreen(
    telemetry: TelemetryState,
    settings: LauncherSettings,
    pairedDevices: List<BluetoothDeviceInfo>,
    discoveredDevices: List<BluetoothDeviceInfo>,
    isScanning: Boolean,
    onRefreshDevices: () -> Unit,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onConnectObd: (BluetoothDeviceInfo) -> Unit,
    onPairAndConnectObd: (BluetoothDeviceInfo) -> Unit,
    onDisconnectObd: () -> Unit,
    onReadFaults: () -> Unit,
    onClearFaults: () -> Unit,
    faultHistory: List<ObdFaultHistoryEntry>,
    onClearFaultHistory: () -> Unit,
    onToggleDemoPreview: () -> Unit,
    onResetTrip: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    var selectedTab by remember { mutableStateOf(0) } // 0 = BUDÍKY, 1 = DATA & DTC, 2 = HISTORIE

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // LEFT COLUMN: Connection Status + Live BT Discovery / Pairing + Paired Adapters
        Surface(
            modifier = Modifier
                .weight(0.44f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(16.dp),
            color = palette.panelBg,
            border = BorderStroke(
                1.dp,
                when (telemetry.obdStatus) {
                    ObdConnectionStatus.CONNECTED -> StatusConnected.copy(alpha = 0.65f)
                    ObdConnectionStatus.DEMO_PREVIEW -> StatusWarning.copy(alpha = 0.65f)
                    else -> palette.accent.copy(alpha = 0.35f)
                }
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header status strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = when {
                                telemetry.obdStatus == ObdConnectionStatus.CONNECTED -> Icons.Default.BluetoothConnected
                                isScanning -> Icons.Default.BluetoothSearching
                                else -> Icons.Default.Bluetooth
                            },
                            contentDescription = "Stav OBD2",
                            tint = when (telemetry.obdStatus) {
                                ObdConnectionStatus.CONNECTED -> StatusConnected
                                ObdConnectionStatus.DEMO_PREVIEW -> StatusWarning
                                ObdConnectionStatus.ERROR -> StatusAlert
                                else -> palette.accent
                            },
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "OBD2 · ${telemetry.obdStatus.labelCs}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = telemetry.obdMessage,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = palette.textMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (telemetry.obdStatus == ObdConnectionStatus.CONNECTED) {
                        Button(
                            onClick = onDisconnectObd,
                            colors = ButtonDefaults.buttonColors(containerColor = StatusAlert),
                            modifier = Modifier.height(48.dp).testTag("obd_disconnect_btn")
                        ) {
                            Text("Odpojit", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }

                // Scan / Pair / Demo / BT Settings Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = { if (isScanning) onStopScan() else onStartScan() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isScanning) StatusWarning else palette.accent
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("obd_scan_btn")
                    ) {
                        if (isScanning) {
                            CircularProgressIndicator(
                                color = Color.Black,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Default.Stop, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                            Text(" Zastavit", color = Color.Black, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                        } else {
                            Icon(Icons.Default.BluetoothSearching, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Hledat ELM327", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                    OutlinedButton(
                        onClick = onToggleDemoPreview,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("obd_demo_toggle")
                    ) {
                        Text(
                            text = if (telemetry.isDemoPreview) "Vypnout demo" else "Demo",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    IconButton(
                        onClick = onOpenBluetoothSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.bgDeep.copy(alpha = 0.65f))
                            .testTag("obd_open_bt_settings")
                    ) {
                        Icon(Icons.Default.SettingsBluetooth, contentDescription = "Nastavení Bluetooth", tint = palette.accent, modifier = Modifier.size(20.dp))
                    }
                }

                // Scrollable Lists: Paired + Discovered Bluetooth Adapters
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "SPÁROVANÉ ADAPTÉRY (${pairedDevices.size})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                color = palette.accent
                            )
                            IconButton(
                                onClick = onRefreshDevices,
                                modifier = Modifier.testTag("obd_refresh_paired_btn")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Obnovit spárované", tint = palette.accent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    if (pairedDevices.isEmpty()) {
                        item {
                            Text(
                                text = "Zatím žádný spárovaný adaptér. Klikněte na \"Hledat ELM327\" pro spárování (PIN: 1234 nebo 0000).",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    } else {
                        items(pairedDevices, key = { "paired_${it.address}" }) { dev ->
                            val isActive = telemetry.obdDeviceName == dev.name &&
                                telemetry.obdStatus == ObdConnectionStatus.CONNECTED
                            BtDeviceRow(
                                device = dev,
                                actionLabel = if (isActive) "AKTIVNÍ" else "PŘIPOJIT",
                                accentColor = if (isActive) StatusConnected else palette.accent,
                                onClick = { onConnectObd(dev) },
                                modifier = Modifier.testTag("obd_paired_${dev.address.replace(":", "")}")
                            )
                        }
                    }

                    if (isScanning || discoveredDevices.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (isScanning) "NALEZENÁ ZAŘÍZENÍ V OKOLÍ (SKENUJI...)" else "NALEZENÁ ZAŘÍZENÍ (${discoveredDevices.size})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                color = Color(0xFF4CF0D0)
                            )
                        }
                        if (discoveredDevices.isEmpty()) {
                            item {
                                Text(
                                    text = "Zkontrolujte, že je ELM327 zasunutý v zásuvce a zapnuté zapalování.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted
                                )
                            }
                        } else {
                            items(discoveredDevices, key = { "disc_${it.address}" }) { dev ->
                                BtDeviceRow(
                                    device = dev,
                                    actionLabel = "SPÁROVAT",
                                    accentColor = Color(0xFF4CF0D0),
                                    onClick = { onPairAndConnectObd(dev) },
                                    modifier = Modifier.testTag("obd_disc_${dev.address.replace(":", "")}")
                                )
                            }
                        }
                    }
                }

                // Compact Maintenance Reminder Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.bgDeep.copy(alpha = 0.68f))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ObdMaintItem("Olej za", settings.maintenanceOilKm.ifBlank { "—" })
                    ObdMaintItem("STK", settings.maintenanceStkDate.ifBlank { "—" })
                    ObdMaintItem("Nájezd", settings.vehicleOdometerKm.ifBlank { "—" })
                }
            }
        }

        // RIGHT COLUMN: Tabbed Live Gauges + Data/DTC + Fault History
        Column(
            modifier = Modifier
                .weight(0.56f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header + 3-way view switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Speed, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                    Text(
                        text = settings.vehicleModel,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.bgDeep.copy(alpha = 0.78f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val tabs = listOf("BUDÍKY", "DATA & DTC", "HISTORIE (${faultHistory.size})")
                    tabs.forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) palette.accent else Color.Transparent,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedTab = idx }
                                .testTag("obd_tab_$idx")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else palette.textMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    // Live Compose Canvas arc gauge cluster
                    ObdGaugeCluster(
                        telemetry = telemetry,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                    // Compact status & quick DTC action bar under the gauges
                    val noFaults = telemetry.faultCodes.isEmpty()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.panelBg,
                        border = BorderStroke(
                            1.dp,
                            if (noFaults) StatusConnected.copy(alpha = 0.45f) else StatusAlert.copy(alpha = 0.75f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (noFaults) Icons.Default.CheckCircle else Icons.Default.Warning,
                                    contentDescription = "Stav chyb",
                                    tint = if (noFaults) StatusConnected else StatusAlert,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = when {
                                        telemetry.obdStatus == ObdConnectionStatus.DISCONNECTED ->
                                            "Odpojeno · hodnoty jsou neaktivní"
                                        noFaults -> "ECU OK · 0 aktivních chyb"
                                        else -> "Aktivní chyby: ${telemetry.faultCodes.joinToString(", ")}"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (noFaults) palette.textPrimary else StatusAlert,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = onReadFaults,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(48.dp).testTag("obd_quick_read_dtc_btn")
                                ) {
                                    Text("Číst DTC", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                }
                                if (!noFaults) {
                                    Button(
                                        onClick = { selectedTab = 1 },
                                        colors = ButtonDefaults.buttonColors(containerColor = StatusAlert),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("Detail", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // 8 Live PID Widgets Grid
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.55f)
                    ) {
                        items(HudWidgetType.entries) { w ->
                            TelemetryWidgetCard(
                                widget = w,
                                telemetry = telemetry,
                                onClick = { if (w == HudWidgetType.TRIP_KM) onResetTrip() }
                            )
                        }
                    }

                    // Mode 03 / 04 Fault Codes Panel with Czech descriptions
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.panelBg,
                        border = BorderStroke(
                            1.dp,
                            if (telemetry.faultCodes.isEmpty()) StatusConnected.copy(alpha = 0.45f)
                            else StatusAlert.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.45f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            val noFaults = telemetry.faultCodes.isEmpty()
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (noFaults) Icons.Default.CheckCircle else Icons.Default.Warning,
                                    contentDescription = "Stav chyb",
                                    tint = if (noFaults) StatusConnected else StatusAlert,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = when {
                                        telemetry.obdStatus == ObdConnectionStatus.DISCONNECTED ->
                                            "HLÁŠENÍ CHYB (DTC) · Připojte ELM327"
                                        noFaults -> "VŠECHNY SYSTÉMY OK · 0 chybových kódů"
                                        else -> "NALEZENÉ CHYBY ECU (${telemetry.faultCodes.size})"
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (noFaults) StatusConnected else StatusAlert,
                                    maxLines = 1
                                )
                            }

                            if (!noFaults) {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .padding(vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    items(telemetry.faultCodes) { code ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(StatusAlert.copy(alpha = 0.14f))
                                                .padding(horizontal = 10.dp, vertical = 5.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = code,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                color = StatusAlert
                                            )
                                            Text(
                                                text = Obd2BluetoothManager.describeDtcCs(code),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = "Řídicí jednotka motoru, ABS a sběrnice CAN nehlásí žádné uložené závady.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onReadFaults,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("obd_read_dtc_btn")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Číst chyby (Mode 03)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                }
                                Button(
                                    onClick = onClearFaults,
                                    colors = ButtonDefaults.buttonColors(containerColor = StatusAlert.copy(alpha = 0.90f)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("obd_clear_dtc_btn")
                                ) {
                                    Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Smazat chyby (Mode 04)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                        }
                    }
                }

                else -> {
                    // Persistent Timestamped Fault History Log
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.panelBg,
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.History, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "HISTORIE CHYB OBD2 (${faultHistory.size})",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = palette.accent
                                    )
                                }
                                if (faultHistory.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = onClearFaultHistory,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("obd_clear_history_btn")
                                    ) {
                                        Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Vymazat historii", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                            }

                            if (faultHistory.isEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = StatusConnected, modifier = Modifier.size(34.dp))
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "Zatím žádné zaznamenané závady",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "Jakmile ELM327 načte nebo vymaže chybové kódy (Mode 03/04), uloží se sem s časem.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted
                                    )
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    items(faultHistory, key = { "${it.timestampMs}_${it.code}_${it.statusLabelCs}" }) { entry ->
                                        val isCleared = entry.statusLabelCs.equals("Smazáno", ignoreCase = true)
                                        val badgeColor = if (isCleared) StatusConnected else StatusAlert
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(palette.bgDeep.copy(alpha = 0.7f))
                                                .padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(
                                                        text = entry.code,
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                        color = badgeColor
                                                    )
                                                    Text(
                                                        text = entry.timestampText,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                        color = palette.textMuted
                                                    )
                                                }
                                                Text(
                                                    text = entry.descriptionCs,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.textPrimary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = badgeColor.copy(alpha = 0.18f)
                                            ) {
                                                Text(
                                                    text = entry.statusLabelCs.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 9.sp
                                                    ),
                                                    color = badgeColor,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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
        }
    }
}

@Composable
private fun BtDeviceRow(
    device: BluetoothDeviceInfo,
    actionLabel: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = palette.bgDeep.copy(alpha = 0.65f),
        border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.42f)),
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = device.address,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = palette.textMuted
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accentColor.copy(alpha = 0.18f)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun ObdMaintItem(label: String, value: String) {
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
            maxLines = 1
        )
    }
}
