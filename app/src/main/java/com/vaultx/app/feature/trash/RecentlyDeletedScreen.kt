package com.vaultx.app.feature.trash

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vaultx.app.R
import com.vaultx.app.core.design.*
import com.vaultx.app.domain.usecase.TrashPolicy
import com.vaultx.app.feature.vault.VaultViewModel
import com.vaultx.app.feature.vault.categoryLabelRes
import kotlinx.coroutines.launch

/** Recently Deleted items with 30-day retention, restore, and permanent deletion. */
@Composable
fun RecentlyDeletedScreen(vm: VaultViewModel, onBack: () -> Unit) {
    val deletedEntries by vm.deletedEntries.collectAsStateWithLifecycle()
    val deletedNotes by vm.deletedNotes.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val now = remember { System.currentTimeMillis() }

    var confirmEmpty by remember { mutableStateOf(false) }
    var permanentEntryId by remember { mutableStateOf<String?>(null) }
    var permanentNoteId by remember { mutableStateOf<String?>(null) }

    FormScaffold(stringResource(R.string.trash_title), onBack = onBack, inShell = true) {
        Text(
            stringResource(R.string.trash_explain),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (deletedEntries.isEmpty() && deletedNotes.isEmpty()) {
            VaultEmptyState(
                icon = VaultIcons.Trash,
                title = stringResource(R.string.trash_title),
                body = stringResource(R.string.trash_empty),
            )
        } else {
            VaultDestructiveButton(
                text = stringResource(R.string.trash_empty_all),
                onClick = { confirmEmpty = true },
                modifier = Modifier.fillMaxWidth(),
                icon = VaultIcons.Trash,
            )

            deletedEntries.forEach { entry ->
                val daysLeft = entry.deletedAt?.let { TrashPolicy.daysRemaining(it, now) } ?: 30
                VaultSurfaceCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                            ServiceIdentityBadge(entry.serviceName.ifBlank { entry.title }, size = 42.dp)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(entry.title, style = MaterialTheme.typography.titleMedium)
                                Text(stringResource(categoryLabelRes(entry.categoryId)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(
                            stringResource(R.string.trash_days_left, daysLeft),
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s), modifier = Modifier.fillMaxWidth()) {
                            VaultPrimaryButton(
                                text = stringResource(R.string.restore),
                                onClick = { scope.launch { vm.restoreFromTrash(entry.id) } },
                                modifier = Modifier.weight(1f),
                                icon = VaultIcons.Restore,
                            )
                            VaultDestructiveButton(
                                text = stringResource(R.string.delete_forever),
                                onClick = { permanentEntryId = entry.id },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            deletedNotes.forEach { note ->
                val daysLeft = note.deletedAt?.let { TrashPolicy.daysRemaining(it, now) } ?: 30
                VaultSurfaceCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                            TranslucentIconWell(icon = VaultIcons.Note, size = 42.dp)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(note.title, style = MaterialTheme.typography.titleMedium)
                                Text(stringResource(R.string.note_content), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(
                            stringResource(R.string.trash_days_left, daysLeft),
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s), modifier = Modifier.fillMaxWidth()) {
                            VaultPrimaryButton(
                                text = stringResource(R.string.restore),
                                onClick = { scope.launch { vm.restoreNoteFromTrash(note.id) } },
                                modifier = Modifier.weight(1f),
                                icon = VaultIcons.Restore,
                            )
                            VaultDestructiveButton(
                                text = stringResource(R.string.delete_forever),
                                onClick = { permanentNoteId = note.id },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmEmpty) {
        AlertDialog(
            onDismissRequest = { confirmEmpty = false },
            containerColor = MaterialTheme.vaultx.surfaceElevated,
            title = { Text(stringResource(R.string.trash_empty_all)) },
            text = { Text(stringResource(R.string.delete_permanent_disclaimer)) },
            confirmButton = {
                TextButton(onClick = { confirmEmpty = false; scope.launch { vm.emptyTrash() } }) {
                    Text(stringResource(R.string.delete_forever), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmEmpty = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    if (permanentEntryId != null || permanentNoteId != null) {
        AlertDialog(
            onDismissRequest = { permanentEntryId = null; permanentNoteId = null },
            containerColor = MaterialTheme.vaultx.surfaceElevated,
            title = { Text(stringResource(R.string.delete_forever)) },
            text = { Text(stringResource(R.string.delete_permanent_disclaimer)) },
            confirmButton = {
                TextButton(onClick = {
                    val eId = permanentEntryId
                    val nId = permanentNoteId
                    permanentEntryId = null
                    permanentNoteId = null
                    scope.launch {
                        if (eId != null) vm.deletePermanently(eId)
                        if (nId != null) vm.deleteNotePermanently(nId)
                    }
                }) { Text(stringResource(R.string.delete_forever), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { permanentEntryId = null; permanentNoteId = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
