package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.services.NavRoute
import com.example.ui.theme.LocalHudPalette
import org.json.JSONArray
import java.io.ByteArrayOutputStream

private const val DEFAULT_MAP_LAT = 50.0755
private const val DEFAULT_MAP_LON = 14.4378

/**
 * Real original interactive 3D map of Czechia powered by MapLibre GL JS + OpenFreeMap Liberty
 * vector tiles (no API key required!).
 * Renders real streets, rivers, Czech labels, 3D extruded buildings, active route GeoJSON polyline,
 * and an enlarged rotating Škoda Octavia Mk1 marker embedded from R.drawable.octavia_nav_marker_cutout.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun RealCzechMap3D(
    carLat: Double?,
    carLon: Double?,
    carBearingDeg: Float,
    gpsConnected: Boolean,
    is3dMode: Boolean,
    zoomLevel: Float,
    recenterNonce: Int,
    activeRoute: NavRoute?,
    onMapError: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current

    if (isPreview) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFF061529)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Map, contentDescription = null, tint = palette.accent, modifier = Modifier.size(44.dp))
                Spacer(Modifier.height(6.dp))
                Text("Originální 3D mapa Česka", color = palette.textPrimary, style = MaterialTheme.typography.titleMedium)
            }
        }
        return
    }

    val markerBase64 = remember(context) { encodeMarkerBase64(context) }
    val initLat = carLat ?: DEFAULT_MAP_LAT
    val initLon = carLon ?: DEFAULT_MAP_LON
    val initZoom = mapZoomForControl(zoomLevel)
    val htmlDoc = remember(markerBase64) {
        buildMapLibreHtml(
            initLat = initLat,
            initLon = initLon,
            initZoom = initZoom,
            initPitch = if (is3dMode) 58 else 0,
            markerDataUrl = "data:image/png;base64,$markerBase64"
        )
    }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pageReady by remember { mutableStateOf(false) }

    // Push live GPS car coordinate & bearing updates
    LaunchedEffect(pageReady, carLat, carLon, carBearingDeg, gpsConnected) {
        if (!pageReady) return@LaunchedEffect
        val lat = carLat ?: DEFAULT_MAP_LAT
        val lon = carLon ?: DEFAULT_MAP_LON
        webViewRef?.evaluateJavascript(
            "window.octaUpdateCar && window.octaUpdateCar($lat, $lon, $carBearingDeg, $gpsConnected);",
            null
        )
    }

    // Push 3D tilt & zoom updates
    LaunchedEffect(pageReady, is3dMode, zoomLevel) {
        if (!pageReady) return@LaunchedEffect
        val pitch = if (is3dMode) 60 else 0
        val mz = mapZoomForControl(zoomLevel)
        webViewRef?.evaluateJavascript(
            "window.octaSetCamera && window.octaSetCamera($mz, $pitch);",
            null
        )
    }

    // Recenter on GPS button press
    LaunchedEffect(pageReady, recenterNonce) {
        if (!pageReady || recenterNonce == 0) return@LaunchedEffect
        val lat = carLat ?: DEFAULT_MAP_LAT
        val lon = carLon ?: DEFAULT_MAP_LON
        val pitch = if (is3dMode) 60 else 0
        val mz = mapZoomForControl(zoomLevel).coerceAtLeast(15.4)
        webViewRef?.evaluateJavascript(
            "window.octaCenterOnCar && window.octaCenterOnCar($lat, $lon, $carBearingDeg, $mz, $pitch);",
            null
        )
    }

    // Push active turn-by-turn route GeoJSON
    LaunchedEffect(pageReady, activeRoute) {
        if (!pageReady) return@LaunchedEffect
        if (activeRoute == null || activeRoute.points.size < 2) {
            webViewRef?.evaluateJavascript("window.octaSetRoute && window.octaSetRoute(null);", null)
        } else {
            val coords = JSONArray()
            activeRoute.points.forEach { pt ->
                coords.put(JSONArray().put(pt.longitude).put(pt.latitude))
            }
            webViewRef?.evaluateJavascript("window.octaSetRoute && window.octaSetRoute(${coords});", null)
        }
    }

    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                setBackgroundColor(android.graphics.Color.parseColor("#040E1C"))
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    databaseEnabled = true
                    setGeolocationEnabled(true)
                    mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    cacheMode = WebSettings.LOAD_DEFAULT
                    useWideViewPort = true
                    loadWithOverviewMode = true
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onGeolocationPermissionsShowPrompt(
                        origin: String?,
                        callback: GeolocationPermissions.Callback?
                    ) {
                        callback?.invoke(origin, true, false)
                    }
                }
                addJavascriptInterface(
                    object {
                        @JavascriptInterface
                        fun reportError(msg: String) {
                            post { onMapError?.invoke(msg) }
                        }
                    },
                    "OctaBridge"
                )
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        pageReady = true
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?
                    ) {
                        if (request?.isForMainFrame == true) {
                            onMapError?.invoke(error?.description?.toString() ?: "Chyba načítání 3D mapy")
                        }
                    }
                }
                loadDataWithBaseURL(
                    "https://tiles.openfreemap.org/",
                    htmlDoc,
                    "text/html",
                    "UTF-8",
                    null
                )
                webViewRef = this
            }
        },
        modifier = modifier.fillMaxSize()
    )
}

private fun mapZoomForControl(controlZoom: Float): Double {
    return when {
        controlZoom <= 1.0f -> 7.2
        controlZoom <= 2.5f -> 11.5
        controlZoom <= 5.0f -> 13.5
        controlZoom <= 10.0f -> 14.8
        controlZoom <= 16.0f -> 15.8
        controlZoom <= 26.0f -> 16.6
        else -> 17.5
    }
}

private fun encodeMarkerBase64(context: Context): String {
    return runCatching {
        val raw = BitmapFactory.decodeResource(context.resources, R.drawable.octavia_nav_marker_cutout)
            ?: return ""
        val targetH = 128
        val aspect = raw.width.toFloat() / raw.height.coerceAtLeast(1).toFloat()
        val targetW = (targetH * aspect).toInt().coerceAtLeast(48)
        val scaled = Bitmap.createScaledBitmap(raw, targetW, targetH, true)
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.PNG, 92, baos)
        Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    }.getOrDefault("")
}

private fun buildMapLibreHtml(
    initLat: Double,
    initLon: Double,
    initZoom: Double,
    initPitch: Int,
    markerDataUrl: String
): String = """
<!DOCTYPE html>
<html lang="cs">
<head>
<meta charset="utf-8"/>
<meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no"/>
<link href="https://unpkg.com/maplibre-gl@4.7.1/dist/maplibre-gl.css" rel="stylesheet"/>
<script src="https://unpkg.com/maplibre-gl@4.7.1/dist/maplibre-gl.js"></script>
<style>
  html, body, #map { margin:0; padding:0; width:100%; height:100%; background:#0b1a29; overflow:hidden; }
  .octa-car-wrap {
    width: 84px; height: 102px; display:flex; align-items:center; justify-content:center;
    pointer-events:none; filter: drop-shadow(0 0 18px rgba(0, 229, 255, 0.85));
  }
  .octa-car-wrap img {
    width: 68px; height: auto; transform-origin: center center; transition: transform 0.25s linear;
  }
  .octa-halo {
    position:absolute; width:74px; height:74px; border-radius:50%;
    background: radial-gradient(circle, rgba(0,229,255,0.40) 0%, rgba(0,229,255,0.10) 58%, rgba(0,229,255,0) 76%);
    border: 2px solid rgba(0, 229, 255, 0.72);
  }
  .octa-pulse {
    position:absolute; width:68px; height:68px; border-radius:50%;
    border: 2.5px solid rgba(0, 229, 255, 0.82);
    animation: pulse 1.9s infinite ease-out;
  }
  @keyframes pulse {
    0% { transform: scale(0.65); opacity: 0.92; }
    100% { transform: scale(1.75); opacity: 0; }
  }
  .maplibregl-ctrl-attrib { opacity: 0.45; font-size: 9px; }
</style>
</head>
<body>
<div id="map"></div>
<script>
  let map;
  try {
    if (typeof maplibregl === 'undefined' || !maplibregl.supported()) {
      window.OctaBridge && window.OctaBridge.reportError('WebGL nebo MapLibre není dostupný');
    } else {
      map = new maplibregl.Map({
        container: 'map',
        style: 'https://tiles.openfreemap.org/styles/fiord',
        center: [$initLon, $initLat],
        zoom: $initZoom,
        pitch: $initPitch,
        bearing: 0,
        antialias: true,
        maxPitch: 75
      });
    }
  } catch (err) {
    window.OctaBridge && window.OctaBridge.reportError('WebGL chyba: ' + err.message);
  }
  if (map) {
    setTimeout(() => {
      try {
        if (!map.isStyleLoaded()) {
          window.OctaBridge && window.OctaBridge.reportError('Časový limit načítání 3D mapy');
        }
      } catch (e) {}
    }, 9000);
    map.on('error', (e) => {
      if (e && e.error && e.error.message && e.error.message.toLowerCase().includes('webgl')) {
        window.OctaBridge && window.OctaBridge.reportError(e.error.message);
      }
    });
  }

  const carEl = document.createElement('div');
  carEl.className = 'octa-car-wrap';
  carEl.innerHTML = '<div class="octa-halo"></div><div class="octa-pulse"></div><img id="octaImg" src="$markerDataUrl" alt="Octavia"/>';

  const carMarker = map ? new maplibregl.Marker({ element: carEl, rotationAlignment: 'map', pitchAlignment: 'map' })
    .setLngLat([$initLon, $initLat])
    .addTo(map) : null;

  let followGps = true;
  if (map) {
    map.on('dragstart', () => { followGps = false; });
    map.on('load', () => {
    // Boost real 3D extruded building heights slightly for awesome head-unit clarity
    const layers = map.getStyle().layers || [];
    for (const layer of layers) {
      if (layer.type === 'fill-extrusion') {
        map.setPaintProperty(layer.id, 'fill-extrusion-opacity', 0.88);
      }
    }
    if (!layers.some(l => l.id === 'octa-3d-buildings')) {
      const labelLayer = layers.find(l => l.type === 'symbol' && l.layout && l.layout['text-field']);
      try {
        map.addLayer({
          id: 'octa-3d-buildings',
          source: 'openmaptiles',
          'source-layer': 'building',
          type: 'fill-extrusion',
          minzoom: 13.0,
          paint: {
            'fill-extrusion-color': '#354f68',
            'fill-extrusion-height': ['coalesce', ['get', 'render_height'], 14],
            'fill-extrusion-base': ['coalesce', ['get', 'render_min_height'], 0],
            'fill-extrusion-opacity': 0.80
          }
        }, labelLayer ? labelLayer.id : undefined);
      } catch (e) {}
    }

    map.addSource('octa-route', {
      type: 'geojson',
      data: { type: 'FeatureCollection', features: [] }
    });
    map.addLayer({
      id: 'octa-route-outer',
      type: 'line',
      source: 'octa-route',
      layout: { 'line-join': 'round', 'line-cap': 'round' },
      paint: { 'line-color': '#00d9ff', 'line-width': 18, 'line-opacity': 0.24 }
    });
    map.addLayer({
      id: 'octa-route-glow',
      type: 'line',
      source: 'octa-route',
      layout: { 'line-join': 'round', 'line-cap': 'round' },
      paint: { 'line-color': '#22f0ff', 'line-width': 10, 'line-opacity': 0.58 }
    });
    map.addLayer({
      id: 'octa-route-line',
      type: 'line',
      source: 'octa-route',
      layout: { 'line-join': 'round', 'line-cap': 'round' },
      paint: { 'line-color': '#b8fbff', 'line-width': 4.5, 'line-opacity': 0.98 }
    });
    });
  }

  window.octaUpdateCar = function(lat, lon, bearing, gpsConnected) {
    if (!map || !carMarker) return;
    carMarker.setLngLat([lon, lat]);
    const img = document.getElementById('octaImg');
    if (img) {
      img.style.transform = 'rotate(' + bearing + 'deg)';
    }
    if (followGps && gpsConnected) {
      map.easeTo({ center: [lon, lat], bearing: bearing, duration: 550 });
    }
  };

  window.octaSetCamera = function(zoom, pitch) {
    if (!map) return;
    map.easeTo({ zoom: zoom, pitch: pitch, duration: 420 });
  };

  window.octaCenterOnCar = function(lat, lon, bearing, zoom, pitch) {
    if (!map || !carMarker) return;
    followGps = true;
    carMarker.setLngLat([lon, lat]);
    map.flyTo({ center: [lon, lat], zoom: zoom, pitch: pitch, bearing: bearing || 0, duration: 700 });
  };

  window.octaSetRoute = function(coords) {
    if (!map) return;
    const src = map.getSource('octa-route');
    if (!src) return;
    if (!coords || coords.length < 2) {
      src.setData({ type: 'FeatureCollection', features: [] });
      return;
    }
    src.setData({
      type: 'Feature',
      geometry: { type: 'LineString', coordinates: coords }
    });
    const bounds = coords.reduce((b, c) => b.extend(c), new maplibregl.LngLatBounds(coords[0], coords[0]));
    followGps = false;
    map.fitBounds(bounds, { padding: 70, pitch: 48, duration: 800 });
  };
</script>
</body>
</html>
""".trimIndent()
