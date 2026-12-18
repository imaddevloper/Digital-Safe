package com.vaultx.app.core.design

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Centralized CAVR / Digital Safe semantic palette: Midnight Navy + Sapphire Blue + Cool Cyan + Soft Violet.
 * Source of truth: UI/UX Stabilization & Redesign Brief, section 4. Only light/dark tonal values that failed
 * WCAG AA were adjusted (light `secondary` 24738F -> 216D88, see docs/REDESIGN_BRIEF_STATUS.md).
 * All Material 3 slots are mapped explicitly so no baseline purple can appear. Screens must use
 * MaterialTheme.colorScheme / MaterialTheme.vaultx, never raw hex values.
 */
object VaultPalette {
    // Light
    val LightBackground = Color(0xFFF4F6FC)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceContainer = Color(0xFFEAF0FA)
    val LightSurfaceElevated = Color(0xFFFFFFFF)
    val LightSurfaceHighest = Color(0xFFDFE7F4)
    val LightPrimary = Color(0xFF365FC4)
    val LightPrimaryPressed = Color(0xFF2A4FAB)
    val LightPrimaryContainer = Color(0xFFDCE5FF)
    val LightOnPrimaryContainer = Color(0xFF142D65)
    val LightSecondary = Color(0xFF216D88)
    val LightSecondaryContainer = Color(0xFFD4EFF8)
    val LightOnSecondaryContainer = Color(0xFF103B4C)
    val LightTertiary = Color(0xFF7051B5)
    val LightTertiaryContainer = Color(0xFFEBDDFF)
    val LightOnTertiaryContainer = Color(0xFF2B174F)
    val LightOnBackground = Color(0xFF172238)
    val LightOnSurface = Color(0xFF1C2940)
    val LightOnSurfaceSecondary = Color(0xFF53627A)
    val LightOutline = Color(0xFFAAB7CC)
    val LightOutlineVariant = Color(0xFFD5DEEB)
    val LightSuccess = Color(0xFF237A52)
    val LightSuccessContainer = Color(0xFFDDF3E7)
    val LightWarning = Color(0xFF8A5A0A)
    val LightWarningContainer = Color(0xFFFAEDD6)
    val LightError = Color(0xFFB32635)
    val LightErrorContainer = Color(0xFFFBE4E6)
    val LightFavorite = Color(0xFFB54768)
    val LightFavoriteContainer = Color(0xFFFAE6EC)

    // Dark
    val DarkBackground = Color(0xFF0B1020)
    val DarkSurface = Color(0xFF111A2B)
    val DarkSurfaceContainer = Color(0xFF172338)
    val DarkSurfaceElevated = Color(0xFF1D2B43)
    val DarkSurfaceHighest = Color(0xFF263752)
    val DarkPrimary = Color(0xFF8AA8FF)
    val DarkPrimaryPressed = Color(0xFF7391EE)
    val DarkPrimaryContainer = Color(0xFF263B69)
    val DarkOnPrimaryContainer = Color(0xFFDCE5FF)
    val DarkSecondary = Color(0xFF70C7E8)
    val DarkSecondaryContainer = Color(0xFF173D52)
    val DarkOnSecondaryContainer = Color(0xFFD2F1FF)
    val DarkTertiary = Color(0xFFC0A7F5)
    val DarkTertiaryContainer = Color(0xFF3A2B59)
    val DarkOnTertiaryContainer = Color(0xFFEBDDFF)
    val DarkOnBackground = Color(0xFFE9EEF9)
    val DarkOnSurface = Color(0xFFE4EAF6)
    val DarkOnSurfaceSecondary = Color(0xFFB2BED2)
    val DarkOutline = Color(0xFF43516A)
    val DarkOutlineVariant = Color(0xFF2D3A50)
    val DarkSuccess = Color(0xFF65C99A)
    val DarkSuccessContainer = Color(0xFF12382B)
    val DarkWarning = Color(0xFFF2C477)
    val DarkWarningContainer = Color(0xFF3A2B14)
    val DarkError = Color(0xFFFF8A93)
    val DarkErrorContainer = Color(0xFF3C1A20)
    val DarkFavorite = Color(0xFFE58AA4)
    val DarkFavoriteContainer = Color(0xFF3B1F2B)
}

internal val LightScheme: ColorScheme = lightColorScheme(
    primary = VaultPalette.LightPrimary,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = VaultPalette.LightPrimaryContainer,
    onPrimaryContainer = VaultPalette.LightOnPrimaryContainer,
    inversePrimary = VaultPalette.DarkPrimary,
    secondary = VaultPalette.LightSecondary,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = VaultPalette.LightSecondaryContainer,
    onSecondaryContainer = VaultPalette.LightOnSecondaryContainer,
    tertiary = VaultPalette.LightTertiary,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = VaultPalette.LightTertiaryContainer,
    onTertiaryContainer = VaultPalette.LightOnTertiaryContainer,
    background = VaultPalette.LightBackground,
    onBackground = VaultPalette.LightOnBackground,
    surface = VaultPalette.LightSurface,
    onSurface = VaultPalette.LightOnSurface,
    surfaceVariant = VaultPalette.LightSurfaceContainer,
    onSurfaceVariant = VaultPalette.LightOnSurfaceSecondary,
    surfaceTint = Color.Transparent,
    inverseSurface = VaultPalette.DarkSurface,
    inverseOnSurface = VaultPalette.DarkOnSurface,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F9FD),
    surfaceContainer = VaultPalette.LightSurfaceContainer,
    surfaceContainerHigh = Color(0xFFE4EBF7),
    surfaceContainerHighest = VaultPalette.LightSurfaceHighest,
    outline = VaultPalette.LightOutline,
    outlineVariant = VaultPalette.LightOutlineVariant,
    error = VaultPalette.LightError,
    onError = Color(0xFFFFFFFF),
    errorContainer = VaultPalette.LightErrorContainer,
    onErrorContainer = VaultPalette.LightError,
    scrim = Color(0xFF000000),
)

internal val DarkScheme: ColorScheme = darkColorScheme(
    primary = VaultPalette.DarkPrimary,
    onPrimary = Color(0xFF101A35),
    primaryContainer = VaultPalette.DarkPrimaryContainer,
    onPrimaryContainer = VaultPalette.DarkOnPrimaryContainer,
    inversePrimary = VaultPalette.LightPrimary,
    secondary = VaultPalette.DarkSecondary,
    onSecondary = Color(0xFF08202D),
    secondaryContainer = VaultPalette.DarkSecondaryContainer,
    onSecondaryContainer = VaultPalette.DarkOnSecondaryContainer,
    tertiary = VaultPalette.DarkTertiary,
    onTertiary = Color(0xFF24163F),
    tertiaryContainer = VaultPalette.DarkTertiaryContainer,
    onTertiaryContainer = VaultPalette.DarkOnTertiaryContainer,
    background = VaultPalette.DarkBackground,
    onBackground = VaultPalette.DarkOnBackground,
    surface = VaultPalette.DarkSurface,
    onSurface = VaultPalette.DarkOnSurface,
    surfaceVariant = VaultPalette.DarkSurfaceContainer,
    onSurfaceVariant = VaultPalette.DarkOnSurfaceSecondary,
    surfaceTint = Color.Transparent,
    inverseSurface = VaultPalette.LightSurface,
    inverseOnSurface = VaultPalette.LightOnSurface,
    surfaceContainerLowest = Color(0xFF080C19),
    surfaceContainerLow = Color(0xFF0E1625),
    surfaceContainer = VaultPalette.DarkSurfaceContainer,
    surfaceContainerHigh = VaultPalette.DarkSurfaceElevated,
    surfaceContainerHighest = VaultPalette.DarkSurfaceHighest,
    outline = VaultPalette.DarkOutline,
    outlineVariant = VaultPalette.DarkOutlineVariant,
    error = VaultPalette.DarkError,
    onError = Color(0xFF3B0A10),
    errorContainer = VaultPalette.DarkErrorContainer,
    onErrorContainer = VaultPalette.DarkError,
    scrim = Color(0xFF000000),
)

@Immutable
data class VaultXColors(
    val isDark: Boolean,
    val surfaceElevated: Color,
    val primaryPressed: Color,
    val onSurfaceSecondary: Color,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val errorContainer: Color,
    val favorite: Color,
    val favoriteContainer: Color,
)

internal val LightExtras = VaultXColors(
    isDark = false,
    surfaceElevated = VaultPalette.LightSurfaceElevated,
    primaryPressed = VaultPalette.LightPrimaryPressed,
    onSurfaceSecondary = VaultPalette.LightOnSurfaceSecondary,
    success = VaultPalette.LightSuccess,
    successContainer = VaultPalette.LightSuccessContainer,
    warning = VaultPalette.LightWarning,
    warningContainer = VaultPalette.LightWarningContainer,
    errorContainer = VaultPalette.LightErrorContainer,
    favorite = VaultPalette.LightFavorite,
    favoriteContainer = VaultPalette.LightFavoriteContainer,
)

internal val DarkExtras = VaultXColors(
    isDark = true,
    surfaceElevated = VaultPalette.DarkSurfaceElevated,
    primaryPressed = VaultPalette.DarkPrimaryPressed,
    onSurfaceSecondary = VaultPalette.DarkOnSurfaceSecondary,
    success = VaultPalette.DarkSuccess,
    successContainer = VaultPalette.DarkSuccessContainer,
    warning = VaultPalette.DarkWarning,
    warningContainer = VaultPalette.DarkWarningContainer,
    errorContainer = VaultPalette.DarkErrorContainer,
    favorite = VaultPalette.DarkFavorite,
    favoriteContainer = VaultPalette.DarkFavoriteContainer,
)
