package com.example.services

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import com.example.data.TessaAiVoice
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

private const val TAG = "TessaNeuralVoice"
private const val TTS_TIMEOUT_MS = 14_000L

/**
 * Generates and plays a natural, human-like Czech female AI voice via
 * Firebase AI Logic (gemini-3.1-flash-tts-preview) instead of robotic system TTS.
 * Streams real-time PCM amplitude back so Tessa's holographic orb pulses with her voice.
 */
class TessaNeuralVoice(
    private val onSpeakingChanged: (Boolean) -> Unit,
    private val onAmplitudeChanged: (Float) -> Unit,
    private val onStatusChanged: (String) -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var currentJob: Job? = null
    private var activeTrack: AudioTrack? = null

    @OptIn(PublicPreviewAPI::class)
    fun speak(
        text: String,
        aiVoice: TessaAiVoice,
        onOfflineFallback: () -> Unit
    ) {
        stop()
        val clean = text
            .replace(Regex("""\[(ACTION|NAV):[^\]]+\]"""), "")
            .replace("*", "")
            .replace("#", "")
            .trim()
        if (clean.isBlank()) return

        currentJob = scope.launch {
            try {
                onStatusChanged("AI hlas (${aiVoice.labelCs})...")
                val ttsModel = Firebase.ai.generativeModel(
                    modelName = "gemini-3.1-flash-tts-preview",
                    generationConfig = generationConfig {
                        responseModalities = listOf(ResponseModality.AUDIO)
                        speechConfig = SpeechConfig(
                            voice = Voice(voiceName = aiVoice.apiName),
                            languageCode = "cs-CZ"
                        )
                    }
                )

                val directedPrompt =
                    "Řekni tuto větu přirozeným, teplým, plynulým českým ženským hlasem " +
                        "jako moderní AI asistentka v autě (styl Siri nebo Gemini), " +
                        "bez robotického tónu:\n$clean"

                val response = withTimeout(TTS_TIMEOUT_MS) {
                    ttsModel.generateContent(directedPrompt)
                }

                ensureActive()

                val audioPart = response.candidates
                    .firstOrNull()
                    ?.content
                    ?.parts
                    ?.filterIsInstance<InlineDataPart>()
                    ?.firstOrNull()

                val rawBytes = audioPart?.inlineData
                if (rawBytes == null || rawBytes.isEmpty()) {
                    Log.w(TAG, "Gemini TTS returned no inline audio; falling back to offline TTS")
                    onStatusChanged("Offline TTS (bez audio odpovědi)")
                    onOfflineFallback()
                    return@launch
                }

                val mime = audioPart.mimeType.lowercase()
                val sampleRate = parseSampleRate(mime)
                val pcmBytes = stripWavHeaderIfPresent(rawBytes, mime)

                ensureActive()
                onStatusChanged("AI hlas · ${aiVoice.labelCs}")
                playPcmWithAmplitude(pcmBytes, sampleRate)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Gemini neural TTS unavailable, falling back to device TTS", e)
                onStatusChanged("Offline TTS (záloha bez internetu)")
                onOfflineFallback()
            }
        }
    }

    private fun parseSampleRate(mime: String): Int {
        val match = Regex("""rate=(\d+)""").find(mime)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(8_000, 48_000) ?: 24_000
    }

    private fun stripWavHeaderIfPresent(bytes: ByteArray, mime: String): ByteArray {
        val isWav = mime.contains("wav") ||
            (bytes.size > 44 && bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
                bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte())
        return if (isWav && bytes.size > 44) {
            bytes.copyOfRange(44, bytes.size)
        } else {
            bytes
        }
    }

    private fun playPcmWithAmplitude(pcmBytes: ByteArray, sampleRate: Int) {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        activeTrack = track
        onSpeakingChanged(true)
        try {
            track.play()
            val chunkSize = 2048
            var offset = 0
            while (offset < pcmBytes.size && activeTrack === track) {
                val len = minOf(chunkSize, pcmBytes.size - offset)
                val written = track.write(pcmBytes, offset, len)
                if (written <= 0) break
                val rms = computeRmsNormalized(pcmBytes, offset, len)
                onAmplitudeChanged(rms)
                offset += written
            }
            // Wait briefly for tail drain
            runCatching { track.stop() }
        } catch (e: Exception) {
            Log.e(TAG, "AudioTrack playback failed", e)
        } finally {
            runCatching { track.release() }
            if (activeTrack === track) {
                activeTrack = null
            }
            onAmplitudeChanged(0f)
            onSpeakingChanged(false)
        }
    }

    private fun computeRmsNormalized(data: ByteArray, offset: Int, length: Int): Float {
        val sampleCount = length / 2
        if (sampleCount <= 0) return 0f
        val buf = ByteBuffer.wrap(data, offset, sampleCount * 2).order(ByteOrder.LITTLE_ENDIAN)
        var sumSq = 0.0
        for (i in 0 until sampleCount) {
            val s = buf.short / 32768.0
            sumSq += s * s
        }
        val rms = sqrt(sumSq / sampleCount).toFloat()
        return (rms * 3.8f).coerceIn(0f, 1f)
    }

    fun stop() {
        currentJob?.cancel()
        currentJob = null
        val t = activeTrack
        activeTrack = null
        if (t != null) {
            runCatching { t.pause(); t.flush(); t.stop(); t.release() }
        }
        onAmplitudeChanged(0f)
        onSpeakingChanged(false)
    }

    fun release() {
        stop()
        scope.cancel()
    }
}
