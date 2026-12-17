package com.vaultx.app.core.design

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Digital Safe palette (redesign spec section 3). Single source of truth: screens must read colors
 * from MaterialTheme.colorScheme / MaterialTheme.vaultx only - never hardcode a color in a screen.
 *
 * EVERY Material 3 slot is set explicitly (including secondary/tertiary/surfaceContainer*), so that no
 * default baseline-purple tint can leak into selected states, nav indicators, chips or dialogs.
 * Contrast of every text/background pair is asserted in ContrastAndUrlTest.
 */
internal val LightScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF087F6B), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9F2EB), onPrimaryContainer = Color(0xFF17252C),
    // Secondary/tertiary intentionally share the teal family: selected states belong to the brand.
    secondary = Color(0xFF087F6B), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD9F2EB), onSecondaryContainer = Color(0xFF17252C),
    tertiary = Color(0xFF087F6B), onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD9F2EB), onTertiaryContainer = Color(0xFF17252C),
    background = Color(0xFFF4F7F8), onBackground = Color(0xFF17252C),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF1B2A31),
    surfaceVariant = Color(0xFFE9F0F2), onSurfaceVariant = Color(0xFF586A73),
    surfaceTint = Color(0xFF087F6B),
    surfaceBright = Color(0xFFFFFFFF), surfaceDim = Color(0xFFE9F0F2),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF), surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFE9F0F2),
    outline = Color(0xFFCBD7DC), outlineVariant = Color(0xFFCBD7DC),
    inverseSurface = Color(0xFF1B2A31), inverseOnSurface = Color(0xFFEAF1F3), inversePrimary = Color(0xFF20B99A),
    error = Color(0xFFB42332), onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFADDE0), onErrorContainer = Color(0xFF17252C),
    scrim = Color(0xFF000000),
)

internal val DarkScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFF20B99A), onPrimary = Color(0xFF06231F),
    primaryContainer = Color(0xFF123D37), onPrimaryContainer = Color(0xFFEAF1F3),
    secondary = Color(0xFF20B99A), onSecondary = Color(0xFF06231F),
    secondaryContainer = Color(0xFF123D37), onSecondaryContainer = Color(0xFFEAF1F3),
    tertiary = Color(0xFF20B99A), onTertiary = Color(0xFF06231F),
    tertiaryContainer = Color(0xFF123D37), onTertiaryContainer = Color(0xFFEAF1F3),
    background = Color(0xFF0B1218), onBackground = Color(0xFFEAF1F3),
    surface = Color(0xFF121F29), onSurface = Color(0xFFE4ECEF),
    surfaceVariant = Color(0xFF172630), onSurfaceVariant = Color(0xFFA8B7BF),
    surfaceTint = Color(0xFF20B99A),
    surfaceBright = Color(0xFF1B2B36), surfaceDim = Color(0xFF0B1218),
    surfaceContainerLowest = Color(0xFF0B1218), surfaceContainerLow = Color(0xFF121F29),
    surfaceContainer = Color(0xFF121F29), surfaceContainerHigh = Color(0xFF1B2B36),
    surfaceContainerHighest = Color(0xFF1B2B36),
    outline = Color(0xFF344751), outlineVariant = Color(0xFF344751),
    inverseSurface = Color(0xFFE4ECEF), inverseOnSurface = Color(0xFF121F29), inversePrimary = Color(0xFF087F6B),
    error = Color(0xFFE36D76), onError = Color(0xFF0B1218),
    errorContainer = Color(0xFF4A1F25), onErrorContainer = Color(0xFFEAF1F3),
    scrim = Color(0xFF000000),
)

/** Semantic colors Material 3 has no slot for. New fields are appended so existing call sites keep working. */
@Immutable
data class VaultXColors(
    val success: Color,
    val warning: Color,
    val favorite: Color,
    val primaryPressed: Color = Color.Unspecified,
    val surfaceElevated: Color = Color.Unspecified,
    val onSurfaceSecondary: Color = Color.Unspecified,
)

internal val LightExtras = VaultXColors(
    success = Color(0xFF18794E), warning = Color(0xFF98600D), favorite = Color(0xFFB54768),
    primaryPressed = Color(0xFF066B5A), surfaceElevated = Color(0xFFFFFFFF), onSurfaceSecondary = Color(0xFF586A73),
)
internal val DarkExtras = VaultXColors(
    success = Color(0xFF45B987), warning = Color(0xFFE5A84B), favorite = Color(0xFFE58AA4),
    primaryPressed = Color(0xFF15977E), surfaceElevated = Color(0xFF1B2B36), onSurfaceSecondary = Color(0xFFA8B7BF),
)
