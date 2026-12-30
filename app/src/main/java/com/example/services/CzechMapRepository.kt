package com.example.services

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.data.GpsPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private const val TAG = "CzechMapRepository"
private const val CACHE_FILENAME = "cz_osm_map_cache.json"
private const val USER_AGENT = "OctaHUD-Podofo/1.0 (Czechia 3D GPS Navigation)"

data class CzCity(
    val name: String,
    val lat: Double,
    val lon: Double,
    val tier: Int // 1 = capital/major, 2 = regional, 3 = town
)

data class MapRoad(
    val name: String,
    val kind: String, // "motorway", "trunk", "primary", "secondary", "street"
    val points: List<GpsPoint>
)

data class MapBuilding(
    val points: List<GpsPoint>,
    val heightMeters: Float,
    val roofShape: String = "flat", // "flat", "gabled", "pyramidal"
    val levels: Int = 3,
    val name: String = ""
)

data class CzLandmark3D(
    val name: String,
    val lat: Double,
    val lon: Double,
    val baseElevationM: Float,
    val structureHeightM: Float,
    val kind: String // "tower", "castle", "peak"
)

data class RouteStep(
    val instructionCs: String,
    val distanceMeters: Int,
    val maneuverType: String, // "left", "right", "straight", "roundabout", "arrive", "depart"
    val location: GpsPoint
)

data class NavRoute(
    val destinationName: String,
    val points: List<GpsPoint>,
    val totalDistanceMeters: Double,
    val totalDurationSeconds: Double,
    val steps: List<RouteStep>
)

data class MapSearchResult(
    val title: String,
    val subtitle: String,
    val lat: Double,
    val lon: Double,
    val isOffline: Boolean = false
)

data class CzechTerrainGrid(
    val minLat: Double = 48.50,
    val maxLat: Double = 51.10,
    val minLon: Double = 12.00,
    val maxLon: Double = 18.90,
    val rows: Int = 9,
    val cols: Int = 15,
    val elevationsM: FloatArray = BUNDLED_CZ_DEM_ELEVATIONS
) {
    fun sampleElevationMeters(lat: Double, lon: Double): Float {
        val ty = ((lat - minLat) / (maxLat - minLat)).coerceIn(0.0, 1.0) * (rows - 1)
        val tx = ((lon - minLon) / (maxLon - minLon)).coerceIn(0.0, 1.0) * (cols - 1)
        val r0 = ty.toInt().coerceIn(0, rows - 1)
        val c0 = tx.toInt().coerceIn(0, cols - 1)
        val r1 = (r0 + 1).coerceAtMost(rows - 1)
        val c1 = (c0 + 1).coerceAtMost(cols - 1)
        val fy = (ty - r0).toFloat()
        val fx = (tx - c0).toFloat()
        val v00 = elevationsM.getOrElse(r0 * cols + c0) { 300f }
        val v01 = elevationsM.getOrElse(r0 * cols + c1) { 300f }
        val v10 = elevationsM.getOrElse(r1 * cols + c0) { 300f }
        val v11 = elevationsM.getOrElse(r1 * cols + c1) { 300f }
        val top = v00 + (v01 - v00) * fx
        val bot = v10 + (v11 - v10) * fx
        return top + (bot - top) * fy
    }
}

data class CzechMapData(
    val border: List<GpsPoint> = BUNDLED_CZ_BORDER,
    val cities: List<CzCity> = BUNDLED_CZ_CITIES,
    val highways: List<MapRoad> = BUNDLED_CZ_HIGHWAYS,
    val landmarks: List<CzLandmark3D> = BUNDLED_CZ_LANDMARKS_3D,
    val terrain: CzechTerrainGrid = CzechTerrainGrid(),
    val downloadedRoads: List<MapRoad> = emptyList(),
    val downloadedBuildings: List<MapBuilding> = emptyList(),
    val lastUpdatedMs: Long = 0L,
    val regionLabel: String = "Offline mapa ČR (3D terén + dálnice)"
)

data class MapDownloadStatus(
    val isDownloading: Boolean = false,
    val message: String = "Offline základ ČR (3D terén + památky) připraven",
    val cachedRoads: Int = 0,
    val cachedBuildings: Int = 0,
    val cachedTerrainSamples: Int = BUNDLED_CZ_DEM_ELEVATIONS.size,
    val packSizeKb: Int = 0,
    val isOfflinePackDownloaded: Boolean = false,
    val error: String? = null
)

class CzechMapRepository(private val context: Context) {

    private val cacheFile: File
        get() = File(context.filesDir, CACHE_FILENAME)

    private val _mapData = MutableStateFlow(CzechMapData())
    val mapData: StateFlow<CzechMapData> = _mapData.asStateFlow()

    private val _downloadStatus = MutableStateFlow(MapDownloadStatus())
    val downloadStatus: StateFlow<MapDownloadStatus> = _downloadStatus.asStateFlow()

    private val _activeRoute = MutableStateFlow<NavRoute?>(null)
    val activeRoute: StateFlow<NavRoute?> = _activeRoute.asStateFlow()

    init {
        loadCacheFromDisk()
    }

    private fun loadCacheFromDisk() {
        runCatching {
            if (!cacheFile.exists()) return
            val json = JSONObject(cacheFile.readText())
            val roadsArr = json.optJSONArray("roads") ?: JSONArray()
            val roads = buildList {
                for (i in 0 until roadsArr.length()) {
                    val obj = roadsArr.getJSONObject(i)
                    val ptsArr = obj.optJSONArray("pts") ?: continue
                    val pts = ArrayList<GpsPoint>(ptsArr.length())
                    for (j in 0 until ptsArr.length()) {
                        val p = ptsArr.getJSONArray(j)
                        pts.add(GpsPoint(p.getDouble(0), p.getDouble(1)))
                    }
                    if (pts.size >= 2) {
                        add(MapRoad(obj.optString("n"), obj.optString("k", "street"), pts))
                    }
                }
            }
            val bldArr = json.optJSONArray("buildings") ?: JSONArray()
            val buildings = buildList {
                for (i in 0 until bldArr.length()) {
                    val obj = bldArr.getJSONObject(i)
                    val ptsArr = obj.optJSONArray("pts") ?: continue
                    val pts = ArrayList<GpsPoint>(ptsArr.length())
                    for (j in 0 until ptsArr.length()) {
                        val p = ptsArr.getJSONArray(j)
                        pts.add(GpsPoint(p.getDouble(0), p.getDouble(1)))
                    }
                    if (pts.size >= 3) {
                        add(
                            MapBuilding(
                                points = pts,
                                heightMeters = obj.optDouble("h", 14.0).toFloat(),
                                roofShape = obj.optString("r", "flat"),
                                levels = obj.optInt("l", 3),
                                name = obj.optString("nm", "")
                            )
                        )
                    }
                }
            }
            val updated = json.optLong("updated", 0L)
            val region = json.optString("region", "Offline balíček ČR")
            val packKb = (cacheFile.length() / 1024L).toInt().coerceAtLeast(1)
            val terrainArr = json.optJSONArray("terrain")
            val terrainGrid = if (terrainArr != null && terrainArr.length() == 135) {
                val arr = FloatArray(135) { idx -> terrainArr.optDouble(idx, 350.0).toFloat() }
                CzechTerrainGrid(elevationsM = arr)
            } else {
                CzechTerrainGrid()
            }
            _mapData.value = _mapData.value.copy(
                downloadedRoads = roads,
                downloadedBuildings = buildings,
                terrain = terrainGrid,
                lastUpdatedMs = updated,
                regionLabel = region
            )
            _downloadStatus.value = MapDownloadStatus(
                isDownloading = false,
                message = "Offline ČR ($packKb KB): ${roads.size} silnic · ${buildings.size} 3D budov · terén",
                cachedRoads = roads.size,
                cachedBuildings = buildings.size,
                cachedTerrainSamples = terrainGrid.elevationsM.size,
                packSizeKb = packKb,
                isOfflinePackDownloaded = roads.isNotEmpty()
            )
        }.onFailure { e ->
            Log.w(TAG, "Failed reading Czech map cache", e)
        }
    }

    private fun saveCacheToDisk(
        roads: List<MapRoad>,
        buildings: List<MapBuilding>,
        terrain: CzechTerrainGrid,
        region: String
    ): Int {
        val now = System.currentTimeMillis()
        val root = JSONObject().apply {
            put("updated", now)
            put("region", region)
            val rArr = JSONArray()
            roads.forEach { r ->
                val obj = JSONObject()
                obj.put("n", r.name)
                obj.put("k", r.kind)
                val pArr = JSONArray()
                r.points.forEach { p ->
                    pArr.put(JSONArray().put(p.latitude).put(p.longitude))
                }
                obj.put("pts", pArr)
                rArr.put(obj)
            }
            put("roads", rArr)
            val bArr = JSONArray()
            buildings.forEach { b ->
                val obj = JSONObject()
                obj.put("h", b.heightMeters.toDouble())
                obj.put("r", b.roofShape)
                obj.put("l", b.levels)
                if (b.name.isNotBlank()) obj.put("nm", b.name)
                val pArr = JSONArray()
                b.points.forEach { p ->
                    pArr.put(JSONArray().put(p.latitude).put(p.longitude))
                }
                obj.put("pts", pArr)
                bArr.put(obj)
            }
            put("buildings", bArr)
            val tArr = JSONArray()
            terrain.elevationsM.forEach { tArr.put(it.toDouble()) }
            put("terrain", tArr)
        }
        cacheFile.writeText(root.toString())
        val packKb = (cacheFile.length() / 1024L).toInt().coerceAtLeast(1)
        _mapData.value = _mapData.value.copy(
            downloadedRoads = roads,
            downloadedBuildings = buildings,
            terrain = terrain,
            lastUpdatedMs = now,
            regionLabel = region
        )
        return packKb
    }

    /**
     * Downloads real Czech Republic roads and 3D buildings from OpenStreetMap (Overpass API)
     * around the driver's live GPS coordinates (or Prague center if waiting for GPS fix)
     * and stores them locally for offline 3D holographic navigation.
     */
    suspend fun downloadCzechAreaMap(centerLat: Double?, centerLon: Double?) = withContext(Dispatchers.IO) {
        val lat = centerLat ?: 50.0755
        val lon = centerLon ?: 14.4378
        _downloadStatus.value = _downloadStatus.value.copy(
            isDownloading = true,
            message = "Stahuji skutečnou mapu ČR (silnice + 3D budovy)...",
            error = null
        )
        runCatching {
            // Query roads (~16 km radius) + detailed 3D buildings (~1.8 km around GPS)
            val overpassQuery = """
                [out:json][timeout:25];
                (
                  way["highway"~"^(motorway|trunk|primary|secondary|tertiary)$"](around:16000,$lat,$lon);
                  way["highway"="residential"](around:3000,$lat,$lon);
                  way["building"](around:1800,$lat,$lon);
                );
                out geom 1400;
            """.trimIndent()
            val body = "data=" + URLEncoder.encode(overpassQuery, "UTF-8")
            val raw = httpPost("https://overpass-api.de/api/interpreter", body)
            val root = JSONObject(raw)
            val elems = root.optJSONArray("elements") ?: JSONArray()

            val roads = mutableListOf<MapRoad>()
            val buildings = mutableListOf<MapBuilding>()

            for (i in 0 until elems.length()) {
                val el = elems.getJSONObject(i)
                val tags = el.optJSONObject("tags") ?: continue
                val geom = el.optJSONArray("geometry") ?: continue
                val pts = ArrayList<GpsPoint>(geom.length())
                for (j in 0 until geom.length()) {
                    val gp = geom.getJSONObject(j)
                    pts.add(GpsPoint(gp.getDouble("lat"), gp.getDouble("lon")))
                }
                if (pts.size < 2) continue

                if (tags.has("highway")) {
                    val hw = tags.optString("highway")
                    val kind = when (hw) {
                        "motorway", "motorway_link" -> "motorway"
                        "trunk", "trunk_link" -> "trunk"
                        "primary", "primary_link" -> "primary"
                        "secondary", "secondary_link" -> "secondary"
                        else -> "street"
                    }
                    val name = tags.optString("ref").ifBlank { tags.optString("name") }
                    roads.add(MapRoad(name, kind, pts))
                } else if (tags.has("building") && pts.size >= 3 && buildings.size < 360) {
                    val levels = tags.optString("building:levels").toFloatOrNull()?.toInt()
                        ?: (2 + (i % 5))
                    val hRaw = tags.optString("height").replace("m", "").trim().toFloatOrNull()
                    val height = hRaw ?: (levels * 3.6f)
                    val roofRaw = tags.optString("roof:shape").lowercase()
                    val roofShape = when {
                        "pyram" in roofRaw || "hipped" in roofRaw -> "pyramidal"
                        "gabl" in roofRaw || "skillion" in roofRaw -> "gabled"
                        levels <= 3 && i % 2 == 0 -> "gabled"
                        else -> "flat"
                    }
                    buildings.add(
                        MapBuilding(
                            points = pts.take(10),
                            heightMeters = height.coerceIn(7f, 65f),
                            roofShape = roofShape,
                            levels = levels.coerceIn(1, 20),
                            name = tags.optString("name")
                        )
                    )
                }
            }

            if (roads.isEmpty()) {
                error("Server nevrátil žádná silniční data pro tuto oblast.")
            }

            // Refresh real terrain elevation values for Czechia (Open-Meteo Elevation API, fallback to bundled DEM)
            val terrain = fetchCzechTerrainGridOrFallback()

            val nearestCity = nearestCityName(lat, lon)
            val label = "Offline ČR · $nearestCity"
            val packKb = saveCacheToDisk(roads, buildings, terrain, label)
            _downloadStatus.value = MapDownloadStatus(
                isDownloading = false,
                message = "Staženo ($nearestCity, $packKb KB): ${roads.size} silnic · ${buildings.size} 3D budov · terén",
                cachedRoads = roads.size,
                cachedBuildings = buildings.size,
                cachedTerrainSamples = terrain.elevationsM.size,
                packSizeKb = packKb,
                isOfflinePackDownloaded = true
            )
        }.onFailure { e ->
            Log.e(TAG, "Overpass Czech map download failed", e)
            _downloadStatus.value = _downloadStatus.value.copy(
                isDownloading = false,
                message = "Stažení selhalo — používám offline základ ČR",
                error = e.localizedMessage ?: "Nelze se spojit se serverem OpenStreetMap"
            )
        }
    }

    /**
     * Searches Czech locations using OpenStreetMap Nominatim (limited to countrycodes=cz),
     * falling back immediately to bundled Czech cities if the head unit is offline.
     */
    suspend fun searchCzechPlace(query: String): List<MapSearchResult> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext emptyList()
        val offlineMatches = BUNDLED_CZ_CITIES
            .filter { it.name.contains(clean, ignoreCase = true) }
            .take(5)
            .map { MapSearchResult(it.name, "Česká republika (offline)", it.lat, it.lon, isOffline = true) }

        val online = runCatching {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val url = "https://nominatim.openstreetmap.org/search?format=json&countrycodes=cz&limit=5&addressdetails=0&q=$encoded"
            val raw = httpGet(url)
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val display = obj.optString("display_name")
                    val parts = display.split(",").map { it.trim() }
                    val title = parts.firstOrNull().orEmpty().ifBlank { clean }
                    val sub = parts.drop(1).take(2).joinToString(", ")
                    add(
                        MapSearchResult(
                            title = title,
                            subtitle = sub.ifBlank { "Česká republika" },
                            lat = obj.getDouble("lat"),
                            lon = obj.getDouble("lon"),
                            isOffline = false
                        )
                    )
                }
            }
        }.getOrNull().orEmpty()

        if (online.isNotEmpty()) online else offlineMatches
    }

    /**
     * Calculates a real driving route in Czechia using public OSRM API.
     * Falls back to a direct GPS bearing line if the car radio has no mobile data.
     */
    suspend fun calculateRoute(
        fromLat: Double,
        fromLon: Double,
        toLat: Double,
        toLon: Double,
        destinationName: String
    ): NavRoute = withContext(Dispatchers.IO) {
        val onlineRoute = runCatching {
            val url = "https://router.project-osrm.org/route/v1/driving/" +
                "$fromLon,$fromLat;$toLon,$toLat?overview=full&geometries=geojson&steps=true"
            val raw = httpGet(url)
            val root = JSONObject(raw)
            val routes = root.optJSONArray("routes") ?: return@runCatching null
            if (routes.length() == 0) return@runCatching null
            val route = routes.getJSONObject(0)
            val dist = route.optDouble("distance", 0.0)
            val dur = route.optDouble("duration", 0.0)
            val geomCoords = route.getJSONObject("geometry").getJSONArray("coordinates")
            val pts = ArrayList<GpsPoint>(geomCoords.length())
            for (i in 0 until geomCoords.length()) {
                val c = geomCoords.getJSONArray(i)
                pts.add(GpsPoint(c.getDouble(1), c.getDouble(0)))
            }
            val stepsList = mutableListOf<RouteStep>()
            val legs = route.optJSONArray("legs")
            if (legs != null && legs.length() > 0) {
                val steps = legs.getJSONObject(0).optJSONArray("steps") ?: JSONArray()
                for (i in 0 until steps.length()) {
                    val s = steps.getJSONObject(i)
                    val maneuver = s.optJSONObject("maneuver") ?: continue
                    val mType = maneuver.optString("type")
                    val modifier = maneuver.optString("modifier")
                    val roadName = s.optString("name").ifBlank { s.optString("ref") }
                    val loc = maneuver.optJSONArray("location") ?: continue
                    val stepDist = s.optDouble("distance", 0.0).toInt()
                    val (iconKind, instr) = formatCzechManeuver(mType, modifier, roadName)
                    stepsList.add(
                        RouteStep(
                            instructionCs = instr,
                            distanceMeters = stepDist,
                            maneuverType = iconKind,
                            location = GpsPoint(loc.getDouble(1), loc.getDouble(0))
                        )
                    )
                }
            }
            NavRoute(
                destinationName = destinationName,
                points = pts,
                totalDistanceMeters = dist,
                totalDurationSeconds = dur,
                steps = stepsList
            )
        }.onFailure { e ->
            Log.w(TAG, "OSRM route failed, using direct GPS guidance", e)
        }.getOrNull()

        val result = onlineRoute ?: run {
            val directKm = haversineKm(fromLat, fromLon, toLat, toLon)
            NavRoute(
                destinationName = destinationName,
                points = listOf(GpsPoint(fromLat, fromLon), GpsPoint(toLat, toLon)),
                totalDistanceMeters = directKm * 1000.0,
                totalDurationSeconds = directKm / 70.0 * 3600.0,
                steps = listOf(
                    RouteStep(
                        instructionCs = "Přímý GPS kurz → $destinationName (offline)",
                        distanceMeters = (directKm * 1000.0).toInt(),
                        maneuverType = "straight",
                        location = GpsPoint(toLat, toLon)
                    )
                )
            )
        }
        _activeRoute.value = result
        result
    }

    fun clearRoute() {
        _activeRoute.value = null
    }

    private fun formatCzechManeuver(type: String, modifier: String, roadName: String): Pair<String, String> {
        val roadSuffix = if (roadName.isNotBlank()) " na $roadName" else ""
        return when {
            type == "arrive" -> "arrive" to "Cíl je na dosah"
            type == "roundabout" || type == "rotary" -> "roundabout" to "Kruhový objezd$roadSuffix"
            type == "depart" -> "depart" to "Vyrazte$roadSuffix"
            modifier.contains("left") -> "left" to "Odbočte vlevo$roadSuffix"
            modifier.contains("right") -> "right" to "Odbočte vpravo$roadSuffix"
            else -> "straight" to "Pokračujte rovně$roadSuffix"
        }
    }

    private fun nearestCityName(lat: Double, lon: Double): String {
        return BUNDLED_CZ_CITIES.minByOrNull { haversineKm(lat, lon, it.lat, it.lon) }?.name ?: "ČR"
    }

    private fun fetchCzechTerrainGridOrFallback(): CzechTerrainGrid {
        val def = CzechTerrainGrid()
        return runCatching {
            val lats = ArrayList<String>(90)
            val lons = ArrayList<String>(90)
            val outElev = def.elevationsM.copyOf()
            // Sample every other column/row (max ~60 coords) via Open-Meteo Elevation API
            val indices = mutableListOf<Int>()
            for (r in 0 until def.rows step 2) {
                val lat = def.minLat + (def.maxLat - def.minLat) * r / (def.rows - 1)
                for (c in 0 until def.cols step 2) {
                    val lon = def.minLon + (def.maxLon - def.minLon) * c / (def.cols - 1)
                    lats.add(String.format(java.util.Locale.US, "%.2f", lat))
                    lons.add(String.format(java.util.Locale.US, "%.2f", lon))
                    indices.add(r * def.cols + c)
                }
            }
            val url = "https://api.open-meteo.com/v1/elevation?latitude=${lats.joinToString(",")}&longitude=${lons.joinToString(",")}"
            val raw = httpGet(url)
            val arr = JSONObject(raw).optJSONArray("elevation") ?: return@runCatching def
            for (i in 0 until minOf(arr.length(), indices.size)) {
                val v = arr.optDouble(i, outElev[indices[i]].toDouble()).toFloat()
                if (v > 0f) outElev[indices[i]] = v
            }
            CzechTerrainGrid(elevationsM = outElev)
        }.getOrDefault(def)
    }

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 9_000
            readTimeout = 12_000
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                error("HTTP $code")
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun httpPost(urlString: String, formBody: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 12_000
            readTimeout = 28_000
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
        }
        return try {
            conn.outputStream.bufferedWriter().use { it.write(formBody) }
            val code = conn.responseCode
            if (code !in 200..299) {
                error("HTTP $code")
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val r = 6371.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
            return r * 2.0 * atan2(sqrt(a), sqrt(1 - a))
        }
    }
}

// Accurate WGS84 contour polygon of the Czech Republic (Česká republika)
val BUNDLED_CZ_BORDER: List<GpsPoint> = listOf(
    GpsPoint(50.25, 12.10), GpsPoint(50.32, 12.50), GpsPoint(50.45, 12.95),
    GpsPoint(50.65, 13.40), GpsPoint(50.79, 13.95), GpsPoint(51.05, 14.32),
    GpsPoint(50.92, 14.65), GpsPoint(50.99, 15.05), GpsPoint(50.76, 15.45),
    GpsPoint(50.68, 15.95), GpsPoint(50.56, 16.30), GpsPoint(50.35, 16.52),
    GpsPoint(50.14, 16.82), GpsPoint(50.38, 17.05), GpsPoint(50.27, 17.55),
    GpsPoint(50.02, 17.90), GpsPoint(49.88, 18.35), GpsPoint(49.68, 18.62),
    GpsPoint(49.55, 18.85), GpsPoint(49.42, 18.45), GpsPoint(49.28, 18.12),
    GpsPoint(49.02, 17.90), GpsPoint(48.86, 17.35), GpsPoint(48.62, 16.95),
    GpsPoint(48.72, 16.55), GpsPoint(48.77, 16.10), GpsPoint(48.94, 15.55),
    GpsPoint(48.90, 14.95), GpsPoint(48.55, 14.35), GpsPoint(48.78, 13.85),
    GpsPoint(49.05, 13.50), GpsPoint(49.30, 13.10), GpsPoint(49.60, 12.60),
    GpsPoint(49.95, 12.40), GpsPoint(50.25, 12.10)
)

// Real WGS84 coordinates of major Czech cities
val BUNDLED_CZ_CITIES: List<CzCity> = listOf(
    CzCity("Praha", 50.0755, 14.4378, 1),
    CzCity("Brno", 49.1951, 16.6068, 1),
    CzCity("Ostrava", 49.8209, 18.2625, 1),
    CzCity("Plzeň", 49.7384, 13.3736, 1),
    CzCity("Liberec", 50.7663, 15.0543, 2),
    CzCity("Olomouc", 49.5938, 17.2509, 2),
    CzCity("České Budějovice", 48.9745, 14.4743, 2),
    CzCity("Hradec Králové", 50.2104, 15.8252, 2),
    CzCity("Ústí nad Labem", 50.6607, 14.0323, 2),
    CzCity("Pardubice", 50.0343, 15.7812, 2),
    CzCity("Zlín", 49.2244, 17.6628, 2),
    CzCity("Karlovy Vary", 50.2325, 12.8712, 2),
    CzCity("Jihlava", 49.3961, 15.5912, 2),
    CzCity("Mladá Boleslav", 50.4114, 14.9032, 3),
    CzCity("Tábor", 49.4144, 14.6578, 3),
    CzCity("Kladno", 50.1473, 14.1029, 3),
    CzCity("Most", 50.5030, 13.6362, 3),
    CzCity("Chomutov", 50.4605, 13.4178, 3),
    CzCity("Teplice", 50.6404, 13.8245, 3),
    CzCity("Děčín", 50.7821, 14.2148, 3),
    CzCity("Cheb", 50.0796, 12.3740, 3),
    CzCity("Příbram", 49.6899, 14.0104, 3),
    CzCity("Kolín", 50.0281, 15.2006, 3),
    CzCity("Kutná Hora", 49.9484, 15.2682, 3),
    CzCity("Benešov", 49.7816, 14.6870, 3),
    CzCity("Beroun", 49.9638, 14.0720, 3),
    CzCity("Znojmo", 48.8555, 16.0488, 3),
    CzCity("Třebíč", 49.2149, 15.8817, 3),
    CzCity("Opava", 49.9387, 17.9026, 3),
    CzCity("Frýdek-Místek", 49.6819, 18.3673, 3)
)

// Real Czech Republic motorway corridors (WGS84 waypoints)
val BUNDLED_CZ_HIGHWAYS: List<MapRoad> = listOf(
    MapRoad("D1", "motorway", listOf(
        GpsPoint(50.03, 14.49), GpsPoint(49.89, 14.67), GpsPoint(49.71, 14.92),
        GpsPoint(49.55, 15.26), GpsPoint(49.42, 15.58), GpsPoint(49.33, 16.05),
        GpsPoint(49.18, 16.59), GpsPoint(49.28, 17.02), GpsPoint(49.44, 17.44),
        GpsPoint(49.59, 17.78), GpsPoint(49.81, 18.23), GpsPoint(49.92, 18.42)
    )),
    MapRoad("D2", "motorway", listOf(
        GpsPoint(49.17, 16.61), GpsPoint(48.95, 16.74), GpsPoint(48.74, 16.92), GpsPoint(48.69, 17.00)
    )),
    MapRoad("D3", "motorway", listOf(
        GpsPoint(49.78, 14.68), GpsPoint(49.42, 14.68), GpsPoint(49.21, 14.69),
        GpsPoint(48.97, 14.50), GpsPoint(48.75, 14.45)
    )),
    MapRoad("D4", "motorway", listOf(
        GpsPoint(50.00, 14.39), GpsPoint(49.82, 14.23), GpsPoint(49.68, 14.04), GpsPoint(49.41, 13.97)
    )),
    MapRoad("D5", "motorway", listOf(
        GpsPoint(50.05, 14.26), GpsPoint(49.96, 14.07), GpsPoint(49.84, 13.79),
        GpsPoint(49.71, 13.38), GpsPoint(49.72, 12.98), GpsPoint(49.64, 12.58)
    )),
    MapRoad("D6", "motorway", listOf(
        GpsPoint(50.09, 14.28), GpsPoint(50.14, 13.85), GpsPoint(50.16, 13.35),
        GpsPoint(50.22, 12.88), GpsPoint(50.11, 12.40)
    )),
    MapRoad("D7", "motorway", listOf(
        GpsPoint(50.10, 14.30), GpsPoint(50.24, 14.05), GpsPoint(50.36, 13.80), GpsPoint(50.46, 13.42)
    )),
    MapRoad("D8", "motorway", listOf(
        GpsPoint(50.13, 14.46), GpsPoint(50.30, 14.36), GpsPoint(50.49, 14.12),
        GpsPoint(50.67, 13.99), GpsPoint(50.79, 13.96)
    )),
    MapRoad("D10", "motorway", listOf(
        GpsPoint(50.11, 14.60), GpsPoint(50.25, 14.77), GpsPoint(50.41, 14.91), GpsPoint(50.59, 15.05)
    )),
    MapRoad("D11", "motorway", listOf(
        GpsPoint(50.11, 14.62), GpsPoint(50.12, 15.10), GpsPoint(50.18, 15.55), GpsPoint(50.22, 15.83)
    )),
    MapRoad("D35", "motorway", listOf(
        GpsPoint(50.22, 15.83), GpsPoint(50.02, 16.05), GpsPoint(49.84, 16.45),
        GpsPoint(49.68, 16.95), GpsPoint(49.58, 17.27), GpsPoint(49.52, 17.56)
    )),
    MapRoad("D46", "motorway", listOf(
        GpsPoint(49.28, 16.99), GpsPoint(49.47, 17.13), GpsPoint(49.58, 17.25)
    )),
    MapRoad("D52", "motorway", listOf(
        GpsPoint(49.17, 16.60), GpsPoint(48.96, 16.57), GpsPoint(48.80, 16.64)
    )),
    MapRoad("D55", "motorway", listOf(
        GpsPoint(49.55, 17.34), GpsPoint(49.36, 17.46), GpsPoint(49.22, 17.55), GpsPoint(48.98, 17.42)
    )),
    MapRoad("D0", "trunk", listOf(
        GpsPoint(50.00, 14.40), GpsPoint(50.01, 14.27), GpsPoint(50.09, 14.29),
        GpsPoint(50.12, 14.46), GpsPoint(50.11, 14.60), GpsPoint(50.03, 14.52), GpsPoint(50.00, 14.40)
    ))
)

// Real WGS84 3D landmarks & mountain summits across Czechia (offline!)
val BUNDLED_CZ_LANDMARKS_3D: List<CzLandmark3D> = listOf(
    CzLandmark3D("Pražský hrad", 50.0909, 14.4005, 255f, 45f, "castle"),
    CzLandmark3D("Žižkovská věž", 50.0809, 14.4511, 258f, 216f, "tower"),
    CzLandmark3D("Petřínská rozhl.", 50.0835, 14.3951, 324f, 64f, "tower"),
    CzLandmark3D("Špilberk", 49.1947, 16.5993, 282f, 38f, "castle"),
    CzLandmark3D("Bolt Tower", 49.8211, 18.2797, 215f, 78f, "tower"),
    CzLandmark3D("Ještěd", 50.7327, 14.9849, 1012f, 94f, "tower"),
    CzLandmark3D("Sněžka", 50.7360, 15.7397, 1603f, 28f, "peak"),
    CzLandmark3D("Praděd", 50.0830, 17.2310, 1491f, 146f, "tower"),
    CzLandmark3D("Lysá hora", 49.5460, 18.4472, 1323f, 78f, "peak"),
    CzLandmark3D("Klínovec", 50.3963, 12.9679, 1244f, 80f, "peak"),
    CzLandmark3D("Plechý", 48.7714, 13.8569, 1378f, 22f, "peak"),
    CzLandmark3D("Milešovka", 50.5553, 13.9317, 837f, 24f, "peak"),
    CzLandmark3D("Javořice", 49.2208, 15.3396, 837f, 166f, "tower")
)

// Bundled offline Czech Republic DEM elevation grid (9 rows South->North 48.50..51.10 × 15 cols West->East 12.00..18.90, meters ASL)
val BUNDLED_CZ_DEM_ELEVATIONS: FloatArray = floatArrayOf(
    // Row 0 (48.50°N - South border / Šumava / South Moravia)
    620f, 720f, 980f, 1320f, 950f, 540f, 440f, 340f, 240f, 210f, 180f, 230f, 360f, 480f, 520f,
    // Row 1 (48.83°N)
    540f, 680f, 1120f, 1180f, 720f, 490f, 460f, 380f, 290f, 240f, 220f, 310f, 490f, 560f, 640f,
    // Row 2 (49.15°N - Plzeň / Vysočina / Brno / Beskydy south)
    520f, 560f, 760f, 790f, 530f, 480f, 580f, 680f, 420f, 280f, 290f, 440f, 610f, 890f, 940f,
    // Row 3 (49.48°N - Brdy / Vysočina / Olomouc / Lysá hora)
    480f, 510f, 440f, 520f, 680f, 520f, 690f, 760f, 460f, 340f, 240f, 310f, 520f, 1280f, 980f,
    // Row 4 (49.80°N - Plzeň / Praha south / Pardubice / Ostrava)
    490f, 460f, 380f, 410f, 380f, 320f, 410f, 510f, 390f, 360f, 490f, 610f, 310f, 250f, 360f,
    // Row 5 (50.13°N - Karlovy Vary / Praha / Polabí / Jeseníky)
    560f, 680f, 490f, 360f, 280f, 230f, 220f, 260f, 340f, 580f, 980f, 1460f, 490f, 280f, 290f,
    // Row 6 (50.45°N - Krušné hory / Klínovec / Polabí / Orlické hory)
    720f, 1180f, 940f, 680f, 390f, 260f, 290f, 370f, 520f, 790f, 1080f, 720f, 380f, 310f, 320f,
    // Row 7 (50.78°N - Ústí / Liberec / Ještěd / Krkonoše / Sněžka)
    640f, 880f, 760f, 540f, 420f, 640f, 990f, 1480f, 1160f, 680f, 520f, 440f, 350f, 310f, 300f,
    // Row 8 (51.10°N - North border)
    540f, 620f, 510f, 440f, 360f, 520f, 720f, 880f, 640f, 460f, 390f, 340f, 310f, 290f, 280f
)
