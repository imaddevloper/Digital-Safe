package com.vaultx.app.core.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalVaultXColors = staticCompositionLocalOf { LightExtras }

val MaterialTheme.vaultx: VaultXColors
    @Composable @ReadOnlyComposable get() = LocalVaultXColors.current

/** Dynamic color is intentionally off: brand consistency and verified contrast (spec 42.1). */
@Composable
fun VaultXTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalVaultXColors provides if (darkTheme) DarkExtras else LightExtras) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            typography = VaultXTypography,
            shapes = VaultXShapes,
            content = content,
        )
    }
}
