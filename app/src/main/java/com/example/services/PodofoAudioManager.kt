package com.example.services

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.audiofx.AudioEffect
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.view.KeyEvent
import com.example.data.AudioSourceType
import com.example.data.DEFAULT_RADIO_STATIONS
import com.example.data.EqBandInfo
import com.example.data.EqPreset
import com.example.data.MediaState
import com.example.data.SpeakerZone
import com.example.data.SurroundPreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

private const val TAG = "PodofoAudioManager"

class PodofoAudioManager(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var hardwareEq: Equalizer? = null
    private var hardwareBassBoost: BassBoost? = null
    private var hardwareLoudness: LoudnessEnhancer? = null
    private var eqAttached = false
    private var activeSessionId = 0

    private val defaultLabels = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")

    private val _mediaState = MutableStateFlow(
        MediaState(
            source = AudioSourceType.FM_RADIO,
            stationIndex = 0,
            customFrequency = DEFAULT_RADIO_STATIONS[0].frequencyMhz,
            title = DEFAULT_RADIO_STATIONS[0].name,
            subtitle = DEFAULT_RADIO_STATIONS[0].programText,
            isPlaying = true,
            volumePercent = getCurrentVolumePercent(),
            isMuted = getCurrentVolumePercent() == 0,
            eqPreset = EqPreset.ROCK,
            eqBands = EqPreset.ROCK.bandsDb.mapIndexed { i, db ->
                EqBandInfo(i, defaultLabels[i], db)
            },
            hardwareEqAttached = false,
            dspStatusLabel = "SW DSP + broadcast rádia"
        )
    )
    val mediaState: StateFlow<MediaState> = _mediaState.asStateFlow()

    init {
        // Keep EQ state active without triggering AudioFlinger session-0 initCheck (-3) on unsupported devices.
        tryAttachIfSupported()
    }

    /**
     * Safely attaches Android AudioFX Equalizer only when the firmware exposes a compatible
     * equalizer descriptor and allows attaching to the requested session (avoiding native
     * AudioFlinger initCheck -3 errors on emulators and restricted Android builds).
     */
    fun tryAttachIfSupported(audioSessionId: Int = 0) {
        activeSessionId = audioSessionId
        if (audioSessionId == 0 && !canUseGlobalMixEqualizer()) {
            eqAttached = false
            _mediaState.value = _mediaState.value.copy(
                hardwareEqAttached = false,
                dspStatusLabel = "SW DSP (čeká na přehrávání z knihovny)"
            )
            return
        }
        val fxList = runCatching { AudioEffect.queryEffects().orEmpty() }.getOrDefault(emptyArray())
        val hasEqEffect = fxList.any { it.type == AudioEffect.EFFECT_TYPE_EQUALIZER }
        val hasBass = fxList.any { it.type == AudioEffect.EFFECT_TYPE_BASS_BOOST }
        val hasLoud = fxList.any { it.type == AudioEffect.EFFECT_TYPE_LOUDNESS_ENHANCER }

        if (!hasEqEffect && !hasBass && !hasLoud) {
            eqAttached = false
            _mediaState.value = _mediaState.value.copy(
                hardwareEqAttached = false,
                dspStatusLabel = "SW DSP (broadcast do rádia)"
            )
            return
        }

        releaseEffects()
        var attachedAny = false

        if (hasEqEffect) {
            runCatching {
                val eq = Equalizer(0, audioSessionId)
                eq.enabled = true
                hardwareEq = eq
                eqAttached = true
                attachedAny = true

                val bands = (0 until minOf(eq.numberOfBands.toInt(), 5)).map { idx ->
                    val hz = eq.getCenterFreq(idx.toShort()) / 1000
                    val label = if (hz >= 1000) "${hz / 1000}kHz" else "${hz}Hz"
                    EqBandInfo(idx, label, _mediaState.value.eqPreset.bandsDb.getOrElse(idx) { 0 })
                }
                if (bands.isNotEmpty()) {
                    _mediaState.value = _mediaState.value.copy(eqBands = bands)
                }
                applyEqPreset(_mediaState.value.eqPreset)
            }.onFailure { e ->
                hardwareEq = null
                eqAttached = false
                Log.w(TAG, "Hardware Equalizer unavailable for session $audioSessionId: ${e.message}")
            }
        }

        if (hasBass) {
            runCatching {
                val bb = BassBoost(0, audioSessionId)
                val strength = ((_mediaState.value.bassBoostRearDb / 12f) * 1000f).roundToInt().coerceIn(0, 1000)
                bb.setStrength(strength.toShort())
                bb.enabled = strength > 0
                hardwareBassBoost = bb
                attachedAny = true
            }.onFailure { e ->
                hardwareBassBoost = null
                Log.w(TAG, "BassBoost unavailable for session $audioSessionId: ${e.message}")
            }
        }

        if (hasLoud) {
            runCatching {
                val le = LoudnessEnhancer(audioSessionId)
                le.setTargetGain(if (_mediaState.value.loudnessEnabled) 650 else 0)
                le.enabled = _mediaState.value.loudnessEnabled
                hardwareLoudness = le
                attachedAny = true
            }.onFailure { e ->
                hardwareLoudness = null
                Log.w(TAG, "LoudnessEnhancer unavailable for session $audioSessionId: ${e.message}")
            }
        }

        _mediaState.value = _mediaState.value.copy(
            hardwareEqAttached = attachedAny,
            dspStatusLabel = if (attachedAny) {
                "HW DSP aktivní · session #$audioSessionId"
            } else {
                "SW DSP (broadcast do rádia)"
            }
        )
    }

    private fun canUseGlobalMixEqualizer(): Boolean {
        // Android 10+ emulators and non-system apps routinely deny global output mix (session 0)
        // inside native AudioFlinger with status -1 / initCheck -3.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val fingerprint = Build.FINGERPRINT.lowercase()
            val hardware = Build.HARDWARE.lowercase()
            val isEmulator = "generic" in fingerprint ||
                "emulator" in fingerprint ||
                "ranchu" in hardware ||
                "goldfish" in hardware
            if (isEmulator) return false
            // Global session 0 is also restricted on standard user-installed builds unless firmware exposes it.
            return false
        }
        return true
    }

    fun applyEqPreset(preset: EqPreset) {
        val updatedBands = _mediaState.value.eqBands.mapIndexed { idx, band ->
            val db = preset.bandsDb.getOrElse(idx) { 0 }
            applyBandToHardware(idx, db)
            band.copy(levelDb = db)
        }
        _mediaState.value = _mediaState.value.copy(
            eqPreset = preset,
            eqBands = updatedBands
        )
        broadcastPodofoEq(preset, updatedBands.map { it.levelDb })
    }

    fun cycleEqPreset(): EqPreset {
        val all = EqPreset.entries
        val nextIdx = (all.indexOf(_mediaState.value.eqPreset) + 1) % all.size
        val next = all[nextIdx]
        applyEqPreset(next)
        return next
    }

    fun setEqBandLevel(index: Int, levelDb: Int) {
        val clamped = levelDb.coerceIn(-12, 12)
        applyBandToHardware(index, clamped)
        val updated = _mediaState.value.eqBands.map { band ->
            if (band.index == index) band.copy(levelDb = clamped) else band
        }
        _mediaState.value = _mediaState.value.copy(eqBands = updated)
    }

    private fun applyBandToHardware(index: Int, levelDb: Int) {
        val eq = hardwareEq ?: return
        runCatching {
            val shortIdx = index.toShort()
            if (shortIdx < eq.numberOfBands) {
                val range = eq.bandLevelRange
                val minMb = range[0].toInt()
                val maxMb = range[1].toInt()
                val targetMb = (levelDb * 100).coerceIn(minMb, maxMb)
                eq.setBandLevel(shortIdx, targetMb.toShort())
            }
        }
    }

    fun setSoundStage(balanceX: Float, faderY: Float) {
        val bx = balanceX.coerceIn(-1f, 1f)
        val fy = faderY.coerceIn(-1f, 1f)
        _mediaState.value = _mediaState.value.copy(
            balanceX = bx,
            faderY = fy
        )
        broadcastPodofoSoundStage(bx, fy)
    }

    fun toggleSpeakerMute(zone: SpeakerZone) {
        val current = _mediaState.value.mutedSpeakers
        val updated = if (current.contains(zone)) current - zone else current + zone
        _mediaState.value = _mediaState.value.copy(mutedSpeakers = updated)
        // Shift focus subtly away from muted single speaker for clear hardware intent
        if (updated.isEmpty()) {
            setSoundStage(0f, 0f)
        }
    }

    fun focusSpeaker(zone: SpeakerZone) {
        setSoundStage(zone.targetX, zone.targetY)
    }

    fun setLoudness(enabled: Boolean) {
        _mediaState.value = _mediaState.value.copy(loudnessEnabled = enabled)
        runCatching {
            hardwareLoudness?.let { le ->
                le.setTargetGain(if (enabled) 650 else 0)
                le.enabled = enabled
            }
        }
        runCatching {
            val intent = Intent("com.octahud.ACTION_DSP_LOUDNESS").apply {
                putExtra("loudness", enabled)
            }
            context.sendBroadcast(intent)
        }
    }

    fun resetSoundStage() {
        _mediaState.value = _mediaState.value.copy(
            balanceX = 0f,
            faderY = 0f,
            mutedSpeakers = emptySet()
        )
        broadcastPodofoSoundStage(0f, 0f)
    }

    fun resetAllDsp() {
        applyEqPreset(EqPreset.NORMAL)
        setLoudness(false)
        setBassBoost(frontDb = 0, rearDb = 0, frontHz = 80, rearHz = 100)
        setSubwooferConfig(gainDb = 0, freqHz = 80)
        resetSoundStage()
    }

    private fun broadcastPodofoEq(preset: EqPreset, bandsDb: List<Int>) {
        runCatching {
            val intent = Intent("com.octahud.ACTION_DSP_EQ").apply {
                putExtra("preset", preset.labelCs)
                putExtra("bands", bandsDb.toIntArray())
            }
            context.sendBroadcast(intent)
        }
    }

    private fun broadcastPodofoSoundStage(balanceX: Float, faderY: Float) {
        // Vendor broadcasts consumed by aftermarket Android head-unit DSP services (Podofo/TS7/standard)
        val balInt = (balanceX * 10f).roundToInt() // -10..+10
        val fadInt = (faderY * 10f).roundToInt()   // -10..+10
        runCatching {
            context.sendBroadcast(Intent("com.octahud.ACTION_DSP_SOUND_STAGE").apply {
                putExtra("balance", balInt)
                putExtra("fader", fadInt)
            })
            context.sendBroadcast(Intent("com.ts.MainUI.ACTION_SET_BALANCE").apply {
                putExtra("balance", balInt)
                putExtra("fader", fadInt)
            })
        }
    }

    fun applySurroundPreset(preset: SurroundPreset) {
        _mediaState.value = _mediaState.value.copy(
            surroundPreset = preset,
            delayFlMs = preset.flMs,
            delayFrMs = preset.frMs,
            delayRlMs = preset.rlMs,
            delayRrMs = preset.rrMs,
            delaySubMs = preset.subMs,
            balanceX = preset.balX,
            faderY = preset.fadY
        )
        broadcastPodofoSoundStage(preset.balX, preset.fadY)
    }

    fun adjustSubDelay(deltaMs: Float) {
        val next = (((_mediaState.value.delaySubMs + deltaMs).coerceIn(0f, 10f)) * 10f).roundToInt() / 10f
        _mediaState.value = _mediaState.value.copy(delaySubMs = next)
    }

    fun setSpeakerDelay(zone: SpeakerZone, ms: Float) {
        val clamped = ((ms.coerceIn(0f, 10f)) * 10f).roundToInt() / 10f
        _mediaState.value = when (zone) {
            SpeakerZone.FRONT_LEFT -> _mediaState.value.copy(delayFlMs = clamped)
            SpeakerZone.FRONT_RIGHT -> _mediaState.value.copy(delayFrMs = clamped)
            SpeakerZone.REAR_LEFT -> _mediaState.value.copy(delayRlMs = clamped)
            SpeakerZone.REAR_RIGHT -> _mediaState.value.copy(delayRrMs = clamped)
        }
    }

    fun setBassBoost(frontDb: Int? = null, rearDb: Int? = null, frontHz: Int? = null, rearHz: Int? = null) {
        val cur = _mediaState.value
        val newRear = (rearDb ?: cur.bassBoostRearDb).coerceIn(0, 12)
        _mediaState.value = cur.copy(
            bassBoostFrontDb = (frontDb ?: cur.bassBoostFrontDb).coerceIn(0, 12),
            bassBoostRearDb = newRear,
            bassBoostFrontHz = (frontHz ?: cur.bassBoostFrontHz).coerceIn(40, 200),
            bassBoostRearHz = (rearHz ?: cur.bassBoostRearHz).coerceIn(40, 200)
        )
        runCatching {
            hardwareBassBoost?.let { bb ->
                val strength = ((newRear / 12f) * 1000f).roundToInt().coerceIn(0, 1000)
                bb.setStrength(strength.toShort())
                bb.enabled = strength > 0
            }
        }
    }

    fun setSubwooferConfig(gainDb: Int? = null, freqHz: Int? = null) {
        val cur = _mediaState.value
        _mediaState.value = cur.copy(
            subGainDb = (gainDb ?: cur.subGainDb).coerceIn(0, 12),
            subFreqHz = (freqHz ?: cur.subFreqHz).coerceIn(40, 200)
        )
    }

    fun setBassFilter(frontHz: Int? = null, rearHz: Int? = null) {
        val cur = _mediaState.value
        _mediaState.value = cur.copy(
            hpfFrontHz = (frontHz ?: cur.hpfFrontHz).coerceIn(0, 250),
            hpfRearHz = (rearHz ?: cur.hpfRearHz).coerceIn(0, 250)
        )
    }

    fun getHardwareInfoSummary(): String {
        return "${HardwareInfoReader.compactSummary(context)} · Vol ${getCurrentVolumePercent()}%"
    }

    fun openSystemAudioEffects(): Boolean {
        val panelIntent = Intent(android.media.audiofx.AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
            putExtra(android.media.audiofx.AudioEffect.EXTRA_CONTENT_TYPE, android.media.audiofx.AudioEffect.CONTENT_TYPE_MUSIC)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(panelIntent); true }.getOrDefault(false)) {
            return true
        }
        val candidates = listOf("com.ts.eq", "com.tw.eq", "com.xyauto.eq", "com.microntek.eq", "com.android.settings")
        val pm = context.packageManager
        for (pkg in candidates) {
            val launch = pm.getLaunchIntentForPackage(pkg)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (launch != null) {
                return runCatching { context.startActivity(launch); true }.getOrDefault(false)
            }
        }
        return false
    }

    fun getCurrentVolumePercent(): Int {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return (cur * 100f / max).roundToInt()
    }

    fun setVolumePercent(percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = (clamped * max / 100f).roundToInt()
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        _mediaState.value = _mediaState.value.copy(
            volumePercent = getCurrentVolumePercent(),
            isMuted = target == 0
        )
    }

    fun adjustVolume(deltaPercent: Int) {
        setVolumePercent(getCurrentVolumePercent() + deltaPercent)
    }

    fun toggleMute() {
        val cur = _mediaState.value
        if (cur.isMuted) {
            setVolumePercent(if (cur.volumePercent > 0) cur.volumePercent else 45)
        } else {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
            _mediaState.value = cur.copy(isMuted = true, volumePercent = 0)
        }
    }

    fun setLocalTrackInfo(title: String, subtitle: String, isPlaying: Boolean) {
        _mediaState.value = _mediaState.value.copy(
            source = AudioSourceType.USB_MP3,
            title = title,
            subtitle = subtitle,
            isPlaying = isPlaying
        )
    }

    fun selectSource(source: AudioSourceType) {
        val prev = _mediaState.value
        _mediaState.value = when (source) {
            AudioSourceType.FM_RADIO -> {
                val st = DEFAULT_RADIO_STATIONS[prev.stationIndex]
                prev.copy(
                    source = source,
                    customFrequency = st.frequencyMhz,
                    title = st.name,
                    subtitle = st.programText
                )
            }
            AudioSourceType.BLUETOOTH -> prev.copy(
                source = source,
                title = "Bluetooth Audio",
                subtitle = "A2DP · Rádio Podofo"
            )
            AudioSourceType.USB_MP3 -> prev.copy(
                source = source,
                title = "USB / Disk MP3",
                subtitle = "Úložiště rádia Podofo"
            )
            AudioSourceType.YOUTUBE -> prev.copy(
                source = source,
                title = "YouTube Hudba",
                subtitle = "Přehrávání na pozadí · Podofo"
            )
        }
    }

    fun selectStation(index: Int) {
        val safeIdx = ((index % DEFAULT_RADIO_STATIONS.size) + DEFAULT_RADIO_STATIONS.size) % DEFAULT_RADIO_STATIONS.size
        val st = DEFAULT_RADIO_STATIONS[safeIdx]
        _mediaState.value = _mediaState.value.copy(
            source = AudioSourceType.FM_RADIO,
            stationIndex = safeIdx,
            customFrequency = st.frequencyMhz,
            title = st.name,
            subtitle = st.programText,
            isPlaying = true
        )
    }

    fun tuneFrequency(deltaMhz: Float) {
        val next = (_mediaState.value.customFrequency + deltaMhz).coerceIn(87.5f, 108.0f)
        val rounded = (next * 10f).roundToInt() / 10f
        val matched = DEFAULT_RADIO_STATIONS.firstOrNull { kotlin.math.abs(it.frequencyMhz - rounded) < 0.05f }
        _mediaState.value = _mediaState.value.copy(
            source = AudioSourceType.FM_RADIO,
            customFrequency = rounded,
            title = matched?.name ?: "FM ${String.format("%.1f", rounded)} MHz",
            subtitle = matched?.programText ?: "Manuální ladění · Rádio Podofo"
        )
    }

    fun togglePlayPause() {
        val playing = !_mediaState.value.isPlaying
        _mediaState.value = _mediaState.value.copy(isPlaying = playing)
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    }

    fun next() {
        if (_mediaState.value.source == AudioSourceType.FM_RADIO) {
            selectStation(_mediaState.value.stationIndex + 1)
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
        }
    }

    fun previous() {
        if (_mediaState.value.source == AudioSourceType.FM_RADIO) {
            selectStation(_mediaState.value.stationIndex - 1)
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        }
    }

    fun dispatchMediaKey(keyCode: Int) {
        val time = SystemClock.uptimeMillis()
        runCatching {
            audioManager.dispatchMediaKeyEvent(KeyEvent(time, time, KeyEvent.ACTION_DOWN, keyCode, 0))
            audioManager.dispatchMediaKeyEvent(KeyEvent(time, time, KeyEvent.ACTION_UP, keyCode, 0))
        }
    }

    fun openPodofoHardwareApp(source: AudioSourceType, customPkgOverride: String = ""): Boolean {
        val candidatePackages = buildList {
            if (customPkgOverride.isNotBlank()) add(customPkgOverride.trim())
            when (source) {
                AudioSourceType.FM_RADIO -> addAll(
                    listOf("com.ts.MainUI", "com.tw.radio", "com.android.fmradio", "com.xyauto.radio", "com.microntek.radio")
                )
                AudioSourceType.BLUETOOTH -> addAll(
                    listOf("com.ts.bt", "com.tw.bt", "com.xyauto.bt", "com.microntek.bt", "com.spotify.music")
                )
                AudioSourceType.USB_MP3 -> addAll(
                    listOf("com.ts.dvdplayer", "com.tw.music", "com.xyauto.music", "com.maxmpz.audioplayer", "org.videolan.vlc")
                )
                AudioSourceType.YOUTUBE -> addAll(
                    listOf("com.google.android.apps.youtube.music", "com.google.android.youtube", "app.revanced.android.youtube")
                )
            }
        }
        val pm = context.packageManager
        for (pkg in candidatePackages) {
            val intent = pm.getLaunchIntentForPackage(pkg)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                return runCatching { context.startActivity(intent); true }.getOrDefault(false)
            }
        }
        if (source == AudioSourceType.BLUETOOTH) {
            return runCatching {
                context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            }.getOrDefault(false)
        }
        if (source == AudioSourceType.YOUTUBE) {
            return runCatching {
                val web = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://music.youtube.com"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(web)
                true
            }.getOrDefault(false)
        }
        return false
    }

    private fun releaseEffects() {
        runCatching { hardwareEq?.release() }
        runCatching { hardwareBassBoost?.release() }
        runCatching { hardwareLoudness?.release() }
        hardwareEq = null
        hardwareBassBoost = null
        hardwareLoudness = null
    }

    fun release() {
        releaseEffects()
    }
}
