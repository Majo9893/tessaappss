package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DspSubTab
import com.example.data.EqPreset
import com.example.data.MediaState
import com.example.data.SpeakerZone
import com.example.data.SurroundPreset
import com.example.ui.theme.LocalHudPalette
import com.example.ui.theme.StatusConnected
import kotlin.math.hypot
import kotlin.math.roundToInt

private val DspCoral = Color(0xFFE85A3C)
private val DspCoralGlow = Color(0xFFFF7A59)

/**
 * Refined Škoda Octavia Mk1 DSP & EQ studio matching the user's Podofo radio photo:
 * - Eqvalizér | Zóna | Surround | Bass Boost | Filtr tabs (with coral active underline)
 * - Left preset list (Jazz, Pop, Vážná, Rock, Novinky, Městský, Techno + Basy+/Normal/User) with ▶ arrow
 * - Zóna tab: centered cabin diagram with draggable coral-red crosshair reticle, < > balance steppers,
 *   Hlasitý ON/OFF switch (LoudnessEnhancer), and Výchozí reset button
 */
@Composable
fun OctaviaDspStudio(
    mediaState: MediaState,
    hardwareInfo: String,
    onApplyEqPreset: (EqPreset) -> Unit,
    onSetEqBandLevel: (Int, Int) -> Unit,
    onApplySurroundPreset: (SurroundPreset) -> Unit,
    onAdjustSubDelay: (Float) -> Unit,
    onSetSoundStage: (Float, Float) -> Unit,
    onFocusSpeaker: (SpeakerZone) -> Unit,
    onResetSoundStage: () -> Unit,
    onToggleLoudness: (Boolean) -> Unit,
    onResetAllDsp: () -> Unit,
    onSetBassBoost: (Int?, Int?, Int?, Int?) -> Unit,
    onSetSubwooferConfig: (Int?, Int?) -> Unit,
    onSetBassFilter: (Int?, Int?) -> Unit,
    onOpenSystemDsp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    var activeTab by remember { mutableStateOf(DspSubTab.EQ) }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = palette.panelBg.copy(alpha = 0.84f),
        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.36f))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top DSP Header Bar with live HW/SW DSP status
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bgDeep.copy(alpha = 0.72f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "OCTAVIA MK1 · DSP & EQ",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 11.sp,
                            letterSpacing = 0.9.sp
                        ),
                        color = palette.accent,
                        maxLines = 1
                    )
                    Text(
                        text = "${mediaState.dspStatusLabel} · $hardwareInfo",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = if (mediaState.hardwareEqAttached) StatusConnected else palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = DspCoral.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, DspCoralGlow.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenSystemDsp)
                        .testTag("open_system_dsp_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Tune,
                            contentDescription = "DSP Rádia",
                            tint = DspCoralGlow,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (activeTab == DspSubTab.EQ) mediaState.eqPreset.labelCs else "HW DSP",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                    }
                }
            }

            // TOP 5-tab bar (Eqvalizér | Zóna | Surround | Bass Boost | Filtr)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bgDeep.copy(alpha = 0.88f))
                    .padding(horizontal = 4.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DspSubTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    val icon = when (tab) {
                        DspSubTab.EQ -> Icons.Default.Equalizer
                        DspSubTab.ZONE -> Icons.Default.MyLocation
                        DspSubTab.SURROUND -> Icons.Default.SurroundSound
                        DspSubTab.BASS_BOOST -> Icons.Default.GraphicEq
                        DspSubTab.BASS_FILTER -> Icons.Default.FilterAlt
                    }
                    val tint = when {
                        selected && tab == DspSubTab.ZONE -> DspCoralGlow
                        selected -> palette.accent
                        else -> palette.textMuted
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (selected) tint.copy(alpha = 0.16f) else Color.Transparent
                            )
                            .clickable { activeTab = tab }
                            .padding(vertical = 5.dp)
                            .testTag("dsp_tab_${tab.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = tab.labelCs,
                            tint = tint,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = tab.labelCs,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = tint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (selected) {
                            Spacer(Modifier.height(2.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.75f)
                                    .height(2.5.dp)
                                    .background(tint)
                            )
                        }
                    }
                }
            }

            // Active DSP tab content (full width reclaimed!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                when (activeTab) {
                    DspSubTab.EQ -> DspEqTab(
                        mediaState = mediaState,
                        onSetEqBandLevel = onSetEqBandLevel
                    )
                    DspSubTab.ZONE -> DspZonePodofoTab(
                        mediaState = mediaState,
                        onSetSoundStage = onSetSoundStage,
                        onFocusSpeaker = onFocusSpeaker,
                        onToggleLoudness = onToggleLoudness,
                        onResetAllDsp = onResetAllDsp,
                        onSetSubwooferConfig = onSetSubwooferConfig
                    )
                    DspSubTab.SURROUND -> DspSurroundInteractiveStage(
                        mediaState = mediaState,
                        onApplySurroundPreset = onApplySurroundPreset,
                        onSetSoundStage = onSetSoundStage,
                        onFocusSpeaker = onFocusSpeaker,
                        onAdjustSubDelay = onAdjustSubDelay,
                        onResetSoundStage = onResetSoundStage
                    )
                    DspSubTab.BASS_BOOST -> DspBassBoostTab(
                        mediaState = mediaState,
                        onSetBassBoost = onSetBassBoost
                    )
                    DspSubTab.BASS_FILTER -> DspBassFilterTab(
                        mediaState = mediaState,
                        onSetBassFilter = onSetBassFilter
                    )
                }
            }

            // BOTTOM EQ Preset Rail (Jazz, Pop, Vážná, Rock, Novinky, Městský, Techno, Basy+, Normal, User)
            EqPresetBottomBar(
                activePreset = mediaState.eqPreset,
                onApplyEqPreset = onApplyEqPreset
            )
        }
    }
}

@Composable
private fun EqPresetBottomBar(
    activePreset: EqPreset,
    onApplyEqPreset: (EqPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    val orderedPresets = listOf(
        EqPreset.JAZZ,
        EqPreset.POP,
        EqPreset.CLASSICAL,
        EqPreset.ROCK,
        EqPreset.NEWS,
        EqPreset.URBAN,
        EqPreset.TECHNO,
        EqPreset.BASS_BOOST,
        EqPreset.NORMAL,
        EqPreset.USER
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.bgDeep.copy(alpha = 0.90f))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        orderedPresets.forEach { preset ->
            val active = activePreset == preset
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (active) {
                            Brush.horizontalGradient(listOf(DspCoral, DspCoral.copy(alpha = 0.65f)))
                        } else {
                            Brush.horizontalGradient(
                                listOf(palette.panelBg.copy(alpha = 0.80f), palette.panelBg.copy(alpha = 0.62f))
                            )
                        }
                    )
                    .clickable { onApplyEqPreset(preset) }
                    .padding(horizontal = 10.dp)
                    .testTag("eq_preset_${preset.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (active) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                }
                Text(
                    text = preset.labelCs,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (active) Color.White else palette.textPrimary.copy(alpha = 0.88f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun DspEqTab(
    mediaState: MediaState,
    onSetEqBandLevel: (Int, Int) -> Unit
) {
    val palette = LocalHudPalette.current
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        HoloVerticalEqMatrix(
            bands = mediaState.eqBands,
            onSetBandLevel = onSetEqBandLevel,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Klepněte nebo táhněte po sloupcích · −12 až +12 dB",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = palette.textMuted,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

/**
 * Zóna tab modeled closely on the user's Podofo DPS EQ / Zóna photo (now full width!):
 * Left/Center: < [Octavia top-down with red/orange crosshair reticle] > balance steppers.
 * Right: Hlasitý ON/OFF pill switch (LoudnessEnhancer), Výchozí reset button, and Subwoofer sliders.
 */
@Composable
private fun DspZonePodofoTab(
    mediaState: MediaState,
    onSetSoundStage: (Float, Float) -> Unit,
    onFocusSpeaker: (SpeakerZone) -> Unit,
    onToggleLoudness: (Boolean) -> Unit,
    onResetAllDsp: () -> Unit,
    onSetSubwooferConfig: (Int?, Int?) -> Unit
) {
    val palette = LocalHudPalette.current
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Balance stepper < + Octavia Crosshair Stage + >
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onSetSoundStage((mediaState.balanceX - 0.15f).coerceIn(-1f, 1f), mediaState.faderY) },
                modifier = Modifier.size(48.dp).testTag("zone_bal_left")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Vyvážení vlevo",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }

            HoloOctaviaSoundField(
                balanceX = mediaState.balanceX,
                faderY = mediaState.faderY,
                useCoralReticle = true,
                onSetSoundStage = onSetSoundStage,
                onFocusSpeaker = onFocusSpeaker,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )

            IconButton(
                onClick = { onSetSoundStage((mediaState.balanceX + 0.15f).coerceIn(-1f, 1f), mediaState.faderY) },
                modifier = Modifier.size(48.dp).testTag("zone_bal_right")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Vyvážení vpravo",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
        }

        // Right control column: Hlasitý ON/OFF + Výchozí + Sub Gain/Freq
        Column(
            modifier = Modifier
                .width(120.dp)
                .fillMaxHeight()
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Hlasitý ON/OFF pill matching photo
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Hlasitý",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = if (mediaState.loudnessEnabled) DspCoral else palette.bgDeep.copy(alpha = 0.72f),
                    border = BorderStroke(
                        1.2.dp,
                        if (mediaState.loudnessEnabled) DspCoralGlow else palette.panelBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable { onToggleLoudness(!mediaState.loudnessEnabled) }
                        .testTag("dsp_loudness_toggle")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = if (mediaState.loudnessEnabled) Arrangement.SpaceBetween else Arrangement.SpaceBetween
                    ) {
                        if (mediaState.loudnessEnabled) {
                            Text(
                                text = "ON",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(start = 10.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.5f))
                            )
                            Text(
                                text = "OFF",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.textMuted,
                                modifier = Modifier.padding(end = 10.dp)
                            )
                        }
                    }
                }
            }

            // Compact Subwoofer Gain
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "SUB +${mediaState.subGainDb} dB",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = Color(0xFFC58AFF)
                )
                Slider(
                    value = mediaState.subGainDb.toFloat(),
                    onValueChange = { onSetSubwooferConfig(it.roundToInt(), null) },
                    valueRange = 0f..12f,
                    colors = SliderDefaults.colors(thumbColor = Color(0xFFC58AFF), activeTrackColor = Color(0xFFC58AFF))
                )
                Text(
                    "${mediaState.subFreqHz} Hz",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = palette.accent
                )
                Slider(
                    value = mediaState.subFreqHz.toFloat(),
                    onValueChange = { onSetSubwooferConfig(null, it.roundToInt()) },
                    valueRange = 40f..200f,
                    colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
                )
            }

            // Výchozí (Reset All DSP) button matching photo
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.White.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onResetAllDsp)
                    .testTag("dsp_reset_default_btn")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = "Výchozí", tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Výchozí",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun DspSurroundInteractiveStage(
    mediaState: MediaState,
    onApplySurroundPreset: (SurroundPreset) -> Unit,
    onSetSoundStage: (Float, Float) -> Unit,
    onFocusSpeaker: (SpeakerZone) -> Unit,
    onAdjustSubDelay: (Float) -> Unit,
    onResetSoundStage: () -> Unit
) {
    val palette = LocalHudPalette.current
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            val pills = listOf(
                SurroundPreset.FULL_CAR to "Celé auto",
                SurroundPreset.DRIVER to "Řidič",
                SurroundPreset.COPILOT to "Spolujezdec",
                SurroundPreset.PASSENGER_1 to "Vzadu",
                SurroundPreset.CUSTOM_OCTAVIA to "Octavia 1"
            )
            pills.forEach { (preset, label) ->
                val active = mediaState.surroundPreset == preset
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (active) palette.accent.copy(alpha = 0.25f)
                            else palette.bgDeep.copy(alpha = 0.55f)
                        )
                        .clickable { onApplySurroundPreset(preset) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = if (active) palette.accent else palette.textMuted,
                        maxLines = 1
                    )
                }
            }
        }

        HoloOctaviaSoundField(
            balanceX = mediaState.balanceX,
            faderY = mediaState.faderY,
            useCoralReticle = false,
            onSetSoundStage = onSetSoundStage,
            onFocusSpeaker = onFocusSpeaker,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        val subCm = (mediaState.delaySubMs * 34f).roundToInt()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = palette.bgDeep.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.4f)),
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onResetSoundStage)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Default.CenterFocusStrong, contentDescription = "Vycentrovat", tint = palette.accent, modifier = Modifier.size(16.dp))
                    Text("STŘED", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.bgDeep.copy(alpha = 0.70f))
                    .padding(horizontal = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onAdjustSubDelay(-0.1f) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("−", style = MaterialTheme.typography.titleMedium, color = palette.accent)
                }
                Text(
                    text = "SUB ${String.format("%.1f", mediaState.delaySubMs)} ms · $subCm cm",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = StatusConnected,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onAdjustSubDelay(0.1f) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("+", style = MaterialTheme.typography.titleMedium, color = palette.accent)
                }
            }
        }
    }
}

@Composable
private fun HoloOctaviaSoundField(
    balanceX: Float,
    faderY: Float,
    useCoralReticle: Boolean,
    onSetSoundStage: (Float, Float) -> Unit,
    onFocusSpeaker: (SpeakerZone) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    val reticleAccent = if (useCoralReticle) DspCoralGlow else palette.accent
    val waveAccent = if (useCoralReticle) DspCoral else Color(0xFFA970FF)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(palette.bgDeep.copy(alpha = 0.65f))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val bx = ((offset.x - size.width / 2f) / (size.width * 0.30f)).coerceIn(-1f, 1f)
                    val fy = -((offset.y - size.height / 2f) / (size.height * 0.34f)).coerceIn(-1f, 1f)
                    onSetSoundStage(bx, fy)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val bx = ((change.position.x - size.width / 2f) / (size.width * 0.30f)).coerceIn(-1f, 1f)
                    val fy = -((change.position.y - size.height / 2f) / (size.height * 0.34f)).coerceIn(-1f, 1f)
                    onSetSoundStage(bx, fy)
                }
            }
            .testTag("holo_sound_field"),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.octavia_dsp_topdown),
            contentDescription = "Octavia top-down zvukové pole",
            contentScale = ContentScale.Fit,
            alpha = 0.72f,
            modifier = Modifier
                .fillMaxHeight(0.94f)
                .padding(vertical = 4.dp)
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val fx = cx + balanceX * (w * 0.24f)
            val fy = cy - faderY * (h * 0.28f)

            // Crosshair targeting axes (matches user's Podofo Zóna photo)
            drawLine(reticleAccent.copy(alpha = 0.55f), Offset(fx, 4f), Offset(fx, h - 4f), 2f)
            drawLine(reticleAccent.copy(alpha = 0.55f), Offset(4f, fy), Offset(w - 4f, fy), 2f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        reticleAccent.copy(alpha = 0.52f),
                        waveAccent.copy(alpha = 0.25f),
                        Color.Transparent
                    ),
                    center = Offset(fx, fy),
                    radius = 56f
                ),
                radius = 56f,
                center = Offset(fx, fy)
            )
            drawCircle(waveAccent.copy(alpha = 0.85f), radius = 22f, center = Offset(fx, fy), style = Stroke(2.2f))
            drawCircle(reticleAccent, radius = 11f, center = Offset(fx, fy))
            drawCircle(Color.White.copy(alpha = 0.92f), radius = 4f, center = Offset(fx, fy))
        }

        // 4 interactive corner speaker badges
        SpeakerBoostChip(
            zone = SpeakerZone.FRONT_LEFT,
            pct = calcSpeakerPct(SpeakerZone.FRONT_LEFT, balanceX, faderY),
            accent = reticleAccent,
            onClick = { onFocusSpeaker(SpeakerZone.FRONT_LEFT) },
            modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
        )
        SpeakerBoostChip(
            zone = SpeakerZone.FRONT_RIGHT,
            pct = calcSpeakerPct(SpeakerZone.FRONT_RIGHT, balanceX, faderY),
            accent = reticleAccent,
            onClick = { onFocusSpeaker(SpeakerZone.FRONT_RIGHT) },
            modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
        )
        SpeakerBoostChip(
            zone = SpeakerZone.REAR_LEFT,
            pct = calcSpeakerPct(SpeakerZone.REAR_LEFT, balanceX, faderY),
            accent = reticleAccent,
            onClick = { onFocusSpeaker(SpeakerZone.REAR_LEFT) },
            modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
        )
        SpeakerBoostChip(
            zone = SpeakerZone.REAR_RIGHT,
            pct = calcSpeakerPct(SpeakerZone.REAR_RIGHT, balanceX, faderY),
            accent = reticleAccent,
            onClick = { onFocusSpeaker(SpeakerZone.REAR_RIGHT) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
        )
    }
}

@Composable
private fun SpeakerBoostChip(
    zone: SpeakerZone,
    pct: Int,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    val strong = pct >= 68
    val tint = if (strong) accent else palette.textMuted.copy(alpha = 0.85f)

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = palette.bgDeep.copy(alpha = 0.84f),
        border = BorderStroke(if (strong) 1.3.dp else 0.8.dp, tint),
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = zone.labelCs, tint = tint, modifier = Modifier.size(12.dp))
            Text("${zone.shortLabel} $pct%", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = tint)
        }
    }
}

@Composable
private fun DspBassBoostTab(
    mediaState: MediaState,
    onSetBassBoost: (Int?, Int?, Int?, Int?) -> Unit
) {
    val palette = LocalHudPalette.current
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("PŘEDNÍ BASS BOOST", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.accent)
            Text("+${mediaState.bassBoostFrontDb} dB · ${mediaState.bassBoostFrontHz} Hz", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
            Slider(
                value = mediaState.bassBoostFrontDb.toFloat(),
                onValueChange = { onSetBassBoost(it.roundToInt(), null, null, null) },
                valueRange = 0f..12f,
                colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(60, 80, 100, 125).forEach { hz ->
                    val sel = mediaState.bassBoostFrontHz == hz
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (sel) palette.accent.copy(alpha = 0.25f) else palette.bgDeep.copy(alpha = 0.5f))
                            .clickable { onSetBassBoost(null, null, hz, null) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text("${hz}Hz", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = if (sel) palette.accent else palette.textMuted)
                    }
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("ZADNÍ / SUB BOOST", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color(0xFFA970FF))
            Text("+${mediaState.bassBoostRearDb} dB · ${mediaState.bassBoostRearHz} Hz", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
            Slider(
                value = mediaState.bassBoostRearDb.toFloat(),
                onValueChange = { onSetBassBoost(null, it.roundToInt(), null, null) },
                valueRange = 0f..12f,
                colors = SliderDefaults.colors(thumbColor = Color(0xFFA970FF), activeTrackColor = Color(0xFFA970FF))
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(80, 100, 125, 160).forEach { hz ->
                    val sel = mediaState.bassBoostRearHz == hz
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (sel) Color(0xFFA970FF).copy(alpha = 0.25f) else palette.bgDeep.copy(alpha = 0.5f))
                            .clickable { onSetBassBoost(null, null, null, hz) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text("${hz}Hz", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = if (sel) Color(0xFFA970FF) else palette.textMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun DspBassFilterTab(
    mediaState: MediaState,
    onSetBassFilter: (Int?, Int?) -> Unit
) {
    val palette = LocalHudPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Column {
            Text(
                text = "FRONT HPF FILTR: ${mediaState.hpfFrontHz} Hz",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.accent
            )
            Slider(
                value = mediaState.hpfFrontHz.toFloat(),
                onValueChange = { onSetBassFilter(it.roundToInt(), null) },
                valueRange = 0f..250f,
                colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("0", "40", "80", "120", "160", "200", "250 Hz").forEach {
                    Text(it, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = palette.textMuted)
                }
            }
        }
        Column {
            Text(
                text = "REAR HPF FILTR: ${mediaState.hpfRearHz} Hz",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFFA970FF)
            )
            Slider(
                value = mediaState.hpfRearHz.toFloat(),
                onValueChange = { onSetBassFilter(null, it.roundToInt()) },
                valueRange = 0f..250f,
                colors = SliderDefaults.colors(thumbColor = Color(0xFFA970FF), activeTrackColor = Color(0xFFA970FF))
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("0", "40", "80", "120", "160", "200", "250 Hz").forEach {
                    Text(it, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = palette.textMuted)
                }
            }
        }
    }
}

private fun calcSpeakerPct(zone: SpeakerZone, balanceX: Float, faderY: Float): Int {
    val dist = hypot((zone.targetX - balanceX).toDouble(), (zone.targetY - faderY).toDouble()).toFloat()
    val norm = (1f - dist / 2.2f).coerceIn(0.15f, 1f)
    return (norm * 100f).roundToInt()
}
