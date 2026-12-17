package com.vaultx.app.data

import com.vaultx.app.core.FastKdf
import com.vaultx.app.core.security.VaultCrypto
import com.vaultx.app.data.local.BackupCodec
import com.vaultx.app.data.local.SetupStatus
import com.vaultx.app.data.local.VaultFiles
import com.vaultx.app.data.repository.*
import com.vaultx.app.domain.model.*
import com.vaultx.app.domain.usecase.ConflictResolution
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory

class VaultServiceExtendedTest {
    private lateinit var dir: File
    private var now = 1_000_000L
    private val profile = Profile("Omar", "Zaid")
    private val pw = "original master passphrase".toCharArray()

    @Before fun setUp() { dir = createTempDirectory("vaultx_ext").toFile() }
    private fun service() = VaultService(
        VaultFiles(dir), VaultCrypto(FastKdf()), BackupCodec(FastKdf()),
        io = Dispatchers.Unconfined, clock = { now },
    )

    @Test fun changeMasterPassword_rewrapsDek_andRejectsWrongCurrentPassword() = runBlocking {
        val s = service()
        assertEquals(CreateResult.Success, s.createVault(profile, pw))
        s.saveEntry(LoginEntry("1", "Google", password = "pw1", createdAt = now, updatedAt = now))

        assertEquals(
            ChangePasswordResult.WRONG_CURRENT,
            s.changeMasterPassword("wrong current".toCharArray(), "new master passphrase".toCharArray()),
        )

        val newPw = "new master passphrase".toCharArray()
        assertEquals(ChangePasswordResult.SUCCESS, s.changeMasterPassword(pw, newPw))
        s.lock()

        assertEquals(UnlockResult.WRONG_PASSWORD, s.unlock(pw))
        assertEquals(UnlockResult.SUCCESS, s.unlock(newPw))
        assertEquals("pw1", (s.state.value as VaultState.Unlocked).payload.entries.single().password)
    }

    @Test fun trashAndCategoriesAndNotes_roundTrip() = runBlocking {
        val s = service(); s.createVault(profile, pw)
        val cat = CustomCategory("cat_1", "Banking", "card", 0)
        assertTrue(s.saveCustomCategory(cat))
        assertTrue(s.saveEntry(LoginEntry("e1", "Bank", categoryId = "cat_1", password = "p", createdAt = now, updatedAt = now)))
        assertTrue(s.saveNote(SecureNote("n1", "Passport", "123456", categoryId = "cat_1", createdAt = now, updatedAt = now)))

        // Deleting category reassigns entries & notes instead of deleting them
        assertTrue(s.deleteCustomCategory("cat_1", Categories.OTHER))
        val unlocked = (s.state.value as VaultState.Unlocked).payload
        assertTrue(unlocked.customCategories.isEmpty())
        assertEquals(Categories.OTHER, unlocked.entries.single().categoryId)
        assertEquals(Categories.OTHER, unlocked.notes.single().categoryId)

        // Soft delete -> restore -> soft delete -> auto-purge after 30 days
        assertTrue(s.moveEntryToTrash("e1"))
        assertNotNull((s.state.value as VaultState.Unlocked).payload.entries.single().deletedAt)
        assertTrue(s.restoreEntryFromTrash("e1"))
        assertNull((s.state.value as VaultState.Unlocked).payload.entries.single().deletedAt)

        assertTrue(s.moveEntryToTrash("e1"))
        s.lock()
        now += 31L * 24 * 60 * 60 * 1000
        assertEquals(UnlockResult.SUCCESS, s.unlock(pw))
        assertTrue((s.state.value as VaultState.Unlocked).payload.entries.isEmpty())
    }

    @Test fun mergeWithConflicts_replace_andRestoreAsNewVault() = runBlocking {
        val s = service(); s.createVault(profile, pw)
        s.saveEntry(LoginEntry("1", "GitHub", username = "omar", password = "old", createdAt = 1, updatedAt = 1))

        val incoming = VaultPayload(
            profile = Profile("Backup", "User"),
            entries = listOf(
                LoginEntry("1", "GitHub", username = "omar", password = "new", createdAt = 1, updatedAt = 2),
                LoginEntry("2", "GitLab", username = "omar", password = "gl", createdAt = 1, updatedAt = 2),
            ),
            notes = listOf(SecureNote("n1", "SSH Key", "ssh-ed25519...", createdAt = 1, updatedAt = 2)),
        )

        val mergeRes = s.mergeBackup(incoming, mapOf("1" to ConflictResolution.KEEP_BOTH))!!
        assertEquals(2, mergeRes.added)
        val mergedEntries = (s.state.value as VaultState.Unlocked).payload.entries
        assertEquals(3, mergedEntries.size)
        assertEquals(1, (s.state.value as VaultState.Unlocked).payload.notes.size)

        // Restore as new vault in a clean directory
        val dir2 = createTempDirectory("vaultx_restored").toFile()
        val s2 = VaultService(VaultFiles(dir2), VaultCrypto(FastKdf()), BackupCodec(FastKdf()), io = Dispatchers.Unconfined)
        val freshPw = "fresh device master pw".toCharArray()
        assertEquals(CreateResult.Success, s2.restoreAsNewVault(incoming, null, freshPw))
        assertEquals(2, (s2.state.value as VaultState.Unlocked).payload.entries.size)
    }

    @Test fun sealedWeeklyBackup_stagesAndDecryptsWithoutPasswordInStorage() = runBlocking {
        val s = service(); s.createVault(profile, pw)
        s.saveEntry(LoginEntry("1", "Reddit", password = "reddit-secret", createdAt = 1, updatedAt = 1))
        val backupPw = "weekly backup pass 123".toCharArray()
        assertTrue(s.enableAutoBackupKey(backupPw))

        val staged = s.readStagedWeeklyBackup()
        assertNotNull(staged)
        val raw = String(staged!!, Charsets.ISO_8859_1)
        assertFalse(raw.contains("Reddit") || raw.contains("reddit-secret"))

        val read = s.readBackup(staged, backupPw) as VaultService.BackupReadResult.Success
        assertEquals("reddit-secret", read.payload.entries.single().password)
    }

    @Test fun wipeLocalVault_requiresValidMasterPassword() = runBlocking {
        val s = service(); s.createVault(profile, pw)
        assertFalse(s.wipeLocalVault("wrong password".toCharArray()))
        assertEquals(SetupStatus.EXISTS, VaultFiles(dir).status())

        assertTrue(s.wipeLocalVault(pw))
        assertEquals(SetupStatus.NONE, VaultFiles(dir).status())
        assertTrue(s.state.value is VaultState.Locked)
    }
}
