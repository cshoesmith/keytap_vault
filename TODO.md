# KeyTap Vault — Play Store Launch To-Do

Actionable release checklist for publishing **KeyTap Vault** *(by Craftbeers.app)* to the Google Play Store.

---

## 1. Release Signing & Signed Bundle (Local PC)
- [ ] **Generate private upload keystore** *(back up `keytap-release.jks` safely outside the repo — never commit it!)*:
  ```powershell
  New-Item -ItemType Directory -Force -Path "$env:USERPROFILE\keystores" | Out-Null
  keytool -genkey -v -keystore "$env:USERPROFILE\keystores\keytap-release.jks" -keyalg RSA -keysize 2048 -validity 10000 -alias keytap-release
  ```
- [ ] **Create `keystore.properties`** in `bt-password-safe/` (copy from `keystore.properties.example` — already git-ignored) and fill in your keystore path, alias, and passwords.
- [ ] **Build signed `.aab` & `.apk`**:
  ```powershell
  cd c:\Users\chris\OneDrive\code\first_app\bt-password-safe
  .\gradlew.bat testDebugUnitTest bundleRelease assembleRelease
  ```
  - Signed `.aab` output: `%TEMP%\KeyTapVault-build\app\outputs\bundle\release\app-release.aab`
  - Signed `.apk` output: `%TEMP%\KeyTapVault-build\app\outputs\apk\release\app-release.apk`
- [ ] **Test the signed release APK on your physical phone** (verify R8-minified fingerprint unlock, Bluetooth pairing/reconnection, password slots, and text block sending).

---

## 2. Privacy Policy & Website (`craftbeers.app`)
- [ ] Update the contact email in `docs/PRIVACY_POLICY.md` if needed (currently `support@craftbeers.app`).
- [ ] Publish the Privacy Policy publicly at a live HTTPS URL (e.g., `https://craftbeers.app/keytap-vault/privacy`).
- [ ] *(Optional)* Publish `docs/USER_GUIDE.md` + `docs/images/` as a support page on `craftbeers.app`.

---

## 3. Google Play Console Setup
- [ ] Create app **KeyTap Vault** (`com.keytap.vault`) in Google Play Console and enroll in **Play App Signing**.
- [ ] Paste **Short Description**, **Full Description**, and category (**Tools**) from `docs/PLAY_STORE_LISTING.md`.
- [ ] Upload visual assets from `docs/images/`:
  - [ ] App Icon (`512 × 512`): `docs/images/playstore-icon-512.png`
  - [ ] Feature Graphic (`1024 × 500`): `docs/images/playstore-feature-graphic.png`
  - [ ] Phone Screenshots (sanitized): `docs/images/guide-vault-demo.png` & `docs/images/guide-send-text-demo.png` *(optional: `guide-how-it-works.png`, `guide-bluetooth-setup.png`)*
- [ ] Complete **App Content** declarations:
  - [ ] Enter live Privacy Policy URL
  - [ ] Complete **Data Safety** form (**No** data collected or shared)
  - [ ] Complete Content Rating, Target Audience, Ads (**No**), and App Access (**All functionality available without special login** — include fingerprint note from `docs/PLAY_STORE_LISTING.md`)
- [ ] Upload `app-release.aab` to a **Closed Testing** track *(note: new personal Play developer accounts require a 14-day closed test with ≥12 opted-in testers before production release)* and submit for review.

---

## 4. Source Control & Future Backlog
- [ ] *(Optional)* Push local `bt-password-safe` Git repo to a private GitHub repository (`git remote add origin <url>` → `git push -u origin main`).
- [ ] *(Future v1.1 ideas)*:
  - [ ] Additional keyboard layouts (UK, German, AZERTY, etc.)
  - [ ] Optional **Hold-to-Type** or **One-Tap Erase Last (`⌫`)** safety feature
  - [ ] Optional auto-reconnect toggle in settings
  - [ ] Encrypted export/backup option (passphrase-protected)
