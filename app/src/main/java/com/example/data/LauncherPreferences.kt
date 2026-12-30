package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.launcherDataStore by preferencesDataStore(name = "octahud_preferences")

class LauncherPreferences(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_preset")
        val DAY_NIGHT = stringPreferencesKey("day_night_mode")
        val CENTER_MODE = stringPreferencesKey("center_stage_mode")
        val ICON_SHAPE = stringPreferencesKey("icon_shape_preset")
        val RADIO_WIDGETS = stringPreferencesKey("active_radio_widgets")
        val SELECTED_VOICE = stringPreferencesKey("selected_voice_name")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val VOICE_RATE = floatPreferencesKey("voice_rate")
        val WAKE_WORD = booleanPreferencesKey("wake_word_enabled")
        val CONTINUOUS_LISTEN = booleanPreferencesKey("continuous_listen_enabled")
        val AUTO_START = booleanPreferencesKey("auto_start_enabled")
        val MINIMALIST = booleanPreferencesKey("minimalist_driving_mode")
        val LAST_OBD_ADDR = stringPreferencesKey("last_obd_address")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val BALANCE_X = floatPreferencesKey("sound_balance_x")
        val FADER_Y = floatPreferencesKey("sound_fader_y")
        val VOICE_PROFILE_PHRASE = stringPreferencesKey("voice_profile_phrase")
        val VOICE_PROFILE_DATE = stringPreferencesKey("voice_profile_date")
        val VOICE_SAMPLE_SAVED = booleanPreferencesKey("voice_sample_saved")
        val VEHICLE_MODEL = stringPreferencesKey("vehicle_model")
        val VEHICLE_ENGINE = stringPreferencesKey("vehicle_engine")
        val VEHICLE_PLATE = stringPreferencesKey("vehicle_plate")
        val VEHICLE_VIN = stringPreferencesKey("vehicle_vin")
        val VEHICLE_ODO = stringPreferencesKey("vehicle_odo_km")
        val MAINT_OIL = stringPreferencesKey("maint_oil_km")
        val MAINT_STK = stringPreferencesKey("maint_stk_date")
        val NOTE_FRONT = stringPreferencesKey("note_front_engine")
        val NOTE_SIDE = stringPreferencesKey("note_side_chassis")
        val NOTE_REAR = stringPreferencesKey("note_rear_trunk")
        val NOTE_INTERIOR = stringPreferencesKey("note_interior")
        val PKG_FM = stringPreferencesKey("custom_pkg_fm")
        val PKG_USB = stringPreferencesKey("custom_pkg_usb")
        val PKG_BT = stringPreferencesKey("custom_pkg_bt")
        val PKG_YT = stringPreferencesKey("custom_pkg_yt")
        val NAV_MODE = stringPreferencesKey("navigation_mode")
        val TESSA_AI_VOICE = stringPreferencesKey("tessa_ai_voice")
        val USE_NEURAL_AI_VOICE = booleanPreferencesKey("use_neural_ai_voice")
        val FEAT_MEDIAS = booleanPreferencesKey("feat_medias")
        val FEAT_SPEED_EFFECT = booleanPreferencesKey("feat_speed_effect")
        val FEAT_ADAS = booleanPreferencesKey("feat_adas")
        val FEAT_TPMS = booleanPreferencesKey("feat_tpms")
        val FEAT_SPEED_TEXT = booleanPreferencesKey("feat_speed_text")
        val FEAT_USER = booleanPreferencesKey("feat_user")
        val FEAT_TIME = booleanPreferencesKey("feat_time")
        val DSP_LOUDNESS = booleanPreferencesKey("dsp_loudness")
        val PART_NOTES_JSON = stringPreferencesKey("vehicle_part_notes_json")
        val PER_SOURCE_EQ_JSON = stringPreferencesKey("per_source_eq_json")
        val PER_SOURCE_VOL_JSON = stringPreferencesKey("per_source_vol_json")
        val OBD_FAULT_HISTORY_JSON = stringPreferencesKey("obd_fault_history_json")
        val PROACTIVE_ALERTS = booleanPreferencesKey("proactive_alerts_enabled")
        val TRIP_HISTORY_JSON = stringPreferencesKey("trip_history_json")
        val SAVED_NAV_PINS_JSON = stringPreferencesKey("saved_nav_pins_json")
        val SERVICE_BOOK_JSON = stringPreferencesKey("service_book_json")
    }

    val defaultRadioWidgets = listOf(
        RadioWidgetType.FM_TUNER,
        RadioWidgetType.USB_DISK,
        RadioWidgetType.BLUETOOTH,
        RadioWidgetType.YOUTUBE,
        RadioWidgetType.NAVIGATION,
        RadioWidgetType.DSP_EQ
    )

    val settingsFlow: Flow<LauncherSettings> = context.launcherDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME]?.let { runCatching { LauncherThemePreset.valueOf(it) }.getOrNull() }
            ?: LauncherThemePreset.DEEP_NAVY
        val dayNight = prefs[Keys.DAY_NIGHT]?.let { runCatching { DayNightMode.valueOf(it) }.getOrNull() }
            ?: DayNightMode.NIGHT
        val centerMode = prefs[Keys.CENTER_MODE]?.let { runCatching { CenterStageMode.valueOf(it) }.getOrNull() }
            ?: CenterStageMode.KNIGHT_RIDER_360
        val iconShape = prefs[Keys.ICON_SHAPE]?.let { runCatching { IconShapePreset.valueOf(it) }.getOrNull() }
            ?: IconShapePreset.HEX_HUD
        val widgetStr = prefs[Keys.RADIO_WIDGETS]
        val widgets = if (widgetStr.isNullOrBlank()) {
            defaultRadioWidgets
        } else {
            widgetStr.split(",").mapNotNull { name ->
                runCatching { RadioWidgetType.valueOf(name) }.getOrNull()
            }.ifEmpty { defaultRadioWidgets }
        }
        LauncherSettings(
            themePreset = theme,
            dayNightMode = dayNight,
            centerStageMode = centerMode,
            iconShape = iconShape,
            activeRadioWidgets = widgets,
            selectedVoiceName = prefs[Keys.SELECTED_VOICE].orEmpty(),
            voicePitch = prefs[Keys.VOICE_PITCH] ?: 1.05f,
            voiceRate = prefs[Keys.VOICE_RATE] ?: 1.0f,
            wakeWordEnabled = prefs[Keys.WAKE_WORD] ?: true,
            continuousListenEnabled = prefs[Keys.CONTINUOUS_LISTEN] ?: false,
            autoStartEnabled = prefs[Keys.AUTO_START] ?: true,
            minimalistDrivingMode = prefs[Keys.MINIMALIST] ?: false,
            lastObdAddress = prefs[Keys.LAST_OBD_ADDR].orEmpty(),
            voiceProfilePhrase = prefs[Keys.VOICE_PROFILE_PHRASE].orEmpty(),
            voiceProfileSavedAt = prefs[Keys.VOICE_PROFILE_DATE].orEmpty(),
            hasVoiceSampleFile = prefs[Keys.VOICE_SAMPLE_SAVED] ?: false,
            vehicleModel = prefs[Keys.VEHICLE_MODEL] ?: "Škoda Octavia Mk1 (1U)",
            vehicleEngine = prefs[Keys.VEHICLE_ENGINE] ?: "1.9 TDI 66 kW (AGR / ALH)",
            vehiclePlate = prefs[Keys.VEHICLE_PLATE].orEmpty(),
            vehicleVin = prefs[Keys.VEHICLE_VIN].orEmpty(),
            vehicleOdometerKm = prefs[Keys.VEHICLE_ODO].orEmpty(),
            maintenanceOilKm = prefs[Keys.MAINT_OIL].orEmpty(),
            maintenanceStkDate = prefs[Keys.MAINT_STK].orEmpty(),
            noteFrontEngine = prefs[Keys.NOTE_FRONT] ?: "Kontrola oleje, turba a chladicí kapaliny",
            noteSideChassis = prefs[Keys.NOTE_SIDE] ?: "Kontrola brzd, tlumičů a tlaku v pneu",
            noteRearTrunk = prefs[Keys.NOTE_REAR] ?: "Rezerva, nářadí, subwoofer 2×300 mm",
            noteInterior = prefs[Keys.NOTE_INTERIOR] ?: "Podofo 1024×600, DSP EQ, OBD2 ELM327",
            customFmPkg = prefs[Keys.PKG_FM].orEmpty(),
            customUsbPkg = prefs[Keys.PKG_USB].orEmpty(),
            customBtPkg = prefs[Keys.PKG_BT].orEmpty(),
            customYtPkg = prefs[Keys.PKG_YT].orEmpty(),
            navigationMode = prefs[Keys.NAV_MODE]?.let {
                runCatching { NavigationMode.valueOf(it) }.getOrNull()
            } ?: NavigationMode.HOLO_GPS_3D,
            tessaAiVoice = prefs[Keys.TESSA_AI_VOICE]?.let {
                runCatching { TessaAiVoice.valueOf(it) }.getOrNull()
            } ?: TessaAiVoice.AOEDE,
            useNeuralAiVoice = prefs[Keys.USE_NEURAL_AI_VOICE] ?: true,
            featMediasEnabled = prefs[Keys.FEAT_MEDIAS] ?: true,
            featSpeedEffectEnabled = prefs[Keys.FEAT_SPEED_EFFECT] ?: true,
            featAdasEnabled = prefs[Keys.FEAT_ADAS] ?: true,
            featTpmsEnabled = prefs[Keys.FEAT_TPMS] ?: true,
            featSpeedTextEnabled = prefs[Keys.FEAT_SPEED_TEXT] ?: true,
            featUserEnabled = prefs[Keys.FEAT_USER] ?: true,
            featTimeEnabled = prefs[Keys.FEAT_TIME] ?: true,
            partNotes = parsePartNotes(prefs[Keys.PART_NOTES_JSON]),
            perSourceEqPresets = parseStringMap(prefs[Keys.PER_SOURCE_EQ_JSON]),
            perSourceVolumes = parseIntMap(prefs[Keys.PER_SOURCE_VOL_JSON]),
            proactiveAlertsEnabled = prefs[Keys.PROACTIVE_ALERTS] ?: true
        )
    }

    val faultHistoryFlow: Flow<List<ObdFaultHistoryEntry>> = context.launcherDataStore.data.map { prefs ->
        parseFaultHistory(prefs[Keys.OBD_FAULT_HISTORY_JSON])
    }.distinctUntilChanged()

    val tripHistoryFlow: Flow<List<TripLogEntry>> = context.launcherDataStore.data.map { prefs ->
        parseTripHistory(prefs[Keys.TRIP_HISTORY_JSON])
    }.distinctUntilChanged()

    val savedNavPinsFlow: Flow<List<SavedNavPin>> = context.launcherDataStore.data.map { prefs ->
        parseSavedNavPins(prefs[Keys.SAVED_NAV_PINS_JSON])
    }.distinctUntilChanged()

    val serviceBookFlow: Flow<List<ServiceBookEntry>> = context.launcherDataStore.data.map { prefs ->
        parseServiceBook(prefs[Keys.SERVICE_BOOK_JSON])
    }.distinctUntilChanged()

    val eqPresetFlow: Flow<EqPreset> = context.launcherDataStore.data.map { prefs ->
        prefs[Keys.EQ_PRESET]?.let { runCatching { EqPreset.valueOf(it) }.getOrNull() }
            ?: EqPreset.ROCK
    }.distinctUntilChanged()

    val loudnessFlow: Flow<Boolean> = context.launcherDataStore.data.map { prefs ->
        prefs[Keys.DSP_LOUDNESS] ?: false
    }.distinctUntilChanged()

    val soundStageFlow: Flow<Pair<Float, Float>> = context.launcherDataStore.data.map { prefs ->
        val x = (prefs[Keys.BALANCE_X] ?: 0f).coerceIn(-1f, 1f)
        val y = (prefs[Keys.FADER_Y] ?: 0f).coerceIn(-1f, 1f)
        x to y
    }.distinctUntilChanged()

    suspend fun setTheme(preset: LauncherThemePreset) {
        context.launcherDataStore.edit { it[Keys.THEME] = preset.name }
    }

    suspend fun setDayNight(mode: DayNightMode) {
        context.launcherDataStore.edit { it[Keys.DAY_NIGHT] = mode.name }
    }

    suspend fun setCenterStageMode(mode: CenterStageMode) {
        context.launcherDataStore.edit { it[Keys.CENTER_MODE] = mode.name }
    }

    suspend fun setIconShape(shape: IconShapePreset) {
        context.launcherDataStore.edit { it[Keys.ICON_SHAPE] = shape.name }
    }

    suspend fun setActiveRadioWidgets(widgets: List<RadioWidgetType>) {
        context.launcherDataStore.edit {
            it[Keys.RADIO_WIDGETS] = widgets.joinToString(",") { w -> w.name }
        }
    }

    suspend fun setVoice(name: String, pitch: Float, rate: Float) {
        context.launcherDataStore.edit {
            it[Keys.SELECTED_VOICE] = name
            it[Keys.VOICE_PITCH] = pitch
            it[Keys.VOICE_RATE] = rate
        }
    }

    suspend fun setWakeWord(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.WAKE_WORD] = enabled }
    }

    suspend fun setContinuousListen(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.CONTINUOUS_LISTEN] = enabled }
    }

    suspend fun setAutoStart(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.AUTO_START] = enabled }
    }

    suspend fun setMinimalistMode(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.MINIMALIST] = enabled }
    }

    suspend fun setLastObdAddress(address: String) {
        context.launcherDataStore.edit { it[Keys.LAST_OBD_ADDR] = address }
    }

    suspend fun setEqPreset(preset: EqPreset) {
        context.launcherDataStore.edit { it[Keys.EQ_PRESET] = preset.name }
    }

    suspend fun setSoundStage(balanceX: Float, faderY: Float) {
        context.launcherDataStore.edit {
            it[Keys.BALANCE_X] = balanceX.coerceIn(-1f, 1f)
            it[Keys.FADER_Y] = faderY.coerceIn(-1f, 1f)
        }
    }

    suspend fun setVoiceProfile(phrase: String, savedAt: String, hasSample: Boolean) {
        context.launcherDataStore.edit {
            it[Keys.VOICE_PROFILE_PHRASE] = phrase
            it[Keys.VOICE_PROFILE_DATE] = savedAt
            it[Keys.VOICE_SAMPLE_SAVED] = hasSample
        }
    }

    suspend fun setVehicleInfo(
        model: String,
        engine: String,
        plate: String,
        vin: String,
        odometerKm: String,
        oilKm: String,
        stkDate: String
    ) {
        context.launcherDataStore.edit {
            it[Keys.VEHICLE_MODEL] = model.trim()
            it[Keys.VEHICLE_ENGINE] = engine.trim()
            it[Keys.VEHICLE_PLATE] = plate.trim()
            it[Keys.VEHICLE_VIN] = vin.trim()
            it[Keys.VEHICLE_ODO] = odometerKm.trim()
            it[Keys.MAINT_OIL] = oilKm.trim()
            it[Keys.MAINT_STK] = stkDate.trim()
        }
    }

    suspend fun setBodyNote(zone: String, note: String) {
        context.launcherDataStore.edit {
            when (zone) {
                "front" -> it[Keys.NOTE_FRONT] = note.trim()
                "side" -> it[Keys.NOTE_SIDE] = note.trim()
                "rear" -> it[Keys.NOTE_REAR] = note.trim()
                "interior" -> it[Keys.NOTE_INTERIOR] = note.trim()
            }
        }
    }

    suspend fun setCustomRadioPackages(fm: String, usb: String, bt: String, yt: String) {
        context.launcherDataStore.edit {
            it[Keys.PKG_FM] = fm.trim()
            it[Keys.PKG_USB] = usb.trim()
            it[Keys.PKG_BT] = bt.trim()
            it[Keys.PKG_YT] = yt.trim()
        }
    }

    suspend fun setNavigationMode(mode: NavigationMode) {
        context.launcherDataStore.edit { it[Keys.NAV_MODE] = mode.name }
    }

    suspend fun setTessaAiVoice(voice: TessaAiVoice) {
        context.launcherDataStore.edit { it[Keys.TESSA_AI_VOICE] = voice.name }
    }

    suspend fun setUseNeuralAiVoice(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.USE_NEURAL_AI_VOICE] = enabled }
    }

    suspend fun setLoudness(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.DSP_LOUDNESS] = enabled }
    }

    suspend fun setFeatureToggle(key: String, enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            when (key) {
                "medias" -> prefs[Keys.FEAT_MEDIAS] = enabled
                "speed_effect" -> prefs[Keys.FEAT_SPEED_EFFECT] = enabled
                "adas" -> prefs[Keys.FEAT_ADAS] = enabled
                "tpms" -> prefs[Keys.FEAT_TPMS] = enabled
                "speed_text" -> prefs[Keys.FEAT_SPEED_TEXT] = enabled
                "user" -> prefs[Keys.FEAT_USER] = enabled
                "time" -> prefs[Keys.FEAT_TIME] = enabled
            }
        }
    }

    suspend fun setPartNote(partKey: String, note: String) {
        context.launcherDataStore.edit { prefs ->
            val current = parsePartNotes(prefs[Keys.PART_NOTES_JSON]).toMutableMap()
            current[partKey] = note.trim()
            val obj = JSONObject()
            current.forEach { (k, v) -> obj.put(k, v) }
            prefs[Keys.PART_NOTES_JSON] = obj.toString()
        }
    }

    suspend fun setProactiveAlertsEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.PROACTIVE_ALERTS] = enabled }
    }

    suspend fun setSourceEqPreset(source: AudioSourceType, preset: EqPreset) {
        context.launcherDataStore.edit { prefs ->
            val current = parseStringMap(prefs[Keys.PER_SOURCE_EQ_JSON]).toMutableMap()
            current[source.name] = preset.name
            val obj = JSONObject()
            current.forEach { (k, v) -> obj.put(k, v) }
            prefs[Keys.PER_SOURCE_EQ_JSON] = obj.toString()
            prefs[Keys.EQ_PRESET] = preset.name
        }
    }

    suspend fun setSourceVolume(source: AudioSourceType, volumePercent: Int) {
        val clamped = volumePercent.coerceIn(0, 100)
        context.launcherDataStore.edit { prefs ->
            val current = parseIntMap(prefs[Keys.PER_SOURCE_VOL_JSON]).toMutableMap()
            current[source.name] = clamped
            val obj = JSONObject()
            current.forEach { (k, v) -> obj.put(k, v) }
            prefs[Keys.PER_SOURCE_VOL_JSON] = obj.toString()
        }
    }

    suspend fun appendFaultHistory(entries: List<ObdFaultHistoryEntry>) {
        if (entries.isEmpty()) return
        context.launcherDataStore.edit { prefs ->
            val existing = parseFaultHistory(prefs[Keys.OBD_FAULT_HISTORY_JSON])
            val merged = (entries + existing).take(50)
            val arr = JSONArray()
            merged.forEach { entry ->
                arr.put(
                    JSONObject().apply {
                        put("c", entry.code)
                        put("d", entry.descriptionCs)
                        put("t", entry.timestampText)
                        put("s", entry.statusLabelCs)
                        put("ms", entry.timestampMs)
                    }
                )
            }
            prefs[Keys.OBD_FAULT_HISTORY_JSON] = arr.toString()
        }
    }

    suspend fun clearFaultHistory() {
        context.launcherDataStore.edit { it.remove(Keys.OBD_FAULT_HISTORY_JSON) }
    }

    suspend fun appendTripEntry(entry: TripLogEntry) {
        context.launcherDataStore.edit { prefs ->
            val existing = parseTripHistory(prefs[Keys.TRIP_HISTORY_JSON])
            val merged = (listOf(entry) + existing).take(40)
            val arr = JSONArray()
            merged.forEach { t ->
                arr.put(
                    JSONObject().apply {
                        put("id", t.id)
                        put("dt", t.dateText)
                        put("km", t.distanceKm.toDouble())
                        put("min", t.durationMinutes)
                        put("avg", t.avgSpeedKmh)
                        put("max", t.maxSpeedKmh)
                        put("ms", t.timestampMs)
                    }
                )
            }
            prefs[Keys.TRIP_HISTORY_JSON] = arr.toString()
        }
    }

    suspend fun clearTripHistory() {
        context.launcherDataStore.edit { it.remove(Keys.TRIP_HISTORY_JSON) }
    }

    suspend fun upsertSavedNavPin(pin: SavedNavPin) {
        context.launcherDataStore.edit { prefs ->
            val existing = parseSavedNavPins(prefs[Keys.SAVED_NAV_PINS_JSON]).toMutableList()
            existing.removeAll { it.id == pin.id || (pin.kind != "custom" && it.kind == pin.kind) }
            existing.add(pin)
            saveNavPinsJson(prefs, existing)
        }
    }

    suspend fun deleteSavedNavPin(pinId: String) {
        context.launcherDataStore.edit { prefs ->
            val existing = parseSavedNavPins(prefs[Keys.SAVED_NAV_PINS_JSON]).filterNot { it.id == pinId }
            saveNavPinsJson(prefs, existing)
        }
    }

    suspend fun addServiceBookEntry(entry: ServiceBookEntry) {
        context.launcherDataStore.edit { prefs ->
            val existing = parseServiceBook(prefs[Keys.SERVICE_BOOK_JSON])
            val merged = (listOf(entry) + existing).take(120)
            saveServiceBookJson(prefs, merged)
        }
    }

    suspend fun deleteServiceBookEntry(entryId: Long) {
        context.launcherDataStore.edit { prefs ->
            val existing = parseServiceBook(prefs[Keys.SERVICE_BOOK_JSON]).filterNot { it.id == entryId }
            saveServiceBookJson(prefs, existing)
        }
    }

    private fun saveServiceBookJson(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        entries: List<ServiceBookEntry>
    ) {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("pk", e.partKey)
                    put("pl", e.partLabelCs)
                    put("dt", e.dateText)
                    put("km", e.odometerKm)
                    put("d", e.description)
                    put("c", e.costCzk)
                    put("ns", e.nextServiceNote)
                    put("ms", e.timestampMs)
                }
            )
        }
        prefs[Keys.SERVICE_BOOK_JSON] = arr.toString()
    }

    private fun saveNavPinsJson(prefs: androidx.datastore.preferences.core.MutablePreferences, pins: List<SavedNavPin>) {
        val arr = JSONArray()
        pins.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("label", p.label)
                    put("kind", p.kind)
                    put("lat", p.lat)
                    put("lon", p.lon)
                }
            )
        }
        prefs[Keys.SAVED_NAV_PINS_JSON] = arr.toString()
    }

    private fun parseTripHistory(raw: String?): List<TripLogEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        TripLogEntry(
                            id = obj.optLong("id", 0L),
                            dateText = obj.optString("dt", ""),
                            distanceKm = obj.optDouble("km", 0.0).toFloat(),
                            durationMinutes = obj.optInt("min", 0),
                            avgSpeedKmh = obj.optInt("avg", 0),
                            maxSpeedKmh = obj.optInt("max", 0),
                            timestampMs = obj.optLong("ms", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun parseSavedNavPins(raw: String?): List<SavedNavPin> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        SavedNavPin(
                            id = obj.optString("id", ""),
                            label = obj.optString("label", ""),
                            kind = obj.optString("kind", "custom"),
                            lat = obj.optDouble("lat", 0.0),
                            lon = obj.optDouble("lon", 0.0)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun parseServiceBook(raw: String?): List<ServiceBookEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        ServiceBookEntry(
                            id = obj.optLong("id", 0L),
                            partKey = obj.optString("pk", ""),
                            partLabelCs = obj.optString("pl", ""),
                            dateText = obj.optString("dt", ""),
                            odometerKm = obj.optString("km", ""),
                            description = obj.optString("d", ""),
                            costCzk = obj.optString("c", ""),
                            nextServiceNote = obj.optString("ns", ""),
                            timestampMs = obj.optLong("ms", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun parsePartNotes(raw: String?): Map<String, String> = parseStringMap(raw)

    private fun parseStringMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val iter = obj.keys()
                while (iter.hasNext()) {
                    val key = iter.next()
                    put(key, obj.optString(key, ""))
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun parseIntMap(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val iter = obj.keys()
                while (iter.hasNext()) {
                    val key = iter.next()
                    put(key, obj.optInt(key, 50).coerceIn(0, 100))
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun parseFaultHistory(raw: String?): List<ObdFaultHistoryEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        ObdFaultHistoryEntry(
                            code = obj.optString("c", ""),
                            descriptionCs = obj.optString("d", ""),
                            timestampText = obj.optString("t", ""),
                            statusLabelCs = obj.optString("s", "Detekováno"),
                            timestampMs = obj.optLong("ms", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
