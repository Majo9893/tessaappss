package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.AudioLibrarySource
import com.example.data.AudioSourceType
import com.example.data.DEFAULT_RADIO_STATIONS
import com.example.data.EqPreset
import com.example.data.LocalAudioTrack
import com.example.data.MediaState
import com.example.data.SpeakerZone
import com.example.data.SurroundPreset
import com.example.ui.components.ColorDspVisualizer
import com.example.ui.components.OctaviaDspStudio
import com.example.ui.theme.LocalHudPalette

private val CoralRedPlay = Color(0xFFE85D4A)
private val ActiveTrackBlue = Color(0xFF1F6DA8)
private val SourceAmber = Color(0xFFF5B727)

/**
 * Splitscreen Hudba & Rádio:
 * - LEFT: Multi-source Podofo player:
 *     - USB_MP3 shows the Podofo radio library player (Playlist/Disk/USB/SD rail, scrollable queue
 *       with active mini EQ bars, large title, coral-red Play/Pause button, Repeat, SeekBar, EQ button)
 *     - FM_RADIO shows tuner controls, BLUETOOTH shows A2DP status, YOUTUBE embeds live YouTube video
 * - RIGHT: Octavia Mk1 DSP & EQ studio (collapsible via EQ toggle for full-screen library mode)
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MediaRadioScreen(
    mediaState: MediaState,
    hardwareInfo: String,
    localQueue: List<LocalAudioTrack>,
    localCurrentIndex: Int,
    localLibrarySource: AudioLibrarySource,
    localRepeatEnabled: Boolean,
    localShuffleEnabled: Boolean,
    localPositionMs: Long,
    localDurationMs: Long,
    onSelectSource: (AudioSourceType) -> Unit,
    onSelectLibrarySource: (AudioLibrarySource) -> Unit,
    onPickLocalAudio: () -> Unit,
    onPickLocalFolder: () -> Unit,
    onPlayLocalTrackAt: (Int) -> Unit,
    onRemoveLocalTrackAt: (Int) -> Unit,
    onClearLocalQueue: () -> Unit,
    onToggleRepeat: () -> Unit,
    onToggleShuffle: () -> Unit,
    onSeekLocalAudio: (Long) -> Unit,
    onSelectStation: (Int) -> Unit,
    onTuneDelta: (Float) -> Unit,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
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
    onOpenPodofoApp: (AudioSourceType) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    val isYouTube = mediaState.source == AudioSourceType.YOUTUBE
    val isLibrary = mediaState.source == AudioSourceType.USB_MP3
    var fullPlayerExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val leftWeight = when {
            fullPlayerExpanded -> 1f
            isLibrary -> 0.49f
            isYouTube -> 0.46f
            else -> 0.34f
        }

        // LEFT SPLIT: Multi-source Podofo Player
        Surface(
            modifier = Modifier
                .weight(leftWeight)
                .fillMaxHeight(),
            shape = RoundedCornerShape(16.dp),
            color = palette.panelBg.copy(alpha = 0.84f),
            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.36f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 4 Sleek Podofo Audio Software Icons (compact visual height with >= 48dp touch target)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val sources = listOf(
                        Triple(AudioSourceType.FM_RADIO, Icons.Default.Radio, palette.accent),
                        Triple(AudioSourceType.USB_MP3, Icons.Default.Usb, Color(0xFF4CF0D0)),
                        Triple(AudioSourceType.BLUETOOTH, Icons.Default.BluetoothAudio, Color(0xFF4F9CFF)),
                        Triple(AudioSourceType.YOUTUBE, Icons.Default.PlayCircle, Color(0xFFFF4D6D))
                    )
                    sources.forEach { (src, icon, tint) ->
                        val selected = mediaState.source == src
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clickable { onSelectSource(src) }
                                .testTag("split_src_${src.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) tint.copy(alpha = 0.24f) else palette.bgDeep.copy(alpha = 0.58f),
                                border = BorderStroke(
                                    if (selected) 1.2.dp else 0.7.dp,
                                    if (selected) tint else palette.panelBorder.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = src.labelCs,
                                        tint = if (selected) tint else palette.textPrimary.copy(alpha = 0.80f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Permanent Library Bar (Playlist | Disk | USB | SD karta)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF0E1826).copy(alpha = 0.88f))
                        .padding(horizontal = 3.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val libItems = listOf(
                        Triple(AudioLibrarySource.PLAYLIST, Icons.AutoMirrored.Filled.FormatListBulleted, "Playlist"),
                        Triple(AudioLibrarySource.DISK, Icons.Default.Album, "Disk"),
                        Triple(AudioLibrarySource.USB, Icons.Default.Usb, "USB"),
                        Triple(AudioLibrarySource.SD_CARD, Icons.Default.SdCard, "SD")
                    )
                    libItems.forEach { (libSrc, icon, shortLabel) ->
                        val active = mediaState.source == AudioSourceType.USB_MP3 && localLibrarySource == libSrc
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) SourceAmber.copy(alpha = 0.22f) else Color.Transparent)
                                .clickable {
                                    onSelectLibrarySource(libSrc)
                                    if (mediaState.source != AudioSourceType.USB_MP3) {
                                        onSelectSource(AudioSourceType.USB_MP3)
                                    }
                                }
                                .padding(vertical = 4.dp)
                                .testTag("perm_lib_${libSrc.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = libSrc.labelCs,
                                    tint = if (active) SourceAmber else palette.textMuted,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = shortLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) SourceAmber else palette.textMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                when {
                    isLibrary -> PodofoLibraryPlayer(
                        mediaState = mediaState,
                        queue = localQueue,
                        currentIndex = localCurrentIndex,
                        activeSource = localLibrarySource,
                        repeatEnabled = localRepeatEnabled,
                        shuffleEnabled = localShuffleEnabled,
                        positionMs = localPositionMs,
                        durationMs = localDurationMs,
                        fullExpanded = fullPlayerExpanded,
                        onSelectLibrarySource = onSelectLibrarySource,
                        onPickFiles = onPickLocalAudio,
                        onPickFolder = onPickLocalFolder,
                        onPlayTrackAt = onPlayLocalTrackAt,
                        onRemoveTrackAt = onRemoveLocalTrackAt,
                        onClearQueue = onClearLocalQueue,
                        onPrev = onPrev,
                        onPlayPause = onPlayPause,
                        onNext = onNext,
                        onToggleRepeat = onToggleRepeat,
                        onToggleShuffle = onToggleShuffle,
                        onSeek = onSeekLocalAudio,
                        onToggleExpand = { fullPlayerExpanded = !fullPlayerExpanded },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )

                    isYouTube -> AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.mediaPlaybackRequiresUserGesture = false
                                webViewClient = WebViewClient()
                                webChromeClient = WebChromeClient()
                                loadUrl("https://m.youtube.com")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                    )

                    else -> StandardRadioOrBtPane(
                        mediaState = mediaState,
                        fullExpanded = fullPlayerExpanded,
                        onSelectStation = onSelectStation,
                        onTuneDelta = onTuneDelta,
                        onPrev = onPrev,
                        onPlayPause = onPlayPause,
                        onNext = onNext,
                        onToggleExpand = { fullPlayerExpanded = !fullPlayerExpanded },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }

                Spacer(Modifier.height(6.dp))

                // Launch external Podofo app for active source
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.accent.copy(alpha = 0.14f))
                        .clickable { onOpenPodofoApp(mediaState.source) }
                        .testTag("open_podofo_hw_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Spustit přehrávač",
                            tint = palette.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "OTEVŘÍT ${mediaState.source.labelCs.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.accent,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // RIGHT SPLIT: Octavia Mk1 DSP & EQ Studio
        if (!fullPlayerExpanded) {
            OctaviaDspStudio(
                mediaState = mediaState,
                hardwareInfo = hardwareInfo,
                onApplyEqPreset = onApplyEqPreset,
                onSetEqBandLevel = onSetEqBandLevel,
                onApplySurroundPreset = onApplySurroundPreset,
                onAdjustSubDelay = onAdjustSubDelay,
                onSetSoundStage = onSetSoundStage,
                onFocusSpeaker = onFocusSpeaker,
                onResetSoundStage = onResetSoundStage,
                onToggleLoudness = onToggleLoudness,
                onResetAllDsp = onResetAllDsp,
                onSetBassBoost = onSetBassBoost,
                onSetSubwooferConfig = onSetSubwooferConfig,
                onSetBassFilter = onSetBassFilter,
                onOpenSystemDsp = onOpenSystemDsp,
                modifier = Modifier
                    .weight(1f - leftWeight)
                    .fillMaxHeight()
            )
        }
    }
}

/**
 * Podofo radio music library player inspired by the user's head-unit photo:
 * Left: Playlist / Disk / USB / SD icons + scrollable track list with mini EQ bars.
 * Right: Large title, big circular coral-red Play/Pause button, Prev/Next, Repeat, SeekBar, EQ toggle.
 */
@Composable
private fun PodofoLibraryPlayer(
    mediaState: MediaState,
    queue: List<LocalAudioTrack>,
    currentIndex: Int,
    activeSource: AudioLibrarySource,
    repeatEnabled: Boolean,
    shuffleEnabled: Boolean,
    positionMs: Long,
    durationMs: Long,
    fullExpanded: Boolean,
    onSelectLibrarySource: (AudioLibrarySource) -> Unit,
    onPickFiles: () -> Unit,
    onPickFolder: () -> Unit,
    onPlayTrackAt: (Int) -> Unit,
    onRemoveTrackAt: (Int) -> Unit,
    onClearQueue: () -> Unit,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onToggleRepeat: () -> Unit,
    onToggleShuffle: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    val currentTrack = queue.getOrNull(currentIndex)
    val displayTitle = currentTrack?.title ?: mediaState.title
    var queueFilter by remember { mutableStateOf("") }
    val filteredEntries = remember(queue, queueFilter) {
        val q = queueFilter.trim().lowercase()
        queue.mapIndexed { idx, track -> idx to track }.filter { (_, track) ->
            q.isEmpty() || track.title.lowercase().contains(q)
        }
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF141E2B).copy(alpha = 0.85f)),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Left sub-pane: Library Source Rail + Track Queue
        Column(
            modifier = Modifier
                .weight(if (fullExpanded) 0.40f else 0.48f)
                .fillMaxHeight()
                .background(Color(0xFF101925).copy(alpha = 0.90f))
                .padding(6.dp)
        ) {
            // Header label for active library source + clear queue button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "KNIHOVNA · ${activeSource.labelCs.uppercase()} (${queue.size})",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = SourceAmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (queue.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable {
                                queueFilter = ""
                                onClearQueue()
                            }
                            .testTag("lib_clear_queue_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "Vymazat frontu",
                            tint = palette.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (queue.size > 2) {
                OutlinedTextField(
                    value = queueFilter,
                    onValueChange = { queueFilter = it },
                    placeholder = {
                        Text(
                            text = "Hledat ve frontě...",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = palette.textMuted
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Hledat skladbu",
                            tint = palette.textMuted,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    trailingIcon = {
                        if (queueFilter.isNotEmpty()) {
                            IconButton(onClick = { queueFilter = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Zrušit filtr",
                                    tint = palette.textMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.panelBorder.copy(alpha = 0.45f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = palette.accent
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .testTag("lib_queue_filter_input")
                )
            }

            Spacer(Modifier.height(2.dp))

            // Track Queue List
            if (queue.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Vyberte složku nebo soubory z ${activeSource.labelCs} rádia",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                        textAlign = TextAlign.Center
                    )
                }
            } else if (filteredEntries.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Žádná skladba neodpovídá filtru",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    itemsIndexed(filteredEntries, key = { _, pair -> "${pair.second.uriString}_${pair.first}" }) { _, (origIdx, track) ->
                        val isActive = origIdx == currentIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isActive) {
                                        Brush.horizontalGradient(
                                            listOf(ActiveTrackBlue, ActiveTrackBlue.copy(alpha = 0.55f))
                                        )
                                    } else {
                                        Brush.horizontalGradient(
                                            listOf(Color.Transparent, Color.Transparent)
                                        )
                                    }
                                )
                                .clickable { onPlayTrackAt(origIdx) }
                                .padding(start = 8.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.sp,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (isActive) Color.White else palette.textPrimary.copy(alpha = 0.88f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(4.dp))
                            if (isActive && mediaState.isPlaying) {
                                MiniActiveEqBars(tint = Color(0xFF4CF0D0))
                            } else {
                                Icon(
                                    imageVector = Icons.Default.PlayCircleOutline,
                                    contentDescription = "Přehrát ${track.title}",
                                    tint = if (isActive) Color.White else palette.textMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = { onRemoveTrackAt(origIdx) },
                                modifier = Modifier.testTag("lib_remove_track_$origIdx")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Odebrat ${track.title}",
                                    tint = if (isActive) Color.White.copy(alpha = 0.78f) else palette.textMuted.copy(alpha = 0.75f),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // Zero-permission SAF Folder + Files picker buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.accent.copy(alpha = 0.16f),
                    border = BorderStroke(0.8.dp, palette.accent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onPickFolder)
                        .testTag("pick_local_folder_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        Icon(Icons.Default.CreateNewFolder, contentDescription = "Načíst složku", tint = palette.accent, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Složka", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = palette.accent, maxLines = 1)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF4CF0D0).copy(alpha = 0.16f),
                    border = BorderStroke(0.8.dp, Color(0xFF4CF0D0).copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onPickFiles)
                        .testTag("pick_local_audio_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = "Vybrat soubory", tint = Color(0xFF4CF0D0), modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Soubory", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = Color(0xFF4CF0D0), maxLines = 1)
                    }
                }
            }
        }

        // Right sub-pane: Large title, coral-red Play/Pause ring, Repeat, SeekBar, EQ toggle
        Column(
            modifier = Modifier
                .weight(if (fullExpanded) 0.60f else 0.52f)
                .fillMaxHeight()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = if (fullExpanded) 19.sp else 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (queue.isNotEmpty()) "${activeSource.labelCs} · ${currentIndex + 1} / ${queue.size}" else activeSource.labelCs,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = palette.textMuted
                )
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.accent.copy(alpha = 0.14f),
                    border = BorderStroke(0.7.dp, palette.accent.copy(alpha = 0.42f))
                ) {
                    Text(
                        text = "DSP: ${mediaState.eqPreset.labelCs} · ${mediaState.volumePercent}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = palette.accent,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Big circular coral-red Play/Pause flanked by crisp Prev/Next buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(
                    onClick = onPrev,
                    modifier = Modifier.size(52.dp).testTag("lib_prev_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = stringResource(R.string.cd_prev_track),
                        tint = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.size(34.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(if (fullExpanded) 104.dp else 84.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = CoralRedPlay,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .clickable(onClick = onPlayPause)
                            .testTag("media_main_play")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (mediaState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = stringResource(R.string.cd_play_pause),
                                tint = Color.White,
                                modifier = Modifier.size(if (fullExpanded) 42.dp else 34.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onNext,
                    modifier = Modifier.size(52.dp).testTag("lib_next_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = stringResource(R.string.cd_next_track),
                        tint = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            // Bottom progress SeekBar + EQ & Repeat icons (matching head-unit photo)
            Column(modifier = Modifier.fillMaxWidth()) {
                val safeDur = durationMs.coerceAtLeast(1L)
                val progress = if (durationMs > 0L) (positionMs.toFloat() / safeDur).coerceIn(0f, 1f) else 0f

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatMs(positionMs),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Slider(
                        value = progress,
                        onValueChange = { frac ->
                            if (durationMs > 0L) onSeek((frac * durationMs).toLong())
                        },
                        enabled = durationMs > 0L,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color(0xFF4CF0D0),
                            inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp)
                            .testTag("lib_seek_bar")
                    )
                    Text(
                        text = formatMs(durationMs),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onToggleExpand,
                        modifier = Modifier.testTag("lib_toggle_eq_split")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = if (fullExpanded) "Zobrazit DSP EQ" else "Rozšířit přehrávač",
                            tint = if (!fullExpanded) palette.accent else Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleShuffle,
                        modifier = Modifier.testTag("lib_shuffle_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shuffle,
                            contentDescription = "Náhodné přehrávání",
                            tint = if (shuffleEnabled) Color(0xFF4CF0D0) else Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleRepeat,
                        modifier = Modifier.testTag("lib_repeat_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Repeat,
                            contentDescription = "Opakovat skladbu",
                            tint = if (repeatEnabled) SourceAmber else Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    if (fullExpanded) {
                        ColorDspVisualizer(
                            isPlaying = mediaState.isPlaying,
                            bandLevelsDb = mediaState.eqBands.map { it.levelDb },
                            height = 28.dp,
                            barCount = 12,
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleExpand,
                        modifier = Modifier.testTag("lib_expand_eq_bars")
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = "Ekvalizér",
                            tint = if (!fullExpanded) Color(0xFF4CF0D0) else Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibrarySourceIconBtn(
    icon: ImageVector,
    desc: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) SourceAmber.copy(alpha = 0.22f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = if (selected) SourceAmber else Color.White.copy(alpha = 0.78f),
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun MiniActiveEqBars(tint: Color) {
    val inf = rememberInfiniteTransition(label = "mini_eq")
    val a by inf.animateFloat(0.25f, 1f, infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse), label = "b1")
    val b by inf.animateFloat(1f, 0.3f, infiniteRepeatable(tween(340, easing = LinearEasing), RepeatMode.Reverse), label = "b2")
    val c by inf.animateFloat(0.4f, 0.95f, infiniteRepeatable(tween(500, easing = LinearEasing), RepeatMode.Reverse), label = "b3")
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.height(14.dp)
    ) {
        listOf(a, b, c).forEach { frac ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight(frac)
                    .clip(RoundedCornerShape(2.dp))
                    .background(tint)
            )
        }
    }
}

@Composable
private fun StandardRadioOrBtPane(
    mediaState: MediaState,
    fullExpanded: Boolean,
    onSelectStation: (Int) -> Unit,
    onTuneDelta: (Float) -> Unit,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header + Expand/Split Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = mediaState.source.labelCs.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                ),
                color = palette.accent
            )
            IconButton(
                onClick = onToggleExpand,
                modifier = Modifier.testTag("radio_toggle_expand_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.GraphicEq,
                    contentDescription = if (fullExpanded) "Zobrazit DSP EQ" else "Rozšířit přehrávač",
                    tint = if (!fullExpanded) Color(0xFF4CF0D0) else palette.accent,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = mediaState.title,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = if (fullExpanded) 24.sp else 17.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            if (mediaState.source == AudioSourceType.FM_RADIO) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onTuneDelta(-0.1f) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("−", color = palette.accent, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    }
                    Text(
                        text = "${String.format("%.1f", mediaState.customFrequency)} MHz",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.textPrimary
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onTuneDelta(0.1f) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("+", color = palette.accent, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    }
                }
            } else {
                Text(
                    text = mediaState.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Direct 6 Czech FM Station Preset Chips inside FM Mode
        if (mediaState.source == AudioSourceType.FM_RADIO) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DEFAULT_RADIO_STATIONS.chunked(3).forEachIndexed { rowIdx, rowStations ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        rowStations.forEachIndexed { colIdx, st ->
                            val idx = rowIdx * 3 + colIdx
                            val isSel = mediaState.stationIndex == idx
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSel) palette.accent.copy(alpha = 0.25f) else palette.bgDeep.copy(alpha = 0.6f),
                                border = BorderStroke(
                                    if (isSel) 1.2.dp else 0.7.dp,
                                    if (isSel) palette.accent else palette.panelBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSelectStation(idx) }
                                    .testTag("fm_preset_$idx")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 3.dp)
                                ) {
                                    Text(
                                        text = String.format("%.1f", st.frequencyMhz),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.sp
                                        ),
                                        color = if (isSel) palette.accent else palette.textPrimary
                                    )
                                    Text(
                                        text = st.name,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                        color = palette.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            ColorDspVisualizer(
                isPlaying = mediaState.isPlaying,
                bandLevelsDb = mediaState.eqBands.map { it.levelDb },
                height = if (fullExpanded) 110.dp else 72.dp,
                barCount = if (fullExpanded) 28 else 18
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            IconButton(
                onClick = onPrev,
                modifier = Modifier.size(50.dp)
            ) {
                Icon(Icons.Default.SkipPrevious, contentDescription = stringResource(R.string.cd_prev_track), tint = palette.textPrimary, modifier = Modifier.size(30.dp))
            }
            Surface(
                shape = CircleShape,
                color = CoralRedPlay,
                modifier = Modifier
                    .size(if (fullExpanded) 74.dp else 58.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onPlayPause)
                    .testTag("media_main_play")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        if (mediaState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        tint = Color.White,
                        modifier = Modifier.size(if (fullExpanded) 38.dp else 30.dp)
                    )
                }
            }
            IconButton(
                onClick = onNext,
                modifier = Modifier.size(50.dp)
            ) {
                Icon(Icons.Default.SkipNext, contentDescription = stringResource(R.string.cd_next_track), tint = palette.textPrimary, modifier = Modifier.size(30.dp))
            }
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "$min:${sec.toString().padStart(2, '0')}"
}
