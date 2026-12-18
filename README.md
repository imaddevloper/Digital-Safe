# Digital Safe (internal code name: VaultX)

Local-first Android password manager. Spec: the project's `VaultX_Complete_Product_and_Engineering_Prompt.md`.

## Status
See PROGRESS.md (Milestones 0-6 written; 7-10 pending). Nothing has been compiled yet.

## First build
1. Open in Android Studio (Ladybug or newer) - it will sync and can generate the Gradle wrapper
   (or run `gradle wrapper --gradle-version 8.9`).
2. `./gradlew :app:testDebugUnitTest :app:assembleDebug`
3. Run on a device or emulator.

See docs/REDESIGN_BRIEF_STATUS.md for the 2026-12-18 UI stabilization pass (unbuilt, unverified on device).
