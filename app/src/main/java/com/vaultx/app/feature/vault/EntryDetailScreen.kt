package com.vaultx.app.feature.vault

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vaultx.app.R
import com.vaultx.app.app.VaultXApplication
import com.vaultx.app.core.clipboard.ClipboardHelper
import com.vaultx.app.core.design.*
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
    var copiedBanner by remember { mutableStateOf<String?>(null) }

    // Re-hide after 30 seconds; leaving the screen drops this state anyway.
    LaunchedEffect(revealed) { if (revealed) { delay(30_000); revealed = false } }
    LaunchedEffect(copiedBanner) { if (copiedBanner != null) { delay(2_200); copiedBanner = null } }

    if (entry == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    fun copy(value: String, labelRes: Int, markUsed: Boolean = false) {
        val clearMs = settings.clipboardClearSeconds * 1000L
        ClipboardHelper.copySensitive(context, value, clearMs)
        copiedBanner = context.getString(R.string.copied, context.getString(labelRes))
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

    FormScaffold(
        title = entry.title,
        onBack = onBack,
        inShell = true,
        actions = {
            IconButton(onClick = { scope.launch { vm.setFavorite(entry.id, !entry.isFavorite) } }) {
                Icon(
                    imageVector = if (entry.isFavorite) VaultIcons.FavoriteFilled else VaultIcons.Favorite,
                    contentDescription = stringResource(R.string.favorite_toggle),
                    tint = if (entry.isFavorite) MaterialTheme.vaultx.favorite else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    ) {
        // Identity Header
        VaultSurfaceCard(Modifier.fillMaxWidth()) {
            Row(
                Modifier.padding(Spacing.l),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                Box(
                    Modifier
                        .size(52.dp)
                        .clip(Radii.m)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        entry.title.firstOrNull()?.uppercase() ?: "?",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Text(entry.title, style = MaterialTheme.typography.titleLarge)
                    Surface(shape = Radii.xs, color = MaterialTheme.colorScheme.surfaceVariant) {
                        Text(
                            text = categoryDisplayName(entry.categoryId, customCategories),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = Spacing.s, vertical = 3.dp),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = copiedBanner != null, enter = fadeIn(), exit = fadeOut()) {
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
                    Text(copiedBanner.orEmpty(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.vaultx.success)
                }
            }
        }

        // Credentials Group
        val hasPrimaryFields = entry.username.isNotEmpty() || entry.email.isNotEmpty() ||
            entry.password.isNotEmpty() || entry.websiteUrl.isNotEmpty()

        if (hasPrimaryFields) {
            VaultSurfaceCard(Modifier.fillMaxWidth()) {
                var needsDivider = false
                if (entry.username.isNotEmpty()) {
                    FieldRow(R.string.username, entry.username, onCopy = { copy(entry.username, R.string.username) })
                    needsDivider = true
                }
                if (entry.email.isNotEmpty()) {
                    if (needsDivider) VaultHairlineDivider()
                    FieldRow(R.string.email, entry.email, onCopy = { copy(entry.email, R.string.email) })
                    needsDivider = true
                }
                if (entry.password.isNotEmpty()) {
                    if (needsDivider) VaultHairlineDivider()
                    FieldRow(
                        labelRes = R.string.password,
                        value = if (revealed) entry.password else "\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022",
                        onCopy = { copy(entry.password, R.string.password, markUsed = true) },
                        secret = true,
                        monospace = revealed,
                        extra = {
                            IconButton(onClick = { revealed = !revealed }) {
                                Icon(
                                    imageVector = if (revealed) VaultIcons.EyeOff else VaultIcons.Eye,
                                    contentDescription = stringResource(if (revealed) R.string.hide else R.string.show),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
                    )
                    needsDivider = true
                }
                if (entry.websiteUrl.isNotEmpty()) {
                    if (needsDivider) VaultHairlineDivider()
                    FieldRow(
                        labelRes = R.string.website,
                        value = entry.websiteUrl,
                        onCopy = { copy(entry.websiteUrl, R.string.website) },
                        extra = {
                            if (UrlValidator.safeBrowserUriString(entry.websiteUrl) != null) {
                                IconButton(onClick = { openWebsite(entry.websiteUrl) }) {
                                    Icon(
                                        VaultIcons.OpenInNew,
                                        contentDescription = stringResource(R.string.open_url),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        },
                    )
                }
            }
        }

        // Secondary Group (Tags & Notes)
        if (entry.tags.isNotEmpty() || entry.notes.isNotEmpty()) {
            VaultSurfaceCard(Modifier.fillMaxWidth()) {
                if (entry.tags.isNotEmpty()) {
                    FieldRow(R.string.tags_label, entry.tags.joinToString(", "), ltr = false)
                    if (entry.notes.isNotEmpty()) VaultHairlineDivider()
                }
                if (entry.notes.isNotEmpty()) {
                    FieldRow(R.string.notes, entry.notes, ltr = false)
                }
            }
        }

        val df = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }
        Text(
            stringResource(R.string.entry_timestamps, df.format(Date(entry.createdAt)), df.format(Date(entry.updatedAt))),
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
    monospace: Boolean = false,
    extra: @Composable () -> Unit = {},
) {
    val label = stringResource(labelRes)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            // Revealed passwords are never announced by TalkBack: semantics expose only the label.
            val baseStyle = if (monospace) MaterialTheme.typography.bodyLarge.copy(fontFamily = MonoFont) else MaterialTheme.typography.bodyLarge
            Text(
                text = value,
                style = baseStyle.merge(if (ltr) TextStyle(textDirection = TextDirection.Ltr) else TextStyle()),
                modifier = if (secret) Modifier.clearAndSetSemantics { contentDescription = label } else Modifier,
            )
        }
        extra()
        if (onCopy != null) {
            IconButton(onClick = onCopy) {
                Icon(
                    VaultIcons.Copy,
                    contentDescription = stringResource(R.string.copy),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
