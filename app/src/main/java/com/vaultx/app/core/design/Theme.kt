package com.vaultx.app.core.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val LocalVaultXColors = staticCompositionLocalOf { LightExtras }

val MaterialTheme.vaultx: VaultXColors
    @Composable @ReadOnlyComposable get() = LocalVaultXColors.current

/**
 * Digital Safe theme. App geometry is intentionally LTR in every locale so language changes
 * translate content without moving navigation, cards, icons, or controls. Compose Text keeps its
 * content-aware direction by default, allowing Arabic shaping while technical fields can opt into LTR.
 */
@Composable
fun VaultXTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    layoutDirection: LayoutDirection? = null,
    content: @Composable () -> Unit,
) {
    val stableLayoutDirection = layoutDirection ?: LayoutDirection.Ltr
    val reducedMotion = rememberReducedMotion()

    CompositionLocalProvider(
        LocalVaultXColors provides if (darkTheme) DarkExtras else LightExtras,
        LocalReducedMotion provides reducedMotion,
        LocalLayoutDirection provides stableLayoutDirection,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            typography = VaultXTypography,
            shapes = VaultXShapes,
            content = content,
        )
    }
}
