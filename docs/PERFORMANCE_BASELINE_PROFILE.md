# Baseline Profiles Setup (Optional Performance Upgrade)

Baseline Profiles pre-compile hot Compose startup and scrolling paths so Digital Safe feels smoother on mid-range and older Android devices.

## How to Generate in Android Studio
1. Open the project in Android Studio with a physical device or emulator running API 28+.
2. Use **File → New → New Module → Baseline Profile Generator** targeting `:app`.
3. Record startup and navigation through the 5 primary tabs (`Home`, `Vault`, `Generate`, `Security`, `Settings`).
4. Run the generator task so Android Studio writes `app/src/main/baseline-prof.txt`.
5. Commit `app/src/main/baseline-prof.txt` and rebuild `:app:assembleRelease`.
