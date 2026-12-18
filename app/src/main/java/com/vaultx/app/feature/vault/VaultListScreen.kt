package com.vaultx.app.feature.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vaultx.app.R
import com.vaultx.app.core.design.*
import com.vaultx.app.domain.model.Categories
import com.vaultx.app.domain.model.CustomCategory
import com.vaultx.app.domain.model.LoginEntry
import com.vaultx.app.domain.model.SecureNote
import com.vaultx.app.domain.model.VaultSortOrder

private enum class VaultTab { LOGINS, NOTES }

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

    // Local, in-memory search over decrypted fields; passwords are never searched.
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

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = MaterialTheme.colorScheme.surface,
        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.primary,
        selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0.dp),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { if (activeTab == VaultTab.LOGINS) onAdd() else onAddNote() },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = Radii.m,
            ) {
                Icon(
                    VaultIcons.Add,
                    contentDescription = stringResource(if (activeTab == VaultTab.LOGINS) R.string.add_login else R.string.add_note),
                )
            }
        },
    ) { pad ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(horizontal = Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.l),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(stringResource(R.string.nav_vault), style = MaterialTheme.typography.headlineSmall)
                Box {
                    TextButton(onClick = { sortMenuExpanded = true }) {
                        Icon(VaultIcons.Sort, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(Spacing.xs))
                        Text(stringResource(sortLabelRes(sortOrder)), style = MaterialTheme.typography.labelLarge)
                    }
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false },
                        containerColor = MaterialTheme.vaultx.surfaceElevated,
                    ) {
                        VaultSortOrder.entries.forEach { order ->
                            DropdownMenuItem(
                                text = { Text(stringResource(sortLabelRes(order))) },
                                trailingIcon = if (sortOrder == order) {
                                    { Icon(VaultIcons.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) }
                                } else null,
                                onClick = { sortOrder = order; sortMenuExpanded = false },
                            )
                        }
                    }
                }
            }

            VaultSegmentedControl(
                items = listOf(VaultTab.LOGINS, VaultTab.NOTES),
                selected = activeTab,
                onSelect = { activeTab = it },
                label = { tab ->
                    if (tab == VaultTab.LOGINS) stringResource(R.string.tab_logins, entries.size)
                    else stringResource(R.string.tab_notes, notes.size)
                },
            )

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                shape = Radii.m,
                colors = vaultFieldColors(),
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.home_search_hint)) },
                leadingIcon = { Icon(VaultIcons.Search, contentDescription = stringResource(R.string.search)) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(VaultIcons.Close, contentDescription = stringResource(R.string.clear_filters))
                        }
                    }
                },
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                item {
                    FilterChip(
                        selected = favoritesOnly,
                        onClick = { favoritesOnly = !favoritesOnly },
                        colors = chipColors,
                        leadingIcon = {
                            Icon(
                                if (favoritesOnly) VaultIcons.FavoriteFilled else VaultIcons.Favorite,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (favoritesOnly) MaterialTheme.vaultx.favorite else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        label = { Text(stringResource(R.string.favorites)) },
                    )
                }
                item {
                    FilterChip(
                        selected = category == null,
                        onClick = { category = null },
                        colors = chipColors,
                        label = { Text(stringResource(R.string.filter_all)) },
                    )
                }
                items(Categories.builtIn) { id ->
                    FilterChip(
                        selected = category == id,
                        onClick = { category = if (category == id) null else id },
                        colors = chipColors,
                        label = { Text(stringResource(categoryLabelRes(id))) },
                    )
                }
                items(customCategories, key = { it.id }) { cat ->
                    FilterChip(
                        selected = category == cat.id,
                        onClick = { category = if (category == cat.id) null else cat.id },
                        colors = chipColors,
                        label = { Text(cat.name) },
                    )
                }
            }

            if (activeTab == VaultTab.LOGINS) {
                if (filteredEntries.isEmpty()) {
                    EmptyFilterBox(
                        isTrulyEmpty = entries.isEmpty(),
                        emptyTitleRes = R.string.vault_empty,
                        emptyBodyRes = R.string.vault_empty_body,
                        actionLabelRes = R.string.add_login,
                        onAdd = onAdd,
                        hasFilters = hasActiveFilter,
                        onClearFilters = { query = ""; category = null; favoritesOnly = false },
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(Spacing.s),
                        contentPadding = PaddingValues(bottom = 96.dp),
                    ) {
                        items(filteredEntries, key = { it.id }) { entry ->
                            Box(Modifier.animateItem()) {
                                EntryRow(entry, customCategories) { onOpen(entry.id) }
                            }
                        }
                    }
                }
            } else {
                if (filteredNotes.isEmpty()) {
                    EmptyFilterBox(
                        isTrulyEmpty = notes.isEmpty(),
                        emptyTitleRes = R.string.notes_empty,
                        emptyBodyRes = R.string.notes_empty_body,
                        actionLabelRes = R.string.add_note,
                        onAdd = onAddNote,
                        hasFilters = hasActiveFilter,
                        onClearFilters = { query = ""; category = null; favoritesOnly = false },
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(Spacing.s),
                        contentPadding = PaddingValues(bottom = 96.dp),
                    ) {
                        items(filteredNotes, key = { it.id }) { note ->
                            Box(Modifier.animateItem()) {
                                NoteRow(note, customCategories) { onOpenNote(note.id) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyFilterBox(
    isTrulyEmpty: Boolean,
    emptyTitleRes: Int,
    emptyBodyRes: Int,
    actionLabelRes: Int,
    onAdd: () -> Unit,
    hasFilters: Boolean,
    onClearFilters: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = Spacing.l),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (isTrulyEmpty) {
            VaultEmptyState(
                icon = VaultIcons.Vault,
                title = stringResource(emptyTitleRes),
                body = stringResource(emptyBodyRes),
                actionLabel = stringResource(actionLabelRes),
                onAction = onAdd,
            )
        } else {
            VaultEmptyState(
                icon = VaultIcons.Search,
                title = stringResource(R.string.no_results),
                body = stringResource(R.string.home_search_hint),
                actionLabel = if (hasFilters) stringResource(R.string.clear_filters) else null,
                onAction = if (hasFilters) onClearFilters else null,
            )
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
    VaultSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        shape = Radii.m,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.m, vertical = Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(Radii.s)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = entry.title.firstOrNull()?.uppercase() ?: "?",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val sub = entry.username.ifEmpty { entry.email }
                if (sub.isNotEmpty()) {
                    Text(
                        text = sub,
                        style = MaterialTheme.typography.bodyMedium.merge(TextStyle(textDirection = TextDirection.Ltr)),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = categoryDisplayName(entry.categoryId, customCategories),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (entry.isFavorite) {
                Icon(
                    VaultIcons.FavoriteFilled,
                    contentDescription = stringResource(R.string.favorite_toggle),
                    tint = MaterialTheme.vaultx.favorite,
                    modifier = Modifier.size(18.dp),
                )
            }
            Icon(
                VaultIcons.ChevronEnd,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
fun NoteRow(note: SecureNote, customCategories: List<CustomCategory> = emptyList(), onClick: () -> Unit) {
    VaultSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        shape = Radii.m,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.m, vertical = Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            TranslucentIconWell(
                icon = VaultIcons.Note,
                tint = MaterialTheme.colorScheme.primary,
                size = 44.dp,
                iconSize = 21.dp,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = categoryDisplayName(note.categoryId, customCategories),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (note.isFavorite) {
                Icon(
                    VaultIcons.FavoriteFilled,
                    contentDescription = stringResource(R.string.favorite_toggle),
                    tint = MaterialTheme.vaultx.favorite,
                    modifier = Modifier.size(18.dp),
                )
            }
            Icon(
                VaultIcons.ChevronEnd,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
