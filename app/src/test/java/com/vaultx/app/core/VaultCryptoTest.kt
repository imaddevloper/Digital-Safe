package com.vaultx.app.core

import com.vaultx.app.core.security.*
import org.junit.Assert.*
import org.junit.Test

class VaultCryptoTest {
    private val crypto = VaultCrypto(FastKdf())
    private val params = KdfParams.DEFAULT
    private fun pw(s: String) = s.toCharArray()

    @Test fun roundTrip_unwrapReturnsSameDek() {
        val c = crypto.create(pw("correct horse battery"), params, 1L)
        val parsed = VaultMetadata.parse(c.metadata.toBytes())
        assertArrayEquals(c.dek, crypto.unwrap(pw("correct horse battery"), parsed))
    }

    @Test(expected = AuthenticationFailedException::class) fun wrongPassword_rejected() {
        val c = crypto.create(pw("right password 1"), params, 1L)
        crypto.unwrap(pw("wrong password 1"), c.metadata)
    }

    @Test fun nfcEquivalentPasswords_unlockTheSame() {
        val c = crypto.create(pw("caf\u00e9 password"), params, 1L)        // precomposed é
        crypto.unwrap(pw("cafe\u0301 password"), c.metadata)               // e + combining acute
    }

    @Test fun passwordNotTrimmed() {
        val c = crypto.create(pw("secret phrase 1"), params, 1L)
        assertThrows(AuthenticationFailedException::class.java) { crypto.unwrap(pw("secret phrase 1 "), c.metadata) }
    }

    @Test fun tamperedSaltOrHeader_rejected() {
        val c = crypto.create(pw("some long password"), params, 1L)
        val bytes = c.metadata.toBytes()
        for (index in listOf(14, 24, 35)) { // iterations byte region, vaultId region, salt region
            val t = bytes.copyOf(); t[index] = (t[index].toInt() xor 1).toByte()
            val md = try { VaultMetadata.parse(t) } catch (e: VaultFormatException) { continue }
            assertThrows(AuthenticationFailedException::class.java) { crypto.unwrap(pw("some long password"), md) }
        }
    }

    @Test fun absurdKdfParams_rejectedBeforeWork() {
        val c = crypto.create(pw("some long password"), params, 1L)
        val bytes = c.metadata.toBytes()
        // memKiB u32 sits at offset 7..10: set to 0x7FFFFFFF
        bytes[7] = 0x7F; bytes[8] = -1; bytes[9] = -1; bytes[10] = -1
        val e = assertThrows(VaultFormatException::class.java) { VaultMetadata.parse(bytes) }
        assertEquals(VaultFormatException.Kind.CORRUPT, e.kind)
    }

    @Test fun truncatedAndGarbageMetadata_rejected() {
        val bytes = crypto.create(pw("some long password"), params, 1L).metadata.toBytes()
        assertThrows(VaultFormatException::class.java) { VaultMetadata.parse(bytes.copyOf(bytes.size - 1)) }
        assertThrows(VaultFormatException::class.java) { VaultMetadata.parse(ByteArray(0)) }
        assertThrows(VaultFormatException::class.java) { VaultMetadata.parse(ByteArray(600)) }
    }

    @Test fun payload_roundTripAndTamper() {
        val c = crypto.create(pw("some long password"), params, 1L)
        val blob = crypto.encryptPayload(c.dek, c.metadata.vaultId, "hello".toByteArray())
        assertEquals("hello", String(crypto.decryptPayload(c.dek, c.metadata.vaultId, blob)))
        val t = blob.copyOf(); t[t.size - 1] = (t[t.size - 1].toInt() xor 1).toByte()
        assertThrows(AuthenticationFailedException::class.java) { crypto.decryptPayload(c.dek, c.metadata.vaultId, t) }
        assertThrows(AuthenticationFailedException::class.java) { crypto.decryptPayload(c.dek, SecureBytes.random(16), blob) }
        assertThrows(VaultFormatException::class.java) { crypto.decryptPayload(c.dek, c.metadata.vaultId, blob.copyOf(10)) }
    }

    @Test fun noncesAreUnique() {
        val key = SecureBytes.random(32)
        val seen = HashSet<String>()
        repeat(2000) { assertTrue(seen.add(AesGcm.encrypt(key, byteArrayOf(1), byteArrayOf()).copyOf(12).joinToString())) }
    }

    @Test fun rewrap_switchesPasswordWithoutChangingDek() {
        val c = crypto.create(pw("old password 12"), params, 1L)
        val md2 = crypto.rewrap(pw("new password 34"), c.dek, c.metadata)
        assertArrayEquals(c.dek, crypto.unwrap(pw("new password 34"), md2))
        assertThrows(AuthenticationFailedException::class.java) { crypto.unwrap(pw("old password 12"), md2) }
        assertFalse(c.metadata.salt.contentEquals(md2.salt))
    }
}
