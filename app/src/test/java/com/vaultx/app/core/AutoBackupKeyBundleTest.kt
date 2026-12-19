package com.vaultx.app.core

import com.vaultx.app.core.security.*
import com.vaultx.app.data.local.BackupCodec
import com.vaultx.app.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class AutoBackupKeyBundleTest {
    private val kdf = FastKdf()
    private val codec = BackupCodec(kdf)
    private val backupPw = "portable weekly backup passphrase".toCharArray()

    @Test fun sealedV2Backup_roundTrip_andNoPlaintextLeak() {
        val bundle = AutoBackupKeyBundle.generate(backupPw, kdf)
        val parsedBundle = AutoBackupKeyBundle.parse(bundle.toBytes())
        val payload = VaultPayload(
            profile = Profile("Nadia", "Kamel"),
            entries = listOf(LoginEntry("1", "GitHub", username = "nadia", password = "TopSecretValue!", createdAt = 1, updatedAt = 2)),
            notes = listOf(SecureNote("n1", "Recovery Codes", "1111-2222", createdAt = 1, updatedAt = 2)),
        )
        val v2Bytes = codec.encodeSealed(payload, parsedBundle)
        val raw = String(v2Bytes, Charsets.ISO_8859_1)
        assertTrue(raw.startsWith("VLTX"))
        assertFalse(raw.contains("GitHub") || raw.contains("TopSecretValue") || raw.contains("1111-2222"))
        assertEquals(BackupCodec.VERSION_2, codec.parseHeader(v2Bytes).version)
        assertEquals(payload, codec.decode(v2Bytes, backupPw))
    }

    @Test fun sealedV2Backup_rejectsWrongPassword_tamper_andTruncated() {
        val bundle = AutoBackupKeyBundle.generate(backupPw, kdf)
        val payload = VaultPayload(entries = listOf(LoginEntry("1", "Test", password = "pw", createdAt = 1, updatedAt = 1)))
        val v2Bytes = codec.encodeSealed(payload, bundle)

        assertThrows(AuthenticationFailedException::class.java) {
            codec.decode(v2Bytes, "wrong backup password".toCharArray())
        }
        assertThrows(VaultFormatException::class.java) {
            codec.decode(v2Bytes.copyOf(v2Bytes.size - 1), backupPw)
        }
        for (idx in listOf(15, 35, v2Bytes.size / 2, v2Bytes.size - 1)) {
            val tampered = v2Bytes.copyOf()
            tampered[idx] = (tampered[idx].toInt() xor 1).toByte()
            try {
                codec.decode(tampered, backupPw)
                fail("Tampered byte at $idx was accepted")
            } catch (_: AuthenticationFailedException) {
            } catch (_: VaultFormatException) {
            }
        }
    }

    @Test fun bundleParser_rejectsAbsurdKdfParams() {
        val bytes = AutoBackupKeyBundle.generate(backupPw, kdf).toBytes()
        bytes[6] = 0x7F; bytes[7] = -1; bytes[8] = -1; bytes[9] = -1
        assertThrows(VaultFormatException::class.java) { AutoBackupKeyBundle.parse(bytes) }
    }
}
