package com.vaultx.app.core

import com.vaultx.app.core.backup.RetentionPlanner
import com.vaultx.app.core.backup.StoredBackupEntry
import com.vaultx.app.domain.model.Categories
import com.vaultx.app.domain.model.LoginEntry
import com.vaultx.app.domain.model.SecureNote
import com.vaultx.app.domain.model.VaultPayload
import com.vaultx.app.domain.usecase.TrashPolicy
import org.junit.Assert.*
import org.junit.Test

class RetentionAndTrashTest {

    @Test fun retention_keepsNewestN_andNeverDeletesLastValidBackup() {
        val files = (1..6).map { i ->
            StoredBackupEntry("uri/$i", "VaultX_Backup_2026-01-0${i}_00-00.vxb", i * 1000L, 1024L)
        }
        val toDelete = RetentionPlanner.selectAutomaticToDelete(files, keepCount = 4, justWrittenName = files.last().fileName)
        assertEquals(2, toDelete.size)
        assertEquals(listOf("uri/2", "uri/1"), toDelete.map { it.uriString })

        // Even if keepCount is 0, at least 1 backup must remain
        val single = listOf(files.first())
        assertTrue(RetentionPlanner.selectAutomaticToDelete(single, keepCount = 0).isEmpty())
    }

    @Test fun trashPolicy_purgesAfter30Days_andResolvesMissingCategory() {
        val day = 24L * 60 * 60 * 1000
        val now = 100L * day
        val payload = VaultPayload(
            entries = listOf(
                LoginEntry("keep", "Keep", createdAt = 1, updatedAt = 1, deletedAt = now - 10 * day),
                LoginEntry("expired", "Old", createdAt = 1, updatedAt = 1, deletedAt = now - 31 * day),
            ),
            notes = listOf(
                SecureNote("nKeep", "KeepNote", createdAt = 1, updatedAt = 1, deletedAt = null),
                SecureNote("nExp", "OldNote", createdAt = 1, updatedAt = 1, deletedAt = now - 30 * day),
            ),
        )
        val cleaned = TrashPolicy.purgeExpired(payload, now)
        assertEquals(listOf("keep"), cleaned.entries.map { it.id })
        assertEquals(listOf("nKeep"), cleaned.notes.map { it.id })

        assertEquals(20, TrashPolicy.daysRemaining(now - 10 * day, now))
        assertEquals(
            Categories.OTHER,
            TrashPolicy.resolveRestoreCategory("deleted_cat", emptySet(), Categories.builtIn.toSet(), Categories.OTHER),
        )
        assertEquals(
            "custom_1",
            TrashPolicy.resolveRestoreCategory("custom_1", setOf("custom_1"), Categories.builtIn.toSet(), Categories.OTHER),
        )
    }
}
