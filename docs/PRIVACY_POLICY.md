# Privacy Policy — KeyTap Vault

**Effective Date:** December 18, 2026  
**Developer:** Craftbeers.app  
**Application:** KeyTap Vault (`com.keytap.vault`)  
**Contact:** `support@craftbeers.app` *(update with your active support email before publishing)*

---

## Summary

**KeyTap Vault collects, transmits, shares, and sells zero personal data.** The application operates **100% offline** on your device and does not even request the Android `INTERNET` permission.

---

## 1. Data We Collect

**None.** KeyTap Vault does not collect, log, store remotely, or transmit:
- Passwords, slot labels, or temporary text blocks
- Biometric / fingerprint data
- Personal identifiers, account information, or email addresses
- Device identifiers, crash telemetry, analytics, or advertising IDs
- Location data

---

## 2. How Your Data Is Stored Locally

All vault data you enter (up to 9 slot labels and passwords) is stored exclusively in private internal storage on your Android device:
- Encrypted at rest with **AES-256-GCM** using a key protected by **Android Keystore** and bound to your device's **strong biometric authentication**.
- **Cloud Backup Disabled:** KeyTap Vault disables Android Auto Backup and device-to-device transfer for vault files so your encrypted vault never leaves your phone.
- **Temporary Text Blocks:** Text entered in the *Send Text Block to PC* modal is held only in temporary memory while being typed and is immediately discarded afterward; it is never written to storage.
- **Host PC Preference:** The Bluetooth MAC address and display name of your most recently connected computer, along with your preferred auto-lock timeout (`60s` / `120s` / `240s`), are stored locally in private app preferences solely to enable seamless reconnection.

---

## 3. Permissions Used & Why

KeyTap Vault requests only the minimum Android permissions strictly required for its core functionality:

| Permission | Purpose |
| :--- | :--- |
| **Nearby Devices (`BLUETOOTH_CONNECT`, `BLUETOOTH_ADVERTISE`)** *(and legacy `BLUETOOTH` / `BLUETOOTH_ADMIN` on Android 9–11)* | Required to register your phone as a standard Bluetooth HID keyboard, list your paired computers, make your phone discoverable for pairing, and transmit keystrokes directly to your chosen PC over Bluetooth. |
| **Biometric Hardware** | Used via Android's system `BiometricPrompt` to verify your identity and unlock your Android Keystore encryption key. KeyTap Vault never accesses, reads, or stores raw fingerprint images or biometric templates. |

KeyTap Vault does **not** request `INTERNET`, `ACCESS_FINE_LOCATION`, `CAMERA`, `CONTACTS`, or storage permissions.

---

## 4. Third-Party Services & Data Sharing

KeyTap Vault contains **no** third-party advertising SDKs, analytics SDKs, crash-reporting trackers, or cloud backends. No data is shared with any third party.

---

## 5. Data Deletion

Because all data lives strictly on your device, you can permanently delete all stored vault data at any time by:
- Clearing individual slots inside the app,
- Clearing app storage in Android **Settings → Apps → KeyTap Vault → Storage → Clear data**, or
- Uninstalling **KeyTap Vault**.

---

## 6. Children's Privacy

KeyTap Vault does not knowingly collect any personal information from anyone, including children under 13 (or the applicable age of digital consent in your jurisdiction).

---

## 7. Changes to This Policy

If this Privacy Policy is updated in a future release, the updated version will be published at this URL with a revised Effective Date.

---

## 8. Contact

If you have any questions about this Privacy Policy or KeyTap Vault's security design, please contact:

**Craftbeers.app**  
Email: `support@craftbeers.app`
