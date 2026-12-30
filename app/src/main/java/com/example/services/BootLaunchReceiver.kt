package com.example.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.MainActivity
import com.example.data.LauncherPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * Automatically launches OctaHUD when the Podofo Android car radio powers on with ignition,
 * respecting the user's autoStartEnabled preference.
 */
class BootLaunchReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == "android.intent.action.QUICKBOOT_POWERON" ||
            action == "com.htc.intent.action.QUICKBOOT_POWERON"
        ) {
            val enabled = runCatching {
                runBlocking {
                    LauncherPreferences(context).settingsFlow.first().autoStartEnabled
                }
            }.getOrDefault(true)

            if (enabled) {
                val launch = Intent(context, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                }
                runCatching { context.startActivity(launch) }
            }
        }
    }
}
