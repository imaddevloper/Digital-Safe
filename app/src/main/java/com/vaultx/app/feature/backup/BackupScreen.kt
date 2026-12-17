package com.vaultx.app.feature.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vaultx.app.R
import com.vaultx.app.app.VaultXApplication
import com.vaultx.app.core.design.FormScaffold
import com.vaultx.app.core.design.SecretField
import com.vaultx.app.core.design.Spacing
import com.vaultx.app.core.design.vaultx
import com.vaultx.app.core.storage.AppSettings
import com.vaultx.app.core.storage.BackupRunStatus
import com.vaultx.app.domain.usecase.ConflictResolution
import com.vaultx.app.domain.usecase.PasswordIssue
import java.text.DateFormat
import java.util.Date

@Composable
fun BackupScreen(vm: BackupViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as VaultXApplication
    val settings by app.preferences.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val ui by vm.ui.collectAsStateWithLifecycle()
    val busy = ui is BackupUi.Working
    val df = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }

    val treeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        vm.onFolderSelected(context, uri)
    }
    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val name = (ui as? BackupUi.ReadyToSaveFallback)?.fileName ?: "VaultX_Backup.vxb"
        vm.onFallbackSaveTargetChosen(context.contentResolver, uri, name)
    }
    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        vm.onRestoreFileChosen(context.contentResolver, uri)
    }

    LaunchedEffect(ui) {
        val s = ui
        if (s is BackupUi.ReadyToSaveFallback) {
            app.skipNextAutoLock = true
            saveLauncher.launch(s.fileName)
        }
    }

    FormScaffold(stringResource(R.string.backup_center), onBack = if (busy) null else onBack, inShell = true) {
        // 1. Last successful backup card
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(stringResource(R.string.backup_last_success_title), style = MaterialTheme.typography.titleMedium)
                val lastSuccess = settings.lastBackupSuccessAt
                Text(
                    if (lastSuccess != null) df.format(Date(lastSuccess)) else stringResource(R.string.backup_never),
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (lastSuccess != null) MaterialTheme.vaultx.success else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 2. Destination folder card
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Text(stringResource(R.string.backup_folder_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    settings.backupFolderName ?: stringResource(R.string.backup_folder_none),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (settings.backupFolderNeedsAttention) {
                    Text(
                        stringResource(R.string.backup_folder_attention),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                OutlinedButton(
                    onClick = { app.skipNextAutoLock = true; treeLauncher.launch(null) },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        stringResource(
                            if (settings.backupFolderNeedsAttention) R.string.backup_choose_folder_again
                            else R.string.backup_choose_folder,
                        ),
                    )
                }
            }
        }

        // 3. Manual Backup section
        Text(stringResource(R.string.backup_create), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.backup_note), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SecretField(
            vm.password,
            { vm.password = it; vm.showPasswordError = null },
            stringResource(R.string.backup_password),
            enabled = !busy,
            error = when (vm.showPasswordError) {
                PasswordIssue.EMPTY -> stringResource(R.string.error_password_empty)
                PasswordIssue.TOO_SHORT -> stringResource(R.string.error_password_short)
                null -> null
            },
        )
        SecretField(
            vm.confirm,
            { vm.confirm = it; vm.showMismatch = false },
            stringResource(R.string.backup_password_confirm),
            enabled = !busy,
            imeAction = ImeAction.Done,
            onDone = { vm.createManualBackup(context) },
            error = if (vm.showMismatch) stringResource(R.string.error_password_mismatch) else null,
        )
        Button(
            onClick = { vm.createManualBackup(context) },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) { Text(stringResource(R.string.backup_create)) }

        HorizontalDivider()

        // 4. Automatic Weekly Backup section (spec 15.3, 15.4, 43.1)
        Text(stringResource(R.string.backup_weekly_title), style = MaterialTheme.typography.titleMedium)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.backup_weekly_toggle), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.backup_weekly_frequency), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = settings.weeklyBackupEnabled,
                        onCheckedChange = { enable ->
                            if (enable) vm.requestEnableWeeklyBackup(context) else vm.disableWeeklyBackup(context)
                        },
                        enabled = !busy,
                    )
                }

                Text(
                    stringResource(R.string.backup_weekly_honest_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Text(stringResource(R.string.backup_retention_title), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    listOf(4, 8, 12).forEach { count ->
                        FilterChip(
                            selected = settings.backupRetentionCount == count,
                            onClick = { vm.setRetention(count) },
                            label = { Text(stringResource(R.string.backup_retention_option, count)) },
                        )
                    }
                }

                val lastAttempt = settings.lastBackupAttemptAt
                if (lastAttempt != null) {
                    Text(
                        stringResource(R.string.backup_last_attempt, df.format(Date(lastAttempt))),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (settings.lastBackupStatus == BackupRunStatus.FAILED ||
                    settings.lastBackupStatus == BackupRunStatus.PERMISSION_REVOKED ||
                    settings.lastBackupStatus == BackupRunStatus.NOT_READY
                ) {
                    Text(
                        stringResource(
                            when (settings.lastBackupStatus) {
                                BackupRunStatus.PERMISSION_REVOKED -> R.string.backup_folder_attention
                                BackupRunStatus.NOT_READY -> R.string.backup_weekly_not_ready
                                else -> R.string.backup_error_write
                            },
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                if (settings.weeklyBackupEnabled) {
                    OutlinedButton(
                        onClick = { vm.runScheduledBackupNow(context) },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.backup_run_now)) }
                }
            }
        }

        HorizontalDivider()

        // 5. Restore section
        Text(stringResource(R.string.backup_restore), style = MaterialTheme.typography.titleMedium)
        if (!vm.restoreFileLoaded) {
            OutlinedButton(
                onClick = { app.skipNextAutoLock = true; openLauncher.launch(arrayOf("*/*")) },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.backup_choose_file)) }
        } else {
            SecretField(
                vm.restorePassword,
                { vm.restorePassword = it },
                stringResource(R.string.backup_password),
                enabled = !busy,
                imeAction = ImeAction.Done,
                onDone = vm::checkRestore,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Button(onClick = vm::checkRestore, enabled = !busy, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.backup_read))
                }
                TextButton(onClick = { vm.cancelRestore() }, enabled = !busy) {
                    Text(stringResource(R.string.cancel))
                }
            }
        }

        // Status area
        when (val s = ui) {
            BackupUi.Working -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                Text(stringResource(R.string.backup_working))
            }
            is BackupUi.Saved -> Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            ) {
                Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Text(stringResource(R.string.backup_saved), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(s.fileName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(stringResource(R.string.backup_saved_detail, (s.sizeBytes + 1023) / 1024), color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                        TextButton(onClick = vm::reset) { Text(stringResource(R.string.done)) }
                        TextButton(onClick = vm::reset) { Text(stringResource(R.string.backup_create_another)) }
                    }
                }
            }
            BackupUi.WeeklyEnabled -> StatusCard(stringResource(R.string.backup_weekly_enabled_msg), null, onDone = vm::reset)
            is BackupUi.Merged -> StatusCard(stringResource(R.string.backup_merge_done, s.added, s.skipped), null, onDone = vm::reset)
            BackupUi.Replaced -> StatusCard(stringResource(R.string.backup_replace_done), null, onDone = vm::reset)
            is BackupUi.Preview -> Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    Text(stringResource(R.string.backup_preview_full, s.totalEntries, s.newEntries, s.notesCount))
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                        FilterChip(
                            selected = vm.restoreMode == RestoreMode.MERGE,
                            onClick = { vm.restoreMode = RestoreMode.MERGE },
                            label = { Text(stringResource(R.string.restore_mode_merge)) },
                        )
                        FilterChip(
                            selected = vm.restoreMode == RestoreMode.REPLACE,
                            onClick = { vm.restoreMode = RestoreMode.REPLACE },
                            label = { Text(stringResource(R.string.restore_mode_replace)) },
                        )
                    }
                    if (vm.restoreMode == RestoreMode.MERGE && s.conflicts.isNotEmpty()) {
                        Text(stringResource(R.string.restore_conflicts_title, s.conflicts.size), style = MaterialTheme.typography.titleSmall)
                        s.conflicts.forEach { conflict ->
                            val choice = vm.conflictResolutions[conflict.incoming.id] ?: ConflictResolution.KEEP_EXISTING
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                Column(Modifier.padding(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                    Text(conflict.incoming.title, style = MaterialTheme.typography.titleSmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                        FilterChip(choice == ConflictResolution.KEEP_EXISTING,
                                            { vm.setConflictResolution(conflict.incoming.id, ConflictResolution.KEEP_EXISTING) },
                                            label = { Text(stringResource(R.string.conflict_keep_existing)) })
                                        FilterChip(choice == ConflictResolution.KEEP_BOTH,
                                            { vm.setConflictResolution(conflict.incoming.id, ConflictResolution.KEEP_BOTH) },
                                            label = { Text(stringResource(R.string.conflict_keep_both)) })
                                        FilterChip(choice == ConflictResolution.REPLACE_WITH_INCOMING,
                                            { vm.setConflictResolution(conflict.incoming.id, ConflictResolution.REPLACE_WITH_INCOMING) },
                                            label = { Text(stringResource(R.string.conflict_use_backup)) })
                                    }
                                }
                            }
                        }
                    }
                    if (vm.restoreMode == RestoreMode.REPLACE) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(vm.createSafetyBackupFirst, { vm.createSafetyBackupFirst = it })
                            Text(stringResource(R.string.restore_safety_backup_opt), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Button(
                        onClick = { vm.applyRestore(context) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            stringResource(
                                if (vm.restoreMode == RestoreMode.MERGE) R.string.backup_merge_confirm
                                else R.string.backup_replace_confirm,
                            ),
                        )
                    }
                }
            }
            is BackupUi.Failed -> Text(
                stringResource(
                    when (s.error) {
                        BackupError.GENERIC -> R.string.backup_error_generic
                        BackupError.WRITE -> R.string.backup_error_write
                        BackupError.PERMISSION_REVOKED -> R.string.backup_folder_attention
                        BackupError.WRONG_PASSWORD -> R.string.backup_wrong_password
                        BackupError.INVALID -> R.string.backup_invalid
                        BackupError.UNSUPPORTED -> R.string.backup_unsupported
                        BackupError.SAVE -> R.string.backup_save_failed
                    },
                ),
                color = MaterialTheme.colorScheme.error,
            )
            else -> Unit
        }

        // 6. Recent backup files list
        if (settings.backupHistory.isNotEmpty()) {
            HorizontalDivider()
            Text(stringResource(R.string.backup_recent_files), style = MaterialTheme.typography.titleMedium)
            settings.backupHistory.take(10).forEach { item ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Text(item.fileName, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${df.format(Date(item.createdAtMillis))} • ${(item.sizeBytes + 1023) / 1024} KB • " +
                                stringResource(if (item.isAutomatic) R.string.backup_type_auto else R.string.backup_type_manual),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    if (vm.showWeeklySetupDialog) {
        AlertDialog(
            onDismissRequest = { vm.showWeeklySetupDialog = false },
            title = { Text(stringResource(R.string.backup_weekly_setup_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Text(stringResource(R.string.backup_weekly_setup_body), style = MaterialTheme.typography.bodyMedium)
                    SecretField(
                        vm.weeklyPassword,
                        { vm.weeklyPassword = it; vm.weeklyPasswordIssue = null },
                        stringResource(R.string.backup_password),
                        error = when (vm.weeklyPasswordIssue) {
                            PasswordIssue.EMPTY -> stringResource(R.string.error_password_empty)
                            PasswordIssue.TOO_SHORT -> stringResource(R.string.error_password_short)
                            null -> null
                        },
                    )
                    SecretField(
                        vm.weeklyConfirm,
                        { vm.weeklyConfirm = it; vm.weeklyMismatch = false },
                        stringResource(R.string.backup_password_confirm),
                        error = if (vm.weeklyMismatch) stringResource(R.string.error_password_mismatch) else null,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { vm.confirmEnableWeeklyBackup(context) }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { vm.showWeeklySetupDialog = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun StatusCard(title: String, detail: String?, onDone: () -> Unit) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
            if (detail != null) Text(detail, color = MaterialTheme.colorScheme.onPrimaryContainer)
            TextButton(onClick = onDone) { Text(stringResource(R.string.done)) }
        }
    }
}
