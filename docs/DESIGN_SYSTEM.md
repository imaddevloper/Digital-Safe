# Digital Safe Design System Architecture

This document maps the 5-layer UI architecture implemented in `com.vaultx.app.core.design`:

1. **Digital Safe Custom Design System**
   - **Colors (`Color.kt`)**: Logo-derived navy (`#08121F`) and teal (`#00756A` / `#2FD6C6`), steel-blue accents, and semantic success/warning/error/favorite tokens. Verified to meet WCAG AA contrast (`>= 4.5:1` for normal text in both light and dark themes).
   - **Typography (`Type.kt`)**: Bundled `Inter` for Latin text with generous line heights for Arabic ascenders/descenders and `tabular()` numeric alignment. Planned bundled Arabic font: **IBM Plex Sans Arabic** (`docs/FONTS.md`).
   - **Shapes & Spacing (`Dimens.kt`)**: 4dp spacing scale (`Spacing`), restrained radius hierarchy (`Radii`), and 48dp minimum touch targets (`Dimens`).
   - **Components & Icons (`Components.kt`, `Icons.kt`, `ServiceBadge.kt`)**: Single unified vector icon family (`VaultIcons`) with consistent optical weight; filled variants reserved for selected top-level navigation states.

2. **Material 3 (`Theme.kt`)**
   - `VaultXTheme` wraps Material 3 with customized color schemes, typography, and shapes. `dynamicColor` defaults to `false` so wallpaper palettes never override the Digital Safe brand identity unexpectedly.

3. **Compose Foundation**
   - Custom surface containers, hairline dividers, strength meters, and accessible full-row toggle controls (`Modifier.toggleable` with `Role.Switch`).

4. **Compose Animation (`Motion.kt`, `ThemeReveal.kt`)**
   - Purposeful, short transitions honoring Android reduced-motion settings (`LocalReducedMotion`).

5. **Adaptive UI (`Adaptive.kt`)**
   - Pure breakpoint resolver (`resolveAdaptiveLayoutSpec`) covering `Compact` (`< 600dp`), `Medium` (`600..839dp`), and `Expanded` (`>= 840dp`), wired centrally into `MainShell.kt` and `UpdateNoticeBanner.kt`.
   - Future optional upgrade path: add `androidx.compose.material3.adaptive` (`ListDetailPaneScaffold`) when adding side-by-side Vault list/detail panes on tablets.

## Figma Tokens
Machine-readable tokens live in `docs/design-tokens.json`.
