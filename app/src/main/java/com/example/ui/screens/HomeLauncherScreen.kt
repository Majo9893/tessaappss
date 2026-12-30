package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Usb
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AudioSourceType
import com.example.data.CenterStageMode
import com.example.data.IconShapePreset
import com.example.data.LauncherSettings
import com.example.data.MediaState
import com.example.data.RadioWidgetType
import com.example.data.SpeedLimitZone
import com.example.data.TelemetryState
import com.example.data.TessaUiState
import com.example.ui.components.ColorDspVisualizer
import com.example.ui.components.CustomHudIconContainer
import com.example.ui.components.OctaviaHeroStage
import com.example.ui.components.RadioBottomWidgetsRow
import com.example.ui.components.TessaOrb
import com.example.ui.components.iconShapeFor
import com.example.ui.theme.LocalHudPalette
import com.example.ui.theme.StatusConnected

@Composable
fun HomeLauncherScreen(
    settings: LauncherSettings,
    mediaState: MediaState,
    telemetry: TelemetryState,
    speedLimitZone: SpeedLimitZone,
    tessaState: TessaUiState,
    voiceAmplitude: Float,
    onOpenMedia: () -> Unit,
    onOpenObd: () -> Unit,
    onSelectCenterMode: (CenterStageMode) -> Unit,
    onCycleSpeedLimitZone: () -> Unit,
    onRadioWidgetClick: (RadioWidgetType) -> Unit,
    onCycleEqPreset: () -> Unit,
    onOpenTessa: () -> Unit,
    onVoiceTrigger: () -> Unit,
    onToggleContinuousListen: () -> Unit,
    onPrevMedia: () -> Unit,
    onPlayPause: () -> Unit,
    onNextMedia: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current

    Column(modifier = modifier.fillMaxSize()) {
        // Pure 3-column automotive head-unit cockpit for Podofo Android radio (1024×600 landscape)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 14.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // LEFT ZONE: Multi-source Podofo Music + Color DSP Hologram Equalizer (controlled by Vlastnosti -> Medias)
            if (settings.featMediasEnabled) {
                MusicDspSideCard(
                    iconShape = settings.iconShape,
                    mediaState = mediaState,
                    onOpenMedia = onOpenMedia,
                    onCycleEqPreset = onCycleEqPreset,
                    onPrev = onPrevMedia,
                    onPlayPause = onPlayPause,
                    onNext = onNextMedia,
                    modifier = Modifier
                        .weight(0.25f)
                        .fillMaxHeight()
                )
            }

            // CENTER ZONE: 360° Knight Rider Hologram / City-Cruise GPS Boulevard
            Box(
                modifier = Modifier
                    .weight(if (settings.featMediasEnabled) 0.50f else 0.72f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(18.dp))
                    .testTag("home_car_stage")
            ) {
                OctaviaHeroStage(
                    speedKmh = telemetry.activeSpeedKmh,
                    tripDistanceKm = telemetry.tripDistanceKm,
                    bearingDegrees = telemetry.bearingDegrees,
                    compassDirectionCs = telemetry.compassDirectionCs,
                    gpsTrack = telemetry.gpsTrack,
                    stageMode = settings.centerStageMode,
                    speedLimitZone = speedLimitZone,
                    isDemoPreview = telemetry.isDemoPreview,
                    gpsConnected = telemetry.gpsConnected,
                    speedEffectEnabled = settings.featSpeedEffectEnabled,
                    speedTextEnabled = settings.featSpeedTextEnabled,
                    adasEnabled = settings.featAdasEnabled,
                    tpmsEnabled = settings.featTpmsEnabled,
                    onSelectMode = onSelectCenterMode,
                    onCycleSpeedLimitZone = onCycleSpeedLimitZone,
                    onTapCar = onOpenObd
                )
            }

            // RIGHT ZONE: Always-Listening AI Assistant Tessa
            TessaSideCard(
                iconShape = settings.iconShape,
                tessaState = tessaState,
                amplitude = voiceAmplitude,
                continuousListenEnabled = settings.continuousListenEnabled,
                onOpenTessa = onOpenTessa,
                onVoiceTrigger = onVoiceTrigger,
                onToggleContinuous = onToggleContinuousListen,
                modifier = Modifier
                    .weight(0.25f)
                    .fillMaxHeight()
            )
        }

        // BOTTOM ZONE: Podofo Radio-tailored widgets (NO engine RPM/coolant/battery/fuel clutter on Home!)
        if (!settings.minimalistDrivingMode) {
            RadioBottomWidgetsRow(
                widgets = settings.activeRadioWidgets,
                mediaState = mediaState,
                iconShape = settings.iconShape,
                onWidgetClick = onRadioWidgetClick
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "PODOFO MINIMALISTICKÝ REŽIM · POSUŇTE DOLEVA / DOPRAVA",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted
                )
            }
        }
    }
}

@Composable
private fun MusicDspSideCard(
    iconShape: IconShapePreset,
    mediaState: MediaState,
    onOpenMedia: () -> Unit,
    onCycleEqPreset: () -> Unit,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    val sourceIcon = when (mediaState.source) {
        AudioSourceType.FM_RADIO -> Icons.Default.MusicNote
        AudioSourceType.USB_MP3 -> Icons.Default.Usb
        AudioSourceType.BLUETOOTH -> Icons.Default.BluetoothAudio
        AudioSourceType.YOUTUBE -> Icons.Default.PlayCircle
    }

    CustomHudIconContainer(
        shapePreset = iconShape,
        modifier = modifier
            .clip(iconShapeFor(iconShape))
            .clickable(onClick = onOpenMedia)
            .testTag("home_music_hub")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Pure minimalist holo media header (no cluttered icon box)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "HUDBA · ${mediaState.source.labelCs.uppercase()}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = palette.accent
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = mediaState.title,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                if (mediaState.source == AudioSourceType.FM_RADIO) {
                    Text(
                        text = "${String.format("%.1f", mediaState.customFrequency)} MHz",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
            }

            // Multi-color Holographic DSP Spectrum Equalizer Visualizer
            ColorDspVisualizer(
                isPlaying = mediaState.isPlaying,
                bandLevelsDb = mediaState.eqBands.map { it.levelDb },
                height = 66.dp,
                barCount = 16,
                modifier = Modifier.padding(horizontal = 2.dp)
            )

            // Playback controls
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onPrev, modifier = Modifier.testTag("home_media_prev")) {
                    Icon(
                        Icons.Default.SkipPrevious,
                        contentDescription = stringResource(R.string.cd_prev_track),
                        tint = palette.textPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = palette.accent,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onPlayPause)
                        .testTag("home_media_play")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (mediaState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_pause),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                IconButton(onClick = onNext, modifier = Modifier.testTag("home_media_next")) {
                    Icon(
                        Icons.Default.SkipNext,
                        contentDescription = stringResource(R.string.cd_next_track),
                        tint = palette.textPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // 1-tap DSP Equalizer Preset Control Pill
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF9C4DFF).copy(alpha = 0.16f),
                border = BorderStroke(1.dp, Color(0xFFB56CFF).copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onCycleEqPreset)
                    .testTag("home_dsp_eq_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.GraphicEq,
                        contentDescription = "DSP Ekvalizér",
                        tint = Color(0xFFC58AFF),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "EQ: ${mediaState.eqPreset.labelCs}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun TessaSideCard(
    iconShape: IconShapePreset,
    tessaState: TessaUiState,
    amplitude: Float,
    continuousListenEnabled: Boolean,
    onOpenTessa: () -> Unit,
    onVoiceTrigger: () -> Unit,
    onToggleContinuous: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    val statusText = when (tessaState) {
        is TessaUiState.Listening -> "Naslouchám příkazu..."
        is TessaUiState.Thinking -> "Zpracovávám..."
        is TessaUiState.Streaming -> "Odpovídám..."
        is TessaUiState.Speaking -> "Mluvím..."
        is TessaUiState.Error -> "Chyba mikrofonu"
        is TessaUiState.Idle -> if (continuousListenEnabled) "Stálý poslech ZAPNUT" else "Klepněte pro hlas"
    }

    CustomHudIconContainer(
        shapePreset = iconShape,
        modifier = modifier
            .clip(iconShapeFor(iconShape))
            .clickable(onClick = onOpenTessa)
            .testTag("home_tessa_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "AI ASISTENTKA",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
                    color = palette.textMuted
                )
                Text(
                    text = "TESSA",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (continuousListenEnabled) StatusConnected else palette.accent
                )
            }

            // Glowing acoustic voice orb (tap to talk immediately)
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onVoiceTrigger)
                    .testTag("home_tessa_orb"),
                contentAlignment = Alignment.Center
            ) {
                TessaOrb(
                    state = tessaState,
                    amplitude = amplitude,
                    size = 98.dp
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (continuousListenEnabled || tessaState is TessaUiState.Listening)
                        StatusConnected else palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(5.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Always-listen hands-free toggle
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (continuousListenEnabled) StatusConnected.copy(alpha = 0.24f)
                        else palette.bgDeep.copy(alpha = 0.55f),
                        border = BorderStroke(
                            1.dp,
                            if (continuousListenEnabled) StatusConnected else palette.panelBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onToggleContinuous)
                            .testTag("home_tessa_always_listen")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Hearing,
                                contentDescription = "Stálý poslech",
                                tint = if (continuousListenEnabled) StatusConnected else palette.textMuted,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (continuousListenEnabled) "POSLOUCHÁ" else "AUTO",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (continuousListenEnabled) StatusConnected else palette.textPrimary,
                                maxLines = 1
                            )
                        }
                    }
                    // One-shot Mic button
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.accent.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .weight(0.85f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onVoiceTrigger)
                            .testTag("home_tessa_mic_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Mic,
                                contentDescription = stringResource(R.string.cd_mic_trigger),
                                tint = palette.accent,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "MLUVIT",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
