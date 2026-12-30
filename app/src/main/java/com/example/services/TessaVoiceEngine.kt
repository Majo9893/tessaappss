package com.example.services

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.TessaAiVoice
import com.example.data.VoiceOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

private const val TAG = "TessaVoiceEngine"

/**
 * Unified AI voice engine for Tessa:
 * - Primary: Real natural Czech female neural AI voice via Gemini 3.1 Flash TTS Preview
 *   (Siri/Gemini/Bixby quality, warm natural intonation, real-time orb pulse amplitude).
 * - Fallback: On-device Czech TextToSpeech only when offline or neural TTS is disabled.
 */
class TessaVoiceEngine(
    private val context: Context,
    private val onWakeCommand: (commandText: String) -> Unit,
    private val onDirectCommand: (commandText: String) -> Unit,
    private val onSpeechError: (message: String) -> Unit
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var isTtsReady = false
    private var directListeningMode = false
    private var wakeWordEnabled = true
    private var continuousListenEnabled = false
    private var released = false
    private var selectedVoiceName: String = ""
    private var voicePitch: Float = 1.05f
    private var voiceRate: Float = 1.0f
    private var useNeuralAiVoice: Boolean = true
    private var selectedAiVoice: TessaAiVoice = TessaAiVoice.AOEDE

    private val _availableVoices = MutableStateFlow<List<VoiceOption>>(emptyList())
    val availableVoices: StateFlow<List<VoiceOption>> = _availableVoices.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private val _activeVoiceStatus = MutableStateFlow("AI hlas · Aoede")
    val activeVoiceStatus: StateFlow<String> = _activeVoiceStatus.asStateFlow()

    private val neuralVoice = TessaNeuralVoice(
        onSpeakingChanged = { speaking ->
            _isSpeaking.value = speaking
            if (speaking) {
                mainHandler.removeCallbacks(restartRunnable)
                mainHandler.post { runCatching { speechRecognizer?.cancel() } }
            } else if (continuousListenEnabled && !released) {
                scheduleRestart(280L)
            }
        },
        onAmplitudeChanged = { amp ->
            if (!_isListening.value) {
                _amplitude.value = amp
            }
        },
        onStatusChanged = { label ->
            _activeVoiceStatus.value = label
        }
    )

    private val restartRunnable = Runnable {
        if (!released && continuousListenEnabled && !_isSpeaking.value && hasAudioPermission()) {
            beginRecognition()
        }
    }

    init {
        tts = TextToSpeech(context, this)
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            Log.e(TAG, "Offline fallback TTS init failed: $status")
            return
        }
        isTtsReady = true
        val csLocale = Locale.forLanguageTag("cs-CZ")
        tts?.language = csLocale
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
                mainHandler.removeCallbacks(restartRunnable)
                mainHandler.post { runCatching { speechRecognizer?.cancel() } }
            }

            override fun onDone(utteranceId: String?) {
                _isSpeaking.value = false
                if (continuousListenEnabled) {
                    scheduleRestart(250L)
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _isSpeaking.value = false
                if (continuousListenEnabled) {
                    scheduleRestart(800L)
                }
            }
        })

        val voices = tts?.voices.orEmpty()
            .filter {
                val tag = it.locale.toLanguageTag().lowercase()
                tag.startsWith("cs") || tag.startsWith("sk") || tag.startsWith("en")
            }
            .sortedWith(
                compareByDescending<android.speech.tts.Voice> {
                    it.locale.language.equals("cs", ignoreCase = true)
                }.thenByDescending {
                    it.name.lowercase().contains("female") ||
                        it.name.lowercase().contains("csf") ||
                        it.name.lowercase().contains("network")
                }.thenBy { it.name }
            )
            .take(12)
            .mapIndexed { idx, v ->
                val isCs = v.locale.language.equals("cs", ignoreCase = true)
                val friendly = when {
                    isCs && v.isNetworkConnectionRequired -> "Český HD hlas ${idx + 1}"
                    isCs -> "Český hlas ${idx + 1} (${v.locale.country.ifEmpty { "CZ" }})"
                    v.locale.language.equals("sk", ignoreCase = true) -> "Slovenský hlas (${v.name.takeLast(6)})"
                    else -> "Hlas ${v.locale.toLanguageTag()} (${v.name.takeLast(6)})"
                }
                VoiceOption(
                    name = v.name,
                    displayLabel = friendly,
                    languageTag = v.locale.toLanguageTag(),
                    isCzech = isCs
                )
            }
        _availableVoices.value = voices
        applyVoiceSettings(selectedVoiceName, voicePitch, voiceRate)
    }

    fun applyVoiceSettings(voiceName: String, pitch: Float, rate: Float) {
        selectedVoiceName = voiceName
        voicePitch = pitch.coerceIn(0.6f, 1.6f)
        voiceRate = rate.coerceIn(0.6f, 1.6f)
        val engine = tts ?: return
        if (!isTtsReady) return
        engine.setPitch(voicePitch)
        engine.setSpeechRate(voiceRate)
        if (voiceName.isNotBlank()) {
            engine.voices?.firstOrNull { it.name == voiceName }?.let { engine.voice = it }
        } else {
            // Prefer female Czech voice for offline fallback
            val csVoices = engine.voices?.filter { it.locale.language.equals("cs", ignoreCase = true) }.orEmpty()
            val female = csVoices.firstOrNull {
                val n = it.name.lowercase()
                n.contains("female") || n.contains("csf") || n.contains("woman") || n.contains("zuz") || n.contains("ive")
            }
            (female ?: csVoices.firstOrNull())?.let { engine.voice = it }
        }
    }

    fun applyNeuralAiVoiceConfig(enabled: Boolean, aiVoice: TessaAiVoice) {
        useNeuralAiVoice = enabled
        selectedAiVoice = aiVoice
        _activeVoiceStatus.value = if (enabled) {
            "AI hlas · ${aiVoice.labelCs}"
        } else {
            "Offline TTS (lokální)"
        }
    }

    fun speak(text: String) {
        val clean = text
            .replace(Regex("""\[(ACTION|NAV):[^\]]+\]"""), "")
            .replace("*", "")
            .replace("#", "")
            .trim()
        if (clean.isBlank()) return

        if (useNeuralAiVoice) {
            tts?.stop()
            neuralVoice.speak(
                text = clean,
                aiVoice = selectedAiVoice,
                onOfflineFallback = {
                    mainHandler.post { speakOfflineTts(clean) }
                }
            )
        } else {
            neuralVoice.stop()
            _activeVoiceStatus.value = "Offline TTS (lokální)"
            speakOfflineTts(clean)
        }
    }

    private fun speakOfflineTts(clean: String) {
        if (!isTtsReady) {
            Log.w(TAG, "Offline TTS not ready yet")
            return
        }
        applyVoiceSettings(selectedVoiceName, voicePitch, voiceRate)
        tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "tessa_${System.currentTimeMillis()}")
    }

    fun stopSpeaking() {
        neuralVoice.stop()
        tts?.stop()
        _isSpeaking.value = false
        _amplitude.value = 0f
    }

    fun hasAudioPermission(): Boolean = ContextCompat.checkSelfPermission(
        context,
        android.Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED

    fun startDirectListening() {
        if (!hasAudioPermission()) {
            onSpeechError("Povolte oprávnění mikrofonu pro hlasové ovládání Tessa.")
            return
        }
        stopSpeaking()
        directListeningMode = true
        mainHandler.removeCallbacks(restartRunnable)
        mainHandler.post { beginRecognition() }
    }

    fun updateListeningConfig(wakeEnabled: Boolean, continuousEnabled: Boolean) {
        wakeWordEnabled = wakeEnabled
        val wasContinuous = continuousListenEnabled
        continuousListenEnabled = continuousEnabled
        if (continuousEnabled && hasAudioPermission()) {
            if (!wasContinuous && !_isListening.value && !_isSpeaking.value) {
                scheduleRestart(350L)
            }
        } else if (!continuousEnabled && !directListeningMode) {
            mainHandler.removeCallbacks(restartRunnable)
            stopListening()
        }
    }

    fun stopListening() {
        directListeningMode = false
        mainHandler.removeCallbacks(restartRunnable)
        _isListening.value = false
        _amplitude.value = 0f
        mainHandler.post { runCatching { speechRecognizer?.stopListening() } }
    }

    private fun scheduleRestart(delayMs: Long) {
        mainHandler.removeCallbacks(restartRunnable)
        if (!released && continuousListenEnabled && hasAudioPermission()) {
            mainHandler.postDelayed(restartRunnable, delayMs)
        }
    }

    private fun beginRecognition() {
        if (released) return
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            if (directListeningMode) {
                onSpeechError("Rozpoznávání hlasu není v systému k dispozici.")
            }
            return
        }
        try {
            if (speechRecognizer == null) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
                speechRecognizer?.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _isListening.value = true
                    }

                    override fun onBeginningOfSpeech() = Unit

                    override fun onRmsChanged(rmsdB: Float) {
                        _amplitude.value = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    }

                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        _isListening.value = false
                        _amplitude.value = 0f
                    }

                    override fun onError(error: Int) {
                        _isListening.value = false
                        _amplitude.value = 0f
                        if (directListeningMode) {
                            directListeningMode = false
                            val msg = when (error) {
                                SpeechRecognizer.ERROR_NO_MATCH -> "Nerozuměla jsem, zkuste to prosím znovu."
                                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Nebyl zachycen žádný hlas."
                                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Chybí oprávnění mikrofonu."
                                else -> "Chyba mikrofonu (kód $error)."
                            }
                            onSpeechError(msg)
                        }
                        if (continuousListenEnabled && error != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                            val delay = when (error) {
                                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> 800L
                                SpeechRecognizer.ERROR_NO_MATCH,
                                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> 220L
                                else -> 450L
                            }
                            scheduleRestart(delay)
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        _isListening.value = false
                        _amplitude.value = 0f
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                        val heard = matches.firstOrNull().orEmpty().trim()

                        if (heard.isNotBlank()) {
                            if (directListeningMode) {
                                directListeningMode = false
                                onDirectCommand(heard)
                            } else if (continuousListenEnabled) {
                                val stripped = heard.replace(
                                    Regex("(?i)(ahoj|hey|hej|ok)?\\s*(tesso|tessa|teso|tesa)[,.!?\\s]*"),
                                    ""
                                ).trim()
                                val finalCmd = if (stripped.isNotBlank()) stripped else heard
                                onWakeCommand(finalCmd)
                                return
                            } else if (wakeWordEnabled) {
                                val lower = heard.lowercase()
                                if (lower.contains("tessa") || lower.contains("teso") || lower.contains("tesa")) {
                                    val stripped = heard.replace(
                                        Regex("(?i)(ahoj|hey|hej)?\\s*(tesso|tessa|teso|tesa)[,.!?\\s]*"),
                                        ""
                                    ).trim()
                                    onWakeCommand(stripped.ifBlank { "Ahoj Tesso, jak se máme na cestě?" })
                                }
                            }
                        }

                        if (continuousListenEnabled && !_isSpeaking.value) {
                            scheduleRestart(250L)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) = Unit
                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "cs-CZ")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "cs-CZ")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 900L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 700L)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "SpeechRecognizer start failed", e)
            _isListening.value = false
            if (directListeningMode) {
                onSpeechError("Mikrofon nelze spustit: ${e.localizedMessage ?: "chyba"}")
            }
        }
    }

    fun release() {
        released = true
        mainHandler.removeCallbacks(restartRunnable)
        neuralVoice.release()
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
        runCatching { tts?.stop(); tts?.shutdown() }
        tts = null
    }
}
