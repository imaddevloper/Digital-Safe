package com.vaultx.app.feature.settings

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vaultx.app.R
import com.vaultx.app.app.VaultXApplication
import com.vaultx.app.core.design.LanguageSwitcher
import com.vaultx.app.core.design.SecretField
import com.vaultx.app.core.design.Spacing
import com.vaultx.app.core.security.BiometricEligibility
import com.vaultx.app.core.storage.AppSettings
import com.vaultx.app.core.storage.AutoLockTimeout
import com.vaultx.app.core.storage.ThemeMode
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    onOpenBackup: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenChangePassword: () -> Unit,
    onOpenAbout: () -> Unit,
    onLockNow: () -> Unit,
    onVaultWiped: () -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as VaultXApplication
    val settings by app.preferences.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val scope = rememberCoroutineScope()

    val eligibility = remember(context) { app.biometricKeyManager.checkEligibility(context) }
    var showWipeDialog by remember { mutableStateOf(false) }
    var wipePassword by remember { mutableStateOf("") }
    var wipeError by remember { mutableStateOf(false) }
    var wiping by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.l),
        verticalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineSmall)

        // 1. Appearance (spec 42.1)
        Text(stringResource(R.string.settings_appearance), style = MaterialTheme.typography.titleMedium)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Text(stringResource(R.string.theme_title), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { scope.launch { app.preferences.setThemeMode(mode) } },
                            label = {
                                Text(
                                    stringResource(
                                        when (mode) {
                                            ThemeMode.SYSTEM -> R.string.theme_system
                                            ThemeMode.LIGHT -> R.string.theme_light
                                            ThemeMode.DARK -> R.string.theme_dark
                                        },
                                    ),
                                )
                            },
                        )
                    }
                }
                LanguageSwitcher()
            }
        }

        // 2. Security (spec 42.2)
        Text(stringResource(R.string.nav_security), style = MaterialTheme.typography.titleMedium)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.biometric_unlock), style = MaterialTheme.typography.titleSmall)
                        Text(
                            stringResource(
                                when (eligibility) {
                                    BiometricEligibility.ELIGIBLE -> R.string.biometric_eligible_note
                                    BiometricEligibility.NONE_ENROLLED -> R.string.biometric_none_enrolled
                                    BiometricEligibility.WEAK_OR_UNSUPPORTED -> R.string.biometric_weak_or_unsupported
                                    BiometricEligibility.UNAVAILABLE -> R.string.biometric_unavailable_hardware
                                },
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = settings.biometricEnabled && app.biometricKeyManager.isEnrolled(),
                        enabled = eligibility == BiometricEligibility.ELIGIBLE,
                        onCheckedChange = { enable ->
                            if (!enable) {
                                app.biometricKeyManager.clearEnrollment()
                                scope.launch { app.preferences.setBiometricEnabled(false) }
                            } else {
                                val activity = context as? FragmentActivity
                                val cipher = app.biometricKeyManager.prepareEncryptCipher()
                                if (activity != null && cipher != null) {
                                    app.biometricKeyManager.showPrompt(
                                        activity = activity,
                                        title = context.getString(R.string.biometric_enroll_title),
                                        subtitle = context.getString(R.string.biometric_enroll_subtitle),
                                        negativeButton = context.getString(R.string.cancel),
                                        cipher = cipher,
                                        onSuccess = { authedCipher ->
                                            scope.launch {
                                                val saved = app.vaultService.enrollBiometric(authedCipher, app.biometricKeyManager)
                                                if (saved) {
                                                    app.preferences.setBiometricEnabled(true)
                                                    Toast.makeText(context, context.getString(R.string.biometric_enabled_toast), Toast.LENGTH_SHORT).show()
                                                } else {
                                                    app.biometricKeyManager.clearEnrollment()
                                                }
                                            }
                                        },
                                        onError = { /* leave disabled */ },
                                    )
                                }
                            }
                        },
                    )
                }

                HorizontalDivider()

                Text(stringResource(R.string.auto_lock_title), style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    items(AutoLockTimeout.entries) { timeout ->
                        FilterChip(
                            selected = settings.autoLockTimeout == timeout,
                            onClick = { scope.launch { app.preferences.setAutoLockTimeout(timeout) } },
                            label = { Text(stringResource(autoLockLabelRes(timeout))) },
                        )
                    }
                }

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.lock_on_screen_off), Modifier.weight(1f))
                    Switch(
                        checked = settings.lockOnScreenOff,
                        onCheckedChange = { scope.launch { app.preferences.setLockOnScreenOff(it) } },
                    )
                }

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.hide_sensitive_previews), style = MaterialTheme.typography.bodyLarge)
                        Text(stringResource(R.string.hide_sensitive_previews_note), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = settings.flagSecureEnabled,
                        onCheckedChange = { scope.launch { app.preferences.setFlagSecureEnabled(it) } },
                    )
                }

                Text(stringResource(R.string.clipboard_clear_title), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    listOf(15, 30, 60, 0).forEach { sec ->
                        FilterChip(
                            selected = settings.clipboardClearSeconds == sec,
                            onClick = { scope.launch { app.preferences.setClipboardClearSeconds(sec) } },
                            label = {
                                Text(
                                    if (sec == 0) stringResource(R.string.clipboard_off)
                                    else stringResource(R.string.clipboard_seconds, sec),
                                )
                            },
                        )
                    }
                }

                OutlinedButton(onClick = onOpenChangePassword, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.change_master_password))
                }
                Button(onClick = onLockNow, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.lock_now))
                }
            }
        }

        // 3. Backup (spec 42.3)
        Text(stringResource(R.string.settings_backup_section), style = MaterialTheme.typography.titleMedium)
        OutlinedButton(onClick = onOpenBackup, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.backup_center))
        }

        // 4. Data (spec 42.4)
        Text(stringResource(R.string.settings_data_section), style = MaterialTheme.typography.titleMedium)
        OutlinedButton(onClick = onOpenCategories, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.categories_manage))
        }
        OutlinedButton(onClick = onOpenTrash, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.trash_title))
        }
        OutlinedButton(
            onClick = { wipePassword = ""; wipeError = false; showWipeDialog = true },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
        ) {
            Text(stringResource(R.string.wipe_vault))
        }

        // 5. About (spec 42.5)
        OutlinedButton(onClick = onOpenAbout, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.about_title))
        }
        Text(
            stringResource(R.string.settings_privacy),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (showWipeDialog) {
        AlertDialog(
            onDismissRequest = { if (!wiping) showWipeDialog = false },
            title = { Text(stringResource(R.string.wipe_vault_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Text(stringResource(R.string.wipe_vault_body))
                    SecretField(
                        wipePassword,
                        { wipePassword = it; wipeError = false },
                        stringResource(R.string.master_password),
                        enabled = !wiping,
                        error = if (wipeError) stringResource(R.string.error_wrong_password) else null,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !wiping && wipePassword.isNotEmpty(),
                    onClick = {
                        wiping = true
                        val chars = wipePassword.toCharArray()
                        scope.launch {
                            val ok = app.vaultService.wipeLocalVault(chars, app.biometricKeyManager)
                            chars.fill('\u0000')
                            wiping = false
                            if (ok) {
                                app.preferences.clearAllOnVaultWipe()
                                wipePassword = ""
                                showWipeDialog = false
                                onVaultWiped()
                            } else {
                                wipeError = true
                            }
                        }
                    },
                ) { Text(stringResource(R.string.wipe_vault), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(enabled = !wiping, onClick = { showWipeDialog = false; wipePassword = "" }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

private fun autoLockLabelRes(t: AutoLockTimeout): Int = when (t) {
    AutoLockTimeout.IMMEDIATE -> R.string.autolock_immediate
    AutoLockTimeout.SECONDS_30 -> R.string.autolock_30s
    AutoLockTimeout.MINUTE_1 -> R.string.autolock_1m
    AutoLockTimeout.MINUTES_5 -> R.string.autolock_5m
    AutoLockTimeout.MINUTES_15 -> R.string.autolock_15m
    AutoLockTimeout.MANUAL -> R.string.autolock_manual
}
