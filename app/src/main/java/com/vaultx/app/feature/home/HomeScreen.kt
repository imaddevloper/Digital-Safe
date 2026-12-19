package com.vaultx.app.feature.home

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vaultx.app.R
import com.vaultx.app.app.VaultXApplication
import com.vaultx.app.core.security.BiometricEligibility
import com.vaultx.app.core.design.*
import com.vaultx.app.core.storage.AppSettings
import com.vaultx.app.domain.model.CustomCategory
import com.vaultx.app.domain.model.LoginEntry
import com.vaultx.app.domain.model.Profile
import com.vaultx.app.domain.model.SecureNote
import com.vaultx.app.domain.usecase.SecurityAudit
import com.vaultx.app.feature.shell.AppThemeToggle
import com.vaultx.app.feature.vault.EntryRow
import java.util.Calendar

/**
 * Home dashboard. Top to bottom: greeting + theme toggle, search, vault health (or first-run setup),
 * key numbers, quick actions, backup status, recent and favorite logins.
 * Only real, local data is shown and passwords are never revealed here.
 */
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
    onOpenSettings: () -> Unit = {},
) {
    val audit = remember(entries) { SecurityAudit.run(entries, System.currentTimeMillis()) }
    val recentlyUsed = remember(entries) {
        entries.sortedByDescending { it.lastUsedAt ?: it.updatedAt }.take(4)
    }
    val favorites = remember(entries) { entries.filter { it.isFavorite }.take(4) }
    val favoriteCount = remember(entries) { entries.count { it.isFavorite } }
    val activeCount = remember(entries) { entries.count { it.deletedAt == null } }
    val healthScore = remember(audit, activeCount) {
        if (activeCount == 0) 100 else 100 * (activeCount - audit.totalIssues.coerceAtMost(activeCount)) / activeCount
    }
    val hasContent = entries.isNotEmpty() || notes.isNotEmpty()

    // The biometric step is only offered on devices that can actually enroll strong biometrics.
    val context = LocalContext.current
    val canBiometric = remember(context) {
        (context.applicationContext as VaultXApplication).biometricKeyManager.checkEligibility(context) == BiometricEligibility.ELIGIBLE
    }
    val setupLogin = hasContent
    val setupBackup = settings.lastBackupSuccessAt != null
    val setupBiometric = settings.biometricEnabled
    val setupSteps = listOfNotNull(setupLogin, setupBackup, if (canBiometric) setupBiometric else null)
    val setupDone = setupSteps.count { it }
    val setupTotal = setupSteps.size

    Column(
        Modifier
            .fillMaxSize()
            .auroraBackdrop()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.l, vertical = Spacing.l),
        verticalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        // 1. Header: logo, time-aware greeting, one-tap light/dark switch
        Row(
            modifier = Modifier.fillMaxWidth().staggeredEntrance(0),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            BrandLogoBadge(size = 46.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = greetingText(profile?.firstName),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    Icon(
                        VaultIcons.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = stringResource(R.string.home_vault_status_ready) + " · " + stringResource(R.string.home_vault_offline_badge),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            AppThemeToggle()
        }

        // 2. Search
        VaultSurfaceCard(
            modifier = Modifier.fillMaxWidth().staggeredEntrance(1),
            onClick = onSearch,
            shape = Radii.m,
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .padding(horizontal = Spacing.l, vertical = Spacing.m),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                Icon(
                    VaultIcons.Search,
                    contentDescription = stringResource(R.string.search),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    stringResource(R.string.home_search_hint),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // 3. Health hero (or first-run setup when the vault is still empty)
        if (hasContent) {
            VaultHealthHeroCard(
                score = healthScore,
                title = stringResource(R.string.home_health_title),
                statusText = if (audit.isClean) {
                    stringResource(R.string.home_security_clean)
                } else {
                    stringResource(R.string.home_security_issues, audit.totalIssues)
                },
                statusIsGood = audit.isClean,
                actionLabel = stringResource(R.string.nav_security),
                onAction = onOpenSecurity,
                modifier = Modifier.staggeredEntrance(2),
            )
        }
        if (setupDone < setupTotal) {
            SetupChecklistCard(
                done = setupDone,
                total = setupTotal,
                showBiometric = canBiometric,
                loginDone = setupLogin,
                backupDone = setupBackup,
                biometricDone = setupBiometric,
                onAddLogin = onAdd,
                onBackup = onBackup,
                onBiometric = onOpenSettings,
                modifier = Modifier.staggeredEntrance(3),
            )
        }

        // 4. Key numbers
        if (hasContent) {
            Column(Modifier.staggeredEntrance(3), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                VaultSectionHeader(title = stringResource(R.string.home_overview))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    MetricTile(
                        count = entries.size,
                        label = stringResource(R.string.home_metric_logins),
                        icon = VaultIcons.Vault,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenVault,
                    )
                    MetricTile(
                        count = notes.size,
                        label = stringResource(R.string.home_metric_notes),
                        icon = VaultIcons.Note,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenVault,
                    )
                    MetricTile(
                        count = favoriteCount,
                        label = stringResource(R.string.home_metric_favorites),
                        icon = VaultIcons.FavoriteFilled,
                        tint = MaterialTheme.vaultx.favorite,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenVault,
                    )
                    MetricTile(
                        count = audit.weak.size,
                        label = stringResource(R.string.home_stat_weak),
                        icon = VaultIcons.Warning,
                        tint = if (audit.weak.isEmpty()) MaterialTheme.vaultx.success else MaterialTheme.vaultx.warning,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenSecurity,
                    )
                }
            }
        }

        // 5. Quick actions
        Column(Modifier.staggeredEntrance(4), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            VaultSectionHeader(title = stringResource(R.string.home_quick_actions))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                VaultShortcutTile(
                    icon = VaultIcons.Add,
                    label = stringResource(R.string.add_login),
                    onClick = onAdd,
                    modifier = Modifier.weight(1f),
                )
                VaultShortcutTile(
                    icon = VaultIcons.Key,
                    label = stringResource(R.string.generate_inline),
                    onClick = onGenerate,
                    modifier = Modifier.weight(1f),
                )
                VaultShortcutTile(
                    icon = VaultIcons.Backup,
                    label = stringResource(R.string.settings_backup_section),
                    onClick = onBackup,
                    modifier = Modifier.weight(1f),
                )
                VaultShortcutTile(
                    icon = VaultIcons.Security,
                    label = stringResource(R.string.nav_security),
                    onClick = onOpenSecurity,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 6. Backup status
        BackupStatusCard(settings = settings, onBackup = onBackup, modifier = Modifier.staggeredEntrance(5))

        // 7. Recently used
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

        // 8. Favorites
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

        Spacer(Modifier.height(Spacing.s))
    }
}

@Composable
private fun greetingText(firstName: String?): String {
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val named = !firstName.isNullOrBlank()
    return when {
        hour < 12 -> if (named) stringResource(R.string.home_greeting_morning, firstName!!) else stringResource(R.string.home_greeting_morning_plain)
        hour < 18 -> if (named) stringResource(R.string.home_greeting_afternoon, firstName!!) else stringResource(R.string.home_greeting_afternoon_plain)
        else -> if (named) stringResource(R.string.home_greeting_evening, firstName!!) else stringResource(R.string.home_greeting_evening_plain)
    }
}

@Composable
private fun SetupChecklistCard(
    done: Int,
    total: Int,
    showBiometric: Boolean,
    loginDone: Boolean,
    backupDone: Boolean,
    biometricDone: Boolean,
    onAddLogin: () -> Unit,
    onBackup: () -> Unit,
    onBiometric: () -> Unit,
    modifier: Modifier = Modifier,
) {
    VaultSurfaceCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                TranslucentIconWell(icon = VaultIcons.Vault, size = 44.dp, iconSize = 22.dp)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.home_setup_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.home_setup_progress, done, total),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            LinearProgressIndicator(
                progress = { done.toFloat() / total },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(Radii.full),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
            )
            SetupStep(stringResource(R.string.home_setup_login), loginDone, onAddLogin)
            SetupStep(stringResource(R.string.home_setup_backup), backupDone, onBackup)
            if (showBiometric) SetupStep(stringResource(R.string.home_setup_biometric), biometricDone, onBiometric)
        }
    }
}

@Composable
private fun SetupStep(label: String, done: Boolean, onClick: () -> Unit) {
    val success = MaterialTheme.vaultx.success
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(Radii.s)
            .then(if (done) Modifier else Modifier.clickable(onClick = onClick))
            .padding(vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Box(
            Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(if (done) success else Color.Transparent)
                .border(1.5.dp, if (done) success else MaterialTheme.colorScheme.outline, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (done) {
                Icon(VaultIcons.Check, contentDescription = null, tint = MaterialTheme.colorScheme.surface, modifier = Modifier.size(14.dp))
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (!done) {
            Icon(
                VaultIcons.ChevronEnd,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun BackupStatusCard(settings: AppSettings, onBackup: () -> Unit, modifier: Modifier = Modifier) {
    val last = settings.lastBackupSuccessAt
    val attention = settings.backupFolderNeedsAttention
    val statusText = when {
        attention -> stringResource(R.string.backup_attention_needed)
        last == null -> stringResource(R.string.home_backup_never)
        else -> stringResource(
            R.string.home_backup_last,
            DateUtils.getRelativeTimeSpanString(last, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString(),
        )
    }
    val tint = when {
        attention -> MaterialTheme.colorScheme.error
        last == null -> MaterialTheme.vaultx.warning
        else -> MaterialTheme.vaultx.success
    }
    VaultSurfaceCard(modifier.fillMaxWidth(), onClick = onBackup) {
        Row(
            Modifier.padding(Spacing.l),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            TranslucentIconWell(icon = VaultIcons.Backup, tint = tint, size = 44.dp, iconSize = 22.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.home_backup_title), style = MaterialTheme.typography.titleMedium)
                Text(statusText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                text = stringResource(R.string.home_backup_action),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun MetricTile(
    count: Int,
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    VaultSurfaceCard(modifier = modifier, onClick = onClick, shape = Radii.m) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.m, vertical = Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Text(
                text = animatedCount(count).toString(),
                style = MaterialTheme.typography.titleLarge.tabular(),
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
