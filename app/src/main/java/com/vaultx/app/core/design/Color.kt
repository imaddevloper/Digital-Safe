package com.vaultx.app.core.design

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Palette from spec chapters 20-21. Contrast must be verified in Milestone 1/10 tests. */
internal val LightScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF087F73), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD8F2EC), onPrimaryContainer = Color(0xFF17232B),
    secondary = Color(0xFF356C8A), onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFF6F8FA), onBackground = Color(0xFF17232B),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF17232B),
    surfaceVariant = Color(0xFFEEF2F5), onSurfaceVariant = Color(0xFF52616B),
    outline = Color(0xFFD5DEE4), outlineVariant = Color(0xFFD5DEE4),
    error = Color(0xFFB42332), onError = Color(0xFFFFFFFF),
)

internal val DarkScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFF55C6B2), onPrimary = Color(0xFF06231F),
    primaryContainer = Color(0xFF16483F), onPrimaryContainer = Color(0xFFE7F0F2),
    secondary = Color(0xFF83B9D4), onSecondary = Color(0xFF06231F),
    background = Color(0xFF0E171B), onBackground = Color(0xFFE7F0F2),
    surface = Color(0xFF152329), onSurface = Color(0xFFE7F0F2),
    surfaceVariant = Color(0xFF1D2D34), onSurfaceVariant = Color(0xFFB3C3C9),
    outline = Color(0xFF34474F), outlineVariant = Color(0xFF34474F),
    error = Color(0xFFFF7B83), onError = Color(0xFF06231F),
)

/** Semantic colors Material 3 has no slot for. */
@Immutable
data class VaultXColors(val success: Color, val warning: Color, val favorite: Color)

internal val LightExtras = VaultXColors(Color(0xFF18794E), Color(0xFFA96513), Color(0xFFB54768))
internal val DarkExtras = VaultXColors(Color(0xFF65C994), Color(0xFFF0B35C), Color(0xFFE58AA4))
