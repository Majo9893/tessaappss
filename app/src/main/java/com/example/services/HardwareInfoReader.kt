package com.example.services

import android.app.ActivityManager
import android.content.Context
import android.media.audiofx.AudioEffect
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Environment
import android.os.StatFs
import java.io.File

data class HeadUnitHardwareInfo(
    val processorType: String,
    val androidVersion: String,
    val mcuVersion: String,
    val canVersion: String,
    val systemVersion: String,
    val deviceModel: String,
    val screenResolution: String,
    val memorySummary: String,
    val storageSummary: String,
    val audioEffectsSummary: String,
    val networkStatus: String,
    val isPodofoSl8141eMatch: Boolean
)

object HardwareInfoReader {

    fun read(context: Context): HeadUnitHardwareInfo {
        val board = getSystemProp("ro.board.platform")
        val hardwareProp = getSystemProp("ro.hardware")
        val cpuInfoHw = readCpuInfoHardware()
        val socModel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { Build.SOC_MODEL }.getOrDefault("")
        } else ""

        val detectedCpu = listOf(socModel, cpuInfoHw, board, hardwareProp, Build.HARDWARE)
            .firstOrNull { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) }
            .orEmpty()

        val isSl8141e = detectedCpu.contains("8141", ignoreCase = true) ||
            Build.DISPLAY.contains("SL8141", ignoreCase = true) ||
            Build.DISPLAY.contains("TS7", ignoreCase = true) ||
            getSystemProp("ro.product.model").contains("TS7", ignoreCase = true)

        val processorDisplay = when {
            detectedCpu.contains("8141", ignoreCase = true) -> "Quad-SL8141E ($detectedCpu)"
            detectedCpu.isNotBlank() -> "$detectedCpu (${Runtime.getRuntime().availableProcessors()} jader)"
            else -> "${Runtime.getRuntime().availableProcessors()} jader"
        }

        val mcuCandidates = listOf(
            "ro.ts.mcu.version",
            "ro.mcu.version",
            "sys.mcu.ver",
            "ro.product.mcu",
            "persist.sys.mcu_version",
            "ro.tw.mcu",
            "ro.xyauto.mcu"
        )
        val rawMcu = mcuCandidates.firstNotNullOfOrNull { key ->
            getSystemProp(key).takeIf { it.isNotBlank() }
        }
        val mcuDisplay = rawMcu ?: "Nedostupná z oprávnění aplikace (Android)"

        val canCandidates = listOf(
            "ro.ts.can.version",
            "ro.can.version",
            "sys.can.ver",
            "persist.sys.can_version",
            "ro.xyauto.can"
        )
        val rawCan = canCandidates.firstNotNullOfOrNull { key ->
            getSystemProp(key).takeIf { it.isNotBlank() }
        }
        val canDisplay = rawCan ?: "Nepřipojeno / N/A"

        val systemDisplay = getSystemProp("ro.build.display.id")
            .ifBlank { Build.DISPLAY }
            .ifBlank { "Android ${Build.VERSION.RELEASE}" }

        val dm = context.resources.displayMetrics
        val resolution = "${dm.widthPixels}×${dm.heightPixels} px (${dm.densityDpi} dpi)"

        val memSummary = readMemorySummary(context)
        val storageSummary = readStorageSummary()
        val fxSummary = readAudioEffectsSummary()
        val netSummary = readNetworkStatus(context)

        return HeadUnitHardwareInfo(
            processorType = processorDisplay,
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            mcuVersion = mcuDisplay,
            canVersion = canDisplay,
            systemVersion = systemDisplay,
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            screenResolution = resolution,
            memorySummary = memSummary,
            storageSummary = storageSummary,
            audioEffectsSummary = fxSummary,
            networkStatus = netSummary,
            isPodofoSl8141eMatch = isSl8141e
        )
    }

    fun compactSummary(context: Context): String {
        val info = read(context)
        return "${info.processorType} · ${info.androidVersion} · ${info.screenResolution.substringBefore(" (")}"
    }

    private fun getSystemProp(key: String): String {
        return runCatching {
            val clazz = Class.forName("android.os.SystemProperties")
            val method = clazz.getMethod("get", String::class.java, String::class.java)
            (method.invoke(null, key, "") as? String).orEmpty().trim()
        }.getOrDefault("")
    }

    private fun readCpuInfoHardware(): String {
        return runCatching {
            val file = File("/proc/cpuinfo")
            if (!file.exists()) return@runCatching ""
            file.readLines().firstOrNull { line ->
                line.startsWith("Hardware", ignoreCase = true) ||
                    line.startsWith("model name", ignoreCase = true)
            }?.substringAfter(":")?.trim().orEmpty()
        }.getOrDefault("")
    }

    private fun readMemorySummary(context: Context): String {
        return runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            val totalMb = mi.totalMem / (1024 * 1024)
            val availMb = mi.availMem / (1024 * 1024)
            "$availMb MB volných / $totalMb MB RAM"
        }.getOrDefault("RAM nedostupná")
    }

    private fun readStorageSummary(): String {
        return runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            val freeGb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)
            val totalGb = (stat.blockCountLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)
            "${String.format("%.1f", freeGb)} GB volných / ${String.format("%.1f", totalGb)} GB"
        }.getOrDefault("Úložiště nedostupné")
    }

    private fun readAudioEffectsSummary(): String {
        return runCatching {
            val fx = AudioEffect.queryEffects().orEmpty()
            val hasEq = fx.any { it.type == AudioEffect.EFFECT_TYPE_EQUALIZER }
            val hasBass = fx.any { it.type == AudioEffect.EFFECT_TYPE_BASS_BOOST }
            val hasLoud = fx.any { it.type == AudioEffect.EFFECT_TYPE_LOUDNESS_ENHANCER }
            buildList {
                if (hasEq) add("EQ")
                if (hasBass) add("Bass")
                if (hasLoud) add("Loudness")
            }.ifEmpty { listOf("Softwarový DSP") }.joinToString(" · ")
        }.getOrDefault("Softwarový DSP")
    }

    private fun readNetworkStatus(context: Context): String {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val active = cm.activeNetwork ?: return@runCatching "Offline"
            val caps = cm.getNetworkCapabilities(active) ?: return@runCatching "Offline"
            when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi připojeno"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobilní data"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                else -> "Online"
            }
        }.getOrDefault("Neznámý")
    }
}
