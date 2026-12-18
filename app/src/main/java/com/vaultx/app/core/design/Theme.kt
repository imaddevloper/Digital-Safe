package com.vaultx.app.core.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.vaultx.app.core.localization.LanguageManager

private val LocalVaultXColors = staticCompositionLocalOf { LightExtras }

val MaterialTheme.vaultx: VaultXColors
    @Composable @ReadOnlyComposable get() = LocalVaultXColors.current

/**
 * Digital Safe Theme.
 * Dynamic color is intentionally disabled to preserve brand identity and verified contrast.
 * Explicitly provides LocalLayoutDirection from active locale so Arabic RTL and English LTR
 * update reliably and immediately across every screen.
 */
@Composable
fun VaultXTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    layoutDirection: LayoutDirection? = null,
    content: @Composable () -> Unit,
) {
    val config = LocalConfiguration.current
    val activeTag by LanguageManager.languageTag.collectAsState()
    val resolvedDirection = layoutDirection ?: run {
        val isArabic = activeTag.startsWith("ar", ignoreCase = true) ||
            config.locales.takeIf { !it.isEmpty }?.get(0)?.language == "ar"
        if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    }
    val reducedMotion = rememberReducedMotion()

    CompositionLocalProvider(
        LocalVaultXColors provides if (darkTheme) DarkExtras else LightExtras,
        LocalReducedMotion provides reducedMotion,
        LocalLayoutDirection provides resolvedDirection,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            typography = VaultXTypography,
            shapes = VaultXShapes,
            content = content,
        )
    }
}
