package com.keytap.vault.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.keytap.vault.bluetooth.BluetoothHidState
import com.keytap.vault.bluetooth.HidConnectionStatus
import com.keytap.vault.bluetooth.HidKeyMap
import com.keytap.vault.bluetooth.PairedDeviceUi
import com.keytap.vault.ui.theme.Amber400
import com.keytap.vault.ui.theme.Amber900
import com.keytap.vault.ui.theme.Emerald400
import com.keytap.vault.ui.theme.Emerald900
import com.keytap.vault.vault.PasswordSlot

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultScreen(
    uiState: VaultUiState,
    hidState: BluetoothHidState,
    onLockClick: () -> Unit,
    onCycleIdleTimeout: () -> Unit,
    onSlotTapped: (PasswordSlot) -> Unit,
    onSlotEditClick: (Int) -> Unit,
    onCloseSlotEditor: () -> Unit,
    onSaveSlot: (index: Int, label: String, password: String, pressEnterAfter: Boolean) -> Unit,
    onClearSlot: (index: Int) -> Unit,
    onOpenTextSender: () -> Unit,
    onCloseTextSender: () -> Unit,
    onSendTextBlock: (String) -> Unit,
    onCancelTextBlockSend: () -> Unit,
    onOpenDevicePicker: () -> Unit,
    onCloseDevicePicker: () -> Unit,
    onConnectDevice: (String) -> Unit,
    onDisconnectDevice: () -> Unit,
    onRequestBluetoothPermissions: () -> Unit,
    onRequestEnableBluetooth: () -> Unit,
    onMakeDiscoverable: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onRefreshDevices: () -> Unit,
    onUserActivity: () -> Unit,
    onSnackbarShown: () -> Unit,
    onHidErrorShown: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(message = message, duration = SnackbarDuration.Short)
        onSnackbarShown()
    }

    LaunchedEffect(hidState.lastError) {
        val error = hidState.lastError ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(message = error, duration = SnackbarDuration.Short)
        onHidErrorShown()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                title = {
                    Column {
                        Text(
                            text = "KeyTap Vault",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        val mins = uiState.idleSecondsRemaining / 60
                        val secs = uiState.idleSecondsRemaining % 60
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) {
                                    append("by Craftbeers.app")
                                }
                                append(" • Auto-locks in %d:%02d".format(mins, secs))
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    OutlinedButton(
                        onClick = onCycleIdleTimeout,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = "Auto-lock timeout",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${uiState.idleTimeoutSeconds}s",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    FilledTonalButton(
                        onClick = onLockClick,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Lock vault",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Lock", style = MaterialTheme.typography.labelLarge)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BluetoothStatusCard(
                hidState = hidState,
                onConnectClick = onOpenDevicePicker,
                onDisconnectClick = onDisconnectDevice,
                onRequestPermissionsClick = onRequestBluetoothPermissions,
                onEnableBluetoothClick = onRequestEnableBluetooth
            )

            if (hidState.status == HidConnectionStatus.CONNECTED && hidState.isHostCapsLockOn) {
                CapsLockWarningBanner()
            }

            // 3x3 Password Pad (Slots 1-9)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
            ) {
                for (row in 0 until 3) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        for (col in 0 until 3) {
                            val index = row * 3 + col
                            val slot = uiState.slots.getOrNull(index) ?: PasswordSlot(index = index)
                            PasswordSlotTile(
                                slot = slot,
                                isConnected = hidState.status == HidConnectionStatus.CONNECTED,
                                isSending = uiState.sendingSlotIndex == slot.index,
                                isCoolingDown = uiState.cooldownSlotIndex == slot.index,
                                isAnySending = uiState.sendingSlotIndex != null ||
                                    uiState.cooldownSlotIndex != null ||
                                    uiState.isSendingTextBlock ||
                                    hidState.isTyping,
                                onTap = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSlotTapped(slot)
                                },
                                onEdit = { onSlotEditClick(slot.index) },
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(0.95f)
                            )
                        }
                    }
                }
            }

            // Temporary text block sender button (or live sending progress bar)
            if (uiState.isSendingTextBlock) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Sending to ${hidState.connectedDeviceName ?: "PC"} • ${uiState.textBlockPercent}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${uiState.textBlockSentChars} / ${uiState.textBlockTotalChars} chars • Do not switch PC windows",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Amber400,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = onCancelTextBlockSend,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = "Stop typing",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Stop", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        LinearProgressIndicator(
                            progress = { uiState.textBlockProgress },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
            } else {
                FilledTonalButton(
                    onClick = onOpenTextSender,
                    enabled = uiState.sendingSlotIndex == null && !hidState.isTyping,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Keyboard,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Send Text Block to PC",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Text(
                text = "Tap any saved slot to type it on Windows • Tap the pencil icon to edit",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            )
        }
    }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp)
        ) { data ->
            VaultSnackbar(data = data)
        }
    }

    if (uiState.showTextSender) {
        SendTextBlockDialog(
            connectedDeviceName = hidState.connectedDeviceName,
            onDismiss = onCloseTextSender,
            onUserActivity = onUserActivity,
            onSendToPc = onSendTextBlock
        )
    }

    val editingIndex = uiState.editingSlotIndex
    if (editingIndex != null) {
        val slot = uiState.slots.getOrNull(editingIndex) ?: PasswordSlot(index = editingIndex)
        EditSlotDialog(
            slot = slot,
            onDismiss = onCloseSlotEditor,
            onUserActivity = onUserActivity,
            onSave = { label, password, pressEnter ->
                onSaveSlot(slot.index, label, password, pressEnter)
            },
            onClear = { onClearSlot(slot.index) }
        )
    }

    if (uiState.showDevicePicker) {
        DevicePickerBottomSheet(
            hidState = hidState,
            onDismiss = onCloseDevicePicker,
            onDeviceClick = onConnectDevice,
            onMakeDiscoverable = onMakeDiscoverable,
            onOpenBluetoothSettings = onOpenBluetoothSettings,
            onRefresh = onRefreshDevices
        )
    }
}

@Composable
private fun BluetoothStatusCard(
    hidState: BluetoothHidState,
    onConnectClick: () -> Unit,
    onDisconnectClick: () -> Unit,
    onRequestPermissionsClick: () -> Unit,
    onEnableBluetoothClick: () -> Unit
) {
    val isConnected = hidState.status == HidConnectionStatus.CONNECTED
    val isConnecting = hidState.status == HidConnectionStatus.CONNECTING ||
        hidState.status == HidConnectionStatus.INITIALIZING

    val containerColor = when {
        isConnected -> Emerald900.copy(alpha = 0.45f)
        hidState.status == HidConnectionStatus.PERMISSION_REQUIRED ||
            hidState.status == HidConnectionStatus.BLUETOOTH_DISABLED -> Amber900.copy(alpha = 0.4f)
        else -> MaterialTheme.colorScheme.surface
    }

    val borderColor = when {
        isConnected -> Emerald400.copy(alpha = 0.65f)
        hidState.status == HidConnectionStatus.PERMISSION_REQUIRED ||
            hidState.status == HidConnectionStatus.BLUETOOTH_DISABLED -> Amber400.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.outline
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                when (hidState.status) {
                    HidConnectionStatus.PERMISSION_REQUIRED -> onRequestPermissionsClick()
                    HidConnectionStatus.BLUETOOTH_DISABLED -> onEnableBluetoothClick()
                    HidConnectionStatus.DISCONNECTED,
                    HidConnectionStatus.INITIALIZING -> onConnectClick()
                    else -> Unit
                }
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isConnected -> Emerald400.copy(alpha = 0.2f)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isConnecting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Icon(
                        imageVector = when (hidState.status) {
                            HidConnectionStatus.CONNECTED -> Icons.Rounded.BluetoothConnected
                            HidConnectionStatus.BLUETOOTH_DISABLED,
                            HidConnectionStatus.BLUETOOTH_UNAVAILABLE -> Icons.Rounded.BluetoothDisabled
                            else -> Icons.Rounded.Bluetooth
                        },
                        contentDescription = null,
                        tint = when {
                            isConnected -> Emerald400
                            hidState.status == HidConnectionStatus.PERMISSION_REQUIRED ||
                                hidState.status == HidConnectionStatus.BLUETOOTH_DISABLED -> Amber400
                            else -> MaterialTheme.colorScheme.primary
                        }
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (hidState.status) {
                        HidConnectionStatus.CONNECTED ->
                            hidState.connectedDeviceName ?: "Windows PC"
                        HidConnectionStatus.CONNECTING ->
                            hidState.connectedDeviceName ?: "Connecting to PC..."
                        HidConnectionStatus.INITIALIZING -> "Starting Bluetooth Keyboard..."
                        HidConnectionStatus.DISCONNECTED -> "Not Connected"
                        HidConnectionStatus.BLUETOOTH_DISABLED -> "Bluetooth is Off"
                        HidConnectionStatus.PERMISSION_REQUIRED -> "Bluetooth Permission Needed"
                        HidConnectionStatus.BLUETOOTH_UNAVAILABLE -> "Bluetooth Unavailable"
                    },
                    style = if (isConnected || hidState.status == HidConnectionStatus.CONNECTING) {
                        MaterialTheme.typography.titleLarge
                    } else {
                        MaterialTheme.typography.titleSmall
                    },
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when (hidState.status) {
                        HidConnectionStatus.CONNECTED -> "Connected as keyboard"
                        HidConnectionStatus.CONNECTING -> "Connecting as keyboard..."
                        HidConnectionStatus.DISCONNECTED ->
                            "Pair and connect your Windows PC"
                        HidConnectionStatus.PERMISSION_REQUIRED ->
                            "Allow Nearby Devices to emulate a keyboard"
                        HidConnectionStatus.BLUETOOTH_DISABLED ->
                            "Enable Bluetooth to connect to your PC"
                        HidConnectionStatus.INITIALIZING ->
                            "Registering HID keyboard profile"
                        HidConnectionStatus.BLUETOOTH_UNAVAILABLE ->
                            "This device has no Bluetooth adapter"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isConnected) {
                        Emerald400
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            when (hidState.status) {
                HidConnectionStatus.CONNECTED -> {
                    OutlinedButton(
                        onClick = onDisconnectClick,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Disconnect", style = MaterialTheme.typography.labelMedium)
                    }
                }

                HidConnectionStatus.PERMISSION_REQUIRED -> {
                    Button(
                        onClick = onRequestPermissionsClick,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Allow", style = MaterialTheme.typography.labelMedium)
                    }
                }

                HidConnectionStatus.BLUETOOTH_DISABLED -> {
                    Button(
                        onClick = onEnableBluetoothClick,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Turn On", style = MaterialTheme.typography.labelMedium)
                    }
                }

                HidConnectionStatus.BLUETOOTH_UNAVAILABLE -> Unit

                else -> {
                    Button(
                        onClick = onConnectClick,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("Connect PC", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun CapsLockWarningBanner() {
    Surface(
        color = Amber900.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, Amber400.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = Amber400,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Caps Lock is ON on your PC — uppercase/lowercase letters will invert.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@Composable
private fun PasswordSlotTile(
    slot: PasswordSlot,
    isConnected: Boolean,
    isSending: Boolean,
    isCoolingDown: Boolean,
    isAnySending: Boolean,
    onTap: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isConfigured = slot.isConfigured

    val containerColor = when {
        isSending -> MaterialTheme.colorScheme.primaryContainer
        isCoolingDown -> Emerald900.copy(alpha = 0.5f)
        isConfigured && isConnected -> MaterialTheme.colorScheme.surface
        isConfigured -> MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    }

    val borderColor = when {
        isSending -> MaterialTheme.colorScheme.primary
        isCoolingDown -> Emerald400
        isConfigured && isConnected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        isConfigured -> MaterialTheme.colorScheme.outline
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(if (isSending || isCoolingDown) 2.dp else 1.dp, borderColor),
        modifier = modifier.clickable(enabled = !isAnySending, onClick = onTap)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
        ) {
            // Top-left slot number badge
            Surface(
                shape = CircleShape,
                color = if (isConfigured) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                modifier = Modifier
                    .size(24.dp)
                    .align(Alignment.TopStart)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = slot.slotNumber.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isConfigured) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            // Top-right edit button for configured slots
            if (isConfigured && !isSending && !isCoolingDown) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .size(28.dp)
                        .align(Alignment.TopEnd)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit slot ${slot.slotNumber}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Center content
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (isSending) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(26.dp),
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Typing...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else if (isCoolingDown) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Sent",
                        tint = Emerald400,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Sent",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Emerald400
                    )
                } else if (isConfigured) {
                    Text(
                        text = slot.label.ifBlank { "Slot ${slot.slotNumber}" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "••••••••",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add password",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Empty",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Bottom indicator if auto-Enter is enabled
            if (isConfigured && slot.pressEnterAfter && !isSending) {
                Row(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardReturn,
                        contentDescription = "Presses Enter after typing",
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SendTextBlockDialog(
    connectedDeviceName: String?,
    onDismiss: () -> Unit,
    onUserActivity: () -> Unit,
    onSendToPc: (String) -> Unit
) {
    var text by remember { mutableStateOf("") }
    val normalized = remember(text) { HidKeyMap.normalizeForTextBlock(text) }
    val unsupportedChars = remember(normalized) { HidKeyMap.findUnsupportedChars(normalized) }
    val canSend = normalized.isNotEmpty() && unsupportedChars.isEmpty()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                tonalElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Keyboard,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Send Text to PC",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Temporary to ${connectedDeviceName ?: "PC"} • Not saved",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    OutlinedTextField(
                        value = text,
                        onValueChange = {
                            onUserActivity()
                            text = it
                        },
                        placeholder = { Text("Type or paste text to send to your PC...") },
                        minLines = 3,
                        maxLines = 4,
                        isError = unsupportedChars.isNotEmpty(),
                        supportingText = {
                            if (unsupportedChars.isNotEmpty()) {
                                Text(
                                    text = "Unsupported characters: ${unsupportedChars.joinToString(" ")}",
                                    color = MaterialTheme.colorScheme.error
                                )
                            } else {
                                val lineCount = if (normalized.isEmpty()) 0 else normalized.count { it == '\n' } + 1
                                Text("${normalized.length} chars • $lineCount ${if (lineCount == 1) "line" else "lines"}")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Surface(
                        color = Amber900.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, Amber400.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = Amber400,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Do not switch PC windows until typing finishes.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (text.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    onUserActivity()
                                    text = ""
                                }
                            ) {
                                Text("Clear")
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        TextButton(onClick = onDismiss) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Button(
                            onClick = { onSendToPc(text) },
                            enabled = canSend,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Send to PC")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditSlotDialog(
    slot: PasswordSlot,
    onDismiss: () -> Unit,
    onUserActivity: () -> Unit,
    onSave: (label: String, password: String, pressEnterAfter: Boolean) -> Unit,
    onClear: () -> Unit
) {
    var label by remember(slot.index) { mutableStateOf(slot.label) }
    var password by remember(slot.index) { mutableStateOf(slot.password) }
    var pressEnterAfter by remember(slot.index) { mutableStateOf(slot.pressEnterAfter) }
    var showPassword by remember { mutableStateOf(false) }

    val unsupportedChars = remember(password) { HidKeyMap.findUnsupportedChars(password) }
    val canSave = password.isNotEmpty() && unsupportedChars.isEmpty()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                tonalElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (slot.isConfigured) Icons.Rounded.Edit else Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (slot.isConfigured) {
                                    "Edit Slot ${slot.slotNumber}"
                                } else {
                                    "Set Up Slot ${slot.slotNumber}"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Encrypted with AES-256-GCM on this device",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = label,
                        onValueChange = {
                            onUserActivity()
                            if (it.length <= 24) label = it
                        },
                        label = { Text("Button Label") },
                        placeholder = { Text("e.g. Windows Login") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            onUserActivity()
                            password = it
                        },
                        label = { Text("Password") },
                        singleLine = true,
                        isError = unsupportedChars.isNotEmpty(),
                        visualTransformation = if (showPassword) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) {
                                        Icons.Rounded.VisibilityOff
                                    } else {
                                        Icons.Rounded.Visibility
                                    },
                                    contentDescription = if (showPassword) "Hide password" else "Show password"
                                )
                            }
                        },
                        supportingText = {
                            if (unsupportedChars.isNotEmpty()) {
                                Text(
                                    text = "Unsupported non-US-ASCII characters: ${unsupportedChars.joinToString(" ")}",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Press Enter after typing",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Automatically submits the login form",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = pressEnterAfter,
                            onCheckedChange = {
                                onUserActivity()
                                pressEnterAfter = it
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (slot.isConfigured) {
                            TextButton(onClick = onClear) {
                                Text("Clear", color = MaterialTheme.colorScheme.error)
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        TextButton(onClick = onDismiss) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Button(
                            onClick = { onSave(label, password, pressEnterAfter) },
                            enabled = canSave,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultSnackbar(data: SnackbarData) {
    val msg = data.visuals.message
    val lower = msg.lowercase()
    val isError = lower.contains("failed") ||
        lower.contains("lost") ||
        lower.contains("could not") ||
        lower.contains("error") ||
        lower.contains("stopped")
    val isSuccess = lower.startsWith("sent ") ||
        lower.startsWith("typed ") ||
        lower.startsWith("saved ") ||
        lower.startsWith("connected ")

    val borderColor = when {
        isError -> MaterialTheme.colorScheme.error.copy(alpha = 0.75f)
        isSuccess -> Emerald400.copy(alpha = 0.75f)
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
    }
    val containerColor = when {
        isError -> MaterialTheme.colorScheme.errorContainer
        isSuccess -> Emerald900.copy(alpha = 0.92f)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val icon = when {
        isError -> Icons.Rounded.Warning
        isSuccess -> Icons.Rounded.CheckCircle
        else -> Icons.Rounded.Info
    }
    val iconTint = when {
        isError -> MaterialTheme.colorScheme.error
        isSuccess -> Emerald400
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.25.dp, borderColor),
        shadowElevation = 12.dp,
        modifier = Modifier.widthIn(min = 180.dp, max = 320.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = msg,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DevicePickerBottomSheet(
    hidState: BluetoothHidState,
    onDismiss: () -> Unit,
    onDeviceClick: (String) -> Unit,
    onMakeDiscoverable: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onRefresh: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showOtherDevices by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Connect Windows PC",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh paired devices"
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val phoneNameHint = hidState.localDeviceName?.let { " (\"$it\")" } ?: ""
                Text(
                    text = "First-time setup: Tap \"Make Discoverable\", then on Windows go to Settings → Bluetooth & devices → Add device → Bluetooth and select this phone$phoneNameHint. Once paired, KeyTap Vault connects and returns to your vault automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onMakeDiscoverable,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bluetooth,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Make Discoverable", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                OutlinedButton(
                    onClick = onOpenBluetoothSettings,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Bluetooth settings",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            Text(
                text = "Paired Computers (1 active at a time)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (hidState.pairedComputers.isEmpty()) {
                Text(
                    text = "No paired computers found yet. Tap \"Make Discoverable\" above, pair your phone from Windows Bluetooth settings, then tap Refresh.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(hidState.pairedComputers, key = { it.address }) { device ->
                        PairedDeviceRow(
                            device = device,
                            isConnected = device.address == hidState.connectedDeviceAddress &&
                                hidState.status == HidConnectionStatus.CONNECTED,
                            onClick = { onDeviceClick(device.address) }
                        )
                    }
                }
            }

            if (hidState.otherPairedDevices.isNotEmpty()) {
                TextButton(
                    onClick = { showOtherDevices = !showOtherDevices },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = if (showOtherDevices) {
                            "Hide non-computer devices"
                        } else {
                            "PC not listed? Show other paired devices (${hidState.otherPairedDevices.size})"
                        },
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                if (showOtherDevices) {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(hidState.otherPairedDevices, key = { it.address }) { device ->
                            PairedDeviceRow(
                                device = device,
                                isConnected = device.address == hidState.connectedDeviceAddress &&
                                    hidState.status == HidConnectionStatus.CONNECTED,
                                onClick = { onDeviceClick(device.address) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PairedDeviceRow(
    device: PairedDeviceUi,
    isConnected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isConnected) {
            Emerald900.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            1.dp,
            if (isConnected) Emerald400.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Computer,
                contentDescription = null,
                tint = if (isConnected) Emerald400 else MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = device.address,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = if (isConnected) "Connected" else "Connect",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isConnected) Emerald400 else MaterialTheme.colorScheme.primary
            )
        }
    }
}
