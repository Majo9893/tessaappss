package com.example.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.EventSeat
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SettingsInputComponent
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.FuseEntry
import com.example.data.LauncherSettings
import com.example.data.OctaviaCatalogData
import com.example.data.OctaviaCatalogPart
import com.example.data.ServiceBookEntry
import com.example.data.TelemetryState
import com.example.data.TripLogEntry
import com.example.ui.components.CroppedHologramImage
import com.example.ui.components.ENGINE_BAY_VIEW_CROP
import com.example.ui.components.HOLO_SHOWCASE_ANGLES
import com.example.ui.components.HOLO_VARIANT_KEY_PREFIX
import com.example.ui.components.ServiceBookSplitContent
import com.example.ui.components.activeSubsystemKeyForAngle
import com.example.ui.components.nearestShowcaseAngle
import com.example.ui.components.octaviaTurntableDrawableFor
import com.example.ui.theme.LocalHudPalette
import com.example.ui.theme.StatusConnected
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

enum class VehicleSubsystem(
    val key: String,
    val titleCs: String,
    val shortTitleCs: String,
    val subtitleCs: String,
    val imageRes: Int,
    val icon: ImageVector,
    val accentColor: Color
) {
    MOTOR(
        key = "motor",
        titleCs = "MOTOR",
        shortTitleCs = "MOTOR",
        subtitleCs = "1.9 TDI 66 kW · prostor + 10 dílů",
        imageRes = R.drawable.octavia_holo_engine_bay,
        icon = Icons.Default.Build,
        accentColor = Color(0xFF00E5FF)
    ),
    INTERIER(
        key = "interier",
        titleCs = "INTERIÉR",
        shortTitleCs = "INTERIÉR",
        subtitleCs = "Otevření dveří · kabina & ambient",
        imageRes = R.drawable.img_octavia_interior_hologram_1798510592656,
        icon = Icons.Default.EventSeat,
        accentColor = Color(0xFFCE93D8)
    ),
    KAROSERIE(
        key = "karoserie",
        titleCs = "KAROSERIE",
        shortTitleCs = "KAROSERIE",
        subtitleCs = "Facelift / RS / světla / kola",
        imageRes = R.drawable.img_octavia_body_hologram_1798510592910,
        icon = Icons.Default.DirectionsCar,
        accentColor = Color(0xFF4CF0A0)
    ),
    PODVOZEK(
        key = "podvozek",
        titleCs = "PODVOZEK",
        shortTitleCs = "PODVOZEK",
        subtitleCs = "6 částí · OEM kódy & servis",
        imageRes = R.drawable.octavia_holo_chassis_grid,
        icon = Icons.Default.SettingsInputComponent,
        accentColor = Color(0xFFFFB74D)
    ),
    ELEKTRO(
        key = "elektro",
        titleCs = "ELEKTROINSTALACE",
        shortTitleCs = "ELEKTRO",
        subtitleCs = "Kabeláž, svazky & pojistky 1–44",
        imageRes = R.drawable.octavia_holo_wiring_car,
        icon = Icons.Default.ElectricBolt,
        accentColor = Color(0xFFFFD600)
    )
}

private fun catalogPartsFor(subsystem: VehicleSubsystem): List<OctaviaCatalogPart> = when (subsystem) {
    VehicleSubsystem.MOTOR -> OctaviaCatalogData.motorBayPins
    VehicleSubsystem.INTERIER -> OctaviaCatalogData.interierParts
    VehicleSubsystem.KAROSERIE -> OctaviaCatalogData.karoserieParts
    VehicleSubsystem.PODVOZEK -> OctaviaCatalogData.podvozekParts
    VehicleSubsystem.ELEKTRO -> OctaviaCatalogData.elektroParts
}

private fun findCatalogPartByKey(partKey: String): Pair<VehicleSubsystem, OctaviaCatalogPart>? {
    val allLists = listOf(
        VehicleSubsystem.MOTOR to OctaviaCatalogData.motorBayPins,
        VehicleSubsystem.MOTOR to OctaviaCatalogData.motorGridCards,
        VehicleSubsystem.INTERIER to OctaviaCatalogData.interierParts,
        VehicleSubsystem.KAROSERIE to OctaviaCatalogData.karoserieParts,
        VehicleSubsystem.PODVOZEK to OctaviaCatalogData.podvozekParts,
        VehicleSubsystem.ELEKTRO to OctaviaCatalogData.elektroParts
    )
    allLists.forEach { (sub, list) ->
        list.firstOrNull { it.key == partKey }?.let { return sub to it }
    }
    return null
}

/**
 * Pure Info vozu & 3D 360° Hologram hub featuring all 5 Škoda Octavia Mk1 (1U) 1.9 TDI 66 kW modules:
 * MOTOR, INTERIÉR, KAROSERIE, PODVOZEK, and ELEKTROINSTALACE (with full 1-44 fuse box),
 * all opening into the shared Split-Screen Detail & Servisní kniha view.
 */
@Composable
fun VehicleInfo360Screen(
    telemetry: TelemetryState,
    settings: LauncherSettings,
    tripHistory: List<TripLogEntry>,
    serviceBookEntries: List<ServiceBookEntry>,
    onSavePartNote: (String, String) -> Unit,
    onAddServiceBookEntry: (
        partKey: String,
        partLabelCs: String,
        dateText: String,
        odometerKm: String,
        description: String,
        costCzk: String,
        nextServiceNote: String
    ) -> Unit,
    onDeleteServiceBookEntry: (Long) -> Unit,
    onClearTripHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    var activeSubsystem by remember { mutableStateOf<VehicleSubsystem?>(null) }
    var directSplitPart by remember { mutableStateOf<OctaviaCatalogPart?>(null) }
    var rightTabIndex by remember { mutableIntStateOf(0) }

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left: Clean empty dark stage with ONLY the slowly rotating 360° Octavia Mk1 hologram
        Surface(
            modifier = Modifier
                .weight(0.52f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF01040A),
            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.25f))
        ) {
            LiveInfo360Stage(
                onSelectSubsystem = { targetSub ->
                    directSplitPart = null
                    activeSubsystem = targetSub
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Right: Vehicle Specs, 5 Hologram Modules, Service Book / Notes & Trip History
        Surface(
            modifier = Modifier
                .weight(0.48f)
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            text = settings.vehicleModel.ifBlank { "Škoda Octavia Mk1 (1U)" },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "${settings.vehicleEngine.ifBlank { "1.9 TDI 66 kW (AGR / ALH)" }} · 5 modulů + servisní kniha",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = palette.textMuted
                        )
                    }
                }

                // 3-tab switcher: 360° SYSTÉMY | SERVIS (N) | JÍZDY (N)
                val legacyNotesCount = settings.partNotes.count { (k, v) -> !k.startsWith(HOLO_VARIANT_KEY_PREFIX) && v.isNotBlank() }
                val totalRecords = serviceBookEntries.size + legacyNotesCount
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.bgDeep.copy(alpha = 0.78f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val tabItems = listOf(
                        "360° SYSTÉMY (5)",
                        "SERVIS ($totalRecords)",
                        "JÍZDY (${tripHistory.size})"
                    )
                    tabItems.forEachIndexed { idx, label ->
                        val selected = rightTabIndex == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .height(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) palette.accent else Color.Transparent)
                                .clickable { rightTabIndex = idx }
                                .testTag("info_tab_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else palette.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                when (rightTabIndex) {
                    0 -> {
                        // Compact specs bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.bgDeep.copy(alpha = 0.68f))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            SpecCell("SPZ", settings.vehiclePlate.ifBlank { "Neuvedeno" })
                            SpecCell("Nájezd", settings.vehicleOdometerKm.ifBlank { "—" })
                            SpecCell("Olej za", settings.maintenanceOilKm.ifBlank { "—" })
                            SpecCell("STK", settings.maintenanceStkDate.ifBlank { "—" })
                        }

                        // 5 Module Launch Cards
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(VehicleSubsystem.entries) { sub ->
                                val count = countSubsystemRecords(sub, settings, serviceBookEntries)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = sub.accentColor.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, sub.accentColor.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            directSplitPart = null
                                            activeSubsystem = sub
                                        }
                                        .testTag("open_subsystem_${sub.key}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(sub.accentColor.copy(alpha = 0.22f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(sub.icon, contentDescription = sub.titleCs, tint = sub.accentColor, modifier = Modifier.size(18.dp))
                                            }
                                            Column {
                                                Text(
                                                    text = sub.titleCs,
                                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold),
                                                    color = palette.textPrimary,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = sub.subtitleCs,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                                    color = palette.textMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(7.dp),
                                            color = palette.bgDeep.copy(alpha = 0.72f)
                                        ) {
                                            Text(
                                                text = if (count > 0) "$count zázn." else "OTEVŘÍT",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp),
                                                color = if (count > 0) StatusConnected else sub.accentColor,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        // Combined Service Book History (newest first)
                        if (serviceBookEntries.isEmpty() && legacyNotesCount == 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.bgDeep.copy(alpha = 0.55f))
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.EditNote, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(32.dp))
                                    Text(
                                        text = "Servisní kniha je prázdná",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "Klepněte na libovolný díl v modulech Motor, Interiér, Karoserie, Podvozek nebo Elektroinstalace a uložte první záznam.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(serviceBookEntries, key = { it.id }) { entry ->
                                    val found = findCatalogPartByKey(entry.partKey)
                                    val accent = found?.second?.color ?: palette.accent
                                    Surface(
                                        shape = RoundedCornerShape(11.dp),
                                        color = palette.bgDeep.copy(alpha = 0.72f),
                                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(11.dp))
                                            .clickable {
                                                if (found != null) {
                                                    directSplitPart = found.second
                                                    activeSubsystem = found.first
                                                }
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 10.dp, top = 7.dp, bottom = 7.dp, end = 4.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = "${entry.partLabelCs} · ${entry.dateText}" +
                                                        if (entry.odometerKm.isNotBlank()) " · ${entry.odometerKm} km" else "",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                                    color = accent,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = entry.description,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                                    color = palette.textPrimary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(onClick = { onDeleteServiceBookEntry(entry.id) }) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Odstranit", tint = palette.textMuted, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        // Auto-saved Trip History
                        val totalKm = remember(tripHistory) { tripHistory.sumOf { it.distanceKm.toDouble() }.toFloat() }
                        val maxEver = remember(tripHistory) { tripHistory.maxOfOrNull { it.maxSpeedKmh } ?: 0 }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.bgDeep.copy(alpha = 0.68f))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("POČET JÍZD", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = palette.textMuted)
                                Text("${tripHistory.size}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.accent)
                            }
                            Column {
                                Text("CELKEM KM", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = palette.textMuted)
                                Text(String.format("%.1f km", totalKm), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = StatusConnected)
                            }
                            Column {
                                Text("MAX RYCHL.", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = palette.textMuted)
                                Text(if (maxEver > 0) "$maxEver km/h" else "—", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                            }
                            if (tripHistory.isNotEmpty()) {
                                IconButton(
                                    onClick = onClearTripHistory,
                                    modifier = Modifier.testTag("trip_clear_history_btn")
                                ) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Vymazat historii jízd", tint = palette.textMuted)
                                }
                            }
                        }

                        if (tripHistory.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(12.dp))
                                    .background(palette.bgDeep.copy(alpha = 0.55f)).padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.Route, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(32.dp))
                                    Text("Zatím žádné uložené jízdy", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                    Text("Jízdy se automaticky uloží při vypnutí aplikace nebo vynulování trasy v OBD2.", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                }
                            }
                        } else {
                            LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(tripHistory, key = { it.id }) { trip ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.bgDeep.copy(alpha = 0.72f),
                                        border = BorderStroke(0.9.dp, palette.accent.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(trip.dateText.ifBlank { "Jízda" }, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                                Text(
                                                    "${trip.durationMinutes} min · Ø ${trip.avgSpeedKmh} km/h · max ${trip.maxSpeedKmh} km/h",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = palette.textMuted
                                                )
                                            }
                                            Text(String.format("%.2f km", trip.distanceKm), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = StatusConnected)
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

    activeSubsystem?.let { subsystem ->
        OctaviaModuleHologramDialog(
            initialSubsystem = subsystem,
            initialSplitPart = directSplitPart,
            telemetry = telemetry,
            settings = settings,
            serviceBookEntries = serviceBookEntries,
            onSavePartVariant = { partKey, variantId ->
                onSavePartNote("$HOLO_VARIANT_KEY_PREFIX$partKey", variantId)
            },
            onAddServiceBookEntry = onAddServiceBookEntry,
            onDeleteServiceBookEntry = onDeleteServiceBookEntry,
            onDismiss = {
                directSplitPart = null
                activeSubsystem = null
            }
        )
    }
}

private fun countSubsystemRecords(
    sub: VehicleSubsystem,
    settings: LauncherSettings,
    entries: List<ServiceBookEntry>
): Int {
    val prefix = when (sub) {
        VehicleSubsystem.MOTOR -> "motor_"
        VehicleSubsystem.PODVOZEK -> "podv_"
        VehicleSubsystem.INTERIER -> "int_"
        VehicleSubsystem.KAROSERIE -> "kar_"
        VehicleSubsystem.ELEKTRO -> "el_"
    }
    val sbCount = entries.count { it.partKey.startsWith(prefix) }
    val noteCount = settings.partNotes.count { (k, v) -> !k.startsWith(HOLO_VARIANT_KEY_PREFIX) && k.startsWith(prefix) && v.isNotBlank() }
    return sbCount + noteCount
}

/**
 * Pure empty-background 360° real Škoda Octavia Mk1 hologram turntable:
 * - Slow, calm auto-rotation (48s per full 360° turn = 7.5°/sec)
 * - Smooth horizontal finger drag (pauses auto-rotation while dragging & for 3.2s after release)
 * - Shows ONLY ONE simple circular glowing icon badge placed DIRECTLY ON the active car part:
 *   - 0°   -> MOTOR    (front hood / engine bay)
 *   - 45°  -> PODVOZEK (front wheel & suspension)
 *   - 90°  -> ELEKTRO  (front fender / A-pillar wiring)
 *   - 135° -> INTERIÉR (front left door — tap triggers door highlight & animated reveal!)
 *   - 315° -> KAROSERIE (front right bodywork / doors)
 * - Clean empty dark background — NO extra turntable rings, ticks, blobs, or scanlines!
 */
@Composable
private fun LiveInfo360Stage(
    onSelectSubsystem: (VehicleSubsystem) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var yawDeg by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var lastInteractionNs by remember { mutableLongStateOf(0L) }
    var doorAnimating by remember { mutableStateOf(false) }
    val doorOpenAnim = remember { Animatable(0f) }
    val targetYawAnim = remember { Animatable(0f) }

    // Frame-synced calm auto-rotation that seamlessly yields to finger dragging
    LaunchedEffect(Unit) {
        var prevNs = 0L
        while (true) {
            withFrameNanos { nowNs ->
                if (prevNs != 0L && !isDragging && !doorAnimating && !targetYawAnim.isRunning) {
                    val idleEnough = lastInteractionNs == 0L || (nowNs - lastInteractionNs) > 3_200_000_000L
                    if (idleEnough) {
                        val dtSec = ((nowNs - prevNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        // 7.5 deg/sec => calm 48-second full 360° rotation
                        yawDeg = (yawDeg + dtSec * 7.5f) % 360f
                    }
                }
                prevNs = nowNs
            }
        }
    }

    val inf = rememberInfiniteTransition(label = "live_360_pulse")
    val pulse by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Restart),
        label = "holo_pulse"
    )
    val breathe by inf.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "holo_breathe"
    )

    val effectiveYaw = if (doorAnimating) 135f else ((yawDeg % 360f) + 360f) % 360f
    val activeKey = activeSubsystemKeyForAngle(effectiveYaw)
    val activeSub = VehicleSubsystem.entries.firstOrNull { it.key == activeKey } ?: VehicleSubsystem.MOTOR
    val displayAngle = nearestShowcaseAngle(effectiveYaw)

    // Smooth 8-angle cross-blend math across the 500×420 transparent Octavia hologram renders
    val stepDeg = 45f
    val lowerIdx = (effectiveYaw / stepDeg).toInt() % 8
    val upperIdx = (lowerIdx + 1) % 8
    val blend = (effectiveYaw % stepDeg) / stepDeg
    val lowerRes = octaviaTurntableDrawableFor(lowerIdx * 45)
    val upperRes = octaviaTurntableDrawableFor(upperIdx * 45)

    // Exact normalized coordinates ON the actual car part (calibrated to 500×420 Octavia PNGs)
    val partAnchorOnCar = when (activeSub) {
        VehicleSubsystem.MOTOR -> Offset(0.50f, 0.72f)      // front hood / engine bay (0°)
        VehicleSubsystem.PODVOZEK -> Offset(0.47f, 0.87f)   // front wheel / suspension (45°)
        VehicleSubsystem.ELEKTRO -> Offset(0.34f, 0.68f)    // front fender / wiring spine (90°)
        VehicleSubsystem.INTERIER -> Offset(0.31f, 0.69f)   // front left door (135°)
        VehicleSubsystem.KAROSERIE -> Offset(0.66f, 0.63f)  // front right bodywork / doors (315°)
    }

    val launchSubsystem: (VehicleSubsystem) -> Unit = { target ->
        if (target == VehicleSubsystem.INTERIER && !doorAnimating) {
            scope.launch {
                doorAnimating = true
                doorOpenAnim.snapTo(0f)
                doorOpenAnim.animateTo(1f, tween(680, easing = FastOutSlowInEasing))
                delay(180)
                doorAnimating = false
                doorOpenAnim.snapTo(0f)
                onSelectSubsystem(VehicleSubsystem.INTERIER)
            }
        } else if (!doorAnimating) {
            onSelectSubsystem(target)
        }
    }

    val animateToAngle: (Int) -> Unit = { targetDeg ->
        scope.launch {
            val start = effectiveYaw
            val delta = ((targetDeg - start + 540f) % 360f) - 180f
            lastInteractionNs = System.nanoTime()
            targetYawAnim.snapTo(start)
            targetYawAnim.animateTo(
                targetValue = start + delta,
                animationSpec = tween(650, easing = FastOutSlowInEasing)
            ) {
                yawDeg = ((value % 360f) + 360f) % 360f
            }
            lastInteractionNs = System.nanoTime()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF01040A))
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        isDragging = true
                        lastInteractionNs = System.nanoTime()
                    },
                    onDragEnd = {
                        isDragging = false
                        lastInteractionNs = System.nanoTime()
                    },
                    onDragCancel = {
                        isDragging = false
                        lastInteractionNs = System.nanoTime()
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        if (!doorAnimating) {
                            yawDeg = ((yawDeg - dragAmount * 0.42f) % 360f + 360f) % 360f
                            lastInteractionNs = System.nanoTime()
                        }
                    }
                )
            }
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        // Aspect-locked car frame matching the exact 500×420 PNG dimensions so icons sit ON the exact car part
        val zoomFactor = 1f + 0.16f * doorOpenAnim.value
        BoxWithConstraints(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 26.dp)
                .aspectRatio(500f / 420f, matchHeightConstraintsFirst = true)
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoomFactor
                    scaleY = zoomFactor
                    translationX = size.width * 0.08f * doorOpenAnim.value
                }
        ) {
            val cw = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val ch = constraints.maxHeight.toFloat().coerceAtLeast(1f)

            // Real smoothly cross-blended 360° Škoda Octavia Mk1 hologram (ONLY the car, empty background!)
            Image(
                painter = painterResource(id = lowerRes),
                contentDescription = "Škoda Octavia Mk1 360° hologram",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = (1f - blend).coerceIn(0f, 1f) }
            )
            if (blend > 0.004f) {
                Image(
                    painter = painterResource(id = upperRes),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = blend.coerceIn(0f, 1f) }
                )
            }

            // Soft radial spotlight + pulsing ring strictly ON the active car part
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pt = Offset(size.width * partAnchorOnCar.x, size.height * partAnchorOnCar.y)
                val haloR = minOf(size.width, size.height) * (if (doorAnimating) 0.24f else 0.16f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            activeSub.accentColor.copy(alpha = if (doorAnimating) 0.44f else 0.26f * breathe),
                            Color.Transparent
                        ),
                        center = pt,
                        radius = haloR
                    ),
                    radius = haloR,
                    center = pt
                )

                val ringR = minOf(size.width, size.height) * (0.065f + 0.055f * pulse)
                drawCircle(
                    color = activeSub.accentColor.copy(alpha = (1f - pulse) * 0.72f),
                    radius = ringR,
                    center = pt,
                    style = Stroke(width = 2.0f)
                )

                // Front door animated reveal line when opening 135° INTERIÉR
                if (doorOpenAnim.value > 0.02f) {
                    val slitX = pt.x + size.width * 0.10f * doorOpenAnim.value
                    drawLine(
                        brush = Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xFFCE93D8).copy(alpha = 0.92f), Color.White.copy(alpha = 0.88f), Color.Transparent)
                        ),
                        start = Offset(slitX, size.height * 0.48f),
                        end = Offset(slitX, size.height * 0.86f),
                        strokeWidth = 3.8f
                    )
                }
            }

            // ONLY ONE simple circular glowing icon badge placed DIRECTLY ON the active part of the car
            val badgeTouchPx = with(density) { 54.dp.roundToPx() }
            val leftPx = ((partAnchorOnCar.x * cw).roundToInt() - badgeTouchPx / 2)
                .coerceIn(0, (cw.toInt() - badgeTouchPx).coerceAtLeast(0))
            val topPx = ((partAnchorOnCar.y * ch).roundToInt() - badgeTouchPx / 2)
                .coerceIn(0, (ch.toInt() - badgeTouchPx).coerceAtLeast(0))

            Column(
                modifier = Modifier
                    .offset { IntOffset(leftPx, topPx) }
                    .testTag("subsystem_btn_${activeSub.key}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(activeSub.accentColor.copy(alpha = 0.22f + 0.12f * breathe))
                        .border(2.dp, activeSub.accentColor, CircleShape)
                        .clickable { launchSubsystem(activeSub) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = activeSub.icon,
                        contentDescription = activeSub.titleCs,
                        tint = Color.White,
                        modifier = Modifier.size(23.dp)
                    )
                }
                Text(
                    text = activeSub.shortTitleCs,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp,
                        shadow = Shadow(color = Color.Black, offset = Offset(0f, 1.5f), blurRadius = 5f)
                    ),
                    color = activeSub.accentColor
                )
            }
        }

        // Minimal angle dots along bottom (0°, 45°, 90°, 135°, 315°)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 0.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HOLO_SHOWCASE_ANGLES.forEach { stopDeg ->
                val stopKey = activeSubsystemKeyForAngle(stopDeg.toFloat())
                val stopSub = VehicleSubsystem.entries.first { it.key == stopKey }
                val isCurrent = stopSub == activeSub
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable { animateToAngle(stopDeg) }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .testTag("angle_dot_$stopDeg")
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isCurrent) 11.dp else 7.dp)
                            .clip(CircleShape)
                            .background(if (isCurrent) stopSub.accentColor else stopSub.accentColor.copy(alpha = 0.35f))
                    )
                    Text(
                        text = "$stopDeg°",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.sp,
                            fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Normal
                        ),
                        color = if (isCurrent) Color.White else Color.White.copy(alpha = 0.55f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SpecCell(label: String, value: String) {
    val palette = LocalHudPalette.current
    Column(modifier = Modifier.width(84.dp)) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), color = palette.textMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Full-screen interactive 5-module hologram switcher dialog:
 * - Quick top tab bar switching MOTOR | INTERIÉR | KAROSERIE | PODVOZEK | ELEKTRO
 * - Module sub-view switchers (Motorový prostor vs Karty 10; Podvozek Díly vs Poznámky;
 *   Elektroinstalace Celkové schéma vs Okruhy 6 vs Pojistková skříň 1–44 + S176–S180)
 * - Tapping ANY component pin or card opens the shared Split-Screen Detail & Servisní kniha.
 */
@Composable
private fun OctaviaModuleHologramDialog(
    initialSubsystem: VehicleSubsystem,
    initialSplitPart: OctaviaCatalogPart?,
    telemetry: TelemetryState,
    settings: LauncherSettings,
    serviceBookEntries: List<ServiceBookEntry>,
    onSavePartVariant: (String, String) -> Unit,
    onAddServiceBookEntry: (String, String, String, String, String, String, String) -> Unit,
    onDeleteServiceBookEntry: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalHudPalette.current
    val isPreview = LocalInspectionMode.current
    val scope = rememberCoroutineScope()

    var subsystem by remember(initialSubsystem) { mutableStateOf(initialSubsystem) }
    var splitPart by remember(initialSubsystem, initialSplitPart) { mutableStateOf(initialSplitPart) }
    var subViewIndex by remember(subsystem) { mutableIntStateOf(0) }
    var fuseQuery by remember { mutableStateOf("") }
    var showEngineBayFuses by remember { mutableStateOf(false) }
    var focusedPartKey by remember(subsystem, subViewIndex) { mutableStateOf<String?>(null) }

    val sceneZoom = remember(subsystem) { Animatable(0.84f) }
    val focusScale = remember { Animatable(1f) }
    val focusShiftX = remember { Animatable(0f) }
    val focusShiftY = remember { Animatable(0f) }
    val doorOpen = remember(subsystem) { Animatable(if (subsystem == VehicleSubsystem.INTERIER) 0f else 1f) }
    val hoodOpen = remember(subsystem) { Animatable(if (subsystem == VehicleSubsystem.MOTOR) 0f else 1f) }
    val morphWave = remember { Animatable(0f) }

    LaunchedEffect(subsystem, subViewIndex) {
        focusedPartKey = null
        focusScale.snapTo(1f)
        focusShiftX.snapTo(0f)
        focusShiftY.snapTo(0f)
        sceneZoom.snapTo(0.86f)
        sceneZoom.animateTo(1f, animationSpec = tween(520, easing = FastOutSlowInEasing))
        morphWave.snapTo(0f)
        launch {
            morphWave.animateTo(1f, animationSpec = tween(820, easing = FastOutSlowInEasing))
        }
        if (subsystem == VehicleSubsystem.MOTOR && subViewIndex == 0) {
            hoodOpen.snapTo(0f)
            hoodOpen.animateTo(1f, animationSpec = tween(780, easing = FastOutSlowInEasing))
        } else {
            hoodOpen.snapTo(1f)
        }
        if (subsystem == VehicleSubsystem.INTERIER) {
            doorOpen.snapTo(0f)
            doorOpen.animateTo(1f, animationSpec = tween(760, easing = FastOutSlowInEasing))
        } else {
            doorOpen.snapTo(1f)
        }
    }

    val openPartWithFocusZoom: (OctaviaCatalogPart, Boolean) -> Unit = { part, zoomFromSchematic ->
        if (zoomFromSchematic) {
            scope.launch {
                focusedPartKey = part.key
                val targetX = (0.5f - part.xFrac) * 0.65f
                val targetY = (0.5f - part.yFrac) * 0.65f
                launch { focusScale.animateTo(1.78f, tween(270, easing = FastOutSlowInEasing)) }
                launch { focusShiftX.animateTo(targetX, tween(270, easing = FastOutSlowInEasing)) }
                launch { focusShiftY.animateTo(targetY, tween(270, easing = FastOutSlowInEasing)) }
                delay(240)
                splitPart = part
                focusedPartKey = null
                focusScale.snapTo(1f)
                focusShiftX.snapTo(0f)
                focusShiftY.snapTo(0f)
            }
        } else {
            splitPart = part
        }
    }

    val pulseInf = rememberInfiniteTransition(label = "pin_pulse")
    val pulse by pulseInf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "p"
    )

    Dialog(
        onDismissRequest = {
            if (splitPart != null) splitPart = null else onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF01040A),
            border = BorderStroke(1.dp, subsystem.accentColor.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth(0.97f)
                .fillMaxHeight(0.95f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header + 5-module hologram switcher bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(subsystem.icon, contentDescription = null, tint = subsystem.accentColor, modifier = Modifier.size(22.dp))
                    Column(modifier = Modifier.width(185.dp)) {
                        Text(
                            text = if (splitPart != null) splitPart!!.labelCs.uppercase() else subsystem.titleCs,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold),
                            color = subsystem.accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${settings.vehicleModel.ifBlank { "Octavia Mk1" }} · 1.9 TDI 66 kW",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = palette.textMuted,
                            maxLines = 1
                        )
                    }

                    // 5-Module Switcher Chips
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VehicleSubsystem.entries.forEach { mod ->
                            val selected = mod == subsystem
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = if (selected) mod.accentColor.copy(alpha = 0.24f) else Color(0xFF0A1626),
                                border = BorderStroke(
                                    if (selected) 1.3.dp else 0.7.dp,
                                    if (selected) mod.accentColor else palette.panelBorder
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(9.dp))
                                    .clickable {
                                        subsystem = mod
                                        splitPart = null
                                        subViewIndex = 0
                                    }
                                    .testTag("holo_switch_${mod.key}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(mod.icon, contentDescription = null, tint = if (selected) mod.accentColor else palette.textMuted, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = mod.shortTitleCs,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                        color = if (selected) Color.White else palette.textMuted
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_subsystem_hologram_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Zavřít schéma", tint = Color.White)
                    }
                }

                // If a part is selected, open SHARED SPLIT-SCREEN Detail & Service Book across ALL 5 modules!
                val currentSplit = splitPart
                if (currentSplit != null) {
                    val savedVar = settings.partNotes["$HOLO_VARIANT_KEY_PREFIX${currentSplit.key}"].orEmpty()
                    val entriesForPart = remember(serviceBookEntries, currentSplit.key) {
                        serviceBookEntries.filter { it.partKey == currentSplit.key }
                    }
                    ServiceBookSplitContent(
                        part = currentSplit,
                        subsystemTitleCs = subsystem.shortTitleCs,
                        fallbackImageRes = subsystem.imageRes,
                        vehicleModel = settings.vehicleModel.ifBlank { "Škoda Octavia Mk1 (1U)" },
                        defaultOdometerKm = settings.vehicleOdometerKm,
                        savedVariantId = savedVar,
                        partEntries = entriesForPart,
                        onBackToSchematic = { splitPart = null },
                        onSaveVariant = onSavePartVariant,
                        onAddServiceEntry = onAddServiceBookEntry,
                        onDeleteServiceEntry = onDeleteServiceBookEntry,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    // Sub-view switcher pills for MOTOR, PODVOZEK, and ELEKTRO
                    val subTabs = when (subsystem) {
                        VehicleSubsystem.MOTOR -> listOf("Motorový prostor (10)", "Karty komponentů (10)")
                        VehicleSubsystem.PODVOZEK -> listOf("Rozložení dílů (6)", "Servisní poznámky (6)")
                        VehicleSubsystem.ELEKTRO -> listOf("Celkové schéma", "Okruhy & svazky (6)", "Pojistková skříň (1–44)")
                        else -> emptyList()
                    }
                    if (subTabs.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            subTabs.forEachIndexed { idx, label ->
                                val active = subViewIndex == idx
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (active) subsystem.accentColor.copy(alpha = 0.22f) else Color(0xFF0A1626),
                                    border = BorderStroke(
                                        if (active) 1.2.dp else 0.7.dp,
                                        if (active) subsystem.accentColor else palette.panelBorder
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(9.dp))
                                        .clickable { subViewIndex = idx }
                                        .testTag("subview_tab_${subsystem.key}_$idx")
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                        color = if (active) Color.White else palette.textMuted,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Fuse Box Special Interactive Split View (ELEKTRO -> tab 2)
                    if (subsystem == VehicleSubsystem.ELEKTRO && subViewIndex == 2) {
                        FuseBoxInteractiveSplitView(
                            fuseQuery = fuseQuery,
                            showEngineBay = showEngineBayFuses,
                            onQueryChange = { fuseQuery = it },
                            onToggleEngineBay = { showEngineBayFuses = it },
                            onOpenFuseBoxServiceBook = {
                                splitPart = OctaviaCatalogData.elektroParts.first { it.key == "el_pojistky" }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        // Real Škoda Octavia Mk1 Hologram Schematic (Left 62%, NO boxes/frames, NO wireframes!) + Component list (Right 38%)
                        val isEngineBayView = subsystem == VehicleSubsystem.MOTOR && subViewIndex == 0
                        val isEngineGridView = subsystem == VehicleSubsystem.MOTOR && subViewIndex == 1
                        val isChassisGridView = subsystem == VehicleSubsystem.PODVOZEK && subViewIndex == 0
                        val isChassisNotesView = subsystem == VehicleSubsystem.PODVOZEK && subViewIndex == 1
                        val isWiringCarView = subsystem == VehicleSubsystem.ELEKTRO && subViewIndex == 0
                        val isWiringGridView = subsystem == VehicleSubsystem.ELEKTRO && subViewIndex == 1

                        val activeParts = when (subsystem) {
                            VehicleSubsystem.MOTOR -> if (subViewIndex == 0) OctaviaCatalogData.motorBayPins else OctaviaCatalogData.motorGridCards
                            else -> catalogPartsFor(subsystem)
                        }
                        val schematicRes = when {
                            isEngineBayView -> R.drawable.octavia_holo_engine_bay
                            isEngineGridView -> R.drawable.octavia_holo_engine_grid
                            isChassisGridView -> R.drawable.octavia_holo_chassis_grid
                            isChassisNotesView -> R.drawable.octavia_holo_chassis_notes
                            isWiringCarView -> R.drawable.octavia_holo_wiring_car
                            isWiringGridView -> R.drawable.octavia_holo_wiring_grid
                            else -> subsystem.imageRes
                        }
                        val schematicAspect = if (isEngineBayView) ENGINE_BAY_VIEW_CROP.aspectRatio() else 16f / 9f

                        // Compute pixel-aligned dot coordinates for both car schematics and 5×2 / 3×2 grids
                        val hotspotCoords: List<Pair<OctaviaCatalogPart, Offset>> = remember(subsystem, subViewIndex, activeParts) {
                            when {
                                isEngineGridView -> {
                                    val cols = listOf(0.126f, 0.315f, 0.500f, 0.686f, 0.872f)
                                    val rows = listOf(0.337f, 0.741f)
                                    activeParts.mapIndexed { idx, part ->
                                        val cx = cols[idx % 5]
                                        val cy = rows[(idx / 5).coerceIn(0, 1)]
                                        part to Offset(cx, cy)
                                    }
                                }
                                isChassisGridView || isWiringGridView -> {
                                    val cols = listOf(0.188f, 0.500f, 0.812f)
                                    val rows = listOf(0.340f, 0.749f)
                                    activeParts.mapIndexed { idx, part ->
                                        val cx = cols[idx % 3]
                                        val cy = rows[(idx / 3).coerceIn(0, 1)]
                                        part to Offset(cx, cy)
                                    }
                                }
                                isChassisNotesView -> emptyList()
                                else -> activeParts.map { part -> part to Offset(part.xFrac, part.yFrac) }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // LEFT: Clean empty dark background showing ONLY the real Octavia hologram schematic & glowing circular part dots
                            Box(
                                modifier = Modifier
                                    .weight(0.62f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF01040A)),
                                contentAlignment = Alignment.Center
                            ) {
                                BoxWithConstraints(
                                    modifier = Modifier
                                        .aspectRatio(schematicAspect)
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            val totalScale = sceneZoom.value * focusScale.value
                                            scaleX = totalScale
                                            scaleY = totalScale
                                            translationX = size.width * focusShiftX.value
                                            translationY = size.height * focusShiftY.value
                                        }
                                ) {
                                    val boxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                                    val boxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                                    val targetPx = with(LocalDensity.current) { 48.dp.roundToPx() }

                                    if (isPreview) {
                                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Text("${subsystem.titleCs} · Hologram", color = subsystem.accentColor)
                                        }
                                    } else {
                                        Crossfade(targetState = schematicRes to isEngineBayView, label = "holo_schematic") { (res, useBayCrop) ->
                                            if (useBayCrop) {
                                                CroppedHologramImage(
                                                    resId = res,
                                                    crop = ENGINE_BAY_VIEW_CROP,
                                                    contentDescription = "Holografické schéma ${subsystem.titleCs}",
                                                    contentScale = ContentScale.FillBounds,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                AsyncImage(
                                                    model = res,
                                                    contentDescription = "Holografické schéma ${subsystem.titleCs}",
                                                    contentScale = ContentScale.FillBounds,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }

                                        // Soft radial color glow spotlight over each part (NO rectangular boxes/borders!)
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val cw = size.width
                                            val ch = size.height
                                            hotspotCoords.forEach { (part, norm) ->
                                                val isFocused = focusedPartKey == part.key
                                                val hasFocus = focusedPartKey != null
                                                val glowAlpha = when {
                                                    isFocused -> 0.56f
                                                    hasFocus -> 0.05f
                                                    else -> 0.22f + 0.08f * sin(pulse * 2f * PI).toFloat()
                                                }
                                                val rad = minOf(cw, ch) * (if (isFocused) 0.20f else 0.095f)
                                                val c = Offset(cw * norm.x, ch * norm.y)
                                                drawCircle(
                                                    brush = Brush.radialGradient(
                                                        colors = listOf(part.color.copy(alpha = glowAlpha), Color.Transparent),
                                                        center = c,
                                                        radius = rad
                                                    ),
                                                    radius = rad,
                                                    center = c
                                                )
                                                if (isFocused || !hasFocus) {
                                                    drawCircle(
                                                        color = part.color.copy(alpha = if (isFocused) 0.85f else 0.35f * (1f - pulse)),
                                                        radius = minOf(cw, ch) * (if (isFocused) 0.065f else 0.025f + 0.032f * pulse),
                                                        center = c,
                                                        style = Stroke(width = if (isFocused) 2.5f else 1.4f)
                                                    )
                                                }
                                            }
                                        }

                                        // Tiny clean circular clickable markers positioned exactly on each part
                                        hotspotCoords.forEach { (part, norm) ->
                                            val isFocused = focusedPartKey == part.key
                                            val hasFocus = focusedPartKey != null
                                            val halfPx = targetPx / 2
                                            val leftPx = (norm.x * boxW).roundToInt() - halfPx
                                            val topPx = (norm.y * boxH).roundToInt() - halfPx
                                            Box(
                                                modifier = Modifier
                                                    .offset { IntOffset(leftPx, topPx) }
                                                    .size(48.dp)
                                                    .graphicsLayer { alpha = if (hasFocus && !isFocused) 0.18f else 1f }
                                                    .clickable {
                                                        openPartWithFocusZoom(
                                                            part.copy(xFrac = norm.x, yFrac = norm.y),
                                                            true
                                                        )
                                                    }
                                                    .testTag("holo_pin_${part.key}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(if (isFocused) 18.dp else 11.dp)
                                                        .clip(CircleShape)
                                                        .background(part.color.copy(alpha = if (isFocused) 0.95f else 0.55f))
                                                        .border(if (isFocused) 2.dp else 1.2.dp, Color.White.copy(alpha = if (isFocused) 1f else 0.72f), CircleShape)
                                                )
                                            }
                                        }

                                        // Frameless floating Czech label ONLY for the focused/tapped part
                                        if (focusedPartKey != null) {
                                            hotspotCoords.firstOrNull { it.first.key == focusedPartKey }?.let { (part, norm) ->
                                                val lblLeft = ((norm.x * boxW).roundToInt() - 72).coerceIn(8, (boxW.toInt() - 180).coerceAtLeast(8))
                                                val lblTop = ((norm.y * boxH).roundToInt() - 48).coerceIn(8, (boxH.toInt() - 32).coerceAtLeast(8))
                                                Text(
                                                    text = part.labelCs,
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        shadow = Shadow(color = Color.Black, offset = Offset(0f, 1.5f), blurRadius = 6f)
                                                    ),
                                                    color = part.color,
                                                    modifier = Modifier.offset { IntOffset(lblLeft, lblTop) }
                                                )
                                            }
                                        }

                                        // Animated Hood-Opening Reveal for MOTOR (subViewIndex == 0)
                                        if (isEngineBayView && hoodOpen.value < 0.99f) {
                                            Canvas(modifier = Modifier.fillMaxSize()) {
                                                val coverH = size.height * (1f - hoodOpen.value)
                                                drawRect(
                                                    color = Color(0xFF01040A).copy(alpha = 0.92f * (1f - hoodOpen.value * 0.4f)),
                                                    topLeft = Offset.Zero,
                                                    size = Size(size.width, coverH)
                                                )
                                                drawLine(
                                                    brush = Brush.horizontalGradient(
                                                        listOf(Color.Transparent, Color(0xFF00E5FF), Color.White, Color(0xFF00E5FF), Color.Transparent)
                                                    ),
                                                    start = Offset(0f, coverH),
                                                    end = Offset(size.width, coverH),
                                                    strokeWidth = 4.0f
                                                )
                                            }
                                        }

                                        // Animated Door-Opening Reveal for INTERIÉR
                                        if (subsystem == VehicleSubsystem.INTERIER && doorOpen.value < 0.99f) {
                                            Canvas(modifier = Modifier.fillMaxSize()) {
                                                val splitX = size.width * (1f - doorOpen.value)
                                                drawRect(
                                                    color = Color(0xFF01040A).copy(alpha = 0.90f * (1f - doorOpen.value * 0.3f)),
                                                    topLeft = Offset.Zero,
                                                    size = Size(splitX, size.height)
                                                )
                                                drawLine(
                                                    brush = Brush.verticalGradient(
                                                        listOf(Color.Transparent, Color(0xFFCE93D8), Color.White, Color(0xFFCE93D8), Color.Transparent)
                                                    ),
                                                    start = Offset(splitX, 0f),
                                                    end = Offset(splitX, size.height),
                                                    strokeWidth = 4.0f
                                                )
                                            }
                                        }

                                        // Brief clean laser scan wave strictly on module open (no persistent particles cluttering empty background!)
                                        if (morphWave.value < 0.98f) {
                                            Canvas(modifier = Modifier.fillMaxSize()) {
                                                val wx = morphWave.value * size.width
                                                val alpha = (1f - morphWave.value).coerceIn(0f, 1f)
                                                drawLine(
                                                    color = subsystem.accentColor.copy(alpha = alpha * 0.85f),
                                                    start = Offset(wx, 0f),
                                                    end = Offset(wx, size.height),
                                                    strokeWidth = 2.6f
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // RIGHT: Component List opening real cropped part Hologram Split-Screen
                            Column(
                                modifier = Modifier
                                    .weight(0.38f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "KOMPONENTY & DÍLY (${activeParts.size})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                                    color = palette.textMuted
                                )
                                activeParts.forEach { part ->
                                    val sbCount = serviceBookEntries.count { it.partKey == part.key }
                                    val isFocused = focusedPartKey == part.key
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isFocused) part.color.copy(alpha = 0.22f) else Color(0xFF0A1728),
                                        border = BorderStroke(if (isFocused) 1.5.dp else 0.9.dp, part.color.copy(alpha = 0.6f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                val matchNorm = hotspotCoords.firstOrNull { it.first.key == part.key }?.second
                                                if (matchNorm != null) {
                                                    openPartWithFocusZoom(
                                                        part.copy(xFrac = matchNorm.x, yFrac = matchNorm.y),
                                                        true
                                                    )
                                                } else {
                                                    openPartWithFocusZoom(part, false)
                                                }
                                            }
                                            .testTag("card_part_${part.key}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(part.color)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = part.labelCs,
                                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = part.shortSpecCs,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                    color = palette.textMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = if (sbCount > 0) "$sbCount×" else "→",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                                                color = if (sbCount > 0) StatusConnected else part.color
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

/**
 * Interactive Pojistková skříň (1.9 TDI 66 kW, positions 1–44 + S176–S180 battery-top fuses)
 * laid out cleanly in Split-Screen matching the user's attached fuse box blueprint!
 */
@Composable
private fun FuseBoxInteractiveSplitView(
    fuseQuery: String,
    showEngineBay: Boolean,
    onQueryChange: (String) -> Unit,
    onToggleEngineBay: (Boolean) -> Unit,
    onOpenFuseBoxServiceBook: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    val isPreview = LocalInspectionMode.current

    val sourceList: List<FuseEntry> = if (showEngineBay) OctaviaCatalogData.engineBayFuses else OctaviaCatalogData.interiorFuses
    val filtered = remember(sourceList, fuseQuery) {
        val q = fuseQuery.trim().lowercase()
        if (q.isEmpty()) sourceList
        else sourceList.filter {
            it.position.lowercase().contains(q) ||
                it.ampsLabel.lowercase().contains(q) ||
                it.descriptionCs.lowercase().contains(q)
        }
    }

    Row(
        modifier = modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Left: Real Fuse Box Blueprint (1–44 + S176–S180)
        Box(
            modifier = Modifier
                .weight(0.46f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF030914))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (isPreview) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Pojistková skříň 1–44", color = Color(0xFFFFD600))
                    }
                } else {
                    AsyncImage(
                        model = R.drawable.octavia_holo_fusebox,
                        contentDescription = "Schéma pojistkové skříně Škoda Octavia Mk1",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = Color(0xE0040B16),
                    border = BorderStroke(1.dp, Color(0xFFFFD600).copy(alpha = 0.7f)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(9.dp))
                        .clickable(onClick = onOpenFuseBoxServiceBook)
                        .testTag("fusebox_open_sb_btn")
                ) {
                    Text(
                        text = "Otevřít servisní knihu pojistek →",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                        color = Color(0xFFFFD600),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Right: Searchable color-coded 1–44 & S176–S180 table
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF071220),
            border = BorderStroke(1.dp, palette.panelBorder),
            modifier = Modifier.weight(0.54f).fillMaxHeight()
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (!showEngineBay) Color(0xFFFFD600).copy(alpha = 0.24f) else Color(0xFF0A1626),
                        border = BorderStroke(1.dp, if (!showEngineBay) Color(0xFFFFD600) else palette.panelBorder),
                        modifier = Modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(8.dp)).clickable { onToggleEngineBay(false) }
                            .testTag("fuse_tab_interior")
                    ) {
                        Text(
                            text = "Interiér (1–44)",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = if (!showEngineBay) Color.White else palette.textMuted,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (showEngineBay) Color(0xFFFF8A1F).copy(alpha = 0.24f) else Color(0xFF0A1626),
                        border = BorderStroke(1.dp, if (showEngineBay) Color(0xFFFF8A1F) else palette.panelBorder),
                        modifier = Modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(8.dp)).clickable { onToggleEngineBay(true) }
                            .testTag("fuse_tab_engine")
                    ) {
                        Text(
                            text = "Baterie (S176–S180)",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = if (showEngineBay) Color.White else palette.textMuted,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = fuseQuery,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Hledat pojistku (např. rádio, OBD, 15A, 42...)", fontSize = 10.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFFFFD600), modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (fuseQuery.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Vymazat", tint = palette.textMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFFFD600),
                        unfocusedBorderColor = palette.panelBorder,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("fuse_search_input")
                )

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filtered, key = { "${it.isEngineBay}_${it.position}" }) { fuse ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF0C1A2D))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = fuse.position,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                modifier = Modifier.width(34.dp)
                            )
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = fuse.badgeColor,
                                modifier = Modifier.width(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 2.dp)) {
                                    Text(
                                        text = fuse.ampsLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                                        color = if (fuse.isDarkBadgeText) Color(0xFF101820) else Color.White
                                    )
                                }
                            }
                            Text(
                                text = fuse.descriptionCs,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                                color = Color.White.copy(alpha = 0.90f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
