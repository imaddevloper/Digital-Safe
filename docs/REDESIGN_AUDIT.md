# Digital Safe — Redesign audit & staged plan

Branch: `redesign/design-system`. Environment note: this stage was prepared without an Android SDK, so
**nothing here has been built or run on a device**. Only JVM-testable logic was verified (see Verification).
The included GitHub Actions workflow builds every push/PR so the first CI run is the real compile check.

## Phase 1 — audit (what exists)
- Stack: Kotlin 2.0.21, AGP 8.7.3, Compose BOM 2024.12.01 (Material 3 1.3.x), Navigation Compose, DataStore, WorkManager, AndroidX Biometric.
- Theme: `core/design/{Color,Theme,Type,Dimens,Components}.kt`; no screen hardcodes a color (grep-verified) -> a palette change propagates everywhere.
- Navigation: `feature/shell/MainShell.kt` — bottom bar, rail from 600dp; selected indicator used the default Material secondaryContainer (source of the "purple" selected state) because only some color slots were set.
- Localization: AppCompat per-app locales (`LanguageManager`); direction follows locale; technical fields force `TextDirection.Ltr` in `SecretField`/`ValueField`.
- Biometrics: ALREADY implemented (`BiometricKeyManager`, BIOMETRIC_STRONG only, Keystore-wrapped DEK, invalidation handled, master password always the fallback). Redesign must not change this; only the UI around it.
- Home: already a structured dashboard (greeting, search, real metrics, quick actions, recents, favorites, reminders). Security screen: real local audit.
- Repeated outlined buttons: 12 files use `OutlinedButton` (Settings 6, Backup 3, Trash 3) — candidates for the settings/list-row redesign.
- Typography: system `FontFamily.Default` (no bundled font; Arabic uses system Arabic font).
- Crypto/vault format/backup format: untouched by this work and must stay so.

## Phase 2 — design system foundation (DONE in this commit)
- Semantic palette from the redesign spec (light + dark) in `Color.kt`; **all** M3 slots set explicitly (secondary/tertiary/surfaceContainer*/inverse/error containers) so no default purple can appear.
- `VaultXColors` extended (primaryPressed, surfaceElevated, onSurfaceSecondary) — backward compatible (new fields have defaults).
- Splash/window backgrounds updated to the new background tokens.
- Contrast test now asserts 36 foreground/background pairs >= 4.5:1 (text, primary, status colors, favorite, error) in both themes. Passes.
- Known: `outline` (#CBD7DC / #344751) is a decorative divider color (~1.5–1.7:1); text-field borders that must meet 3:1 non-text contrast need a stronger `outline` for inputs (follow-up).

## Remaining phases (not started; each should be its own reviewed PR, built by CI first)
3. Shell + screens: refined nav indicator, settings sections with switch rows instead of outlined buttons, vault rows/monogram, generator hierarchy, security cards with "why/how to fix", empty states.
4. RTL/LTR hardening + live language switch test matrix (AR/EN x Light/Dark); directional icons only.
5. Motion: nav transitions, press feedback, animated strength meter, reduced-motion respect (`Settings.Global.ANIMATOR_DURATION_SCALE`).
6. Biometric: UI polish only (setup guidance, lockout/invalidated messaging); no key-architecture change.
7. Verification on devices; bundled fonts (Manrope/Noto Sans Arabic) need network + license files — not possible offline here.

## Verification done
- `ContrastAndUrlTest` (palette contrast + URL validator): 2/2 pass on JVM.
- Earlier: 45 JVM unit tests pass for crypto/backup/domain logic (unchanged by this stage).
