# Screenshot Testing Setup (Optional — Paparazzi / Roborazzi)

Digital Safe already includes multi-configuration Compose previews in `core/design/Previews.kt` covering:
- Light & Dark themes
- English (LTR) & Arabic (RTL)
- Large font scale (`1.5f`)
- Tablet adaptive width (`840dp`)

To add automated JVM screenshot regression testing locally without an emulator:

## Option A — Paparazzi
1. Add the plugin to `gradle/libs.versions.toml` and `app/build.gradle.kts` (when online with Android Studio):
   ```kotlin
   id("app.cash.paparazzi") version "<latest-compatible-with-your-AGP>"
   ```
2. Record golden snapshots:
   ```bash
   ./gradlew :app:recordPaparazziDebug
   ```
3. Verify snapshots before each release:
   ```bash
   ./gradlew :app:verifyPaparazziDebug
   ```

## Recommended Matrix
- Themes: Light, Dark
- Locales: `en` (LTR), `ar` (RTL)
- Font scales: `1.0f`, `1.5f`
- Widths: `360dp` (Compact), `600dp` (Medium), `840dp` (Expanded)
