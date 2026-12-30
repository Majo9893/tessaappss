package com.example.services

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import com.example.data.AppCategory
import com.example.data.InstalledAppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class InstalledAppsRepository(private val context: Context) {

    suspend fun loadInstalledApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        val myPackage = context.packageName

        resolved.asSequence()
            .filter { it.activityInfo.packageName != myPackage }
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                val pkg = info.activityInfo.packageName
                val label = info.loadLabel(pm).toString()
                val icon = runCatching { info.loadIcon(pm) }.getOrNull()
                InstalledAppInfo(
                    label = label,
                    packageName = pkg,
                    icon = icon,
                    category = categorize(label, pkg)
                )
            }
            .sortedWith(compareBy({ it.category.ordinal }, { it.label.lowercase() }))
            .toList()
    }

    fun launchApp(packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(intent); true }.getOrDefault(false)
    }

    fun launchNavigation(): Boolean {
        val navCandidates = listOf(
            "com.waze",
            "cz.seznam.mapy",
            "com.google.android.apps.maps",
            "com.sygic.aura"
        )
        for (pkg in navCandidates) {
            if (launchApp(pkg)) return true
        }
        return runCatching {
            val geo = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q="))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(geo)
            true
        }.getOrDefault(false)
    }

    fun openHomeLauncherSettings() {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.onFailure {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }

    fun openBluetoothSettings() {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    private fun categorize(label: String, pkg: String): AppCategory {
        val s = "$label $pkg".lowercase()
        return when {
            listOf("map", "waze", "nav", "sygic", "here", "geo").any { it in s } -> AppCategory.NAV
            listOf("music", "spotify", "radio", "youtube", "vlc", "poweramp", "audio", "fm", "sound", "podofo").any { it in s } -> AppCategory.MEDIA
            listOf("obd", "torque", "car", "auto", "elm", "dash", "skoda", "škoda", "bluetooth", "phone", "dial").any { it in s } -> AppCategory.CAR
            else -> AppCategory.ALL
        }
    }
}
