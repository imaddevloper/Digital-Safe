package com.vaultx.app.domain.usecase

import com.vaultx.app.domain.model.LoginEntry
import com.vaultx.app.domain.model.SecureNote
import com.vaultx.app.domain.model.VaultPayload

/**
 * 30-day soft-deletion retention policy (spec 45).
 * Items older than [RETENTION_MILLIS] are automatically purged on unlock/mutation.
 */
object TrashPolicy {
    const val RETENTION_DAYS = 30L
    const val RETENTION_MILLIS = RETENTION_DAYS * 24L * 60L * 60L * 1000L

    fun daysRemaining(deletedAt: Long, nowMillis: Long): Int {
        val remaining = RETENTION_MILLIS - (nowMillis - deletedAt)
        if (remaining <= 0L) return 0
        val dayMs = 24L * 60L * 60L * 1000L
        return ((remaining + dayMs - 1L) / dayMs).toInt()
    }

    fun isExpired(deletedAt: Long?, nowMillis: Long): Boolean =
        deletedAt != null && (nowMillis - deletedAt) >= RETENTION_MILLIS

    fun purgeExpired(payload: VaultPayload, nowMillis: Long): VaultPayload {
        val keptEntries = payload.entries.filterNot { isExpired(it.deletedAt, nowMillis) }
        val keptNotes = payload.notes.filterNot { isExpired(it.deletedAt, nowMillis) }
        return if (keptEntries.size == payload.entries.size && keptNotes.size == payload.notes.size) {
            payload
        } else {
            payload.copy(entries = keptEntries, notes = keptNotes)
        }
    }

    fun resolveRestoreCategory(categoryId: String, customCategoryIds: Set<String>, builtInIds: Set<String>, fallback: String): String =
        if (categoryId in builtInIds || categoryId in customCategoryIds) categoryId else fallback

    fun activeEntries(entries: List<LoginEntry>) = entries.filter { it.deletedAt == null }
    fun deletedEntries(entries: List<LoginEntry>) = entries.filter { it.deletedAt != null }
    fun activeNotes(notes: List<SecureNote>) = notes.filter { it.deletedAt == null }
    fun deletedNotes(notes: List<SecureNote>) = notes.filter { it.deletedAt != null }
}
