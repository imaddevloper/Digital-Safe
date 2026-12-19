package com.vaultx.app.feature.settings

import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vaultx.app.BuildConfig
import com.vaultx.app.R
import com.vaultx.app.app.VaultXApplication
import com.vaultx.app.core.design.*
import com.vaultx.app.core.security.BiometricEligibility
import com.vaultx.app.core.security.BiometricPromptError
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
    profileName: String? = null,
) {
    val context = LocalContext.current
    val app = context.applicationContext as VaultXApplication
    val settings by app.preferences.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val scope = rememberCoroutineScope()
    val themeController = LocalThemeTransitionController.current

    val eligibility = remember(context) { app.biometricKeyManager.checkEligibility(context) }
    val weakOnly = remember(context) { app.biometricKeyManager.hasWeakBiometricOnly(context) }
    var showWipeDialog by remember { mutableStateOf(false) }
    var wipePassword by remember { mutableStateOf("") }
    var wipeError by remember { mutableStateOf(false) }
    var wiping by remember { mutableStateOf(false) }

    var showAutoLockDialog by remember { mutableStateOf(false) }
    var showClipboardDialog by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.xl, vertical = Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.xl),
    ) {
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineSmall)

        // 0. Identity hero + quick shortcuts
        VaultSurfaceCard(Modifier.fillMaxWidth()) {
            Row(
                Modifier.padding(Spacing.l),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                BrandLogoBadge(size = 52.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = profileName?.takeIf { it.isNotBlank() } ?: stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.home_vault_status_ready),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(shape = Radii.full, color = MaterialTheme.colorScheme.primaryContainer) {
                    Row(
                        Modifier.padding(horizontal = Spacing.m, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    ) {
                        Icon(VaultIcons.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                        Text(
                            stringResource(R.string.home_vault_offline_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Text(
                text = stringResource(R.string.settings_shortcuts),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Spacing.xs),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                VaultShortcutTile(
                    icon = VaultIcons.Lock,
                    label = stringResource(R.string.shortcut_lock),
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = onLockNow,
                    modifier = Modifier.weight(1f),
                )
                VaultShortcutTile(
                    icon = VaultIcons.Backup,
                    label = stringResource(R.string.shortcut_backup),
                    tint = MaterialTheme.colorScheme.tertiary,
                    onClick = onOpenBackup,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                VaultShortcutTile(
                    icon = VaultIcons.Key,
                    label = stringResource(R.string.shortcut_password),
                    tint = MaterialTheme.colorScheme.secondary,
                    onClick = onOpenChangePassword,
                    modifier = Modifier.weight(1f),
                )
                VaultShortcutTile(
                    icon = VaultIcons.Trash,
                    label = stringResource(R.string.shortcut_trash),
                    tint = MaterialTheme.vaultx.warning,
                    onClick = onOpenTrash,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 1. Appearance (with circular reveal theme selector + live language switcher)
        VaultSettingsGroup(title = stringResource(R.string.settings_appearance)) {
            Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Text(stringResource(R.string.theme_title), style = MaterialTheme.typography.labelLarge)
                ThemeSelectorRow(
                    selected = settings.themeMode,
                    onSelect = { mode, center ->
                        if (themeController != null) {
                            themeController.switchTheme(mode, center)
                        } else {
                            scope.launch { app.preferences.setThemeMode(mode) }
                        }
                    },
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    VaultHairlineDivider()
                    VaultSettingsToggle(
                        title = stringResource(R.string.dynamic_color_title),
                        subtitle = stringResource(R.string.dynamic_color_note),
                        icon = VaultIcons.Palette,
                        checked = settings.dynamicColorEnabled,
                        onCheckedChange = { scope.launch { app.preferences.setDynamicColorEnabled(it) } },
                    )
                }
                VaultHairlineDivider()
                LanguageSwitcher()
            }
        }

        // 2. Security
        VaultSettingsGroup(title = stringResource(R.string.nav_security)) {
            val biometricSubtitle = stringResource(
                when {
                    eligibility == BiometricEligibility.ELIGIBLE -> R.string.biometric_eligible_note
                    eligibility == BiometricEligibility.NONE_ENROLLED -> R.string.biometric_none_enrolled
                    weakOnly || eligibility == BiometricEligibility.WEAK_OR_UNSUPPORTED -> R.string.biometric_weak_or_unsupported
                    else -> R.string.biometric_unavailable_hardware
                },
            )
            VaultSettingsToggle(
                title = stringResource(R.string.biometric_unlock),
                subtitle = biometricSubtitle,
                icon = VaultIcons.Biometric,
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
                                onError = { err ->
                                    val msgRes = when (err) {
                                        BiometricPromptError.LOCKOUT -> R.string.biometric_lockout
                                        BiometricPromptError.LOCKOUT_PERMANENT -> R.string.biometric_lockout_permanent
                                        BiometricPromptError.CANCELED -> null
                                        else -> R.string.error_biometric_unavailable
                                    }
                                    if (msgRes != null) {
                                        Toast.makeText(context, context.getString(msgRes), Toast.LENGTH_SHORT).show()
                                    }
                                },
                            )
                        }
                    }
                },
            )

            if (eligibility == BiometricEligibility.NONE_ENROLLED) {
                VaultHairlineDivider()
                VaultSettingsItem(
                    title = stringResource(R.string.biometric_open_settings),
                    icon = VaultIcons.Settings,
                    onClick = {
                        app.skipNextAutoLock = true
                        val intent = if (Build.VERSION.SDK_INT >= 30) {
                            Intent(Settings.ACTION_BIOMETRIC_ENROLL)
                        } else {
                            Intent(Settings.ACTION_SECURITY_SETTINGS)
                        }
                        runCatching { context.startActivity(intent) }
                            .onFailure {
                                runCatching { context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) }
                            }
                    },
                )
            }

            VaultHairlineDivider()

            VaultSettingsItem(
                title = stringResource(R.string.auto_lock_title),
                icon = VaultIcons.Timer,
                tint = MaterialTheme.colorScheme.secondary,
                onClick = { showAutoLockDialog = true },
                trailing = {
                    SettingsValueTrailing(stringResource(autoLockLabelRes(settings.autoLockTimeout)))
                },
            )

            VaultHairlineDivider()
            VaultSettingsToggle(
                title = stringResource(R.string.lock_on_screen_off),
                icon = VaultIcons.Lock,
                checked = settings.lockOnScreenOff,
                onCheckedChange = { scope.launch { app.preferences.setLockOnScreenOff(it) } },
            )

            VaultHairlineDivider()
            VaultSettingsToggle(
                title = stringResource(R.string.hide_sensitive_previews),
                subtitle = stringResource(R.string.hide_sensitive_previews_note),
                icon = VaultIcons.Security,
                checked = settings.flagSecureEnabled,
                onCheckedChange = { scope.launch { app.preferences.setFlagSecureEnabled(it) } },
            )

            VaultHairlineDivider()
            VaultSettingsItem(
                title = stringResource(R.string.clipboard_clear_title),
                icon = VaultIcons.Clipboard,
                tint = MaterialTheme.colorScheme.tertiary,
                onClick = { showClipboardDialog = true },
                trailing = {
                    SettingsValueTrailing(
                        if (settings.clipboardClearSeconds == 0) stringResource(R.string.clipboard_off)
                        else stringResource(R.string.clipboard_seconds, settings.clipboardClearSeconds),
                    )
                },
            )

            VaultHairlineDivider()
            VaultSettingsItem(
                title = stringResource(R.string.change_master_password),
                icon = VaultIcons.Key,
                tint = MaterialTheme.colorScheme.secondary,
                onClick = onOpenChangePassword,
            )

            VaultHairlineDivider()
            VaultSettingsItem(
                title = stringResource(R.string.lock_now),
                icon = VaultIcons.Lock,
                onClick = onLockNow,
            )
        }

        // 3. Backup & Data
        VaultSettingsGroup(title = stringResource(R.string.settings_backup_section)) {
            VaultSettingsItem(
                title = stringResource(R.string.backup_center),
                subtitle = settings.backupFolderName ?: stringResource(R.string.backup_never),
                icon = VaultIcons.Backup,
                tint = MaterialTheme.colorScheme.tertiary,
                onClick = onOpenBackup,
            )
            VaultHairlineDivider()
            VaultSettingsItem(
                title = stringResource(R.string.categories_manage),
                icon = VaultIcons.Category,
                tint = MaterialTheme.colorScheme.secondary,
                onClick = onOpenCategories,
            )
            VaultHairlineDivider()
            VaultSettingsItem(
                title = stringResource(R.string.trash_title),
                icon = VaultIcons.Trash,
                tint = MaterialTheme.vaultx.warning,
                onClick = onOpenTrash,
            )
        }

        // 4. About
        VaultSettingsGroup(title = stringResource(R.string.about_title)) {
            VaultSettingsItem(
                title = stringResource(R.string.about_title),
                subtitle = stringResource(R.string.settings_privacy),
                icon = VaultIcons.Info,
                tint = MaterialTheme.colorScheme.secondary,
                onClick = onOpenAbout,
            )
        }

        // 5. Danger zone
        VaultSettingsGroup(title = stringResource(R.string.settings_danger_zone)) {
            VaultSettingsItem(
                title = stringResource(R.string.wipe_vault),
                icon = VaultIcons.Warning,
                destructive = true,
                onClick = { wipePassword = ""; wipeError = false; showWipeDialog = true },
            )
        }

        Text(
            text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
            style = MaterialTheme.typography.labelSmall.tabular(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.l),
        )
    }

    if (showAutoLockDialog) {
        VaultChoiceDialog(
            title = stringResource(R.string.auto_lock_title),
            items = AutoLockTimeout.entries.toList(),
            selected = settings.autoLockTimeout,
            onSelect = { scope.launch { app.preferences.setAutoLockTimeout(it) } },
            onDismiss = { showAutoLockDialog = false },
            label = { stringResource(autoLockLabelRes(it)) },
        )
    }

    if (showClipboardDialog) {
        VaultChoiceDialog(
            title = stringResource(R.string.clipboard_clear_title),
            items = listOf(15, 30, 60, 0),
            selected = settings.clipboardClearSeconds,
            onSelect = { scope.launch { app.preferences.setClipboardClearSeconds(it) } },
            onDismiss = { showClipboardDialog = false },
            label = {
                if (it == 0) stringResource(R.string.clipboard_off)
                else stringResource(R.string.clipboard_seconds, it)
            },
        )
    }

    if (showWipeDialog) {
        AlertDialog(
            onDismissRequest = { if (!wiping) showWipeDialog = false },
            containerColor = MaterialTheme.vaultx.surfaceElevated,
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

@Composable
private fun ThemeSelectorRow(
    selected: ThemeMode,
    onSelect: (ThemeMode, Offset?) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = Radii.m,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(Spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            ThemeMode.entries.forEach { mode ->
                val isSelected = selected == mode
                var centerOffset by remember { mutableStateOf<Offset?>(null) }
                val bg by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.vaultx.surfaceElevated else Color.Transparent,
                    animationSpec = tween(VaultMotion.DurationFast),
                    label = "themeBg",
                )
                val fg by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(VaultMotion.DurationFast),
                    label = "themeFg",
                )
                val icon = when (mode) {
                    ThemeMode.SYSTEM -> VaultIcons.Palette
                    ThemeMode.LIGHT -> VaultIcons.Sun
                    ThemeMode.DARK -> VaultIcons.Moon
                }
                val labelRes = when (mode) {
                    ThemeMode.SYSTEM -> R.string.theme_system
                    ThemeMode.LIGHT -> R.string.theme_light
                    ThemeMode.DARK -> R.string.theme_dark
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Dimens.MinTouchTarget)
                        .onGloballyPositioned { coords ->
                            centerOffset = coords.boundsInRoot().center
                        }
                        .clip(Radii.xs)
                        .clickable(role = Role.Tab) { onSelect(mode, centerOffset) },
                    shape = Radii.xs,
                    color = bg,
                    border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)) else null,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = Spacing.s, vertical = Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs, Alignment.CenterHorizontally),
                    ) {
                        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelLarge,
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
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

/** Current value + chevron shown at the end of a choice row (value text never overrides row semantics). */
@Composable
private fun SettingsValueTrailing(value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(
            imageVector = VaultIcons.ChevronEnd,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}
