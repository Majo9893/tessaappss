package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.R
import com.example.data.GpsPoint
import com.example.services.CzechMapData
import com.example.services.NavRoute
import com.example.ui.theme.LocalHudPalette
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val DEFAULT_CZ_LAT = 50.0755
private const val DEFAULT_CZ_LON = 14.4378
private const val DEG_TO_RAD = Math.PI / 180.0
private const val KM_PER_DEG_LAT = 111.32

/**
 * Standalone 3D holographic Czech Republic navigation renderer driven by real GPS coordinates,
 * bundled DEM terrain elevation mesh, Czech 3D monuments/peaks, motorways, offline OSM roads,
 * detailed 3D buildings (pitched/pyramidal/flat roofs with lit facades), and a custom rotating
 * top-down Škoda Octavia Mk1 marker adapted from the user's photos.
 */
@Composable
fun HoloCzechMap3D(
    mapData: CzechMapData,
    activeRoute: NavRoute?,
    carLat: Double?,
    carLon: Double?,
    carBearingDeg: Float,
    gpsConnected: Boolean,
    is3dMode: Boolean,
    zoomLevel: Float, // 1f = full Czechia, 6f = region, 20f+ = street & detailed 3D buildings
    panOffsetLat: Double,
    panOffsetLon: Double,
    onTransform: (panLatDelta: Double, panLonDelta: Double, zoomFactor: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    val octaviaMarker = ImageBitmap.imageResource(id = R.drawable.octavia_nav_marker_cutout)

    val pitchDeg by animateFloatAsState(
        targetValue = if (is3dMode) 60f else 0f,
        animationSpec = tween(durationMillis = 480),
        label = "map_pitch"
    )
    val animatedZoom by animateFloatAsState(
        targetValue = zoomLevel,
        animationSpec = tween(durationMillis = 280),
        label = "map_zoom"
    )

    val infinite = rememberInfiniteTransition(label = "holo_map_pulse")
    val pulsePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse"
    )
    val scanPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Restart),
        label = "scan"
    )

    val accent = Color(0xFF00E5FF)
    val secondary = Color(0xFF5FB0C9)
    val peakAmber = Color(0xFF7CA4BA)
    val routeColor = Color(0xFF39F3FF)
    val bgTop = Color(0xFF142433)
    val bgBottom = Color(0xFF1E3245)

    val cityPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(240, 220, 248, 255)
            textSize = 23f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(6f, 0f, 0f, android.graphics.Color.argb(220, 0, 20, 40))
        }
    }
    val majorCityPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(255, 110, 242, 255)
            textSize = 27f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(8f, 0f, 0f, android.graphics.Color.argb(235, 0, 18, 36))
        }
    }
    val landmarkPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(235, 255, 214, 130)
            textSize = 19f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(6f, 0f, 0f, android.graphics.Color.BLACK)
        }
    }
    val highwayLabelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
    }

    val effectiveCarLat = carLat ?: DEFAULT_CZ_LAT
    val effectiveCarLon = carLon ?: DEFAULT_CZ_LON
    val camLat = effectiveCarLat + panOffsetLat
    val camLon = effectiveCarLon + panOffsetLon
    val headingUp = is3dMode && gpsConnected && animatedZoom > 2.2f
    val headingRad = if (headingUp) carBearingDeg.toDouble() * DEG_TO_RAD else 0.0
    val markerRotationDeg = if (headingUp) 0f else carBearingDeg

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
            .pointerInputTransform(animatedZoom, camLat, onTransform)
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = if (is3dMode) h * 0.60f else h * 0.50f
        val kmPerDegLon = KM_PER_DEG_LAT * cos(camLat * DEG_TO_RAD)

        val pxPerKm = (w / 480f) * animatedZoom
        val pitchRad = pitchDeg.toDouble() * DEG_TO_RAD
        val sinPitch = sin(pitchRad).toFloat()
        val cosPitch = cos(pitchRad).toFloat()
        val fov = h * 1.15f

        val cosH = cos(-headingRad)
        val sinH = sin(-headingRad)

        val terrainExag = if (is3dMode) (10f / animatedZoom.coerceAtLeast(1f)).coerceIn(0.6f, 14f) else 0f
        val baseCamElev = mapData.terrain.sampleElevationMeters(camLat, camLon)

        fun project(lat: Double, lon: Double, heightMeters: Float = 0f, followTerrain: Boolean = false): Offset? {
            val dxKm = (lon - camLon) * kmPerDegLon
            val dyKm = (lat - camLat) * KM_PER_DEG_LAT
            val rx = (dxKm * cosH - dyKm * sinH).toFloat() * pxPerKm
            val ry = (dxKm * sinH + dyKm * cosH).toFloat() * pxPerKm
            val terrainM = if (followTerrain) {
                (mapData.terrain.sampleElevationMeters(lat, lon) - baseCamElev) * terrainExag
            } else 0f
            val elevPx = ((heightMeters + terrainM) / 1000f) * pxPerKm * 1.6f

            if (pitchDeg < 2f) {
                return Offset(cx + rx, cy - ry)
            }
            val depth = ry * sinPitch + fov
            if (depth < 80f) return null
            val scale = fov / depth
            val sx = cx + rx * scale
            val sy = cy - (ry * cosPitch + elevPx) * scale
            return Offset(sx, sy)
        }

        // 1. Subtle Dark Slate-Blue Atmospheric Horizon (matches night GPS reference photo)
        if (is3dMode) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0E1B28),
                        Color(0xFF182C3D),
                        Color(0xFF1E3245)
                    ),
                    startY = 0f,
                    endY = h * 0.42f
                ),
                size = androidx.compose.ui.geometry.Size(w, h * 0.42f)
            )
        }

        // 2. 3D Czechia Terrain Elevation Mesh (color-coded valleys -> foothills -> peaks!)
        val terrain = mapData.terrain
        if (is3dMode && animatedZoom <= 14f) {
            for (r in 0 until terrain.rows) {
                val lat = terrain.minLat + (terrain.maxLat - terrain.minLat) * r / (terrain.rows - 1)
                var prev: Offset? = null
                var prevElev = 0f
                for (c in 0 until terrain.cols) {
                    val lon = terrain.minLon + (terrain.maxLon - terrain.minLon) * c / (terrain.cols - 1)
                    val elev = terrain.elevationsM[r * terrain.cols + c]
                    val pt = project(lat, lon, 0f, followTerrain = true)
                    if (prev != null && pt != null) {
                        val avg = (prevElev + elev) * 0.5f
                        val col = elevationColor(avg, accent, secondary, peakAmber)
                        drawLine(col.copy(alpha = 0.34f), prev, pt, strokeWidth = if (avg > 900f) 2.2f else 1.2f)
                    }
                    prev = pt
                    prevElev = elev
                }
            }
            for (c in 0 until terrain.cols) {
                val lon = terrain.minLon + (terrain.maxLon - terrain.minLon) * c / (terrain.cols - 1)
                var prev: Offset? = null
                var prevElev = 0f
                for (r in 0 until terrain.rows) {
                    val lat = terrain.minLat + (terrain.maxLat - terrain.minLat) * r / (terrain.rows - 1)
                    val elev = terrain.elevationsM[r * terrain.cols + c]
                    val pt = project(lat, lon, 0f, followTerrain = true)
                    if (prev != null && pt != null) {
                        val avg = (prevElev + elev) * 0.5f
                        val col = elevationColor(avg, accent, secondary, peakAmber)
                        drawLine(col.copy(alpha = 0.28f), prev, pt, strokeWidth = if (avg > 900f) 2.0f else 1.1f)
                    }
                    prev = pt
                    prevElev = elev
                }
            }
        } else {
            // Close-up holographic ground grid when zoomed into street/building view
            val gridStepDeg = when {
                animatedZoom >= 22f -> 0.005
                animatedZoom >= 8f -> 0.02
                else -> 0.1
            }
            val spanLat = (h / pxPerKm / KM_PER_DEG_LAT).coerceIn(0.03, 4.5) * 1.8
            val spanLon = (w / pxPerKm / kmPerDegLon).coerceIn(0.05, 6.5) * 1.8
            val startLat = Math.floor((camLat - spanLat) / gridStepDeg) * gridStepDeg
            val endLat = camLat + spanLat
            val startLon = Math.floor((camLon - spanLon) / gridStepDeg) * gridStepDeg
            val endLon = camLon + spanLon

            val gridColor = accent.copy(alpha = 0.14f)
            var gl = startLat
            while (gl <= endLat) {
                val p1 = project(gl, startLon)
                val p2 = project(gl, endLon)
                if (p1 != null && p2 != null) drawLine(gridColor, p1, p2, strokeWidth = 1f)
                gl += gridStepDeg
            }
            var gn = startLon
            while (gn <= endLon) {
                val p1 = project(startLat, gn)
                val p2 = project(endLat, gn)
                if (p1 != null && p2 != null) drawLine(gridColor, p1, p2, strokeWidth = 1f)
                gn += gridStepDeg
            }
        }

        // 3. Czech Republic Holographic Border (3D Extruded Terrain Fence!)
        val borderPts = mapData.border
        if (borderPts.size >= 3) {
            val basePath = Path()
            val topPath = Path()
            var startedBase = false
            var startedTop = false
            val wallHeightMeters = if (is3dMode) (6200f / animatedZoom.coerceAtLeast(1f)).coerceIn(80f, 6800f) else 0f

            borderPts.forEachIndexed { idx, pt ->
                val pb = project(pt.latitude, pt.longitude, 0f, followTerrain = is3dMode && animatedZoom <= 14f)
                val ptTop = project(pt.latitude, pt.longitude, wallHeightMeters, followTerrain = is3dMode && animatedZoom <= 14f)
                if (pb != null) {
                    if (!startedBase) { basePath.moveTo(pb.x, pb.y); startedBase = true }
                    else basePath.lineTo(pb.x, pb.y)
                }
                if (ptTop != null && is3dMode) {
                    if (!startedTop) { topPath.moveTo(ptTop.x, ptTop.y); startedTop = true }
                    else topPath.lineTo(ptTop.x, ptTop.y)
                }
                if (is3dMode && pb != null && ptTop != null && idx % 2 == 0) {
                    drawLine(accent.copy(alpha = 0.28f), pb, ptTop, strokeWidth = 1.2f)
                }
            }
            if (startedBase) {
                drawPath(basePath, accent.copy(alpha = 0.08f))
                drawPath(basePath, accent.copy(alpha = 0.42f), style = Stroke(width = 8f, join = StrokeJoin.Round))
                drawPath(basePath, accent.copy(alpha = 0.95f), style = Stroke(width = 2.6f, join = StrokeJoin.Round))
            }
            if (startedTop && is3dMode) {
                drawPath(topPath, secondary.copy(alpha = 0.62f), style = Stroke(width = 1.8f, join = StrokeJoin.Round))
            }
        }

        // 4. Sweeping Radar Scan Wave across Czechia
        drawCircle(
            color = accent.copy(alpha = (1f - scanPhase) * 0.14f),
            radius = (w * 0.65f) * scanPhase,
            center = Offset(cx, cy),
            style = Stroke(width = 2.5f)
        )

        // 5. Bundled Czech Highway Network (D0–D55) with green/red road shields matching reference photo
        val followTer = is3dMode && animatedZoom <= 14f
        mapData.highways.forEach { road ->
            val isEuropean = road.name.contains("E") || road.name.startsWith("D6") || road.name.startsWith("D1") || road.name.startsWith("D5")
            drawProjectedRoad(
                points = road.points,
                glowColor = Color(0xFF7CA4BD).copy(alpha = 0.18f),
                coreColor = Color(0xFF9AC2DC).copy(alpha = 0.72f),
                coreWidth = if (animatedZoom >= 4f) 3.8f else 2.6f,
                project = { lat, lon -> project(lat, lon, 0f, followTerrain = followTer) }
            )
            val mid = road.points[road.points.size / 2]
            val mp = project(mid.latitude, mid.longitude, 0f, followTerrain = followTer)
            if (mp != null && mp.x in 48f..(w - 48f) && mp.y in 48f..(h - 48f) && animatedZoom in 1.1f..14f) {
                val pillColor = if (isEuropean) Color(0xFF2FA45F) else Color(0xFFD9534F)
                val pillW = (road.name.length * 10.5f + 18f).coerceAtLeast(38f)
                drawRoundRect(
                    color = pillColor,
                    topLeft = Offset(mp.x - pillW / 2f, mp.y - 13f),
                    size = androidx.compose.ui.geometry.Size(pillW, 24f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.75f),
                    topLeft = Offset(mp.x - pillW / 2f, mp.y - 13f),
                    size = androidx.compose.ui.geometry.Size(pillW, 24f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f),
                    style = Stroke(width = 1.2f)
                )
                drawIntoCanvas { canvas ->
                    canvas.nativeCanvas.drawText(road.name, mp.x, mp.y + 5f, highwayLabelPaint)
                }
            }
        }

        // 6. Downloaded Real OpenStreetMap Czech Roads (Offline cache!)
        if (mapData.downloadedRoads.isNotEmpty() && animatedZoom >= 2.0f) {
            mapData.downloadedRoads.forEach { road ->
                val (c, width) = when (road.kind) {
                    "motorway", "trunk" -> Color(0xFF4CF0D0) to 3.6f
                    "primary" -> accent to 2.8f
                    "secondary" -> accent.copy(alpha = 0.72f) to 1.9f
                    else -> accent.copy(alpha = 0.45f) to 1.3f
                }
                if (road.kind == "street" && animatedZoom < 8f) return@forEach
                drawProjectedRoad(
                    points = road.points,
                    glowColor = c.copy(alpha = 0.16f),
                    coreColor = c,
                    coreWidth = width,
                    project = { lat, lon -> project(lat, lon) }
                )
            }
        }

        // 7. Detailed 3D Extruded Buildings (lit facades, roofs, gabled/pyramidal peaks!)
        if (mapData.downloadedBuildings.isNotEmpty() && animatedZoom >= 9f) {
            val wallHScale = if (is3dMode) 1.35f else 0f
            mapData.downloadedBuildings.forEach { bld ->
                val basePts = bld.points.mapNotNull { project(it.latitude, it.longitude, 0f) }
                val roofH = bld.heightMeters * wallHScale
                val roofPts = bld.points.mapNotNull { project(it.latitude, it.longitude, roofH) }
                if (basePts.size >= 3 && roofPts.size == basePts.size) {
                    val f = basePts.first()
                    if (f.x !in -90f..(w + 90f) || f.y !in -90f..(h + 90f)) return@forEach

                    val tint = when {
                        bld.heightMeters >= 28f -> Color(0xFF7BE8FF)
                        bld.heightMeters >= 15f -> accent
                        else -> Color(0xFF3E9DC8)
                    }

                    if (is3dMode) {
                        for (i in basePts.indices) {
                            val j = (i + 1) % basePts.size
                            val wall = Path().apply {
                                moveTo(basePts[i].x, basePts[i].y)
                                lineTo(basePts[j].x, basePts[j].y)
                                lineTo(roofPts[j].x, roofPts[j].y)
                                lineTo(roofPts[i].x, roofPts[i].y)
                                close()
                            }
                            // Directional facade shading for crisp 3D depth
                            val facadeAlpha = if (basePts[j].x > basePts[i].x) 0.24f else 0.13f
                            drawPath(wall, tint.copy(alpha = facadeAlpha))
                            drawLine(tint.copy(alpha = 0.40f), basePts[i], roofPts[i], strokeWidth = 1.0f)
                        }
                    }

                    // Roof polygon
                    val roof = Path().apply {
                        moveTo(roofPts[0].x, roofPts[0].y)
                        for (i in 1 until roofPts.size) lineTo(roofPts[i].x, roofPts[i].y)
                        close()
                    }
                    drawPath(roof, tint.copy(alpha = 0.34f))
                    drawPath(roof, tint.copy(alpha = 0.85f), style = Stroke(width = 1.25f, join = StrokeJoin.Round))

                    // Detailed pitched/pyramidal 3D roof ridge lines when zoomed close
                    if (is3dMode && bld.roofShape != "flat" && animatedZoom >= 14f) {
                        val avgLat = bld.points.map { it.latitude }.average()
                        val avgLon = bld.points.map { it.longitude }.average()
                        val apex = project(avgLat, avgLon, roofH + (bld.heightMeters * 0.35f).coerceIn(3f, 10f))
                        if (apex != null) {
                            roofPts.forEach { rp ->
                                drawLine(Color.White.copy(alpha = 0.35f), rp, apex, strokeWidth = 0.9f)
                            }
                        }
                    }
                }
            }
        }

        // 8. Famous Czech 3D Landmarks & Mountain Peaks (offline!)
        mapData.landmarks.forEach { lm ->
            val basePt = project(lm.lat, lm.lon, 0f, followTerrain = followTer) ?: return@forEach
            if (basePt.x !in 24f..(w - 24f) || basePt.y !in 24f..(h - 24f)) return@forEach
            val heightBoost = (lm.structureHeightM * (if (animatedZoom < 4f) 32f else 5f)).coerceIn(250f, 9500f)
            val topPt = project(lm.lat, lm.lon, heightBoost, followTerrain = followTer)
            val lmColor = when (lm.kind) {
                "peak" -> peakAmber
                "castle" -> Color(0xFF8CEEFF)
                else -> Color(0xFFFF88E8)
            }
            if (is3dMode && topPt != null) {
                // Draw subtle 3D pyramid/tower spire
                val baseW = if (lm.kind == "castle") 12f else 8f
                val tri = Path().apply {
                    moveTo(topPt.x, topPt.y)
                    lineTo(basePt.x - baseW, basePt.y + 4f)
                    lineTo(basePt.x + baseW, basePt.y + 4f)
                    close()
                }
                drawPath(tri, lmColor.copy(alpha = 0.25f))
                drawLine(lmColor.copy(alpha = 0.92f), basePt, topPt, strokeWidth = if (lm.kind == "tower") 2.6f else 1.8f)
                drawCircle(lmColor, radius = 4.2f, center = topPt)
                if (animatedZoom >= 1.15f && (lm.baseElevationM > 800f || animatedZoom >= 2.5f)) {
                    drawIntoCanvas { canvas ->
                        canvas.nativeCanvas.drawText(
                            "${lm.name} ${lm.baseElevationM.roundToInt()} m",
                            topPt.x + 8f,
                            topPt.y + 4f,
                            landmarkPaint
                        )
                    }
                }
            } else {
                drawCircle(lmColor, radius = 4f, center = basePt)
            }
        }

        // 9. Active Turn-by-Turn Route Ribbon with Glowing Cyan Core
        if (activeRoute != null && activeRoute.points.size >= 2) {
            drawProjectedRoad(
                points = activeRoute.points,
                glowColor = Color(0xFF00D8FF).copy(alpha = 0.42f),
                coreColor = Color(0xFF8CF8FF),
                coreWidth = 5.4f,
                project = { lat, lon -> project(lat, lon, 0f, followTerrain = followTer) }
            )
            val totalIdx = activeRoute.points.size - 1
            val dotPos = (pulsePhase * totalIdx).toInt().coerceIn(0, totalIdx)
            val rp = project(activeRoute.points[dotPos].latitude, activeRoute.points[dotPos].longitude, 25f, followTerrain = followTer)
            if (rp != null) {
                drawCircle(Color.White, radius = 6f, center = rp)
                drawCircle(routeColor.copy(alpha = 0.55f), radius = 14f, center = rp)
            }
            val dest = activeRoute.points.last()
            val dpBase = project(dest.latitude, dest.longitude, 0f, followTerrain = followTer)
            val dpTop = project(dest.latitude, dest.longitude, if (is3dMode) 1400f / animatedZoom.coerceAtLeast(1f) else 0f, followTerrain = followTer)
            if (dpBase != null) {
                if (dpTop != null && is3dMode) {
                    drawLine(routeColor.copy(alpha = 0.85f), dpBase, dpTop, strokeWidth = 3f)
                    drawCircle(routeColor, radius = 8f, center = dpTop)
                }
                drawCircle(
                    routeColor.copy(alpha = 0.35f + 0.3f * (1f - pulsePhase)),
                    radius = 14f + 16f * pulsePhase,
                    center = dpBase,
                    style = Stroke(2.2f)
                )
                drawCircle(routeColor, radius = 6f, center = dpBase)
            }
        }

        // 10. Czech Cities Markers + Labels
        val drawnLabels = mutableListOf<Offset>()
        mapData.cities.forEach { city ->
            if (city.tier == 3 && animatedZoom < 2.2f) return@forEach
            val pt = project(city.lat, city.lon, 0f, followTerrain = followTer) ?: return@forEach
            if (pt.x !in 30f..(w - 30f) || pt.y !in 30f..(h - 30f)) return@forEach
            val tooClose = drawnLabels.any { (it - pt).getDistance() < 64f }
            val dotColor = if (city.tier == 1) accent else Color(0xFFD6F7FF)
            drawCircle(dotColor.copy(alpha = 0.35f), radius = if (city.tier == 1) 9f else 5f, center = pt)
            drawCircle(dotColor, radius = if (city.tier == 1) 4f else 2.6f, center = pt)
            if (!tooClose) {
                drawnLabels.add(pt)
                val paint = if (city.tier == 1) majorCityPaint else cityPaint
                drawIntoCanvas { canvas ->
                    canvas.nativeCanvas.drawText(city.name, pt.x + 10f, pt.y + 6f, paint)
                }
            }
        }

        // 11. Custom Rotating Top-Down Škoda Octavia Mk1 Navigation Marker with Glowing Cyan Halo
        val carScreen = project(effectiveCarLat, effectiveCarLon, 0f, followTerrain = followTer)
        if (carScreen != null) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x8800E5FF), Color(0x2800E5FF), Color.Transparent),
                    center = carScreen,
                    radius = 74f
                ),
                radius = 74f,
                center = carScreen
            )
            val ringR = 30f + 30f * pulsePhase
            drawCircle(
                color = Color(0xFF00E5FF).copy(alpha = (1f - pulsePhase) * 0.70f),
                radius = ringR,
                center = carScreen,
                style = Stroke(width = 3.0f)
            )
            rotate(degrees = markerRotationDeg, pivot = carScreen) {
                // Soft directional headlight cone
                val conePath = Path().apply {
                    moveTo(carScreen.x, carScreen.y - 24f)
                    lineTo(carScreen.x - 48f, carScreen.y - 118f)
                    lineTo(carScreen.x + 48f, carScreen.y - 118f)
                    close()
                }
                drawPath(
                    conePath,
                    Brush.verticalGradient(
                        colors = listOf(accent.copy(alpha = 0.0f), accent.copy(alpha = 0.34f)),
                        startY = carScreen.y - 118f,
                        endY = carScreen.y - 24f
                    )
                )
                // Draw larger custom Octavia Mk1 car bitmap centered at carScreen
                val markerH = (86f + (animatedZoom * 0.9f)).coerceIn(82f, 112f).roundToInt()
                val aspect = octaviaMarker.width.toFloat() / octaviaMarker.height.coerceAtLeast(1).toFloat()
                val markerW = (markerH * aspect).roundToInt().coerceAtLeast(38)
                drawImage(
                    image = octaviaMarker,
                    dstOffset = IntOffset(
                        (carScreen.x - markerW / 2f).roundToInt(),
                        (carScreen.y - markerH / 2f).roundToInt()
                    ),
                    dstSize = IntSize(markerW, markerH)
                )
            }
        }
    }
}

private fun elevationColor(
    elevationM: Float,
    valley: Color,
    mid: Color,
    peak: Color
): Color = when {
    elevationM >= 1000f -> peak
    elevationM >= 600f -> mid
    else -> valley
}

private fun DrawScope.drawProjectedRoad(
    points: List<GpsPoint>,
    glowColor: Color,
    coreColor: Color,
    coreWidth: Float,
    project: (Double, Double) -> Offset?
) {
    if (points.size < 2) return
    val path = Path()
    var started = false
    points.forEach { pt ->
        val p = project(pt.latitude, pt.longitude)
        if (p != null) {
            if (!started) {
                path.moveTo(p.x, p.y)
                started = true
            } else {
                path.lineTo(p.x, p.y)
            }
        }
    }
    if (!started) return
    drawPath(
        path,
        glowColor,
        style = Stroke(width = coreWidth * 2.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path,
        coreColor,
        style = Stroke(width = coreWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun Modifier.pointerInputTransform(
    currentZoom: Float,
    camLat: Double,
    onTransform: (panLatDelta: Double, panLonDelta: Double, zoomFactor: Float) -> Unit
): Modifier = pointerInput(currentZoom, camLat) {
    detectTransformGestures { _, pan, zoom, _ ->
        val pxPerKm = (size.width / 480f) * currentZoom
        val kmPerDegLon = KM_PER_DEG_LAT * cos(camLat * DEG_TO_RAD)
        val dLat = (pan.y / pxPerKm) / KM_PER_DEG_LAT
        val dLon = (-pan.x / pxPerKm) / kmPerDegLon
        onTransform(dLat, dLon, zoom)
    }
}
