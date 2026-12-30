package com.example

import com.example.data.GpsPoint
import com.example.data.OctaviaCatalogData
import com.example.services.NavRoute
import com.example.services.ProactiveAlertMonitor
import com.example.services.ProactiveAlertType
import com.example.services.RouteStep
import com.example.services.VoiceNavigationTracker
import com.example.ui.components.activeSubsystemKeyForAngle
import com.example.ui.components.cropSpecForSplitPart
import com.example.ui.components.nearestShowcaseAngle
import com.example.ui.components.variantsForPart
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OctaHudUpgradesTest {

    @Test
    fun voiceNavigationTracker_announcesStartThresholdsAndArrivalWithoutDuplicates() {
        val tracker = VoiceNavigationTracker()
        val route = NavRoute(
            destinationName = "Brno",
            points = listOf(GpsPoint(50.0755, 14.4378), GpsPoint(50.0778, 14.4378)),
            totalDistanceMeters = 260.0,
            totalDurationSeconds = 40.0,
            steps = listOf(
                RouteStep(
                    instructionCs = "Odbočte vpravo na D1",
                    distanceMeters = 260,
                    maneuverType = "right",
                    location = GpsPoint(50.0778, 14.4378)
                )
            )
        )

        val (startState, startAnn) = tracker.onRouteStarted(route, isMuted = false)
        assertTrue(startAnn.textCs.contains("Brno"))
        assertEquals("right", startState.nextManeuverType)

        // ~200 m away -> 250 m bucket fires once
        val (_, midAnn1) = tracker.onLocationUpdate(route, 50.0760, 14.4378, isMuted = false)
        assertNotNull(midAnn1)
        assertTrue(midAnn1!!.textCs.contains("250 metrů"))
        val (_, midAnn2) = tracker.onLocationUpdate(route, 50.0761, 14.4378, isMuted = false)
        assertNull(midAnn2)

        // ~78 m away -> 80 m bucket fires once
        val (_, nearAnn1) = tracker.onLocationUpdate(route, 50.0771, 14.4378, isMuted = false)
        assertNotNull(nearAnn1)
        assertTrue(nearAnn1!!.textCs.contains("80 metrů"))
        val (_, nearAnn2) = tracker.onLocationUpdate(route, 50.0772, 14.4378, isMuted = false)
        assertNull(nearAnn2)

        // At destination -> arrival fires once
        val (arrState, arrAnn1) = tracker.onLocationUpdate(route, 50.0778, 14.4378, isMuted = false)
        assertTrue(arrState.hasArrived)
        assertNotNull(arrAnn1)
        assertTrue(arrAnn1!!.isArrival)
        val (_, arrAnn2) = tracker.onLocationUpdate(route, 50.0778, 14.4378, isMuted = false)
        assertNull(arrAnn2)
    }

    @Test
    fun proactiveAlertMonitor_respectsConnectionFlagCooldownAndHysteresis() {
        val monitor = ProactiveAlertMonitor(cooldownMs = 180_000L)

        // Disconnected or disabled -> never alerts
        assertTrue(monitor.evaluate(112, 10.9f, 2000, obdConnected = false, alertsEnabled = true, nowMs = 1_000L).isEmpty())
        assertTrue(monitor.evaluate(112, 10.9f, 2000, obdConnected = true, alertsEnabled = false, nowMs = 1_000L).isEmpty())

        // High coolant warning fires once
        val first = monitor.evaluate(104, 14.1f, 2200, obdConnected = true, alertsEnabled = true, nowMs = 10_000L)
        assertEquals(1, first.size)
        assertEquals(ProactiveAlertType.COOLANT_WARNING, first.first().type)

        // Repeated high temp inside cooldown / still latched -> silent
        assertTrue(monitor.evaluate(104, 14.1f, 2200, obdConnected = true, alertsEnabled = true, nowMs = 20_000L).isEmpty())
        assertTrue(monitor.evaluate(104, 14.1f, 2200, obdConnected = true, alertsEnabled = true, nowMs = 250_000L).isEmpty())

        // Drops below hysteresis clear threshold (<= 96 °C), then rises again after cooldown -> fires again
        assertTrue(monitor.evaluate(92, 14.1f, 2200, obdConnected = true, alertsEnabled = true, nowMs = 260_000L).isEmpty())
        val rearmed = monitor.evaluate(103, 14.1f, 2200, obdConnected = true, alertsEnabled = true, nowMs = 270_000L)
        assertEquals(1, rearmed.size)

        // Alternator charging fault at RPM > 1200 and voltage < 12.8V
        val battFault = monitor.evaluate(90, 12.4f, 1800, obdConnected = true, alertsEnabled = true, nowMs = 280_000L)
        assertEquals(1, battFault.size)
        assertEquals(ProactiveAlertType.BATTERY_CHARGING_FAULT, battFault.first().type)
    }

    @Test
    fun proactiveAlertMonitor_overspeedRespectsToleranceCooldownAndHysteresis() {
        val monitor = ProactiveAlertMonitor()

        // Disabled or AUTO limit (<= 0) -> never alerts
        assertNull(monitor.evaluateOverspeed(120, 0, alertsEnabled = true, nowMs = 1_000L))
        assertNull(monitor.evaluateOverspeed(120, 50, alertsEnabled = false, nowMs = 1_000L))

        // Below tolerance (limit 50 + 4 = 54) -> silent
        assertNull(monitor.evaluateOverspeed(54, 50, alertsEnabled = true, nowMs = 2_000L))

        // Hits tolerance (50 + 5 = 55) -> fires once in Czech
        val alert1 = monitor.evaluateOverspeed(55, 50, alertsEnabled = true, nowMs = 10_000L)
        assertNotNull(alert1)
        assertEquals(ProactiveAlertType.OVERSPEED, alert1!!.type)
        assertTrue(alert1.messageCs.contains("50"))
        assertTrue(alert1.messageCs.contains("55"))

        // Still latched / inside cooldown -> silent
        assertNull(monitor.evaluateOverspeed(62, 50, alertsEnabled = true, nowMs = 20_000L))
        assertNull(monitor.evaluateOverspeed(62, 50, alertsEnabled = true, nowMs = 60_000L))

        // Slows down below hysteresis clear (<= 51), still inside cooldown -> cleared, waits for cooldown
        assertNull(monitor.evaluateOverspeed(50, 50, alertsEnabled = true, nowMs = 61_000L))
        // After cooldown elapsed from 10_000L -> re-arms and fires again
        val alert2 = monitor.evaluateOverspeed(72, 50, alertsEnabled = true, nowMs = 62_000L)
        assertNotNull(alert2)
        assertTrue(alert2!!.isCritical)
    }

    @Test
    fun octaviaCatalogData_hasAllFiveModules44FusesAndExactKaroserieVariants() {
        assertEquals(10, OctaviaCatalogData.motorBayPins.size)
        assertEquals(10, OctaviaCatalogData.motorGridCards.size)
        assertEquals(6, OctaviaCatalogData.interierParts.size)
        assertEquals(5, OctaviaCatalogData.karoserieParts.size)
        assertEquals(6, OctaviaCatalogData.podvozekParts.size)
        assertEquals(6, OctaviaCatalogData.elektroParts.size)
        assertEquals(44, OctaviaCatalogData.interiorFuses.size)
        assertEquals(8, OctaviaCatalogData.engineBayFuses.size)

        val frontVariants = variantsForPart("kar_predni_naraznik")
        assertEquals(3, frontVariants.size)
        assertEquals("facelift", frontVariants[0].id)
        assertEquals("rs", frontVariants[1].id)
        assertEquals("rs_lip", frontVariants[2].id)
        assertTrue(frontVariants[2].labelCs.contains("lízátko"))

        val grilleVariants = variantsForPart("kar_kapota")
        assertEquals(2, grilleVariants.size)
        assertEquals("honeycomb", grilleVariants[1].id)

        val wheelVariants = variantsForPart("kar_kola")
        assertEquals(2, wheelVariants.size)
        assertTrue(wheelVariants.any { it.labelCs.contains("Triton") })

        val frontFacelift = cropSpecForSplitPart("kar_predni_naraznik", "facelift", 0)
        val frontRs = cropSpecForSplitPart("kar_predni_naraznik", "rs", 0)
        val frontRsLip = cropSpecForSplitPart("kar_predni_naraznik", "rs_lip", 0)
        assertNotNull(frontFacelift.crop)
        assertNotNull(frontRs.crop)
        assertNotNull(frontRsLip.crop)
        assertTrue(frontFacelift != frontRs && frontRs != frontRsLip)

        assertNotNull(cropSpecForSplitPart("motor_expanzka", "", 0).crop)
        assertNotNull(cropSpecForSplitPart("podv_brzdy", "", 0).crop)
        assertNotNull(cropSpecForSplitPart("el_predni", "", 0).crop)
    }

    @Test
    fun info360AngleMapping_matchesExactShowcaseStopsAndWrapAround() {
        assertEquals("motor", activeSubsystemKeyForAngle(0f))
        assertEquals("motor", activeSubsystemKeyForAngle(360f))
        assertEquals("motor", activeSubsystemKeyForAngle(355f))
        assertEquals("podvozek", activeSubsystemKeyForAngle(45f))
        assertEquals("elektro", activeSubsystemKeyForAngle(90f))
        assertEquals("interier", activeSubsystemKeyForAngle(135f))
        assertEquals("karoserie", activeSubsystemKeyForAngle(315f))

        assertEquals(0, nearestShowcaseAngle(358f))
        assertEquals(45, nearestShowcaseAngle(44f))
        assertEquals(90, nearestShowcaseAngle(88f))
        assertEquals(135, nearestShowcaseAngle(140f))
        assertEquals(315, nearestShowcaseAngle(312f))
    }
}
