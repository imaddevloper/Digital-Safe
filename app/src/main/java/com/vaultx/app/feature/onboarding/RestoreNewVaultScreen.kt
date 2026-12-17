package com.vaultx.app.feature.onboarding

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import com.vaultx.app.data.repository.CreateStage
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
        when (vm.step) {
            RestoreNewStep.PICK_FILE -> {
                Text(
                    stringResource(R.string.restore_new_explain),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = { app.skipNextAutoLock = true; openLauncher.launch(arrayOf("*/*")) },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) { Text(stringResource(R.string.backup_choose_file)) }
            }

            RestoreNewStep.ENTER_BACKUP_PW -> {
                Text(stringResource(R.string.restore_enter_backup_pw), style = MaterialTheme.typography.bodyLarge)
                SecretField(
                    vm.backupPassword,
                    { vm.backupPassword = it },
                    stringResource(R.string.backup_password),
                    enabled = !busy,
                    imeAction = ImeAction.Done,
                    onDone = vm::decryptBackup,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Button(onClick = vm::decryptBackup, enabled = !busy, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.backup_read))
                    }
                    TextButton(onClick = vm::clearSecrets, enabled = !busy) { Text(stringResource(R.string.cancel)) }
                }
            }

            RestoreNewStep.PREVIEW_AND_SET_MASTER -> {
                val payload = vm.decodedPayload
                if (payload != null) {
                    Card(
                        Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    ) {
                        Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            Text(
                                stringResource(
                                    R.string.restore_preview_counts,
                                    payload.entries.size,
                                    payload.notes.size,
                                    payload.customCategories.size,
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
                if (allowReplaceExisting) {
                    Card(Modifier.fillMaxWidth()) {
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
                            Text(stringResource(R.string.restore_replace_warning), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                ValueField(
                    vm.firstName,
                    { vm.firstName = it },
                    stringResource(R.string.first_name),
                    ltrValue = false,
                    enabled = !busy,
                    error = if (vm.showProfileError && vm.firstName.isBlank()) stringResource(R.string.error_first_name_required) else null,
                )
                ValueField(
                    vm.surname,
                    { vm.surname = it },
                    stringResource(R.string.surname),
                    ltrValue = false,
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
                    vm.masterPassword,
                    { vm.masterPassword = it; vm.showMasterIssue = null },
                    stringResource(R.string.master_password),
                    enabled = !busy,
                    error = pwError,
                    hint = hint,
                )
                if (vm.masterPassword.isNotEmpty()) StrengthMeter(strength)
                SecretField(
                    vm.confirmMaster,
                    { vm.confirmMaster = it; vm.showMismatch = false },
                    stringResource(R.string.confirm_master_password),
                    enabled = !busy,
                    imeAction = ImeAction.Done,
                    onDone = vm::completeRestore,
                    error = if (vm.showMismatch) stringResource(R.string.error_password_mismatch) else null,
                )
                Button(
                    onClick = vm::completeRestore,
                    enabled = !busy && vm.replaceConfirmed,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) { Text(stringResource(R.string.restore_finish_button)) }
            }
        }

        when (val s = ui) {
            RestoreNewUiState.Reading -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                Text(stringResource(R.string.backup_working))
            }
            is RestoreNewUiState.Creating -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                Text(
                    stringResource(
                        when (s.stage) {
                            CreateStage.VALIDATING -> R.string.stage_validating
                            CreateStage.DERIVING -> R.string.stage_deriving
                            CreateStage.WRITING -> R.string.stage_writing
                            CreateStage.VERIFYING -> R.string.stage_verifying
                        },
                    ),
                )
            }
            is RestoreNewUiState.Failed -> Text(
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
            )
            RestoreNewUiState.Idle -> Unit
        }
    }
}
