package com.example.services

import java.util.Locale
import kotlin.math.roundToInt

data class VoiceNavState(
    val activeStepIndex: Int = 0,
    val totalSteps: Int = 0,
    val nextInstructionCs: String = "",
    val nextManeuverType: String = "straight",
    val distanceToNextMeters: Int = 0,
    val remainingDistanceMeters: Double = 0.0,
    val remainingDurationSeconds: Double = 0.0,
    val hasArrived: Boolean = false,
    val isMuted: Boolean = false
)

data class NavAnnouncement(
    val textCs: String,
    val isArrival: Boolean = false
)

/**
 * Pure Kotlin tracker for Czech turn-by-turn voice navigation announcements.
 * Deduplicates step transitions and distance thresholds (250 m / 80 m / arrival)
 * so Tessa never repeats the same prompt on consecutive GPS ticks.
 */
class VoiceNavigationTracker {

    private var currentStepIndex = 0
    private var hasArrived = false
    private val announcedBuckets = mutableSetOf<String>()
    private var lastAnnouncementText: String? = null

    fun reset() {
        currentStepIndex = 0
        hasArrived = false
        announcedBuckets.clear()
        lastAnnouncementText = null
    }

    fun onRouteStarted(route: NavRoute, isMuted: Boolean): Pair<VoiceNavState, NavAnnouncement> {
        reset()
        val firstStep = route.steps.firstOrNull()
        val distKm = route.totalDistanceMeters / 1000.0
        val kmSpoken = formatSpokenKm(distKm)
        val firstInstruction = firstStep?.instructionCs?.let { lowerFirst(it) }
            ?: "pokračujte podle trasy"
        val spoken = "Navigace do cíle ${route.destinationName} spuštěna. " +
            "Celková vzdálenost je $kmSpoken kilometrů. Poté $firstInstruction."
        lastAnnouncementText = spoken
        announcedBuckets.add("start")
        val state = VoiceNavState(
            activeStepIndex = 0,
            totalSteps = route.steps.size,
            nextInstructionCs = firstStep?.instructionCs ?: "Navigace → ${route.destinationName}",
            nextManeuverType = firstStep?.maneuverType ?: "straight",
            distanceToNextMeters = firstStep?.distanceMeters ?: route.totalDistanceMeters.roundToInt(),
            remainingDistanceMeters = route.totalDistanceMeters,
            remainingDurationSeconds = route.totalDurationSeconds,
            hasArrived = false,
            isMuted = isMuted
        )
        return state to NavAnnouncement(spoken)
    }

    fun onLocationUpdate(
        route: NavRoute,
        lat: Double,
        lon: Double,
        isMuted: Boolean
    ): Pair<VoiceNavState, NavAnnouncement?> {
        val steps = route.steps
        if (steps.isEmpty()) {
            val endPt = route.points.lastOrNull()
            val remM = if (endPt != null) {
                CzechMapRepository.haversineKm(lat, lon, endPt.latitude, endPt.longitude) * 1000.0
            } else {
                0.0
            }
            val arrived = remM <= ARRIVAL_RADIUS_METERS
            var ann: NavAnnouncement? = null
            if (arrived && !hasArrived) {
                hasArrived = true
                val msg = "Dorazili jste do cíle ${route.destinationName}."
                lastAnnouncementText = msg
                ann = NavAnnouncement(msg, isArrival = true)
            }
            return VoiceNavState(
                activeStepIndex = 0,
                totalSteps = 0,
                nextInstructionCs = if (arrived) "Cíl: ${route.destinationName}" else "Pokračujte do ${route.destinationName}",
                nextManeuverType = if (arrived) "arrive" else "straight",
                distanceToNextMeters = remM.roundToInt().coerceAtLeast(0),
                remainingDistanceMeters = remM,
                remainingDurationSeconds = estimateRemainingSeconds(route, remM),
                hasArrived = arrived,
                isMuted = isMuted
            ) to ann
        }

        // Advance step if the driver passed/reached the current step or is already closer to a later step
        var idx = currentStepIndex.coerceIn(0, steps.lastIndex)
        var distToCurM = CzechMapRepository.haversineKm(
            lat, lon, steps[idx].location.latitude, steps[idx].location.longitude
        ) * 1000.0

        while (idx < steps.lastIndex && distToCurM <= STEP_REACHED_METERS) {
            idx++
            distToCurM = CzechMapRepository.haversineKm(
                lat, lon, steps[idx].location.latitude, steps[idx].location.longitude
            ) * 1000.0
        }

        // Check arrival at final destination
        val destPoint = steps.last().location
        val distToDestM = CzechMapRepository.haversineKm(lat, lon, destPoint.latitude, destPoint.longitude) * 1000.0
        val stepChanged = idx != currentStepIndex
        currentStepIndex = idx

        val targetStep = steps[idx]
        val remainingM = computeRemainingMeters(distToCurM, steps, idx).coerceAtLeast(distToDestM)

        var announcement: NavAnnouncement? = null
        if (distToDestM <= ARRIVAL_RADIUS_METERS && !hasArrived) {
            hasArrived = true
            val msg = "Dorazili jste do cíle ${route.destinationName}."
            lastAnnouncementText = msg
            announcement = NavAnnouncement(msg, isArrival = true)
        } else if (!hasArrived) {
            val instrLower = lowerFirst(targetStep.instructionCs)
            val keyNear = "$idx:near"
            val keyMid = "$idx:mid"
            val keyEnter = "$idx:enter"

            when {
                distToCurM <= NEAR_ANNOUNCE_MAX_METERS && distToCurM > STEP_REACHED_METERS && announcedBuckets.add(keyNear) -> {
                    val msg = "Za 80 metrů $instrLower."
                    lastAnnouncementText = msg
                    announcement = NavAnnouncement(msg)
                }
                distToCurM <= MID_ANNOUNCE_MAX_METERS && distToCurM > MID_ANNOUNCE_MIN_METERS && announcedBuckets.add(keyMid) -> {
                    val msg = "Za 250 metrů $instrLower."
                    lastAnnouncementText = msg
                    announcement = NavAnnouncement(msg)
                }
                stepChanged && announcedBuckets.add(keyEnter) -> {
                    val distPrefix = if (distToCurM >= 1000.0) {
                        "Za ${formatSpokenKm(distToCurM / 1000.0)} kilometrů "
                    } else if (distToCurM >= 150.0) {
                        "Za ${roundToNearest50(distToCurM)} metrů "
                    } else {
                        "Nyní "
                    }
                    val msg = "$distPrefix$instrLower."
                    lastAnnouncementText = msg
                    announcement = NavAnnouncement(msg)
                }
            }
        }

        val state = VoiceNavState(
            activeStepIndex = idx,
            totalSteps = steps.size,
            nextInstructionCs = if (hasArrived) "Cíl: ${route.destinationName}" else targetStep.instructionCs,
            nextManeuverType = if (hasArrived) "arrive" else targetStep.maneuverType,
            distanceToNextMeters = distToCurM.roundToInt().coerceAtLeast(0),
            remainingDistanceMeters = remainingM,
            remainingDurationSeconds = estimateRemainingSeconds(route, remainingM),
            hasArrived = hasArrived,
            isMuted = isMuted
        )
        return state to announcement
    }

    fun repeatInstruction(route: NavRoute, currentState: VoiceNavState): NavAnnouncement {
        val text = lastAnnouncementText ?: run {
            val distM = currentState.distanceToNextMeters
            val instr = lowerFirst(currentState.nextInstructionCs.ifBlank { "pokračujte do ${route.destinationName}" })
            if (distM >= 1000) {
                "Za ${formatSpokenKm(distM / 1000.0)} kilometrů $instr."
            } else {
                "Za ${roundToNearest50(distM.toDouble()).coerceAtLeast(10)} metrů $instr."
            }
        }
        return NavAnnouncement(text)
    }

    private fun computeRemainingMeters(distToCurM: Double, steps: List<RouteStep>, idx: Int): Double {
        var total = distToCurM
        for (i in (idx + 1)..steps.lastIndex) {
            total += steps[i].distanceMeters.toDouble()
        }
        return total
    }

    private fun estimateRemainingSeconds(route: NavRoute, remainingMeters: Double): Double {
        if (route.totalDistanceMeters <= 1.0) return 0.0
        val ratio = (remainingMeters / route.totalDistanceMeters).coerceIn(0.0, 1.0)
        return route.totalDurationSeconds * ratio
    }

    private fun formatSpokenKm(km: Double): String {
        val rounded = (km * 10.0).roundToInt() / 10.0
        return if (rounded >= 10.0) {
            rounded.roundToInt().toString()
        } else {
            String.format(Locale.forLanguageTag("cs-CZ"), "%.1f", rounded)
        }
    }

    private fun roundToNearest50(meters: Double): Int =
        ((meters / 50.0).roundToInt() * 50).coerceAtLeast(50)

    private fun lowerFirst(s: String): String =
        s.replaceFirstChar { it.lowercase(Locale.forLanguageTag("cs-CZ")) }

    companion object {
        const val ARRIVAL_RADIUS_METERS = 45.0
        const val STEP_REACHED_METERS = 35.0
        const val NEAR_ANNOUNCE_MAX_METERS = 95.0
        const val MID_ANNOUNCE_MIN_METERS = 100.0
        const val MID_ANNOUNCE_MAX_METERS = 280.0

        fun formatCompactDistance(meters: Int): String {
            return if (meters >= 1000) {
                String.format(Locale.forLanguageTag("cs-CZ"), "%.1f km", meters / 1000.0)
            } else {
                "$meters m"
            }
        }
    }
}
