package com.vaultx.app.feature.notes

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vaultx.app.R
import com.vaultx.app.app.VaultXApplication
import com.vaultx.app.core.clipboard.ClipboardHelper
import com.vaultx.app.core.design.*
import com.vaultx.app.core.storage.AppSettings
import com.vaultx.app.domain.model.Categories
import com.vaultx.app.domain.model.SecureNote
import com.vaultx.app.feature.vault.VaultViewModel
import com.vaultx.app.feature.vault.categoryDisplayName
import com.vaultx.app.feature.vault.categoryLabelRes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import java.util.UUID

/** Encrypted note editor. State lives only in memory while unlocked. */
@Composable
fun NoteEditorScreen(vm: VaultViewModel, noteId: String?, onDone: () -> Unit, onBack: () -> Unit) {
    val existing = remember(noteId) { vm.note(noteId) }
    val customCategories by vm.customCategories.collectAsStateWithLifecycle()

    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var content by remember { mutableStateOf(existing?.content.orEmpty()) }
    var category by remember { mutableStateOf(existing?.categoryId ?: Categories.OTHER) }
    var favorite by remember { mutableStateOf(existing?.isFavorite ?: false) }
    var showTitleError by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var savedSuccess by remember { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val hasUnsavedChanges = remember(title, content, category, favorite) {
        if (existing == null) {
            title.isNotEmpty() || content.isNotEmpty()
        } else {
            title != existing.title || content != existing.content ||
                category != existing.categoryId || favorite != existing.isFavorite
        }
    }

    fun requestBack() {
        if (saving || savedSuccess) return
        if (hasUnsavedChanges) showDiscardDialog = true else onBack()
    }

    BackHandler(enabled = !saving && !savedSuccess) { requestBack() }

    fun save() {
        if (saving || savedSuccess) return
        if (title.isBlank()) {
            showTitleError = true
            return
        }
        saving = true
        saveFailed = false
        val now = System.currentTimeMillis()
        val note = SecureNote(
            id = existing?.id ?: UUID.randomUUID().toString(),
            title = title.trim(),
            content = content,
            categoryId = category,
            isFavorite = favorite,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
            deletedAt = existing?.deletedAt,
        )
        scope.launch {
            val ok = vm.saveNote(note)
            saving = false
            if (ok) {
                savedSuccess = true
                delay(320)
                onDone()
            } else {
                saveFailed = true
            }
        }
    }

    FormScaffold(
        stringResource(if (existing == null) R.string.add_note else R.string.edit_note),
        onBack = if (saving || savedSuccess) null else ::requestBack,
        inShell = true,
    ) {
        VaultSurfaceCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                ValueField(
                    value = title,
                    onValueChange = { title = it },
                    label = stringResource(R.string.note_title),
                    ltrValue = false,
                    enabled = !saving,
                    error = if (showTitleError && title.isBlank()) stringResource(R.string.error_title_required) else null,
                )
                Text(stringResource(R.string.category), style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    items(Categories.builtIn) { id ->
                        FilterChip(
                            selected = category == id,
                            onClick = { category = id },
                            label = { Text(stringResource(categoryLabelRes(id))) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                    items(customCategories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = category == cat.id,
                            onClick = { category = cat.id },
                            label = { Text(cat.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }
                ValueField(
                    value = content,
                    onValueChange = { content = it },
                    label = stringResource(R.string.note_content),
                    ltrValue = false,
                    singleLine = false,
                    enabled = !saving,
                )
                VaultHairlineDivider()
                VaultSettingsToggle(
                    title = stringResource(R.string.favorite_toggle),
                    checked = favorite,
                    onCheckedChange = { favorite = it },
                    icon = if (favorite) VaultIcons.FavoriteFilled else VaultIcons.Favorite,
                    enabled = !saving,
                )
            }
        }

        AnimatedVisibility(visible = saveFailed) {
            Text(stringResource(R.string.error_save_failed), color = MaterialTheme.colorScheme.error)
        }
        AnimatedVisibility(visible = savedSuccess) {
            VaultSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.vaultx.successContainer,
                borderColor = MaterialTheme.vaultx.success.copy(alpha = 0.4f),
            ) {
                Row(
                    Modifier.padding(Spacing.m),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                ) {
                    Icon(VaultIcons.Check, contentDescription = null, tint = MaterialTheme.vaultx.success, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.saved_confirmation), color = MaterialTheme.vaultx.success, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m), modifier = Modifier.fillMaxWidth()) {
            VaultSecondaryButton(
                text = stringResource(R.string.cancel),
                onClick = ::requestBack,
                enabled = !saving && !savedSuccess,
                modifier = Modifier.weight(1f),
            )
            VaultPrimaryButton(
                text = stringResource(R.string.save),
                onClick = ::save,
                enabled = !saving && !savedSuccess,
                loading = saving,
                modifier = Modifier.weight(1.4f),
                icon = VaultIcons.Check,
            )
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            containerColor = MaterialTheme.vaultx.surfaceElevated,
            title = { Text(stringResource(R.string.editor_discard_title)) },
            text = { Text(stringResource(R.string.editor_discard_body)) },
            confirmButton = {
                TextButton(onClick = { showDiscardDialog = false; onBack() }) {
                    Text(stringResource(R.string.discard), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) { Text(stringResource(R.string.keep_editing)) }
            },
        )
    }
}

@Composable
fun NoteDetailScreen(vm: VaultViewModel, noteId: String, onEdit: () -> Unit, onBack: () -> Unit) {
    val notes by vm.notes.collectAsStateWithLifecycle()
    val customCategories by vm.customCategories.collectAsStateWithLifecycle()
    val note = notes.firstOrNull { it.id == noteId }
    val context = LocalContext.current
    val app = context.applicationContext as VaultXApplication
    val settings by app.preferences.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val scope = rememberCoroutineScope()
    var confirmDelete by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) { if (copied) { delay(2_000); copied = false } }
    if (note == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    FormScaffold(
        title = note.title,
        onBack = onBack,
        inShell = true,
        actions = {
            IconButton(onClick = { scope.launch { vm.setNoteFavorite(note.id, !note.isFavorite) } }) {
                Icon(
                    imageVector = if (note.isFavorite) VaultIcons.FavoriteFilled else VaultIcons.Favorite,
                    contentDescription = stringResource(R.string.favorite_toggle),
                    tint = if (note.isFavorite) MaterialTheme.vaultx.favorite else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    ) {
        VaultSurfaceCard(Modifier.fillMaxWidth()) {
            Row(
                Modifier.padding(Spacing.l),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                TranslucentIconWell(icon = VaultIcons.Note, size = 48.dp, iconSize = 22.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Text(note.title, style = MaterialTheme.typography.titleLarge)
                    Surface(shape = Radii.xs, color = MaterialTheme.colorScheme.surfaceVariant) {
                        Text(
                            text = categoryDisplayName(note.categoryId, customCategories),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = Spacing.s, vertical = 3.dp),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = copied, enter = fadeIn(), exit = fadeOut()) {
            VaultSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.vaultx.successContainer,
                borderColor = MaterialTheme.vaultx.success.copy(alpha = 0.4f),
            ) {
                Row(
                    Modifier.padding(horizontal = Spacing.l, vertical = Spacing.m),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                ) {
                    Icon(VaultIcons.Check, contentDescription = null, tint = MaterialTheme.vaultx.success, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.copied, stringResource(R.string.note_content)), color = MaterialTheme.vaultx.success, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        VaultSurfaceCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Text(note.content.ifEmpty { "—" }, style = MaterialTheme.typography.bodyLarge)
                if (note.content.isNotEmpty()) {
                    VaultSecondaryButton(
                        text = stringResource(R.string.copy),
                        onClick = {
                            ClipboardHelper.copySensitive(context, note.content, settings.clipboardClearSeconds * 1000L)
                            copied = true
                        },
                        icon = VaultIcons.Copy,
                    )
                }
            }
        }

        val df = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }
        Text(
            stringResource(R.string.entry_timestamps, df.format(Date(note.createdAt)), df.format(Date(note.updatedAt))),
            style = MaterialTheme.typography.labelSmall.tabular(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m), modifier = Modifier.fillMaxWidth()) {
            VaultPrimaryButton(
                text = stringResource(R.string.edit),
                onClick = onEdit,
                modifier = Modifier.weight(1f),
                icon = VaultIcons.Edit,
            )
            VaultDestructiveButton(
                text = stringResource(R.string.delete),
                onClick = { confirmDelete = true },
                modifier = Modifier.weight(1f),
                icon = VaultIcons.Trash,
            )
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = MaterialTheme.vaultx.surfaceElevated,
            title = { Text(stringResource(R.string.delete_note_title)) },
            text = { Text(stringResource(R.string.delete_soft_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        scope.launch { if (vm.moveNoteToTrash(note.id)) onBack() }
                    },
                ) {
                    Text(stringResource(R.string.move_to_trash), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
