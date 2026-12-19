package com.vaultx.app.core.design

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.vaultx.app.core.localization.LanguageManager

private val LocalVaultXColors = staticCompositionLocalOf { LightExtras }

val MaterialTheme.vaultx: VaultXColors
    @Composable @ReadOnlyComposable get() = LocalVaultXColors.current

/**
 * Layout direction follows the app language: Arabic mirrors the whole screen structure (navigation, back
 * arrows, switches, cards) so Arabic reads as a native right-to-left app; English stays left-to-right.
 * Technical fields (URLs, emails, passwords) force LTR internally, and the brand mark never mirrors.
 */
fun layoutDirectionFor(languageTag: String): LayoutDirection =
    if (languageTag.lowercase().startsWith("ar")) LayoutDirection.Rtl else LayoutDirection.Ltr

/**
 * Digital Safe Theme.
 * The teal-on-navy brand palette (taken from the logo) is the default. Material You dynamic color is an
 * explicit opt-in ([dynamicColor], Android 12+ only, off by default) so wallpaper colors never replace the
 * brand unexpectedly. Previews may pass an explicit [layoutDirection].
 */
@Composable
fun VaultXTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    layoutDirection: LayoutDirection? = null,
    content: @Composable () -> Unit,
) {
    val languageTag by LanguageManager.languageTag.collectAsState()
    val resolvedDirection = layoutDirection ?: layoutDirectionFor(languageTag)
    val context = LocalContext.current
    val reducedMotion = rememberReducedMotion()
    val useDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colorScheme = when {
        useDynamic && darkTheme -> dynamicDarkColorScheme(context)
        useDynamic -> dynamicLightColorScheme(context)
        darkTheme -> DarkScheme
        else -> LightScheme
    }

    CompositionLocalProvider(
        LocalVaultXColors provides if (darkTheme) DarkExtras else LightExtras,
        LocalReducedMotion provides reducedMotion,
        LocalLayoutDirection provides resolvedDirection,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VaultXTypography,
            shapes = VaultXShapes,
            content = content,
        )
    }
}
