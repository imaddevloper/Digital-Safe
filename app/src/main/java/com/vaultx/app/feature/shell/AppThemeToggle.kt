package com.vaultx.app.feature.shell

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import com.vaultx.app.app.VaultXApplication
import com.vaultx.app.core.design.LocalThemeTransitionController
import com.vaultx.app.core.design.ThemeToggleIconButton
import com.vaultx.app.core.design.vaultx
import com.vaultx.app.core.storage.ThemeMode
import kotlinx.coroutines.launch

/** Returns the action that flips Light <-> Dark (with the circular reveal from [Offset] when available). */
@Composable
fun rememberThemeToggleAction(): (Offset?) -> Unit {
    val app = LocalContext.current.applicationContext as VaultXApplication
    val controller = LocalThemeTransitionController.current
    val scope = rememberCoroutineScope()
    val isDark = MaterialTheme.vaultx.isDark
    return remember(isDark, controller) {
        { center: Offset? ->
            val target = if (isDark) ThemeMode.LIGHT else ThemeMode.DARK
            if (controller != null) {
                controller.switchTheme(target, center)
            } else {
                scope.launch { app.preferences.setThemeMode(target) }
            }
        }
    }
}

/** One button, one job: flip the app between Light and Dark. */
@Composable
fun AppThemeToggle(modifier: Modifier = Modifier) {
    ThemeToggleIconButton(
        isDark = MaterialTheme.vaultx.isDark,
        onToggle = rememberThemeToggleAction(),
        modifier = modifier,
    )
}
