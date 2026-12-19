# VaultX progress checkpoint

Legend: [x] source & unit tests written; awaiting Gradle setup & build verification (per user instruction to defer Gradle files until all application logic/UI is complete).

| Milestone | State |
|---|---|
| 0 Foundation | [x] |
| 1 Visual/localization | [x] Light/Dark tokens, EN/AR parity verified (284 keys), RTL via per-app locale, WCAG AA contrast unit test |
| 2 Onboarding/profile/password | [x] Welcome (Create + Restore Backup), profile, master password (+strength), confirm + warning |
| 3 Crypto core | [x] Argon2id, AES-GCM, envelope DEK, VLTM metadata, v2 ECDH AutoBackupKeyBundle, UrlValidator, tests |
| 4 Create/unlock | [x] single-flight, timeout, staged progress, verify-after-write, interrupted-setup recovery, unlock + cooldown + restore |
| 5 Credential CRUD + Notes + Categories + Trash | [x] add/edit/details/soft-delete, search, sort, custom categories, tags, presets, safe URL launch, Secure Notes, 30-day Recently Deleted |
| 6 Generator + Security Center | [x] secure generator, local audit (weak/reused/old/empty/incomplete) |
| 7 Backup/restore | [x] VLTX v1 & v2 containers, SAF folder tree (`VaultX/Backups/{Automatic,Manual}`, `Backup_Index.vxi`, `README.txt`), retention (4/8/12), merge with conflict resolution, replace with safety backup, restore from Welcome & Unlock |
| 8 Weekly backup (WorkManager) | [x] `WeeklyBackupWorker` + `WeeklyBackupScheduler` + sealed v2 snapshots (no passwords stored) + honest status UI |
| 9 Biometric + auto-lock + settings | [x] `BiometricKeyManager` (`BIOMETRIC_STRONG`), `SessionAutoLockController` (timeouts + `ACTION_SCREEN_OFF`), `AppPreferencesRepository` (DataStore), Theme/Clipboard/`FLAG_SECURE`, Change Master Password, Wipe Vault, About/Licenses |
| 10 Hardening/ADRs/tests | [x] ADRs 0001–0005 covering all 18 Appendix D topics, extended unit tests, Compose UI smoke test |

## Gradle phase - status 2026-12-17
Wrapper files, dependencies, androidTest runner, release signing (external), and ProGuard rules are now in place.
Not yet run: `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease` (needs Android SDK + network).
45 JVM-only unit tests were compiled and run successfully outside Gradle.

## Original Gradle phase checklist (historical)
1. Generate missing Gradle Wrapper files (`gradlew`, `gradlew.bat`, `gradle-wrapper.jar`) for Gradle 8.9 (preserving `gradle/wrapper/gradle-wrapper.properties`).
2. Add the 3 new libraries to `gradle/libs.versions.toml` and `app/build.gradle.kts`:
   - `androidx.datastore:datastore-preferences` (e.g. `1.1.1`)
   - `androidx.biometric:biometric` (e.g. `1.1.0`)
   - `androidx.work:work-runtime-ktx` (e.g. `2.10.0`)
   - Plus `androidx.compose.ui:ui-test-junit4` / `ui-test-manifest` for `androidTest`.
3. Update `app/proguard-rules.pro` if needed after running `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease`.
4. Run unit tests & fix any compile/API signature issues (e.g. `argon2kt` signature).

## Intentional Post-V1 Deferrals (Spec 2.2, 39, 40, ADR 0005)
- Android Autofill Service (`AutofillService`)
- TOTP Authenticator
