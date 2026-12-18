package com.vaultx.app.app

import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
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
import androidx.compose.runtime.withFrameNanos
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

    @Volatile private var firstFrameDrawn = false
    private val createdAtUptime = SystemClock.uptimeMillis()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Hold the OS splash until the in-app splash has drawn its first frame (it shows the identical
        // badge), so there is no blank gap between the two. Hard cap so a failure can never hang startup.
        installSplashScreen().setKeepOnScreenCondition {
            !firstFrameDrawn && SystemClock.uptimeMillis() - createdAtUptime < MAX_OS_SPLASH_HOLD_MILLIS
        }
        super.onCreate(savedInstanceState)
        LanguageManager.syncFromConfiguration(resources.configuration)
        val app = application as VaultXApplication
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        setContent {
            val settings by app.preferences.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
            val scope = rememberCoroutineScope()

            LaunchedEffect(Unit) {
                withFrameNanos { }
                firstFrameDrawn = true
            }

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

            val presentationDone by startupViewModel.presentationComplete.collectAsStateWithLifecycle()
            // The branded splash is always dark, so system-bar icons must be light while it is showing.
            val barsDark = darkTheme || !presentationDone

            LaunchedEffect(barsDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (barsDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (barsDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                )
            }

            VaultXTheme(darkTheme = darkTheme, dynamicColor = settings.dynamicColorEnabled) {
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

    private companion object {
        const val MAX_OS_SPLASH_HOLD_MILLIS = 1_500L
    }
}
