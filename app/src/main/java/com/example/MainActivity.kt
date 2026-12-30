package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.DayNightMode
import com.example.ui.components.HudBackground
import com.example.ui.components.OctaviaSplashScreen
import com.example.ui.components.PodofoBridgeDialog
import com.example.ui.components.PodofoBridgePill
import com.example.ui.components.TopRadioBar
import com.example.ui.screens.AppsSettingsScreen
import com.example.ui.screens.FeaturesScreen
import com.example.ui.screens.HomeLauncherScreen
import com.example.ui.screens.MediaRadioScreen
import com.example.ui.screens.NavMapScreen
import com.example.ui.screens.ObdDiagnosticsScreen
import com.example.ui.screens.TessaOverlayDialog
import com.example.ui.screens.VehicleInfo360Screen
import com.example.ui.theme.LocalHudPalette
import com.example.ui.theme.OctaHudTheme
import com.example.viewmodel.LauncherViewModel
import com.example.viewmodel.PAGE_CAR_INFO
import com.example.viewmodel.PAGE_FEATURES
import com.example.viewmodel.PAGE_HOME
import com.example.viewmodel.PAGE_MEDIA
import com.example.viewmodel.PAGE_NAV
import com.example.viewmodel.PAGE_OBD
import com.example.viewmodel.PAGE_SETTINGS
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Step 1: Initialize Firebase App Check with launch intent BEFORE Compose UI or ViewModels.
        configureAppCheck(this, intent)

        // Keep Podofo head-unit screen awake while driving
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        enableEdgeToEdge()
        enterImmersiveCarMode()

        setContent {
            OctaHudApp()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            enterImmersiveCarMode()
        }
    }

    /** Full-screen sticky immersive mode tailored for Podofo 1024×600 car radio displays. */
    private fun enterImmersiveCarMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}

@Composable
private fun OctaHudApp(
    viewModel: LauncherViewModel = viewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val mediaState by viewModel.mediaState.collectAsStateWithLifecycle()
    val podofoBridgeState by viewModel.podofoBridgeState.collectAsStateWithLifecycle()
    var showBridgeDialog by remember { mutableStateOf(false) }
    val localQueue by viewModel.localQueue.collectAsStateWithLifecycle()
    val localCurrentIndex by viewModel.localCurrentIndex.collectAsStateWithLifecycle()
    val localLibrarySource by viewModel.localLibrarySource.collectAsStateWithLifecycle()
    val localRepeatEnabled by viewModel.localRepeatEnabled.collectAsStateWithLifecycle()
    val localShuffleEnabled by viewModel.localShuffleEnabled.collectAsStateWithLifecycle()
    val localPositionMs by viewModel.localPositionMs.collectAsStateWithLifecycle()
    val localDurationMs by viewModel.localDurationMs.collectAsStateWithLifecycle()
    val navQuery by viewModel.navQuery.collectAsStateWithLifecycle()
    var showSplash by remember { mutableStateOf(true) }
    val czechMapData by viewModel.czechMapData.collectAsStateWithLifecycle()
    val mapDownloadStatus by viewModel.mapDownloadStatus.collectAsStateWithLifecycle()
    val activeRoute by viewModel.activeRoute.collectAsStateWithLifecycle()
    val voiceNavState by viewModel.voiceNavState.collectAsStateWithLifecycle()
    val mapSearchResults by viewModel.mapSearchResults.collectAsStateWithLifecycle()
    val savedNavPins by viewModel.savedNavPins.collectAsStateWithLifecycle()
    val obdFaultHistory by viewModel.obdFaultHistory.collectAsStateWithLifecycle()
    val tripHistory by viewModel.tripHistory.collectAsStateWithLifecycle()
    val serviceBookEntries by viewModel.serviceBookEntries.collectAsStateWithLifecycle()
    val weather by viewModel.weather.collectAsStateWithLifecycle()
    val speedLimitZone by viewModel.speedLimitZone.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.saveCurrentTripIfMeaningful()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    val isRecordingProfile by viewModel.isRecordingProfile.collectAsStateWithLifecycle()
    val isPlayingProfile by viewModel.isPlayingProfile.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val clock by viewModel.clock.collectAsStateWithLifecycle()
    val pairedDevices by viewModel.pairedBtDevices.collectAsStateWithLifecycle()
    val discoveredDevices by viewModel.discoveredObdDevices.collectAsStateWithLifecycle()
    val isScanningObd by viewModel.isScanningObd.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val availableVoices by viewModel.availableVoices.collectAsStateWithLifecycle()
    val activeVoiceStatus by viewModel.activeVoiceStatus.collectAsStateWithLifecycle()
    val tessaState by viewModel.tessaState.collectAsStateWithLifecycle()
    val chatHistory by viewModel.chatHistory.collectAsStateWithLifecycle()
    val showTessaOverlay by viewModel.showTessaOverlay.collectAsStateWithLifecycle()
    val voiceAmplitude by viewModel.voiceAmplitude.collectAsStateWithLifecycle()
    val isVoiceSpeaking by viewModel.isVoiceSpeaking.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val isDark = when (settings.dayNightMode) {
        DayNightMode.NIGHT -> true
        DayNightMode.DAY -> false
        DayNightMode.AUTO -> clock.isNightHour
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.onPermissionsUpdated()
    }

    // Zero-permission document pickers for local disk/USB/SD audio playback (Google Play policy compliant)
    val localAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.loadLocalAudio(uris)
        }
    }

    val localFolderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            viewModel.loadLocalFolder(treeUri, localLibrarySource)
        }
    }

    LaunchedEffect(Unit) {
        val required = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.RECORD_AUDIO
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            required.add(Manifest.permission.BLUETOOTH_CONNECT)
            required.add(Manifest.permission.BLUETOOTH_SCAN)
        }
        permissionsLauncher.launch(required.toTypedArray())
    }

    OctaHudTheme(
        preset = settings.themePreset,
        isDark = isDark
    ) {
        val palette = LocalHudPalette.current
        val pagerState = rememberPagerState(initialPage = PAGE_HOME, pageCount = { 7 })
        val scope = rememberCoroutineScope()

        LaunchedEffect(Unit) {
            viewModel.navigateToPage.collect { page ->
                pagerState.animateScrollToPage(page)
            }
        }

        // Back returns from secondary pages to Home driving cockpit
        BackHandler(enabled = pagerState.currentPage != PAGE_HOME && !showTessaOverlay) {
            scope.launch { pagerState.animateScrollToPage(PAGE_HOME) }
        }

        HudBackground(
            speedKmh = telemetry.activeSpeedKmh,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Persistent Top Bar: OCTAVIA brand | Live Weather | GPS-synced Clock & Settings
                    TopRadioBar(
                        weather = weather,
                        gpsConnected = telemetry.gpsConnected,
                        clock = clock,
                        dayNightMode = settings.dayNightMode,
                        currentPage = pagerState.currentPage,
                        onHomeClick = {
                            scope.launch { pagerState.animateScrollToPage(PAGE_HOME) }
                        },
                        onDayNightClick = viewModel::cycleDayNight,
                        onSettingsClick = {
                            scope.launch { pagerState.animateScrollToPage(PAGE_SETTINGS) }
                        }
                    )

                    // Swipeable multi-window Podofo launcher pages
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("launcher_pager")
                    ) { page ->
                        when (page) {
                            PAGE_MEDIA -> MediaRadioScreen(
                                mediaState = mediaState,
                                hardwareInfo = viewModel.hardwareSummary,
                                localQueue = localQueue,
                                localCurrentIndex = localCurrentIndex,
                                localLibrarySource = localLibrarySource,
                                localRepeatEnabled = localRepeatEnabled,
                                localShuffleEnabled = localShuffleEnabled,
                                localPositionMs = localPositionMs,
                                localDurationMs = localDurationMs,
                                onSelectSource = viewModel::selectAudioSource,
                                onSelectLibrarySource = viewModel::setLocalLibrarySource,
                                onPickLocalAudio = {
                                    localAudioPicker.launch(arrayOf("audio/*"))
                                },
                                onPickLocalFolder = {
                                    localFolderPicker.launch(null)
                                },
                                onPlayLocalTrackAt = viewModel::playLocalTrackAt,
                                onRemoveLocalTrackAt = viewModel::removeLocalTrackAt,
                                onClearLocalQueue = viewModel::clearLocalQueue,
                                onToggleRepeat = viewModel::toggleLocalRepeat,
                                onToggleShuffle = viewModel::toggleLocalShuffle,
                                onSeekLocalAudio = viewModel::seekLocalAudio,
                                onSelectStation = viewModel::selectStation,
                                onTuneDelta = viewModel::tuneFrequency,
                                onPrev = viewModel::previousMedia,
                                onPlayPause = viewModel::togglePlayPause,
                                onNext = viewModel::nextMedia,
                                onApplyEqPreset = viewModel::applyEqPreset,
                                onSetEqBandLevel = viewModel::setEqBandLevel,
                                onApplySurroundPreset = viewModel::applySurroundPreset,
                                onAdjustSubDelay = viewModel::adjustSubDelay,
                                onSetSoundStage = viewModel::setSoundStage,
                                onFocusSpeaker = viewModel::focusSpeaker,
                                onResetSoundStage = viewModel::resetSoundStage,
                                onToggleLoudness = viewModel::setLoudness,
                                onResetAllDsp = viewModel::resetAllDsp,
                                onSetBassBoost = viewModel::setBassBoost,
                                onSetSubwooferConfig = viewModel::setSubwooferConfig,
                                onSetBassFilter = viewModel::setBassFilter,
                                onOpenSystemDsp = viewModel::openSystemAudioEffects,
                                onOpenPodofoApp = viewModel::openPodofoHardware
                            )

                            PAGE_HOME -> HomeLauncherScreen(
                                settings = settings,
                                mediaState = mediaState,
                                telemetry = telemetry,
                                speedLimitZone = speedLimitZone,
                                tessaState = tessaState,
                                voiceAmplitude = voiceAmplitude,
                                onOpenMedia = {
                                    scope.launch { pagerState.animateScrollToPage(PAGE_MEDIA) }
                                },
                                onOpenObd = {
                                    scope.launch { pagerState.animateScrollToPage(PAGE_OBD) }
                                },
                                onSelectCenterMode = viewModel::setCenterStageMode,
                                onCycleSpeedLimitZone = viewModel::cycleSpeedLimitZone,
                                onRadioWidgetClick = viewModel::handleRadioWidgetClick,
                                onCycleEqPreset = viewModel::cycleEqPreset,
                                onOpenTessa = viewModel::openTessaOverlay,
                                onVoiceTrigger = viewModel::triggerVoiceInput,
                                onToggleContinuousListen = viewModel::toggleContinuousListening,
                                onPrevMedia = viewModel::previousMedia,
                                onPlayPause = viewModel::togglePlayPause,
                                onNextMedia = viewModel::nextMedia
                            )

                            PAGE_NAV -> NavMapScreen(
                                telemetry = telemetry,
                                navigationMode = settings.navigationMode,
                                mapData = czechMapData,
                                downloadStatus = mapDownloadStatus,
                                activeRoute = activeRoute,
                                voiceNavState = voiceNavState,
                                searchResults = mapSearchResults,
                                savedPins = savedNavPins,
                                initialQuery = navQuery,
                                activeSpeedLimitKmh = speedLimitZone.limitKmh,
                                onSetNavigationMode = viewModel::setNavigationMode,
                                onSearchCzechPlace = viewModel::searchCzechPlace,
                                onSelectSearchResult = viewModel::selectMapSearchResult,
                                onSelectSavedPin = viewModel::selectSavedPin,
                                onSaveNavPin = viewModel::saveNavPin,
                                onDeleteNavPin = viewModel::deleteNavPin,
                                onClearSearchResults = viewModel::clearMapSearchResults,
                                onClearRoute = viewModel::clearMapRoute,
                                onToggleVoiceNavMute = viewModel::toggleVoiceNavMute,
                                onRepeatVoiceNav = viewModel::repeatVoiceNavInstruction,
                                onDownloadCzechMap = viewModel::downloadCzechMap,
                                onLaunchExternalMaps = viewModel::launchExternalGoogleMaps
                            )

                            PAGE_OBD -> ObdDiagnosticsScreen(
                                telemetry = telemetry,
                                settings = settings,
                                pairedDevices = pairedDevices,
                                discoveredDevices = discoveredDevices,
                                isScanning = isScanningObd,
                                onRefreshDevices = viewModel::refreshBluetoothDevices,
                                onStartScan = viewModel::startObdScan,
                                onStopScan = viewModel::stopObdScan,
                                onConnectObd = viewModel::connectObd,
                                onPairAndConnectObd = viewModel::pairAndConnectObd,
                                onDisconnectObd = viewModel::disconnectObd,
                                onReadFaults = viewModel::readObdFaultsNow,
                                onClearFaults = viewModel::clearObdFaults,
                                faultHistory = obdFaultHistory,
                                onClearFaultHistory = viewModel::clearFaultHistory,
                                onToggleDemoPreview = viewModel::toggleDemoObdPreview,
                                onResetTrip = viewModel::resetTrip,
                                onOpenBluetoothSettings = viewModel::openBluetoothSettings
                            )

                            PAGE_CAR_INFO -> VehicleInfo360Screen(
                                telemetry = telemetry,
                                settings = settings,
                                tripHistory = tripHistory,
                                serviceBookEntries = serviceBookEntries,
                                onSavePartNote = viewModel::saveVehiclePartNote,
                                onAddServiceBookEntry = viewModel::addServiceBookEntry,
                                onDeleteServiceBookEntry = viewModel::deleteServiceBookEntry,
                                onClearTripHistory = viewModel::clearTripHistory
                            )

                            PAGE_FEATURES -> FeaturesScreen(
                                settings = settings,
                                headUnitHardwareInfo = viewModel.headUnitHardwareInfo,
                                onToggleFeature = viewModel::setFeatureToggle
                            )

                            PAGE_SETTINGS -> AppsSettingsScreen(
                                settings = settings,
                                installedApps = installedApps,
                                availableVoices = availableVoices,
                                isRecordingProfile = isRecordingProfile,
                                isPlayingProfile = isPlayingProfile,
                                hardwareInfo = viewModel.hardwareSummary,
                                headUnitHardwareInfo = viewModel.headUnitHardwareInfo,
                                activeVoiceStatus = activeVoiceStatus,
                                mapDownloadStatus = mapDownloadStatus,
                                onLaunchApp = viewModel::launchApp,
                                onRefreshApps = viewModel::refreshInstalledApps,
                                onSetTheme = viewModel::setTheme,
                                onSetDayNight = viewModel::setDayNight,
                                onSetCenterMode = viewModel::setCenterStageMode,
                                onSetIconShape = viewModel::setIconShape,
                                onSetNavigationMode = viewModel::setNavigationMode,
                                onDownloadCzechMap = viewModel::downloadCzechMap,
                                onToggleRadioWidget = viewModel::toggleRadioWidget,
                                onToggleFeature = viewModel::setFeatureToggle,
                                onSetUseNeuralAiVoice = viewModel::setUseNeuralAiVoice,
                                onSetTessaAiVoice = viewModel::setTessaAiVoice,
                                onSetVoice = viewModel::setVoiceSettings,
                                onToggleRecordProfile = viewModel::toggleRecordVoiceProfile,
                                onSaveVoicePhrase = viewModel::saveVoiceProfilePhrase,
                                onPlayVoiceProfile = viewModel::playVoiceProfileSample,
                                onDeleteVoiceProfile = viewModel::deleteVoiceProfile,
                                onSetWakeWord = viewModel::setWakeWord,
                                onSetContinuousListen = viewModel::setContinuousListening,
                                onSetProactiveAlerts = viewModel::setProactiveAlertsEnabled,
                                onSetAutoStart = viewModel::setAutoStart,
                                onSetMinimalist = viewModel::setMinimalistMode,
                                onSaveVehicleInfo = viewModel::saveVehicleInfo,
                                onSaveCustomRadioPackages = viewModel::saveCustomRadioPackages,
                                onOpenHomeSettings = viewModel::openHomeSettings
                            )
                        }
                    }

                    // Bottom gesture page pills + live Podofo system bridge pill visible on all 7 tabs
                    val labels = listOf(
                        PAGE_MEDIA to "HUDBA",
                        PAGE_HOME to "HUD",
                        PAGE_NAV to "NAVIGACE",
                        PAGE_OBD to "OBD2",
                        PAGE_CAR_INFO to "INFO 360°",
                        PAGE_FEATURES to "VLASTNOSTI",
                        PAGE_SETTINGS to "NASTAVENÍ"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        labels.forEach { (idx, label) ->
                            val selected = pagerState.currentPage == idx
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { scope.launch { pagerState.animateScrollToPage(idx) } }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .testTag("pager_tab_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = if (selected) 15.dp else 5.dp, height = 4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(if (selected) palette.accent else palette.textMuted.copy(alpha = 0.45f))
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        color = if (selected) palette.accent else palette.textMuted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                        PodofoBridgePill(
                            status = podofoBridgeState,
                            onClick = { showBridgeDialog = true }
                        )
                    }
                }

                // Transient notification toast banner
                AnimatedVisibility(
                    visible = statusBanner != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 56.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.bgGradientEnd,
                        border = BorderStroke(1.dp, palette.accent)
                    ) {
                        Text(
                            text = statusBanner.orEmpty(),
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showSplash,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            OctaviaSplashScreen(onFinished = { showSplash = false })
        }

        if (showTessaOverlay) {
            TessaOverlayDialog(
                state = tessaState,
                messages = chatHistory,
                voiceAmplitude = voiceAmplitude,
                isSpeaking = isVoiceSpeaking,
                onAsk = viewModel::askTessa,
                onVoiceTrigger = viewModel::triggerVoiceInput,
                onStopVoice = viewModel::stopTessaVoice,
                onClearChat = viewModel::clearTessaChat,
                onDismiss = viewModel::closeTessaOverlay
            )
        }
        if (showBridgeDialog) {
            val activeLabel = when (pagerState.currentPage) {
                PAGE_MEDIA -> "HUDBA"
                PAGE_HOME -> "HUD"
                PAGE_NAV -> "NAVIGACE"
                PAGE_OBD -> "OBD2"
                PAGE_CAR_INFO -> "INFO 360°"
                PAGE_FEATURES -> "VLASTNOSTI"
                else -> "NASTAVENÍ"
            }
            PodofoBridgeDialog(
                status = podofoBridgeState,
                activeTabLabel = activeLabel,
                onRefresh = viewModel::refreshPodofoBridge,
                onDismiss = { showBridgeDialog = false }
            )
        }
    }
}
