package com.vaultx.app.feature.onboarding

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vaultx.app.R
import com.vaultx.app.app.VaultXApplication
import com.vaultx.app.core.design.*
import com.vaultx.app.core.security.PasswordStrength
import com.vaultx.app.domain.usecase.PasswordIssue
import com.vaultx.app.domain.usecase.PasswordPolicy

@Composable
fun RestoreNewVaultScreen(
    vm: RestoreNewVaultViewModel,
    allowReplaceExisting: Boolean,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as VaultXApplication
    val ui by vm.ui.collectAsStateWithLifecycle()
    val busy = ui is RestoreNewUiState.Reading || ui is RestoreNewUiState.Creating

    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        vm.onFilePicked(context.contentResolver, it)
    }

    FormScaffold(
        stringResource(R.string.backup_restore),
        onBack = if (busy) null else { { vm.clearSecrets(); onBack() } },
    ) {
        val stepIndex = when (vm.step) {
            RestoreNewStep.PICK_FILE -> 1
            RestoreNewStep.ENTER_BACKUP_PW -> 2
            RestoreNewStep.PREVIEW_AND_SET_MASTER -> 3
        }
        Text(
            stringResource(R.string.onboarding_step_of, stepIndex, 3),
            style = MaterialTheme.typography.labelMedium.tabular(),
            color = MaterialTheme.colorScheme.primary,
        )

        AnimatedContent(
            targetState = vm.step,
            transitionSpec = { fadeIn(tween(VaultMotion.DurationMedium)) togetherWith fadeOut(tween(VaultMotion.DurationFast)) },
            label = "restoreStep",
        ) { step ->
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
                when (step) {
                    RestoreNewStep.PICK_FILE -> {
                        VaultSurfaceCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                                TranslucentIconWell(
                                    icon = VaultIcons.Folder,
                                    tint = MaterialTheme.colorScheme.primary,
                                    size = 48.dp,
                                    iconSize = 24.dp,
                                )
                                Text(
                                    stringResource(R.string.restore_new_explain),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                VaultPrimaryButton(
                                    text = stringResource(R.string.backup_choose_file),
                                    onClick = { app.skipNextAutoLock = true; openLauncher.launch(arrayOf("*/*")) },
                                    enabled = !busy,
                                    loading = ui is RestoreNewUiState.Reading,
                                    modifier = Modifier.fillMaxWidth(),
                                    icon = VaultIcons.Folder,
                                )
                            }
                        }
                    }

                    RestoreNewStep.ENTER_BACKUP_PW -> {
                        VaultSurfaceCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                                Text(stringResource(R.string.restore_enter_backup_pw), style = MaterialTheme.typography.bodyLarge)
                                SecretField(
                                    value = vm.backupPassword,
                                    onValueChange = { vm.backupPassword = it },
                                    label = stringResource(R.string.backup_password),
                                    enabled = !busy,
                                    imeAction = ImeAction.Done,
                                    onDone = vm::decryptBackup,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s), modifier = Modifier.fillMaxWidth()) {
                                    VaultPrimaryButton(
                                        text = stringResource(R.string.backup_read),
                                        onClick = vm::decryptBackup,
                                        enabled = !busy,
                                        loading = ui is RestoreNewUiState.Reading,
                                        modifier = Modifier.weight(1f),
                                    )
                                    VaultSecondaryButton(
                                        text = stringResource(R.string.cancel),
                                        onClick = vm::clearSecrets,
                                        enabled = !busy,
                                    )
                                }
                            }
                        }
                    }

                    RestoreNewStep.PREVIEW_AND_SET_MASTER -> {
                        val payload = vm.decodedPayload
                        if (payload != null) {
                            VaultSurfaceCard(
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                            ) {
                                Row(
                                    Modifier.padding(Spacing.l),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.m),
                                ) {
                                    TranslucentIconWell(
                                        icon = VaultIcons.Check,
                                        tint = MaterialTheme.colorScheme.primary,
                                        size = 40.dp,
                                        iconSize = 20.dp,
                                    )
                                    Text(
                                        stringResource(
                                            R.string.restore_preview_counts,
                                            payload.entries.size,
                                            payload.notes.size,
                                            payload.customCategories.size,
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }

                        if (allowReplaceExisting) {
                            VaultSurfaceCard(
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = MaterialTheme.vaultx.warningContainer,
                                borderColor = MaterialTheme.vaultx.warning.copy(alpha = 0.45f),
                            ) {
                                Row(
                                    Modifier.padding(Spacing.m),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                                ) {
                                    Checkbox(
                                        checked = vm.replaceConfirmed,
                                        onCheckedChange = { vm.replaceConfirmed = it },
                                        enabled = !busy,
                                    )
                                    Text(
                                        stringResource(R.string.restore_replace_warning),
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }

                        VaultSurfaceCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                                ValueField(
                                    value = vm.firstName,
                                    onValueChange = { vm.firstName = it },
                                    label = stringResource(R.string.first_name),
                                    ltrValue = false,
                                    leadingIcon = VaultIcons.Person,
                                    enabled = !busy,
                                    error = if (vm.showProfileError && vm.firstName.isBlank()) stringResource(R.string.error_first_name_required) else null,
                                )
                                ValueField(
                                    value = vm.surname,
                                    onValueChange = { vm.surname = it },
                                    label = stringResource(R.string.surname),
                                    ltrValue = false,
                                    leadingIcon = VaultIcons.Person,
                                    enabled = !busy,
                                    error = if (vm.showProfileError && vm.surname.isBlank()) stringResource(R.string.error_surname_required) else null,
                                )
                                Text(stringResource(R.string.restore_set_new_master), style = MaterialTheme.typography.titleMedium)
                                val strength = remember(vm.masterPassword) { PasswordStrength.estimate(vm.masterPassword) }
                                val pwError = when (vm.showMasterIssue) {
                                    PasswordIssue.EMPTY -> stringResource(R.string.error_password_empty)
                                    PasswordIssue.TOO_SHORT -> stringResource(R.string.error_password_short)
                                    null -> null
                                }
                                val hint = if (pwError == null && vm.masterPassword.isNotEmpty() && !PasswordPolicy.meetsRecommendedLength(vm.masterPassword)) {
                                    stringResource(R.string.hint_password_recommend)
                                } else null
                                SecretField(
                                    value = vm.masterPassword,
                                    onValueChange = { vm.masterPassword = it; vm.showMasterIssue = null },
                                    label = stringResource(R.string.master_password),
                                    enabled = !busy,
                                    error = pwError,
                                    hint = hint,
                                )
                                AnimatedVisibility(visible = vm.masterPassword.isNotEmpty()) {
                                    StrengthMeter(strength)
                                }
                                SecretField(
                                    value = vm.confirmMaster,
                                    onValueChange = { vm.confirmMaster = it; vm.showMismatch = false },
                                    label = stringResource(R.string.confirm_master_password),
                                    enabled = !busy,
                                    imeAction = ImeAction.Done,
                                    onDone = vm::completeRestore,
                                    error = if (vm.showMismatch) stringResource(R.string.error_password_mismatch) else null,
                                )
                            }
                        }

                        VaultPrimaryButton(
                            text = stringResource(R.string.restore_finish_button),
                            onClick = vm::completeRestore,
                            enabled = !busy && vm.replaceConfirmed,
                            loading = ui is RestoreNewUiState.Creating,
                            modifier = Modifier.fillMaxWidth(),
                            icon = VaultIcons.Restore,
                        )
                    }
                }
            }
        }

        when (val s = ui) {
            RestoreNewUiState.Reading -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.5.dp)
                Text(stringResource(R.string.backup_working), style = MaterialTheme.typography.bodyMedium)
            }
            is RestoreNewUiState.Creating -> VaultSurfaceCard(Modifier.fillMaxWidth()) {
                Box(Modifier.padding(Spacing.l)) { VaultCreationStageStepper(stage = s.stage) }
            }
            is RestoreNewUiState.Failed -> VaultSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.vaultx.errorContainer,
                borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f),
            ) {
                Row(
                    Modifier.padding(Spacing.l),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                ) {
                    Icon(VaultIcons.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Text(
                        stringResource(
                            when (s.error) {
                                RestoreNewError.INVALID_FILE -> R.string.backup_invalid
                                RestoreNewError.WRONG_PASSWORD -> R.string.backup_wrong_password
                                RestoreNewError.UNSUPPORTED -> R.string.backup_unsupported
                                RestoreNewError.TIMEOUT -> R.string.error_create_timeout
                                RestoreNewError.STORAGE -> R.string.error_create_storage
                                RestoreNewError.EXISTS -> R.string.error_create_exists
                                RestoreNewError.OTHER -> R.string.error_create_other
                            },
                        ),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            RestoreNewUiState.Idle -> Unit
        }
    }
}
