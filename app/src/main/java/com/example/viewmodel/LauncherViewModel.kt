package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AudioLibrarySource
import com.example.data.AudioSourceType
import com.example.data.BluetoothDeviceInfo
import com.example.data.CenterStageMode
import com.example.data.ChatMessage
import com.example.data.DayNightMode
import com.example.data.EqPreset
import com.example.data.IconShapePreset
import com.example.data.InstalledAppInfo
import com.example.data.LauncherPreferences
import com.example.data.LauncherSettings
import com.example.data.LauncherThemePreset
import com.example.data.LocalAudioTrack
import com.example.data.MediaState
import com.example.data.NavigationMode
import com.example.data.ObdConnectionStatus
import com.example.data.ObdFaultHistoryEntry
import com.example.data.RadioWidgetType
import com.example.data.SavedNavPin
import com.example.data.ServiceBookEntry
import com.example.data.SpeakerZone
import com.example.data.SpeedLimitZone
import com.example.data.SurroundPreset
import com.example.data.TelemetryState
import com.example.data.TessaAiVoice
import com.example.data.TessaUiState
import com.example.data.TripLogEntry
import com.example.data.VoiceOption
import com.example.services.CzechMapData
import com.example.services.CzechMapRepository
import com.example.services.GpsTelemetryManager
import com.example.services.HardwareInfoReader
import com.example.services.HeadUnitHardwareInfo
import com.example.services.InstalledAppsRepository
import com.example.services.LocalAudioPlayer
import com.example.services.MapDownloadStatus
import com.example.services.MapSearchResult
import com.example.services.NavRoute
import com.example.services.Obd2BluetoothManager
import com.example.services.PodofoAudioManager
import com.example.services.PodofoBridgeStatus
import com.example.services.PodofoSystemBridge
import com.example.services.ProactiveAlertMonitor
import com.example.services.TessaAction
import com.example.services.TessaAiRepository
import com.example.services.TessaVoiceEngine
import com.example.services.VoiceNavState
import com.example.services.VoiceNavigationTracker
import com.example.services.VoiceProfileRecorder
import com.example.services.WeatherRepository
import com.example.services.WeatherState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val TAG = "LauncherViewModel"

const val PAGE_MEDIA = 0
const val PAGE_HOME = 1
const val PAGE_NAV = 2
const val PAGE_OBD = 3
const val PAGE_CAR_INFO = 4
const val PAGE_FEATURES = 5
const val PAGE_SETTINGS = 6

data class ClockState(
    val timeText: String = "12:00",
    val dateText: String = "Sobota · 26. 12.",
    val isNightHour: Boolean = false
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = LauncherPreferences(application)
    private val gpsManager = GpsTelemetryManager(application)
    private val obdManager = Obd2BluetoothManager(application, viewModelScope)
    private val audioManager = PodofoAudioManager(application)
    private val systemBridge = PodofoSystemBridge(
        context = application,
        onMediaPlay = { if (!mediaState.value.isPlaying) togglePlayPause() },
        onMediaPause = { if (mediaState.value.isPlaying) togglePlayPause() },
        onMediaNext = { nextMedia() },
        onMediaPrev = { previousMedia() }
    )
    private val localAudioPlayer = LocalAudioPlayer(
        context = application,
        onAudioSessionReady = { sessionId ->
            audioManager.tryAttachIfSupported(sessionId)
        },
        onTrackChanged = { track, isPlaying ->
            audioManager.setLocalTrackInfo(track.title, track.subtitle, isPlaying)
        }
    )
    private val czechMapRepo = CzechMapRepository(application)
    private val appsRepo = InstalledAppsRepository(application)
    private val aiRepo = TessaAiRepository()
    private val weatherRepo = WeatherRepository()
    private val voiceRecorder = VoiceProfileRecorder(application)

    private val voiceEngine = TessaVoiceEngine(
        context = application,
        onWakeCommand = { cmd ->
            askTessa(cmd, autoOpenOverlay = false)
        },
        onDirectCommand = { cmd ->
            askTessa(cmd, autoOpenOverlay = true)
        },
        onSpeechError = { err ->
            _tessaState.value = TessaUiState.Error(err)
        }
    )

    val settings: StateFlow<LauncherSettings> = prefs.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        LauncherSettings()
    )

    val mediaState: StateFlow<MediaState> = audioManager.mediaState
    val podofoBridgeState: StateFlow<PodofoBridgeStatus> = systemBridge.status
    val localQueue: StateFlow<List<LocalAudioTrack>> = localAudioPlayer.queue
    val localCurrentIndex: StateFlow<Int> = localAudioPlayer.currentIndex
    val localLibrarySource: StateFlow<AudioLibrarySource> = localAudioPlayer.activeLibrarySource
    val localRepeatEnabled: StateFlow<Boolean> = localAudioPlayer.repeatEnabled
    val localShuffleEnabled: StateFlow<Boolean> = localAudioPlayer.shuffleEnabled
    val localPositionMs: StateFlow<Long> = localAudioPlayer.positionMs
    val localDurationMs: StateFlow<Long> = localAudioPlayer.durationMs
    val localTrackCount: StateFlow<Int> = localAudioPlayer.queue
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    val headUnitHardwareInfo: HeadUnitHardwareInfo by lazy { HardwareInfoReader.read(application) }
    val czechMapData: StateFlow<CzechMapData> = czechMapRepo.mapData
    val mapDownloadStatus: StateFlow<MapDownloadStatus> = czechMapRepo.downloadStatus
    val activeRoute: StateFlow<NavRoute?> = czechMapRepo.activeRoute
    private val voiceNavTracker = VoiceNavigationTracker()
    private val _voiceNavState = MutableStateFlow(VoiceNavState())
    val voiceNavState: StateFlow<VoiceNavState> = _voiceNavState.asStateFlow()
    private val _mapSearchResults = MutableStateFlow<List<MapSearchResult>>(emptyList())
    val mapSearchResults: StateFlow<List<MapSearchResult>> = _mapSearchResults.asStateFlow()

    val obdFaultHistory: StateFlow<List<ObdFaultHistoryEntry>> = prefs.faultHistoryFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )
    val tripHistory: StateFlow<List<TripLogEntry>> = prefs.tripHistoryFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )
    val savedNavPins: StateFlow<List<SavedNavPin>> = prefs.savedNavPinsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )
    val serviceBookEntries: StateFlow<List<ServiceBookEntry>> = prefs.serviceBookFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )
    private val alertMonitor = ProactiveAlertMonitor()
    private var lastSeenRealFaults: Set<String> = emptySet()
    private var autoConnectAttempted = false
    private var lastSavedTripSignature: String? = null

    val weather: StateFlow<WeatherState> = weatherRepo.weather
    val isRecordingProfile: StateFlow<Boolean> = voiceRecorder.isRecording
    val isPlayingProfile: StateFlow<Boolean> = voiceRecorder.isPlayingSample
    val pairedBtDevices: StateFlow<List<BluetoothDeviceInfo>> = obdManager.pairedDevices
    val discoveredObdDevices: StateFlow<List<BluetoothDeviceInfo>> = obdManager.discoveredDevices
    val isScanningObd: StateFlow<Boolean> = obdManager.isScanning
    val availableVoices: StateFlow<List<VoiceOption>> = voiceEngine.availableVoices
    val activeVoiceStatus: StateFlow<String> = voiceEngine.activeVoiceStatus
    val isVoiceListening: StateFlow<Boolean> = voiceEngine.isListening
    val isVoiceSpeaking: StateFlow<Boolean> = voiceEngine.isSpeaking
    val voiceAmplitude: StateFlow<Float> = voiceEngine.amplitude

    private val _speedLimitZone = MutableStateFlow(SpeedLimitZone.AUTO)
    val speedLimitZone: StateFlow<SpeedLimitZone> = _speedLimitZone.asStateFlow()

    private val _navQuery = MutableStateFlow("")
    val navQuery: StateFlow<String> = _navQuery.asStateFlow()

    val hardwareSummary: String
        get() = audioManager.getHardwareInfoSummary()

    val telemetry: StateFlow<TelemetryState> = combine(
        gpsManager.snapshot,
        obdManager.snapshot
    ) { gps, obd ->
        val elapsedMin = ((System.currentTimeMillis() - gps.tripStartMs) / 60_000L).toInt().coerceAtLeast(0)
        TelemetryState(
            gpsSpeedKmh = gps.speedKmh,
            gpsConnected = gps.connected,
            gpsAccuracyMeters = gps.accuracyMeters,
            bearingDegrees = gps.bearingDegrees,
            altitudeMeters = gps.altitudeMeters,
            tripDistanceKm = gps.tripDistanceKm,
            tripDurationMinutes = elapsedMin,
            gpsTrack = gps.trackPoints,
            latitude = gps.latitude,
            longitude = gps.longitude,
            obdStatus = obd.status,
            obdMessage = obd.message,
            obdDeviceName = obd.deviceName,
            obdSpeedKmh = obd.speedKmh,
            rpm = obd.rpm,
            coolantTempC = obd.coolantTempC,
            batteryVoltage = obd.batteryVoltage,
            fuelPercent = obd.fuelPercent,
            engineLoadPercent = obd.engineLoadPercent,
            intakeTempC = obd.intakeTempC,
            faultCodes = obd.faultCodes,
            isDemoPreview = obd.isDemoPreview
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TelemetryState())

    private val _clock = MutableStateFlow(currentClockState())
    val clock: StateFlow<ClockState> = _clock.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _tessaState = MutableStateFlow<TessaUiState>(TessaUiState.Idle)
    val tessaState: StateFlow<TessaUiState> = _tessaState.asStateFlow()

    private val _chatHistory = MutableStateFlow(
        listOf(
            ChatMessage(
                id = 1L,
                isUser = false,
                text = "Ahoj, jsem Tessa. Stačí zapnout stálý poslech nebo klepnout na orb a udělám cokoliv v autě i rádiu."
            )
        )
    )
    val chatHistory: StateFlow<List<ChatMessage>> = _chatHistory.asStateFlow()

    private val _showTessaOverlay = MutableStateFlow(false)
    val showTessaOverlay: StateFlow<Boolean> = _showTessaOverlay.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _navigateToPage = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val navigateToPage: SharedFlow<Int> = _navigateToPage.asSharedFlow()

    private var messageCounter = 2L

    init {
        viewModelScope.launch {
            while (isActive) {
                val gpsMs = gpsManager.snapshot.value.gpsTimeMs
                _clock.value = currentClockState(gpsMs)
                delay(15_000L)
            }
        }
        viewModelScope.launch {
            gpsManager.snapshot.collect { gps ->
                if (gps.gpsTimeMs != null) {
                    _clock.value = currentClockState(gps.gpsTimeMs)
                }
                if (gps.latitude != null && gps.longitude != null) {
                    weatherRepo.refreshIfNeeded(gps.latitude, gps.longitude)
                    val route = czechMapRepo.activeRoute.value
                    if (route != null) {
                        val (nextState, announcement) = voiceNavTracker.onLocationUpdate(
                            route = route,
                            lat = gps.latitude,
                            lon = gps.longitude,
                            isMuted = _voiceNavState.value.isMuted
                        )
                        _voiceNavState.value = nextState
                        if (announcement != null && !nextState.isMuted) {
                            voiceEngine.speak(announcement.textCs)
                            showToast(announcement.textCs)
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            // Hydrate initial DSP preset & volume once on startup without fighting per-source switches
            val initialSettings = prefs.settingsFlow.first()
            val initialSource = audioManager.mediaState.value.source
            val savedPreset = initialSettings.perSourceEqPresets[initialSource.name]
                ?.let { runCatching { EqPreset.valueOf(it) }.getOrNull() }
                ?: prefs.eqPresetFlow.first()
            audioManager.applyEqPreset(savedPreset)
            initialSettings.perSourceVolumes[initialSource.name]?.let { vol ->
                audioManager.setVolumePercent(vol)
            }
        }
        viewModelScope.launch {
            prefs.soundStageFlow.collect { (bx, fy) ->
                audioManager.setSoundStage(bx, fy)
            }
        }
        viewModelScope.launch {
            prefs.loudnessFlow.collect { enabled ->
                audioManager.setLoudness(enabled)
            }
        }
        viewModelScope.launch {
            settings.collect { s ->
                voiceEngine.applyVoiceSettings(s.selectedVoiceName, s.voicePitch, s.voiceRate)
                voiceEngine.applyNeuralAiVoiceConfig(s.useNeuralAiVoice, s.tessaAiVoice)
                voiceEngine.updateListeningConfig(s.wakeWordEnabled, s.continuousListenEnabled)
            }
        }
        viewModelScope.launch {
            isVoiceListening.collect { listening ->
                if (listening) {
                    _tessaState.value = TessaUiState.Listening
                } else if (_tessaState.value is TessaUiState.Listening) {
                    _tessaState.value = TessaUiState.Idle
                }
            }
        }
        viewModelScope.launch {
            mediaState.collect { m ->
                systemBridge.updateMediaSession(
                    title = m.title,
                    subtitle = m.subtitle,
                    sourceLabel = m.source.labelCs,
                    isPlaying = m.isPlaying
                )
            }
        }
        viewModelScope.launch {
            telemetry.collect { t ->
                systemBridge.updateTelemetryStatus(
                    gpsActive = t.gpsConnected,
                    obdStatus = t.obdStatus,
                    obdDeviceName = t.obdDeviceName
                )
                val isRealObd = t.obdStatus == ObdConnectionStatus.CONNECTED && !t.isDemoPreview
                if (!isRealObd) {
                    lastSeenRealFaults = emptySet()
                    alertMonitor.reset()
                } else {
                    // Log newly detected real DTC codes into persistent fault history
                    val currentSet = t.faultCodes.toSet()
                    val newlyAdded = currentSet - lastSeenRealFaults
                    if (newlyAdded.isNotEmpty()) {
                        val now = System.currentTimeMillis()
                        val stamp = SimpleDateFormat("d. M. HH:mm", Locale.forLanguageTag("cs-CZ")).format(Date(now))
                        val entries = newlyAdded.map { code ->
                            ObdFaultHistoryEntry(
                                code = code,
                                descriptionCs = Obd2BluetoothManager.describeDtcCs(code),
                                timestampText = stamp,
                                statusLabelCs = "Detekováno",
                                timestampMs = now
                            )
                        }
                        prefs.appendFaultHistory(entries)
                    }
                    lastSeenRealFaults = currentSet

                    // Proactive Tessa voice warnings for live coolant temp & battery voltage
                    val alerts = alertMonitor.evaluate(
                        coolantTempC = t.coolantTempC,
                        batteryVoltage = t.batteryVoltage,
                        rpm = t.rpm,
                        obdConnected = true,
                        alertsEnabled = settings.value.proactiveAlertsEnabled,
                        nowMs = System.currentTimeMillis()
                    )
                    alerts.forEach { alert ->
                        _chatHistory.value = _chatHistory.value + ChatMessage(
                            id = messageCounter++,
                            isUser = false,
                            text = alert.messageCs,
                            actionHint = if (alert.isCritical) "KRITICKÉ VAROVÁNÍ" else "Varování vozu"
                        )
                        showToast(alert.messageCs)
                        voiceEngine.speak(alert.messageCs)
                    }
                }

                // Live overspeed voice warning using real GPS or connected OBD2 speed
                if (t.gpsConnected || isRealObd) {
                    val speedAlert = alertMonitor.evaluateOverspeed(
                        speedKmh = t.activeSpeedKmh,
                        limitKmh = _speedLimitZone.value.limitKmh,
                        alertsEnabled = settings.value.proactiveAlertsEnabled,
                        nowMs = System.currentTimeMillis()
                    )
                    if (speedAlert != null) {
                        _chatHistory.value = _chatHistory.value + ChatMessage(
                            id = messageCounter++,
                            isUser = false,
                            text = speedAlert.messageCs,
                            actionHint = if (speedAlert.isCritical) "PŘEKROČENÍ RYCHLOSTI" else "Limit rychlosti"
                        )
                        showToast(speedAlert.messageCs)
                        voiceEngine.speak(speedAlert.messageCs)
                    }
                }
            }
        }
        refreshInstalledApps()
        refreshBluetoothDevices()
        if (gpsManager.hasLocationPermission()) {
            gpsManager.start()
        }
        viewModelScope.launch {
            // Attempt one-time auto-connect to last paired ELM327 adapter after settings hydrate
            val initialSettings = prefs.settingsFlow.first()
            tryAutoConnectLastObd(initialSettings.lastObdAddress)
        }
    }

    private fun tryAutoConnectLastObd(addressOverride: String? = null) {
        if (autoConnectAttempted) return
        if (!obdManager.hasBluetoothPermission()) return
        if (obdManager.snapshot.value.status != ObdConnectionStatus.DISCONNECTED) return
        val lastAddr = (addressOverride ?: settings.value.lastObdAddress).trim()
        if (lastAddr.isBlank()) return
        obdManager.refreshPairedDevices()
        val matched = obdManager.pairedDevices.value.firstOrNull {
            it.address.equals(lastAddr, ignoreCase = true)
        } ?: return
        autoConnectAttempted = true
        obdManager.connect(matched.address, matched.name)
        showToast("Automaticky připojuji OBD2: ${matched.name}")
    }

    fun onPermissionsUpdated() {
        if (gpsManager.hasLocationPermission()) gpsManager.start()
        if (obdManager.hasBluetoothPermission()) {
            obdManager.refreshPairedDevices()
            tryAutoConnectLastObd()
        }
        systemBridge.refreshAudit()
        val s = settings.value
        voiceEngine.updateListeningConfig(s.wakeWordEnabled, s.continuousListenEnabled)
    }

    fun refreshPodofoBridge() {
        systemBridge.refreshAudit()
        showToast("Stav propojení rádia Podofo aktualizován")
    }

    fun saveCurrentTripIfMeaningful() {
        val gps = gpsManager.snapshot.value
        val nowMs = System.currentTimeMillis()
        val elapsedMin = ((nowMs - gps.tripStartMs) / 60_000L).toInt().coerceAtLeast(0)
        val isMeaningful = gps.tripDistanceKm >= 0.05f || (elapsedMin >= 1 && gps.maxSpeedKmh >= 5f)
        if (!isMeaningful) return
        val roundedKm = ((gps.tripDistanceKm * 100f).toInt()) / 100f
        val signature = "${gps.tripStartMs}_$roundedKm"
        if (signature == lastSavedTripSignature) return
        lastSavedTripSignature = signature
        val avgSpeedKmh = if (elapsedMin > 0) {
            ((gps.tripDistanceKm / (elapsedMin / 60f)).toInt()).coerceIn(0, 260)
        } else {
            gps.maxSpeedKmh.toInt().coerceIn(0, 260)
        }
        val dateText = SimpleDateFormat("d. M. HH:mm", Locale.forLanguageTag("cs-CZ")).format(Date(nowMs))
        val entry = TripLogEntry(
            id = nowMs,
            dateText = dateText,
            distanceKm = gps.tripDistanceKm,
            durationMinutes = elapsedMin.coerceAtLeast(1),
            avgSpeedKmh = avgSpeedKmh,
            maxSpeedKmh = gps.maxSpeedKmh.toInt().coerceIn(0, 300),
            timestampMs = nowMs
        )
        viewModelScope.launch {
            prefs.appendTripEntry(entry)
        }
    }

    fun clearTripHistory() {
        viewModelScope.launch { prefs.clearTripHistory() }
        showToast("Historie jízd vymazána")
    }

    fun resetTrip() {
        saveCurrentTripIfMeaningful()
        gpsManager.resetTrip()
        showToast("Jízda uložena a trasa vynulována")
    }

    fun requestPage(page: Int) {
        _navigateToPage.tryEmit(page)
    }

    fun showToast(message: String) {
        _statusBanner.value = message
        viewModelScope.launch {
            delay(3_200L)
            if (_statusBanner.value == message) {
                _statusBanner.value = null
            }
        }
    }

    // --- Media / Podofo Radio & Hardware DSP Equalizer ---
    fun loadLocalAudio(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val first = localAudioPlayer.loadTracks(uris, localAudioPlayer.activeLibrarySource.value)
        if (first != null) {
            audioManager.setLocalTrackInfo(first.title, first.subtitle, true)
            showToast("Načteno ${uris.size} skladeb z disku rádia")
        } else {
            showToast("Vybraný soubor nelze přehrát")
        }
    }

    fun loadLocalFolder(treeUri: Uri, source: AudioLibrarySource = localAudioPlayer.activeLibrarySource.value) {
        viewModelScope.launch {
            showToast("Skenuji složku (${source.labelCs})...")
            val loaded = localAudioPlayer.loadFolderTree(treeUri, source)
            if (loaded.isNotEmpty()) {
                audioManager.selectSource(AudioSourceType.USB_MP3)
                showToast("Načteno ${loaded.size} skladeb z ${source.labelCs}")
            } else {
                showToast("Ve vybrané složce nejsou žádné audio soubory")
            }
        }
    }

    fun setLocalLibrarySource(source: AudioLibrarySource) {
        localAudioPlayer.setLibrarySource(source)
        showToast("Zdroj knihovny: ${source.labelCs}")
    }

    fun playLocalTrackAt(index: Int) {
        val tr = localAudioPlayer.playIndex(index)
        if (tr != null) {
            audioManager.setLocalTrackInfo(tr.title, tr.subtitle, true)
        }
    }

    fun toggleLocalRepeat() {
        localAudioPlayer.toggleRepeat()
        showToast(if (localAudioPlayer.repeatEnabled.value) "Opakování skladby zapnuto" else "Opakování vypnuto")
    }

    fun toggleLocalShuffle() {
        localAudioPlayer.toggleShuffle()
        showToast(if (localAudioPlayer.shuffleEnabled.value) "Náhodné přehrávání zapnuto" else "Náhodné přehrávání vypnuto")
    }

    fun removeLocalTrackAt(index: Int) {
        localAudioPlayer.removeTrackAt(index)
        showToast("Skladba odebrána z fronty")
    }

    fun clearLocalQueue() {
        localAudioPlayer.clearQueue()
        showToast("Fronta skladeb vymazána")
    }

    fun seekLocalAudio(positionMs: Long) {
        localAudioPlayer.seekTo(positionMs)
    }

    fun setLoudness(enabled: Boolean) {
        audioManager.setLoudness(enabled)
        viewModelScope.launch { prefs.setLoudness(enabled) }
        showToast(if (enabled) "Hlasitý (Loudness) zapnut" else "Hlasitý (Loudness) vypnut")
    }

    fun resetAllDsp() {
        val activeSource = mediaState.value.source
        audioManager.resetAllDsp()
        viewModelScope.launch {
            prefs.setSourceEqPreset(activeSource, EqPreset.NORMAL)
            prefs.setLoudness(false)
            prefs.setSoundStage(0f, 0f)
        }
        showToast("DSP ekvalizér a zóna obnoveny na výchozí")
    }

    fun setFeatureToggle(key: String, enabled: Boolean) {
        viewModelScope.launch { prefs.setFeatureToggle(key, enabled) }
    }

    fun selectAudioSource(source: AudioSourceType) {
        val prevMedia = mediaState.value
        val prevSource = prevMedia.source
        if (prevSource != source) {
            val prevPreset = prevMedia.eqPreset
            val prevVolume = prevMedia.volumePercent
            viewModelScope.launch {
                prefs.setSourceEqPreset(prevSource, prevPreset)
                prefs.setSourceVolume(prevSource, prevVolume)
            }
        }
        if (source != AudioSourceType.USB_MP3) {
            localAudioPlayer.pause()
        }
        audioManager.selectSource(source)
        if (source == AudioSourceType.USB_MP3) {
            localAudioPlayer.currentTrack?.let { tr ->
                audioManager.setLocalTrackInfo(tr.title, tr.subtitle, localAudioPlayer.isPlaying.value)
            }
        }
        // Restore remembered DSP preset and volume for the newly selected audio source
        val s = settings.value
        val savedPreset = s.perSourceEqPresets[source.name]
            ?.let { runCatching { EqPreset.valueOf(it) }.getOrNull() }
        val savedVolume = s.perSourceVolumes[source.name]
        if (savedPreset != null) {
            audioManager.applyEqPreset(savedPreset)
        }
        if (savedVolume != null) {
            audioManager.setVolumePercent(savedVolume)
        }
        if (savedPreset != null || savedVolume != null) {
            val eqLabel = savedPreset?.labelCs ?: mediaState.value.eqPreset.labelCs
            val volLabel = savedVolume ?: mediaState.value.volumePercent
            showToast("${source.labelCs}: DSP $eqLabel · hlasitost $volLabel%")
        }
    }

    fun selectStation(index: Int) {
        localAudioPlayer.pause()
        audioManager.selectStation(index)
    }

    fun tuneFrequency(deltaMhz: Float) = audioManager.tuneFrequency(deltaMhz)

    fun togglePlayPause() {
        if (mediaState.value.source == AudioSourceType.USB_MP3 && localAudioPlayer.queue.value.isNotEmpty()) {
            val playing = localAudioPlayer.togglePlayPause() ?: return
            val tr = localAudioPlayer.currentTrack
            if (tr != null) {
                audioManager.setLocalTrackInfo(tr.title, tr.subtitle, playing)
            }
        } else {
            audioManager.togglePlayPause()
        }
    }

    fun nextMedia() {
        if (mediaState.value.source == AudioSourceType.USB_MP3 && localAudioPlayer.queue.value.isNotEmpty()) {
            val tr = localAudioPlayer.next()
            if (tr != null) {
                audioManager.setLocalTrackInfo(tr.title, tr.subtitle, true)
            }
        } else {
            audioManager.next()
        }
    }

    fun previousMedia() {
        if (mediaState.value.source == AudioSourceType.USB_MP3 && localAudioPlayer.queue.value.isNotEmpty()) {
            val tr = localAudioPlayer.previous()
            if (tr != null) {
                audioManager.setLocalTrackInfo(tr.title, tr.subtitle, true)
            }
        } else {
            audioManager.previous()
        }
    }

    fun adjustVolume(delta: Int) {
        audioManager.adjustVolume(delta)
        val src = mediaState.value.source
        val vol = mediaState.value.volumePercent
        viewModelScope.launch { prefs.setSourceVolume(src, vol) }
    }

    fun setVolume(percent: Int) {
        audioManager.setVolumePercent(percent)
        val src = mediaState.value.source
        val vol = mediaState.value.volumePercent
        viewModelScope.launch { prefs.setSourceVolume(src, vol) }
    }

    fun toggleMute() = audioManager.toggleMute()

    fun applyEqPreset(preset: EqPreset) {
        val src = mediaState.value.source
        audioManager.applyEqPreset(preset)
        viewModelScope.launch { prefs.setSourceEqPreset(src, preset) }
        showToast("DSP (${src.labelCs}): ${preset.labelCs}")
    }

    fun cycleEqPreset() {
        val src = mediaState.value.source
        val next = audioManager.cycleEqPreset()
        viewModelScope.launch { prefs.setSourceEqPreset(src, next) }
        showToast("DSP (${src.labelCs}): ${next.labelCs}")
    }

    fun setEqBandLevel(index: Int, levelDb: Int) {
        audioManager.setEqBandLevel(index, levelDb)
    }

    fun setSoundStage(balanceX: Float, faderY: Float) {
        audioManager.setSoundStage(balanceX, faderY)
        viewModelScope.launch { prefs.setSoundStage(balanceX, faderY) }
    }

    fun focusSpeaker(zone: SpeakerZone) {
        audioManager.focusSpeaker(zone)
        viewModelScope.launch { prefs.setSoundStage(zone.targetX, zone.targetY) }
        showToast("Zvuk zaměřen: ${zone.labelCs}")
    }

    fun toggleSpeakerMute(zone: SpeakerZone) {
        audioManager.toggleSpeakerMute(zone)
    }

    fun resetSoundStage() {
        audioManager.resetSoundStage()
        viewModelScope.launch { prefs.setSoundStage(0f, 0f) }
        showToast("Vyvážení zvuku vycentrováno")
    }

    fun openSystemAudioEffects() {
        if (!audioManager.openSystemAudioEffects()) {
            showToast("Systémové DSP rádia není na tomto zařízení k dispozici")
        }
    }

    fun applySurroundPreset(preset: SurroundPreset) = audioManager.applySurroundPreset(preset)
    fun adjustSubDelay(deltaMs: Float) = audioManager.adjustSubDelay(deltaMs)
    fun setSpeakerDelay(zone: SpeakerZone, ms: Float) = audioManager.setSpeakerDelay(zone, ms)
    fun setBassBoost(frontDb: Int? = null, rearDb: Int? = null, frontHz: Int? = null, rearHz: Int? = null) =
        audioManager.setBassBoost(frontDb, rearDb, frontHz, rearHz)
    fun setSubwooferConfig(gainDb: Int? = null, freqHz: Int? = null) =
        audioManager.setSubwooferConfig(gainDb, freqHz)
    fun setBassFilter(frontHz: Int? = null, rearHz: Int? = null) =
        audioManager.setBassFilter(frontHz, rearHz)

    fun cycleSpeedLimitZone() {
        val all = SpeedLimitZone.entries
        val next = all[(all.indexOf(_speedLimitZone.value) + 1) % all.size]
        _speedLimitZone.value = next
        showToast("Limit rychlosti: ${if (next == SpeedLimitZone.AUTO) "AUTO (GPS)" else "${next.labelCs} ${next.limitKmh} km/h"}")
    }

    // --- Driver Voice Profile Recording ---
    fun toggleRecordVoiceProfile(phrase: String) {
        if (voiceRecorder.isRecording.value) {
            val saved = voiceRecorder.stopRecording()
            val stamp = SimpleDateFormat("d. M. HH:mm", Locale.forLanguageTag("cs-CZ")).format(Date())
            viewModelScope.launch {
                prefs.setVoiceProfile(phrase.trim(), stamp, saved)
            }
            showToast(if (saved) "Hlasový profil uložen" else "Záznam nebyl uložen")
        } else {
            val started = voiceRecorder.startRecording()
            if (started) {
                showToast("Nahrávám hlasový vzorek (max 8 s)...")
            } else {
                showToast("Povolte mikrofon pro nahrání hlasu")
            }
        }
    }

    fun saveVoiceProfilePhrase(phrase: String) {
        val stamp = SimpleDateFormat("d. M. HH:mm", Locale.forLanguageTag("cs-CZ")).format(Date())
        viewModelScope.launch {
            prefs.setVoiceProfile(phrase.trim(), stamp, voiceRecorder.hasSample())
        }
        showToast("Hlasová data Tessa uložena")
    }

    fun playVoiceProfileSample() {
        if (!voiceRecorder.playSample()) {
            showToast("Žádný uložený vzorek hlasu")
        }
    }

    fun deleteVoiceProfile() {
        voiceRecorder.deleteSample()
        viewModelScope.launch {
            prefs.setVoiceProfile("", "", false)
        }
        showToast("Hlasový profil vymazán")
    }

    fun openPodofoHardware(source: AudioSourceType) {
        if (source != AudioSourceType.USB_MP3) {
            localAudioPlayer.pause()
        }
        audioManager.selectSource(source)
        val s = settings.value
        val customPkg = when (source) {
            AudioSourceType.FM_RADIO -> s.customFmPkg
            AudioSourceType.USB_MP3 -> s.customUsbPkg
            AudioSourceType.BLUETOOTH -> s.customBtPkg
            AudioSourceType.YOUTUBE -> s.customYtPkg
        }
        val opened = audioManager.openPodofoHardwareApp(source, customPkg)
        if (!opened) {
            showToast("Externí aplikace ${source.labelCs} nenalezena — ovládání probíhá přes rádio")
        }
    }

    // --- Bottom Radio Widget Click Dispatcher ---
    fun handleRadioWidgetClick(widget: RadioWidgetType) {
        when (widget) {
            RadioWidgetType.FM_TUNER -> {
                selectAudioSource(AudioSourceType.FM_RADIO)
                requestPage(PAGE_MEDIA)
            }
            RadioWidgetType.USB_DISK -> {
                selectAudioSource(AudioSourceType.USB_MP3)
                requestPage(PAGE_MEDIA)
            }
            RadioWidgetType.BLUETOOTH -> {
                selectAudioSource(AudioSourceType.BLUETOOTH)
                requestPage(PAGE_MEDIA)
            }
            RadioWidgetType.YOUTUBE -> {
                selectAudioSource(AudioSourceType.YOUTUBE)
                requestPage(PAGE_MEDIA)
            }
            RadioWidgetType.NAVIGATION -> requestPage(PAGE_NAV)
            RadioWidgetType.DSP_EQ -> requestPage(PAGE_MEDIA)
            RadioWidgetType.VOLUME_CTRL -> {
                adjustVolume(10)
                showToast("Hlasitost: ${mediaState.value.volumePercent}%")
            }
            RadioWidgetType.APPS_DRAWER -> requestPage(PAGE_SETTINGS)
        }
    }

    // --- OBD2 Bluetooth ELM327 ---
    fun refreshBluetoothDevices() = obdManager.refreshPairedDevices()

    fun startObdScan() = obdManager.startDiscovery()

    fun stopObdScan() = obdManager.stopDiscovery()

    fun connectObd(device: BluetoothDeviceInfo) {
        obdManager.connect(device.address, device.name)
        viewModelScope.launch { prefs.setLastObdAddress(device.address) }
    }

    fun pairAndConnectObd(device: BluetoothDeviceInfo) {
        obdManager.pairAndConnect(device.address, device.name)
        viewModelScope.launch { prefs.setLastObdAddress(device.address) }
    }

    fun disconnectObd() = obdManager.stop()

    fun readObdFaultsNow() {
        obdManager.readFaultCodesNow()
        showToast("Čtu chybové kódy řídicí jednotky (Mode 03)...")
    }

    fun clearObdFaults() {
        val snap = telemetry.value
        val activeCodes = snap.faultCodes
        if (snap.obdStatus == ObdConnectionStatus.CONNECTED && !snap.isDemoPreview && activeCodes.isNotEmpty()) {
            val now = System.currentTimeMillis()
            val stamp = SimpleDateFormat("d. M. HH:mm", Locale.forLanguageTag("cs-CZ")).format(Date(now))
            val clearedEntries = activeCodes.map { code ->
                ObdFaultHistoryEntry(
                    code = code,
                    descriptionCs = Obd2BluetoothManager.describeDtcCs(code),
                    timestampText = stamp,
                    statusLabelCs = "Smazáno",
                    timestampMs = now
                )
            }
            viewModelScope.launch { prefs.appendFaultHistory(clearedEntries) }
        }
        obdManager.clearFaultCodes()
        showToast("Mažu chybové kódy OBD2 (Mode 04)...")
    }

    fun clearFaultHistory() {
        viewModelScope.launch { prefs.clearFaultHistory() }
        showToast("Historie chyb OBD2 vymazána")
    }

    fun toggleDemoObdPreview() {
        if (telemetry.value.isDemoPreview) {
            obdManager.stop()
            showToast("Ukázkový režim OBD2 vypnut")
        } else {
            obdManager.startDemoPreview()
            showToast("Aktivní ukázková telemetrie pro náhled HUD")
        }
    }

    // --- Vehicle Profile, 360° Hotspot Notes & Custom Podofo Sources ---
    fun saveVehicleInfo(
        model: String,
        engine: String,
        plate: String,
        vin: String,
        odometerKm: String,
        oilKm: String,
        stkDate: String
    ) {
        viewModelScope.launch {
            prefs.setVehicleInfo(model, engine, plate, vin, odometerKm, oilKm, stkDate)
        }
        showToast("Údaje vozu a údržba uloženy")
    }

    fun saveBodyNote(zone: String, note: String) {
        viewModelScope.launch {
            prefs.setBodyNote(zone, note)
        }
        showToast("Poznámka uložena")
    }

    fun saveVehiclePartNote(partKey: String, note: String) {
        viewModelScope.launch {
            prefs.setPartNote(partKey, note)
        }
        showToast("Poznámka dílu uložena")
    }

    fun addServiceBookEntry(
        partKey: String,
        partLabelCs: String,
        dateText: String,
        odometerKm: String,
        description: String,
        costCzk: String,
        nextServiceNote: String
    ) {
        val nowMs = System.currentTimeMillis()
        val effectiveDate = dateText.trim().ifBlank {
            SimpleDateFormat("d. M. yyyy", Locale.forLanguageTag("cs-CZ")).format(Date(nowMs))
        }
        val entry = ServiceBookEntry(
            id = nowMs,
            partKey = partKey,
            partLabelCs = partLabelCs,
            dateText = effectiveDate,
            odometerKm = odometerKm.trim(),
            description = description.trim(),
            costCzk = costCzk.trim(),
            nextServiceNote = nextServiceNote.trim(),
            timestampMs = nowMs
        )
        viewModelScope.launch {
            prefs.addServiceBookEntry(entry)
        }
        showToast("Záznam uložen do servisní knihy")
    }

    fun deleteServiceBookEntry(entryId: Long) {
        viewModelScope.launch {
            prefs.deleteServiceBookEntry(entryId)
        }
        showToast("Záznam odstraněn")
    }

    fun saveCustomRadioPackages(fm: String, usb: String, bt: String, yt: String) {
        viewModelScope.launch {
            prefs.setCustomRadioPackages(fm, usb, bt, yt)
        }
        showToast("Zdroje rádia Podofo uloženy")
    }

    // --- Installed Apps & In-App Google Maps Navigation ---
    fun refreshInstalledApps() {
        viewModelScope.launch {
            _installedApps.value = appsRepo.loadInstalledApps()
        }
    }

    fun launchApp(pkg: String) {
        if (!appsRepo.launchApp(pkg)) {
            showToast("Aplikaci nelze spustit")
        }
    }

    fun setNavigationMode(mode: NavigationMode) {
        viewModelScope.launch { prefs.setNavigationMode(mode) }
        showToast("Navigace: ${mode.labelCs}")
    }

    fun downloadCzechMap() {
        viewModelScope.launch {
            czechMapRepo.downloadCzechAreaMap(
                centerLat = telemetry.value.latitude,
                centerLon = telemetry.value.longitude
            )
            val st = czechMapRepo.downloadStatus.value
            showToast(st.message)
        }
    }

    fun searchCzechPlace(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        _navQuery.value = clean
        viewModelScope.launch {
            val results = czechMapRepo.searchCzechPlace(clean)
            _mapSearchResults.value = results
            if (results.isEmpty()) {
                showToast("Místo \"$clean\" v Česku nebylo nalezeno")
            }
        }
    }

    fun selectMapSearchResult(result: MapSearchResult) {
        _mapSearchResults.value = emptyList()
        _navQuery.value = result.title
        val fromLat = telemetry.value.latitude ?: 50.0755
        val fromLon = telemetry.value.longitude ?: 14.4378
        viewModelScope.launch {
            showToast("Počítám trasu → ${result.title}...")
            val route = czechMapRepo.calculateRoute(fromLat, fromLon, result.lat, result.lon, result.title)
            val (navState, announcement) = voiceNavTracker.onRouteStarted(route, _voiceNavState.value.isMuted)
            _voiceNavState.value = navState
            val km = String.format("%.1f", route.totalDistanceMeters / 1000.0)
            showToast("Trasa připravena: ${result.title} ($km km)")
            if (!navState.isMuted) {
                voiceEngine.speak(announcement.textCs)
            }
        }
    }

    fun clearMapSearchResults() {
        _mapSearchResults.value = emptyList()
    }

    fun clearMapRoute() {
        czechMapRepo.clearRoute()
        voiceNavTracker.reset()
        _voiceNavState.value = VoiceNavState(isMuted = _voiceNavState.value.isMuted)
        showToast("Navigace ukončena")
    }

    fun saveNavPin(kind: String, label: String) {
        val cleanLabel = label.trim().ifBlank {
            when (kind) {
                "home" -> "Domů"
                "work" -> "Práce"
                else -> "Uložené místo"
            }
        }
        val routeEnd = czechMapRepo.activeRoute.value?.points?.lastOrNull()
        val lat = telemetry.value.latitude ?: routeEnd?.latitude
        val lon = telemetry.value.longitude ?: routeEnd?.longitude
        if (lat == null || lon == null) {
            showToast("Chybí GPS poloha — počkejte na signál nebo vyhledejte trasu")
            return
        }
        val pinId = if (kind == "custom") "pin_${System.currentTimeMillis()}" else kind
        val pin = SavedNavPin(
            id = pinId,
            label = cleanLabel,
            kind = kind,
            lat = lat,
            lon = lon
        )
        viewModelScope.launch { prefs.upsertSavedNavPin(pin) }
        showToast("Místo \"$cleanLabel\" uloženo")
    }

    fun deleteNavPin(pinId: String) {
        viewModelScope.launch { prefs.deleteSavedNavPin(pinId) }
        showToast("Uložené místo odstraněno")
    }

    fun selectSavedPin(pin: SavedNavPin) {
        _mapSearchResults.value = emptyList()
        _navQuery.value = pin.label
        val fromLat = telemetry.value.latitude ?: 50.0755
        val fromLon = telemetry.value.longitude ?: 14.4378
        viewModelScope.launch {
            showToast("Počítám trasu → ${pin.label}...")
            val route = czechMapRepo.calculateRoute(fromLat, fromLon, pin.lat, pin.lon, pin.label)
            val (navState, announcement) = voiceNavTracker.onRouteStarted(route, _voiceNavState.value.isMuted)
            _voiceNavState.value = navState
            val km = String.format("%.1f", route.totalDistanceMeters / 1000.0)
            showToast("Trasa připravena: ${pin.label} ($km km)")
            if (!navState.isMuted) {
                voiceEngine.speak(announcement.textCs)
            }
        }
    }

    fun toggleVoiceNavMute() {
        val nextMuted = !_voiceNavState.value.isMuted
        _voiceNavState.value = _voiceNavState.value.copy(isMuted = nextMuted)
        if (nextMuted) {
            voiceEngine.stopSpeaking()
            showToast("Hlasové navádění ztlumeno")
        } else {
            showToast("Hlasové navádění zapnuto")
        }
    }

    fun repeatVoiceNavInstruction() {
        val route = czechMapRepo.activeRoute.value ?: return
        val ann = voiceNavTracker.repeatInstruction(route, _voiceNavState.value)
        voiceEngine.speak(ann.textCs)
        showToast(ann.textCs)
    }

    fun setNavDestination(destination: String) {
        _navQuery.value = destination.trim()
        requestPage(PAGE_NAV)
        if (settings.value.navigationMode == NavigationMode.HOLO_GPS_3D && destination.isNotBlank()) {
            viewModelScope.launch {
                val results = czechMapRepo.searchCzechPlace(destination)
                val first = results.firstOrNull()
                if (first != null) {
                    val fromLat = telemetry.value.latitude ?: 50.0755
                    val fromLon = telemetry.value.longitude ?: 14.4378
                    val route = czechMapRepo.calculateRoute(fromLat, fromLon, first.lat, first.lon, first.title)
                    val (navState, announcement) = voiceNavTracker.onRouteStarted(route, _voiceNavState.value.isMuted)
                    _voiceNavState.value = navState
                    if (!navState.isMuted) {
                        voiceEngine.speak(announcement.textCs)
                    }
                }
            }
        }
    }

    fun launchNavigation() {
        requestPage(PAGE_NAV)
    }

    fun launchNavigationTo(destination: String) {
        setNavDestination(destination)
    }

    fun launchExternalGoogleMaps(destination: String) {
        val ctx = getApplication<Application>()
        val target = destination.trim()
        val uri = when {
            target.startsWith("https://") || target.startsWith("http://") -> Uri.parse(target)
            target.isNotEmpty() -> Uri.parse("google.navigation:q=${Uri.encode(target)}")
            else -> {
                val lat = telemetry.value.latitude ?: 50.0755
                val lon = telemetry.value.longitude ?: 14.4378
                Uri.parse("geo:$lat,$lon?z=15")
            }
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(intent) }.onFailure {
            if (!appsRepo.launchNavigation()) {
                showToast("Google Mapy nejsou na rádiu nainstalovány")
            }
        }
    }

    fun openHomeSettings() = appsRepo.openHomeLauncherSettings()
    fun openBluetoothSettings() = appsRepo.openBluetoothSettings()

    // --- Launcher Personalization ---
    fun setTheme(preset: LauncherThemePreset) = viewModelScope.launch { prefs.setTheme(preset) }
    fun setDayNight(mode: DayNightMode) = viewModelScope.launch { prefs.setDayNight(mode) }
    fun cycleDayNight() {
        val next = when (settings.value.dayNightMode) {
            DayNightMode.NIGHT -> DayNightMode.DAY
            DayNightMode.DAY -> DayNightMode.AUTO
            DayNightMode.AUTO -> DayNightMode.NIGHT
        }
        setDayNight(next)
        showToast("Režim displeje: ${next.labelCs}")
    }

    fun setCenterStageMode(mode: CenterStageMode) = viewModelScope.launch {
        prefs.setCenterStageMode(mode)
    }

    fun cycleCenterStageMode() {
        val all = CenterStageMode.entries
        val next = all[(all.indexOf(settings.value.centerStageMode) + 1) % all.size]
        setCenterStageMode(next)
        showToast("Zobrazení vozu: ${next.labelCs}")
    }

    fun setIconShape(shape: IconShapePreset) = viewModelScope.launch { prefs.setIconShape(shape) }
    fun setWakeWord(enabled: Boolean) = viewModelScope.launch { prefs.setWakeWord(enabled) }
    fun setAutoStart(enabled: Boolean) = viewModelScope.launch { prefs.setAutoStart(enabled) }
    fun setMinimalistMode(enabled: Boolean) = viewModelScope.launch { prefs.setMinimalistMode(enabled) }
    fun setProactiveAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setProactiveAlertsEnabled(enabled) }
        showToast(if (enabled) "Proaktivní hlasová varování zapnuta" else "Proaktivní varování vypnuta")
    }

    fun toggleContinuousListening() {
        val next = !settings.value.continuousListenEnabled
        viewModelScope.launch { prefs.setContinuousListen(next) }
        voiceEngine.updateListeningConfig(settings.value.wakeWordEnabled, next)
        showToast(if (next) "Tessa nyní stále naslouchá!" else "Stálý poslech vypnut")
    }

    fun setContinuousListening(enabled: Boolean) {
        viewModelScope.launch { prefs.setContinuousListen(enabled) }
        voiceEngine.updateListeningConfig(settings.value.wakeWordEnabled, enabled)
    }

    fun toggleRadioWidget(widget: RadioWidgetType) {
        val current = settings.value.activeRadioWidgets.toMutableList()
        if (current.contains(widget)) {
            if (current.size > 3) current.remove(widget) else showToast("Ponechte alespoň 3 widgety rádia")
        } else {
            if (current.size >= 6) current.removeAt(0)
            current.add(widget)
        }
        viewModelScope.launch { prefs.setActiveRadioWidgets(current) }
    }

    fun setUseNeuralAiVoice(enabled: Boolean) {
        viewModelScope.launch { prefs.setUseNeuralAiVoice(enabled) }
        voiceEngine.applyNeuralAiVoiceConfig(enabled, settings.value.tessaAiVoice)
        showToast(if (enabled) "Přirozený AI hlas Tessa aktivní" else "Přepnuto na offline hlas")
    }

    fun setTessaAiVoice(voice: TessaAiVoice, preview: Boolean = false) {
        viewModelScope.launch { prefs.setTessaAiVoice(voice) }
        voiceEngine.applyNeuralAiVoiceConfig(true, voice)
        if (preview) {
            voiceEngine.speak("Ahoj, jsem Tessa, tvoje hlasová asistentka ve Škodě Octavia. Všechno je připravené na cestu.")
        }
    }

    fun setVoiceSettings(name: String, pitch: Float, rate: Float, preview: Boolean = false) {
        viewModelScope.launch { prefs.setVoice(name, pitch, rate) }
        voiceEngine.applyVoiceSettings(name, pitch, rate)
        if (preview) {
            voiceEngine.speak("Ahoj, jsem Tessa. Všechny systémy vozu Škoda Octavia jsou připraveny.")
        }
    }

    // --- Tessa AI Assistant ---
    fun openTessaOverlay() {
        _showTessaOverlay.value = true
    }

    fun closeTessaOverlay() {
        _showTessaOverlay.value = false
        if (!settings.value.continuousListenEnabled) {
            voiceEngine.stopListening()
        }
    }

    fun triggerVoiceInput() {
        voiceEngine.startDirectListening()
    }

    fun stopTessaVoice() {
        voiceEngine.stopSpeaking()
        voiceEngine.stopListening()
        _tessaState.value = TessaUiState.Idle
    }

    fun clearTessaChat() {
        aiRepo.clearHistory()
        _chatHistory.value = listOf(
            ChatMessage(
                id = messageCounter++,
                isUser = false,
                text = "Konverzace vymazána. Jak ti mohu na cestě pomoci?"
            )
        )
        _tessaState.value = TessaUiState.Idle
    }

    fun askTessa(prompt: String, autoOpenOverlay: Boolean = false) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) return
        if (autoOpenOverlay) {
            _showTessaOverlay.value = true
        }
        voiceEngine.stopSpeaking()
        _chatHistory.value = _chatHistory.value + ChatMessage(
            id = messageCounter++,
            isUser = true,
            text = trimmed
        )
        // Ultra-fast (< 50 ms) local Czech command router before calling cloud Gemini
        val instant = tryInstantLocalCommand(trimmed)
        if (instant != null) {
            val (reply, action) = instant
            val hint = executeTessaAction(action)
            if (hint != null) showToast("Tessa: $hint")
            _chatHistory.value = _chatHistory.value + ChatMessage(
                id = messageCounter++,
                isUser = false,
                text = reply,
                actionHint = hint
            )
            _tessaState.value = TessaUiState.Speaking(reply)
            voiceEngine.speak(reply)
            return
        }

        _tessaState.value = TessaUiState.Thinking

        viewModelScope.launch {
            try {
                val (reply, action) = aiRepo.askTessaStream(
                    userQuery = trimmed,
                    telemetry = telemetry.value,
                    media = mediaState.value,
                    onPartial = { partial ->
                        if (partial.isNotBlank()) {
                            _tessaState.value = TessaUiState.Streaming(partial)
                        }
                    }
                )
                val hint = executeTessaAction(action)
                if (hint != null) {
                    showToast("Tessa: $hint")
                }
                _chatHistory.value = _chatHistory.value + ChatMessage(
                    id = messageCounter++,
                    isUser = false,
                    text = reply,
                    actionHint = hint
                )
                _tessaState.value = TessaUiState.Speaking(reply)
                voiceEngine.speak(reply)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Tessa AI timeout", e)
                _tessaState.value = TessaUiState.Error("Odpověď AI vypršela. Zkuste to prosím znovu.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Tessa AI failed", e)
                _tessaState.value = TessaUiState.Error(
                    e.localizedMessage ?: "Nepodařilo se spojit s AI asistentkou Tessa."
                )
            }
        }
    }

    private fun tryInstantLocalCommand(raw: String): Pair<String, TessaAction>? {
        val norm = Normalizer.normalize(raw.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .trim()
        // Navigation to specific place: "naviguj do ...", "cesta do ...", "jedeme do ..."
        val navMatch = Regex("""(?:naviguj|jedeme|cesta|zaved|ukaz cestu)\s+(?:do|na|k|ke)\s+(.+)""").find(norm)
        if (navMatch != null) {
            val dest = navMatch.groupValues[1].trim()
            if (dest.isNotBlank()) {
                return "Spouštím navigaci do $dest." to TessaAction.NavigateTo(dest)
            }
        }
        return when {
            Regex("""\b(navigac|mapy|mapa|naviguj)\b""").containsMatchIn(norm) ->
                "Otevírám navigaci s mapami." to TessaAction.OpenNav
            Regex("""\b(youtube|yt)\b""").containsMatchIn(norm) ->
                "Otevírám YouTube v rádiu." to TessaAction.SourceYouTube
            Regex("""\b(radio|fm|stanic)\b""").containsMatchIn(norm) && !norm.contains("bluetooth") ->
                "Přepínám na FM rádio." to TessaAction.SourceFm
            Regex("""\b(usb|disk|mp3|flešk|flesk|knihovn)\b""").containsMatchIn(norm) ->
                "Přepínám na hudbu z disku." to TessaAction.SourceUsb
            Regex("""\b(bluetooth|bt|a2dp)\b""").containsMatchIn(norm) ->
                "Přepínám na Bluetooth audio." to TessaAction.SourceBt
            Regex("""\b(zvys|pridej|zesil|nahlas)\b""").containsMatchIn(norm) ->
                "Zesiluji hlasitost." to TessaAction.VolUp
            Regex("""\b(sniz|uber|potichu|tis|ztiš)\b""").containsMatchIn(norm) ->
                "Snižuji hlasitost." to TessaAction.VolDown
            Regex("""\b(ztlum|mute|ticho|vypni zvuk)\b""").containsMatchIn(norm) ->
                "Ztlumuji zvuk." to TessaAction.VolMute
            Regex("""\b(dalsi|preskoc|next)\b""").containsMatchIn(norm) ->
                "Přepínám na další." to TessaAction.MediaNext
            Regex("""\b(predchozi|zpet|minul)\b""").containsMatchIn(norm) ->
                "Vracím předchozí." to TessaAction.MediaPrev
            Regex("""\b(pauz|stopni|zastav hudb|pust hudb|prehraj)\b""").containsMatchIn(norm) ->
                "Přepínám přehrávání." to TessaAction.MediaPlayPause
            Regex("""\b(basy|bas)\b""").containsMatchIn(norm) ->
                "Nastavuji ekvalizér na Basy plus." to TessaAction.EqBass
            Regex("""\brock\b""").containsMatchIn(norm) ->
                "Nastavuji ekvalizér na Rock." to TessaAction.EqRock
            Regex("""\bpop\b""").containsMatchIn(norm) ->
                "Nastavuji ekvalizér na Pop." to TessaAction.EqPop
            Regex("""\b(normalni|reset)\b""").containsMatchIn(norm) && norm.contains("eq") ->
                "Nastavuji normální ekvalizér." to TessaAction.EqNormal
            Regex("""\b(obd|diagnostik|motor|teplot|bateri|chyby|zavady)\b""").containsMatchIn(norm) ->
                "Otevírám OBD2 diagnostiku a údaje vozu." to TessaAction.OpenObd
            Regex("""\b(nastaveni|aplikac)\b""").containsMatchIn(norm) ->
                "Otevírám aplikace a nastavení." to TessaAction.OpenSettings
            Regex("""\b(hudb|ekvalizer|dsp)\b""").containsMatchIn(norm) ->
                "Otevírám rádio a DSP studio." to TessaAction.OpenMedia
            Regex("""\b(domu|hlavni|hud)\b""").containsMatchIn(norm) ->
                "Vracím se na hlavní HUD obrazovku." to TessaAction.OpenHome
            Regex("""\b(den|denni|svetl)\b""").containsMatchIn(norm) ->
                "Zapínám denní režim." to TessaAction.ModeDay
            Regex("""\b(noc|nocni|tmav)\b""").containsMatchIn(norm) ->
                "Zapínám noční režim." to TessaAction.ModeNight
            Regex("""\b(360|knight|sken)\b""").containsMatchIn(norm) ->
                "Přepínám na 360 stupňový sken vozu." to TessaAction.CarKnight360
            Regex("""\b(gps jizd|radar|silnic)\b""").containsMatchIn(norm) ->
                "Přepínám na živou GPS jízdu." to TessaAction.CarGpsRadar
            Regex("""\b(kolik jedu|rychlost)\b""").containsMatchIn(norm) ->
                "Aktuální rychlost je ${telemetry.value.activeSpeedKmh} kilometrů za hodinu." to TessaAction.None
            else -> null
        }
    }

    private fun executeTessaAction(action: TessaAction): String? = when (action) {
        is TessaAction.OpenHome -> { requestPage(PAGE_HOME); "Hlavní HUD" }
        is TessaAction.OpenMedia -> { requestPage(PAGE_MEDIA); "Rádio & DSP" }
        is TessaAction.OpenObd -> { requestPage(PAGE_OBD); "OBD2 & 360°" }
        is TessaAction.OpenSettings -> { requestPage(PAGE_SETTINGS); "Aplikace & Nastavení" }
        is TessaAction.OpenNav -> { requestPage(PAGE_NAV); "Navigace" }
        is TessaAction.NavigateTo -> { launchNavigationTo(action.destination); "Navigace → ${action.destination}" }
        is TessaAction.OpenYouTube -> { selectAudioSource(AudioSourceType.YOUTUBE); requestPage(PAGE_MEDIA); "YouTube" }
        is TessaAction.SourceFm -> { selectAudioSource(AudioSourceType.FM_RADIO); requestPage(PAGE_MEDIA); "FM Rádio" }
        is TessaAction.SourceUsb -> { selectAudioSource(AudioSourceType.USB_MP3); requestPage(PAGE_MEDIA); "USB / Disk" }
        is TessaAction.SourceBt -> { selectAudioSource(AudioSourceType.BLUETOOTH); requestPage(PAGE_MEDIA); "BT Hudba" }
        is TessaAction.SourceYouTube -> { selectAudioSource(AudioSourceType.YOUTUBE); requestPage(PAGE_MEDIA); "YouTube Video" }
        is TessaAction.EqBass -> { applyEqPreset(EqPreset.BASS_BOOST); "DSP: Basy+" }
        is TessaAction.EqRock -> { applyEqPreset(EqPreset.ROCK); "DSP: Rock" }
        is TessaAction.EqPop -> { applyEqPreset(EqPreset.POP); "DSP: Pop" }
        is TessaAction.EqNormal -> { applyEqPreset(EqPreset.NORMAL); "DSP: Normální" }
        is TessaAction.VolUp -> { adjustVolume(15); "Hlasitost +15%" }
        is TessaAction.VolDown -> { adjustVolume(-15); "Hlasitost -15%" }
        is TessaAction.VolMute -> { toggleMute(); "Ztlumení" }
        is TessaAction.CarKnight360 -> { setCenterStageMode(CenterStageMode.KNIGHT_RIDER_360); "360° Knight Rider" }
        is TessaAction.CarGpsRadar -> { setCenterStageMode(CenterStageMode.GPS_DRIVE_RADAR); "GPS Jízda" }
        is TessaAction.ModeDay -> { setDayNight(DayNightMode.DAY); "Denní režim" }
        is TessaAction.ModeNight -> { setDayNight(DayNightMode.NIGHT); "Noční režim" }
        is TessaAction.MediaPlayPause -> { togglePlayPause(); "Přehrát / Pauza" }
        is TessaAction.MediaNext -> { nextMedia(); "Další" }
        is TessaAction.MediaPrev -> { previousMedia(); "Předchozí" }
        is TessaAction.None -> null
    }

    private fun currentClockState(gpsTimeMs: Long? = null): ClockState {
        val now = if (gpsTimeMs != null && gpsTimeMs > 1_000_000_000_000L) Date(gpsTimeMs) else Date()
        val timeFmt = SimpleDateFormat("HH:mm", Locale.forLanguageTag("cs-CZ"))
        val dateFmt = SimpleDateFormat("EEEE · d. M.", Locale.forLanguageTag("cs-CZ"))
        val cal = Calendar.getInstance().apply { time = now }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val rawDate = dateFmt.format(now)
        return ClockState(
            timeText = timeFmt.format(now),
            dateText = rawDate.replaceFirstChar { it.uppercase() },
            isNightHour = hour >= 19 || hour < 7
        )
    }

    override fun onCleared() {
        super.onCleared()
        gpsManager.stop()
        obdManager.release()
        localAudioPlayer.release()
        audioManager.release()
        systemBridge.release()
        voiceEngine.release()
        voiceRecorder.release()
    }
}
