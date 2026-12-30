package com.example.services

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val TAG = "WeatherRepository"

enum class WeatherConditionKind {
    CLEAR,
    CLOUDY,
    RAIN,
    SNOW,
    STORM,
    FOG,
    UNKNOWN
}

data class WeatherState(
    val tempC: Int? = null,
    val conditionCs: String = "Počasí",
    val kind: WeatherConditionKind = WeatherConditionKind.UNKNOWN,
    val isLoaded: Boolean = false
)

/**
 * Fetches real live weather from Open-Meteo (zero API key required) based on real GPS coordinates.
 */
class WeatherRepository {
    private val _weather = MutableStateFlow(WeatherState())
    val weather: StateFlow<WeatherState> = _weather.asStateFlow()

    private var lastFetchMs = 0L
    private var lastLat = Double.NaN
    private var lastLon = Double.NaN

    suspend fun refreshIfNeeded(lat: Double, lon: Double) {
        val now = System.currentTimeMillis()
        val moved = lastLat.isNaN() ||
            kotlin.math.abs(lat - lastLat) > 0.03 ||
            kotlin.math.abs(lon - lastLon) > 0.03
        if (!moved && now - lastFetchMs < 10 * 60_000L && _weather.value.isLoaded) return

        val fetched = withContext(Dispatchers.IO) {
            fetchFromOpenMeteo(lat, lon)
        }
        if (fetched != null) {
            lastFetchMs = now
            lastLat = lat
            lastLon = lon
            _weather.value = fetched
        }
    }

    private fun fetchFromOpenMeteo(lat: Double, lon: Double): WeatherState? {
        val endpoint = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code&timezone=auto"
        var conn: HttpURLConnection? = null
        return runCatching {
            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6_000
                readTimeout = 6_000
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val current = JSONObject(body).getJSONObject("current")
            val temp = current.getDouble("temperature_2m").toInt()
            val code = current.getInt("weather_code")
            val (label, kind) = decodeWmoCode(code)
            WeatherState(
                tempC = temp,
                conditionCs = label,
                kind = kind,
                isLoaded = true
            )
        }.onFailure { e ->
            Log.w(TAG, "Weather fetch failed: ${e.message}")
        }.also {
            conn?.disconnect()
        }.getOrNull()
    }

    private fun decodeWmoCode(code: Int): Pair<String, WeatherConditionKind> = when (code) {
        0 -> "Jasno" to WeatherConditionKind.CLEAR
        1, 2 -> "Polojasno" to WeatherConditionKind.CLOUDY
        3 -> "Zataženo" to WeatherConditionKind.CLOUDY
        45, 48 -> "Mlha" to WeatherConditionKind.FOG
        51, 53, 55, 61, 63, 65, 80, 81, 82 -> "Déšť" to WeatherConditionKind.RAIN
        71, 73, 75, 77, 85, 86 -> "Sníh" to WeatherConditionKind.SNOW
        95, 96, 99 -> "Bouřka" to WeatherConditionKind.STORM
        else -> "Aktuálně" to WeatherConditionKind.UNKNOWN
    }
}
