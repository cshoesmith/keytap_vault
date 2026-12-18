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
| **App Icon (High-Res)** | `512 × 512 px` PNG (32-bit, no alpha transparency) | **Ready:** `docs/images/playstore-icon-512.png` (`512 × 512` opaque PNG) |
| **Feature Graphic** | `1024 × 500 px` PNG or JPG | **Ready:** `docs/images/playstore-feature-graphic.png` (`1024 × 500` PNG) |
| **Phone Screenshots** | Min 2 (up to 8), 16:9 or 9:16 PNG/JPG | **Ready (sanitized demo data):** `docs/images/guide-vault-demo.png` & `docs/images/guide-send-text-demo.png` (plus `docs/images/guide-how-it-works.png` for docs/promo) |

---

## 5. Pre-Submission Technical Checklist

1. **Privacy Check on Public Screenshots:**
   - Upload the sanitized demo screenshots from `docs/images/` (`guide-vault-demo.png`, `guide-send-text-demo.png`, and `playstore-feature-graphic.png`) rather than raw captures containing personal PC hostnames or slot labels.
2. **Generate Your Private Release Upload Keystore (`.jks`)** *(store outside this repo & back up securely — NEVER commit to Git!)*:
   ```powershell
   New-Item -ItemType Directory -Force -Path "$env:USERPROFILE\keystores" | Out-Null
   keytool -genkey -v -keystore "$env:USERPROFILE\keystores\keytap-release.jks" -keyalg RSA -keysize 2048 -validity 10000 -alias keytap-release
   ```
3. **Create `keystore.properties` (already git-ignored):**
   - Copy `keystore.properties.example` to `keystore.properties` in the `bt-password-safe` folder and enter your keystore path, alias, and passwords. (`app/build.gradle.kts` automatically loads it for `release` builds.)
4. **Update `versionCode` & `versionName`** in `app/build.gradle.kts` (currently `versionCode = 1`, `versionName = "1.0.0"`).
5. **Verify `targetSdk = 35`** (meets Google Play's current target API level requirement).
6. **Build Your Signed Android App Bundle (`.aab`):**
   ```powershell
   .\gradlew.bat testDebugUnitTest bundleRelease
   ```
   - Output path when building inside OneDrive: `%TEMP%\KeyTapVault-build\app\outputs\bundle\release\app-release.aab` *(otherwise `app\build\outputs\bundle\release\app-release.aab`)*.
   - Upload `app-release.aab` in Google Play Console and enroll in **Play App Signing**.
7. **Test the Signed Release APK on Your Phone:**
   - Run `.\gradlew.bat assembleRelease` and install the signed release APK on your phone to verify R8-minified Biometrics + Bluetooth HID end-to-end before submitting.
8. **Personal Developer Account Requirement:**
   - Note that new personal Google Play developer accounts created after Nov 2023 must run a **14-day closed test with at least 12 opted-in testers** before requesting production access.
