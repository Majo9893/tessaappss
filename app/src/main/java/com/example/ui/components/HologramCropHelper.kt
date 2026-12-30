package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import android.os.Build
import android.util.LruCache
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Normalized crop rectangle in [0f..1f] relative to the source drawable's width/height.
 */
data class HoloCropRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val widthFrac: Float get() = (right - left).coerceAtLeast(0.01f)
    val heightFrac: Float get() = (bottom - top).coerceAtLeast(0.01f)

    fun toPixelRect(imgWidth: Int, imgHeight: Int): Rect {
        val l = (left.coerceIn(0f, 0.99f) * imgWidth).roundToInt()
        val t = (top.coerceIn(0f, 0.99f) * imgHeight).roundToInt()
        val r = (right.coerceIn(left + 0.01f, 1f) * imgWidth).roundToInt().coerceAtLeast(l + 1)
        val b = (bottom.coerceIn(top + 0.01f, 1f) * imgHeight).roundToInt().coerceAtLeast(t + 1)
        return Rect(l, t, r, b)
    }

    /** Aspect ratio of this crop assuming a 16:9 (2048x1152) source image. */
    fun aspectRatio(sourceAspect: Float = 16f / 9f): Float =
        (widthFrac * sourceAspect) / heightFrac
}

data class HoloCropSpec(
    val resId: Int,
    val crop: HoloCropRect? = null
)

/** Clean zoomed crop of the engine bay removing side legend text from the blueprint JPG. */
val ENGINE_BAY_VIEW_CROP = HoloCropRect(0.09f, 0.17f, 0.78f, 0.89f)

/**
 * Helper to create a tight crop around a single normalized zone inside the engine bay JPG,
 * expanded generously so surrounding hoses/context stay visible while focusing exclusively on the part.
 */
private fun bayZoomCrop(cx: Float, cy: Float, halfW: Float = 0.17f, halfH: Float = 0.20f): HoloCropRect {
    val l = (cx - halfW).coerceIn(0.08f, 0.78f - halfW * 2f)
    val t = (cy - halfH).coerceIn(0.14f, 0.90f - halfH * 2f)
    val r = (l + halfW * 2f).coerceAtMost(0.84f)
    val b = (t + halfH * 2f).coerceAtMost(0.92f)
    return HoloCropRect(l, t, r, b)
}

/**
 * Maps any Info 360° part key + active style variant to the exact SINGLE cropped car/part
 * blueprint (never showing all 3 cars or all 6–10 grid cards together in Split-Screen!).
 */
fun cropSpecForSplitPart(
    partKey: String,
    variantId: String,
    fallbackRes: Int
): HoloCropSpec = when (partKey) {
    // --- KAROSERIE (3-car & 2-car comparison sheets -> single selected car/part!) ---
    "kar_predni_naraznik" -> when (variantId) {
        "facelift" -> HoloCropSpec(R.drawable.octavia_holo_front_variants, HoloCropRect(0.00f, 0.23f, 0.33f, 0.89f))
        "rs" -> HoloCropSpec(R.drawable.octavia_holo_front_variants, HoloCropRect(0.333f, 0.23f, 0.666f, 0.89f))
        "rs_lip" -> HoloCropSpec(R.drawable.octavia_holo_front_rs_lip, HoloCropRect(0.04f, 0.06f, 0.96f, 0.95f))
        else -> HoloCropSpec(R.drawable.octavia_holo_front_variants, HoloCropRect(0.00f, 0.23f, 0.33f, 0.89f))
    }

    "kar_zadni_naraznik" -> when (variantId) {
        "facelift" -> HoloCropSpec(R.drawable.octavia_holo_rear_variants, HoloCropRect(0.00f, 0.23f, 0.33f, 0.89f))
        "pdc" -> HoloCropSpec(R.drawable.octavia_holo_rear_variants, HoloCropRect(0.333f, 0.23f, 0.666f, 0.89f))
        "difuzor" -> HoloCropSpec(R.drawable.octavia_holo_rear_variants, HoloCropRect(0.667f, 0.23f, 1.00f, 0.89f))
        else -> HoloCropSpec(R.drawable.octavia_holo_rear_variants, HoloCropRect(0.00f, 0.23f, 0.33f, 0.89f))
    }

    "kar_kapota" -> when (variantId) {
        "facelift" -> HoloCropSpec(R.drawable.octavia_holo_grille_variants, HoloCropRect(0.01f, 0.17f, 0.495f, 0.87f))
        "honeycomb" -> HoloCropSpec(R.drawable.octavia_holo_grille_variants, HoloCropRect(0.505f, 0.17f, 0.99f, 0.87f))
        else -> HoloCropSpec(R.drawable.octavia_holo_grille_variants, HoloCropRect(0.01f, 0.17f, 0.495f, 0.87f))
    }

    "kar_svetla" -> when (variantId) {
        "halogen" -> HoloCropSpec(R.drawable.octavia_holo_headlight_variants, HoloCropRect(0.01f, 0.21f, 0.33f, 0.82f))
        "xenon" -> HoloCropSpec(R.drawable.octavia_holo_headlight_variants, HoloCropRect(0.335f, 0.21f, 0.665f, 0.82f))
        "led_angel" -> HoloCropSpec(R.drawable.octavia_holo_headlight_variants, HoloCropRect(0.67f, 0.21f, 0.99f, 0.82f))
        else -> HoloCropSpec(R.drawable.octavia_holo_headlight_variants, HoloCropRect(0.01f, 0.21f, 0.33f, 0.82f))
    }

    "kar_kola" -> when (variantId) {
        "17_sport" -> HoloCropSpec(R.drawable.octavia_holo_wheel_variants, HoloCropRect(0.02f, 0.20f, 0.49f, 0.85f))
        "15_triton" -> HoloCropSpec(R.drawable.octavia_holo_wheel_variants, HoloCropRect(0.51f, 0.20f, 0.98f, 0.85f))
        else -> HoloCropSpec(R.drawable.octavia_holo_wheel_variants, HoloCropRect(0.02f, 0.20f, 0.49f, 0.85f))
    }

    // --- MOTOR (5×2 engine grid single cards + zoomed engine-bay crops for bay-only parts!) ---
    "motor_blok" -> HoloCropSpec(R.drawable.octavia_holo_engine_grid, HoloCropRect(0.036f, 0.145f, 0.217f, 0.530f))
    "motor_turbo" -> HoloCropSpec(R.drawable.octavia_holo_engine_grid, HoloCropRect(0.226f, 0.145f, 0.405f, 0.530f))
    "motor_baterie" -> HoloCropSpec(R.drawable.octavia_holo_engine_grid, HoloCropRect(0.412f, 0.145f, 0.589f, 0.530f))
    "motor_vstriky" -> HoloCropSpec(R.drawable.octavia_holo_engine_grid, HoloCropRect(0.597f, 0.145f, 0.775f, 0.530f))
    "motor_starter" -> HoloCropSpec(R.drawable.octavia_holo_engine_grid, HoloCropRect(0.783f, 0.145f, 0.962f, 0.530f))
    "motor_sani" -> HoloCropSpec(R.drawable.octavia_holo_engine_grid, HoloCropRect(0.036f, 0.548f, 0.217f, 0.935f))
    "motor_expanzka" -> HoloCropSpec(R.drawable.octavia_holo_engine_grid, HoloCropRect(0.226f, 0.548f, 0.405f, 0.935f))
    "motor_palivovy_filtr" -> HoloCropSpec(R.drawable.octavia_holo_engine_grid, HoloCropRect(0.412f, 0.548f, 0.589f, 0.935f))
    "motor_alternator" -> HoloCropSpec(R.drawable.octavia_holo_engine_grid, HoloCropRect(0.597f, 0.548f, 0.775f, 0.935f))
    "motor_olej" -> HoloCropSpec(R.drawable.octavia_holo_engine_grid, HoloCropRect(0.783f, 0.548f, 0.962f, 0.935f))
    // Bay-specific focused crops (no duplicate cards in 5×2 grid)
    "motor_egr" -> HoloCropSpec(R.drawable.octavia_holo_engine_bay, bayZoomCrop(0.44f, 0.40f, 0.16f, 0.19f))
    "motor_rozvody" -> HoloCropSpec(R.drawable.octavia_holo_engine_bay, bayZoomCrop(0.31f, 0.58f, 0.15f, 0.22f))
    "motor_ostrikovace" -> HoloCropSpec(R.drawable.octavia_holo_engine_bay, bayZoomCrop(0.20f, 0.67f, 0.15f, 0.20f))

    // --- PODVOZEK (3×2 chassis grid -> single card!) ---
    "podv_predni" -> HoloCropSpec(R.drawable.octavia_holo_chassis_grid, HoloCropRect(0.036f, 0.145f, 0.340f, 0.535f))
    "podv_zadni" -> HoloCropSpec(R.drawable.octavia_holo_chassis_grid, HoloCropRect(0.349f, 0.145f, 0.651f, 0.535f))
    "podv_tlumice" -> HoloCropSpec(R.drawable.octavia_holo_chassis_grid, HoloCropRect(0.660f, 0.145f, 0.964f, 0.535f))
    "podv_brzdy" -> HoloCropSpec(R.drawable.octavia_holo_chassis_grid, HoloCropRect(0.036f, 0.553f, 0.340f, 0.945f))
    "podv_rizeni" -> HoloCropSpec(R.drawable.octavia_holo_chassis_grid, HoloCropRect(0.349f, 0.553f, 0.651f, 0.945f))
    "podv_vyfuk" -> HoloCropSpec(R.drawable.octavia_holo_chassis_grid, HoloCropRect(0.660f, 0.553f, 0.964f, 0.945f))

    // --- ELEKTROINSTALACE (3×2 wiring grid -> single card; el_predni shows headlight + animated T10 harness!) ---
    "el_predni" -> HoloCropSpec(R.drawable.octavia_holo_headlight_variants, HoloCropRect(0.335f, 0.21f, 0.665f, 0.82f))
    "el_motor" -> HoloCropSpec(R.drawable.octavia_holo_wiring_grid, HoloCropRect(0.348f, 0.145f, 0.651f, 0.535f))
    "el_dvere" -> HoloCropSpec(R.drawable.octavia_holo_wiring_grid, HoloCropRect(0.660f, 0.145f, 0.964f, 0.535f))
    "el_pojistky" -> HoloCropSpec(R.drawable.octavia_holo_wiring_grid, HoloCropRect(0.036f, 0.553f, 0.338f, 0.945f))
    "el_kufr" -> HoloCropSpec(R.drawable.octavia_holo_wiring_grid, HoloCropRect(0.348f, 0.553f, 0.651f, 0.945f))
    "el_audio" -> HoloCropSpec(R.drawable.octavia_holo_wiring_grid, HoloCropRect(0.660f, 0.553f, 0.964f, 0.945f))

    // --- INTERIÉR (smooth focused zoom directly on each cabin zone) ---
    "int_volant" -> HoloCropSpec(fallbackRes, HoloCropRect(0.22f, 0.20f, 0.62f, 0.62f))
    "int_palubka" -> HoloCropSpec(fallbackRes, HoloCropRect(0.25f, 0.12f, 0.77f, 0.48f))
    "int_dvere_ambient" -> HoloCropSpec(fallbackRes, HoloCropRect(0.02f, 0.28f, 0.44f, 0.84f))
    "int_radio" -> HoloCropSpec(fallbackRes, HoloCropRect(0.28f, 0.18f, 0.74f, 0.58f))
    "int_sedacky" -> HoloCropSpec(fallbackRes, HoloCropRect(0.42f, 0.24f, 0.94f, 0.80f))
    "int_obd" -> HoloCropSpec(fallbackRes, HoloCropRect(0.16f, 0.28f, 0.58f, 0.72f))

    else -> HoloCropSpec(fallbackRes, null)
}

/**
 * Tight zoom crop on `octavia_holo_engine_bay` when user clicks a part from the engine bay schematic
 * (used for the crisp bay-focus transition or bay-only detail fallback).
 */
fun engineBayCardThumbnailCrop(partKey: String): HoloCropSpec? = when (partKey) {
    "motor_blok",
    "motor_turbo",
    "motor_baterie",
    "motor_vstriky",
    "motor_starter",
    "motor_sani",
    "motor_expanzka",
    "motor_palivovy_filtr",
    "motor_alternator",
    "motor_olej",
    "motor_egr",
    "motor_rozvody",
    "motor_ostrikovace",
    "podv_predni",
    "podv_zadni",
    "podv_tlumice",
    "podv_brzdy",
    "podv_rizeni",
    "podv_vyfuk",
    "el_predni",
    "el_motor",
    "el_dvere",
    "el_pojistky",
    "el_kufr",
    "el_audio" -> cropSpecForSplitPart(partKey, "", R.drawable.octavia_holo_engine_bay)
    else -> null
}

private object HoloBitmapCache {
    // 16 MB LRU cache keeps cropped blueprints instant across Podofo recompositions.
    private const val MAX_BYTES = 16 * 1024 * 1024
    val cache = object : LruCache<String, Bitmap>(MAX_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }
}

private fun decodeCroppedBitmap(context: Context, resId: Int, crop: HoloCropRect?): Bitmap? {
    val key = "${resId}_${crop?.left}_${crop?.top}_${crop?.right}_${crop?.bottom}"
    HoloBitmapCache.cache.get(key)?.let { return it }

    return runCatching {
        val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
        val bmp = if (crop == null) {
            opts.inSampleSize = 1
            BitmapFactory.decodeResource(context.resources, resId, opts)
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, bounds)
            val region = crop.toPixelRect(bounds.outWidth.coerceAtLeast(1), bounds.outHeight.coerceAtLeast(1))
            context.resources.openRawResource(resId).use { stream ->
                @Suppress("DEPRECATION")
                val decoder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    BitmapRegionDecoder.newInstance(stream)
                } else {
                    BitmapRegionDecoder.newInstance(stream, false)
                }
                val result = decoder?.decodeRegion(region, opts)
                decoder?.recycle()
                result
            }
        }
        if (bmp != null) {
            HoloBitmapCache.cache.put(key, bmp)
        }
        bmp
    }.getOrNull()
}

/**
 * Displays either a full hologram drawable or a razor-sharp cached region crop decoded off the main thread.
 */
@Composable
fun CroppedHologramImage(
    resId: Int,
    crop: HoloCropRect?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    onAspectKnown: ((Float) -> Unit)? = null
) {
    val context = LocalContext.current
    val cacheKey = remember(resId, crop) { "${resId}_${crop}" }
    val imageBitmap by produceState<ImageBitmap?>(initialValue = null, cacheKey) {
        val bmp = withContext(Dispatchers.IO) { decodeCroppedBitmap(context, resId, crop) }
        if (bmp != null && bmp.height > 0) {
            onAspectKnown?.invoke(bmp.width.toFloat() / bmp.height.toFloat())
            value = bmp.asImageBitmap()
        }
    }

    val loaded = imageBitmap
    if (loaded != null) {
        Image(
            bitmap = loaded,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.background(Color(0xFF030914)), contentAlignment = Alignment.Center) {}
    }
}

private data class WiringLine(
    val pinLabel: String,
    val wireLabel: String,
    val color: Color,
    val startYFrac: Float,
    val endYFrac: Float,
    val elbowXFrac: Float
)

/**
 * Animated T10 headlight connector & wiring harness overlay for `el_predni`
 * showing glowing electric current pulses flowing along color-coded wires
 * from the Octavia Mk1 T10 plug straight into the headlight housing.
 */
@Composable
fun HeadlightWiringOverlay(modifier: Modifier = Modifier) {
    val inf = rememberInfiniteTransition(label = "headlight_wiring")
    val pulse by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2100, easing = LinearEasing), RepeatMode.Restart),
        label = "wire_pulse"
    )
    val glow by inf.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse),
        label = "wire_glow"
    )
    val textMeasurer = rememberTextMeasurer()

    val wires = remember {
        listOf(
            WiringLine("P1", "Blinkr", Color(0xFFFFB74D), 0.24f, 0.34f, 0.27f),
            WiringLine("P3", "Dálkové", Color(0xFFE0FFFF), 0.35f, 0.42f, 0.30f),
            WiringLine("P4", "Tlumené", Color(0xFFFFD600), 0.46f, 0.49f, 0.32f),
            WiringLine("P5/7", "Obrys", Color(0xFF00E5FF), 0.57f, 0.56f, 0.30f),
            WiringLine("P8/9", "Kostra", Color(0xFFB0BEC5), 0.68f, 0.63f, 0.27f),
            WiringLine("P10", "Sklon", Color(0xFF22E568), 0.79f, 0.70f, 0.25f)
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // T10 Connector body on the left side
        val plugX = w * 0.03f
        val plugW = w * 0.145f
        val plugTop = h * 0.19f
        val plugH = h * 0.66f

        drawRoundRect(
            color = Color(0xE8041020),
            topLeft = Offset(plugX, plugTop),
            size = Size(plugW, plugH),
            cornerRadius = CornerRadius(14f, 14f)
        )
        drawRoundRect(
            color = Color(0xFF00E5FF).copy(alpha = 0.75f * glow),
            topLeft = Offset(plugX, plugTop),
            size = Size(plugW, plugH),
            cornerRadius = CornerRadius(14f, 14f),
            style = Stroke(width = 2.2f)
        )

        val headerRes = textMeasurer.measure(
            text = "T10",
            style = TextStyle(color = Color(0xFF00E5FF), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
        )
        drawText(
            textLayoutResult = headerRes,
            topLeft = Offset(plugX + (plugW - headerRes.size.width) / 2f, plugTop + 6f)
        )

        // Glowing target socket on headlight housing
        val targetX = w * 0.42f
        wires.forEachIndexed { idx, wire ->
            val sy = h * wire.startYFrac
            val ey = h * wire.endYFrac
            val sx = plugX + plugW
            val ex = w * wire.elbowXFrac

            val path = Path().apply {
                moveTo(sx, sy)
                lineTo(ex, sy)
                lineTo(targetX - 18f, ey)
                lineTo(targetX, ey)
            }

            // Soft outer glow cable
            drawPath(
                path = path,
                color = wire.color.copy(alpha = 0.25f * glow),
                style = Stroke(width = 9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Crisp wire insulation core
            drawPath(
                path = path,
                color = wire.color.copy(alpha = 0.85f),
                style = Stroke(width = 3.0f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Animated flowing dashed current overlay
            drawPath(
                path = path,
                color = Color.White.copy(alpha = 0.88f),
                style = Stroke(
                    width = 2.2f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 24f), phase = -pulse * 72f)
                )
            )

            // Travelling bright electric spark bead along each wire
            val t = (pulse + idx * 0.14f) % 1f
            val bx: Float
            val by: Float
            when {
                t < 0.35f -> {
                    val lt = t / 0.35f
                    bx = sx + (ex - sx) * lt
                    by = sy
                }
                t < 0.85f -> {
                    val lt = (t - 0.35f) / 0.50f
                    bx = ex + (targetX - 18f - ex) * lt
                    by = sy + (ey - sy) * lt
                }
                else -> {
                    val lt = (t - 0.85f) / 0.15f
                    bx = (targetX - 18f) + 18f * lt
                    by = ey
                }
            }
            drawCircle(
                color = wire.color.copy(alpha = 0.55f),
                radius = 9f,
                center = Offset(bx, by)
            )
            drawCircle(
                color = Color.White,
                radius = 4f,
                center = Offset(bx, by)
            )

            // Pin terminal dot on connector & headlight end
            drawCircle(color = wire.color, radius = 4.5f, center = Offset(sx, sy))
            drawCircle(color = wire.color, radius = 5f, center = Offset(targetX, ey))
            drawCircle(color = Color.White, radius = 2.2f, center = Offset(targetX, ey))

            // Compact pin label inside T10 connector block
            val labelText = "${wire.pinLabel} ${wire.wireLabel}"
            val res = textMeasurer.measure(
                text = labelText,
                style = TextStyle(color = Color.White, fontSize = 7.5.sp, fontWeight = FontWeight.Bold)
            )
            drawText(
                textLayoutResult = res,
                topLeft = Offset(plugX + 6f, sy - res.size.height / 2f)
            )
        }

        // Subtle glowing lens pulse ring on the right side (headlight connection side)
        val haloCenter = Offset(w * 0.54f, h * 0.52f)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFF00E5FF).copy(alpha = 0.28f * glow), Color.Transparent),
                center = haloCenter,
                radius = minOf(w, h) * 0.24f
            ),
            radius = minOf(w, h) * 0.24f,
            center = haloCenter
        )
    }
}
