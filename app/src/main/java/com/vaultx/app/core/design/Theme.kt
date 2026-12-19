package com.vaultx.app.core.design

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val LocalVaultXColors = staticCompositionLocalOf { LightExtras }

val MaterialTheme.vaultx: VaultXColors
    @Composable @ReadOnlyComposable get() = LocalVaultXColors.current

/**
 * The approved Digital Safe layout is left-to-right. Language changes (Arabic/English) must change
 * strings and text direction only, never the position of navigation, back buttons, switches, or cards.
 * Text direction is resolved per paragraph from content (see [VaultXTypography]), so Arabic text reads
 * right-to-left inside its own text area while the screen structure stays identical in both languages.
 */
val AppLayoutDirection: LayoutDirection = LayoutDirection.Ltr

/**
 * Digital Safe Theme.
 * The quiet navy palette is the default. Material You dynamic color is an explicit opt-in ([dynamicColor],
 * Android 12+ only, off by default) so wallpaper colors never replace the brand unexpectedly.
 * Layout direction is deliberately fixed (see [AppLayoutDirection]); previews may override it.
 */
@Composable
fun VaultXTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    layoutDirection: LayoutDirection = AppLayoutDirection,
    content: @Composable () -> Unit,
) {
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
        LocalLayoutDirection provides layoutDirection,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VaultXTypography,
            shapes = VaultXShapes,
            content = content,
        )
    }
}
