package com.vaultx.app.app

import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.vaultx.app.core.design.LocalThemeTransitionController
import com.vaultx.app.core.design.ThemeRevealOverlay
import com.vaultx.app.core.design.VaultXTheme
import com.vaultx.app.core.design.rememberThemeTransitionController
import com.vaultx.app.core.localization.LanguageManager
import com.vaultx.app.core.storage.AppSettings
import com.vaultx.app.core.storage.ThemeMode
import com.vaultx.app.feature.startup.StartupState
import com.vaultx.app.feature.startup.StartupViewModel
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private val startupViewModel: StartupViewModel by viewModels {
        viewModelFactory { initializer { StartupViewModel((application as VaultXApplication).vaultSetupRepository) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { startupViewModel.state.value is StartupState.Loading }
        super.onCreate(savedInstanceState)
        LanguageManager.syncFromConfiguration(resources.configuration)
        val app = application as VaultXApplication
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        setContent {
            val settings by app.preferences.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
            val scope = rememberCoroutineScope()

            LaunchedEffect(settings.flagSecureEnabled) {
                if (settings.flagSecureEnabled) {
                    window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            val darkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            LaunchedEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                )
            }

            VaultXTheme(darkTheme = darkTheme) {
                val (graphicsLayer, themeController) = rememberThemeTransitionController { targetMode ->
                    scope.launch { app.preferences.setThemeMode(targetMode) }
                }
                CompositionLocalProvider(LocalThemeTransitionController provides themeController) {
                    ThemeRevealOverlay(
                        graphicsLayer = graphicsLayer,
                        controller = themeController,
                    ) {
                        VaultXApp(startupViewModel)
                    }
                }
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        LanguageManager.syncFromConfiguration(newConfig)
    }

    override fun onStart() {
        super.onStart()
        val app = application as VaultXApplication
        app.autoLockController.onAppForegrounded(app.latestSettings.autoLockTimeout)
    }

    override fun onStop() {
        super.onStop()
        val app = application as VaultXApplication
        if (app.skipNextAutoLock) {
            app.skipNextAutoLock = false
        } else if (!isChangingConfigurations) {
            app.autoLockController.onAppBackgrounded(app.latestSettings.autoLockTimeout)
        }
    }
}
