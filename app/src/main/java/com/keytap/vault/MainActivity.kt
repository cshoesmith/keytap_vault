package com.keytap.vault

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.keytap.vault.ui.AuthState
import com.keytap.vault.ui.LockScreen
import com.keytap.vault.ui.SplashScreen
import com.keytap.vault.ui.VaultScreen
import com.keytap.vault.ui.VaultViewModel
import com.keytap.vault.ui.theme.KeyTapTheme
import kotlinx.coroutines.delay

class MainActivity : FragmentActivity() {

    private val viewModel: VaultViewModel by viewModels()

    // Prevents auto-locking the vault while a system Bluetooth permission/pairing dialog is open.
    private var skipNextAutoLock = false
    private var hasAutoPromptedBiometric = false
    private var isBiometricPromptOpen by mutableStateOf(false)

    private val bluetoothPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.onBluetoothPermissionsUpdated()
    }

    private val enableBluetoothLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.onBluetoothEnabled()
    }

    private val discoverableLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.hidController.refreshPairedDevices()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Prevent screenshots, screen recording, and sensitive app switcher thumbnails.
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        checkBiometricCapability()

        setContent {
            KeyTapTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val hidState by viewModel.hidState.collectAsStateWithLifecycle()
                var showSplash by rememberSaveable { mutableStateOf(true) }

                LaunchedEffect(Unit) {
                    if (showSplash) {
                        delay(1_400L)
                        showSplash = false
                    }
                }

                LaunchedEffect(showSplash, uiState.authState) {
                    if (showSplash) return@LaunchedEffect
                    val canPrompt = uiState.authState == AuthState.LOCKED_READY ||
                        uiState.authState == AuthState.LOCKED_NEEDS_SETUP
                    if (canPrompt && !hasAutoPromptedBiometric) {
                        hasAutoPromptedBiometric = true
                        launchBiometricPrompt()
                    }
                }

                Crossfade(
                    targetState = showSplash,
                    animationSpec = tween(durationMillis = 300),
                    label = "splashCrossfade"
                ) { isSplashVisible ->
                    if (isSplashVisible) {
                        SplashScreen()
                    } else if (uiState.authState == AuthState.UNLOCKED) {
                        VaultScreen(
                            uiState = uiState,
                            hidState = hidState,
                            onLockClick = {
                                hasAutoPromptedBiometric = true
                                viewModel.lockVault()
                            },
                            onCycleIdleTimeout = viewModel::cycleIdleTimeout,
                            onSlotTapped = viewModel::onSlotTapped,
                            onSlotEditClick = viewModel::openSlotEditor,
                            onCloseSlotEditor = viewModel::closeSlotEditor,
                            onSaveSlot = viewModel::saveSlot,
                            onClearSlot = viewModel::clearSlot,
                            onOpenTextSender = viewModel::openTextSender,
                            onCloseTextSender = viewModel::closeTextSender,
                            onSendTextBlock = viewModel::sendTextBlock,
                            onCancelTextBlockSend = viewModel::cancelTextBlockSend,
                            onOpenDevicePicker = {
                                if (!viewModel.hidController.hasRequiredPermissions()) {
                                    requestBluetoothPermissions()
                                } else {
                                    viewModel.setShowDevicePicker(true)
                                }
                            },
                            onCloseDevicePicker = { viewModel.setShowDevicePicker(false) },
                            onConnectDevice = viewModel::connectToDevice,
                            onDisconnectDevice = viewModel::disconnectDevice,
                            onRequestBluetoothPermissions = ::requestBluetoothPermissions,
                            onRequestEnableBluetooth = ::requestEnableBluetooth,
                            onMakeDiscoverable = ::requestDiscoverable,
                            onOpenBluetoothSettings = ::openBluetoothSettings,
                            onRefreshDevices = { viewModel.hidController.refreshPairedDevices() },
                            onUserActivity = viewModel::recordUserActivity,
                            onSnackbarShown = viewModel::clearSnackbar,
                            onHidErrorShown = { viewModel.hidController.clearError() }
                        )
                    } else {
                        LockScreen(
                            authState = uiState.authState,
                            lockNotice = uiState.lockNotice,
                            authError = uiState.authError,
                            isBiometricPromptVisible = isBiometricPromptOpen,
                            onAuthenticateClick = ::launchBiometricPrompt,
                            onOpenSecuritySettingsClick = ::openSecuritySettings,
                            onResetVaultClick = {
                                hasAutoPromptedBiometric = false
                                viewModel.resetInvalidatedVault()
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        viewModel.recordUserActivity()
    }

    override fun onResume() {
        super.onResume()
        skipNextAutoLock = false
        checkBiometricCapability()
        if (viewModel.uiState.value.authState == AuthState.UNLOCKED) {
            viewModel.recordUserActivity()
            viewModel.hidController.start()
            viewModel.hidController.refreshPairedDevices()
        }
    }

    override fun onStop() {
        super.onStop()
        isBiometricPromptOpen = false
        if (!skipNextAutoLock && !isChangingConfigurations &&
            viewModel.uiState.value.authState == AuthState.UNLOCKED
        ) {
            // Immediately wipe the decrypted DEK and passwords from memory when backgrounded.
            hasAutoPromptedBiometric = false
            viewModel.lockVault()
        }
    }

    private fun checkBiometricCapability() {
        val biometricManager = BiometricManager.from(this)
        val result = biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
        viewModel.refreshBiometricCapability(result)
    }

    private fun launchBiometricPrompt() {
        val prepared = viewModel.prepareBiometricAuthentication() ?: return
        val executor = ContextCompat.getMainExecutor(this)

        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    isBiometricPromptOpen = false
                    val authenticatedCipher = result.cryptoObject?.cipher
                    if (authenticatedCipher != null) {
                        viewModel.onBiometricSuccess(
                            isFirstTimeSetup = prepared.isFirstTimeSetup,
                            authenticatedCipher = authenticatedCipher
                        )
                    } else {
                        viewModel.onBiometricError("Biometric authentication did not return a valid crypto object.")
                    }
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    isBiometricPromptOpen = false
                    if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                        errorCode != BiometricPrompt.ERROR_USER_CANCELED
                    ) {
                        viewModel.onBiometricError(errString.toString())
                    }
                }

                override fun onAuthenticationFailed() {
                    viewModel.onBiometricError("Fingerprint not recognized. Please try again.")
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(
                if (prepared.isFirstTimeSetup) {
                    "Create KeyTap Vault"
                } else {
                    "Unlock KeyTap Vault"
                }
            )
            .setSubtitle(
                if (prepared.isFirstTimeSetup) {
                    "Scan your fingerprint to generate your hardware-backed encryption key"
                } else {
                    "Authenticate with your fingerprint to decrypt your passwords"
                }
            )
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .setNegativeButtonText("Cancel")
            .build()

        isBiometricPromptOpen = true
        prompt.authenticate(promptInfo, BiometricPrompt.CryptoObject(prepared.cipher))
    }

    private fun requestBluetoothPermissions() {
        val perms = viewModel.hidController.requiredRuntimePermissions()
        if (perms.isNotEmpty()) {
            skipNextAutoLock = true
            bluetoothPermissionLauncher.launch(perms)
        } else {
            viewModel.onBluetoothPermissionsUpdated()
        }
    }

    private fun requestEnableBluetooth() {
        if (!viewModel.hidController.hasRequiredPermissions()) {
            requestBluetoothPermissions()
            return
        }
        skipNextAutoLock = true
        enableBluetoothLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
    }

    private fun requestDiscoverable() {
        if (!viewModel.hidController.hasRequiredPermissions()) {
            requestBluetoothPermissions()
            return
        }
        skipNextAutoLock = true
        val intent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
            putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 120)
        }
        discoverableLauncher.launch(intent)
    }

    private fun openBluetoothSettings() {
        skipNextAutoLock = true
        startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
    }

    private fun openSecuritySettings() {
        startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
    }
}
