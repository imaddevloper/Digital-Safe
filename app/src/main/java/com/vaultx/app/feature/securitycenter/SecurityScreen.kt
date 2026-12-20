package com.vaultx.app.feature.securitycenter

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vaultx.app.R
import com.vaultx.app.core.design.*
import com.vaultx.app.domain.model.LoginEntry
import com.vaultx.app.domain.usecase.AuditEntryRef
import com.vaultx.app.domain.usecase.SecurityAudit

/** Runs strictly locally in memory. Never claims the vault or device is "fully secure". */
@Composable
fun SecurityScreen(entries: List<LoginEntry>, onOpen: (String) -> Unit) {
    val report = remember(entries) { SecurityAudit.run(entries, System.currentTimeMillis()) }
    val reusedDistinct = remember(report) { report.reused.flatten().distinctBy { it.id } }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.l, vertical = Spacing.l),
        verticalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(stringResource(R.string.security_title), style = MaterialTheme.typography.headlineSmall)
            Text(
                stringResource(R.string.audit_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (entries.isEmpty()) {
            VaultEmptyState(
                icon = VaultIcons.Security,
                title = stringResource(R.string.security_empty_title),
                body = stringResource(R.string.security_empty_body),
            )
            return@Column
        }

        // Overview summary card
        val clean = report.isClean
        val statusColor = if (clean) MaterialTheme.vaultx.success else MaterialTheme.vaultx.warning
        val statusContainer = if (clean) MaterialTheme.vaultx.successContainer else MaterialTheme.vaultx.warningContainer
        VaultSurfaceCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = statusContainer,
            borderColor = statusColor.copy(alpha = 0.35f),
        ) {
            Row(
                Modifier.padding(Spacing.l),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                TranslucentIconWell(
                    icon = if (clean) VaultIcons.Security else VaultIcons.Warning,
                    tint = statusColor,
                    size = 48.dp,
                    iconSize = 24.dp,
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Text(
                        text = if (clean) {
                            stringResource(R.string.security_overview_clean)
                        } else {
                            stringResource(R.string.home_security_issues, report.totalIssues)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(
                            if (clean) R.string.security_overview_clean_body
                            else R.string.security_overview_issues_body,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        AuditFindingSection(
            titleRes = R.string.audit_weak,
            descRes = R.string.audit_weak_desc,
            items = report.weak,
            accentColor = MaterialTheme.colorScheme.error,
            onOpen = onOpen,
        )
        AuditFindingSection(
            titleRes = R.string.audit_short,
            descRes = R.string.audit_short_desc,
            items = report.short,
            accentColor = MaterialTheme.vaultx.warning,
            onOpen = onOpen,
        )
        AuditFindingSection(
            titleRes = R.string.audit_reused,
            descRes = R.string.audit_reused_desc,
            items = reusedDistinct,
            accentColor = MaterialTheme.vaultx.warning,
            onOpen = onOpen,
        )
        AuditFindingSection(
            titleRes = R.string.audit_old,
            descRes = R.string.audit_old_desc,
            items = report.old,
            accentColor = MaterialTheme.vaultx.warning,
            onOpen = onOpen,
        )
        AuditFindingSection(
            titleRes = R.string.audit_empty,
            descRes = R.string.audit_empty_desc,
            items = report.missingPassword,
            accentColor = MaterialTheme.colorScheme.error,
            icon = VaultIcons.Lock,
            onOpen = onOpen,
        )
        AuditFindingSection(
            titleRes = R.string.audit_missing_details,
            descRes = R.string.audit_missing_details_desc,
            items = report.missingDetails,
            accentColor = MaterialTheme.colorScheme.primary,
            icon = VaultIcons.Info,
            onOpen = onOpen,
            defaultExpanded = false,
        )
        AuditFindingSection(
            titleRes = R.string.audit_unassociated,
            descRes = R.string.audit_unassociated_desc,
            items = report.unassociated,
            accentColor = MaterialTheme.colorScheme.primary,
            icon = VaultIcons.Info,
            onOpen = onOpen,
            defaultExpanded = false,
        )
    }
}

@Composable
private fun AuditFindingSection(
    titleRes: Int,
    descRes: Int,
    items: List<AuditEntryRef>,
    accentColor: Color,
    onOpen: (String) -> Unit,
    icon: ImageVector = VaultIcons.Warning,
    defaultExpanded: Boolean = true,
) {
    if (items.isEmpty()) return
    var expanded by remember { mutableStateOf(defaultExpanded) }

    VaultSurfaceCard(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(Spacing.l),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            TranslucentIconWell(
                icon = icon,
                tint = accentColor,
                size = 38.dp,
                iconSize = 19.dp,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(titleRes), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(descRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(shape = Radii.full, color = accentColor.copy(alpha = 0.14f)) {
                Text(
                    text = items.size.toString(),
                    style = MaterialTheme.typography.labelLarge.tabular(),
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = Spacing.m, vertical = Spacing.xs),
                )
            }
            Icon(
                imageVector = if (expanded) VaultIcons.ArrowUp else VaultIcons.ArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column {
                items.forEach { entry ->
                    VaultHairlineDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpen(entry.id) }
                            .padding(horizontal = Spacing.l, vertical = Spacing.m),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                entry.title,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val sub = entry.accountLabel
                            if (sub.isNotEmpty()) {
                                Text(
                                    sub,
                                    style = MaterialTheme.typography.bodySmall.merge(TextStyle(textDirection = TextDirection.Ltr)),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Icon(
                            VaultIcons.ChevronEnd,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}
