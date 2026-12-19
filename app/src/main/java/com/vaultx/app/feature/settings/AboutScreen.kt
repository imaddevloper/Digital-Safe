package com.vaultx.app.feature.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.vaultx.app.BuildConfig
import com.vaultx.app.R
import com.vaultx.app.core.design.*

/** About, Privacy, Security Limitations, and Open-Source Licenses. */
@Composable
fun AboutScreen(onBack: () -> Unit) {
    var showLicenses by remember { mutableStateOf(false) }

    FormScaffold(stringResource(R.string.about_title), onBack = onBack, inShell = true) {
        VaultSurfaceCard(Modifier.fillMaxWidth()) {
            Row(
                Modifier.padding(Spacing.l),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                BrandLogoBadge(size = 52.dp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                    Text(
                        stringResource(R.string.about_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                        style = MaterialTheme.typography.bodyMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        VaultSurfaceCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    TranslucentIconWell(icon = VaultIcons.Security, size = 34.dp, iconSize = 18.dp)
                    Text(stringResource(R.string.about_privacy_title), style = MaterialTheme.typography.titleMedium)
                }
                Text(stringResource(R.string.about_privacy_body), style = MaterialTheme.typography.bodyMedium)
            }
        }

        VaultSurfaceCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    TranslucentIconWell(icon = VaultIcons.Warning, tint = MaterialTheme.vaultx.warning, size = 34.dp, iconSize = 18.dp)
                    Text(stringResource(R.string.about_limits_title), style = MaterialTheme.typography.titleMedium)
                }
                Text(stringResource(R.string.about_limits_body), style = MaterialTheme.typography.bodyMedium)
            }
        }

        VaultSecondaryButton(
            text = stringResource(R.string.about_licenses),
            onClick = { showLicenses = true },
            modifier = Modifier.fillMaxWidth(),
            icon = VaultIcons.Info,
        )
    }

    if (showLicenses) {
        AlertDialog(
            onDismissRequest = { showLicenses = false },
            containerColor = MaterialTheme.vaultx.surfaceElevated,
            title = { Text(stringResource(R.string.about_licenses)) },
            text = {
                Text(
                    "• Kotlin & kotlinx.coroutines (Apache 2.0)\n" +
                        "• AndroidX Core, AppCompat, Compose, Navigation, Biometric, WorkManager, DataStore (Apache 2.0)\n" +
                        "• argon2kt / Argon2 Reference Implementation (MIT / CC0 / Apache 2.0)",
                    style = MaterialTheme.typography.bodyMedium.merge(TextStyle(textDirection = TextDirection.Ltr)),
                )
            },
            confirmButton = { TextButton(onClick = { showLicenses = false }) { Text(stringResource(R.string.done)) } },
        )
    }
}
