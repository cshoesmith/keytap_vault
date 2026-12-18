# KeyTap Vault — Maintenance & Documentation Sync Policy

Whenever you modify code, UI, permissions, security behavior, or features in **KeyTap Vault**, keep the documentation in lockstep as part of the same commit or PR.

## Documentation Sync Matrix

| Change Type | Files That MUST Be Reviewed & Updated |
| :--- | :--- |
| **Any user-visible feature or UI change** | `docs/USER_GUIDE.md`, `docs/CHANGELOG.md`, `README.md`, and affected visuals in `docs/images/` |
| **New or changed Android permissions** | `docs/PRIVACY_POLICY.md`, `docs/PLAY_STORE_LISTING.md` (Permissions & Data Safety), `docs/ARCHITECTURE_AND_SECURITY.md` |
| **Encryption, keystore, lock, or storage changes** | `docs/ARCHITECTURE_AND_SECURITY.md`, `docs/PRIVACY_POLICY.md`, `docs/USER_GUIDE.md`, `docs/CHANGELOG.md` |
| **Bluetooth HID protocol, layout, or speed changes** | `docs/ARCHITECTURE_AND_SECURITY.md`, `docs/USER_GUIDE.md`, `docs/CHANGELOG.md` |
| **Release version bump (`versionCode` / `versionName`)** | `app/build.gradle.kts`, `docs/CHANGELOG.md`, `docs/PLAY_STORE_LISTING.md` |

## Visual Asset Rules
1. **Never publish personal hostnames or real slot names** in public screenshots or Play Store graphics—use generic demo labels (`DESKTOP-WIN11`, `Windows Login`, `Work VPN`, `GitHub`, `Admin SSH`).
2. Keep real app visuals and `docs/images/` assets aligned with the latest UI layout (branding, buttons, modals, dark system bars).
3. Keep `FLAG_SECURE` enabled in `MainActivity.kt` for all committed builds; if temporarily disabled to capture reference screenshots, immediately restore it and verify before committing.

## Release Checklist (Every Play Store Update)
1. Run unit tests: `.\gradlew.bat testDebugUnitTest`
2. Verify all docs in the matrix above reflect the changes.
3. Add a new version section in `docs/CHANGELOG.md`.
4. Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
5. Build and test the signed release bundle: `.\gradlew.bat bundleRelease`.
