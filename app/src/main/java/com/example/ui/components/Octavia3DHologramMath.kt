package com.example.ui.components

import com.example.R
import kotlin.math.abs

/** Exact showcase angles requested for Info 360°. */
val HOLO_SHOWCASE_ANGLES = listOf(0, 45, 90, 135, 315)

/** All 8 real rendered Octavia turntable angle steps. */
val OCTAVIA_TURNTABLE_STEPS = listOf(0, 45, 90, 135, 180, 225, 270, 315)

fun octaviaTurntableDrawableFor(snappedDeg: Int): Int = when (((snappedDeg % 360) + 360) % 360) {
    0 -> R.drawable.octavia_angle_0
    45 -> R.drawable.octavia_angle_45
    90 -> R.drawable.octavia_angle_90
    135 -> R.drawable.octavia_angle_135
    180 -> R.drawable.octavia_angle_180
    225 -> R.drawable.octavia_angle_225
    270 -> R.drawable.octavia_angle_270
    else -> R.drawable.octavia_angle_315
}

/**
 * Maps any continuous turntable angle [0..360) to the single active subsystem key:
 * - 0°   -> motor
 * - 45°  -> podvozek
 * - 90°  -> elektro
 * - 135° -> interier
 * - 315° -> karoserie
 */
fun activeSubsystemKeyForAngle(rawAngleDeg: Float): String {
    val deg = ((rawAngleDeg % 360f) + 360f) % 360f
    var bestKey = "motor"
    var bestDist = Float.MAX_VALUE
    val stops = listOf(
        0f to "motor",
        45f to "podvozek",
        90f to "elektro",
        135f to "interier",
        315f to "karoserie"
    )
    stops.forEach { (stopDeg, key) ->
        val rawDiff = abs(deg - stopDeg)
        val wrappedDiff = minOf(rawDiff, 360f - rawDiff)
        if (wrappedDiff < bestDist) {
            bestDist = wrappedDiff
            bestKey = key
        }
    }
    return bestKey
}

/**
 * Nearest canonical stop degree for clean indicator display (0, 45, 90, 135, 315).
 */
fun nearestShowcaseAngle(rawAngleDeg: Float): Int {
    val deg = ((rawAngleDeg % 360f) + 360f) % 360f
    return HOLO_SHOWCASE_ANGLES.minByOrNull { s ->
        val d = abs(deg - s)
        minOf(d, 360f - d)
    } ?: 0
}
