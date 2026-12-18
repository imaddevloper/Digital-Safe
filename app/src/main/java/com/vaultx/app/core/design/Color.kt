package com.vaultx.app.core.design

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Centralized Digital Safe semantic color system.
 * All Material 3 surface/container slots are explicitly mapped so M3 never falls back to baseline purple.
 */
object VaultPalette {
    // Light
    val LightBackground = Color(0xFFF4F7F8)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceElevated = Color(0xFFFFFFFF)
    val LightSurfaceVariant = Color(0xFFE9F0F2)
    val LightPrimary = Color(0xFF087F6B)
    val LightPrimaryPressed = Color(0xFF066B5A)
    val LightPrimaryContainer = Color(0xFFD9F2EB)
    val LightOnBackground = Color(0xFF17252C)
    val LightOnSurface = Color(0xFF1B2A31)
    val LightOnSurfaceSecondary = Color(0xFF586A73)
    val LightOutline = Color(0xFFCBD7DC)
    val LightSuccess = Color(0xFF18794E)
    val LightSuccessContainer = Color(0xFFDDF3E7)
    val LightWarning = Color(0xFF98600D)
    val LightWarningContainer = Color(0xFFFAEDD6)
    val LightError = Color(0xFFB42332)
    val LightErrorContainer = Color(0xFFFBE4E6)
    val LightFavorite = Color(0xFFB54768)
    val LightFavoriteContainer = Color(0xFFFAE6EC)

    // Dark
    val DarkBackground = Color(0xFF0B1218)
    val DarkSurface = Color(0xFF121F29)
    val DarkSurfaceElevated = Color(0xFF1B2B36)
    val DarkSurfaceVariant = Color(0xFF172630)
    val DarkPrimary = Color(0xFF20B99A)
    val DarkPrimaryPressed = Color(0xFF15977E)
    val DarkPrimaryContainer = Color(0xFF123D37)
    val DarkOnBackground = Color(0xFFEAF1F3)
    val DarkOnSurface = Color(0xFFE4ECEF)
    val DarkOnSurfaceSecondary = Color(0xFFA8B7BF)
    val DarkOutline = Color(0xFF344751)
    val DarkSuccess = Color(0xFF45B987)
    val DarkSuccessContainer = Color(0xFF12382B)
    val DarkWarning = Color(0xFFE5A84B)
    val DarkWarningContainer = Color(0xFF3A2B14)
    val DarkError = Color(0xFFE36D76)
    val DarkErrorContainer = Color(0xFF3C1A20)
    val DarkFavorite = Color(0xFFE58AA4)
    val DarkFavoriteContainer = Color(0xFF3B1F2B)
}

internal val LightScheme: ColorScheme = lightColorScheme(
    primary = VaultPalette.LightPrimary,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = VaultPalette.LightPrimaryContainer,
    onPrimaryContainer = VaultPalette.LightOnBackground,
    secondary = Color(0xFF2D5D73),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = VaultPalette.LightPrimaryContainer,
    onSecondaryContainer = VaultPalette.LightPrimary,
    tertiary = Color(0xFF3C6E71),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE1EFEF),
    onTertiaryContainer = VaultPalette.LightOnBackground,
    background = VaultPalette.LightBackground,
    onBackground = VaultPalette.LightOnBackground,
    surface = VaultPalette.LightSurface,
    onSurface = VaultPalette.LightOnSurface,
    surfaceVariant = VaultPalette.LightSurfaceVariant,
    onSurfaceVariant = VaultPalette.LightOnSurfaceSecondary,
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF9FBFC),
    surfaceContainer = VaultPalette.LightSurface,
    surfaceContainerHigh = VaultPalette.LightSurfaceVariant,
    surfaceContainerHighest = Color(0xFFDFE8EB),
    outline = VaultPalette.LightOutline,
    outlineVariant = Color(0xFFE0E8EC),
    error = VaultPalette.LightError,
    onError = Color(0xFFFFFFFF),
    errorContainer = VaultPalette.LightErrorContainer,
    onErrorContainer = VaultPalette.LightError,
)

internal val DarkScheme: ColorScheme = darkColorScheme(
    primary = VaultPalette.DarkPrimary,
    onPrimary = Color(0xFF06231F),
    primaryContainer = VaultPalette.DarkPrimaryContainer,
    onPrimaryContainer = VaultPalette.DarkOnBackground,
    secondary = Color(0xFF7EB4CC),
    onSecondary = Color(0xFF06231F),
    secondaryContainer = VaultPalette.DarkPrimaryContainer,
    onSecondaryContainer = VaultPalette.DarkPrimary,
    tertiary = Color(0xFF7EC5BE),
    onTertiary = Color(0xFF06231F),
    tertiaryContainer = Color(0xFF143538),
    onTertiaryContainer = VaultPalette.DarkOnBackground,
    background = VaultPalette.DarkBackground,
    onBackground = VaultPalette.DarkOnBackground,
    surface = VaultPalette.DarkSurface,
    onSurface = VaultPalette.DarkOnSurface,
    surfaceVariant = VaultPalette.DarkSurfaceVariant,
    onSurfaceVariant = VaultPalette.DarkOnSurfaceSecondary,
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = Color(0xFF080E13),
    surfaceContainerLow = Color(0xFF0F1A22),
    surfaceContainer = VaultPalette.DarkSurface,
    surfaceContainerHigh = VaultPalette.DarkSurfaceVariant,
    surfaceContainerHighest = VaultPalette.DarkSurfaceElevated,
    outline = VaultPalette.DarkOutline,
    outlineVariant = Color(0xFF253741),
    error = VaultPalette.DarkError,
    onError = Color(0xFF06231F),
    errorContainer = VaultPalette.DarkErrorContainer,
    onErrorContainer = VaultPalette.DarkError,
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
