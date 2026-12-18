package com.vaultx.app.feature.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vaultx.app.R
import com.vaultx.app.core.design.*
import com.vaultx.app.core.storage.AppSettings
import com.vaultx.app.domain.model.CustomCategory
import com.vaultx.app.domain.model.LoginEntry
import com.vaultx.app.domain.model.Profile
import com.vaultx.app.domain.model.SecureNote
import com.vaultx.app.domain.usecase.SecurityAudit
import com.vaultx.app.feature.vault.EntryRow

/** Home Dashboard: structured, real-data metrics only, never reveals passwords. */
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
    onOpenVault: () -> Unit = onSearch,
    onOpen: (String) -> Unit,
) {
    val audit = remember(entries) { SecurityAudit.run(entries, System.currentTimeMillis()) }
    val recentlyUsed = remember(entries) {
        entries.sortedByDescending { it.lastUsedAt ?: it.updatedAt }.take(4)
    }
    val favorites = remember(entries) { entries.filter { it.isFavorite }.take(4) }
    val favoriteCount = remember(entries) { entries.count { it.isFavorite } }
    val noBackupYet = settings.lastBackupSuccessAt == null

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.l, vertical = Spacing.l),
        verticalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        // 1. Branded dashboard header: clear hierarchy without exposing vault contents.
        VaultSurfaceCard(
            modifier = Modifier.fillMaxWidth(),
            shape = Radii.l,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.m),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                BrandLogoBadge(size = 48.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (profile != null) {
                            stringResource(R.string.home_greeting, profile.firstName)
                        } else {
                            stringResource(R.string.nav_home)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.home_vault_status_ready),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = Radii.full,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Row(
                        Modifier.padding(horizontal = Spacing.s, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    ) {
                        Icon(
                            VaultIcons.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            stringResource(R.string.home_vault_offline_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // 2. Search bar trigger
        VaultSurfaceCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = onSearch,
            shape = Radii.m,
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .padding(horizontal = Spacing.m, vertical = Spacing.m),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                TranslucentIconWell(
                    icon = VaultIcons.Search,
                    tint = MaterialTheme.colorScheme.primary,
                    size = 36.dp,
                    iconSize = 18.dp,
                    contentDescription = stringResource(R.string.search),
                )
                Text(
                    stringResource(R.string.home_search_hint),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    VaultIcons.ChevronEnd,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // 3. Summary metrics or intentional empty state
        if (entries.isEmpty() && notes.isEmpty()) {
            VaultEmptyState(
                icon = VaultIcons.Vault,
                title = stringResource(R.string.home_empty_title),
                body = stringResource(R.string.home_empty_body),
                actionLabel = stringResource(R.string.add_login),
                onAction = onAdd,
            )
        } else {
            VaultSurfaceCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                    ) {
                        DashboardMetricTile(
                            count = entries.size,
                            label = stringResource(R.string.home_metric_logins),
                            icon = VaultIcons.Vault,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenVault,
                        )
                        DashboardMetricTile(
                            count = notes.size,
                            label = stringResource(R.string.home_metric_notes),
                            icon = VaultIcons.Note,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenVault,
                        )
                        DashboardMetricTile(
                            count = favoriteCount,
                            label = stringResource(R.string.home_metric_favorites),
                            icon = VaultIcons.FavoriteFilled,
                            tint = MaterialTheme.vaultx.favorite,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenVault,
                        )
                    }

                    VaultHairlineDivider()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = Spacing.xxs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = if (audit.isClean) VaultIcons.Security else VaultIcons.Warning,
                                contentDescription = null,
                                tint = if (audit.isClean) MaterialTheme.vaultx.success else MaterialTheme.vaultx.warning,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (audit.isClean) {
                                    stringResource(R.string.home_security_clean)
                                } else {
                                    stringResource(R.string.home_security_issues, audit.totalIssues)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (audit.isClean) MaterialTheme.vaultx.success else MaterialTheme.vaultx.warning,
                            )
                        }
                        TextButton(
                            onClick = onOpenSecurity,
                            contentPadding = PaddingValues(horizontal = Spacing.s, vertical = Spacing.xs),
                        ) {
                            Text(stringResource(R.string.nav_security), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // 4. Quick actions
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            VaultSectionHeader(title = stringResource(R.string.home_quick_actions))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                QuickActionTile(
                    icon = VaultIcons.Add,
                    label = stringResource(R.string.add_login),
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = onAdd,
                    modifier = Modifier.weight(1f),
                )
                QuickActionTile(
                    icon = VaultIcons.Key,
                    label = stringResource(R.string.generate_inline),
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = onGenerate,
                    modifier = Modifier.weight(1f),
                )
                QuickActionTile(
                    icon = VaultIcons.Backup,
                    label = stringResource(R.string.settings_backup_section),
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = onBackup,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 5. Contextual reminder card only when actionable
        if (entries.isNotEmpty() && (noBackupYet || !audit.isClean || settings.backupFolderNeedsAttention)) {
            val isAttention = settings.backupFolderNeedsAttention
            val isBackup = noBackupYet || isAttention
            VaultSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = if (isAttention) MaterialTheme.vaultx.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                borderColor = (if (isAttention) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary).copy(alpha = 0.3f),
            ) {
                Row(
                    Modifier.padding(Spacing.l),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.m),
                ) {
                    TranslucentIconWell(
                        icon = if (isBackup) VaultIcons.Backup else VaultIcons.Security,
                        tint = if (isAttention) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        size = 42.dp,
                        iconSize = 20.dp,
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Text(
                            stringResource(R.string.home_reminder_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        val msg = when {
                            settings.backupFolderNeedsAttention -> stringResource(R.string.backup_attention_needed)
                            noBackupYet -> stringResource(R.string.home_reminder_backup)
                            else -> stringResource(R.string.home_reminder_security, audit.totalIssues)
                        }
                        Text(
                            msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = if (isBackup) onBackup else onOpenSecurity) {
                        Text(
                            stringResource(if (isBackup) R.string.backup_center else R.string.nav_security),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // 6. Recently used entries
        if (recentlyUsed.isNotEmpty()) {
            VaultSectionHeader(
                title = stringResource(R.string.home_recent),
                actionLabel = stringResource(R.string.home_view_all),
                onAction = onOpenVault,
            )
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                recentlyUsed.forEach { EntryRow(it, customCategories) { onOpen(it.id) } }
            }
        }

        // 7. Favorite entries
        if (favorites.isNotEmpty()) {
            VaultSectionHeader(
                title = stringResource(R.string.favorites),
                actionLabel = stringResource(R.string.home_view_all),
                onAction = onOpenVault,
            )
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                favorites.forEach { EntryRow(it, customCategories) { onOpen(it.id) } }
            }
        }
    }
}

@Composable
private fun DashboardMetricTile(
    count: Int,
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    VaultSurfaceCard(
        modifier = modifier,
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
        shape = Radii.m,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            TranslucentIconWell(
                icon = icon,
                tint = tint,
                size = 34.dp,
                iconSize = 17.dp,
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineSmall.tabular(),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    VaultSurfaceCard(
        modifier = modifier,
        onClick = onClick,
        shape = Radii.m,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 100.dp)
                .padding(Spacing.m),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.CenterVertically),
        ) {
            TranslucentIconWell(icon = icon, tint = tint, size = 42.dp, iconSize = 20.dp)
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}
