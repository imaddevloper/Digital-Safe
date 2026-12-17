package com.vaultx.app.feature.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vaultx.app.R
import com.vaultx.app.core.design.Spacing
import com.vaultx.app.core.design.vaultx
import com.vaultx.app.core.storage.AppSettings
import com.vaultx.app.domain.model.CustomCategory
import com.vaultx.app.domain.model.LoginEntry
import com.vaultx.app.domain.model.Profile
import com.vaultx.app.domain.model.SecureNote
import com.vaultx.app.domain.usecase.SecurityAudit
import com.vaultx.app.feature.vault.EntryRow

/** Home Dashboard (spec 31): never shows passwords. */
@Composable
fun HomeScreen(
    profile: Profile?,
    entries: List<LoginEntry>,
    notes: List<SecureNote>,
    customCategories: List<CustomCategory>,
    settings: AppSettings,
    onSearch: () -> Unit,
    onAdd: () -> Unit,
    onGenerate: () -> Unit,
    onBackup: () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val audit = remember(entries) { SecurityAudit.run(entries, System.currentTimeMillis()) }
    val recentlyUsed = remember(entries) {
        entries.sortedByDescending { it.lastUsedAt ?: it.updatedAt }.take(4)
    }
    val favorites = remember(entries) { entries.filter { it.isFavorite }.take(4) }
    val noBackupYet = settings.lastBackupSuccessAt == null

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.l),
        verticalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        // 1. Top greeting with VaultX mark
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            Image(painterResource(R.drawable.ic_vaultx_mark), contentDescription = null, modifier = Modifier.size(36.dp))
            Text(
                if (profile != null) stringResource(R.string.home_greeting, profile.firstName) else stringResource(R.string.nav_home),
                style = MaterialTheme.typography.headlineSmall,
            )
        }

        // 2. Prominent search action
        OutlinedCard(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onSearch),
            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Row(Modifier.padding(horizontal = Spacing.l, vertical = Spacing.m), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.search), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(R.string.home_search_hint), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // 3. Compact vault summary or empty state
        if (entries.isEmpty() && notes.isEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Text(stringResource(R.string.home_empty_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.home_empty_body), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Text(stringResource(R.string.home_total, entries.size), style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
                        Text(stringResource(R.string.home_favorites, entries.count { it.isFavorite }), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.home_notes_count, notes.size), style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.height(Spacing.xs))
                    Text(
                        text = if (audit.isClean) stringResource(R.string.home_security_clean)
                        else stringResource(R.string.home_security_issues, audit.totalIssues),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (audit.isClean) MaterialTheme.vaultx.success else MaterialTheme.vaultx.warning,
                        modifier = Modifier.clickable(onClick = onOpenSecurity),
                    )
                }
            }
        }

        // 4. Quick actions
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = onAdd, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.add_login), maxLines = 1) }
            OutlinedButton(onClick = onGenerate, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.generate_inline), maxLines = 1) }
        }
        OutlinedButton(onClick = onBackup, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.backup_create))
        }

        // 5. Recently used / updated entries
        if (recentlyUsed.isNotEmpty()) {
            Text(stringResource(R.string.home_recent), style = MaterialTheme.typography.titleMedium)
            recentlyUsed.forEach { EntryRow(it, customCategories) { onOpen(it.id) } }
        }

        // 6. Favorite entries
        if (favorites.isNotEmpty()) {
            Text(stringResource(R.string.favorites), style = MaterialTheme.typography.titleMedium)
            favorites.forEach { EntryRow(it, customCategories) { onOpen(it.id) } }
        }

        // 7. Security / backup reminder card only when relevant
        if (entries.isNotEmpty() && (noBackupYet || !audit.isClean || settings.backupFolderNeedsAttention)) {
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            ) {
                Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Text(stringResource(R.string.home_reminder_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    val msg = when {
                        settings.backupFolderNeedsAttention -> stringResource(R.string.backup_attention_needed)
                        noBackupYet -> stringResource(R.string.home_reminder_backup)
                        else -> stringResource(R.string.home_reminder_security, audit.totalIssues)
                    }
                    Text(msg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    TextButton(onClick = if (noBackupYet || settings.backupFolderNeedsAttention) onBackup else onOpenSecurity) {
                        Text(stringResource(if (noBackupYet || settings.backupFolderNeedsAttention) R.string.backup_center else R.string.nav_security))
                    }
                }
            }
        }
    }
}
