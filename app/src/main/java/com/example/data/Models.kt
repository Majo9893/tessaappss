package com.example.data

import android.graphics.drawable.Drawable

enum class LauncherThemePreset(val labelCs: String) {
    DEEP_NAVY("Tmavě modrý"),
    HOLO_CYAN("Holo Cyan"),
    AMBER_NIGHT("Noční jantar"),
    SKODA_EMERALD("Škoda zelený")
}

enum class DayNightMode(val labelCs: String) {
    NIGHT("Noc"),
    DAY("Den"),
    AUTO("Auto (čas)")
}

enum class CenterStageMode(val labelCs: String) {
    KNIGHT_RIDER_360("360° Scan"),
    GPS_DRIVE_RADAR("GPS Jízda")
}

enum class IconShapePreset(val labelCs: String) {
    HEX_HUD("HUD Úhel"),
    ROUNDED("Zaoblené"),
    CIRCLE("Kruh")
}

enum class NavigationMode(val labelCs: String, val shortLabelCs: String) {
    HOLO_GPS_3D("3D Holografická (GPS)", "3D GPS"),
    GOOGLE_MAPS("Google Mapy", "Google")
}

enum class TessaAiVoice(val apiName: String, val labelCs: String, val descCs: String) {
    AOEDE("Aoede", "Aoede", "Teplý přirozený ženský hlas"),
    KORE("Kore", "Kore", "Jasný energický ženský hlas"),
    LEDA("Leda", "Leda", "Jemný klidný ženský hlas"),
    ZEPHYR("Zephyr", "Zephyr", "Moderní hlas (styl Siri/Gemini)")
}

// Engine telemetry widgets (used on OBD2 · 360° diagnostic screen)
enum class HudWidgetType(val labelCs: String, val unit: String) {
    RPM("OTÁČKY", "ot/min"),
    COOLANT("TEPLOTA", "°C"),
    BATTERY("BATERIE", "V"),
    FUEL("PALIVO", "%"),
    TRIP_KM("TRASA", "km"),
    ENGINE_LOAD("ZÁTĚŽ", "%"),
    COMPASS("KURZ", "°"),
    INTAKE_TEMP("SÁNÍ", "°C")
}

// Radio-tailored widgets shown at the BOTTOM of the main Home screen per user request
enum class RadioWidgetType(val labelCs: String, val subtitleCs: String) {
    FM_TUNER("FM Rádio", "Tuner Podofo"),
    BLUETOOTH("BT Audio", "Hudba / A2DP"),
    USB_DISK("USB / Disk", "MP3 soubory"),
    YOUTUBE("YouTube", "Hudba & Video"),
    NAVIGATION("Navigace", "GPS Mapy"),
    DSP_EQ("DSP EQ", "Ekvalizér"),
    VOLUME_CTRL("Hlasitost", "Ovládání"),
    APPS_DRAWER("Aplikace", "Vše v rádiu")
}

enum class AudioSourceType(val labelCs: String) {
    FM_RADIO("FM Rádio"),
    USB_MP3("USB / Disk"),
    BLUETOOTH("BT Hudba"),
    YOUTUBE("YouTube")
}

enum class AudioLibrarySource(val labelCs: String) {
    PLAYLIST("Playlist"),
    DISK("Disk"),
    USB("USB"),
    SD_CARD("SD karta")
}

enum class EqPreset(val labelCs: String, val bandsDb: List<Int>) {
    NORMAL("Normal", listOf(0, 0, 0, 0, 0)),
    USER("User", listOf(6, 4, 1, 3, 5)),
    BASS_BOOST("Basy+", listOf(8, 5, 0, 2, 4)),
    JAZZ("Jazz", listOf(4, 2, 0, 3, 5)),
    POP("Pop", listOf(2, 5, 3, 2, 4)),
    CLASSICAL("Vážná", listOf(3, 1, 0, 2, 4)),
    ROCK("Rock", listOf(6, 3, -1, 4, 6)),
    NEWS("Novinky", listOf(-2, 2, 5, 3, -1)),
    URBAN("Městský", listOf(5, 3, 0, 2, 4)),
    TECHNO("Techno", listOf(7, 4, -1, 3, 6))
}

enum class DspSubTab(val labelCs: String) {
    EQ("Eqvalizér"),
    ZONE("Zóna"),
    SURROUND("Surround"),
    BASS_BOOST("Bass Boost"),
    BASS_FILTER("Filtr")
}

enum class SurroundPreset(
    val labelCs: String,
    val flMs: Float,
    val frMs: Float,
    val rlMs: Float,
    val rrMs: Float,
    val subMs: Float,
    val balX: Float,
    val fadY: Float
) {
    FULL_CAR("Full car mode", 2.5f, 0.5f, 1.5f, 1.2f, 1.2f, 0f, 0f),
    DRIVER("Driver mode", 0.0f, 1.8f, 1.4f, 2.2f, 1.6f, -0.55f, 0.50f),
    COPILOT("Copilot mode", 1.8f, 0.0f, 2.2f, 1.4f, 1.6f, 0.55f, 0.50f),
    PASSENGER_1("Passenger mode1", 2.0f, 2.2f, 0.4f, 1.6f, 0.8f, -0.45f, -0.60f),
    PASSENGER_2("Passenger mode2", 2.2f, 2.0f, 1.6f, 0.4f, 0.8f, 0.45f, -0.60f),
    CUSTOM_OCTAVIA("Custom Octavia 1", 2.5f, 0.5f, 1.5f, 1.2f, 1.2f, -0.10f, 0.15f)
}

enum class SpeedLimitZone(val limitKmh: Int, val labelCs: String) {
    AUTO(0, "AUTO"),
    CITY(50, "OBEC"),
    OUTSIDE(90, "MIMO"),
    HIGHWAY(130, "DÁLNICE")
}

data class EqBandInfo(
    val index: Int,
    val label: String,
    val levelDb: Int // -12..+12 dB
)

data class RadioStation(
    val frequencyMhz: Float,
    val name: String,
    val programText: String
)

val DEFAULT_RADIO_STATIONS = listOf(
    RadioStation(101.4f, "Hitrádio", "FM 101.4 MHz · Hity, které milujete"),
    RadioStation(89.5f, "Radiožurnál", "FM 89.5 MHz · Zprávy a doprava"),
    RadioStation(94.1f, "Frekvence 1", "FM 94.1 MHz · Hudba a humor"),
    RadioStation(97.2f, "Evropa 2", "FM 97.2 MHz · Maxxximum muziky"),
    RadioStation(102.9f, "Rádio Impuls", "FM 102.9 MHz · Česká jednička"),
    RadioStation(91.9f, "Radio Beat", "FM 91.9 MHz · První rockové rádio")
)

data class MediaState(
    val source: AudioSourceType = AudioSourceType.FM_RADIO,
    val stationIndex: Int = 0,
    val customFrequency: Float = 101.4f,
    val title: String = "Hitrádio",
    val subtitle: String = "FM 101.4 MHz · Rádio Podofo",
    val isPlaying: Boolean = true,
    val volumePercent: Int = 60,
    val isMuted: Boolean = false,
    val eqPreset: EqPreset = EqPreset.ROCK,
    val eqBands: List<EqBandInfo> = listOf(
        EqBandInfo(0, "60Hz", 6),
        EqBandInfo(1, "230Hz", 3),
        EqBandInfo(2, "910Hz", -1),
        EqBandInfo(3, "3.6kHz", 4),
        EqBandInfo(4, "14kHz", 6)
    ),
    val hardwareEqAttached: Boolean = false,
    val loudnessEnabled: Boolean = false,
    val dspStatusLabel: String = "DSP připraven",
    val balanceX: Float = 0f, // -1f = Left, +1f = Right
    val faderY: Float = 0f,   // -1f = Rear, +1f = Front
    val mutedSpeakers: Set<SpeakerZone> = emptySet(),
    val surroundPreset: SurroundPreset = SurroundPreset.CUSTOM_OCTAVIA,
    val delayFlMs: Float = 2.5f,
    val delayFrMs: Float = 0.5f,
    val delayRlMs: Float = 1.5f,
    val delayRrMs: Float = 1.2f,
    val delaySubMs: Float = 1.2f,
    val bassBoostFrontDb: Int = 6,
    val bassBoostRearDb: Int = 8,
    val bassBoostFrontHz: Int = 100,
    val bassBoostRearHz: Int = 125,
    val subGainDb: Int = 6,
    val subFreqHz: Int = 80,
    val hpfFrontHz: Int = 80,
    val hpfRearHz: Int = 100
)

enum class SpeakerZone(val shortLabel: String, val labelCs: String, val targetX: Float, val targetY: Float) {
    FRONT_LEFT("LP", "Levý přední", -0.65f, 0.65f),
    FRONT_RIGHT("PP", "Pravý přední", 0.65f, 0.65f),
    REAR_LEFT("LZ", "Levý zadní", -0.65f, -0.65f),
    REAR_RIGHT("PZ", "Pravý zadní", 0.65f, -0.65f)
}

enum class ObdConnectionStatus(val labelCs: String) {
    DISCONNECTED("Odpojeno"),
    CONNECTING("Připojování..."),
    CONNECTED("ELM327 OK"),
    ERROR("Chyba spojení"),
    DEMO_PREVIEW("Ukázková telemetrie")
}

data class BluetoothDeviceInfo(
    val name: String,
    val address: String
)

data class GpsPoint(
    val latitude: Double,
    val longitude: Double
)

data class TelemetryState(
    val gpsSpeedKmh: Float = 0f,
    val gpsConnected: Boolean = false,
    val gpsAccuracyMeters: Float? = null,
    val bearingDegrees: Float = 0f,
    val altitudeMeters: Double? = null,
    val tripDistanceKm: Float = 0f,
    val tripDurationMinutes: Int = 0,
    val gpsTrack: List<GpsPoint> = emptyList(),
    val latitude: Double? = null,
    val longitude: Double? = null,
    // OBD2 fields (shown on OBD2 · 360° diagnostic screen)
    val obdStatus: ObdConnectionStatus = ObdConnectionStatus.DISCONNECTED,
    val obdMessage: String = "Vyberte spárovaný adaptér ELM327 vpravo nebo v nastavení",
    val obdDeviceName: String = "",
    val obdSpeedKmh: Int? = null,
    val rpm: Int? = null,
    val coolantTempC: Int? = null,
    val batteryVoltage: Float? = null,
    val fuelPercent: Int? = null,
    val engineLoadPercent: Int? = null,
    val intakeTempC: Int? = null,
    val faultCodes: List<String> = emptyList(),
    val isDemoPreview: Boolean = false
) {
    val activeSpeedKmh: Int
        get() = if (gpsConnected || gpsSpeedKmh > 0.5f) {
            gpsSpeedKmh.toInt()
        } else {
            obdSpeedKmh ?: 0
        }

    val compassDirectionCs: String
        get() {
            val dirs = arrayOf("S", "SV", "V", "JV", "J", "JZ", "Z", "SZ")
            val index = (((bearingDegrees % 360f) + 360f) % 360f / 45f).toInt() % 8
            return dirs[index]
        }
}

data class VoiceOption(
    val name: String,
    val displayLabel: String,
    val languageTag: String,
    val isCzech: Boolean
)

data class ChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val actionHint: String? = null
)

sealed interface TessaUiState {
    data object Idle : TessaUiState
    data object Listening : TessaUiState
    data object Thinking : TessaUiState
    data class Streaming(val partialText: String) : TessaUiState
    data class Speaking(val text: String) : TessaUiState
    data class Error(val message: String) : TessaUiState
}

data class InstalledAppInfo(
    val label: String,
    val packageName: String,
    val icon: Drawable?,
    val category: AppCategory
)

enum class AppCategory(val labelCs: String) {
    NAV("Navigace"),
    MEDIA("Hudba & Rádio"),
    CAR("Auto & OBD"),
    ALL("Ostatní")
}

data class LauncherSettings(
    val themePreset: LauncherThemePreset = LauncherThemePreset.DEEP_NAVY,
    val dayNightMode: DayNightMode = DayNightMode.NIGHT,
    val centerStageMode: CenterStageMode = CenterStageMode.KNIGHT_RIDER_360,
    val iconShape: IconShapePreset = IconShapePreset.HEX_HUD,
    val activeRadioWidgets: List<RadioWidgetType> = listOf(
        RadioWidgetType.FM_TUNER,
        RadioWidgetType.USB_DISK,
        RadioWidgetType.BLUETOOTH,
        RadioWidgetType.YOUTUBE,
        RadioWidgetType.NAVIGATION,
        RadioWidgetType.DSP_EQ
    ),
    val selectedVoiceName: String = "",
    val voicePitch: Float = 1.05f,
    val voiceRate: Float = 1.0f,
    val wakeWordEnabled: Boolean = true,
    val continuousListenEnabled: Boolean = false,
    val autoStartEnabled: Boolean = true,
    val minimalistDrivingMode: Boolean = false,
    val lastObdAddress: String = "",
    val voiceProfilePhrase: String = "",
    val voiceProfileSavedAt: String = "",
    val hasVoiceSampleFile: Boolean = false,
    // Vehicle profile & editable notes for 360° body hotspots
    val vehicleModel: String = "Škoda Octavia Mk1 (1U)",
    val vehicleEngine: String = "1.9 TDI 66 kW (AGR / ALH)",
    val vehiclePlate: String = "",
    val vehicleVin: String = "",
    val vehicleOdometerKm: String = "",
    val maintenanceOilKm: String = "",
    val maintenanceStkDate: String = "",
    val noteFrontEngine: String = "Kontrola oleje, turba a chladicí kapaliny",
    val noteSideChassis: String = "Kontrola brzd, tlumičů a tlaku v pneu",
    val noteRearTrunk: String = "Rezerva, nářadí, subwoofer 2×300 mm",
    val noteInterior: String = "Podofo 1024×600, DSP EQ, OBD2 ELM327",
    // Custom Podofo radio software package names per audio source
    val customFmPkg: String = "",
    val customUsbPkg: String = "",
    val customBtPkg: String = "",
    val customYtPkg: String = "",
    // Navigation source & Tessa neural female AI voice settings
    val navigationMode: NavigationMode = NavigationMode.HOLO_GPS_3D,
    val tessaAiVoice: TessaAiVoice = TessaAiVoice.AOEDE,
    val useNeuralAiVoice: Boolean = true,
    // Podofo head-unit feature toggles ("Vlastnosti" checklist)
    val featMediasEnabled: Boolean = true,
    val featSpeedEffectEnabled: Boolean = true,
    val featAdasEnabled: Boolean = true,
    val featTpmsEnabled: Boolean = true,
    val featSpeedTextEnabled: Boolean = true,
    val featUserEnabled: Boolean = true,
    val featTimeEnabled: Boolean = true,
    // Individual per-component notes for Motor, Podvozek, Interiér, Karoserie hologram pins
    val partNotes: Map<String, String> = emptyMap(),
    // Per-source remembered DSP preset and volume percent (keyed by AudioSourceType.name)
    val perSourceEqPresets: Map<String, String> = emptyMap(),
    val perSourceVolumes: Map<String, Int> = emptyMap(),
    // Proactive voice warnings from Tessa for real OBD2 coolant temp and battery voltage
    val proactiveAlertsEnabled: Boolean = true
)

data class ObdFaultHistoryEntry(
    val code: String,
    val descriptionCs: String,
    val timestampText: String,
    val statusLabelCs: String, // "Detekováno" | "Smazáno"
    val timestampMs: Long
)

data class TripLogEntry(
    val id: Long,
    val dateText: String,
    val distanceKm: Float,
    val durationMinutes: Int,
    val avgSpeedKmh: Int,
    val maxSpeedKmh: Int,
    val timestampMs: Long
)

data class SavedNavPin(
    val id: String,
    val label: String,
    val kind: String, // "home" | "work" | "custom"
    val lat: Double,
    val lon: Double
)

data class ServiceBookEntry(
    val id: Long,
    val partKey: String,
    val partLabelCs: String,
    val dateText: String,
    val odometerKm: String,
    val description: String,
    val costCzk: String,
    val nextServiceNote: String,
    val timestampMs: Long
)

data class LocalAudioTrack(
    val uriString: String,
    val title: String,
    val subtitle: String = "Disk rádia",
    val durationMs: Long = 0L,
    val source: AudioLibrarySource = AudioLibrarySource.DISK
)
