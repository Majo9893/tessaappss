package com.example.services

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.BluetoothDeviceInfo
import com.example.data.ObdConnectionStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import kotlin.math.roundToInt
import kotlin.math.sin

private const val TAG = "Obd2BluetoothManager"
private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

data class ObdSnapshot(
    val status: ObdConnectionStatus = ObdConnectionStatus.DISCONNECTED,
    val message: String = "Odpojeno — připojte ELM327 Bluetooth adaptér",
    val deviceName: String = "",
    val speedKmh: Int? = null,
    val rpm: Int? = null,
    val coolantTempC: Int? = null,
    val batteryVoltage: Float? = null,
    val fuelPercent: Int? = null,
    val engineLoadPercent: Int? = null,
    val intakeTempC: Int? = null,
    val faultCodes: List<String> = emptyList(),
    val isDemoPreview: Boolean = false
)

class Obd2BluetoothManager(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val bluetoothAdapter: BluetoothAdapter? =
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    private val _snapshot = MutableStateFlow(ObdSnapshot())
    val snapshot: StateFlow<ObdSnapshot> = _snapshot.asStateFlow()

    private val _pairedDevices = MutableStateFlow<List<BluetoothDeviceInfo>>(emptyList())
    val pairedDevices: StateFlow<List<BluetoothDeviceInfo>> = _pairedDevices.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<BluetoothDeviceInfo>>(emptyList())
    val discoveredDevices: StateFlow<List<BluetoothDeviceInfo>> = _discoveredDevices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private var activeSocket: BluetoothSocket? = null
    private var pollingJob: Job? = null
    private var discoveryReceiver: BroadcastReceiver? = null
    private var pendingBondAddress: String? = null
    private var pendingBondName: String? = null

    fun hasBluetoothPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun hasScanPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.BLUETOOTH_SCAN
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshPairedDevices() {
        if (bluetoothAdapter == null) {
            _pairedDevices.value = emptyList()
            _snapshot.value = _snapshot.value.copy(
                message = "Bluetooth adaptér není na tomto zařízení dostupný"
            )
            return
        }
        if (!hasBluetoothPermission()) {
            _pairedDevices.value = emptyList()
            return
        }
        try {
            val bonded = bluetoothAdapter.bondedDevices.orEmpty().map { dev ->
                BluetoothDeviceInfo(
                    name = dev.name ?: "Neznámé BT zařízení",
                    address = dev.address
                )
            }.sortedByDescending { isLikelyObdName(it.name) }
            _pairedDevices.value = bonded
        } catch (e: Exception) {
            Log.e(TAG, "Failed to list paired Bluetooth devices", e)
        }
    }

    @SuppressLint("MissingPermission")
    fun startDiscovery() {
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            _snapshot.value = _snapshot.value.copy(
                status = ObdConnectionStatus.ERROR,
                message = "Zapněte Bluetooth v nastavení rádia Podofo"
            )
            return
        }
        if (!hasBluetoothPermission() || !hasScanPermission()) {
            _snapshot.value = _snapshot.value.copy(
                message = "Chybí oprávnění pro vyhledávání Bluetooth OBD2 adaptérů"
            )
            return
        }

        ensureReceiverRegistered()
        _discoveredDevices.value = emptyList()
        runCatching {
            if (adapter.isDiscovering) adapter.cancelDiscovery()
            val started = adapter.startDiscovery()
            _isScanning.value = started
            _snapshot.value = _snapshot.value.copy(
                message = if (started) "Hledám adaptéry OBD2 / ELM327 v okolí..." else "Nelze spustit BT skenování"
            )
        }.onFailure { e ->
            Log.w(TAG, "BT discovery failed", e)
            _isScanning.value = false
        }
    }

    @SuppressLint("MissingPermission")
    fun stopDiscovery() {
        runCatching {
            if (hasScanPermission() && bluetoothAdapter?.isDiscovering == true) {
                bluetoothAdapter.cancelDiscovery()
            }
        }
        _isScanning.value = false
    }

    @SuppressLint("MissingPermission")
    fun pairAndConnect(address: String, displayName: String) {
        stopDiscovery()
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            _snapshot.value = ObdSnapshot(
                status = ObdConnectionStatus.ERROR,
                message = "Zapněte Bluetooth v nastavení rádia Podofo"
            )
            return
        }
        if (!hasBluetoothPermission()) {
            _snapshot.value = ObdSnapshot(
                status = ObdConnectionStatus.ERROR,
                message = "Chybí oprávnění Bluetooth"
            )
            return
        }
        runCatching {
            val device = adapter.getRemoteDevice(address)
            if (device.bondState == BluetoothDevice.BOND_BONDED) {
                connect(address, displayName)
            } else {
                ensureReceiverRegistered()
                pendingBondAddress = address
                pendingBondName = displayName
                _snapshot.value = ObdSnapshot(
                    status = ObdConnectionStatus.CONNECTING,
                    deviceName = displayName,
                    message = "Páruji se s $displayName (PIN bývá 1234 nebo 0000)..."
                )
                device.createBond()
            }
        }.onFailure { e ->
            Log.e(TAG, "Pair failed", e)
            _snapshot.value = ObdSnapshot(
                status = ObdConnectionStatus.ERROR,
                message = "Párování selhalo: ${e.localizedMessage ?: "chyba"}"
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun ensureReceiverRegistered() {
        if (discoveryReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    BluetoothDevice.ACTION_FOUND -> {
                        val dev = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                        } ?: return
                        val addr = dev.address ?: return
                        val name = runCatching { dev.name }.getOrNull() ?: "BT zařízení ($addr)"
                        val current = _discoveredDevices.value.toMutableList()
                        if (current.none { it.address == addr }) {
                            current.add(BluetoothDeviceInfo(name = name, address = addr))
                            current.sortByDescending { isLikelyObdName(it.name) }
                            _discoveredDevices.value = current
                        }
                    }
                    BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                        _isScanning.value = false
                    }
                    BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                        val dev = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                        } ?: return
                        val state = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.ERROR)
                        if (dev.address == pendingBondAddress) {
                            if (state == BluetoothDevice.BOND_BONDED) {
                                val targetName = pendingBondName ?: dev.name ?: "ELM327"
                                pendingBondAddress = null
                                pendingBondName = null
                                refreshPairedDevices()
                                connect(dev.address, targetName)
                            } else if (state == BluetoothDevice.BOND_NONE) {
                                pendingBondAddress = null
                                pendingBondName = null
                                _snapshot.value = ObdSnapshot(
                                    status = ObdConnectionStatus.ERROR,
                                    message = "Párování s adaptérem nebylo dokončeno (zkuste PIN 1234/0000)"
                                )
                            }
                        }
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
        discoveryReceiver = receiver
    }

    /**
     * Resilient 3-tier RFCOMM connection tuned for Podofo Android radios & clone ELM327 adapters:
     * 1) Standard secure SPP UUID
     * 2) Insecure SPP UUID
     * 3) Hidden RFCOMM channel-1 reflection fallback
     */
    @SuppressLint("MissingPermission")
    private fun openResilientSocket(device: BluetoothDevice): BluetoothSocket {
        var lastError: Exception? = null
        // Tier 1: Secure SPP
        try {
            val s = device.createRfcommSocketToServiceRecord(SPP_UUID)
            s.connect()
            return s
        } catch (e: Exception) {
            lastError = e
            Log.w(TAG, "Tier 1 secure SPP failed: ${e.message}")
        }
        // Tier 2: Insecure SPP
        try {
            val s = device.createInsecureRfcommSocketToServiceRecord(SPP_UUID)
            s.connect()
            return s
        } catch (e: Exception) {
            lastError = e
            Log.w(TAG, "Tier 2 insecure SPP failed: ${e.message}")
        }
        // Tier 3: Reflection RFCOMM channel 1 (classic Chinese ELM327 / Podofo radio fix)
        try {
            val method = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
            val s = method.invoke(device, 1) as BluetoothSocket
            s.connect()
            return s
        } catch (e: Exception) {
            lastError = e
            Log.e(TAG, "Tier 3 RFCOMM channel-1 fallback failed: ${e.message}")
        }
        throw lastError ?: IllegalStateException("Nepodařilo se otevřít Bluetooth RFCOMM kanál")
    }

    @SuppressLint("MissingPermission")
    fun connect(address: String, displayName: String) {
        stopDiscovery()
        stop()
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled) {
            _snapshot.value = ObdSnapshot(
                status = ObdConnectionStatus.ERROR,
                message = "Zapněte Bluetooth v nastavení rádia Podofo"
            )
            return
        }
        if (!hasBluetoothPermission()) {
            _snapshot.value = ObdSnapshot(
                status = ObdConnectionStatus.ERROR,
                message = "Chybí oprávnění Bluetooth pro připojení k OBD2"
            )
            return
        }

        _snapshot.value = ObdSnapshot(
            status = ObdConnectionStatus.CONNECTING,
            deviceName = displayName,
            message = "Připojuji se k $displayName..."
        )

        pollingJob = scope.launch(Dispatchers.IO) {
            try {
                val device = bluetoothAdapter.getRemoteDevice(address)
                bluetoothAdapter.cancelDiscovery()
                val socket = openResilientSocket(device)
                activeSocket = socket

                val input = socket.inputStream
                val output = socket.outputStream

                // Standard ELM327 initialization + handshake verification
                sendCommand(output, input, "ATZ", 650L)
                sendCommand(output, input, "ATE0", 200L)
                sendCommand(output, input, "ATL0", 150L)
                sendCommand(output, input, "ATS0", 150L)
                sendCommand(output, input, "ATSP0", 350L)
                val handshake = sendCommand(output, input, "0100", 400L)
                val ecuOk = handshake.contains("4100") || handshake.contains("SEARCHING")

                _snapshot.value = _snapshot.value.copy(
                    status = ObdConnectionStatus.CONNECTED,
                    deviceName = displayName,
                    message = if (ecuOk) "Připojeno · ECU odpovídá (ELM327 OK)" else "Připojeno k $displayName (čekám na zapalování)",
                    isDemoPreview = false
                )

                var cycle = 0
                while (isActive && socket.isConnected) {
                    val rpmRaw = sendCommand(output, input, "010C", 180L)
                    val speedRaw = sendCommand(output, input, "010D", 150L)
                    val coolantRaw = sendCommand(output, input, "0105", 150L)
                    val loadRaw = sendCommand(output, input, "0104", 150L)

                    val fuelRaw = if (cycle % 4 == 0) sendCommand(output, input, "012F", 150L) else null
                    val voltRaw = if (cycle % 3 == 0) sendCommand(output, input, "ATRV", 150L) else null
                    val intakeRaw = if (cycle % 5 == 0) sendCommand(output, input, "010F", 150L) else null
                    val dtcRaw = if (cycle % 20 == 0) sendCommand(output, input, "03", 250L) else null

                    val prev = _snapshot.value
                    _snapshot.value = prev.copy(
                        status = ObdConnectionStatus.CONNECTED,
                        rpm = parseRpm(rpmRaw) ?: prev.rpm,
                        speedKmh = parseSingleByte(speedRaw, "410D") ?: prev.speedKmh,
                        coolantTempC = parseSingleByte(coolantRaw, "4105")?.minus(40) ?: prev.coolantTempC,
                        engineLoadPercent = parseSingleByte(loadRaw, "4104")?.let { (it * 100f / 255f).roundToInt() } ?: prev.engineLoadPercent,
                        fuelPercent = fuelRaw?.let { parseSingleByte(it, "412F")?.let { b -> (b * 100f / 255f).roundToInt() } } ?: prev.fuelPercent,
                        batteryVoltage = voltRaw?.let { parseVoltage(it) } ?: prev.batteryVoltage,
                        intakeTempC = intakeRaw?.let { parseSingleByte(it, "410F")?.minus(40) } ?: prev.intakeTempC,
                        faultCodes = dtcRaw?.let { parseDtcCodes(it) } ?: prev.faultCodes
                    )
                    cycle++
                    delay(350L)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "OBD2 connection failed", e)
                closeSocket()
                _snapshot.value = ObdSnapshot(
                    status = ObdConnectionStatus.ERROR,
                    deviceName = displayName,
                    message = "Nelze navázat OBD2 spojení (${e.localizedMessage ?: "adaptér nedostupný"})"
                )
            }
        }
    }

    fun startDemoPreview() {
        stop()
        pollingJob = scope.launch {
            var tick = 0f
            while (isActive) {
                val speed = (68f + 24f * sin(tick * 0.25f) + 10f * sin(tick * 0.08f)).roundToInt().coerceIn(0, 180)
                val rpm = (1650 + speed * 22 + (140 * sin(tick * 0.7f)).roundToInt()).coerceIn(820, 4600)
                val coolant = (88 + (3 * sin(tick * 0.05f)).roundToInt())
                val volt = 14.1f + (0.2f * sin(tick * 0.3f))
                val load = (28 + (speed / 3.2f) + 8 * sin(tick * 0.4f)).roundToInt().coerceIn(10, 95)
                val intake = 24 + (3 * sin(tick * 0.09f)).roundToInt()

                _snapshot.value = ObdSnapshot(
                    status = ObdConnectionStatus.DEMO_PREVIEW,
                    deviceName = "Simulátor HUD",
                    message = "Aktivní ukázkový náhled OBD2 bez připojeného adaptéru",
                    speedKmh = speed,
                    rpm = rpm,
                    coolantTempC = coolant,
                    batteryVoltage = (volt * 10f).roundToInt() / 10f,
                    fuelPercent = 72,
                    engineLoadPercent = load,
                    intakeTempC = intake,
                    faultCodes = emptyList(),
                    isDemoPreview = true
                )
                tick += 0.35f
                delay(280L)
            }
        }
    }

    fun clearFaultCodes() {
        val sock = activeSocket
        if (sock == null || !sock.isConnected) {
            if (_snapshot.value.isDemoPreview) {
                _snapshot.value = _snapshot.value.copy(
                    faultCodes = emptyList(),
                    message = "Ukázkové chyby vymazány"
                )
            } else {
                _snapshot.value = _snapshot.value.copy(
                    message = "Pro vymazání chyb připojte ELM327 adaptér"
                )
            }
            return
        }
        scope.launch(Dispatchers.IO) {
            runCatching {
                sendCommand(sock.outputStream, sock.inputStream, "04", 350L)
                delay(250L)
                val check = sendCommand(sock.outputStream, sock.inputStream, "03", 300L)
                val remaining = parseDtcCodes(check)
                _snapshot.value = _snapshot.value.copy(
                    faultCodes = remaining,
                    message = if (remaining.isEmpty()) "Chybové kódy (DTC) vymazány" else "Zůstávají chyby: ${remaining.joinToString(", ")}"
                )
            }.onFailure { e ->
                Log.w(TAG, "Clear DTC failed", e)
                _snapshot.value = _snapshot.value.copy(message = "Nepodařilo se vymazat chyby: ${e.message}")
            }
        }
    }

    fun readFaultCodesNow() {
        val sock = activeSocket
        if (sock == null || !sock.isConnected) return
        scope.launch(Dispatchers.IO) {
            runCatching {
                val raw = sendCommand(sock.outputStream, sock.inputStream, "03", 350L)
                val codes = parseDtcCodes(raw)
                _snapshot.value = _snapshot.value.copy(
                    faultCodes = codes,
                    message = if (codes.isEmpty()) "Diagnostika OK — 0 chybových kódů" else "Nalezeny chyby: ${codes.joinToString(", ")}"
                )
            }
        }
    }

    fun stop() {
        pollingJob?.cancel()
        pollingJob = null
        closeSocket()
        _snapshot.value = ObdSnapshot(
            status = ObdConnectionStatus.DISCONNECTED,
            message = "Odpojeno — připojte ELM327 Bluetooth adaptér"
        )
    }

    fun release() {
        stopDiscovery()
        stop()
        discoveryReceiver?.let { r ->
            runCatching { context.unregisterReceiver(r) }
        }
        discoveryReceiver = null
    }

    private fun closeSocket() {
        runCatching { activeSocket?.close() }
        activeSocket = null
    }

    private fun isLikelyObdName(name: String): Boolean {
        val n = name.lowercase()
        return n.contains("obd") || n.contains("elm") || n.contains("vgate") ||
            n.contains("vlink") || n.contains("icar") || n.contains("konnwei") || n.contains("car")
    }

    private suspend fun sendCommand(
        output: OutputStream,
        input: InputStream,
        command: String,
        waitMs: Long
    ): String = withContext(Dispatchers.IO) {
        output.write("$command\r".toByteArray(Charsets.US_ASCII))
        output.flush()
        delay(waitMs)
        val buffer = ByteArray(512)
        val sb = StringBuilder()
        val deadline = System.currentTimeMillis() + 650L
        while (System.currentTimeMillis() < deadline) {
            if (input.available() > 0) {
                val read = input.read(buffer)
                if (read > 0) {
                    val chunk = String(buffer, 0, read, Charsets.US_ASCII)
                    sb.append(chunk)
                    if (chunk.contains('>')) break
                }
            } else {
                delay(25L)
            }
        }
        sb.toString().replace("\r", "").replace("\n", "").replace(">", "").replace(" ", "").trim()
    }

    private fun parseRpm(raw: String): Int? {
        val idx = raw.uppercase().indexOf("410C")
        if (idx == -1 || raw.length < idx + 8) return null
        val a = raw.substring(idx + 4, idx + 6).toIntOrNull(16) ?: return null
        val b = raw.substring(idx + 6, idx + 8).toIntOrNull(16) ?: return null
        return ((a * 256) + b) / 4
    }

    private fun parseSingleByte(raw: String, prefix: String): Int? {
        val idx = raw.uppercase().indexOf(prefix.uppercase())
        if (idx == -1 || raw.length < idx + prefix.length + 2) return null
        return raw.substring(idx + prefix.length, idx + prefix.length + 2).toIntOrNull(16)
    }

    private fun parseVoltage(raw: String): Float? {
        val match = Regex("""(\d{1,2}\.\d{1,2})""").find(raw) ?: return null
        return match.groupValues[1].toFloatOrNull()
    }

    private fun parseDtcCodes(raw: String): List<String> {
        val clean = raw.uppercase()
        if (clean.contains("NODATA") || clean.startsWith("4300")) return emptyList()
        val idx = clean.indexOf("43")
        if (idx == -1) return emptyList()
        val hex = clean.substring(idx + 2)
        val codes = mutableListOf<String>()
        var i = 0
        while (i + 4 <= hex.length) {
            val pair = hex.substring(i, i + 4)
            if (pair != "0000") {
                val firstNibble = pair[0].digitToIntOrNull(16) ?: break
                val prefix = when ((firstNibble shr 2) and 0x3) {
                    0 -> "P"
                    1 -> "C"
                    2 -> "B"
                    else -> "U"
                }
                val secondDigit = firstNibble and 0x3
                codes.add("$prefix$secondDigit${pair.substring(1)}")
            }
            i += 4
        }
        return codes
    }

    companion object {
        fun describeDtcCs(code: String): String = when (code.uppercase()) {
            "P0101" -> "Váha vzduchu (MAF) — rozsah/výkon signálu"
            "P0102" -> "Váha vzduchu (MAF) — nízký signál"
            "P0113" -> "Čidlo teploty nasávaného vzduchu — vysoký signál"
            "P0118" -> "Čidlo teploty chladicí kapaliny — vysoký signál"
            "P0128" -> "Termostat — motor nedosahuje provozní teploty"
            "P0171" -> "Chudá směs (1. řada válců)"
            "P0172" -> "Bohatá směs (1. řada válců)"
            "P0234" -> "Turbodmychadlo — překročen plnicí tlak"
            "P0299" -> "Turbodmychadlo — nízký plnicí tlak"
            "P0300" -> "Náhodné vynechávání zážehu více válců"
            "P0301" -> "Vynechání zážehu — 1. válec"
            "P0302" -> "Vynechání zážehu — 2. válec"
            "P0303" -> "Vynechání zážehu — 3. válec"
            "P0304" -> "Vynechání zážehu — 4. válec"
            "P0380" -> "Žhavicí svíčky — chyba obvodu"
            "P0401" -> "EGR ventil — nedostatečný průtok"
            "P0420" -> "Katalyzátor — nízká účinnost"
            "P0501" -> "Čidlo rychlosti vozidla — chyba signálu"
            "P0562" -> "Nízké napětí palubní sítě (< 12 V)"
            else -> when (code.firstOrNull()?.uppercaseChar()) {
                'P' -> "Hnací ústrojí / motor ($code)"
                'C' -> "Podvozek / ABS / ESP ($code)"
                'B' -> "Karoserie / komfort ($code)"
                'U' -> "Komunikace sběrnice CAN ($code)"
                else -> "Chybový kód řídicí jednotky"
            }
        }
    }
}
