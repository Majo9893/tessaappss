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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ObdConnectionStatus
import com.example.services.PodofoBridgeStatus
import com.example.ui.theme.LocalHudPalette
import com.example.ui.theme.StatusConnected
import com.example.ui.theme.StatusWarning

/**
 * Compact live status pill placed on the persistent bottom navigation bar so every
 * one of the 7 tabs displays live Podofo head-unit, MediaSession, OBD-II, permissions,
 * and broadcast/vendor API status at a glance.
 */
@Composable
fun PodofoBridgePill(
    status: PodofoBridgeStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    val okColor = when {
        status.obdStatus == ObdConnectionStatus.CONNECTED && status.allCriticalPermissionsGranted -> StatusConnected
        status.mediaSessionActive && status.grantedPermissionCount > 0 -> palette.accent
        else -> StatusWarning
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = palette.bgDeep.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, okColor.copy(alpha = 0.55f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("podofo_bridge_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(okColor)
            )
            Text(
                text = "SYS ${status.grantedPermissionCount}/${status.totalPermissionCount}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = okColor,
                maxLines = 1
            )
            if (status.mediaSessionActive) {
                Text(
                    text = "· MS",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                    color = StatusConnected,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun PodofoBridgeDialog(
    status: PodofoBridgeStatus,
    activeTabLabel: String,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalHudPalette.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF061121),
            border = BorderStroke(1.4.dp, palette.accent.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Router, contentDescription = null, tint = palette.accent, modifier = Modifier.size(22.dp))
                        Column {
                            Text(
                                text = "NAPOJENÍ RÁDIA PODOFO · $activeTabLabel",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = palette.accent
                            )
                            Text(
                                text = "${status.headUnitModel} · ${status.androidVersion}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Zavřít", tint = Color.White)
                    }
                }

                // Grid of real integration layers
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BridgeInfoCard(
                        title = "MediaSession",
                        value = if (status.mediaSessionActive) {
                            if (status.mediaSessionPlaying) "Aktivní · hraje" else "Aktivní · pauza"
                        } else "Neaktivní",
                        detail = status.mediaSessionTitle.ifBlank { "Připraveno pro ovládání na volantu" },
                        accent = if (status.mediaSessionActive) StatusConnected else StatusWarning,
                        modifier = Modifier.weight(1f)
                    )
                    BridgeInfoCard(
                        title = "OBD-II / GPS Link",
                        value = status.obdDeviceLabel,
                        detail = if (status.gpsActive) "GPS signál aktivní" else "GPS čeká na fix",
                        accent = if (status.obdStatus == ObdConnectionStatus.CONNECTED || status.gpsActive) StatusConnected else StatusWarning,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BridgeInfoCard(
                        title = "Broadcasty / Intenty (${status.broadcastCount})",
                        value = status.lastBroadcastAction,
                        detail = if (status.lastBroadcastTime.isNotBlank()) "Poslední: ${status.lastBroadcastTime}" else "Poslouchá com.octahud.* a vendor intenty",
                        accent = palette.accent,
                        modifier = Modifier.weight(1f)
                    )
                    BridgeInfoCard(
                        title = "AIDL / Vendor SDK",
                        value = status.vendorApiLabelCs,
                        detail = if (status.detectedVendorPackages.isNotEmpty()) {
                            status.detectedVendorPackages.joinToString(", ")
                        } else {
                            "Žádné proprietární balíčky rádia (TS/XYAuto/Microntek) nenalezeny"
                        },
                        accent = if (status.detectedVendorPackages.isNotEmpty()) StatusConnected else palette.textMuted,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Real Runtime Permissions Audit
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF0A192D),
                    border = BorderStroke(1.dp, palette.panelBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "OPRÁVNĚNÍ (${status.grantedPermissionCount}/${status.totalPermissionCount})",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.accent
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            status.permissions.forEach { item ->
                                val tint = if (item.granted) StatusConnected else StatusWarning
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = tint.copy(alpha = 0.14f),
                                    border = BorderStroke(0.8.dp, tint.copy(alpha = 0.55f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (item.granted) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                            contentDescription = null,
                                            tint = tint,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = item.labelCs,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onRefresh,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Obnovit stav", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

@Composable
private fun BridgeInfoCard(
    title: String,
    value: String,
    detail: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0A192D),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = Color(0xFF94A3B8),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
