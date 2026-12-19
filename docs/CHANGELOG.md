# Changelog — KeyTap Vault

All notable changes to **KeyTap Vault** *(by Craftbeers.app)* are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [1.0.0] — 2026-12-18

### Added
- **Hardware-Backed Fingerprint Vault:** Envelope encryption using an `AndroidKeyStore` AES-256-GCM Key Encryption Key (`BIOMETRIC_STRONG` per-use `CryptoObject` binding) wrapping a 256-bit Data Encryption Key stored privately on device (`allowBackup="false"`, `FLAG_SECURE`).
- **9-Slot Password Pad (3×3 Grid):** Store up to 9 labeled passwords with masked display, optional **Press Enter after typing** per slot, and a **1-second anti-double-tap cooldown lock** with a green **Sent** indicator.
- **Bluetooth HID Keyboard Emulation (Zero PC Software):** Native Android 9+ `BluetoothHidDevice` keyboard profile for Windows 10/11 (US QWERTY), Caps Lock LED detection banner, computer-only pairing filter, single active computer enforcement, auto-connect on first pairing, and silent auto-reconnect on unlock.
- **Temporary Multiline Text Block Sender:** Compact keyboard-friendly **"Send Text to PC"** modal with scrollable input, CRLF/smart-punctuation normalization, single-packet HID fast typing (~120–140 chars/sec), live **`%` progress bar**, window-focus warning, and instant **Stop** cancellation.
- **Tunable Idle Auto-Lock (`60s` / `120s` / `240s`):** Single persisted top-bar timer button with live countdown, plus immediate lock and memory zeroing when backgrounded.
- **Brand Identity & UI Polish:** Custom vector logo (Smartphone → Bluetooth → PC inside Padlock), startup splash screen (*"KeyTap Vault — by Craftbeers.app"*), thumb-zone fingerprint unlock button (auto-hidden while Android's system `BiometricPrompt` is open), unified dark bordered modals and centered status toasts, and dark edge-to-edge system bars.
- **Documentation & Play Store Kit:** User Guide with visual diagrams/demo screenshots, Architecture & Security Whitepaper, Privacy Policy, and Play Store Submission Kit.
