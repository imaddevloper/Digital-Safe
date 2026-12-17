package com.vaultx.app.feature.trash

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vaultx.app.R
import com.vaultx.app.core.design.FormScaffold
import com.vaultx.app.core.design.Spacing
import com.vaultx.app.domain.usecase.TrashPolicy
import com.vaultx.app.feature.vault.VaultViewModel
import kotlinx.coroutines.launch

/** Recently Deleted items with 30-day retention, restore, and permanent deletion (spec 45). */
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
        Text(stringResource(R.string.trash_explain), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        if (deletedEntries.isEmpty() && deletedNotes.isEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.trash_empty), modifier = Modifier.padding(Spacing.l), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            OutlinedButton(
                onClick = { confirmEmpty = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text(stringResource(R.string.trash_empty_all)) }

            deletedEntries.forEach { entry ->
                val daysLeft = entry.deletedAt?.let { TrashPolicy.daysRemaining(it, now) } ?: 30
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Text(entry.title, style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.trash_days_left, daysLeft), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                            Button(onClick = { scope.launch { vm.restoreFromTrash(entry.id) } }) { Text(stringResource(R.string.restore)) }
                            OutlinedButton(
                                onClick = { permanentEntryId = entry.id },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            ) { Text(stringResource(R.string.delete_forever)) }
                        }
                    }
                }
            }

            deletedNotes.forEach { note ->
                val daysLeft = note.deletedAt?.let { TrashPolicy.daysRemaining(it, now) } ?: 30
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Text(note.title, style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.trash_days_left, daysLeft), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                            Button(onClick = { scope.launch { vm.restoreNoteFromTrash(note.id) } }) { Text(stringResource(R.string.restore)) }
                            OutlinedButton(
                                onClick = { permanentNoteId = note.id },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            ) { Text(stringResource(R.string.delete_forever)) }
                        }
                    }
                }
            }
        }
    }

    if (confirmEmpty) {
        AlertDialog(
            onDismissRequest = { confirmEmpty = false },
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
