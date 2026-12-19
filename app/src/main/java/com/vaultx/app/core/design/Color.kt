package com.vaultx.app.core.design

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Quiet Digital Safe palette: deep navy actions, cool neutral surfaces and restrained blue accents.
 * Semantic success/warning/error/favorite colors stay distinct. Light and dark modes remain supported.
 * Screens consume MaterialTheme.colorScheme / MaterialTheme.vaultx rather than raw color values.
 */
object VaultPalette {
    // Light
    val LightBackground = Color(0xFFF5F7FA)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceContainer = Color(0xFFEDF1F6)
    val LightSurfaceElevated = Color(0xFFFFFFFF)
    val LightSurfaceHighest = Color(0xFFE3EAF2)
    val LightPrimary = Color(0xFF23446C)
    val LightPrimaryPressed = Color(0xFF193553)
    val LightPrimaryContainer = Color(0xFFE4EDF8)
    val LightOnPrimaryContainer = Color(0xFF183452)
    val LightSecondary = Color(0xFF376578)
    val LightSecondaryContainer = Color(0xFFE5EFF3)
    val LightOnSecondaryContainer = Color(0xFF244551)
    val LightTertiary = Color(0xFF526681)
    val LightTertiaryContainer = Color(0xFFE9EDF4)
    val LightOnTertiaryContainer = Color(0xFF2C3E56)
    val LightOnBackground = Color(0xFF182638)
    val LightOnSurface = Color(0xFF1E2D40)
    val LightOnSurfaceSecondary = Color(0xFF526176)
    val LightOutline = Color(0xFF93A2B6)
    val LightOutlineVariant = Color(0xFFD9E1EB)
    val LightSuccess = Color(0xFF237A52)
    val LightSuccessContainer = Color(0xFFDDF3E7)
    val LightWarning = Color(0xFF8A5A0A)
    val LightWarningContainer = Color(0xFFFAEDD6)
    val LightError = Color(0xFFB32635)
    val LightErrorContainer = Color(0xFFFBE4E6)
    val LightFavorite = Color(0xFFB54768)
    val LightFavoriteContainer = Color(0xFFFAE6EC)

    // Dark
    val DarkBackground = Color(0xFF0F1724)
    val DarkSurface = Color(0xFF162132)
    val DarkSurfaceContainer = Color(0xFF1C293C)
    val DarkSurfaceElevated = Color(0xFF233248)
    val DarkSurfaceHighest = Color(0xFF2B3D54)
    val DarkPrimary = Color(0xFFA9C7EA)
    val DarkPrimaryPressed = Color(0xFF96B5D9)
    val DarkPrimaryContainer = Color(0xFF263E5C)
    val DarkOnPrimaryContainer = Color(0xFFE4EDF8)
    val DarkSecondary = Color(0xFF9FC8D5)
    val DarkSecondaryContainer = Color(0xFF253E4B)
    val DarkOnSecondaryContainer = Color(0xFFDFEFF4)
    val DarkTertiary = Color(0xFFB9C9DF)
    val DarkTertiaryContainer = Color(0xFF303F55)
    val DarkOnTertiaryContainer = Color(0xFFE9EDF4)
    val DarkOnBackground = Color(0xFFEDF2F8)
    val DarkOnSurface = Color(0xFFE6EDF6)
    val DarkOnSurfaceSecondary = Color(0xFFB8C5D6)
    val DarkOutline = Color(0xFF60738C)
    val DarkOutlineVariant = Color(0xFF34475F)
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
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = VaultPalette.LightSurfaceContainer,
    surfaceContainerHigh = Color(0xFFE8EEF5),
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
    onPrimary = Color(0xFF15283D),
    primaryContainer = VaultPalette.DarkPrimaryContainer,
    onPrimaryContainer = VaultPalette.DarkOnPrimaryContainer,
    inversePrimary = VaultPalette.LightPrimary,
    secondary = VaultPalette.DarkSecondary,
    onSecondary = Color(0xFF172D36),
    secondaryContainer = VaultPalette.DarkSecondaryContainer,
    onSecondaryContainer = VaultPalette.DarkOnSecondaryContainer,
    tertiary = VaultPalette.DarkTertiary,
    onTertiary = Color(0xFF22334B),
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
    surfaceContainerLowest = Color(0xFF0B121D),
    surfaceContainerLow = Color(0xFF121C2B),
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
