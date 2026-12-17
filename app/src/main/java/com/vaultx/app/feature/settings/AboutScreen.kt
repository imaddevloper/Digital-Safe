package com.vaultx.app.feature.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.vaultx.app.BuildConfig
import com.vaultx.app.R
import com.vaultx.app.core.design.FormScaffold
import com.vaultx.app.core.design.Spacing

/** About, Privacy, Security Limitations, and Open-Source Licenses (spec 42.5, 49.2). */
@Composable
fun AboutScreen(onBack: () -> Unit) {
    var showLicenses by remember { mutableStateOf(false) }

    FormScaffold(stringResource(R.string.about_title), onBack = onBack, inShell = true) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.about_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Text(stringResource(R.string.about_privacy_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.about_privacy_body), style = MaterialTheme.typography.bodyMedium)
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Text(stringResource(R.string.about_limits_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.about_limits_body), style = MaterialTheme.typography.bodyMedium)
            }
        }

        OutlinedButton(onClick = { showLicenses = true }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.about_licenses))
        }
    }

    if (showLicenses) {
        AlertDialog(
            onDismissRequest = { showLicenses = false },
            title = { Text(stringResource(R.string.about_licenses)) },
            text = {
                Text(
                    "• Kotlin & kotlinx.coroutines (Apache 2.0)\n" +
                        "• AndroidX Core, AppCompat, Compose, Navigation, Biometric, WorkManager, DataStore (Apache 2.0)\n" +
                        "• argon2kt / Argon2 Reference Implementation (MIT / CC0 / Apache 2.0)",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = { TextButton(onClick = { showLicenses = false }) { Text(stringResource(R.string.done)) } },
        )
    }
}
