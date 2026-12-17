package com.vaultx.app.feature.vault

import androidx.compose.foundation.layout.*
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
import kotlinx.coroutines.launch
import java.util.UUID

/** Add/edit login entry (spec 33). State is `remember` (not saved state) so secrets never enter saved-instance bundles. */
@Composable
fun EntryEditorScreen(vm: VaultViewModel, entryId: String?, onDone: () -> Unit, onBack: () -> Unit) {
    val existing = remember(entryId) { vm.entry(entryId) }
    val customCategories by vm.customCategories.collectAsStateWithLifecycle()

    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var serviceName by remember { mutableStateOf(existing?.serviceName.orEmpty()) }
    var username by remember { mutableStateOf(existing?.username.orEmpty()) }
    var email by remember { mutableStateOf(existing?.email.orEmpty()) }
    var password by remember { mutableStateOf(existing?.password ?: vm.takeHandoffPassword().orEmpty()) }
    var website by remember { mutableStateOf(existing?.websiteUrl.orEmpty()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var category by remember { mutableStateOf(existing?.categoryId ?: Categories.OTHER) }
    var iconKey by remember { mutableStateOf(existing?.iconKey.orEmpty()) }
    var tagsInput by remember { mutableStateOf(existing?.tags?.joinToString(", ").orEmpty()) }
    var favorite by remember { mutableStateOf(existing?.isFavorite ?: false) }
    var showTitleError by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun save() {
        if (saving) return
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
            if (ok) onDone() else saveFailed = true
        }
    }

    FormScaffold(
        stringResource(if (existing == null) R.string.add_login else R.string.edit_login),
        onBack = if (saving) null else onBack,
        inShell = true,
    ) {
        if (existing == null) {
            Text(stringResource(R.string.service_presets), style = MaterialTheme.typography.labelLarge)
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
                    )
                }
            }
        }

        ValueField(
            title,
            { title = it },
            stringResource(R.string.entry_title),
            ltrValue = false,
            enabled = !saving,
            error = if (showTitleError && title.isBlank()) stringResource(R.string.error_title_required) else null,
        )

        Text(stringResource(R.string.category), style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            items(Categories.builtIn) { id ->
                FilterChip(category == id, { category = id }, label = { Text(stringResource(categoryLabelRes(id))) })
            }
            items(customCategories, key = { it.id }) { cat ->
                FilterChip(category == cat.id, { category = cat.id }, label = { Text(cat.name) })
            }
        }

        ValueField(username, { username = it }, stringResource(R.string.username), enabled = !saving)
        ValueField(email, { email = it }, stringResource(R.string.email), keyboardType = KeyboardType.Email, enabled = !saving)
        SecretField(password, { password = it }, stringResource(R.string.password), enabled = !saving)
        if (password.isNotEmpty()) StrengthMeter(PasswordStrength.estimate(password))
        OutlinedButton(
            onClick = { password = PasswordGenerator.generate(GeneratorOptions()) },
            enabled = !saving,
        ) {
            Text(stringResource(R.string.generate_inline))
        }
        ValueField(website, { website = it }, stringResource(R.string.website), keyboardType = KeyboardType.Uri, enabled = !saving)
        ValueField(tagsInput, { tagsInput = it }, stringResource(R.string.tags_label), ltrValue = false, enabled = !saving)
        ValueField(notes, { notes = it }, stringResource(R.string.notes), ltrValue = false, singleLine = false, enabled = !saving)

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            Switch(favorite, { favorite = it }, enabled = !saving)
            Text(stringResource(R.string.favorite_toggle))
        }
        if (saveFailed) Text(stringResource(R.string.error_save_failed), color = MaterialTheme.colorScheme.error)
        Button(onClick = ::save, enabled = !saving, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            if (saving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text(stringResource(R.string.save))
        }
        TextButton(onClick = onBack, enabled = !saving, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.cancel)) }
    }
}
