package com.example.services

import android.util.Log
import com.example.data.MediaState
import com.example.data.TelemetryState
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "TessaAiRepository"
private const val PRIMARY_TIMEOUT_MS = 10_000L
private const val FALLBACK_TIMEOUT_MS = 20_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

sealed interface TessaAction {
    data object None : TessaAction
    data object OpenHome : TessaAction
    data object OpenMedia : TessaAction
    data object OpenObd : TessaAction
    data object OpenSettings : TessaAction
    data object OpenNav : TessaAction
    data class NavigateTo(val destination: String) : TessaAction
    data object OpenYouTube : TessaAction
    data object SourceFm : TessaAction
    data object SourceUsb : TessaAction
    data object SourceBt : TessaAction
    data object SourceYouTube : TessaAction
    data object EqBass : TessaAction
    data object EqRock : TessaAction
    data object EqPop : TessaAction
    data object EqNormal : TessaAction
    data object VolUp : TessaAction
    data object VolDown : TessaAction
    data object VolMute : TessaAction
    data object CarKnight360 : TessaAction
    data object CarGpsRadar : TessaAction
    data object ModeDay : TessaAction
    data object ModeNight : TessaAction
    data object MediaPlayPause : TessaAction
    data object MediaNext : TessaAction
    data object MediaPrev : TessaAction
}

class TessaAiRepository {

    private val systemPromptText = """
        Jsi Tessa — chytrá, přátelská a přirozená česká ženská AI asistentka ve stylu Gemini, Siri nebo Bixby, vestavěná přímo do autorádia Podofo (1024x600) ve voze Škoda Octavia Mk1.
        Mluv VŽDY v ženském rodě (jsem připravena, nastavila jsem, spustila jsem), přirozenou a teplou češtinou — nikdy jako robotický překladač nebo encyklopedie.
        Odpovídej stručně a lidsky (1 až 2 plynulé věty vhodné k poslechu za jízdy, bez odrážek, markdownu, hvězdiček a technických kódů).
        Dokážeš si normálně povídat o čemkoliv (počasí, nápady na výlet v Česku, tipy k údržbě Octavie, zprávy z hlášení auta), pamatuješ si kontext rozhovoru a když řidič chce něco udělat v autě, navigaci nebo rádiu, okamžitě to vykonej přidáním PŘESNĚ jedné značky na úplný konec odpovědi:
        [ACTION:OPEN_HOME] - hlavní HUD obrazovka
        [ACTION:OPEN_MEDIA] - rádio, hudba nebo DSP ekvalizér
        [ACTION:OPEN_OBD] - OBD2 diagnostika / motor / teplota / baterie / chyby vozu
        [ACTION:OPEN_SETTINGS] - aplikace a nastavení launcheru
        [ACTION:OPEN_NAV] - otevřít 3D holografickou navigaci / Google Mapy
        [NAV:Název místa] - vypočítat trasu a navigovat na konkrétní místo v Česku (např. [NAV:Brno] nebo [NAV:benzínka])
        [ACTION:OPEN_YOUTUBE] - spustit video přehrávač YouTube
        [ACTION:SRC_FM] - přepnout zdroj na FM rádio
        [ACTION:SRC_USB] - přepnout zdroj na hudbu z disku / USB
        [ACTION:SRC_BT] - přepnout zdroj na Bluetooth hudbu
        [ACTION:SRC_YOUTUBE] - přepnout zdroj na YouTube
        [ACTION:EQ_BASS] - nastavit DSP ekvalizér na Basy+
        [ACTION:EQ_ROCK] - nastavit DSP ekvalizér na Rock
        [ACTION:EQ_POP] - nastavit DSP ekvalizér na Pop
        [ACTION:EQ_NORMAL] - nastavit DSP ekvalizér na Normální
        [ACTION:VOL_UP] - přidat hlasitost
        [ACTION:VOL_DOWN] - snížit hlasitost
        [ACTION:VOL_MUTE] - ztlumit zvuk (mute)
        [ACTION:CAR_KNIGHT] - přepnout střed na 360° Knight Rider sken auta
        [ACTION:CAR_GPS] - přepnout střed na živou GPS jízdu
        [ACTION:MODE_DAY] - denní režim
        [ACTION:MODE_NIGHT] - noční režim
        [ACTION:MEDIA_PLAY_PAUSE] - pustit nebo pozastavit hudbu
        [ACTION:MEDIA_NEXT] - další skladba nebo rádiová stanice
        [ACTION:MEDIA_PREV] - předchozí skladba nebo stanice
        Nikdy nevymýšlej hodnoty telemetrie označené jako "nedostupné" — řekni lidsky, že čidlo zatím není připojené.
    """.trimIndent()

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(systemPromptText) },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        // Use fast flash-lite with MINIMAL thinking for crisp, low-latency in-car voice commands
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val fallbackModel by lazy {
        // gemini-4-hydrogen requires ThinkingLevel.LOW (MINIMAL returns HTTP 400)
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val history = mutableListOf<Content>()

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun askTessaStream(
        userQuery: String,
        telemetry: TelemetryState,
        media: MediaState,
        onPartial: (String) -> Unit
    ): Pair<String, TessaAction> {
        val contextPrompt = buildString {
            append("Stav vozu Škoda Octavia: ")
            append("GPS rychlost=${telemetry.activeSpeedKmh} km/h (GPS=${if (telemetry.gpsConnected) "aktivní" else "bez signálu"}), ")
            append("trasa=${String.format("%.1f", telemetry.tripDistanceKm)} km, ")
            append("směr=${telemetry.compassDirectionCs}. ")
            append("OBD2=${telemetry.obdStatus.labelCs}")
            if (telemetry.isDemoPreview) append(" (ukázkový režim)")
            append(", otáčky=${telemetry.rpm ?: "nedostupné"}, ")
            append("teplota=${telemetry.coolantTempC?.let { "$it °C" } ?: "nedostupné"}, ")
            append("baterie=${telemetry.batteryVoltage?.let { "$it V" } ?: "nedostupné"}, ")
            append("palivo=${telemetry.fuelPercent?.let { "$it %" } ?: "nedostupné"}. ")
            append("Rádio Podofo: zdroj=${media.source.labelCs}, stanice/skladba=${media.title}, ")
            append("ekvalizér=${media.eqPreset.labelCs}, hlasitost=${media.volumePercent}%.\n")
            append("Příkaz/dotaz řidiče: $userQuery")
        }

        val snapshotHistory = history.takeLast(8).toList()
        val rawReply = runWithFallback { model ->
            val chat = model.startChat(history = snapshotHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(contextPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartial(stripActionTag(accumulated.toString()))
                }
            }
            accumulated.toString()
        }

        if (rawReply.isBlank()) {
            throw IllegalStateException("Asistentka vrátila prázdnou odpověď.")
        }

        val action = parseAction(rawReply)
        val cleanText = stripActionTag(rawReply)

        history.add(content("user") { text(userQuery) })
        history.add(content("model") { text(cleanText) })

        return cleanText to action
    }

    fun clearHistory() {
        history.clear()
    }

    private fun parseAction(text: String): TessaAction {
        val navMatch = Regex("""\[NAV:([^\]]+)\]""").find(text)
        if (navMatch != null) {
            return TessaAction.NavigateTo(navMatch.groupValues[1].trim())
        }
        return when {
            "[ACTION:OPEN_HOME]" in text -> TessaAction.OpenHome
            "[ACTION:OPEN_MEDIA]" in text -> TessaAction.OpenMedia
            "[ACTION:OPEN_OBD]" in text -> TessaAction.OpenObd
            "[ACTION:OPEN_SETTINGS]" in text -> TessaAction.OpenSettings
            "[ACTION:OPEN_NAV]" in text -> TessaAction.OpenNav
            "[ACTION:OPEN_YOUTUBE]" in text -> TessaAction.OpenYouTube
            "[ACTION:SRC_FM]" in text -> TessaAction.SourceFm
            "[ACTION:SRC_USB]" in text -> TessaAction.SourceUsb
            "[ACTION:SRC_BT]" in text -> TessaAction.SourceBt
            "[ACTION:SRC_YOUTUBE]" in text -> TessaAction.SourceYouTube
            "[ACTION:EQ_BASS]" in text -> TessaAction.EqBass
            "[ACTION:EQ_ROCK]" in text -> TessaAction.EqRock
            "[ACTION:EQ_POP]" in text -> TessaAction.EqPop
            "[ACTION:EQ_NORMAL]" in text -> TessaAction.EqNormal
            "[ACTION:VOL_UP]" in text -> TessaAction.VolUp
            "[ACTION:VOL_DOWN]" in text -> TessaAction.VolDown
            "[ACTION:VOL_MUTE]" in text -> TessaAction.VolMute
            "[ACTION:CAR_KNIGHT]" in text -> TessaAction.CarKnight360
            "[ACTION:CAR_GPS]" in text -> TessaAction.CarGpsRadar
            "[ACTION:MODE_DAY]" in text -> TessaAction.ModeDay
            "[ACTION:MODE_NIGHT]" in text -> TessaAction.ModeNight
            "[ACTION:MEDIA_PLAY_PAUSE]" in text -> TessaAction.MediaPlayPause
            "[ACTION:MEDIA_NEXT]" in text -> TessaAction.MediaNext
            "[ACTION:MEDIA_PREV]" in text -> TessaAction.MediaPrev
            else -> TessaAction.None
        }
    }

    private fun stripActionTag(text: String): String {
        return text.replace(Regex("""\[(ACTION|NAV):[^\]]+\]"""), "").trim()
    }
}
