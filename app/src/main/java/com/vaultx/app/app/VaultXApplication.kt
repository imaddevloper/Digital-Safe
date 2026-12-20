package com.vaultx.app.app

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.SystemClock
import com.vaultx.app.core.security.Argon2KtKdf
import com.vaultx.app.core.security.BiometricKeyManager
import com.vaultx.app.core.security.SessionAutoLockController
import com.vaultx.app.core.security.VaultCrypto
import com.vaultx.app.core.storage.AppPreferencesRepository
import com.vaultx.app.BuildConfig
import com.vaultx.app.core.storage.AppSettings
import com.vaultx.app.core.update.GitHubUpdateClient
import com.vaultx.app.core.update.UpdateCheckerController
import com.vaultx.app.data.local.BackupCodec
import com.vaultx.app.data.local.VaultFiles
import com.vaultx.app.data.repository.VaultService
import com.vaultx.app.feature.startup.FileVaultSetupRepository
import com.vaultx.app.feature.startup.VaultSetupRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

/** Minimal manual DI container; keeps secret boundaries explicit (spec 55.5). */
class VaultXApplication : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val vaultFiles by lazy { VaultFiles(File(filesDir, "vault")) }
    val vaultSetupRepository: VaultSetupRepository by lazy { FileVaultSetupRepository(vaultFiles) }
    private val kdf by lazy { Argon2KtKdf() }
    val vaultService: VaultService by lazy { VaultService(vaultFiles, VaultCrypto(kdf), BackupCodec(kdf)) }
    val preferences: AppPreferencesRepository by lazy { AppPreferencesRepository(this) }
    val biometricKeyManager: BiometricKeyManager by lazy { BiometricKeyManager(vaultFiles.directory()) }
    val updateCheckerController: UpdateCheckerController by lazy {
        val client = GitHubUpdateClient(currentVersion = BuildConfig.VERSION_NAME)
        UpdateCheckerController(
            checkAction = { client.checkForUpdate() },
            clockMs = SystemClock::elapsedRealtime,
        )
    }

    fun checkForUpdatesOnce() {
        updateCheckerController.checkOnceIfNeeded(appScope)
    }

    val autoLockController: SessionAutoLockController by lazy {
        SessionAutoLockController(
            scope = appScope,
            onLock = { vaultService.lock() },
            elapsedClock = SystemClock::elapsedRealtime,
        )
    }

    @Volatile
    var latestSettings: AppSettings = AppSettings()
        private set

    /** Set right before launching a system picker so the resulting onStop does not lock the vault mid-flow. */
    @Volatile
    var skipNextAutoLock = false

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                autoLockController.onScreenOff(latestSettings.lockOnScreenOff)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            preferences.settings.collect { latestSettings = it }
        }
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(screenOffReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(screenOffReceiver, filter)
        }
    }
}
