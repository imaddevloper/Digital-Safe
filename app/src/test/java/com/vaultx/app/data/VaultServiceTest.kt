package com.vaultx.app.data

import com.vaultx.app.core.FastKdf
import com.vaultx.app.core.security.VaultCrypto
import com.vaultx.app.data.local.BackupCodec
import com.vaultx.app.data.local.SetupStatus
import com.vaultx.app.data.local.VaultFiles
import com.vaultx.app.data.repository.*
import com.vaultx.app.domain.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory

class VaultServiceTest {
    private lateinit var dir: File
    private val profile = Profile("Sara", "Ali")
    private val pw = "a long master passphrase".toCharArray()

    @Before fun setUp() { dir = createTempDirectory("vaultx").toFile() }
    private fun service() = VaultService(VaultFiles(dir), VaultCrypto(FastKdf()), BackupCodec(FastKdf()), io = Dispatchers.Unconfined)
    private fun entry(id: String, title: String = "Instagram", password: String = "pw-1") =
        LoginEntry(id = id, title = title, password = password, createdAt = 1, updatedAt = 1)

    @Test fun create_thenUnlockInFreshServiceInstance() = runBlocking {
        val s = service()
        assertEquals(CreateResult.Success, s.createVault(profile, pw))
        assertTrue(s.state.value is VaultState.Unlocked)
        val s2 = service() // simulates process restart: nothing in memory
        assertTrue(s2.state.value is VaultState.Locked)
        assertEquals(UnlockResult.SUCCESS, s2.unlock(pw))
        assertEquals(profile, (s2.state.value as VaultState.Unlocked).payload.profile)
    }

    @Test fun wrongPassword_doesNotUnlockOrCorrupt() = runBlocking {
        service().createVault(profile, pw)
        val s = service()
        repeat(3) { assertEquals(UnlockResult.WRONG_PASSWORD, s.unlock("nope nope nope".toCharArray())) }
        assertEquals(UnlockResult.SUCCESS, s.unlock(pw))
    }

    @Test fun secondCreate_neverReplacesExistingVault() = runBlocking {
        service().createVault(profile, pw)
        assertEquals(CreateResult.AlreadyExists, service().createVault(profile, "other password 1".toCharArray()))
        assertEquals(UnlockResult.SUCCESS, service().unlock(pw))
    }

    @Test fun entries_persistEncrypted_andSurviveRestart() = runBlocking {
        val s = service(); s.createVault(profile, pw)
        assertTrue(s.saveEntry(entry("1", password = "SuperSecret-XYZ")))
        val raw = File(dir, "data.vxv").readBytes()
        assertFalse(String(raw, Charsets.ISO_8859_1).contains("SuperSecret-XYZ"))
        assertFalse(String(raw, Charsets.ISO_8859_1).contains("Instagram"))
        val s2 = service(); s2.unlock(pw)
        assertEquals("SuperSecret-XYZ", (s2.state.value as VaultState.Unlocked).payload.entries.single().password)
        assertTrue(s2.deleteEntry("1"))
        assertTrue((s2.state.value as VaultState.Unlocked).payload.entries.isEmpty())
    }

    @Test fun tamperedData_reportedAsCorrupt() = runBlocking {
        service().createVault(profile, pw)
        val f = File(dir, "data.vxv"); val b = f.readBytes(); b[b.size - 1] = (b[b.size - 1].toInt() xor 1).toByte(); f.writeBytes(b)
        assertEquals(UnlockResult.CORRUPT, service().unlock(pw))
    }

    @Test fun truncatedMetadata_reportedAsCorrupt() = runBlocking {
        service().createVault(profile, pw)
        val f = File(dir, "metadata.vxm"); f.writeBytes(f.readBytes().copyOf(20))
        assertEquals(UnlockResult.CORRUPT, service().unlock(pw))
    }

    @Test fun interruptedSetup_isDetectedAndCleanedOnNextCreate() = runBlocking {
        File(dir, "data.vxv").writeBytes(byteArrayOf(1, 2, 3)) // data written, metadata never was
        assertEquals(SetupStatus.INCOMPLETE, VaultFiles(dir).status())
        assertEquals(CreateResult.Success, service().createVault(profile, pw))
        assertEquals(SetupStatus.EXISTS, VaultFiles(dir).status())
    }

    @Test fun lock_dropsDecryptedState() = runBlocking {
        val s = service(); s.createVault(profile, pw); s.lock()
        assertTrue(s.state.value is VaultState.Locked)
        assertFalse(s.saveEntry(entry("1")))
    }

    @Test fun backup_roundTrip_mergeOnlyAddsNew_neverOverwrites() = runBlocking {
        val a = service(); a.createVault(profile, pw)
        a.saveEntry(entry("1", "Instagram", "pw-A")); a.saveEntry(entry("2", "Facebook", "pw-B"))
        val bytes = a.createBackup("backup pass 123".toCharArray())!!
        assertFalse(String(bytes, Charsets.ISO_8859_1).contains("Instagram"))

        val dir2 = createTempDirectory("vaultx2").toFile()
        val b = VaultService(VaultFiles(dir2), VaultCrypto(FastKdf()), BackupCodec(FastKdf()), io = Dispatchers.Unconfined)
        b.createVault(Profile("X", "Y"), "another master pw".toCharArray())
        b.saveEntry(entry("2", "Facebook", "DIFFERENT")) // same id as backup entry 2 -> must be kept untouched
        val read = b.readBackup(bytes, "backup pass 123".toCharArray()) as VaultService.BackupReadResult.Success
        assertEquals(1, b.planMerge(read.payload.entries).toAdd.size)
        val r = b.mergeEntries(read.payload.entries)!!
        assertEquals(1, r.added); assertEquals(1, r.skipped)
        val entries = (b.state.value as VaultState.Unlocked).payload.entries
        assertEquals("DIFFERENT", entries.first { it.id == "2" }.password)
        assertEquals(2, entries.size)
    }

    @Test fun backup_wrongPasswordAndTamper_changeNothing() = runBlocking {
        val s = service(); s.createVault(profile, pw); s.saveEntry(entry("1"))
        val bytes = s.createBackup("backup pass 123".toCharArray())!!
        assertEquals(VaultService.BackupReadResult.WrongPasswordOrDamaged, s.readBackup(bytes, "nope nope nope".toCharArray()))
        val t = bytes.copyOf(); t[t.size - 3] = (t[t.size - 3].toInt() xor 1).toByte()
        assertEquals(VaultService.BackupReadResult.WrongPasswordOrDamaged, s.readBackup(t, "backup pass 123".toCharArray()))
        assertEquals(VaultService.BackupReadResult.Invalid, s.readBackup(bytes.copyOf(bytes.size - 5), "backup pass 123".toCharArray()))
        assertEquals(1, (s.state.value as VaultState.Unlocked).payload.entries.size)
    }

    @Test fun createBackup_requiresUnlockedVault() = runBlocking {
        val s = service(); s.createVault(profile, pw); s.lock()
        assertNull(s.createBackup("backup pass 123".toCharArray()))
    }
}
