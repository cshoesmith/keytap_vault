package com.keytap.vault.ui

import android.app.Application
import android.content.Context
import android.os.SystemClock
import android.security.keystore.KeyPermanentlyInvalidatedException
import androidx.biometric.BiometricManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.keytap.vault.bluetooth.BluetoothHidController
import com.keytap.vault.bluetooth.BluetoothHidState
import com.keytap.vault.bluetooth.HidConnectionStatus
import com.keytap.vault.bluetooth.HidKeyMap
import com.keytap.vault.vault.PasswordSlot
import com.keytap.vault.vault.VaultRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.crypto.Cipher

enum class AuthState {
    BIOMETRIC_NOT_ENROLLED,
    BIOMETRIC_UNAVAILABLE,
    KEY_INVALIDATED,
    LOCKED_NEEDS_SETUP,
    LOCKED_READY,
    UNLOCKED
}

data class VaultUiState(
    val authState: AuthState = AuthState.LOCKED_NEEDS_SETUP,
    val slots: List<PasswordSlot> = emptyList(),
    val editingSlotIndex: Int? = null,
    val sendingSlotIndex: Int? = null,
    val cooldownSlotIndex: Int? = null,
    val showTextSender: Boolean = false,
    val isSendingTextBlock: Boolean = false,
    val textBlockSentChars: Int = 0,
    val textBlockTotalChars: Int = 0,
    val showDevicePicker: Boolean = false,
    val idleTimeoutSeconds: Int = DEFAULT_IDLE_TIMEOUT_SECONDS,
    val idleSecondsRemaining: Int = DEFAULT_IDLE_TIMEOUT_SECONDS,
    val lockNotice: String? = null,
    val authError: String? = null,
    val snackbarMessage: String? = null
) {
    val textBlockProgress: Float
        get() = if (textBlockTotalChars > 0) {
            (textBlockSentChars.toFloat() / textBlockTotalChars.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    val textBlockPercent: Int
        get() = (textBlockProgress * 100f).toInt().coerceIn(0, 100)
}

val IDLE_TIMEOUT_OPTIONS = listOf(60, 120, 240)
const val DEFAULT_IDLE_TIMEOUT_SECONDS = 60

data class PreparedBiometricRequest(
    val isFirstTimeSetup: Boolean,
    val cipher: Cipher
)

class VaultViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val vaultRepository = VaultRepository(application)
    val hidController = BluetoothHidController(application)

    val hidState: StateFlow<BluetoothHidState> = hidController.state

    private val initialTimeoutSeconds = prefs.getInt(KEY_IDLE_TIMEOUT_SECONDS, DEFAULT_IDLE_TIMEOUT_SECONDS)
        .takeIf { it in IDLE_TIMEOUT_OPTIONS }
        ?: DEFAULT_IDLE_TIMEOUT_SECONDS

    private val _uiState = MutableStateFlow(
        VaultUiState(
            idleTimeoutSeconds = initialTimeoutSeconds,
            idleSecondsRemaining = initialTimeoutSeconds
        )
    )
    val uiState: StateFlow<VaultUiState> = _uiState.asStateFlow()

    private var lastActivityElapsedMs: Long = 0L
    private var idleLockJob: Job? = null
    private var textBlockSendJob: Job? = null

    init {
        viewModelScope.launch {
            hidState.collect { currentHid ->
                if (currentHid.status == HidConnectionStatus.CONNECTED && _uiState.value.showDevicePicker) {
                    recordUserActivity()
                    _uiState.update {
                        it.copy(
                            showDevicePicker = false,
                            snackbarMessage = "Connected to ${currentHid.connectedDeviceName ?: "PC"}"
                        )
                    }
                }
            }
        }
    }

    fun refreshBiometricCapability(canAuthenticateResult: Int) {
        if (_uiState.value.authState == AuthState.UNLOCKED) return
        if (_uiState.value.authState == AuthState.KEY_INVALIDATED) return

        val nextState = when (canAuthenticateResult) {
            BiometricManager.BIOMETRIC_SUCCESS -> {
                if (vaultRepository.hasExistingVault()) {
                    AuthState.LOCKED_READY
                } else {
                    AuthState.LOCKED_NEEDS_SETUP
                }
            }

            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> AuthState.BIOMETRIC_NOT_ENROLLED
            else -> AuthState.BIOMETRIC_UNAVAILABLE
        }
        _uiState.update { it.copy(authState = nextState) }
    }

    fun prepareBiometricAuthentication(): PreparedBiometricRequest? {
        return try {
            val isSetup = !vaultRepository.hasExistingVault()
            val cipher = if (isSetup) {
                vaultRepository.prepareSetupCipher()
            } else {
                vaultRepository.prepareUnlockCipher()
            }
            _uiState.update { it.copy(authError = null) }
            PreparedBiometricRequest(isFirstTimeSetup = isSetup, cipher = cipher)
        } catch (_: KeyPermanentlyInvalidatedException) {
            _uiState.update {
                it.copy(
                    authState = AuthState.KEY_INVALIDATED,
                    authError = "Your device's biometric credentials changed, so Android invalidated the vault key for security."
                )
            }
            null
        } catch (e: Exception) {
            _uiState.update {
                it.copy(authError = "Unable to initialize secure vault key: ${e.localizedMessage ?: "Unknown error"}")
            }
            null
        }
    }

    fun onBiometricSuccess(isFirstTimeSetup: Boolean, authenticatedCipher: Cipher) {
        try {
            val loadedSlots = if (isFirstTimeSetup) {
                vaultRepository.completeSetup(authenticatedCipher)
            } else {
                vaultRepository.completeUnlock(authenticatedCipher)
            }
            val timeoutSeconds = _uiState.value.idleTimeoutSeconds
            _uiState.update {
                it.copy(
                    authState = AuthState.UNLOCKED,
                    slots = loadedSlots,
                    idleSecondsRemaining = timeoutSeconds,
                    lockNotice = null,
                    authError = null
                )
            }
            startIdleAutoLockTimer()
            hidController.start()
        } catch (e: Exception) {
            vaultRepository.lock()
            _uiState.update {
                it.copy(
                    authError = "Failed to unlock vault: ${e.localizedMessage ?: "Decryption error"}"
                )
            }
        }
    }

    fun onBiometricError(message: String) {
        _uiState.update { it.copy(authError = message) }
    }

    fun cycleIdleTimeout() {
        val current = _uiState.value.idleTimeoutSeconds
        val currentIndex = IDLE_TIMEOUT_OPTIONS.indexOf(current).coerceAtLeast(0)
        val next = IDLE_TIMEOUT_OPTIONS[(currentIndex + 1) % IDLE_TIMEOUT_OPTIONS.size]
        prefs.edit().putInt(KEY_IDLE_TIMEOUT_SECONDS, next).apply()
        lastActivityElapsedMs = SystemClock.elapsedRealtime()
        _uiState.update {
            it.copy(
                idleTimeoutSeconds = next,
                idleSecondsRemaining = next
            )
        }
    }

    fun recordUserActivity() {
        if (_uiState.value.authState != AuthState.UNLOCKED) return
        val timeoutSeconds = _uiState.value.idleTimeoutSeconds
        lastActivityElapsedMs = SystemClock.elapsedRealtime()
        if (_uiState.value.idleSecondsRemaining != timeoutSeconds) {
            _uiState.update { it.copy(idleSecondsRemaining = timeoutSeconds) }
        }
    }

    private fun startIdleAutoLockTimer() {
        idleLockJob?.cancel()
        lastActivityElapsedMs = SystemClock.elapsedRealtime()
        idleLockJob = viewModelScope.launch {
            while (isActive && _uiState.value.authState == AuthState.UNLOCKED) {
                delay(1_000L)
                if (_uiState.value.authState != AuthState.UNLOCKED) break

                val timeoutSeconds = _uiState.value.idleTimeoutSeconds
                val timeoutMs = timeoutSeconds * 1_000L

                // Don't time out while actively typing a password or text block over Bluetooth
                if (hidState.value.isTyping ||
                    _uiState.value.sendingSlotIndex != null ||
                    _uiState.value.isSendingTextBlock
                ) {
                    lastActivityElapsedMs = SystemClock.elapsedRealtime()
                    _uiState.update { it.copy(idleSecondsRemaining = timeoutSeconds) }
                    continue
                }

                val elapsedMs = SystemClock.elapsedRealtime() - lastActivityElapsedMs
                val remainingSec = ((timeoutMs - elapsedMs) / 1_000L).toInt().coerceAtLeast(0)
                if (remainingSec <= 0) {
                    lockVault(notice = "Locked automatically after ${timeoutSeconds}s of inactivity.")
                    break
                } else {
                    _uiState.update { it.copy(idleSecondsRemaining = remainingSec) }
                }
            }
        }
    }

    fun lockVault(notice: String? = null) {
        idleLockJob?.cancel()
        idleLockJob = null
        textBlockSendJob?.cancel()
        textBlockSendJob = null
        vaultRepository.lock()
        val nextLockedState = if (vaultRepository.hasExistingVault()) {
            AuthState.LOCKED_READY
        } else {
            AuthState.LOCKED_NEEDS_SETUP
        }
        val timeoutSeconds = _uiState.value.idleTimeoutSeconds
        _uiState.update {
            it.copy(
                authState = nextLockedState,
                slots = emptyList(),
                editingSlotIndex = null,
                sendingSlotIndex = null,
                cooldownSlotIndex = null,
                showTextSender = false,
                isSendingTextBlock = false,
                textBlockSentChars = 0,
                textBlockTotalChars = 0,
                showDevicePicker = false,
                idleSecondsRemaining = timeoutSeconds,
                lockNotice = notice
            )
        }
    }

    fun resetInvalidatedVault() {
        vaultRepository.resetVault()
        _uiState.update {
            it.copy(
                authState = AuthState.LOCKED_NEEDS_SETUP,
                slots = emptyList(),
                authError = null,
                snackbarMessage = "Vault reset. Scan your fingerprint to set up a new encrypted vault."
            )
        }
    }

    fun openSlotEditor(index: Int) {
        recordUserActivity()
        _uiState.update { it.copy(editingSlotIndex = index) }
    }

    fun closeSlotEditor() {
        recordUserActivity()
        _uiState.update { it.copy(editingSlotIndex = null) }
    }

    fun saveSlot(index: Int, label: String, password: String, pressEnterAfter: Boolean) {
        val currentSlots = _uiState.value.slots
        if (currentSlots.isEmpty()) return

        val updated = currentSlots.map { slot ->
            if (slot.index == index) {
                slot.copy(
                    label = label.trim().ifEmpty { "Slot ${index + 1}" },
                    password = password,
                    pressEnterAfter = pressEnterAfter
                )
            } else {
                slot
            }
        }

        try {
            vaultRepository.saveSlots(updated)
            _uiState.update {
                it.copy(
                    slots = updated,
                    editingSlotIndex = null,
                    snackbarMessage = "Saved Slot ${index + 1}"
                )
            }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(snackbarMessage = "Failed to save slot: ${e.localizedMessage ?: "Error"}")
            }
        }
    }

    fun clearSlot(index: Int) {
        val currentSlots = _uiState.value.slots
        if (currentSlots.isEmpty()) return

        val updated = currentSlots.map { slot ->
            if (slot.index == index) PasswordSlot(index = index) else slot
        }

        try {
            vaultRepository.saveSlots(updated)
            _uiState.update {
                it.copy(
                    slots = updated,
                    editingSlotIndex = null,
                    snackbarMessage = "Cleared Slot ${index + 1}"
                )
            }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(snackbarMessage = "Failed to clear slot: ${e.localizedMessage ?: "Error"}")
            }
        }
    }

    fun onSlotTapped(slot: PasswordSlot) {
        recordUserActivity()
        if (!slot.isConfigured) {
            openSlotEditor(slot.index)
            return
        }

        val currentHid = hidState.value
        if (currentHid.status != HidConnectionStatus.CONNECTED) {
            _uiState.update {
                it.copy(
                    showDevicePicker = true,
                    snackbarMessage = "Connect to your Windows PC over Bluetooth first."
                )
            }
            return
        }

        if (currentHid.isTyping ||
            _uiState.value.sendingSlotIndex != null ||
            _uiState.value.cooldownSlotIndex != null ||
            _uiState.value.isSendingTextBlock
        ) return

        // Mark sending synchronously before launching so rapid double-taps cannot race
        _uiState.update { it.copy(sendingSlotIndex = slot.index) }

        viewModelScope.launch {
            val result = hidController.sendPassword(
                password = slot.password,
                pressEnterAfter = slot.pressEnterAfter
            )
            _uiState.update { state ->
                val message = result.fold(
                    onSuccess = {
                        val name = slot.label.ifBlank { "Slot ${slot.slotNumber}" }
                        "Typed $name to ${currentHid.connectedDeviceName ?: "PC"}"
                    },
                    onFailure = { error ->
                        error.message ?: "Failed to send password over Bluetooth."
                    }
                )
                state.copy(
                    sendingSlotIndex = null,
                    cooldownSlotIndex = slot.index,
                    snackbarMessage = message
                )
            }
            delay(TAP_COOLDOWN_MS)
            _uiState.update { state ->
                if (state.cooldownSlotIndex == slot.index) {
                    state.copy(cooldownSlotIndex = null)
                } else {
                    state
                }
            }
        }
    }

    fun openTextSender() {
        recordUserActivity()
        if (_uiState.value.isSendingTextBlock || _uiState.value.sendingSlotIndex != null) return
        val currentHid = hidState.value
        if (currentHid.status != HidConnectionStatus.CONNECTED) {
            _uiState.update {
                it.copy(
                    showDevicePicker = true,
                    snackbarMessage = "Connect to your Windows PC over Bluetooth first."
                )
            }
            return
        }
        _uiState.update { it.copy(showTextSender = true) }
    }

    fun closeTextSender() {
        recordUserActivity()
        _uiState.update { it.copy(showTextSender = false) }
    }

    fun sendTextBlock(rawText: String) {
        recordUserActivity()
        val normalized = HidKeyMap.normalizeForTextBlock(rawText)
        if (normalized.isEmpty()) {
            _uiState.update { it.copy(showTextSender = false) }
            return
        }

        val currentHid = hidState.value
        if (currentHid.status != HidConnectionStatus.CONNECTED) {
            _uiState.update {
                it.copy(
                    showTextSender = false,
                    showDevicePicker = true,
                    snackbarMessage = "Connect to your Windows PC over Bluetooth first."
                )
            }
            return
        }

        if (currentHid.isTyping || _uiState.value.sendingSlotIndex != null || _uiState.value.isSendingTextBlock) {
            return
        }

        // Immediately close the modal so we return to the main screen while typing to PC
        _uiState.update {
            it.copy(
                showTextSender = false,
                isSendingTextBlock = true,
                textBlockSentChars = 0,
                textBlockTotalChars = normalized.length
            )
        }

        textBlockSendJob = viewModelScope.launch {
            try {
                val result = hidController.sendPassword(
                    password = normalized,
                    pressEnterAfter = false,
                    fastMode = true,
                    onProgress = { sent, total ->
                        _uiState.update {
                            it.copy(
                                textBlockSentChars = sent,
                                textBlockTotalChars = total
                            )
                        }
                    }
                )
                val message = result.fold(
                    onSuccess = {
                        "Sent ${normalized.length} chars to ${currentHid.connectedDeviceName ?: "PC"}"
                    },
                    onFailure = { error ->
                        error.message ?: "Failed to send text over Bluetooth."
                    }
                )
                _uiState.update {
                    it.copy(
                        isSendingTextBlock = false,
                        textBlockSentChars = 0,
                        textBlockTotalChars = 0,
                        snackbarMessage = message
                    )
                }
            } catch (_: CancellationException) {
                _uiState.update {
                    it.copy(
                        isSendingTextBlock = false,
                        textBlockSentChars = 0,
                        textBlockTotalChars = 0,
                        snackbarMessage = "Stopped sending text to PC."
                    )
                }
            } finally {
                textBlockSendJob = null
                recordUserActivity()
            }
        }
    }

    fun cancelTextBlockSend() {
        recordUserActivity()
        textBlockSendJob?.cancel()
    }

    fun setShowDevicePicker(show: Boolean) {
        if (show) {
            hidController.start()
            hidController.refreshPairedDevices()
        }
        _uiState.update { it.copy(showDevicePicker = show) }
    }

    fun connectToDevice(address: String) {
        hidController.connectToDevice(address)
        _uiState.update { it.copy(showDevicePicker = false) }
    }

    fun disconnectDevice() {
        hidController.disconnect()
    }

    fun onBluetoothPermissionsUpdated() {
        hidController.start()
    }

    fun onBluetoothEnabled() {
        hidController.start()
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    override fun onCleared() {
        idleLockJob?.cancel()
        textBlockSendJob?.cancel()
        vaultRepository.lock()
        hidController.release()
        super.onCleared()
    }

    companion object {
        private const val PREFS_NAME = "keytap_vault_prefs"
        private const val KEY_IDLE_TIMEOUT_SECONDS = "idle_timeout_seconds"
        private const val TAP_COOLDOWN_MS = 1_000L
    }
}
