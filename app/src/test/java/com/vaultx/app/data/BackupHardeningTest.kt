package com.vaultx.app.data

import com.vaultx.app.core.FastKdf
import com.vaultx.app.core.backup.RetentionPlanner
import com.vaultx.app.core.backup.SafBackupStorage
import com.vaultx.app.core.backup.StoredBackupEntry
import com.vaultx.app.core.security.AuthenticationFailedException
import com.vaultx.app.core.security.AutoBackupKeyBundle
import com.vaultx.app.core.security.KdfParams
import com.vaultx.app.core.security.VaultCrypto
import com.vaultx.app.core.security.VaultFormatException
import com.vaultx.app.data.local.BackupCodec
import com.vaultx.app.data.local.PayloadValidationIssue
import com.vaultx.app.data.local.VaultFiles
import com.vaultx.app.data.local.VaultPayloadCodec
import com.vaultx.app.data.repository.CreateResult
import com.vaultx.app.data.repository.VaultService
import com.vaultx.app.domain.model.LoginEntry
import com.vaultx.app.domain.model.Profile
import com.vaultx.app.domain.model.SecureNote
import com.vaultx.app.domain.model.VaultPayload
import com.vaultx.app.domain.model.VaultState
import com.vaultx.app.domain.usecase.BackupMerge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.nio.file.Files

class BackupHardeningTest {
    private val kdf = FastKdf()
    private val codec = BackupCodec(kdf)
    private val pw = "strong-backup-passphrase".toCharArray()

    @Test
    fun v1AndV2_roundTrip_andHeaderValidation() {
        val bundle = AutoBackupKeyBundle.generate(pw, kdf)
        val payload = VaultPayload(
            profile = Profile("Nour", "Amine"),
            entries = listOf(LoginEntry("e1", "Mail", password = "pw1", createdAt = 10, updatedAt = 20)),
            notes = listOf(SecureNote("n1", "Recovery", content = "note", createdAt = 10, updatedAt = 20)),
        )
        val v1 = codec.encode(payload, pw)
        assertTrue(BackupCodec.isValidHeader(v1))
        assertTrue(SafBackupStorage.hasValidMagicAndSize(v1))
        assertEquals(payload, codec.decode(v1, pw))

        val sealed = codec.encodeSealed(payload, bundle)
        assertTrue(BackupCodec.isValidHeader(sealed))
        assertTrue(SafBackupStorage.hasValidMagicAndSize(sealed))
        assertEquals(BackupCodec.VERSION_2, codec.parseHeader(sealed).version)
        assertEquals(payload, codec.decode(sealed, pw))
    }

    @Test
    fun v2SealedBackup_wrongPassword_andTamperingRejected() {
        val bundle = AutoBackupKeyBundle.generate(pw, kdf)
        val payload = VaultPayload(
            entries = listOf(LoginEntry("e1", "Bank", password = "secret", createdAt = 1, updatedAt = 2)),
        )
        val sealed = codec.encodeSealed(payload, bundle)
        assertThrows(AuthenticationFailedException::class.java) {
            codec.decode(sealed, "wrong-password-123".toCharArray())
        }
        val tampered = sealed.copyOf().also { it[it.lastIndex] = (it[it.lastIndex].toInt() xor 1).toByte() }
        assertThrows(AuthenticationFailedException::class.java) {
            codec.decode(tampered, pw)
        }
    }

    @Test
    fun invalidHeader_truncated_oversizedLength_andBadKdf_rejected() {
        val payload = VaultPayload(entries = emptyList())
        val v1 = codec.encode(payload, pw)

        val badVer = v1.copyOf().also { it[4] = 99 }
        assertFalse(BackupCodec.isValidHeader(badVer))
        assertThrows(VaultFormatException::class.java) { codec.parseHeader(badVer) }

        val badMagic = v1.copyOf().also { it[0] = 'X'.code.toByte() }
        assertFalse(BackupCodec.isValidHeader(badMagic))

        val truncated = v1.copyOf(v1.size - 5)
        assertFalse(BackupCodec.isValidHeader(truncated))

        val badKdf = v1.copyOf().also { it[7] = 0x7F; it[8] = -1; it[9] = -1; it[10] = -1 }
        assertFalse(BackupCodec.isValidHeader(badKdf))
        assertThrows(VaultFormatException::class.java) { codec.parseHeader(badKdf) }

        // Mismatched declared ciphertext length (trailing byte)
        val trailing = v1 + byteArrayOf(0)
        assertFalse(BackupCodec.isValidHeader(trailing))
    }

    @Test
    fun validateForRestore_detectsDuplicateIdsBlankIdsAndNegativeTimestamps() {
        val bad = VaultPayload(
            entries = listOf(
                LoginEntry("dup", "A", createdAt = 1, updatedAt = 2),
                LoginEntry("dup", "B", createdAt = -1, updatedAt = 2),
                LoginEntry("", "Blank", createdAt = 1, updatedAt = 2),
            ),
            notes = listOf(
                SecureNote("n1", "N1", createdAt = 1, updatedAt = 1),
                SecureNote("n1", "N2", createdAt = 1, updatedAt = 1),
            ),
        )
        val issues = VaultPayloadCodec.validateForRestore(bad)
        assertTrue(PayloadValidationIssue.DUPLICATE_ENTRY_ID in issues)
        assertTrue(PayloadValidationIssue.DUPLICATE_NOTE_ID in issues)
        assertTrue(PayloadValidationIssue.BLANK_ID in issues)
        assertTrue(PayloadValidationIssue.NEGATIVE_TIMESTAMP in issues)

        val good = VaultPayload(
            entries = listOf(LoginEntry("e1", "A", createdAt = 1, updatedAt = 2)),
            notes = listOf(SecureNote("n1", "N1", createdAt = 1, updatedAt = 2)),
        )
        assertTrue(VaultPayloadCodec.validateForRestore(good).isEmpty())
    }

    @Test
    fun mergePlan_handlesCollisionsDeterministicallyWithoutSilentOverwrite() {
        val existing = listOf(
            LoginEntry("id1", "GitHub", username = "dev", password = "old", createdAt = 1, updatedAt = 5),
        )
        val incoming = listOf(
            LoginEntry("id1", "GitHub", username = "dev", password = "new", createdAt = 1, updatedAt = 10),
            LoginEntry("id2", "GitLab", username = "dev", password = "p2", createdAt = 1, updatedAt = 10),
        )
        val plan1 = BackupMerge.plan(existing, incoming)
        val plan2 = BackupMerge.plan(existing, incoming)
        assertEquals(plan1, plan2)
        assertEquals(listOf("id2"), plan1.toAdd.map { it.id })
        assertEquals(1, plan1.conflicts.size)
        assertEquals("id1", plan1.conflicts.single().existing.id)
    }

    @Test
    fun failedRestoreRead_leavesLiveVaultCompletelyUnchanged() = runBlocking {
        val tempDir = Files.createTempDirectory("vaultx_backup_test").toFile()
        try {
            val files = VaultFiles(tempDir)
            val service = VaultService(files, VaultCrypto(kdf), codec, io = Dispatchers.Unconfined, kdfParams = KdfParams.DEFAULT)
            assertEquals(CreateResult.Success, service.createVault(Profile("A", "B"), "master-pass-1".toCharArray()))
            val originalEntry = LoginEntry("orig", "Original", password = "keep", createdAt = 1, updatedAt = 2)
            assertTrue(service.saveEntry(originalEntry))
            val beforeData = files.readData()

            // Craft an encrypted backup containing duplicate entry IDs
            val duplicatePayload = VaultPayload(
                entries = listOf(
                    LoginEntry("dup", "One", createdAt = 1, updatedAt = 2),
                    LoginEntry("dup", "Two", createdAt = 1, updatedAt = 2),
                ),
            )
            val duplicateBackup = codec.encode(duplicatePayload, pw)
            assertEquals(VaultService.BackupReadResult.Invalid, service.readBackup(duplicateBackup, pw))
            assertEquals(VaultService.BackupReadResult.WrongPasswordOrDamaged, service.readBackup(duplicateBackup, "wrong".toCharArray()))

            // Live vault must remain byte-for-byte identical
            assertArrayEquals(beforeData, files.readData())
            val state = service.state.value as VaultState.Unlocked
            assertEquals(listOf("orig"), state.payload.entries.map { it.id })
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun retentionPlanner_neverDeletesJustWrittenOrLastBackup() {
        val files = (1..5).map { i ->
            StoredBackupEntry("uri/$i", "VaultX_Backup_2026-02-0${i}_10-00.vxb", i * 1000L, 512L)
        }
        val toDelete = RetentionPlanner.selectAutomaticToDelete(files, keepCount = 2, justWrittenName = files.first().fileName)
        assertFalse(toDelete.any { it.fileName == files.first().fileName })
        assertTrue(files.size - toDelete.size >= 1)
    }
}
