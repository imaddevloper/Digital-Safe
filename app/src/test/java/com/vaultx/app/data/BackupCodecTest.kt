package com.vaultx.app.data

import com.vaultx.app.core.FastKdf
import com.vaultx.app.core.security.*
import com.vaultx.app.data.local.BackupCodec
import com.vaultx.app.domain.model.*
import com.vaultx.app.domain.usecase.BackupMerge
import org.junit.Assert.*
import org.junit.Test

class BackupCodecTest {
    private val codec = BackupCodec(FastKdf())
    private val pw = "backup passphrase".toCharArray()
    private val payload = VaultPayload(profile = Profile("A", "B"), entries = listOf(
        LoginEntry("1", "SecretTitle", password = "SecretPw!", createdAt = 1, updatedAt = 2)))

    @Test fun roundTrip_andNoPlaintextInFile() {
        val bytes = codec.encode(payload, pw)
        assertEquals(payload, codec.decode(bytes, pw))
        val text = String(bytes, Charsets.ISO_8859_1)
        assertFalse(text.contains("SecretTitle") || text.contains("SecretPw"))
        assertTrue(text.startsWith("VLTX"))
    }

    @Test fun wrongPassword_andEveryTamperedByte_rejected() {
        val bytes = codec.encode(payload, pw)
        assertThrows(AuthenticationFailedException::class.java) { codec.decode(bytes, "wrong wrong wrong".toCharArray()) }
        // flip one byte in each region: salt, params (kept in-bounds), ciphertext, tag
        for (i in listOf(15, 31, 40, bytes.size / 2, bytes.size - 1)) {
            val t = bytes.copyOf(); t[i] = (t[i].toInt() xor 1).toByte()
            try { codec.decode(t, pw); fail("tampered byte $i accepted") }
            catch (_: AuthenticationFailedException) {} catch (_: VaultFormatException) {}
        }
    }

    @Test fun truncatedTrailingAndGarbage_rejected() {
        val bytes = codec.encode(payload, pw)
        assertThrows(VaultFormatException::class.java) { codec.decode(bytes.copyOf(bytes.size - 1), pw) }
        assertThrows(VaultFormatException::class.java) { codec.decode(bytes + byteArrayOf(0), pw) }
        assertThrows(VaultFormatException::class.java) { codec.decode(ByteArray(0), pw) }
        assertThrows(VaultFormatException::class.java) { codec.decode(ByteArray(200), pw) }
    }

    @Test fun absurdKdfParams_rejectedBeforeAnyKeyDerivation() {
        val bytes = codec.encode(payload, pw)
        bytes[7] = 0x7F; bytes[8] = -1; bytes[9] = -1; bytes[10] = -1 // memKiB = 2^31-1
        val exploding = BackupCodec(object : PasswordKdf {
            override fun derive(password: ByteArray, salt: ByteArray, params: KdfParams, outLen: Int): ByteArray =
                throw AssertionError("KDF must not run")
        })
        assertThrows(VaultFormatException::class.java) { exploding.decode(bytes, pw) }
    }

    @Test fun mergePlan_neverOverwritesAndSkipsDuplicates() {
        fun e(id: String, t: String, p: String) = LoginEntry(id, t, password = p, createdAt = 0, updatedAt = 0)
        val plan = BackupMerge.plan(
            existing = listOf(e("1", "A", "x")),
            incoming = listOf(e("1", "A-changed", "y"), e("2", "A", "x"), e("3", "C", "z"), e("4", "C", "z")),
        )
        assertEquals(listOf("3"), plan.toAdd.map { it.id })
        assertEquals(3, plan.skipped)
    }
}
