package com.vaultx.app.feature.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vaultx.app.R
import com.vaultx.app.core.design.Spacing
import com.vaultx.app.core.design.vaultx
import com.vaultx.app.domain.model.Categories
import com.vaultx.app.domain.model.CustomCategory
import com.vaultx.app.domain.model.LoginEntry
import com.vaultx.app.domain.model.SecureNote
import com.vaultx.app.domain.model.VaultSortOrder

private enum class VaultTab { LOGINS, NOTES }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultListScreen(
    entries: List<LoginEntry>,
    notes: List<SecureNote>,
    customCategories: List<CustomCategory>,
    onOpen: (String) -> Unit,
    onAdd: () -> Unit,
    onOpenNote: (String) -> Unit,
    onAddNote: () -> Unit,
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(VaultTab.LOGINS) }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<String?>(null) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var sortOrder by remember { mutableStateOf(VaultSortOrder.RECENTLY_UPDATED) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    val customNames = remember(customCategories) { customCategories.associate { it.id to it.name } }

    // Local, in-memory search over decrypted fields; passwords are never searched (spec 32.3).
    val filteredEntries = remember(entries, query, category, favoritesOnly, sortOrder, customNames) {
        val q = query.trim().lowercase()
        val base = entries.asSequence()
            .filter { !favoritesOnly || it.isFavorite }
            .filter { category == null || it.categoryId == category }
            .filter {
                if (q.isEmpty()) true
                else {
                    val catLabel = customNames[it.categoryId] ?: context.getString(categoryLabelRes(it.categoryId))
                    (listOf(it.title, it.serviceName, it.username, it.email, catLabel) + it.tags)
                        .any { f -> f.lowercase().contains(q) }
                }
            }
        when (sortOrder) {
            VaultSortOrder.RECENTLY_UPDATED -> base.sortedByDescending { it.updatedAt }
            VaultSortOrder.ALPHABETICAL -> base.sortedBy { it.title.lowercase() }
            VaultSortOrder.RECENTLY_USED -> base.sortedByDescending { it.lastUsedAt ?: 0L }
            VaultSortOrder.FAVORITES_FIRST -> base.sortedWith(
                compareByDescending<LoginEntry> { it.isFavorite }.thenByDescending { it.updatedAt },
            )
        }.toList()
    }

    val filteredNotes = remember(notes, query, category, favoritesOnly, sortOrder, customNames) {
        val q = query.trim().lowercase()
        val base = notes.asSequence()
            .filter { !favoritesOnly || it.isFavorite }
            .filter { category == null || it.categoryId == category }
            .filter {
                if (q.isEmpty()) true
                else {
                    val catLabel = customNames[it.categoryId] ?: context.getString(categoryLabelRes(it.categoryId))
                    listOf(it.title, it.content, catLabel).any { f -> f.lowercase().contains(q) }
                }
            }
        when (sortOrder) {
            VaultSortOrder.ALPHABETICAL -> base.sortedBy { it.title.lowercase() }
            VaultSortOrder.FAVORITES_FIRST -> base.sortedWith(
                compareByDescending<SecureNote> { it.isFavorite }.thenByDescending { it.updatedAt },
            )
            else -> base.sortedByDescending { it.updatedAt }
        }.toList()
    }

    val hasActiveFilter = query.isNotBlank() || category != null || favoritesOnly

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0.dp),
        floatingActionButton = {
            FloatingActionButton(onClick = { if (activeTab == VaultTab.LOGINS) onAdd() else onAddNote() }) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = stringResource(if (activeTab == VaultTab.LOGINS) R.string.add_login else R.string.add_note),
                )
            }
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).padding(horizontal = Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(top = Spacing.l),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(stringResource(R.string.nav_vault), style = MaterialTheme.typography.headlineSmall)
                Box {
                    TextButton(onClick = { sortMenuExpanded = true }) {
                        Text(stringResource(sortLabelRes(sortOrder)))
                    }
                    DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                        VaultSortOrder.entries.forEach { order ->
                            DropdownMenuItem(
                                text = { Text(stringResource(sortLabelRes(order))) },
                                onClick = { sortOrder = order; sortMenuExpanded = false },
                            )
                        }
                    }
                }
            }

            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = activeTab == VaultTab.LOGINS,
                    onClick = { activeTab = VaultTab.LOGINS },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                ) { Text(stringResource(R.string.tab_logins, entries.size)) }
                SegmentedButton(
                    selected = activeTab == VaultTab.NOTES,
                    onClick = { activeTab = VaultTab.NOTES },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                ) { Text(stringResource(R.string.tab_notes, notes.size)) }
            }

            OutlinedTextField(
                query,
                { query = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.search)) },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                item {
                    FilterChip(
                        favoritesOnly,
                        { favoritesOnly = !favoritesOnly },
                        label = { Text(stringResource(R.string.favorites)) },
                    )
                }
                item {
                    FilterChip(
                        category == null,
                        { category = null },
                        label = { Text(stringResource(R.string.filter_all)) },
                    )
                }
                items(Categories.builtIn) { id ->
                    FilterChip(
                        category == id,
                        { category = if (category == id) null else id },
                        label = { Text(stringResource(categoryLabelRes(id))) },
                    )
                }
                items(customCategories, key = { it.id }) { cat ->
                    FilterChip(
                        category == cat.id,
                        { category = if (category == cat.id) null else cat.id },
                        label = { Text(cat.name) },
                    )
                }
            }

            if (activeTab == VaultTab.LOGINS) {
                if (filteredEntries.isEmpty()) {
                    EmptyFilterBox(
                        isTrulyEmpty = entries.isEmpty(),
                        emptyTextRes = R.string.vault_empty,
                        hasFilters = hasActiveFilter,
                        onClearFilters = { query = ""; category = null; favoritesOnly = false },
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(Spacing.s),
                        contentPadding = PaddingValues(bottom = 88.dp),
                    ) {
                        items(filteredEntries, key = { it.id }) { EntryRow(it, customCategories) { onOpen(it.id) } }
                    }
                }
            } else {
                if (filteredNotes.isEmpty()) {
                    EmptyFilterBox(
                        isTrulyEmpty = notes.isEmpty(),
                        emptyTextRes = R.string.notes_empty,
                        hasFilters = hasActiveFilter,
                        onClearFilters = { query = ""; category = null; favoritesOnly = false },
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(Spacing.s),
                        contentPadding = PaddingValues(bottom = 88.dp),
                    ) {
                        items(filteredNotes, key = { it.id }) { NoteRow(it, customCategories) { onOpenNote(it.id) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyFilterBox(
    isTrulyEmpty: Boolean,
    emptyTextRes: Int,
    hasFilters: Boolean,
    onClearFilters: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(if (isTrulyEmpty) emptyTextRes else R.string.no_results),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!isTrulyEmpty && hasFilters) {
            Spacer(Modifier.height(Spacing.s))
            OutlinedButton(onClick = onClearFilters) { Text(stringResource(R.string.clear_filters)) }
        }
    }
}

private fun sortLabelRes(order: VaultSortOrder): Int = when (order) {
    VaultSortOrder.RECENTLY_UPDATED -> R.string.sort_recent_updated
    VaultSortOrder.ALPHABETICAL -> R.string.sort_alpha
    VaultSortOrder.RECENTLY_USED -> R.string.sort_recent_used
    VaultSortOrder.FAVORITES_FIRST -> R.string.sort_favorites_first
}

@Composable
fun categoryDisplayName(categoryId: String, customCategories: List<CustomCategory>): String {
    val custom = customCategories.firstOrNull { it.id == categoryId }
    return custom?.name ?: stringResource(categoryLabelRes(categoryId))
}

@Composable
fun EntryRow(entry: LoginEntry, customCategories: List<CustomCategory> = emptyList(), onClick: () -> Unit) {
    Card(
        Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            Modifier.padding(Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Box(
                Modifier.size(44.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    entry.title.firstOrNull()?.uppercase() ?: "?",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Column(Modifier.weight(1f)) {
                Text(entry.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val sub = entry.username.ifEmpty { entry.email }
                if (sub.isNotEmpty()) {
                    Text(
                        sub,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    categoryDisplayName(entry.categoryId, customCategories),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (entry.isFavorite) {
                Icon(
                    Icons.Filled.Favorite,
                    contentDescription = stringResource(R.string.favorite_toggle),
                    tint = MaterialTheme.vaultx.favorite,
                )
            }
        }
    }
}

@Composable
fun NoteRow(note: SecureNote, customCategories: List<CustomCategory> = emptyList(), onClick: () -> Unit) {
    Card(
        Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            Modifier.padding(Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Box(
                Modifier.size(44.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    note.title.firstOrNull()?.uppercase() ?: "N",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Column(Modifier.weight(1f)) {
                Text(note.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    categoryDisplayName(note.categoryId, customCategories),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (note.isFavorite) {
                Icon(
                    Icons.Filled.Favorite,
                    contentDescription = stringResource(R.string.favorite_toggle),
                    tint = MaterialTheme.vaultx.favorite,
                )
            }
        }
    }
}
