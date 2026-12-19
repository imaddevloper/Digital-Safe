package com.vaultx.app.feature.authentication

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vaultx.app.R
import com.vaultx.app.app.VaultXApplication
import com.vaultx.app.app.appViewModel
import com.vaultx.app.core.design.*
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

    val activity = context as? FragmentActivity
    val promptTitle = stringResource(R.string.biometric_prompt_title)
    val promptSubtitle = stringResource(R.string.biometric_prompt_subtitle)
    val promptNegative = stringResource(R.string.use_master_password)

    fun launchBiometricPrompt() {
        if (activity == null || verifying) return
        val cipher = vm.prepareBiometricCipher(eligibility) ?: return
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

    // Trigger biometric prompt at most once per lock session; never loops on cancel or recomposition.
    LaunchedEffect(biometricReady) {
        if (biometricReady && !vm.hasAutoPromptedBiometric && !verifying && !cooling) {
            vm.hasAutoPromptedBiometric = true
            launchBiometricPrompt()
        }
    }

    if (restoreMode) {
        BackHandler { restoreMode = false }
        RestoreNewVaultScreen(
            vm = appViewModel { RestoreNewVaultViewModel(it.vaultService, it.preferences, it.biometricKeyManager, allowReplaceExisting = true) },
            allowReplaceExisting = true,
            onBack = { restoreMode = false },
        )
        return
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(
            Modifier
                .fillMaxSize()
                .auroraBackdrop()
                .safeDrawingPadding(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = Spacing.xl, vertical = Spacing.xxl),
                verticalArrangement = Arrangement.spacedBy(Spacing.xxl),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BrandLogoBadge(size = 72.dp)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    Text(
                        stringResource(R.string.lock_title),
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        stringResource(R.string.unlock_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

                val errorText = when (val s = ui) {
                    is UnlockUiState.Error -> stringResource(
                        when (s.error) {
                            UnlockError.EMPTY -> R.string.error_password_empty
                            UnlockError.WRONG_PASSWORD -> R.string.error_wrong_password
                            UnlockError.CORRUPT -> R.string.error_vault_corrupt
                            UnlockError.UNSUPPORTED -> R.string.error_vault_unsupported
                            UnlockError.STORAGE -> R.string.error_storage
                            UnlockError.BIOMETRIC_INVALIDATED -> R.string.error_biometric_invalidated
                            UnlockError.BIOMETRIC_UNAVAILABLE -> R.string.error_biometric_unavailable
                            UnlockError.BIOMETRIC_LOCKOUT -> R.string.biometric_lockout
                            UnlockError.BIOMETRIC_LOCKOUT_PERMANENT -> R.string.biometric_lockout_permanent
                        },
                    )
                    is UnlockUiState.Cooldown -> stringResource(R.string.unlock_wait, s.secondsLeft)
                    else -> null
                }

                VaultSurfaceCard(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(Spacing.xl),
                        verticalArrangement = Arrangement.spacedBy(Spacing.l),
                    ) {
                        SecretField(
                            value = vm.password,
                            onValueChange = { vm.password = it },
                            label = stringResource(R.string.master_password),
                            error = errorText,
                            imeAction = ImeAction.Done,
                            onDone = vm::unlock,
                            enabled = !verifying,
                        )

                        VaultPrimaryButton(
                            text = if (verifying) stringResource(R.string.unlocking) else stringResource(R.string.unlock_action),
                            onClick = vm::unlock,
                            enabled = !verifying && !cooling,
                            loading = verifying,
                            modifier = Modifier.fillMaxWidth(),
                            icon = VaultIcons.Lock,
                        )

                        if (biometricReady) {
                            VaultSecondaryButton(
                                text = stringResource(R.string.unlock_biometric),
                                onClick = ::launchBiometricPrompt,
                                enabled = !verifying,
                                modifier = Modifier.fillMaxWidth(),
                                icon = VaultIcons.Biometric,
                            )
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    TextButton(onClick = { showForgot = !showForgot }) {
                        Text(stringResource(R.string.forgot_title), style = MaterialTheme.typography.labelLarge)
                    }

                    AnimatedVisibility(visible = showForgot) {
                        VaultSurfaceCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = Spacing.xs),
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        ) {
                            Text(
                                stringResource(R.string.forgot_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(Spacing.l),
                            )
                        }
                    }

                    TextButton(onClick = { restoreMode = true }) {
                        Text(stringResource(R.string.backup_restore), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
