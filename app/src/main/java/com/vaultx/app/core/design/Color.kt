package com.vaultx.app.core.design

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Digital Safe brand palette taken from the logo: electric teal (primary) on deep navy, with steel-blue accents.
 * Semantic success/warning/error/favorite colors stay distinct. Light and dark modes remain supported.
 * Screens consume MaterialTheme.colorScheme / MaterialTheme.vaultx rather than raw color values.
 */
object VaultPalette {
    // Light
    val LightBackground = Color(0xFFF3F8F9)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceContainer = Color(0xFFEAF1F3)
    val LightSurfaceElevated = Color(0xFFFFFFFF)
    val LightSurfaceHighest = Color(0xFFDDE8EC)
    val LightPrimary = Color(0xFF00756A)
    val LightPrimaryPressed = Color(0xFF005A52)
    val LightPrimaryContainer = Color(0xFFD3F4EF)
    val LightOnPrimaryContainer = Color(0xFF003D36)
    val LightSecondary = Color(0xFF1F4A73)
    val LightSecondaryContainer = Color(0xFFDFEAF6)
    val LightOnSecondaryContainer = Color(0xFF14304C)
    val LightTertiary = Color(0xFF3A5A8C)
    val LightTertiaryContainer = Color(0xFFE3EAF6)
    val LightOnTertiaryContainer = Color(0xFF223858)
    val LightOnBackground = Color(0xFF0B1F2A)
    val LightOnSurface = Color(0xFF10242F)
    val LightOnSurfaceSecondary = Color(0xFF4A6068)
    val LightOutline = Color(0xFF8296A0)
    val LightOutlineVariant = Color(0xFFD5E2E7)
    val LightSuccess = Color(0xFF1E7A4F)
    val LightSuccessContainer = Color(0xFFDAF3E6)
    val LightWarning = Color(0xFF8A5A0A)
    val LightWarningContainer = Color(0xFFFAEDD6)
    val LightError = Color(0xFFB32635)
    val LightErrorContainer = Color(0xFFFBE4E6)
    val LightFavorite = Color(0xFFB54768)
    val LightFavoriteContainer = Color(0xFFFAE6EC)

    // Dark
    val DarkBackground = Color(0xFF08121F)
    val DarkSurface = Color(0xFF0F1C2E)
    val DarkSurfaceContainer = Color(0xFF152740)
    val DarkSurfaceElevated = Color(0xFF1B3250)
    val DarkSurfaceHighest = Color(0xFF23405F)
    val DarkPrimary = Color(0xFF2FD6C6)
    val DarkPrimaryPressed = Color(0xFF24B9AB)
    val DarkPrimaryContainer = Color(0xFF0E4B47)
    val DarkOnPrimaryContainer = Color(0xFFC5F6F0)
    val DarkSecondary = Color(0xFF8DB6EA)
    val DarkSecondaryContainer = Color(0xFF1E3A5C)
    val DarkOnSecondaryContainer = Color(0xFFDCE9FA)
    val DarkTertiary = Color(0xFF9DB6DF)
    val DarkTertiaryContainer = Color(0xFF2A3F60)
    val DarkOnTertiaryContainer = Color(0xFFE4ECF8)
    val DarkOnBackground = Color(0xFFEAF3F6)
    val DarkOnSurface = Color(0xFFE3EEF2)
    val DarkOnSurfaceSecondary = Color(0xFFAFC3CC)
    val DarkOutline = Color(0xFF5B7690)
    val DarkOutlineVariant = Color(0xFF2B4560)
    val DarkSuccess = Color(0xFF5FD39B)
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
    surfaceContainerLow = Color(0xFFF8FBFC),
    surfaceContainer = VaultPalette.LightSurfaceContainer,
    surfaceContainerHigh = Color(0xFFE4EDF0),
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
    onPrimary = Color(0xFF00201D),
    primaryContainer = VaultPalette.DarkPrimaryContainer,
    onPrimaryContainer = VaultPalette.DarkOnPrimaryContainer,
    inversePrimary = VaultPalette.LightPrimary,
    secondary = VaultPalette.DarkSecondary,
    onSecondary = Color(0xFF0D2540),
    secondaryContainer = VaultPalette.DarkSecondaryContainer,
    onSecondaryContainer = VaultPalette.DarkOnSecondaryContainer,
    tertiary = VaultPalette.DarkTertiary,
    onTertiary = Color(0xFF1A2E4D),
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
    surfaceContainerLowest = Color(0xFF060E18),
    surfaceContainerLow = Color(0xFF0B1726),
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
