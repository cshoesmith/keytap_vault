# Google Play Store Submission Kit — KeyTap Vault

Everything needed to configure your **Google Play Console** listing, complete the Data Safety & Permissions declarations, and build a signed release bundle (`.aab`).

---

## 1. Store Listing Copy (Ready to Paste)

### App Name *(12 / 30 characters)*
```text
KeyTap Vault
```

### Short Description *(79 / 80 characters)*
```text
Fingerprint-locked 9-slot Bluetooth password keyboard for PC. 100% offline.
```

### Full Description *(~1,950 / 4,000 characters)*
```text
Turn your Android phone into a hardware-encrypted Bluetooth password keyboard for your Windows PC—with zero software or drivers required on your computer.

KeyTap Vault by Craftbeers.app stores up to 9 frequently used passwords offline inside an AES-256-GCM vault bound directly to your phone's fingerprint sensor. Pair your phone with Windows once over standard Bluetooth, tap a slot, and KeyTap Vault types your password straight into the focused login screen or application.

KEY FEATURES
• 9 Encrypted Password Slots (3×3 Pad): Save labels and passwords with an optional "Press Enter after typing" toggle per slot.
• Hardware Fingerprint Security: Uses Android Keystore AES-256-GCM envelope encryption bound to BiometricPrompt CryptoObject—your vault cannot decrypt without biometric verification.
• Zero PC Software Needed: Emulates a standard Bluetooth HID keyboard natively on Android 9+, working directly with Windows 10 and Windows 11 (including lock screens and login dialogs).
• Temporary Text Block Sender: Paste or type multiline text on your phone and stream it straight to your PC with a live percentage progress bar and Stop button—never saved to disk.
• Single-PC Smart Connection: Filters paired Bluetooth devices to computers only, enforces one active computer at a time, auto-reconnects on unlock, and warns you if Caps Lock is on.
• Built-In Safety Hygiene: 1-second anti-double-tap cooldown lock, tunable idle auto-lock (60s / 120s / 240s), instant lock on backgrounding, and screenshot blocking (FLAG_SECURE).
• 100% Offline & Private: No internet permission, no cloud sync, no ads, no analytics, and no tracking.

REQUIREMENTS
• Android 9.0 or newer with Bluetooth and an enrolled fingerprint / strong biometric sensor.
• Windows 10 or Windows 11 PC with Bluetooth and a US QWERTY keyboard layout.
```

### Categorization
- **App Type:** App
- **Category:** Tools *(or Productivity)*
- **Tags:** Password Manager, Bluetooth Keyboard, Security, Offline Utility
- **Pricing:** Free *(or Paid — your choice; no ads / no in-app purchases)*

---

## 2. Google Play Console — Data Safety Declaration

Because KeyTap Vault has no `INTERNET` permission and no telemetry:
- **Does your app collect or share any of the required user data types?** → **No**
- **Is all of the user data collected by your app encrypted in transit?** → *(N/A — no data collected)*
- **Privacy Policy URL:** Host `docs/PRIVACY_POLICY.md` publicly on your site (e.g., `https://craftbeers.app/keytap-vault/privacy`) and enter that URL in Play Console → **App content → Privacy policy**.

---

## 3. Permissions & App Review Notes

If Google Play reviewers ask about Bluetooth permissions or testing:
- **`BLUETOOTH_CONNECT` & `BLUETOOTH_ADVERTISE`:** Required solely to register the Android `BluetoothHidDevice` keyboard profile, connect to a user-selected paired Windows PC, and make the phone discoverable during one-time Bluetooth pairing. No location scanning or background tracking is performed.
- **App Access / Demo Instructions for Reviewers:** KeyTap Vault requires no account sign-in or server credentials. On a device with an enrolled fingerprint, tap **Set Up Fingerprint Vault**, authenticate with biometrics, and add any test password slot.

---

## 4. Visual Assets Required for Play Console

| Asset | Required Size / Format | Status |
| :--- | :--- | :--- |
| **App Icon (High-Res)** | `512 × 512 px` PNG (32-bit, no alpha transparency) | Export from `ic_launcher_background.xml` + `ic_launcher_foreground.xml` |
| **Feature Graphic** | `1024 × 500 px` PNG or JPG | Create banner with logo + *"KeyTap Vault — Encrypted Bluetooth Password Keyboard"* |
| **Phone Screenshots** | Min 2 (up to 8), 16:9 or 9:16 PNG/JPG | Ready in `docs/splash.png`, `docs/lock.png`, `docs/vault.png` *(recommend re-capturing `vault.png` with generic labels like `Windows Login` / `Work VPN` and generic PC name before uploading publicly!)* |

---

## 5. Pre-Submission Technical Checklist

1. **Privacy Check on Public Screenshots:**
   - Notice `docs/vault.png` currently shows your real PC hostname (`W-J924SB4`) and slot labels (`vpn`, `evelynpc`). Before uploading screenshots to the public Play Store, consider capturing a clean demo screenshot with generic labels (`Windows Login`, `Work VPN`, `GitHub`) and a generic PC name (`DESKTOP-WIN11`).
2. **Generate a Release Signing Keystore (`.jks`)** *(keep private & backed up safely — NEVER commit to Git!)*:
   ```powershell
   keytool -genkey -v -keystore keytap-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias keytap-release
   ```
3. **Configure `signingConfigs.release`** in `app/build.gradle.kts` (reading keystore password/path from `local.properties` or environment variables—never hardcoding secrets in source).
4. **Update `versionCode` & `versionName`** in `app/build.gradle.kts` (currently `versionCode = 1`, `versionName = "1.0.0"`).
5. **Verify `targetSdk = 35`** (meets Google Play's current target API level requirement).
6. **Build Signed Android App Bundle (`.aab`):**
   ```powershell
   .\gradlew.bat bundleRelease
   ```
   *(Google Play requires `.aab` rather than `.apk` for new submissions; enroll in **Play App Signing** in Play Console.)*
7. **Test the Release Build on Device:**
   - Verify R8/ProGuard minification (`isMinifyEnabled = true`, `isShrinkResources = true`) does not strip anything needed by `BiometricPrompt`, Compose, or `BluetoothHidDevice`.
8. **Personal Developer Account Requirement:**
   - Note that new personal Google Play developer accounts created after Nov 2023 must run a **14-day closed test with at least 12 opted-in testers** before requesting production access.
