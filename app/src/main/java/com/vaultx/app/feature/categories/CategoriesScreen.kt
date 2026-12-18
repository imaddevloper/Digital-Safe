package com.vaultx.app.feature.categories

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vaultx.app.R
import com.vaultx.app.core.design.*
import com.vaultx.app.domain.model.Categories
import com.vaultx.app.domain.model.CustomCategory
import com.vaultx.app.feature.vault.VaultViewModel
import com.vaultx.app.feature.vault.categoryLabelRes
import kotlinx.coroutines.launch
import java.util.UUID

/** Manage custom categories: add, rename, controlled icon, reorder, safe delete with reassignment. */
@Composable
fun CategoriesScreen(vm: VaultViewModel, onBack: () -> Unit) {
    val customCategories by vm.customCategories.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var editing by remember { mutableStateOf<CustomCategory?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<CustomCategory?>(null) }
    var reassignTo by remember { mutableStateOf(Categories.OTHER) }

    FormScaffold(stringResource(R.string.categories_manage), onBack = onBack, inShell = true) {
        VaultPrimaryButton(
            text = stringResource(R.string.category_add),
            onClick = { showCreate = true },
            modifier = Modifier.fillMaxWidth(),
            icon = VaultIcons.Add,
        )

        VaultSectionHeader(stringResource(R.string.categories_custom))
        if (customCategories.isEmpty()) {
            VaultEmptyState(
                icon = VaultIcons.Category,
                title = stringResource(R.string.categories_custom),
                body = stringResource(R.string.categories_custom_empty),
            )
        } else {
            VaultSurfaceCard(Modifier.fillMaxWidth()) {
                customCategories.forEachIndexed { idx, cat ->
                    if (idx > 0) VaultHairlineDivider()
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.l, vertical = Spacing.m),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
                    ) {
                        TranslucentIconWell(icon = categoryIconFor(cat.iconKey), size = 38.dp, iconSize = 18.dp)
                        Column(Modifier.weight(1f)) {
                            Text(cat.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                cat.iconKey,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (idx > 0) {
                            IconButton(
                                onClick = {
                                    val ids = customCategories.map { it.id }.toMutableList()
                                    ids[idx] = ids[idx - 1].also { ids[idx - 1] = ids[idx] }
                                    scope.launch { vm.reorderCategories(ids) }
                                },
                            ) {
                                Icon(VaultIcons.ArrowUp, contentDescription = stringResource(R.string.move_up), modifier = Modifier.size(18.dp))
                            }
                        }
                        if (idx < customCategories.lastIndex) {
                            IconButton(
                                onClick = {
                                    val ids = customCategories.map { it.id }.toMutableList()
                                    ids[idx] = ids[idx + 1].also { ids[idx + 1] = ids[idx] }
                                    scope.launch { vm.reorderCategories(ids) }
                                },
                            ) {
                                Icon(VaultIcons.ArrowDown, contentDescription = stringResource(R.string.move_down), modifier = Modifier.size(18.dp))
                            }
                        }
                        IconButton(onClick = { editing = cat }) {
                            Icon(VaultIcons.Edit, contentDescription = stringResource(R.string.edit), modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                reassignTo = Categories.OTHER
                                deleteTarget = cat
                            },
                        ) {
                            Icon(
                                VaultIcons.Trash,
                                contentDescription = stringResource(R.string.delete),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        VaultSectionHeader(stringResource(R.string.categories_builtin))
        VaultSurfaceCard(Modifier.fillMaxWidth()) {
            Categories.builtIn.forEachIndexed { idx, id ->
                if (idx > 0) VaultHairlineDivider()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.l, vertical = Spacing.m),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.m),
                ) {
                    TranslucentIconWell(icon = builtInCategoryIcon(id), size = 34.dp, iconSize = 17.dp)
                    Text(stringResource(categoryLabelRes(id)), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }

    if (showCreate || editing != null) {
        CategoryEditDialog(
            initial = editing,
            onDismiss = { showCreate = false; editing = null },
            onSave = { name, icon ->
                val cur = editing
                val item = if (cur != null) cur.copy(name = name, iconKey = icon)
                else CustomCategory(id = "custom_" + UUID.randomUUID().toString(), name = name, iconKey = icon, sortOrder = customCategories.size)
                scope.launch {
                    vm.saveCategory(item)
                    showCreate = false
                    editing = null
                }
            },
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = MaterialTheme.vaultx.surfaceElevated,
            title = { Text(stringResource(R.string.category_delete_title, target.name)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Text(stringResource(R.string.category_delete_body))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                        items(Categories.builtIn) { id ->
                            FilterChip(reassignTo == id, { reassignTo = id }, label = { Text(stringResource(categoryLabelRes(id))) })
                        }
                        items(customCategories.filter { it.id != target.id }, key = { it.id }) { other ->
                            FilterChip(reassignTo == other.id, { reassignTo = other.id }, label = { Text(other.name) })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val id = target.id
                        val dest = reassignTo
                        deleteTarget = null
                        scope.launch { vm.deleteCategory(id, dest) }
                    },
                ) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun CategoryEditDialog(
    initial: CustomCategory?,
    onDismiss: () -> Unit,
    onSave: (name: String, iconKey: String) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var iconKey by remember { mutableStateOf(initial?.iconKey ?: Categories.controlledIcons.first()) }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.vaultx.surfaceElevated,
        title = { Text(stringResource(if (initial == null) R.string.category_add else R.string.category_rename)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                ValueField(
                    name,
                    { name = it; showError = false },
                    stringResource(R.string.category_name),
                    ltrValue = false,
                    error = if (showError && name.isBlank()) stringResource(R.string.error_title_required) else null,
                )
                Text(stringResource(R.string.category_icon), style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    items(Categories.controlledIcons) { key ->
                        FilterChip(
                            selected = iconKey == key,
                            onClick = { iconKey = key },
                            label = { Text(key) },
                            leadingIcon = { Icon(categoryIconFor(key), contentDescription = null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isBlank()) showError = true else onSave(name.trim(), iconKey)
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
