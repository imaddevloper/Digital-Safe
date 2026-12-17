package com.vaultx.app.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.vaultx.app.core.design.VaultXTheme
import com.vaultx.app.core.storage.AppSettings
import com.vaultx.app.core.storage.ThemeMode
import com.vaultx.app.feature.startup.StartupState
import com.vaultx.app.feature.startup.StartupViewModel

class MainActivity : AppCompatActivity() {

    private val startupViewModel: StartupViewModel by viewModels {
        viewModelFactory { initializer { StartupViewModel((application as VaultXApplication).vaultSetupRepository) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { startupViewModel.state.value is StartupState.Loading }
        super.onCreate(savedInstanceState)
        val app = application as VaultXApplication
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        setContent {
            val settings by app.preferences.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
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
            VaultXTheme(darkTheme = darkTheme) {
                VaultXApp(startupViewModel)
            }
        }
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
