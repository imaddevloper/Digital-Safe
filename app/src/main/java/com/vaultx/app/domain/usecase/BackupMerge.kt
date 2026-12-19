package com.vaultx.app.domain.usecase

import com.vaultx.app.domain.model.LoginEntry

data class MergeConflict(val existing: LoginEntry, val incoming: LoginEntry)

data class MergePlan(
    val toAdd: List<LoginEntry>,
    val skipped: Int,
    val conflicts: List<MergeConflict> = emptyList(),
)

enum class ConflictResolution { KEEP_EXISTING, KEEP_BOTH, REPLACE_WITH_INCOMING }

/**
 * Merge-only restore by default: existing entries are NEVER overwritten silently (spec 44.2).
 * - Exact duplicate (same id OR identical title/username/email/password): skipped.
 * - Possible conflict (same title+account identifier with different password, or same id with different content):
 *   surfaced for explicit user conflict resolution rather than silently overwritten.
 */
object BackupMerge {
    private fun exactKey(e: LoginEntry) = listOf(e.title, e.username, e.email, e.password)
    private fun identityKey(e: LoginEntry) = listOf(e.title.trim().lowercase(), e.username.trim().lowercase(), e.email.trim().lowercase())

    fun plan(existing: List<LoginEntry>, incoming: List<LoginEntry>): MergePlan {
        val ids = existing.associateByTo(HashMap()) { it.id }
        val exactKeys = existing.mapTo(HashSet()) { exactKey(it) }
        val byIdentity = existing.associateByTo(HashMap()) { identityKey(it) }
        val add = ArrayList<LoginEntry>()
        val conflicts = ArrayList<MergeConflict>()
        var skipped = 0
        for (e in incoming) {
            if (exactKey(e) in exactKeys) {
                skipped++; continue
            }
            val byId = ids[e.id]
            if (byId != null) {
                skipped++
                if (byId != e) conflicts += MergeConflict(byId, e)
                continue
            }
            val byIdent = byIdentity[identityKey(e)]
            if (byIdent != null && byIdent.password != e.password) {
                skipped++
                conflicts += MergeConflict(byIdent, e)
                continue
            }
            ids[e.id] = e
            exactKeys += exactKey(e)
            byIdentity[identityKey(e)] = e
            add += e
        }
        return MergePlan(add, skipped, conflicts)
    }
}
