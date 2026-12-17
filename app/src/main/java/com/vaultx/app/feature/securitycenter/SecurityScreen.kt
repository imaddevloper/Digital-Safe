package com.vaultx.app.feature.securitycenter

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.vaultx.app.R
import com.vaultx.app.core.design.Spacing
import com.vaultx.app.core.design.vaultx
import com.vaultx.app.domain.model.LoginEntry
import com.vaultx.app.domain.usecase.SecurityAudit

/** Runs only locally, in memory (spec 37). Tone is informative, never alarming. */
@Composable
fun SecurityScreen(entries: List<LoginEntry>, onOpen: (String) -> Unit) {
    val report = remember(entries) { SecurityAudit.run(entries, System.currentTimeMillis()) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.l),
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Text(stringResource(R.string.security_title), style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(R.string.audit_note), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(
                    if (report.isClean) stringResource(R.string.audit_ok)
                    else stringResource(R.string.home_security_issues, report.totalIssues),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (report.isClean) MaterialTheme.vaultx.success else MaterialTheme.vaultx.warning,
                )
                if (!report.isClean) {
                    Text(stringResource(R.string.audit_suggestion), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Section(R.string.audit_weak, report.weak, onOpen)
        Section(R.string.audit_reused, report.reused.flatten().distinctBy { it.id }, onOpen)
        Section(R.string.audit_old, report.old, onOpen)
        Section(R.string.audit_empty, report.missingPassword, onOpen)
        Section(R.string.audit_missing_details, report.missingDetails, onOpen)
    }
}

@Composable
private fun Section(titleRes: Int, items: List<LoginEntry>, onOpen: (String) -> Unit) {
    if (items.isEmpty()) return
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Text("${stringResource(titleRes)} (${items.size})", style = MaterialTheme.typography.titleMedium)
            items.forEach { e ->
                Text(
                    e.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth().clickable { onOpen(e.id) }.padding(vertical = Spacing.xs),
                )
            }
        }
    }
}
