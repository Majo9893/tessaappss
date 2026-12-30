package com.example.services

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.ObdConnectionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "PodofoSystemBridge"

data class PermissionCheckItem(
    val id: String,
    val labelCs: String,
    val granted: Boolean
)

data class PodofoBridgeStatus(
    val mediaSessionActive: Boolean = false,
    val mediaSessionTitle: String = "",
    val mediaSessionPlaying: Boolean = false,
    val detectedVendorPackages: List<String> = emptyList(),
    val vendorApiLabelCs: String = "Kontroluji rozhraní rádia...",
    val headUnitModel: String = "${Build.MANUFACTURER} ${Build.MODEL}",
    val androidVersion: String = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
    val lastBroadcastAction: String = "Čekám na broadcast rádia",
    val lastBroadcastTime: String = "",
    val broadcastCount: Int = 0,
    val permissions: List<PermissionCheckItem> = emptyList(),
    val obdStatus: ObdConnectionStatus = ObdConnectionStatus.DISCONNECTED,
    val obdDeviceLabel: String = "Odpojeno",
    val gpsActive: Boolean = false
) {
    val grantedPermissionCount: Int
        get() = permissions.count { it.granted }

    val totalPermissionCount: Int
        get() = permissions.size

    val allCriticalPermissionsGranted: Boolean
        get() = permissions.isNotEmpty() && permissions.all { it.granted }
}

/**
 * Real Android integration bridge for Podofo / aftermarket head units:
 * - Active platform [MediaSession] for steering-wheel / head-unit media controls
 * - Live [BroadcastReceiver] tracking vendor & app DSP/media intents
 * - Honest [PackageManager] probe for Podofo / TS7 / XYAuto / Microntek / Car API packages
 * - Real runtime permission audit
 */
class PodofoSystemBridge(
    private val context: Context,
    private val onMediaPlay: () -> Unit,
    private val onMediaPause: () -> Unit,
    private val onMediaNext: () -> Unit,
    private val onMediaPrev: () -> Unit
) {
    private val _status = MutableStateFlow(PodofoBridgeStatus())
    val status: StateFlow<PodofoBridgeStatus> = _status.asStateFlow()

    private var mediaSession: MediaSession? = null
    private var vendorReceiverRegistered = false
    private var internalReceiverRegistered = false

    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.forLanguageTag("cs-CZ"))

    private val vendorCandidatePackages = listOf(
        "com.ts.MainUI",
        "com.tw.radio",
        "com.xyauto.radio",
        "com.microntek.radio",
        "com.ts.eq",
        "com.tw.eq",
        "com.xyauto.eq",
        "com.microntek.eq",
        "com.ts.bt",
        "com.tw.bt",
        "com.android.car"
    )

    private val broadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            val now = timeFmt.format(Date())
            val prev = _status.value
            _status.value = prev.copy(
                lastBroadcastAction = action,
                lastBroadcastTime = now,
                broadcastCount = prev.broadcastCount + 1
            )
            Log.d(TAG, "Received broadcast: $action")
        }
    }

    private val internalReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            val now = timeFmt.format(Date())
            val prev = _status.value
            _status.value = prev.copy(
                lastBroadcastAction = action,
                lastBroadcastTime = now,
                broadcastCount = prev.broadcastCount + 1
            )
        }
    }

    init {
        initMediaSession()
        registerReceivers()
        refreshAudit()
    }

    private fun initMediaSession() {
        runCatching {
            val session = MediaSession(context, "OctaHudSession").apply {
                setCallback(object : MediaSession.Callback() {
                    override fun onPlay() = onMediaPlay()
                    override fun onPause() = onMediaPause()
                    override fun onSkipToNext() = onMediaNext()
                    override fun onSkipToPrevious() = onMediaPrev()
                    override fun onStop() = onMediaPause()
                })
                setPlaybackState(
                    PlaybackState.Builder()
                        .setActions(
                            PlaybackState.ACTION_PLAY or
                                PlaybackState.ACTION_PAUSE or
                                PlaybackState.ACTION_PLAY_PAUSE or
                                PlaybackState.ACTION_SKIP_TO_NEXT or
                                PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                                PlaybackState.ACTION_STOP
                        )
                        .setState(PlaybackState.STATE_PAUSED, 0L, 1f)
                        .build()
                )
                isActive = true
            }
            mediaSession = session
            _status.value = _status.value.copy(mediaSessionActive = true)
        }.onFailure { e ->
            Log.w(TAG, "MediaSession init failed: ${e.message}")
            _status.value = _status.value.copy(mediaSessionActive = false)
        }
    }

    private fun registerReceivers() {
        // Internal OctaHUD DSP/Audio broadcasts
        runCatching {
            val internalFilter = IntentFilter().apply {
                addAction("com.octahud.ACTION_DSP_EQ")
                addAction("com.octahud.ACTION_DSP_SOUND_STAGE")
                addAction("com.octahud.ACTION_DSP_LOUDNESS")
            }
            ContextCompat.registerReceiver(
                context,
                internalReceiver,
                internalFilter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            internalReceiverRegistered = true
        }.onFailure { e ->
            Log.w(TAG, "Internal receiver registration failed: ${e.message}")
        }

        // External vendor / Podofo / steering wheel broadcasts (honestly observed if firmware sends them)
        runCatching {
            val vendorFilter = IntentFilter().apply {
                addAction(Intent.ACTION_MEDIA_BUTTON)
                addAction("com.ts.MainUI.ACTION_SET_BALANCE")
                addAction("com.ts.MainUI.ACTION_RADIO_STATE")
                addAction("com.microntek.bootcheck")
                addAction("com.xyauto.radio.info")
                addAction("com.tw.radio.info")
            }
            ContextCompat.registerReceiver(
                context,
                broadcastReceiver,
                vendorFilter,
                ContextCompat.RECEIVER_EXPORTED
            )
            vendorReceiverRegistered = true
        }.onFailure { e ->
            Log.w(TAG, "Vendor receiver registration failed: ${e.message}")
        }
    }

    fun updateMediaSession(title: String, subtitle: String, sourceLabel: String, isPlaying: Boolean) {
        val session = mediaSession ?: return
        runCatching {
            val metadata = MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, subtitle)
                .putString(MediaMetadata.METADATA_KEY_ALBUM, "OctaHUD · $sourceLabel")
                .build()
            session.setMetadata(metadata)

            val state = if (isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
            session.setPlaybackState(
                PlaybackState.Builder()
                    .setActions(
                        PlaybackState.ACTION_PLAY or
                            PlaybackState.ACTION_PAUSE or
                            PlaybackState.ACTION_PLAY_PAUSE or
                            PlaybackState.ACTION_SKIP_TO_NEXT or
                            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                            PlaybackState.ACTION_STOP
                    )
                    .setState(state, 0L, if (isPlaying) 1f else 0f)
                    .build()
            )
            _status.value = _status.value.copy(
                mediaSessionActive = session.isActive,
                mediaSessionTitle = title,
                mediaSessionPlaying = isPlaying
            )
        }
    }

    fun updateTelemetryStatus(gpsActive: Boolean, obdStatus: ObdConnectionStatus, obdDeviceName: String) {
        val deviceText = when {
            obdStatus == ObdConnectionStatus.DEMO_PREVIEW -> "Ukázkový režim"
            obdDeviceName.isNotBlank() -> obdDeviceName
            else -> obdStatus.labelCs
        }
        _status.value = _status.value.copy(
            gpsActive = gpsActive,
            obdStatus = obdStatus,
            obdDeviceLabel = deviceText
        )
    }

    fun refreshAudit() {
        val perms = buildList {
            add(checkPerm(Manifest.permission.ACCESS_FINE_LOCATION, "GPS poloha"))
            add(checkPerm(Manifest.permission.RECORD_AUDIO, "Mikrofon (Tessa)"))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(checkPerm(Manifest.permission.BLUETOOTH_CONNECT, "Bluetooth připojení"))
                add(checkPerm(Manifest.permission.BLUETOOTH_SCAN, "Bluetooth sken OBD2"))
            }
            add(checkPerm(Manifest.permission.MODIFY_AUDIO_SETTINGS, "Audio / DSP"))
        }

        val pm = context.packageManager
        val detected = vendorCandidatePackages.filter { pkg ->
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                }
                true
            }.getOrDefault(false)
        }

        val vendorLabel = if (detected.isNotEmpty()) {
            "Detekováno ${detected.size} SDK/AIDL služeb rádia"
        } else {
            "Standardní Android API (žádné vendor SDK)"
        }

        _status.value = _status.value.copy(
            permissions = perms,
            detectedVendorPackages = detected,
            vendorApiLabelCs = vendorLabel
        )
    }

    private fun checkPerm(permission: String, label: String): PermissionCheckItem {
        val granted = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        return PermissionCheckItem(permission, label, granted)
    }

    fun release() {
        runCatching {
            if (internalReceiverRegistered) {
                context.unregisterReceiver(internalReceiver)
                internalReceiverRegistered = false
            }
        }
        runCatching {
            if (vendorReceiverRegistered) {
                context.unregisterReceiver(broadcastReceiver)
                vendorReceiverRegistered = false
            }
        }
        runCatching {
            mediaSession?.isActive = false
            mediaSession?.release()
            mediaSession = null
        }
    }
}
