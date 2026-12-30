package com.example.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.GeolocationPermissions
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TurnLeft
import androidx.compose.material.icons.filled.TurnRight
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import com.example.data.NavigationMode
import com.example.data.SavedNavPin
import com.example.data.TelemetryState
import com.example.services.CzechMapData
import com.example.services.MapDownloadStatus
import com.example.services.MapSearchResult
import com.example.services.NavRoute
import com.example.services.VoiceNavState
import com.example.services.VoiceNavigationTracker
import com.example.ui.components.HoloCzechMap3D
import com.example.ui.components.RealCzechMap3D
import com.example.ui.theme.LocalHudPalette
import com.example.ui.theme.StatusConnected
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Dual-mode navigation screen controlled from Settings (or top toggle pill):
 * 1) Standalone 3D Holographic Czechia GPS Navigation (real GPS source + offline downloadable OSM roads & 3D buildings + OSRM turn-by-turn routing)
 * 2) Google Maps embedded WebView synced with GPS + native turn-by-turn launch
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun NavMapScreen(
    telemetry: TelemetryState,
    navigationMode: NavigationMode,
    mapData: CzechMapData,
    downloadStatus: MapDownloadStatus,
    activeRoute: NavRoute?,
    voiceNavState: VoiceNavState,
    searchResults: List<MapSearchResult>,
    savedPins: List<SavedNavPin>,
    initialQuery: String,
    activeSpeedLimitKmh: Int = 0,
    onSetNavigationMode: (NavigationMode) -> Unit,
    onSearchCzechPlace: (String) -> Unit,
    onSelectSearchResult: (MapSearchResult) -> Unit,
    onSelectSavedPin: (SavedNavPin) -> Unit,
    onSaveNavPin: (kind: String, label: String) -> Unit,
    onDeleteNavPin: (String) -> Unit,
    onClearSearchResults: () -> Unit,
    onClearRoute: () -> Unit,
    onToggleVoiceNavMute: () -> Unit,
    onRepeatVoiceNav: () -> Unit,
    onDownloadCzechMap: () -> Unit,
    onLaunchExternalMaps: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    val isPreview = LocalInspectionMode.current

    var queryInput by remember(initialQuery) { mutableStateOf(initialQuery) }
    var activeGoogleUrl by remember {
        mutableStateOf(
            if (initialQuery.isNotBlank()) buildGoogleMapsUrl(initialQuery, telemetry.latitude, telemetry.longitude)
            else USER_GOOGLE_MAPS_3D_CZ_URL
        )
    }

    // 3-way map engine switcher: 3D MAPA (OpenFreeMap 3D) | GOOGLE 3D (user's link) | OFFLINE 3D (HoloCzechMap3D)
    var useOfflineHolo by remember { mutableStateOf(false) }
    var mapFallbackReason by remember { mutableStateOf<String?>(null) }
    var is3dMode by remember { mutableStateOf(true) }
    var zoomLevel by remember { mutableFloatStateOf(if (mapData.downloadedRoads.isNotEmpty()) 12f else 5.5f) }
    var recenterNonce by remember { mutableStateOf(0) }
    var panOffsetLat by remember { mutableDoubleStateOf(0.0) }
    var panOffsetLon by remember { mutableDoubleStateOf(0.0) }
    var pinDialogKind by remember { mutableStateOf<String?>(null) }
    var pinLabelDraft by remember { mutableStateOf("") }

    LaunchedEffect(initialQuery) {
        if (initialQuery.isNotBlank()) {
            queryInput = initialQuery
            activeGoogleUrl = buildGoogleMapsUrl(initialQuery, telemetry.latitude, telemetry.longitude)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Top Compact Search + Mode Toggle Bar
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.panelBg.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.42f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = queryInput,
                    onValueChange = { queryInput = it },
                    placeholder = {
                        Text(
                            text = if (navigationMode == NavigationMode.HOLO_GPS_3D)
                                "Cíl v Česku (Praha, Brno, adresa...)" else "Hledat v Google Mapách...",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Hledat cíl",
                            tint = palette.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (queryInput.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    queryInput = ""
                                    onClearSearchResults()
                                },
                                modifier = Modifier.testTag("nav_clear_search_btn")
                            ) {
                                Icon(Icons.Default.Clear, contentDescription = "Vymazat", tint = palette.textMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (navigationMode == NavigationMode.HOLO_GPS_3D) {
                                onSearchCzechPlace(queryInput)
                            } else {
                                activeGoogleUrl = buildGoogleMapsUrl(queryInput, telemetry.latitude, telemetry.longitude)
                            }
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.panelBorder,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        cursorColor = palette.accent
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("nav_destination_input")
                )

                // Trigger search / route calculation button
                Button(
                    onClick = {
                        if (navigationMode == NavigationMode.HOLO_GPS_3D) {
                            onSearchCzechPlace(queryInput)
                        } else {
                            onLaunchExternalMaps(queryInput)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("nav_search_go_btn")
                ) {
                    Icon(
                        if (navigationMode == NavigationMode.HOLO_GPS_3D) Icons.Default.Directions else Icons.Default.Navigation,
                        contentDescription = "Vyhledat trasu",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (navigationMode == NavigationMode.HOLO_GPS_3D) "TRASA" else "NAVIGOVAT",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }

                // 3-way switcher: 3D MAPA | GOOGLE 3D | OFFLINE 3D (synced with Settings!)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.bgDeep.copy(alpha = 0.78f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val mapPills = listOf(
                        Triple("3D MAPA", navigationMode == NavigationMode.HOLO_GPS_3D && !useOfflineHolo) {
                            useOfflineHolo = false
                            mapFallbackReason = null
                            onSetNavigationMode(NavigationMode.HOLO_GPS_3D)
                        },
                        Triple("GOOGLE 3D", navigationMode == NavigationMode.GOOGLE_MAPS) {
                            mapFallbackReason = null
                            activeGoogleUrl = if (queryInput.isNotBlank()) {
                                buildGoogleMapsUrl(queryInput, telemetry.latitude, telemetry.longitude)
                            } else {
                                USER_GOOGLE_MAPS_3D_CZ_URL
                            }
                            onSetNavigationMode(NavigationMode.GOOGLE_MAPS)
                        },
                        Triple("OFFLINE 3D", navigationMode == NavigationMode.HOLO_GPS_3D && useOfflineHolo) {
                            useOfflineHolo = true
                            onSetNavigationMode(NavigationMode.HOLO_GPS_3D)
                        }
                    )
                    mapPills.forEachIndexed { idx, (label, selected, onClick) ->
                        Box(
                            modifier = Modifier
                                .height(42.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) palette.accent else Color.Transparent)
                                .clickable(onClick = onClick)
                                .padding(horizontal = 9.dp)
                                .testTag("nav_mode_pill_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else palette.textMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Quick Saved Pins moved inside the translucent left overlay stack matching the reference photo
        val homePin = savedPins.firstOrNull { it.kind == "home" }
        val workPin = savedPins.firstOrNull { it.kind == "work" }
        val customPins = savedPins.filter { it.kind == "custom" }

        // Main Map Viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0E1B28))
        ) {
            if (navigationMode == NavigationMode.HOLO_GPS_3D) {
                if (useOfflineHolo) {
                    HoloCzechMap3D(
                        mapData = mapData,
                        activeRoute = activeRoute,
                        carLat = telemetry.latitude,
                        carLon = telemetry.longitude,
                        carBearingDeg = telemetry.bearingDegrees,
                        gpsConnected = telemetry.gpsConnected,
                        is3dMode = is3dMode,
                        zoomLevel = zoomLevel,
                        panOffsetLat = panOffsetLat,
                        panOffsetLon = panOffsetLon,
                        onTransform = { dLat, dLon, zoomFactor ->
                            panOffsetLat = (panOffsetLat + dLat).coerceIn(-3.5, 3.5)
                            panOffsetLon = (panOffsetLon + dLon).coerceIn(-4.5, 4.5)
                            zoomLevel = (zoomLevel * zoomFactor).coerceIn(0.8f, 45f)
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("holo_czech_map_3d")
                    )
                } else {
                    RealCzechMap3D(
                        carLat = telemetry.latitude,
                        carLon = telemetry.longitude,
                        carBearingDeg = telemetry.bearingDegrees,
                        gpsConnected = telemetry.gpsConnected,
                        is3dMode = is3dMode,
                        zoomLevel = zoomLevel,
                        recenterNonce = recenterNonce,
                        activeRoute = activeRoute,
                        onMapError = { reason ->
                            mapFallbackReason = reason
                            useOfflineHolo = true
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("real_czech_map_3d")
                    )
                }

                // Clear notice when switched to Offline 3D fallback due to WebGL/network unavailability
                if (useOfflineHolo && mapFallbackReason != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xE81C1304),
                        border = BorderStroke(1.dp, Color(0xFFFFC145)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "Offline 3D mapa aktivní (${mapFallbackReason})",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = Color(0xFFFFC145),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                // Left Translucent Glass Stack (matching reference photo: Turn/Speed Card -> Pins -> Green Offline Pack Chip)
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val displayedLimit = activeSpeedLimitKmh.takeIf { it > 0 }
                    val isOverLimit = displayedLimit != null && telemetry.activeSpeedKmh > displayedLimit

                    if (activeRoute != null) {
                        val fallbackStep = activeRoute.steps.firstOrNull()
                        val displayInstruction = voiceNavState.nextInstructionCs.ifBlank {
                            fallbackStep?.instructionCs ?: "Navigace → ${activeRoute.destinationName}"
                        }
                        val displayManeuver = if (voiceNavState.nextInstructionCs.isNotBlank()) {
                            voiceNavState.nextManeuverType
                        } else {
                            fallbackStep?.maneuverType ?: "straight"
                        }
                        val nextStepDistM = if (voiceNavState.distanceToNextMeters > 0) {
                            voiceNavState.distanceToNextMeters
                        } else {
                            fallbackStep?.distanceMeters ?: 0
                        }
                        val remainingMeters = if (voiceNavState.remainingDistanceMeters > 0.0) {
                            voiceNavState.remainingDistanceMeters
                        } else {
                            activeRoute.totalDistanceMeters
                        }
                        val remainingSec = if (voiceNavState.remainingDurationSeconds > 0.0) {
                            voiceNavState.remainingDurationSeconds
                        } else {
                            activeRoute.totalDurationSeconds
                        }
                        val totalMeters = activeRoute.totalDistanceMeters.coerceAtLeast(1.0)
                        val progressFrac = (1.0 - (remainingMeters / totalMeters)).toFloat().coerceIn(0f, 1f)
                        val distKm = remainingMeters / 1000.0
                        val etaMin = (remainingSec / 60.0).roundToInt().coerceAtLeast(if (voiceNavState.hasArrived) 0 else 1)
                        val etaClock = remember(etaMin) {
                            SimpleDateFormat("HH:mm", Locale.forLanguageTag("cs-CZ"))
                                .format(Date(System.currentTimeMillis() + etaMin * 60_000L))
                        }
                        val nextDistLabel = if (voiceNavState.hasArrived) "CÍL" else "Za ${VoiceNavigationTracker.formatCompactDistance(nextStepDistM)}"

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xCC13273A),
                            border = BorderStroke(1.2.dp, if (voiceNavState.hasArrived) StatusConnected else palette.accent.copy(alpha = 0.55f)),
                            modifier = Modifier.width(310.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val icon = when (displayManeuver) {
                                        "left" -> Icons.Default.TurnLeft
                                        "right" -> Icons.Default.TurnRight
                                        else -> Icons.AutoMirrored.Filled.ArrowForward
                                    }
                                    Icon(
                                        icon,
                                        contentDescription = "Směr",
                                        tint = if (voiceNavState.hasArrived) StatusConnected else Color(0xFF4CF0FF),
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "$nextDistLabel · $displayInstruction",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                                            color = Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Směr: ${activeRoute.destinationName}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = Color.White.copy(alpha = 0.72f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    // Red-ringed Speed Limit Sign + Live Speed
                                    if (displayedLimit != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(Color.White)
                                                .padding(2.dp)
                                                .clip(CircleShape)
                                                .background(Color.White),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = Color.White,
                                                border = BorderStroke(3.dp, Color(0xFFE53935)),
                                                modifier = Modifier.fillMaxSize()
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "$displayedLimit",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                                                        color = Color(0xFF101820)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "${telemetry.activeSpeedKmh}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 16.sp),
                                            color = if (isOverLimit) Color(0xFFFF6B6B) else Color.White
                                        )
                                        Text(
                                            text = "km/h",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                            color = Color.White.copy(alpha = 0.72f)
                                        )
                                    }
                                }

                                // Sleek route progress bar + ETA row + voice/close controls
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Color.White.copy(alpha = 0.18f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(progressFrac.coerceAtLeast(0.06f))
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(palette.accent)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Do cíle: $etaMin min · ${String.format("%.1f", distKm)} km · ETA $etaClock",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                        color = Color.White.copy(alpha = 0.88f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = onRepeatVoiceNav,
                                            modifier = Modifier.testTag("nav_voice_repeat_btn")
                                        ) {
                                            Icon(Icons.Default.Replay, contentDescription = "Zopakovat pokyn", tint = palette.accent, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = onToggleVoiceNavMute,
                                            modifier = Modifier.testTag("nav_voice_mute_btn")
                                        ) {
                                            Icon(
                                                if (voiceNavState.isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                                contentDescription = if (voiceNavState.isMuted) "Zapnout hlas" else "Ztlumit hlas",
                                                tint = if (voiceNavState.isMuted) palette.textMuted else StatusConnected,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = onClearRoute,
                                            modifier = Modifier.testTag("nav_clear_route_btn")
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = "Zrušit trasu", tint = Color.White, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Compact translucent HUD card when no route is active (real live speed & zone limit, no fake instructions)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xCC13273A),
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.42f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    Icons.Default.Navigation,
                                    contentDescription = "Navigace připravena",
                                    tint = Color(0xFF4CF0FF),
                                    modifier = Modifier.size(26.dp)
                                )
                                Column {
                                    Text(
                                        text = if (telemetry.gpsConnected) "GPS aktivní · Připraveno k trase" else "Čekám na GPS signál · Česko",
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Zadejte cíl výše nebo klepněte na uložené místo",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = Color.White.copy(alpha = 0.70f)
                                    )
                                }
                                if (displayedLimit != null) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White,
                                        border = BorderStroke(3.dp, Color(0xFFE53935)),
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "$displayedLimit",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                                                color = Color(0xFF101820)
                                            )
                                        }
                                    }
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${telemetry.activeSpeedKmh}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 18.sp),
                                        color = if (isOverLimit) Color(0xFFFF6B6B) else Color.White
                                    )
                                    Text("km/h", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = Color.White.copy(alpha = 0.72f))
                                }
                            }
                        }
                    }

                    // Quick Saved Pins Row overlaid directly under the turn card (matches photo!)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SavedPinChip(
                            label = if (homePin != null) "Domů" else "Uložit Domů",
                            icon = Icons.Default.Home,
                            isSet = homePin != null,
                            onClick = {
                                if (homePin != null) {
                                    if (navigationMode == NavigationMode.HOLO_GPS_3D) onSelectSavedPin(homePin)
                                    else activeGoogleUrl = buildGoogleMapsUrl("", homePin.lat, homePin.lon)
                                } else {
                                    pinLabelDraft = "Domů"
                                    pinDialogKind = "home"
                                }
                            },
                            onDelete = homePin?.let { p -> { onDeleteNavPin(p.id) } },
                            modifier = Modifier.testTag("nav_pin_home")
                        )
                        SavedPinChip(
                            label = if (workPin != null) "Práce" else "Uložit Práci",
                            icon = Icons.Default.Work,
                            isSet = workPin != null,
                            onClick = {
                                if (workPin != null) {
                                    if (navigationMode == NavigationMode.HOLO_GPS_3D) onSelectSavedPin(workPin)
                                    else activeGoogleUrl = buildGoogleMapsUrl("", workPin.lat, workPin.lon)
                                } else {
                                    pinLabelDraft = "Práce"
                                    pinDialogKind = "work"
                                }
                            },
                            onDelete = workPin?.let { p -> { onDeleteNavPin(p.id) } },
                            modifier = Modifier.testTag("nav_pin_work")
                        )
                        customPins.forEach { pin ->
                            SavedPinChip(
                                label = pin.label,
                                icon = Icons.Default.Bookmark,
                                isSet = true,
                                onClick = {
                                    if (navigationMode == NavigationMode.HOLO_GPS_3D) onSelectSavedPin(pin)
                                    else activeGoogleUrl = buildGoogleMapsUrl("", pin.lat, pin.lon)
                                },
                                onDelete = { onDeleteNavPin(pin.id) },
                                modifier = Modifier.testTag("nav_pin_${pin.id}")
                            )
                        }
                        SavedPinChip(
                            label = "+ Přidat",
                            icon = Icons.Default.Add,
                            isSet = false,
                            onClick = {
                                pinLabelDraft = queryInput.trim().ifBlank { "" }
                                pinDialogKind = "custom"
                            },
                            onDelete = null,
                            modifier = Modifier.testTag("nav_pin_add")
                        )
                    }

                    // Green Offline Czech Map Pack Chip (matches reference photo!)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xCC112A22),
                        border = BorderStroke(
                            1.1.dp,
                            if (downloadStatus.isOfflinePackDownloaded) Color(0xFF39D98A).copy(alpha = 0.85f)
                            else palette.accent.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !downloadStatus.isDownloading) {
                                onDownloadCzechMap()
                                zoomLevel = maxOf(zoomLevel, 10f)
                            }
                            .testTag("download_czech_map_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (downloadStatus.isDownloading) {
                                CircularProgressIndicator(
                                    color = Color(0xFF39D98A),
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF2FA45F).copy(alpha = 0.30f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (downloadStatus.isOfflinePackDownloaded)
                                            Icons.Default.CloudDone else Icons.Default.CloudDownload,
                                        contentDescription = "Stáhnout offline mapu Česka",
                                        tint = Color(0xFF4CF0A0),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = if (downloadStatus.isDownloading) "STAHUJI OFFLINE MAPU ČR..."
                                    else if (downloadStatus.isOfflinePackDownloaded) "AKTUALIZOVAT MAPU OKOLÍ"
                                    else "STÁHNOUT MAPU ČESKA (OFFLINE 3D)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                                    color = Color.White
                                )
                                Text(
                                    text = downloadStatus.message,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = Color(0xFFB7F4D4),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Right-side Floating Controls matching reference photo (Compass, +, -, 3D/2D, Offline)
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MapControlPill(
                        label = "GPS",
                        highlighted = telemetry.gpsConnected,
                        onClick = {
                            panOffsetLat = 0.0
                            panOffsetLon = 0.0
                            zoomLevel = if (useOfflineHolo && mapData.downloadedRoads.isEmpty()) 2.6f else 14f
                            recenterNonce += 1
                        },
                        modifier = Modifier.testTag("nav_center_gps_btn")
                    ) {
                        Icon(
                            Icons.Default.Explore,
                            contentDescription = "Sever / Vycentrovat GPS",
                            tint = Color(0xFFFF5252),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    MapControlPill(
                        label = "+",
                        onClick = { zoomLevel = (zoomLevel * 1.6f).coerceAtMost(45f) },
                        modifier = Modifier.testTag("nav_zoom_in_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Přiblížit", tint = Color.White, modifier = Modifier.size(21.dp))
                    }
                    MapControlPill(
                        label = "−",
                        onClick = { zoomLevel = (zoomLevel / 1.6f).coerceAtLeast(0.8f) },
                        modifier = Modifier.testTag("nav_zoom_out_btn")
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Oddálit", tint = Color.White, modifier = Modifier.size(21.dp))
                    }
                    MapControlPill(
                        label = if (is3dMode) "3D" else "2D",
                        highlighted = is3dMode,
                        onClick = { is3dMode = !is3dMode },
                        modifier = Modifier.testTag("nav_toggle_3d_btn")
                    ) {
                        Icon(Icons.Default.Layers, contentDescription = "Přepnout 3D/2D", tint = if (is3dMode) palette.accent else Color.White, modifier = Modifier.size(18.dp))
                    }
                    MapControlPill(
                        label = if (useOfflineHolo) "HOLO" else "MAPA",
                        highlighted = useOfflineHolo,
                        onClick = { useOfflineHolo = !useOfflineHolo },
                        modifier = Modifier.testTag("nav_toggle_offline_btn")
                    ) {
                        Icon(
                            imageVector = if (useOfflineHolo) Icons.Default.WifiOff else Icons.Default.Public,
                            contentDescription = if (useOfflineHolo) "Přepnout na reálnou 3D mapu" else "Přepnout na offline 3D hologram",
                            tint = if (useOfflineHolo) Color(0xFFFFC145) else palette.accent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                // Bottom-left Single-Line GPS / Terrain Bar (exact style of reference photo!)
                val refLat = telemetry.latitude ?: 50.0755
                val refLon = telemetry.longitude ?: 14.4378
                val terrainM = mapData.terrain.sampleElevationMeters(refLat, refLon).roundToInt()
                val altText = telemetry.altitudeMeters?.let { "GPS ${it.roundToInt()} m · Terén $terrainM m" }
                    ?: "Terén $terrainM m"
                val packText = if (downloadStatus.packSizeKb > 0) " · ${downloadStatus.packSizeKb} KB" else ""
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xCC0D1B2A),
                    border = BorderStroke(1.dp, (if (telemetry.gpsConnected) StatusConnected else palette.accent).copy(alpha = 0.45f)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            Icons.Default.GpsFixed,
                            contentDescription = "GPS",
                            tint = if (telemetry.gpsConnected) Color(0xFF4CF0A0) else palette.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (telemetry.latitude != null && telemetry.longitude != null) {
                                "${String.format("%.4f", telemetry.latitude)}°N, ${String.format("%.4f", telemetry.longitude)}°E · $altText$packText"
                            } else {
                                "GPS hledá signál · ${mapData.regionLabel} · $altText$packText"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium),
                            color = Color.White
                        )
                    }
                }

                // Search Results Overlay Dropdown (from Nominatim / Offline Czech cities)
                androidx.compose.animation.AnimatedVisibility(
                    visible = searchResults.isNotEmpty(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp, start = 14.dp, end = 14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xF507162A),
                        border = BorderStroke(1.2.dp, palette.accent),
                        modifier = Modifier.fillMaxWidth(0.75f)
                    ) {
                        LazyColumn(modifier = Modifier.padding(6.dp)) {
                            items(searchResults) { res ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            onSelectSearchResult(res)
                                            panOffsetLat = 0.0
                                            panOffsetLon = 0.0
                                            zoomLevel = 2.0f
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = res.title,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = res.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = if (res.isOffline) "OFFLINE" else "NAVIGOVAT",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.accent
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Google Maps Mode (switchable from Settings or top toggle pill)
                if (isPreview) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(palette.bgDeep),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Directions, contentDescription = null, tint = palette.accent, modifier = Modifier.size(40.dp))
                            Spacer(Modifier.height(6.dp))
                            Text("Google Mapy · Náhled", color = palette.textPrimary, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                } else {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.setGeolocationEnabled(true)
                                settings.useWideViewPort = true
                                settings.loadWithOverviewMode = true
                                webViewClient = WebViewClient()
                                webChromeClient = object : WebChromeClient() {
                                    override fun onGeolocationPermissionsShowPrompt(
                                        origin: String?,
                                        callback: GeolocationPermissions.Callback?
                                    ) {
                                        callback?.invoke(origin, true, false)
                                    }
                                }
                                loadUrl(activeGoogleUrl)
                                tag = activeGoogleUrl
                            }
                        },
                        update = { webView ->
                            if (webView.tag != activeGoogleUrl) {
                                webView.tag = activeGoogleUrl
                                webView.loadUrl(activeGoogleUrl)
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(16.dp))
                            .testTag("nav_google_maps_webview")
                    )
                }

                // Speed overlay badge + quick native Google Maps 3D launcher button
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.bgDeep.copy(alpha = 0.88f),
                        border = BorderStroke(1.2.dp, palette.accent.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${telemetry.activeSpeedKmh}",
                                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
                                color = palette.accent
                            )
                            Text(
                                text = "km/h · Google 3D ČR",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                    }

                    Button(
                        onClick = { onLaunchExternalMaps(if (queryInput.isNotBlank()) queryInput else USER_GOOGLE_MAPS_3D_CZ_URL) },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("open_google_3d_native_btn")
                    ) {
                        Icon(Icons.Default.Navigation, contentDescription = "Otevřít Google Mapy 3D", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Otevřít v aplikaci", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }

    pinDialogKind?.let { kind ->
        val title = when (kind) {
            "home" -> "Uložit polohu Domů"
            "work" -> "Uložit polohu Práce"
            else -> "Uložit vlastní místo"
        }
        val sourceDesc = when {
            telemetry.latitude != null && telemetry.longitude != null ->
                "Použije se aktuální GPS poloha (${String.format("%.4f", telemetry.latitude)}°N, ${String.format("%.4f", telemetry.longitude)}°E)."
            activeRoute?.points?.lastOrNull() != null ->
                "Použije se cíl aktivní trasy (${activeRoute.destinationName})."
            else ->
                "Čekám na GPS signál nebo aktivní cíl trasy."
        }
        Dialog(onDismissRequest = { pinDialogKind = null }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.bgGradientEnd,
                border = BorderStroke(1.2.dp, palette.accent.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(0.92f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = sourceDesc,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                    if (kind == "custom") {
                        OutlinedTextField(
                            value = pinLabelDraft,
                            onValueChange = { pinLabelDraft = it },
                            label = { Text("Název místa") },
                            placeholder = { Text("Např. Servis, Chata, Pumpa") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.panelBorder,
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("nav_pin_label_input")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { pinDialogKind = null }) {
                            Text("Zrušit", color = palette.textMuted)
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onSaveNavPin(kind, pinLabelDraft)
                                pinDialogKind = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            modifier = Modifier.testTag("nav_pin_save_confirm_btn")
                        ) {
                            Text("Uložit")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedPinChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSet: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isSet) palette.accent.copy(alpha = 0.16f) else palette.panelBg.copy(alpha = 0.85f),
        border = BorderStroke(
            width = if (isSet) 1.dp else 0.8.dp,
            color = if (isSet) palette.accent.copy(alpha = 0.65f) else palette.panelBorder
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = if (onDelete != null) 2.dp else 10.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isSet) palette.accent else palette.textMuted,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = if (isSet) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (isSet) palette.textPrimary else palette.textMuted,
                maxLines = 1
            )
            if (onDelete != null) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Odstranit $label",
                        tint = palette.textMuted,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MapControlPill(
    label: String,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val palette = LocalHudPalette.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xCC13273A),
        border = BorderStroke(1.dp, if (highlighted) palette.accent else Color.White.copy(alpha = 0.16f)),
        modifier = modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

private const val USER_GOOGLE_MAPS_3D_CZ_URL = "https://maps.app.goo.gl/FkBPg6HXBRcHyJmL8"

private fun buildGoogleMapsUrl(query: String, lat: Double?, lon: Double?): String {
    val cleanQuery = query.trim()
    return when {
        cleanQuery.isNotEmpty() -> "https://www.google.com/maps?q=${Uri.encode(cleanQuery)}&z=15&t=k"
        lat != null && lon != null -> "https://www.google.com/maps/@$lat,$lon,15z/data=!3m1!1e3"
        else -> USER_GOOGLE_MAPS_3D_CZ_URL
    }
}
