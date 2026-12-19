# KeyTap Vault — *by Craftbeers.app*

![KeyTap Vault Feature Graphic](docs/images/playstore-feature-graphic.png)

An offline, fingerprint-protected Android password safe that stores up to **9 encrypted passwords** and types them directly into a **Windows PC** over Bluetooth as a standard HID keyboard—no drivers or Windows companion software required.

## Screenshots

| 9-Slot Vault (Connected) | Send Text Block to PC |
| :---: | :---: |
| ![Vault Screen](docs/images/guide-vault-demo.png) | ![Send Text Modal](docs/images/guide-send-text-demo.png) |

![How KeyTap Vault Works](docs/images/guide-how-it-works.png)

## Documentation
- **[User Guide & Troubleshooting](docs/USER_GUIDE.md)** — Illustrated guide covering setup, Windows pairing, slot management, text blocks, and FAQ.
- **[Architecture & Security Whitepaper](docs/ARCHITECTURE_AND_SECURITY.md)** — Key hierarchy, AES-256-GCM envelope encryption, Bluetooth HID protocol, and threat model.
- **[Privacy Policy](docs/PRIVACY_POLICY.md)** — Play Store–ready privacy policy (100% offline, zero data collection).
- **[Google Play Store Submission Kit](docs/PLAY_STORE_LISTING.md)** — Store copy, Data Safety answers, visual assets, and `.aab` release steps.
- **[Launch To-Do Checklist](TODO.md)** — Step-by-step release signing, privacy policy hosting, and Play Console submission tasks.
- **[Changelog](docs/CHANGELOG.md)** & **[Documentation Sync Policy](AGENTS.md)** — Keeps all docs and visuals synchronized on every app update.

## Features
- **9 Encrypted Password Slots (3×3 Pad):** Tap any configured slot to type its password directly into the focused field on Windows, with an optional **Press Enter after typing** toggle per slot.
- **Send Text Block to PC:** Compact keyboard-friendly multiline text modal with single-packet HID fast typing (~120–140 chars/sec), live **`%` progress bar**, window-focus reminder, and instant **Stop** button—never saved to disk.
- **1-Second Anti-Double-Tap Lock:** Locks slot presses for 1 second after typing (showing a green **Sent** checkmark) to prevent accidental double-entry.
- **Tunable Idle Auto-Lock (`60s` / `120s` / `240s`):** Single top-bar timer button cycles and persists your idle timeout with a live countdown; auto-locks and wipes keys from memory on inactivity or when backgrounded.
- **Single-PC Bluetooth HID Keyboard:** Filters paired Bluetooth devices to **Computers only**, enforces 1 active computer at a time, automatically connects on first pairing, auto-reconnects on unlock, and warns you if **Caps Lock** is enabled on your PC.

## Security Design
- **Hardware-backed Android Keystore KEK:** A 256-bit AES-GCM Key Encryption Key is created inside `AndroidKeyStore` with `setUserAuthenticationRequired(true)` and per-use `BiometricPrompt.CryptoObject` binding.
- **Envelope Encryption:** A random 256-bit Data Encryption Key (DEK) encrypts your 9 password slots (`AES/GCM/NoPadding` with a fresh 12-byte random IV on every save) and is wrapped by the Keystore KEK.
- **Zero-Exposure Hygiene:**
  - `FLAG_SECURE` blocks screenshots, screen recording, and Recents thumbnails.
  - Auto-locks and zeroes the in-memory DEK on idle timeout or when backgrounded.
  - Cloud backup and device transfer are disabled (`android:allowBackup="false"`).

## Requirements
- Physical Android phone running **Android 9 (API 28) or higher** with a fingerprint sensor (the Android Emulator does not support Bluetooth HID hardware).
- Windows 10 / 11 PC with Bluetooth and a **US QWERTY** keyboard layout.

## How to Build & Run in Android Studio
1. Open Android Studio → **File → Open** → select this `bt-password-safe` folder.
2. Connect your Android phone via USB with **USB Debugging** enabled.
3. Click **Run** (`▶`) to install **KeyTap Vault** on your phone.

## Pairing with Windows (One-Time Setup)
1. Open **KeyTap Vault** and scan your fingerprint to initialize the encrypted vault.
2. Tap **Connect PC** → allow **Nearby Devices** Bluetooth permissions if prompted.
3. Tap **Make Discoverable**.
4. On Windows: open **Settings → Bluetooth & devices → Add device → Bluetooth**, then select your phone.
5. **KeyTap Vault** automatically detects the paired PC, connects as a Bluetooth keyboard, and returns to the 9-slot vault screen.
6. Tap any empty slot (`1`–`9`) to store a label and password, then tap that slot whenever your cursor is in a Windows password box!
