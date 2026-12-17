package com.vaultx.app.feature.authentication

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vaultx.app.R
import com.vaultx.app.app.VaultXApplication
import com.vaultx.app.app.appViewModel
import com.vaultx.app.core.design.SecretField
import com.vaultx.app.core.design.Spacing
import com.vaultx.app.core.security.BiometricEligibility
import com.vaultx.app.core.storage.AppSettings
import com.vaultx.app.feature.onboarding.RestoreNewVaultScreen
import com.vaultx.app.feature.onboarding.RestoreNewVaultViewModel

@Composable
fun UnlockScreen(vm: UnlockViewModel) {
    val context = LocalContext.current
    val app = context.applicationContext as VaultXApplication
    val settings by app.preferences.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val ui by vm.ui.collectAsStateWithLifecycle()
    val verifying = ui is UnlockUiState.Verifying
    val cooling = ui is UnlockUiState.Cooldown
    var showForgot by remember { mutableStateOf(false) }
    var restoreMode by remember { mutableStateOf(false) }

    val eligibility = remember(context) { app.biometricKeyManager.checkEligibility(context) }
    val biometricReady = settings.biometricEnabled &&
        eligibility == BiometricEligibility.ELIGIBLE &&
        app.biometricKeyManager.isEnrolled()

    if (restoreMode) {
        BackHandler { restoreMode = false }
        RestoreNewVaultScreen(
            vm = appViewModel { RestoreNewVaultViewModel(it.vaultService, it.preferences, it.biometricKeyManager, allowReplaceExisting = true) },
            allowReplaceExisting = true,
            onBack = { restoreMode = false },
        )
        return
    }

    Surface(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 480.dp).fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(Spacing.xxl),
                verticalArrangement = Arrangement.spacedBy(Spacing.l),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(Spacing.xxxl))
                Image(painterResource(R.drawable.ic_vaultx_mark), contentDescription = null, modifier = Modifier.size(72.dp))
                Text(stringResource(R.string.lock_title), style = MaterialTheme.typography.headlineMedium)

                val error = when (val s = ui) {
                    is UnlockUiState.Error -> stringResource(
                        when (s.error) {
                            UnlockError.EMPTY -> R.string.error_password_empty
                            UnlockError.WRONG_PASSWORD -> R.string.error_wrong_password
                            UnlockError.CORRUPT -> R.string.error_vault_corrupt
                            UnlockError.UNSUPPORTED -> R.string.error_vault_unsupported
                            UnlockError.STORAGE -> R.string.error_storage
                            UnlockError.BIOMETRIC_INVALIDATED -> R.string.error_biometric_invalidated
                            UnlockError.BIOMETRIC_UNAVAILABLE -> R.string.error_biometric_unavailable
                        },
                    )
                    is UnlockUiState.Cooldown -> stringResource(R.string.unlock_wait, s.secondsLeft)
                    else -> null
                }

                SecretField(
                    vm.password,
                    { vm.password = it },
                    stringResource(R.string.master_password),
                    error = error,
                    imeAction = ImeAction.Done,
                    onDone = vm::unlock,
                    enabled = !verifying,
                )

                if (verifying) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                        Text(stringResource(R.string.unlocking))
                    }
                }

                Button(
                    onClick = vm::unlock,
                    enabled = !verifying && !cooling,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) { Text(stringResource(R.string.lock_title)) }

                if (biometricReady) {
                    val activity = context as? FragmentActivity
                    val promptTitle = stringResource(R.string.biometric_prompt_title)
                    val promptSubtitle = stringResource(R.string.biometric_prompt_subtitle)
                    val promptNegative = stringResource(R.string.use_master_password)
                    OutlinedButton(
                        onClick = {
                            if (activity != null) {
                                val cipher = vm.prepareBiometricCipher(eligibility)
                                if (cipher != null) {
                                    app.biometricKeyManager.showPrompt(
                                        activity = activity,
                                        title = promptTitle,
                                        subtitle = promptSubtitle,
                                        negativeButton = promptNegative,
                                        cipher = cipher,
                                        onSuccess = { vm.unlockWithBiometric(it) },
                                        onError = { vm.onBiometricError(it) },
                                    )
                                }
                            }
                        },
                        enabled = !verifying,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    ) { Text(stringResource(R.string.unlock_biometric)) }
                }

                TextButton(onClick = { showForgot = !showForgot }) { Text(stringResource(R.string.forgot_title)) }
                if (showForgot) {
                    Text(
                        stringResource(R.string.forgot_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                TextButton(onClick = { restoreMode = true }) {
                    Text(stringResource(R.string.backup_restore))
                }
            }
        }
    }
}
