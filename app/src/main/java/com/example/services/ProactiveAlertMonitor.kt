package com.example.services

import java.util.Locale

enum class ProactiveAlertType {
    COOLANT_WARNING,
    COOLANT_CRITICAL,
    BATTERY_LOW_IDLE,
    BATTERY_CHARGING_FAULT,
    OVERSPEED
}

data class ProactiveAlert(
    val type: ProactiveAlertType,
    val messageCs: String,
    val isCritical: Boolean
)

/**
 * Cooldown- and hysteresis-protected monitor for live OBD2 engine temperature
 * and battery voltage alerts spoken proactively by Tessa.
 * Strictly ignores disconnected or demo preview snapshots.
 */
class ProactiveAlertMonitor(
    private val cooldownMs: Long = DEFAULT_COOLDOWN_MS
) {
    private val lastAlertTimeMs = mutableMapOf<ProactiveAlertType, Long>()
    private val activeLatches = mutableSetOf<ProactiveAlertType>()

    fun reset() {
        lastAlertTimeMs.clear()
        activeLatches.clear()
    }

    fun evaluate(
        coolantTempC: Int?,
        batteryVoltage: Float?,
        rpm: Int?,
        obdConnected: Boolean,
        alertsEnabled: Boolean,
        nowMs: Long
    ): List<ProactiveAlert> {
        if (!obdConnected || !alertsEnabled) {
            return emptyList()
        }
        val triggered = mutableListOf<ProactiveAlert>()

        // 1. Engine coolant temperature (hysteresis clears below 96 °C)
        if (coolantTempC != null) {
            when {
                coolantTempC >= COOLANT_CRITICAL_C -> {
                    if (shouldEmit(ProactiveAlertType.COOLANT_CRITICAL, nowMs)) {
                        triggered.add(
                            ProactiveAlert(
                                type = ProactiveAlertType.COOLANT_CRITICAL,
                                messageCs = "Varování! Teplota chladicí kapaliny dosáhla $coolantTempC stupňů Celsia. Okamžitě zastav a zkontroluj motor.",
                                isCritical = true
                            )
                        )
                    }
                }
                coolantTempC >= COOLANT_WARNING_C -> {
                    if (shouldEmit(ProactiveAlertType.COOLANT_WARNING, nowMs)) {
                        triggered.add(
                            ProactiveAlert(
                                type = ProactiveAlertType.COOLANT_WARNING,
                                messageCs = "Pozor, teplota chladicí kapaliny stoupá na $coolantTempC stupňů Celsia.",
                                isCritical = false
                            )
                        )
                    }
                }
                coolantTempC <= COOLANT_CLEAR_C -> {
                    activeLatches.remove(ProactiveAlertType.COOLANT_WARNING)
                    activeLatches.remove(ProactiveAlertType.COOLANT_CRITICAL)
                }
            }
        }

        // 2. Battery voltage & alternator charging health
        if (batteryVoltage != null && batteryVoltage > 5f) {
            val isEngineUnderLoad = rpm != null && rpm > CHARGING_RPM_THRESHOLD
            val voltText = String.format(Locale.forLanguageTag("cs-CZ"), "%.1f", batteryVoltage)
            if (isEngineUnderLoad) {
                when {
                    batteryVoltage < BATTERY_CHARGING_WARN_V -> {
                        if (shouldEmit(ProactiveAlertType.BATTERY_CHARGING_FAULT, nowMs)) {
                            triggered.add(
                                ProactiveAlert(
                                    type = ProactiveAlertType.BATTERY_CHARGING_FAULT,
                                    messageCs = "Pozor, alternátor nedobíjí dostatečně. Napětí sítě je pouze $voltText voltů.",
                                    isCritical = batteryVoltage < 12.2f
                                )
                            )
                        }
                    }
                    batteryVoltage >= BATTERY_CHARGING_CLEAR_V -> {
                        activeLatches.remove(ProactiveAlertType.BATTERY_CHARGING_FAULT)
                    }
                }
            } else {
                when {
                    batteryVoltage < BATTERY_IDLE_WARN_V -> {
                        if (shouldEmit(ProactiveAlertType.BATTERY_LOW_IDLE, nowMs)) {
                            triggered.add(
                                ProactiveAlert(
                                    type = ProactiveAlertType.BATTERY_LOW_IDLE,
                                    messageCs = "Pozor, napětí baterie kleslo na $voltText voltů.",
                                    isCritical = batteryVoltage < 11.4f
                                )
                            )
                        }
                    }
                    batteryVoltage >= BATTERY_IDLE_CLEAR_V -> {
                        activeLatches.remove(ProactiveAlertType.BATTERY_LOW_IDLE)
                    }
                }
            }
        }

        return triggered
    }

    fun evaluateOverspeed(
        speedKmh: Int,
        limitKmh: Int,
        alertsEnabled: Boolean,
        nowMs: Long
    ): ProactiveAlert? {
        if (!alertsEnabled || limitKmh <= 0) {
            return null
        }
        val triggerThreshold = limitKmh + OVERSPEED_TOLERANCE_KMH
        val clearThreshold = limitKmh + OVERSPEED_CLEAR_MARGIN_KMH
        return when {
            speedKmh >= triggerThreshold -> {
                val last = lastAlertTimeMs[ProactiveAlertType.OVERSPEED]
                val cooldownElapsed = last == null || (nowMs - last) >= OVERSPEED_COOLDOWN_MS
                if (!activeLatches.contains(ProactiveAlertType.OVERSPEED) && cooldownElapsed) {
                    activeLatches.add(ProactiveAlertType.OVERSPEED)
                    lastAlertTimeMs[ProactiveAlertType.OVERSPEED] = nowMs
                    ProactiveAlert(
                        type = ProactiveAlertType.OVERSPEED,
                        messageCs = "Pozor, překračuješ limit $limitKmh kilometrů za hodinu. Aktuální rychlost je $speedKmh.",
                        isCritical = speedKmh >= limitKmh + 20
                    )
                } else {
                    null
                }
            }
            speedKmh <= clearThreshold -> {
                activeLatches.remove(ProactiveAlertType.OVERSPEED)
                null
            }
            else -> null
        }
    }

    private fun shouldEmit(type: ProactiveAlertType, nowMs: Long): Boolean {
        val last = lastAlertTimeMs[type]
        val cooldownElapsed = last == null || (nowMs - last) >= cooldownMs
        if (!activeLatches.contains(type) && cooldownElapsed) {
            activeLatches.add(type)
            lastAlertTimeMs[type] = nowMs
            return true
        }
        return false
    }

    companion object {
        const val DEFAULT_COOLDOWN_MS = 180_000L // 3 minutes
        const val OVERSPEED_COOLDOWN_MS = 45_000L // 45 seconds
        const val OVERSPEED_TOLERANCE_KMH = 5
        const val OVERSPEED_CLEAR_MARGIN_KMH = 1
        const val COOLANT_WARNING_C = 102
        const val COOLANT_CRITICAL_C = 108
        const val COOLANT_CLEAR_C = 96
        const val CHARGING_RPM_THRESHOLD = 1200
        const val BATTERY_CHARGING_WARN_V = 12.8f
        const val BATTERY_CHARGING_CLEAR_V = 13.3f
        const val BATTERY_IDLE_WARN_V = 11.8f
        const val BATTERY_IDLE_CLEAR_V = 12.2f
    }
}
