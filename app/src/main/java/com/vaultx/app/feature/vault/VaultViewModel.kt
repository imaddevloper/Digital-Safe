package com.vaultx.app.feature.vault

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vaultx.app.R
import com.vaultx.app.data.repository.VaultService
import com.vaultx.app.domain.model.Categories
import com.vaultx.app.domain.model.CustomCategory
import com.vaultx.app.domain.model.LoginEntry
import com.vaultx.app.domain.model.Profile
import com.vaultx.app.domain.model.SecureNote
import com.vaultx.app.domain.model.VaultState
import com.vaultx.app.domain.usecase.TrashPolicy
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@StringRes
fun categoryLabelRes(id: String): Int = when (id) {
    "social" -> R.string.cat_social
    "email" -> R.string.cat_email
    "work" -> R.string.cat_work
    "finance" -> R.string.cat_finance
    "shopping" -> R.string.cat_shopping
    "gaming" -> R.string.cat_gaming
    "education" -> R.string.cat_education
    "wifi" -> R.string.cat_wifi
    else -> R.string.cat_other
}

class VaultViewModel(private val service: VaultService) : ViewModel() {
    val entries: StateFlow<List<LoginEntry>> = service.state
        .map { TrashPolicy.activeEntries((it as? VaultState.Unlocked)?.payload?.entries.orEmpty()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val deletedEntries: StateFlow<List<LoginEntry>> = service.state
        .map { TrashPolicy.deletedEntries((it as? VaultState.Unlocked)?.payload?.entries.orEmpty()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val notes: StateFlow<List<SecureNote>> = service.state
        .map { TrashPolicy.activeNotes((it as? VaultState.Unlocked)?.payload?.notes.orEmpty()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val deletedNotes: StateFlow<List<SecureNote>> = service.state
        .map { TrashPolicy.deletedNotes((it as? VaultState.Unlocked)?.payload?.notes.orEmpty()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val customCategories: StateFlow<List<CustomCategory>> = service.state
        .map {
            (it as? VaultState.Unlocked)?.payload?.customCategories.orEmpty()
                .sortedBy { c -> c.sortOrder }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val profile: StateFlow<Profile?> = service.state
        .map { (it as? VaultState.Unlocked)?.payload?.profile }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Generator -> editor hand-off: in memory only, consumed once, never in a route or saved state (spec 36.4). */
    var handoffPassword: String? = null

    init {
        viewModelScope.launch { service.state.collect { if (it is VaultState.Locked) handoffPassword = null } }
    }

    fun takeHandoffPassword(): String? = handoffPassword.also { handoffPassword = null }

    fun entry(id: String?): LoginEntry? = id?.let { i -> entries.value.firstOrNull { it.id == i } }
    fun note(id: String?): SecureNote? = id?.let { i -> notes.value.firstOrNull { it.id == i } }

    fun isBuiltInCategory(id: String): Boolean = id in Categories.builtIn
    fun customCategoryName(id: String): String? = customCategories.value.firstOrNull { it.id == id }?.name

    suspend fun save(entry: LoginEntry) = service.saveEntry(entry)
    suspend fun markUsed(id: String) = service.markEntryUsed(id)
    suspend fun moveToTrash(id: String) = service.moveEntryToTrash(id)
    suspend fun restoreFromTrash(id: String) = service.restoreEntryFromTrash(id)
    suspend fun deletePermanently(id: String) = service.deleteEntry(id)
    suspend fun emptyTrash() = service.emptyTrash()
    suspend fun setFavorite(id: String, fav: Boolean) = service.setFavorite(id, fav)

    suspend fun saveNote(note: SecureNote) = service.saveNote(note)
    suspend fun setNoteFavorite(id: String, fav: Boolean) = service.setNoteFavorite(id, fav)
    suspend fun moveNoteToTrash(id: String) = service.moveNoteToTrash(id)
    suspend fun restoreNoteFromTrash(id: String) = service.restoreNoteFromTrash(id)
    suspend fun deleteNotePermanently(id: String) = service.permanentlyDeleteNote(id)

    suspend fun saveCategory(category: CustomCategory) = service.saveCustomCategory(category)
    suspend fun reorderCategories(ids: List<String>) = service.reorderCustomCategories(ids)
    suspend fun deleteCategory(id: String, reassignTo: String = Categories.OTHER) = service.deleteCustomCategory(id, reassignTo)

    fun lock() = service.lock()
}
