# ADR 0001 - Foundation decisions (Milestone 0)

- **Min API:** 24 (spec 5.2). All current dependencies (Compose BOM, AppCompat 1.7, Navigation 2.8) support API 21+.
- **Compose/M3:** Compose BOM 2024.12.01 (Material 3), Kotlin 2.0.21 with the Compose compiler plugin. Pinned in `gradle/libs.versions.toml`; re-verify against latest stable before first build.
- **Language switching:** AppCompat per-app locales (`AppCompatDelegate.setApplicationLocales`) - persisted by the platform, works on API 24+, layout direction follows locale. `MainActivity` is an `AppCompatActivity` for this reason.
- **No permissions / no INTERNET:** manifest declares none. `allowBackup=false` and data-extraction rules exclude everything, so Android cloud/device-transfer backup can never copy vault files.
- **Dynamic color:** off, to keep the brand palette and verified contrast.
- **Startup:** lightweight, time-bounded (3s) metadata check; Loading always resolves to NoVault / VaultExists / Error(retry).
- **Deferred ADRs** (spec ch. 60 items 3-18): written at the milestone that needs them; crypto ADRs (3-7, 11) block Milestone 3.
