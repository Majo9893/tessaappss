package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CenterStageMode
import com.example.data.DayNightMode
import com.example.data.IconShapePreset
import com.example.data.InstalledAppInfo
import com.example.data.LauncherSettings
import com.example.data.LauncherThemePreset
import com.example.data.NavigationMode
import com.example.data.RadioWidgetType
import com.example.data.TessaAiVoice
import com.example.data.VoiceOption
import com.example.services.HeadUnitHardwareInfo
import com.example.services.MapDownloadStatus
import com.example.ui.components.CustomHudIconContainer
import com.example.ui.theme.LocalHudPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppsSettingsScreen(
    settings: LauncherSettings,
    installedApps: List<InstalledAppInfo>,
    availableVoices: List<VoiceOption>,
    isRecordingProfile: Boolean,
    isPlayingProfile: Boolean,
    hardwareInfo: String,
    headUnitHardwareInfo: HeadUnitHardwareInfo,
    activeVoiceStatus: String,
    mapDownloadStatus: MapDownloadStatus,
    onLaunchApp: (String) -> Unit,
    onRefreshApps: () -> Unit,
    onSetTheme: (LauncherThemePreset) -> Unit,
    onSetDayNight: (DayNightMode) -> Unit,
    onSetCenterMode: (CenterStageMode) -> Unit,
    onSetIconShape: (IconShapePreset) -> Unit,
    onSetNavigationMode: (NavigationMode) -> Unit,
    onDownloadCzechMap: () -> Unit,
    onToggleRadioWidget: (RadioWidgetType) -> Unit,
    onToggleFeature: (String, Boolean) -> Unit,
    onSetUseNeuralAiVoice: (Boolean) -> Unit,
    onSetTessaAiVoice: (TessaAiVoice, Boolean) -> Unit,
    onSetVoice: (String, Float, Float, Boolean) -> Unit,
    onToggleRecordProfile: (String) -> Unit,
    onSaveVoicePhrase: (String) -> Unit,
    onPlayVoiceProfile: () -> Unit,
    onDeleteVoiceProfile: () -> Unit,
    onSetWakeWord: (Boolean) -> Unit,
    onSetContinuousListen: (Boolean) -> Unit,
    onSetProactiveAlerts: (Boolean) -> Unit,
    onSetAutoStart: (Boolean) -> Unit,
    onSetMinimalist: (Boolean) -> Unit,
    onSaveVehicleInfo: (String, String, String, String, String, String, String) -> Unit,
    onSaveCustomRadioPackages: (String, String, String, String) -> Unit,
    onOpenHomeSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left: Installed Head Unit Apps Drawer
        Surface(
            modifier = Modifier
                .weight(0.45f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(16.dp),
            color = palette.panelBg,
            border = BorderStroke(1.dp, palette.panelBorder)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Apps, contentDescription = "Aplikace", tint = palette.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "APLIKACE (${installedApps.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accent
                        )
                    }
                    IconButton(onClick = onRefreshApps) {
                        Icon(Icons.Default.Refresh, contentDescription = "Obnovit aplikace", tint = palette.accent)
                    }
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(installedApps, key = { it.packageName }) { app ->
                        AppTile(
                            app = app,
                            shapePreset = settings.iconShape,
                            onClick = { onLaunchApp(app.packageName) }
                        )
                    }
                }
            }
        }

        // Right: Podofo Personalization + Radio Bottom Widgets + Tessa Always-Listening Voice Settings
        Surface(
            modifier = Modifier
                .weight(0.55f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(16.dp),
            color = palette.panelBg,
            border = BorderStroke(1.dp, palette.panelBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "PŘIZPŮSOBENÍ · RÁDIO PODOFO 1024×600",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.accent
                )

                SettingSectionTitle("Barevný motiv")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LauncherThemePreset.entries.forEach { preset ->
                        ChoiceChip(
                            label = preset.labelCs,
                            selected = settings.themePreset == preset,
                            onClick = { onSetTheme(preset) }
                        )
                    }
                }

                SettingSectionTitle("Režim dne a noci")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DayNightMode.entries.forEach { mode ->
                        ChoiceChip(
                            label = mode.labelCs,
                            selected = settings.dayNightMode == mode,
                            onClick = { onSetDayNight(mode) }
                        )
                    }
                }

                SettingSectionTitle("Prostřední animace vozu")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CenterStageMode.entries.forEach { mode ->
                        ChoiceChip(
                            label = mode.labelCs,
                            selected = settings.centerStageMode == mode,
                            onClick = { onSetCenterMode(mode) }
                        )
                    }
                }

                SettingSectionTitle("Styl ikon")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconShapePreset.entries.forEach { shape ->
                        ChoiceChip(
                            label = shape.labelCs,
                            selected = settings.iconShape == shape,
                            onClick = { onSetIconShape(shape) }
                        )
                    }
                }

                // Bottom Radio Widgets selector (replaces RPM/coolant/battery/fuel on Home!)
                SettingSectionTitle("Dolní widgety rádia na hlavní obrazovce (3–6)")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RadioWidgetType.entries.forEach { w ->
                        ChoiceChip(
                            label = w.labelCs,
                            selected = settings.activeRadioWidgets.contains(w),
                            onClick = { onToggleRadioWidget(w) }
                        )
                    }
                }

                // Podofo Head-Unit Feature Toggles ("Vlastnosti") matching reference photo
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.bgDeep.copy(alpha = 0.58f),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                    modifier = Modifier.testTag("headunit_features_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        SettingSectionTitle("Vlastnosti autorádia")
                        ToggleRow(
                            title = "Medias (přehrávač hudby na hlavní obrazovce)",
                            checked = settings.featMediasEnabled,
                            onCheckedChange = { onToggleFeature("medias", it) }
                        )
                        ToggleRow(
                            title = "Speed Effect (vyžaduje dobrý GPS signál)",
                            checked = settings.featSpeedEffectEnabled,
                            onCheckedChange = { onToggleFeature("speed_effect", it) }
                        )
                        ToggleRow(
                            title = "ADAS Safe Driving Assistance Tips (DOFUN DVR)",
                            checked = settings.featAdasEnabled,
                            onCheckedChange = { onToggleFeature("adas", it) }
                        )
                        ToggleRow(
                            title = "Tire pressure / TPMS (dofun tire pressure)",
                            checked = settings.featTpmsEnabled,
                            onCheckedChange = { onToggleFeature("tpms", it) }
                        )
                        ToggleRow(
                            title = "Speed Text (velká rychlost nad autem)",
                            checked = settings.featSpeedTextEnabled,
                            onCheckedChange = { onToggleFeature("speed_text", it) }
                        )
                        ToggleRow(
                            title = "User (profil řidiče a vozu)",
                            checked = settings.featUserEnabled,
                            onCheckedChange = { onToggleFeature("user", it) }
                        )
                        ToggleRow(
                            title = "Time (čas a datum synchronizované z GPS)",
                            checked = settings.featTimeEnabled,
                            onCheckedChange = { onToggleFeature("time", it) }
                        )
                    }
                }

                // Real Podofo Hardware Info card matching reference screenshot
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.bgDeep.copy(alpha = 0.58f),
                    border = BorderStroke(1.dp, palette.panelBorder),
                    modifier = Modifier.testTag("hardware_info_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SettingSectionTitle("Informace o hardwaru autorádia")
                        HardwareInfoRow("Processor type", headUnitHardwareInfo.processorType)
                        HardwareInfoRow("Verze systému Android", headUnitHardwareInfo.androidVersion)
                        HardwareInfoRow("MCU version", headUnitHardwareInfo.mcuVersion)
                        HardwareInfoRow("CAN version", headUnitHardwareInfo.canVersion)
                        HardwareInfoRow("System version", headUnitHardwareInfo.systemVersion)
                        HardwareInfoRow("Model zařízení", headUnitHardwareInfo.deviceModel)
                        HardwareInfoRow("Rozlišení displeje", headUnitHardwareInfo.screenResolution)
                        HardwareInfoRow("Paměť RAM", headUnitHardwareInfo.memorySummary)
                        HardwareInfoRow("Úložiště", headUnitHardwareInfo.storageSummary)
                        HardwareInfoRow("Audio / DSP FX", headUnitHardwareInfo.audioEffectsSummary)
                        HardwareInfoRow("Síťové připojení", headUnitHardwareInfo.networkStatus)
                    }
                }

                // Navigation source selector: Standalone 3D Holographic GPS Czechia Map vs Google Maps
                SettingSectionTitle("Zdroj navigace")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NavigationMode.entries.forEach { mode ->
                        ChoiceChip(
                            label = mode.labelCs,
                            selected = settings.navigationMode == mode,
                            onClick = { onSetNavigationMode(mode) }
                        )
                    }
                }
                Button(
                    onClick = onDownloadCzechMap,
                    enabled = !mapDownloadStatus.isDownloading,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent.copy(alpha = 0.22f)),
                    border = BorderStroke(1.dp, palette.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_download_czech_map_btn")
                ) {
                    Text(
                        text = if (mapDownloadStatus.isDownloading) "Stahuji mapu Česka..."
                        else "Stáhnout / aktualizovat offline mapu Česka (3D GPS)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.accent
                    )
                }
                Text(
                    text = mapDownloadStatus.message,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted
                )

                // Neural Female Czech AI Voice for Tessa (Gemini 3.1 Flash TTS — Siri/Gemini style!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.RecordVoiceOver, contentDescription = "AI hlas Tessa", tint = palette.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        SettingSectionTitle("Ženský AI hlas Tessa (styl Gemini / Siri)")
                    }
                    Text(
                        text = activeVoiceStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent
                    )
                }
                ToggleRow(
                    title = "Používat přirozený AI hlas místo systémového překladače",
                    checked = settings.useNeuralAiVoice,
                    onCheckedChange = onSetUseNeuralAiVoice
                )
                if (settings.useNeuralAiVoice) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TessaAiVoice.entries.forEach { v ->
                            ChoiceChip(
                                label = "${v.labelCs} · ${v.descCs.substringBefore(" ")}",
                                selected = settings.tessaAiVoice == v,
                                onClick = { onSetTessaAiVoice(v, true) }
                            )
                        }
                    }
                }

                SettingSectionTitle("Záložní offline hlas (bez internetu)")
                if (availableVoices.isEmpty()) {
                    Text(
                        text = "Systémový český hlas se použije jen při ztrátě signálu.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availableVoices.forEach { v ->
                            ChoiceChip(
                                label = v.displayLabel,
                                selected = settings.selectedVoiceName == v.name,
                                onClick = {
                                    onSetVoice(v.name, settings.voicePitch, settings.voiceRate, true)
                                }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Výška (${String.format("%.2f", settings.voicePitch)})", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                        Slider(
                            value = settings.voicePitch,
                            onValueChange = { onSetVoice(settings.selectedVoiceName, it, settings.voiceRate, false) },
                            valueRange = 0.7f..1.4f,
                            colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Rychlost (${String.format("%.2f", settings.voiceRate)})", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                        Slider(
                            value = settings.voiceRate,
                            onValueChange = { onSetVoice(settings.selectedVoiceName, settings.voicePitch, it, false) },
                            valueRange = 0.7f..1.4f,
                            colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
                        )
                    }
                }

                // Personal Voice Profile Recorder & Phrase Data for Tessa
                var profilePhrase by remember(settings.voiceProfilePhrase) {
                    mutableStateOf(settings.voiceProfilePhrase)
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.bgDeep.copy(alpha = 0.58f),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Můj hlasový profil Tessa",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.accent
                            )
                            Text(
                                text = if (settings.hasVoiceSampleFile) "Uloženo · ${settings.voiceProfileSavedAt}"
                                else "Nenahráno",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                        }
                        OutlinedTextField(
                            value = profilePhrase,
                            onValueChange = { profilePhrase = it },
                            placeholder = { Text("Např. jméno řidiče nebo fráze (Ahoj Tesso)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("voice_profile_phrase_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onToggleRecordProfile(profilePhrase) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isRecordingProfile) {
                                        androidx.compose.ui.graphics.Color(0xFFE53935)
                                    } else palette.accent
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("record_voice_profile_btn")
                            ) {
                                Icon(
                                    if (isRecordingProfile) Icons.Default.Stop else Icons.Default.Mic,
                                    contentDescription = "Nahrát hlas",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isRecordingProfile) "Zastavit a uložit" else "Nahrát můj hlas",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            if (settings.hasVoiceSampleFile) {
                                IconButton(
                                    onClick = onPlayVoiceProfile,
                                    modifier = Modifier.testTag("play_voice_profile_btn")
                                ) {
                                    Icon(
                                        if (isPlayingProfile) Icons.Default.Stop else Icons.Default.PlayArrow,
                                        contentDescription = "Přehrát vzorek",
                                        tint = palette.accent
                                    )
                                }
                                IconButton(
                                    onClick = onDeleteVoiceProfile,
                                    modifier = Modifier.testTag("delete_voice_profile_btn")
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Smazat profil",
                                        tint = palette.textMuted
                                    )
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.accent.copy(alpha = 0.16f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSaveVoicePhrase(profilePhrase) }
                                        .padding(horizontal = 12.dp, vertical = 14.dp)
                                ) {
                                    Text(
                                        text = "Uložit",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.accent
                                    )
                                }
                            }
                        }
                        Text(
                            text = "HW rádia: $hardwareInfo",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Toggles
                ToggleRow(
                    title = "Stálý poslech Tessa (vykoná jakýkoliv hlasový povel)",
                    checked = settings.continuousListenEnabled,
                    onCheckedChange = onSetContinuousListen
                )
                ToggleRow(
                    title = "Aktivace jménem \"Tessa\"",
                    checked = settings.wakeWordEnabled,
                    onCheckedChange = onSetWakeWord
                )
                ToggleRow(
                    title = "Proaktivní hlasová varování (teplota motoru a baterie z OBD2)",
                    checked = settings.proactiveAlertsEnabled,
                    onCheckedChange = onSetProactiveAlerts
                )
                ToggleRow(
                    title = "Minimalistický mód (jízda bez rozptylování)",
                    checked = settings.minimalistDrivingMode,
                    onCheckedChange = onSetMinimalist
                )
                ToggleRow(
                    title = "Automatické spuštění po zapnutí zapalování",
                    checked = settings.autoStartEnabled,
                    onCheckedChange = onSetAutoStart
                )

                // Vehicle Profile & Maintenance Editor (synced with OBD2 · 360° screen)
                var vModel by remember(settings.vehicleModel) { mutableStateOf(settings.vehicleModel) }
                var vEngine by remember(settings.vehicleEngine) { mutableStateOf(settings.vehicleEngine) }
                var vPlate by remember(settings.vehiclePlate) { mutableStateOf(settings.vehiclePlate) }
                var vVin by remember(settings.vehicleVin) { mutableStateOf(settings.vehicleVin) }
                var vOdo by remember(settings.vehicleOdometerKm) { mutableStateOf(settings.vehicleOdometerKm) }
                var vOil by remember(settings.maintenanceOilKm) { mutableStateOf(settings.maintenanceOilKm) }
                var vStk by remember(settings.maintenanceStkDate) { mutableStateOf(settings.maintenanceStkDate) }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.bgDeep.copy(alpha = 0.58f),
                    border = BorderStroke(1.dp, palette.panelBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SettingSectionTitle("Údaje vozu a údržba")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = vModel,
                                onValueChange = { vModel = it },
                                label = { Text("Model") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = vEngine,
                                onValueChange = { vEngine = it },
                                label = { Text("Motor") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = vPlate,
                                onValueChange = { vPlate = it },
                                label = { Text("SPZ") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = vOdo,
                                onValueChange = { vOdo = it },
                                label = { Text("Nájezd (km)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = vVin,
                            onValueChange = { vVin = it },
                            label = { Text("VIN kód") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = vOil,
                                onValueChange = { vOil = it },
                                label = { Text("Olej za (km)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = vStk,
                                onValueChange = { vStk = it },
                                label = { Text("STK do") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Button(
                            onClick = { onSaveVehicleInfo(vModel, vEngine, vPlate, vVin, vOdo, vOil, vStk) },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_vehicle_info_btn")
                        ) {
                            Text("Uložit údaje vozu a údržbu", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // Custom Podofo Radio Software Package Mapping per Audio Source
                var pFm by remember(settings.customFmPkg) { mutableStateOf(settings.customFmPkg) }
                var pUsb by remember(settings.customUsbPkg) { mutableStateOf(settings.customUsbPkg) }
                var pBt by remember(settings.customBtPkg) { mutableStateOf(settings.customBtPkg) }
                var pYt by remember(settings.customYtPkg) { mutableStateOf(settings.customYtPkg) }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.bgDeep.copy(alpha = 0.58f),
                    border = BorderStroke(1.dp, palette.panelBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SettingSectionTitle("Zdroje rádia Podofo (vlastní balíčky aplikací)")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = pFm,
                                onValueChange = { pFm = it },
                                label = { Text("FM Rádio pkg") },
                                placeholder = { Text("com.ts.MainUI") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = pUsb,
                                onValueChange = { pUsb = it },
                                label = { Text("USB / Disk pkg") },
                                placeholder = { Text("com.ts.dvdplayer") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = pBt,
                                onValueChange = { pBt = it },
                                label = { Text("BT Hudba pkg") },
                                placeholder = { Text("com.ts.bt") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = pYt,
                                onValueChange = { pYt = it },
                                label = { Text("YouTube pkg") },
                                placeholder = { Text("com.google.android.youtube") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Button(
                            onClick = { onSaveCustomRadioPackages(pFm, pUsb, pBt, pYt) },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_radio_pkgs_btn")
                        ) {
                            Text("Uložit zdroje rádia", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                Button(
                    onClick = onOpenHomeSettings,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("set_default_launcher_btn")
                ) {
                    Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Nastavit OctaHUD jako výchozí launcher rádia",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun AppTile(
    app: InstalledAppInfo,
    shapePreset: IconShapePreset,
    onClick: () -> Unit
) {
    val palette = LocalHudPalette.current
    val bitmap = remember(app.packageName) {
        app.icon?.let { drawableToBitmap(it) }
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 4.dp)
    ) {
        CustomHudIconContainer(
            shapePreset = shapePreset,
            backgroundColor = palette.bgDeep.copy(alpha = 0.72f),
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(7.dp)) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = app.label,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = app.label.take(2).uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.accent
                    )
                }
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = app.label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SettingSectionTitle(text: String) {
    val palette = LocalHudPalette.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = palette.textPrimary
    )
}

@Composable
private fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalHudPalette.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) palette.accent else palette.bgDeep.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, if (selected) palette.accent else palette.panelBorder),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (selected) MaterialTheme.colorScheme.onPrimary else palette.textPrimary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalHudPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(palette.bgDeep.copy(alpha = 0.45f))
            .padding(horizontal = 12.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = palette.accent
            )
        )
    }
}

@Composable
private fun HardwareInfoRow(label: String, value: String) {
    val palette = LocalHudPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(palette.panelBg.copy(alpha = 0.55f))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = palette.accent,
            modifier = Modifier.weight(0.44f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textPrimary,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.56f)
        )
    }
}

private fun drawableToBitmap(drawable: Drawable): Bitmap {
    val w = drawable.intrinsicWidth.coerceIn(48, 128)
    val h = drawable.intrinsicHeight.coerceIn(48, 128)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bmp
}
