package com.vaultx.app.feature.vault

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vaultx.app.R
import com.vaultx.app.core.design.*
import com.vaultx.app.core.security.GeneratorOptions
import com.vaultx.app.core.security.PasswordGenerator
import com.vaultx.app.core.security.PasswordStrength
import com.vaultx.app.domain.model.Categories
import com.vaultx.app.domain.model.LoginEntry
import com.vaultx.app.domain.model.ServicePresets
import com.vaultx.app.domain.usecase.ServiceBrandMatcher
import com.vaultx.app.domain.usecase.TypingShortcuts
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

/** Add/edit login entry. State is `remember` (not saved state) so secrets never enter saved-instance bundles. */
@Composable
fun EntryEditorScreen(vm: VaultViewModel, entryId: String?, onDone: () -> Unit, onBack: () -> Unit) {
    val existing = remember(entryId) { vm.entry(entryId) }
    val customCategories by vm.customCategories.collectAsStateWithLifecycle()

    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var serviceName by remember { mutableStateOf(existing?.serviceName.orEmpty()) }
    var username by remember { mutableStateOf(existing?.username.orEmpty()) }
    var email by remember { mutableStateOf(existing?.email.orEmpty()) }
    val initialPw = remember(entryId) { existing?.password ?: vm.takeHandoffPassword().orEmpty() }
    var password by remember { mutableStateOf(initialPw) }
    var website by remember { mutableStateOf(existing?.websiteUrl.orEmpty()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var category by remember { mutableStateOf(existing?.categoryId ?: Categories.OTHER) }
    var iconKey by remember { mutableStateOf(existing?.iconKey.orEmpty()) }
    var tagsInput by remember { mutableStateOf(existing?.tags?.joinToString(", ").orEmpty()) }
    var favorite by remember { mutableStateOf(existing?.isFavorite ?: false) }
    var showTitleError by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var savedSuccess by remember { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showAppPicker by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val hasUnsavedChanges = remember(
        title, username, email, password, website, notes, category, tagsInput, favorite,
    ) {
        if (existing == null) {
            title.isNotEmpty() || username.isNotEmpty() || email.isNotEmpty() ||
                password != initialPw || website.isNotEmpty() || notes.isNotEmpty()
        } else {
            title != existing.title || username != existing.username || email != existing.email ||
                password != existing.password || website != existing.websiteUrl || notes != existing.notes ||
                category != existing.categoryId || favorite != existing.isFavorite
        }
    }

    fun requestBack() {
        if (saving || savedSuccess) return
        if (hasUnsavedChanges) showDiscardDialog = true else onBack()
    }

    BackHandler(enabled = !saving && !savedSuccess) { requestBack() }

    fun save() {
        if (saving || savedSuccess) return
        if (title.isBlank()) {
            showTitleError = true
            return
        }
        saving = true
        saveFailed = false
        val now = System.currentTimeMillis()
        val parsedTags = tagsInput.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(20)
        val entry = LoginEntry(
            id = existing?.id ?: UUID.randomUUID().toString(),
            title = title.trim(),
            serviceName = serviceName.trim().ifEmpty { title.trim() },
            username = username.trim(),
            email = email.trim(),
            password = password,
            websiteUrl = website.trim(),
            categoryId = category,
            notes = notes,
            isFavorite = favorite,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
            lastUsedAt = existing?.lastUsedAt,
            tags = parsedTags,
            iconKey = iconKey,
            deletedAt = existing?.deletedAt,
        )
        scope.launch {
            val ok = vm.save(entry)
            saving = false
            if (ok) {
                savedSuccess = true
                delay(320)
                onDone()
            } else {
                saveFailed = true
            }
        }
    }

    FormScaffold(
        title = stringResource(if (existing == null) R.string.add_login else R.string.edit_login),
        onBack = if (saving || savedSuccess) null else ::requestBack,
        inShell = true,
    ) {
        if (existing == null) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Text(stringResource(R.string.service_presets), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    items(ServicePresets.suggested) { preset ->
                        SuggestionChip(
                            onClick = {
                                title = preset.title
                                serviceName = preset.title
                                category = preset.categoryId
                                if (website.isBlank() && preset.defaultUrl.isNotEmpty()) website = preset.defaultUrl
                                iconKey = preset.iconKey
                                showTitleError = false
                            },
                            label = { Text(preset.title) },
                            icon = {
                                BrandOrInitialBadge(
                                    brand = ServiceBrandMatcher.match(preset.title, preset.defaultUrl),
                                    fallbackText = preset.title,
                                    size = 22.dp,
                                )
                            },
                            colors = SuggestionChipDefaults.suggestionChipColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                labelColor = MaterialTheme.colorScheme.onSurface,
                            ),
                        )
                    }
                }
            }
        }

        // Group 1: Identity & Credentials
        VaultSectionHeader(stringResource(R.string.editor_section_identity))
        VaultSurfaceCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                ValueField(
                    value = title,
                    onValueChange = { title = it },
                    label = stringResource(R.string.entry_title),
                    ltrValue = false,
                    enabled = !saving,
                    error = if (showTitleError && title.isBlank()) stringResource(R.string.error_title_required) else null,
                )
                ValueField(
                    value = username,
                    onValueChange = { username = it },
                    label = stringResource(R.string.username),
                    leadingIcon = VaultIcons.Person,
                    enabled = !saving,
                )
                AnimatedVisibility(visible = username.isBlank() && email.isNotBlank()) {
                    QuickFillRow {
                        QuickFillChip(
                            label = stringResource(R.string.typing_use_email),
                            icon = VaultIcons.AtSign,
                            onClick = { username = email.trim() },
                        )
                    }
                }
                ValueField(
                    value = email,
                    onValueChange = { email = it },
                    label = stringResource(R.string.email),
                    keyboardType = KeyboardType.Email,
                    leadingIcon = VaultIcons.Mail,
                    enabled = !saving,
                )
                val domainChips = remember(email) { TypingShortcuts.emailSuggestions(email) }
                AnimatedVisibility(visible = domainChips.isNotEmpty() && !saving) {
                    QuickFillRow {
                        domainChips.forEach { domain ->
                            QuickFillChip(
                                label = "@$domain",
                                onClick = { email = TypingShortcuts.applyEmailDomain(email, domain) },
                            )
                        }
                    }
                }
                SecretField(
                    value = password,
                    onValueChange = { password = it },
                    label = stringResource(R.string.password),
                    enabled = !saving,
                )
                AnimatedVisibility(visible = password.isNotEmpty()) {
                    StrengthMeter(PasswordStrength.estimate(password))
                }
                VaultSecondaryButton(
                    text = stringResource(R.string.generate_inline),
                    onClick = { password = PasswordGenerator.generate(GeneratorOptions()) },
                    enabled = !saving,
                    icon = VaultIcons.Key,
                )
            }
        }

        // Group 2: Details & Organization
        VaultSectionHeader(stringResource(R.string.editor_section_details))
        VaultSurfaceCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Text(stringResource(R.string.category), style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    items(Categories.builtIn) { id ->
                        FilterChip(
                            selected = category == id,
                            onClick = { category = id },
                            label = { Text(stringResource(categoryLabelRes(id))) },
                            leadingIcon = { Icon(builtInCategoryIcon(id), contentDescription = null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                    items(customCategories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = category == cat.id,
                            onClick = { category = cat.id },
                            label = { Text(cat.name) },
                            leadingIcon = { Icon(categoryIconFor(cat.iconKey), contentDescription = null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }
                ValueField(
                    value = website,
                    onValueChange = { website = it },
                    label = stringResource(R.string.website),
                    keyboardType = KeyboardType.Uri,
                    leadingIcon = VaultIcons.Link,
                    enabled = !saving,
                )
                if (!saving) {
                    QuickFillRow {
                        QuickFillChip(label = "https://", onClick = { website = TypingShortcuts.withHttps(website) })
                        QuickFillChip(label = "www.", onClick = { website = TypingShortcuts.withWww(website) })
                        QuickFillChip(label = ".com", onClick = { website = TypingShortcuts.withSuffix(website, ".com") })
                        QuickFillChip(label = ".net", onClick = { website = TypingShortcuts.withSuffix(website, ".net") })
                        QuickFillChip(label = ".org", onClick = { website = TypingShortcuts.withSuffix(website, ".org") })
                        QuickFillChip(label = stringResource(R.string.link_android_app), onClick = { showAppPicker = true })
                    }
                }
                if (showAppPicker) {
                    InstalledAppPickerDialog(
                        onSelect = { appChoice ->
                            website = "androidapp://${appChoice.packageName}"
                            if (title.isBlank()) title = appChoice.label
                            if (serviceName.isBlank()) serviceName = appChoice.label
                            showTitleError = false
                            showAppPicker = false
                        },
                        onDismiss = { showAppPicker = false },
                    )
                }
                ValueField(
                    value = tagsInput,
                    onValueChange = { tagsInput = it },
                    label = stringResource(R.string.tags_label),
                    ltrValue = false,
                    enabled = !saving,
                )
                ValueField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = stringResource(R.string.notes),
                    ltrValue = false,
                    singleLine = false,
                    enabled = !saving,
                )
                VaultHairlineDivider()
                VaultSettingsToggle(
                    title = stringResource(R.string.favorite_toggle),
                    checked = favorite,
                    onCheckedChange = { favorite = it },
                    icon = if (favorite) VaultIcons.FavoriteFilled else VaultIcons.Favorite,
                    enabled = !saving,
                )
            }
        }

        AnimatedVisibility(visible = saveFailed) {
            VaultSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.vaultx.errorContainer,
                borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f),
            ) {
                Row(
                    Modifier.padding(Spacing.m),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                ) {
                    Icon(VaultIcons.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.error_save_failed), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        AnimatedVisibility(visible = savedSuccess) {
            VaultSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.vaultx.successContainer,
                borderColor = MaterialTheme.vaultx.success.copy(alpha = 0.4f),
            ) {
                Row(
                    Modifier.padding(Spacing.m),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                ) {
                    Icon(VaultIcons.Check, contentDescription = null, tint = MaterialTheme.vaultx.success, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.saved_confirmation), color = MaterialTheme.vaultx.success, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m), modifier = Modifier.fillMaxWidth()) {
            VaultSecondaryButton(
                text = stringResource(R.string.cancel),
                onClick = ::requestBack,
                enabled = !saving && !savedSuccess,
                modifier = Modifier.weight(1f),
            )
            VaultPrimaryButton(
                text = stringResource(R.string.save),
                onClick = ::save,
                enabled = !saving && !savedSuccess,
                loading = saving,
                modifier = Modifier.weight(1.4f),
                icon = VaultIcons.Check,
            )
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            containerColor = MaterialTheme.vaultx.surfaceElevated,
            title = { Text(stringResource(R.string.editor_discard_title)) },
            text = { Text(stringResource(R.string.editor_discard_body)) },
            confirmButton = {
                TextButton(onClick = { showDiscardDialog = false; onBack() }) {
                    Text(stringResource(R.string.discard), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(stringResource(R.string.keep_editing))
                }
            },
        )
    }
}

/** Horizontally scrolling row of typing-shortcut chips under a field. */
@Composable
private fun QuickFillRow(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun QuickFillChip(label: String, onClick: () -> Unit, icon: androidx.compose.ui.graphics.vector.ImageVector? = null) {
    AssistChip(
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelLarge) },
        leadingIcon = icon?.let { { Icon(it, contentDescription = null, modifier = Modifier.size(16.dp)) } },
        shape = Radii.full,
        colors = AssistChipDefaults.assistChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            labelColor = MaterialTheme.colorScheme.onSurface,
            leadingIconContentColor = MaterialTheme.colorScheme.primary,
        ),
        border = null,
    )
}
