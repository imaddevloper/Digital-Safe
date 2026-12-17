package com.vaultx.app.feature.vault

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vaultx.app.R
import com.vaultx.app.app.VaultXApplication
import com.vaultx.app.core.clipboard.ClipboardHelper
import com.vaultx.app.core.design.FormScaffold
import com.vaultx.app.core.design.Spacing
import com.vaultx.app.core.design.vaultx
import com.vaultx.app.core.security.UrlValidator
import com.vaultx.app.core.storage.AppSettings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable
fun EntryDetailScreen(vm: VaultViewModel, entryId: String, onEdit: () -> Unit, onBack: () -> Unit) {
    val entries by vm.entries.collectAsStateWithLifecycle()
    val customCategories by vm.customCategories.collectAsStateWithLifecycle()
    val entry = entries.firstOrNull { it.id == entryId }
    val context = LocalContext.current
    val app = context.applicationContext as VaultXApplication
    val settings by app.preferences.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val scope = rememberCoroutineScope()
    var revealed by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    // Re-hide after a short interval (spec 34.2); leaving the screen drops this state anyway.
    LaunchedEffect(revealed) { if (revealed) { delay(30_000); revealed = false } }
    if (entry == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    fun copy(value: String, labelRes: Int, markUsed: Boolean = false) {
        val clearMs = settings.clipboardClearSeconds * 1000L
        ClipboardHelper.copySensitive(context, value, clearMs)
        Toast.makeText(context, context.getString(R.string.copied, context.getString(labelRes)), Toast.LENGTH_SHORT).show()
        if (markUsed) scope.launch { vm.markUsed(entry.id) }
    }

    fun openWebsite(rawUrl: String) {
        val safeUrl = UrlValidator.safeBrowserUriString(rawUrl)
        if (safeUrl == null) {
            Toast.makeText(context, context.getString(R.string.error_invalid_url), Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
            }
            context.startActivity(intent)
            scope.launch { vm.markUsed(entry.id) }
        }.onFailure {
            Toast.makeText(context, context.getString(R.string.error_no_browser), Toast.LENGTH_SHORT).show()
        }
    }

    FormScaffold(entry.title, onBack = onBack, inShell = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                categoryDisplayName(entry.categoryId, customCategories),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { scope.launch { vm.setFavorite(entry.id, !entry.isFavorite) } }) {
                Icon(
                    if (entry.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = stringResource(R.string.favorite_toggle),
                    tint = if (entry.isFavorite) MaterialTheme.vaultx.favorite else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (entry.username.isNotEmpty()) FieldRow(R.string.username, entry.username, onCopy = { copy(entry.username, R.string.username) })
        if (entry.email.isNotEmpty()) FieldRow(R.string.email, entry.email, onCopy = { copy(entry.email, R.string.email) })
        if (entry.password.isNotEmpty()) {
            FieldRow(
                R.string.password,
                if (revealed) entry.password else "\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022",
                onCopy = { copy(entry.password, R.string.password, markUsed = true) },
                secret = true,
                extra = { TextButton(onClick = { revealed = !revealed }) { Text(stringResource(if (revealed) R.string.hide else R.string.show)) } },
            )
        }
        if (entry.websiteUrl.isNotEmpty()) {
            FieldRow(
                R.string.website,
                entry.websiteUrl,
                onCopy = { copy(entry.websiteUrl, R.string.website) },
                extra = {
                    if (UrlValidator.safeBrowserUriString(entry.websiteUrl) != null) {
                        TextButton(onClick = { openWebsite(entry.websiteUrl) }) { Text(stringResource(R.string.open_url)) }
                    }
                },
            )
        }
        if (entry.tags.isNotEmpty()) {
            FieldRow(R.string.tags_label, entry.tags.joinToString(", "), ltr = false)
        }
        if (entry.notes.isNotEmpty()) FieldRow(R.string.notes, entry.notes, ltr = false)

        val df = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }
        Text(
            stringResource(R.string.entry_timestamps, df.format(Date(entry.createdAt)), df.format(Date(entry.updatedAt))),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            Button(onClick = onEdit, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.edit)) }
            OutlinedButton(
                onClick = { confirmDelete = true },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text(stringResource(R.string.delete))
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_title)) },
            text = { Text(stringResource(R.string.delete_soft_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        scope.launch { if (vm.moveToTrash(entry.id)) onBack() }
                    },
                ) {
                    Text(stringResource(R.string.move_to_trash), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun FieldRow(
    labelRes: Int,
    value: String,
    onCopy: (() -> Unit)? = null,
    ltr: Boolean = true,
    secret: Boolean = false,
    extra: @Composable () -> Unit = {},
) {
    val label = stringResource(labelRes)
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.padding(Spacing.m), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                // A revealed password is never announced by TalkBack (spec 34.2): semantics expose only the label.
                Text(
                    value,
                    style = MaterialTheme.typography.bodyLarge.merge(if (ltr) TextStyle(textDirection = TextDirection.Ltr) else TextStyle()),
                    modifier = if (secret) Modifier.clearAndSetSemantics { contentDescription = label } else Modifier,
                )
            }
            extra()
            if (onCopy != null) TextButton(onClick = onCopy) { Text(stringResource(R.string.copy)) }
        }
    }
}
