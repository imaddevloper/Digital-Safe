package com.vaultx.app.feature.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vaultx.app.R
import com.vaultx.app.app.VaultXApplication
import com.vaultx.app.core.design.*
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

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = MaterialTheme.colorScheme.surface,
        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.primary,
    )

    FormScaffold(stringResource(R.string.backup_center), onBack = if (busy) null else onBack, inShell = true) {
        // 1. Status & Destination Group
        VaultSectionHeader(stringResource(R.string.backup_status_section))
        VaultSurfaceCard(Modifier.fillMaxWidth()) {
            val lastSuccess = settings.lastBackupSuccessAt
            Row(
                Modifier.padding(Spacing.l),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                TranslucentIconWell(
                    icon = if (lastSuccess != null) VaultIcons.Check else VaultIcons.Backup,
                    tint = if (lastSuccess != null) MaterialTheme.vaultx.success else MaterialTheme.colorScheme.primary,
                    size = 42.dp,
                    iconSize = 20.dp,
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.backup_last_success_title), style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (lastSuccess != null) df.format(Date(lastSuccess)) else stringResource(R.string.backup_never),
                        style = MaterialTheme.typography.bodyMedium.tabular(),
                        color = if (lastSuccess != null) MaterialTheme.vaultx.success else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            VaultHairlineDivider()

            Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.m),
                ) {
                    TranslucentIconWell(
                        icon = VaultIcons.Folder,
                        tint = if (settings.backupFolderNeedsAttention) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        size = 42.dp,
                        iconSize = 20.dp,
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(stringResource(R.string.backup_folder_title), style = MaterialTheme.typography.titleSmall)
                        Text(
                            settings.backupFolderName ?: stringResource(R.string.backup_folder_none),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (settings.backupFolderNeedsAttention) {
                    Text(
                        stringResource(R.string.backup_folder_attention),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                VaultSecondaryButton(
                    text = stringResource(
                        if (settings.backupFolderNeedsAttention) R.string.backup_choose_folder_again
                        else R.string.backup_choose_folder,
                    ),
                    onClick = { app.skipNextAutoLock = true; treeLauncher.launch(null) },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                    icon = VaultIcons.Folder,
                )
            }
        }

        // 2. Manual Backup section
        VaultSectionHeader(stringResource(R.string.backup_manual_section))
        VaultSurfaceCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Text(
                    stringResource(R.string.backup_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
                VaultPrimaryButton(
                    text = stringResource(R.string.backup_create),
                    onClick = { vm.createManualBackup(context) },
                    enabled = !busy,
                    loading = busy,
                    modifier = Modifier.fillMaxWidth(),
                    icon = VaultIcons.Backup,
                )
            }
        }

        // 3. Automatic Weekly Backup section
        VaultSectionHeader(stringResource(R.string.backup_weekly_title))
        VaultSurfaceCard(Modifier.fillMaxWidth()) {
            VaultSettingsToggle(
                title = stringResource(R.string.backup_weekly_toggle),
                subtitle = stringResource(R.string.backup_weekly_frequency),
                icon = VaultIcons.Schedule,
                checked = settings.weeklyBackupEnabled,
                enabled = !busy,
                onCheckedChange = { enable ->
                    if (enable) vm.requestEnableWeeklyBackup(context) else vm.disableWeeklyBackup(context)
                },
            )
            VaultHairlineDivider()
            Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Text(
                    stringResource(R.string.backup_weekly_honest_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Text(stringResource(R.string.backup_retention_title), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    listOf(4, 8, 12).forEach { count ->
                        FilterChip(
                            selected = settings.backupRetentionCount == count,
                            onClick = { vm.setRetention(count) },
                            colors = chipColors,
                            label = { Text(stringResource(R.string.backup_retention_option, count)) },
                        )
                    }
                }

                val lastAttempt = settings.lastBackupAttemptAt
                if (lastAttempt != null) {
                    Text(
                        stringResource(R.string.backup_last_attempt, df.format(Date(lastAttempt))),
                        style = MaterialTheme.typography.labelSmall.tabular(),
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
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                AnimatedVisibility(visible = settings.weeklyBackupEnabled) {
                    VaultSecondaryButton(
                        text = stringResource(R.string.backup_run_now),
                        onClick = { vm.runScheduledBackupNow(context) },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                        icon = VaultIcons.Refresh,
                    )
                }
            }
        }

        // 4. Restore section
        VaultSectionHeader(stringResource(R.string.backup_restore_section))
        VaultSurfaceCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                if (!vm.restoreFileLoaded) {
                    VaultSecondaryButton(
                        text = stringResource(R.string.backup_choose_file),
                        onClick = { app.skipNextAutoLock = true; openLauncher.launch(arrayOf("*/*")) },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                        icon = VaultIcons.Restore,
                    )
                } else {
                    SecretField(
                        vm.restorePassword,
                        { vm.restorePassword = it },
                        stringResource(R.string.backup_password),
                        enabled = !busy,
                        imeAction = ImeAction.Done,
                        onDone = vm::checkRestore,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s), modifier = Modifier.fillMaxWidth()) {
                        VaultPrimaryButton(
                            text = stringResource(R.string.backup_read),
                            onClick = vm::checkRestore,
                            enabled = !busy,
                            modifier = Modifier.weight(1f),
                        )
                        VaultSecondaryButton(
                            text = stringResource(R.string.cancel),
                            onClick = { vm.cancelRestore() },
                            enabled = !busy,
                        )
                    }
                }
            }
        }

        // Status area
        when (val s = ui) {
            BackupUi.Working -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.5.dp)
                Text(stringResource(R.string.backup_working), style = MaterialTheme.typography.bodyMedium)
            }
            is BackupUi.Saved -> VaultSurfaceCard(
                Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.vaultx.successContainer,
                borderColor = MaterialTheme.vaultx.success.copy(alpha = 0.4f),
            ) {
                Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                        Icon(VaultIcons.Check, contentDescription = null, tint = MaterialTheme.vaultx.success, modifier = Modifier.size(20.dp))
                        Text(stringResource(R.string.backup_saved), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.vaultx.success)
                    }
                    Text(
                        s.fileName,
                        style = MaterialTheme.typography.bodyMedium.merge(TextStyle(textDirection = TextDirection.Ltr)),
                    )
                    Text(
                        stringResource(R.string.backup_saved_detail, (s.sizeBytes + 1023) / 1024),
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                        TextButton(onClick = vm::reset) { Text(stringResource(R.string.done)) }
                        TextButton(onClick = vm::reset) { Text(stringResource(R.string.backup_create_another)) }
                    }
                }
            }
            BackupUi.WeeklyEnabled -> StatusCard(stringResource(R.string.backup_weekly_enabled_msg), null, onDone = vm::reset)
            is BackupUi.Merged -> StatusCard(stringResource(R.string.backup_merge_done, s.added, s.skipped), null, onDone = vm::reset)
            BackupUi.Replaced -> StatusCard(stringResource(R.string.backup_replace_done), null, onDone = vm::reset)
            is BackupUi.Preview -> VaultSurfaceCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    Text(stringResource(R.string.backup_preview_full, s.totalEntries, s.newEntries, s.notesCount), style = MaterialTheme.typography.titleSmall)
                    Text(
                        stringResource(R.string.backup_format_version, s.formatVersion),
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    VaultSegmentedControl(
                        items = listOf(RestoreMode.MERGE, RestoreMode.REPLACE),
                        selected = vm.restoreMode,
                        onSelect = { vm.restoreMode = it },
                        label = { mode ->
                            stringResource(
                                if (mode == RestoreMode.MERGE) R.string.restore_mode_merge
                                else R.string.restore_mode_replace,
                            )
                        },
                    )
                    if (vm.restoreMode == RestoreMode.MERGE && s.conflicts.isNotEmpty()) {
                        Text(stringResource(R.string.restore_conflicts_title, s.conflicts.size), style = MaterialTheme.typography.titleSmall)
                        s.conflicts.forEach { conflict ->
                            val choice = vm.conflictResolutions[conflict.incoming.id] ?: ConflictResolution.KEEP_EXISTING
                            VaultSurfaceCard(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                shape = Radii.m,
                            ) {
                                Column(Modifier.padding(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                    Text(conflict.incoming.title, style = MaterialTheme.typography.titleSmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                        FilterChip(
                                            selected = choice == ConflictResolution.KEEP_EXISTING,
                                            onClick = { vm.setConflictResolution(conflict.incoming.id, ConflictResolution.KEEP_EXISTING) },
                                            colors = chipColors,
                                            label = { Text(stringResource(R.string.conflict_keep_existing)) },
                                        )
                                        FilterChip(
                                            selected = choice == ConflictResolution.KEEP_BOTH,
                                            onClick = { vm.setConflictResolution(conflict.incoming.id, ConflictResolution.KEEP_BOTH) },
                                            colors = chipColors,
                                            label = { Text(stringResource(R.string.conflict_keep_both)) },
                                        )
                                        FilterChip(
                                            selected = choice == ConflictResolution.REPLACE_WITH_INCOMING,
                                            onClick = { vm.setConflictResolution(conflict.incoming.id, ConflictResolution.REPLACE_WITH_INCOMING) },
                                            colors = chipColors,
                                            label = { Text(stringResource(R.string.conflict_use_backup)) },
                                        )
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
                    VaultPrimaryButton(
                        text = stringResource(
                            if (vm.restoreMode == RestoreMode.MERGE) R.string.backup_merge_confirm
                            else R.string.backup_replace_confirm,
                        ),
                        onClick = { vm.requestApplyRestore(context) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            is BackupUi.Failed -> VaultSurfaceCard(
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
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            else -> Unit
        }

        // 5. Recent backup files list
        if (settings.backupHistory.isNotEmpty()) {
            VaultSectionHeader(stringResource(R.string.backup_recent_files))
            VaultSurfaceCard(Modifier.fillMaxWidth()) {
                settings.backupHistory.take(10).forEachIndexed { idx, item ->
                    if (idx > 0) VaultHairlineDivider()
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.l, vertical = Spacing.m),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
                    ) {
                        TranslucentIconWell(
                            icon = if (item.isAutomatic) VaultIcons.Schedule else VaultIcons.Backup,
                            tint = MaterialTheme.colorScheme.primary,
                            size = 36.dp,
                            iconSize = 18.dp,
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                item.fileName,
                                style = MaterialTheme.typography.titleSmall.merge(TextStyle(textDirection = TextDirection.Ltr)),
                            )
                            Text(
                                "${df.format(Date(item.createdAtMillis))} • ${(item.sizeBytes + 1023) / 1024} KB • " +
                                    stringResource(if (item.isAutomatic) R.string.backup_type_auto else R.string.backup_type_manual) + " • v${item.formatVersion}",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    if (vm.showWeeklySetupDialog) {
        AlertDialog(
            onDismissRequest = { vm.showWeeklySetupDialog = false },
            containerColor = MaterialTheme.vaultx.surfaceElevated,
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
    if (vm.showReplaceConfirmDialog) {
        AlertDialog(
            onDismissRequest = { vm.showReplaceConfirmDialog = false },
            containerColor = MaterialTheme.vaultx.surfaceElevated,
            title = { Text(stringResource(R.string.backup_replace_confirm_title)) },
            text = { Text(stringResource(R.string.backup_replace_confirm_body), style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = { vm.applyRestore(context) }) {
                    Text(stringResource(R.string.backup_replace_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.showReplaceConfirmDialog = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun StatusCard(title: String, detail: String?, onDone: () -> Unit) {
    VaultSurfaceCard(
        Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
    ) {
        Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
            if (detail != null) Text(detail, color = MaterialTheme.colorScheme.onPrimaryContainer)
            TextButton(onClick = onDone) { Text(stringResource(R.string.done)) }
        }
    }
}
