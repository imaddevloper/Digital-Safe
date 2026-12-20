package com.vaultx.app.autofill

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.view.autofill.AutofillId
import android.view.autofill.AutofillManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.activity.viewModels
import com.vaultx.app.app.VaultXApplication
import com.vaultx.app.core.design.VaultXTheme
import com.vaultx.app.core.localization.LanguageManager
import com.vaultx.app.core.storage.AppSettings
import com.vaultx.app.core.storage.ThemeMode
import com.vaultx.app.domain.model.VaultState
import com.vaultx.app.feature.authentication.UnlockScreen
import com.vaultx.app.feature.authentication.UnlockViewModel

/**
 * Dedicated authentication Activity launched by Android's Autofill Framework when the vault is locked.
 * Reuses the existing [UnlockScreen] and [UnlockViewModel] (including `BIOMETRIC_STRONG` support).
 *
 * Security invariants:
 * - `FLAG_SECURE` always enabled.
 * - Exported = false, excluded from recents.
 * - Returns credentials ONLY after verified unlock succeeds while the vault remains unlocked.
 * - On cancel, lock, failure, or missing target IDs, returns `RESULT_CANCELED` with no credentials.
 */
@RequiresApi(Build.VERSION_CODES.O)
class AutofillAuthActivity : AppCompatActivity() {

    private val unlockViewModel: UnlockViewModel by viewModels {
        viewModelFactory {
            initializer {
                val app = application as VaultXApplication
                UnlockViewModel(app.vaultService, app.preferences, app.biometricKeyManager)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LanguageManager.syncFromConfiguration(resources.configuration)
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()

        val webDomain = intent.getStringExtra(EXTRA_WEB_DOMAIN)
        val packageName = intent.getStringExtra(EXTRA_PACKAGE_NAME)
        val usernameIds = getParcelableIdList(intent, EXTRA_USERNAME_IDS)
        val passwordIds = getParcelableIdList(intent, EXTRA_PASSWORD_IDS)
        val form = ParsedLoginForm(usernameIds, passwordIds, webDomain, packageName)

        if (!form.hasTargets) {
            setResult(Activity.RESULT_CANCELED)
            finish()
            return
        }

        val app = application as VaultXApplication
        setContent {
            val settings by app.preferences.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
            val vaultState by app.vaultService.state.collectAsStateWithLifecycle()

            LaunchedEffect(vaultState) {
                val unlocked = vaultState as? VaultState.Unlocked ?: return@LaunchedEffect
                val response = AutofillResponseBuilder.buildUnlockedFillResponse(
                    context = this@AutofillAuthActivity,
                    entries = unlocked.payload.entries,
                    form = form,
                )
                if (response != null) {
                    val replyIntent = Intent().apply {
                        putExtra(AutofillManager.EXTRA_AUTHENTICATION_RESULT, response)
                    }
                    setResult(Activity.RESULT_OK, replyIntent)
                } else {
                    setResult(Activity.RESULT_CANCELED)
                }
                finish()
            }

            val darkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            VaultXTheme(darkTheme = darkTheme, dynamicColor = settings.dynamicColorEnabled) {
                UnlockScreen(unlockViewModel)
            }
        }
    }

    private fun getParcelableIdList(intent: Intent, key: String): List<AutofillId> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra(key, AutofillId::class.java).orEmpty()
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayListExtra<AutofillId>(key).orEmpty()
        }
    }

    companion object {
        const val EXTRA_WEB_DOMAIN = "com.vaultx.app.autofill.EXTRA_WEB_DOMAIN"
        const val EXTRA_PACKAGE_NAME = "com.vaultx.app.autofill.EXTRA_PACKAGE_NAME"
        const val EXTRA_USERNAME_IDS = "com.vaultx.app.autofill.EXTRA_USERNAME_IDS"
        const val EXTRA_PASSWORD_IDS = "com.vaultx.app.autofill.EXTRA_PASSWORD_IDS"
    }
}
