# KeyTap Vault — Architecture & Security Whitepaper

This document describes the technical architecture, cryptographic design, Bluetooth HID protocol implementation, and security boundaries of **KeyTap Vault** (`com.keytap.vault`).

---

## 1. High-Level Architecture

KeyTap Vault is a single-activity, offline-only Android application built with **Kotlin**, **Jetpack Compose (Material 3)**, **AndroidX Biometric**, **Android Keystore**, and **Android Bluetooth HID Device (`BluetoothHidDevice`)**.

```mermaid
flowchart TD
    UI["Jetpack Compose UI\n(SplashScreen, LockScreen, VaultScreen)"]
    VM["VaultViewModel\n(StateFlow, Idle Auto-Lock, Cooldown)"]
    BIO["BiometricPrompt + CryptoObject\n(BIOMETRIC_STRONG)"]
    KS["KeystoreManager\n(AndroidKeyStore AES-256-GCM KEK)"]
    REPO["VaultRepository\n(Envelope Encryption + Atomic Files)"]
    HID["BluetoothHidController\n(BluetoothHidDevice Profile + HidKeyMap)"]
    PC["Windows 10/11 Host\n(Standard Bluetooth HID Keyboard Driver)"]

    UI <--> VM
    UI --> BIO
    BIO --> KS
    VM --> REPO
    REPO --> KS
    VM --> HID
    HID -- "8-byte HID Input Reports (Keystrokes)" --> PC
    PC -- "1-byte LED Output Report (Caps Lock)" --> HID
```

### Package Structure
- `com.keytap.vault` — `MainActivity` (`FragmentActivity`, `FLAG_SECURE`, dark edge-to-edge system bars, biometric prompt orchestration, runtime Bluetooth permission & pairing intents, lifecycle auto-lock).
- `com.keytap.vault.vault` — `KeystoreManager`, `AesGcmCipher`, `VaultPayloadCodec`, `VaultRepository`, `PasswordSlot`.
- `com.keytap.vault.bluetooth` — `BluetoothHidController`, `HidKeyMap`.
- `com.keytap.vault.ui` — `VaultViewModel`, `SplashScreen`, `LockScreen`, `VaultScreen`, `ui.theme.Theme`.

---

## 2. Cryptographic & Storage Design

KeyTap Vault uses **hardware-bound envelope encryption** rather than a boolean UI lock screen:

### Key Hierarchy
1. **Master Key Encryption Key (KEK):**
   - Stored exclusively inside `AndroidKeyStore` (hardware-backed TEE / StrongBox where available) under alias `keytap_vault_master_kek_v1`.
   - Algorithm: `AES/GCM/NoPadding`, 256-bit key.
   - `setUserAuthenticationRequired(true)` with per-use authentication (`setUserAuthenticationParameters(0, AUTH_BIOMETRIC_STRONG)` on API 30+, `setUserAuthenticationValidityDurationSeconds(-1)` on API 28–29).
   - `setInvalidatedByBiometricEnrollment(true)` so newly added fingerprints cannot decrypt an existing vault.
   - Every encrypt (first-time setup) and decrypt (session unlock) passes a `Cipher` initialized with the KEK inside `BiometricPrompt.CryptoObject`. The Android OS refuses to perform cryptographic operations with the KEK until strong biometric verification succeeds.

2. **Vault Data Encryption Key (DEK):**
   - Randomly generated 256-bit AES key (`SecureRandom`) created during initial setup.
   - Wrapped (encrypted) using the KEK `Cipher` and persisted alongside its GCM IV in app-private storage (`filesDir/vault_dek.bin`).
   - Unwrapped into memory (`activeDek: ByteArray`) **only** while the vault is unlocked.
   - Immediately overwritten with zeros (`activeDek.fill(0)`) and nulled on manual lock, idle timeout, backgrounding (`onStop`), or `ViewModel.onCleared()`.

3. **Encrypted Vault Payload (`filesDir/vault_slots.bin`):**
   - The 9 `PasswordSlot` entries are serialized into a deterministic, versioned binary format (`KTV1` header, `DataOutputStream` UTF strings—immune to JSON/delimiter escaping issues).
   - Encrypted using `AES/GCM/NoPadding` with the 256-bit DEK, a fresh random **12-byte (96-bit) IV** on every save, and a **128-bit GCM authentication tag** to detect tampering.
   - Plaintext serialization buffers are zeroed (`plaintext.fill(0)`) in a `finally` block immediately after encryption or decoding.
   - Persisted atomically (write to `.tmp` then rename) to prevent corruption on crash.

### Storage & OS Hardening
- **No Network Permission:** `android.permission.INTERNET` is intentionally absent from `AndroidManifest.xml`. The application cannot transmit data over any network.
- **No Cloud Backup / Device Transfer:** `android:allowBackup="false"` plus explicit exclusions in `backup_rules.xml` and `data_extraction_rules.xml`.
- **Display Security:** `WindowManager.LayoutParams.FLAG_SECURE` prevents screenshots, screen recording, and Recents app-switcher snapshots.
- **Temporary Text Isolation:** The **Send Text Block to PC** modal holds text strictly in transient Composable state; text is never persisted to disk and is discarded immediately upon sending, cancellation, or lock.

---

## 3. Bluetooth HID Keyboard Implementation

KeyTap Vault uses Android's official `android.bluetooth.BluetoothHidDevice` API (introduced in Android 9 / API 28):

- **HID Report Descriptor:** Standard USB/Bluetooth Boot Keyboard Application Collection (`Usage Page 0x01`, `Usage 0x06`, `Report ID 1`) defining:
  - 8-bit modifier bitmask (byte 0)
  - 1 reserved constant byte (byte 1)
  - 6-byte keycode array (bytes 2–7)
  - 5-bit LED Output Report + 3-bit padding (Num Lock, Caps Lock, Scroll Lock, Compose, Kana)
- **Host LED Monitoring:** Handles `onSetReport` and `onInterruptData` callbacks from Windows to detect Caps Lock state (`bit 1 / 0x02`) and surface an immediate warning banner in the UI.
- **Keystroke Timing & Safety:**
  - Serialized via a coroutine `Mutex` so concurrent taps cannot interleave reports.
  - **Password Mode:** `18 ms` key-down / `18 ms` key-up for maximum compatibility across Windows Lock Screen, UAC, and remote desktop dialogs.
  - **Fast Text Block Mode:** Single-packet HID state transitions (`13 ms` per HID report, aligned with Bluetooth Classic's ~11.25 ms polling interval) for consecutive distinct keycodes sharing the same modifier (~65–70 chars/sec with zero TX queue drops), automatically inserting an explicit key-up report (`13–15 ms`) only on repeated consecutive keycodes, Shift/modifier transitions, `Enter` (`0x28`), and the final character, plus live per-character progress reporting and cooperative coroutine cancellation (**Stop** button).
  - Guaranteed `EMPTY_REPORT` (`ByteArray(8)`) release in a `finally` block so no modifier or key can ever remain stuck on Windows, even on mid-stream cancellation or disconnect.
- **Single-Host Policy & Lifecycle Recovery:**
  - Enforces a single connected PC at a time, filters paired devices to `BluetoothClass.Device.Major.COMPUTER` by default, listens to `ACTION_BOND_STATE_CHANGED` and `ACTION_STATE_CHANGED`, automatically retries transient `registerApp()` failures, and checks `proxy.getConnectionState()` with a settle delay during silent auto-reconnect.

---

## 4. Security Boundaries & Threat Model

| Protected Against | Notes |
| :--- | :--- |
| **Offline file extraction / backup theft** | Vault files are AES-256-GCM encrypted; KEK resides in hardware Android Keystore; cloud backup is disabled. |
| **Unauthorized phone access** | Strong biometric hardware authentication (`CryptoObject`) is required on every session; vault auto-locks on backgrounding or idle timeout. |
| **Malicious PC drivers / companion software risk** | Zero software runs on the Windows PC; communicates strictly as a standard Bluetooth HID keyboard. |
| **Shoulder-surfing / screen capture** | Passwords are masked on the 3×3 pad and protected by `FLAG_SECURE`. |

### Known Limitations (By Design of Bluetooth HID)
- **Target Window Focus:** Standard Bluetooth HID is one-way for text—Windows never exposes the active window or focused input control to Bluetooth keyboards. Users must verify that the cursor is focused in the intended field on Windows before tapping a slot or sending a text block.
- **Keyboard Layout Dependency:** HID sends physical key scan codes mapped to **US QWERTY**. Non-US host layouts on Windows will remap certain symbol keys.
- **Bluetooth Transport Security:** Keystrokes traverse standard Bluetooth Classic encrypted links after pairing; pairing should be performed in a trusted environment with PIN verification.
