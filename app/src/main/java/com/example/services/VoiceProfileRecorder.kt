package com.example.services

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

private const val TAG = "VoiceProfileRecorder"

/**
 * Records, plays back, and deletes the driver's personal Czech voice sample for Tessa profile storage.
 */
class VoiceProfileRecorder(private val context: Context) {

    private val outputFile: File
        get() = File(context.filesDir, "tessa_voice_profile.m4a")

    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _isPlayingSample = MutableStateFlow(false)
    val isPlayingSample: StateFlow<Boolean> = _isPlayingSample.asStateFlow()

    fun hasSample(): Boolean = outputFile.exists() && outputFile.length() > 512L

    fun startRecording(): Boolean {
        stopPlayback()
        stopRecording()
        return runCatching {
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96_000)
                setAudioSamplingRate(44_100)
                setMaxDuration(8_000)
                setOutputFile(outputFile.absolutePath)
                prepare()
                start()
            }
            recorder = rec
            _isRecording.value = true
            true
        }.onFailure { e ->
            Log.e(TAG, "Failed to start voice profile recording", e)
            _isRecording.value = false
        }.getOrDefault(false)
    }

    fun stopRecording(): Boolean {
        val rec = recorder ?: return false
        recorder = null
        val ok = runCatching {
            rec.stop()
            rec.reset()
            rec.release()
            hasSample()
        }.onFailure { e ->
            Log.w(TAG, "Stop recording failed: ${e.message}")
            runCatching { rec.release() }
        }.getOrDefault(false)
        _isRecording.value = false
        return ok
    }

    fun playSample(): Boolean {
        if (!hasSample()) return false
        stopRecording()
        stopPlayback()
        return runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(outputFile.absolutePath)
                setOnCompletionListener {
                    _isPlayingSample.value = false
                    stopPlayback()
                }
                prepare()
                start()
            }
            player = mp
            _isPlayingSample.value = true
            true
        }.onFailure { e ->
            Log.e(TAG, "Failed to play voice profile", e)
            _isPlayingSample.value = false
        }.getOrDefault(false)
    }

    fun stopPlayback() {
        player?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        player = null
        _isPlayingSample.value = false
    }

    fun deleteSample() {
        stopRecording()
        stopPlayback()
        if (outputFile.exists()) {
            outputFile.delete()
        }
    }

    fun release() {
        stopRecording()
        stopPlayback()
    }
}
