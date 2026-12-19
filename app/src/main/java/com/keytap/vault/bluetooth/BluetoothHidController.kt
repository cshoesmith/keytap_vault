package com.keytap.vault.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

data class PairedDeviceUi(
    val name: String,
    val address: String,
    val isComputer: Boolean = true
)

enum class HidConnectionStatus {
    BLUETOOTH_UNAVAILABLE,
    PERMISSION_REQUIRED,
    BLUETOOTH_DISABLED,
    INITIALIZING,
    DISCONNECTED,
    CONNECTING,
    CONNECTED
}

data class BluetoothHidState(
    val status: HidConnectionStatus = HidConnectionStatus.INITIALIZING,
    val isHidRegistered: Boolean = false,
    val localDeviceName: String? = null,
    val savedHostAddress: String? = null,
    val savedHostName: String? = null,
    val connectedDeviceName: String? = null,
    val connectedDeviceAddress: String? = null,
    val pairedComputers: List<PairedDeviceUi> = emptyList(),
    val otherPairedDevices: List<PairedDeviceUi> = emptyList(),
    val isTyping: Boolean = false,
    val isHostCapsLockOn: Boolean = false,
    val lastError: String? = null
)

/**
 * Registers this Android device as a standard Bluetooth HID Keyboard using Android 9+'s
 * BluetoothHidDevice profile so a Windows PC can pair and receive keystrokes without any
 * companion software or custom drivers.
 */
class BluetoothHidController(context: Context) {
    private val appContext = context.applicationContext
    private val hostPrefs = appContext.getSharedPreferences(HOST_PREFS_NAME, Context.MODE_PRIVATE)
    private val bluetoothManager: BluetoothManager? =
        appContext.getSystemService(BluetoothManager::class.java)
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter

    private val callbackExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val sendMutex = Mutex()

    private var hidDevice: BluetoothHidDevice? = null
    private var connectedDevice: BluetoothDevice? = null
    private var isProxyRequested = false
    private var isRegisteringApp = false
    private var registerRetryCount = 0
    private var pendingConnectAddress: String? = null
    private var isBondReceiverRegistered = false
    private var userManuallyDisconnected = false

    private val bondStateReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val btState = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    if (btState == BluetoothAdapter.STATE_OFF || btState == BluetoothAdapter.STATE_TURNING_OFF) {
                        Log.d(TAG, "Bluetooth adapter turned off; resetting HID state")
                        hidDevice = null
                        connectedDevice = null
                        isProxyRequested = false
                        isRegisteringApp = false
                        registerRetryCount = 0
                        _state.update {
                            it.copy(
                                status = HidConnectionStatus.BLUETOOTH_DISABLED,
                                isHidRegistered = false,
                                connectedDeviceName = null,
                                connectedDeviceAddress = null,
                                isHostCapsLockOn = false
                            )
                        }
                    } else if (btState == BluetoothAdapter.STATE_ON) {
                        Log.d(TAG, "Bluetooth adapter turned on; re-initializing HID profile")
                        start()
                    }
                }

                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                    val bondState = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.ERROR)
                    if (bondState == BluetoothDevice.BOND_BONDED || bondState == BluetoothDevice.BOND_NONE) {
                        refreshPairedDevices()
                    }
                    if (bondState == BluetoothDevice.BOND_BONDED && hasConnectPermission()) {
                        val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                        }
                        val isComputer =
                            device?.bluetoothClass?.majorDeviceClass == BluetoothClass.Device.Major.COMPUTER
                        if (device != null && isComputer && connectedDevice == null) {
                            connectToDevice(device.address)
                        }
                    }
                }
            }
        }
    }

    private val _state = MutableStateFlow(
        BluetoothHidState(
            savedHostAddress = hostPrefs.getString(KEY_HOST_ADDRESS, null),
            savedHostName = hostPrefs.getString(KEY_HOST_NAME, null)
        )
    )
    val state: StateFlow<BluetoothHidState> = _state.asStateFlow()

    private val hidCallback = object : BluetoothHidDevice.Callback() {
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
            Log.d(TAG, "onAppStatusChanged: registered=$registered, plugged=${pluggedDevice?.address}")
            isRegisteringApp = false
            if (registered) {
                registerRetryCount = 0
            }
            _state.update { current ->
                current.copy(
                    isHidRegistered = registered,
                    status = when {
                        !registered -> HidConnectionStatus.DISCONNECTED
                        current.status == HidConnectionStatus.INITIALIZING -> HidConnectionStatus.DISCONNECTED
                        else -> current.status
                    },
                    lastError = if (!registered) null else null
                )
            }
            if (registered) {
                refreshPairedDevices()
                val pending = pendingConnectAddress
                if (pending != null) {
                    pendingConnectAddress = null
                    mainHandler.postDelayed({ connectToDevice(pending) }, 250L)
                } else {
                    mainHandler.postDelayed({ autoConnectSavedHostIfAvailable() }, AUTO_CONNECT_SETTLE_DELAY_MS)
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onConnectionStateChanged(device: BluetoothDevice?, state: Int) {
            val deviceName = if (hasConnectPermission()) {
                device?.name?.takeIf { it.isNotBlank() } ?: device?.address
            } else {
                device?.address
            }

            when (state) {
                BluetoothProfile.STATE_CONNECTED -> {
                    // Enforce single computer connection at a time
                    val previous = connectedDevice
                    if (previous != null && device != null && previous.address != device.address && hasConnectPermission()) {
                        hidDevice?.disconnect(previous)
                    }
                    connectedDevice = device
                    userManuallyDisconnected = false
                    if (device != null && deviceName != null) {
                        saveHostPc(device.address, deviceName)
                    }
                    _state.update {
                        it.copy(
                            status = HidConnectionStatus.CONNECTED,
                            connectedDeviceName = deviceName,
                            connectedDeviceAddress = device?.address,
                            isHostCapsLockOn = false,
                            lastError = null
                        )
                    }
                }

                BluetoothProfile.STATE_CONNECTING -> {
                    _state.update {
                        it.copy(
                            status = HidConnectionStatus.CONNECTING,
                            connectedDeviceName = deviceName,
                            connectedDeviceAddress = device?.address,
                            lastError = null
                        )
                    }
                }

                BluetoothProfile.STATE_DISCONNECTED -> {
                    if (connectedDevice?.address == device?.address) {
                        connectedDevice = null
                    }
                    _state.update {
                        it.copy(
                            status = HidConnectionStatus.DISCONNECTED,
                            connectedDeviceName = null,
                            connectedDeviceAddress = null,
                            isHostCapsLockOn = false
                        )
                    }
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onGetReport(device: BluetoothDevice?, type: Byte, id: Byte, bufferSize: Int) {
            if (device == null || !hasConnectPermission()) return
            hidDevice?.replyReport(device, type, id, EMPTY_REPORT)
        }

        @SuppressLint("MissingPermission")
        override fun onSetReport(device: BluetoothDevice?, type: Byte, id: Byte, data: ByteArray?) {
            if (device == null || !hasConnectPermission()) return
            if (type == BluetoothHidDevice.REPORT_TYPE_OUTPUT) {
                updateHostLedState(data)
            }
            hidDevice?.reportError(device, BluetoothHidDevice.ERROR_RSP_SUCCESS)
        }

        override fun onInterruptData(device: BluetoothDevice?, reportId: Byte, data: ByteArray?) {
            // Windows commonly sends keyboard LED state (Num/Caps/Scroll Lock) as an output interrupt report.
            updateHostLedState(data)
        }
    }

    private val profileListener = object : BluetoothProfile.ServiceListener {
        @SuppressLint("MissingPermission")
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            if (profile != BluetoothProfile.HID_DEVICE) return
            Log.d(TAG, "onServiceConnected: HID_DEVICE proxy acquired")
            val deviceProxy = proxy as BluetoothHidDevice
            hidDevice = deviceProxy
            isProxyRequested = false

            if (!hasConnectPermission()) {
                _state.update { it.copy(status = HidConnectionStatus.PERMISSION_REQUIRED) }
                return
            }

            registerHidApp(deviceProxy)
        }

        override fun onServiceDisconnected(profile: Int) {
            if (profile != BluetoothProfile.HID_DEVICE) return
            Log.w(TAG, "onServiceDisconnected: HID_DEVICE")
            hidDevice = null
            connectedDevice = null
            isProxyRequested = false
            isRegisteringApp = false
            _state.update {
                it.copy(
                    status = HidConnectionStatus.DISCONNECTED,
                    isHidRegistered = false,
                    connectedDeviceName = null,
                    connectedDeviceAddress = null,
                    isHostCapsLockOn = false
                )
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun registerHidApp(deviceProxy: BluetoothHidDevice) {
        if (!hasConnectPermission()) return
        if (_state.value.isHidRegistered || isRegisteringApp) return

        isRegisteringApp = true
        val sdpSettings = BluetoothHidDeviceAppSdpSettings(
            "KeyTap Vault",
            "Encrypted Bluetooth Password Keyboard",
            "KeyTap",
            BluetoothHidDevice.SUBCLASS1_KEYBOARD,
            KEYBOARD_REPORT_DESCRIPTOR
        )

        val initiated = try {
            deviceProxy.registerApp(
                sdpSettings,
                null,
                null,
                callbackExecutor,
                hidCallback
            )
        } catch (e: Exception) {
            Log.e(TAG, "registerApp threw exception", e)
            false
        }

        Log.d(TAG, "registerApp returned=$initiated (attempt=${registerRetryCount + 1})")

        if (initiated) {
            refreshPairedDevices()
        } else {
            isRegisteringApp = false
            if (registerRetryCount < MAX_REGISTER_RETRIES) {
                registerRetryCount += 1
                mainHandler.postDelayed({
                    val proxy = hidDevice
                    if (proxy != null && !_state.value.isHidRegistered) {
                        registerHidApp(proxy)
                    }
                }, REGISTER_RETRY_DELAY_MS)
            } else {
                registerRetryCount = 0
                pendingConnectAddress = null
                _state.update {
                    it.copy(
                        status = HidConnectionStatus.DISCONNECTED,
                        lastError = "Could not register Bluetooth keyboard profile. Try toggling Bluetooth off and on."
                    )
                }
            }
        }
    }

    fun hasRequiredPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            hasPermission(Manifest.permission.BLUETOOTH_CONNECT) &&
                hasPermission(Manifest.permission.BLUETOOTH_ADVERTISE)
        } else {
            true
        }
    }

    fun requiredRuntimePermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_ADVERTISE
            )
        } else {
            emptyArray()
        }
    }

    @SuppressLint("MissingPermission")
    fun start() {
        val adapter = bluetoothAdapter
        if (adapter == null) {
            _state.update { it.copy(status = HidConnectionStatus.BLUETOOTH_UNAVAILABLE) }
            return
        }
        if (!hasRequiredPermissions()) {
            _state.update { it.copy(status = HidConnectionStatus.PERMISSION_REQUIRED) }
            return
        }
        if (!adapter.isEnabled) {
            _state.update {
                it.copy(
                    status = HidConnectionStatus.BLUETOOTH_DISABLED,
                    connectedDeviceName = null,
                    connectedDeviceAddress = null
                )
            }
            return
        }

        ensureBondReceiverRegistered()
        refreshPairedDevices()

        val existingProxy = hidDevice
        if (existingProxy != null) {
            if (!_state.value.isHidRegistered) {
                registerRetryCount = 0
                registerHidApp(existingProxy)
            } else if (_state.value.status == HidConnectionStatus.BLUETOOTH_DISABLED ||
                _state.value.status == HidConnectionStatus.PERMISSION_REQUIRED ||
                _state.value.status == HidConnectionStatus.INITIALIZING
            ) {
                _state.update {
                    it.copy(
                        status = if (connectedDevice != null) {
                            HidConnectionStatus.CONNECTED
                        } else {
                            HidConnectionStatus.DISCONNECTED
                        }
                    )
                }
            }
            return
        }

        if (!isProxyRequested) {
            isProxyRequested = true
            _state.update { it.copy(status = HidConnectionStatus.INITIALIZING, lastError = null) }
            val ok = adapter.getProfileProxy(appContext, profileListener, BluetoothProfile.HID_DEVICE)
            if (!ok) {
                isProxyRequested = false
                _state.update {
                    it.copy(
                        status = HidConnectionStatus.DISCONNECTED,
                        lastError = "Bluetooth HID Device profile is unavailable on this phone."
                    )
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshPairedDevices() {
        val adapter = bluetoothAdapter ?: return
        if (!hasConnectPermission() || !adapter.isEnabled) return

        val savedAddress = hostPrefs.getString(KEY_HOST_ADDRESS, null)
        val computers = mutableListOf<PairedDeviceUi>()
        val others = mutableListOf<PairedDeviceUi>()

        adapter.bondedDevices?.forEach { device ->
            val isComputer =
                device.bluetoothClass?.majorDeviceClass == BluetoothClass.Device.Major.COMPUTER
            val item = PairedDeviceUi(
                name = device.name?.takeIf { it.isNotBlank() } ?: device.address,
                address = device.address,
                isComputer = isComputer
            )
            if (isComputer || device.address == savedAddress) {
                computers.add(item)
            } else {
                others.add(item)
            }
        }

        val sortedComputers = computers.sortedWith(
            compareByDescending<PairedDeviceUi> { it.address == savedAddress }
                .thenBy { it.name.lowercase() }
        )
        val sortedOthers = others.sortedBy { it.name.lowercase() }

        val localName = adapter.name?.takeIf { it.isNotBlank() }
        _state.update {
            it.copy(
                pairedComputers = sortedComputers,
                otherPairedDevices = sortedOthers,
                localDeviceName = localName
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun autoConnectSavedHostIfAvailable() {
        if (userManuallyDisconnected || connectedDevice != null) return
        if (_state.value.status == HidConnectionStatus.CONNECTED ||
            _state.value.status == HidConnectionStatus.CONNECTING
        ) return
        val savedAddress = hostPrefs.getString(KEY_HOST_ADDRESS, null) ?: return
        val adapter = bluetoothAdapter ?: return
        if (!hasConnectPermission() || !adapter.isEnabled) return
        val stillBonded = adapter.bondedDevices?.any { it.address == savedAddress } == true
        if (stillBonded) {
            connectToDevice(savedAddress, silent = true)
        }
    }

    private fun saveHostPc(address: String, name: String) {
        hostPrefs.edit()
            .putString(KEY_HOST_ADDRESS, address)
            .putString(KEY_HOST_NAME, name)
            .apply()
        _state.update {
            it.copy(savedHostAddress = address, savedHostName = name)
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToDevice(address: String, silent: Boolean = false) {
        val adapter = bluetoothAdapter ?: return
        val proxy = hidDevice
        if (!hasConnectPermission()) {
            _state.update { it.copy(status = HidConnectionStatus.PERMISSION_REQUIRED) }
            return
        }
        val target = adapter.bondedDevices?.firstOrNull { it.address == address }
        if (target == null) {
            if (!silent) {
                _state.update { it.copy(lastError = "Selected computer is no longer paired.") }
            }
            refreshPairedDevices()
            return
        }

        val targetName = target.name?.takeIf { n -> n.isNotBlank() } ?: target.address
        userManuallyDisconnected = false
        saveHostPc(target.address, targetName)

        if (proxy == null || !_state.value.isHidRegistered) {
            // Queue the connection and immediately re-initialize/register the HID profile
            pendingConnectAddress = address
            _state.update {
                it.copy(
                    status = HidConnectionStatus.CONNECTING,
                    connectedDeviceName = targetName,
                    connectedDeviceAddress = target.address,
                    lastError = null
                )
            }
            start()
            return
        }

        pendingConnectAddress = null

        // Avoid redundant connect() calls if already connected or connecting to this PC
        val currentState = proxy.getConnectionState(target)
        if (currentState == BluetoothProfile.STATE_CONNECTED) {
            connectedDevice = target
            _state.update {
                it.copy(
                    status = HidConnectionStatus.CONNECTED,
                    connectedDeviceName = targetName,
                    connectedDeviceAddress = target.address,
                    lastError = null
                )
            }
            return
        }
        if (currentState == BluetoothProfile.STATE_CONNECTING) {
            _state.update {
                it.copy(
                    status = HidConnectionStatus.CONNECTING,
                    connectedDeviceName = targetName,
                    connectedDeviceAddress = target.address,
                    lastError = null
                )
            }
            return
        }

        // Enforce only 1 connected computer at a time
        val current = connectedDevice
        if (current != null && current.address != target.address) {
            proxy.disconnect(current)
            connectedDevice = null
        }

        _state.update {
            it.copy(
                status = HidConnectionStatus.CONNECTING,
                connectedDeviceName = targetName,
                connectedDeviceAddress = target.address,
                lastError = null
            )
        }

        val initiated = proxy.connect(target)
        Log.d(TAG, "proxy.connect($targetName, silent=$silent) returned=$initiated")
        if (!initiated) {
            _state.update {
                it.copy(
                    status = HidConnectionStatus.DISCONNECTED,
                    connectedDeviceName = null,
                    connectedDeviceAddress = null,
                    lastError = if (silent) {
                        null
                    } else {
                        "Connection failed. Make sure Bluetooth is open on your Windows PC."
                    }
                )
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        val proxy = hidDevice ?: return
        val target = connectedDevice ?: return
        if (!hasConnectPermission()) return
        userManuallyDisconnected = true
        proxy.disconnect(target)
    }

    @SuppressLint("MissingPermission")
    suspend fun sendPassword(
        password: String,
        pressEnterAfter: Boolean,
        fastMode: Boolean = false,
        onProgress: ((sentChars: Int, totalChars: Int) -> Unit)? = null
    ): Result<Unit> =
        sendMutex.withLock {
            withContext(Dispatchers.IO) {
                val proxy = hidDevice
                    ?: return@withContext Result.failure(IllegalStateException("Bluetooth keyboard is not ready."))
                val target = connectedDevice
                    ?: return@withContext Result.failure(IllegalStateException("Connect to your Windows PC first."))

                if (!hasConnectPermission()) {
                    return@withContext Result.failure(IllegalStateException("Bluetooth permission is missing."))
                }

                val keyStrokes = try {
                    HidKeyMap.encode(password, pressEnterAfter)
                } catch (e: IllegalArgumentException) {
                    return@withContext Result.failure(e)
                }

                val downDelayMs = if (fastMode) FAST_KEY_DOWN_DELAY_MS else KEY_DELAY_MS
                val upDelayMs = if (fastMode) FAST_KEY_UP_DELAY_MS else KEY_DELAY_MS

                _state.update { it.copy(isTyping = true, lastError = null) }
                onProgress?.invoke(0, keyStrokes.size)
                try {
                    // Ensure all keys start released
                    proxy.sendReport(target, REPORT_ID_KEYBOARD.toInt(), EMPTY_REPORT)
                    delay(KEY_DELAY_MS)

                    val report = ByteArray(8)
                    for (i in keyStrokes.indices) {
                        val stroke = keyStrokes[i]
                        val nextStroke = keyStrokes.getOrNull(i + 1)
                        val needsExplicitRelease = !fastMode ||
                            nextStroke == null ||
                            nextStroke.keyCode == stroke.keyCode ||
                            nextStroke.modifier != stroke.modifier ||
                            stroke.keyCode == HidKeyMap.KEY_ENTER
                        val needsExtraSettle = fastMode && (
                            stroke.keyCode == HidKeyMap.KEY_ENTER ||
                                nextStroke?.keyCode == stroke.keyCode
                            )

                        report[0] = stroke.modifier
                        report[1] = 0
                        report[2] = stroke.keyCode
                        val downOk = proxy.sendReport(target, REPORT_ID_KEYBOARD.toInt(), report)
                        if (!downOk) {
                            return@withContext Result.failure(
                                IllegalStateException("Lost Bluetooth connection while typing.")
                            )
                        }

                        if (needsExplicitRelease) {
                            delay(downDelayMs)
                            val upOk = proxy.sendReport(target, REPORT_ID_KEYBOARD.toInt(), EMPTY_REPORT)
                            if (!upOk) {
                                return@withContext Result.failure(
                                    IllegalStateException("Lost Bluetooth connection while releasing key.")
                                )
                            }
                            onProgress?.invoke(i + 1, keyStrokes.size)
                            delay(if (needsExtraSettle) FAST_SETTLE_DELAY_MS else upDelayMs)
                        } else {
                            // Next packet with a different keycode and same modifier atomically
                            // releases this key and presses the next in a single HID report.
                            onProgress?.invoke(i + 1, keyStrokes.size)
                            delay(downDelayMs)
                        }
                    }
                    Result.success(Unit)
                } finally {
                    // Always send a final release report so no modifier or key gets stuck on Windows
                    connectedDevice?.let { device ->
                        if (hasConnectPermission()) {
                            hidDevice?.sendReport(device, REPORT_ID_KEYBOARD.toInt(), EMPTY_REPORT)
                        }
                    }
                    _state.update { it.copy(isTyping = false) }
                }
            }
        }

    fun clearError() {
        _state.update { it.copy(lastError = null) }
    }

    private fun ensureBondReceiverRegistered() {
        if (isBondReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.registerReceiver(bondStateReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            appContext.registerReceiver(bondStateReceiver, filter)
        }
        isBondReceiverRegistered = true
    }

    @SuppressLint("MissingPermission")
    fun release() {
        mainHandler.removeCallbacksAndMessages(null)
        pendingConnectAddress = null
        if (isBondReceiverRegistered) {
            try {
                appContext.unregisterReceiver(bondStateReceiver)
            } catch (_: IllegalArgumentException) {
                // Already unregistered
            }
            isBondReceiverRegistered = false
        }
        val proxy = hidDevice
        if (proxy != null) {
            if (hasConnectPermission()) {
                connectedDevice?.let { proxy.disconnect(it) }
                proxy.unregisterApp()
            }
            bluetoothAdapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, proxy)
        }
        hidDevice = null
        connectedDevice = null
        isProxyRequested = false
        isRegisteringApp = false
        callbackExecutor.shutdownNow()
    }

    private fun updateHostLedState(data: ByteArray?) {
        if (data == null || data.isEmpty()) return
        val capsLockOn = (data[0].toInt() and CAPS_LOCK_LED_BIT) != 0
        _state.update { it.copy(isHostCapsLockOn = capsLockOn) }
    }

    private fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            hasPermission(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            true
        }
    }

    private fun hasPermission(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(appContext, permission) ==
            PackageManager.PERMISSION_GRANTED
    }

    companion object {
        private const val TAG = "KeyTapHid"
        private const val HOST_PREFS_NAME = "keytap_bt_host"
        private const val KEY_HOST_ADDRESS = "last_host_pc_address"
        private const val KEY_HOST_NAME = "last_host_pc_name"

        private const val MAX_REGISTER_RETRIES = 3
        private const val REGISTER_RETRY_DELAY_MS = 500L
        private const val AUTO_CONNECT_SETTLE_DELAY_MS = 450L

        private const val REPORT_ID_KEYBOARD: Byte = 0x01
        private const val CAPS_LOCK_LED_BIT = 0x02
        private const val KEY_DELAY_MS = 18L
        private const val FAST_KEY_DOWN_DELAY_MS = 13L
        private const val FAST_KEY_UP_DELAY_MS = 13L
        private const val FAST_SETTLE_DELAY_MS = 15L

        private val EMPTY_REPORT = ByteArray(8)

        /**
         * Standard 8-byte boot keyboard HID report descriptor (Report ID 1) + 5-bit LED output report.
         */
        val KEYBOARD_REPORT_DESCRIPTOR = byteArrayOf(
            0x05.toByte(), 0x01.toByte(),       // Usage Page (Generic Desktop)
            0x09.toByte(), 0x06.toByte(),       // Usage (Keyboard)
            0xA1.toByte(), 0x01.toByte(),       // Collection (Application)
            0x85.toByte(), REPORT_ID_KEYBOARD,  //   Report ID (1)
            // Modifier keys (8 bits)
            0x05.toByte(), 0x07.toByte(),       //   Usage Page (Keyboard/Keypad)
            0x19.toByte(), 0xE0.toByte(),       //   Usage Minimum (Left Control)
            0x29.toByte(), 0xE7.toByte(),       //   Usage Maximum (Right GUI)
            0x15.toByte(), 0x00.toByte(),       //   Logical Minimum (0)
            0x25.toByte(), 0x01.toByte(),       //   Logical Maximum (1)
            0x75.toByte(), 0x01.toByte(),       //   Report Size (1)
            0x95.toByte(), 0x08.toByte(),       //   Report Count (8)
            0x81.toByte(), 0x02.toByte(),       //   Input (Data, Variable, Absolute)
            // Reserved byte
            0x95.toByte(), 0x01.toByte(),       //   Report Count (1)
            0x75.toByte(), 0x08.toByte(),       //   Report Size (8)
            0x81.toByte(), 0x01.toByte(),       //   Input (Constant)
            // LED output report (Num, Caps, Scroll, Compose, Kana + 3 padding bits)
            0x95.toByte(), 0x05.toByte(),       //   Report Count (5)
            0x75.toByte(), 0x01.toByte(),       //   Report Size (1)
            0x05.toByte(), 0x08.toByte(),       //   Usage Page (LEDs)
            0x19.toByte(), 0x01.toByte(),       //   Usage Minimum (Num Lock)
            0x29.toByte(), 0x05.toByte(),       //   Usage Maximum (Kana)
            0x91.toByte(), 0x02.toByte(),       //   Output (Data, Variable, Absolute)
            0x95.toByte(), 0x01.toByte(),       //   Report Count (1)
            0x75.toByte(), 0x03.toByte(),       //   Report Size (3)
            0x91.toByte(), 0x01.toByte(),       //   Output (Constant)
            // 6-key rollover array
            0x95.toByte(), 0x06.toByte(),       //   Report Count (6)
            0x75.toByte(), 0x08.toByte(),       //   Report Size (8)
            0x15.toByte(), 0x00.toByte(),       //   Logical Minimum (0)
            0x25.toByte(), 0x65.toByte(),       //   Logical Maximum (101)
            0x05.toByte(), 0x07.toByte(),       //   Usage Page (Keyboard/Keypad)
            0x19.toByte(), 0x00.toByte(),       //   Usage Minimum (0)
            0x29.toByte(), 0x65.toByte(),       //   Usage Maximum (101)
            0x81.toByte(), 0x00.toByte(),       //   Input (Data, Array)
            0xC0.toByte()                       // End Collection
        )
    }
}
