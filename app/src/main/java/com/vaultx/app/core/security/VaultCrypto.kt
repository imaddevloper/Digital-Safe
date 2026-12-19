package com.vaultx.app.core.security

/**
 * Envelope encryption (spec 10.1): random DEK encrypts the vault; KEK = Argon2id(password, salt)
 * wraps the DEK. The password-derived key never touches vault data directly.
 * Contains no I/O, so it is fully unit-testable with a fast fake [PasswordKdf].
 */
class VaultCrypto(private val kdf: PasswordKdf) {

    class Created(val metadata: VaultMetadata, val dek: ByteArray)

    fun create(password: CharArray, params: KdfParams, nowMillis: Long): Created {
        require(params.isWithinBounds())
        val vaultId = SecureBytes.random(VaultMetadata.ID_LEN)
        val dek = SecureBytes.random(AesGcm.KEY_LEN)
        return try {
            Created(wrap(password, dek, vaultId, params, nowMillis), dek)
        } catch (t: Throwable) {
            dek.fill(0); throw t
        }
    }

    /** Master Password change: fresh salt, same DEK, so vault data is not re-encrypted (spec 10.5). */
    fun rewrap(newPassword: CharArray, dek: ByteArray, old: VaultMetadata, params: KdfParams = old.params): VaultMetadata =
        wrap(newPassword, dek, old.vaultId, params, old.createdAtMillis)

    /** @throws AuthenticationFailedException on a wrong password or any header/wrap tampering. */
    fun unwrap(password: CharArray, metadata: VaultMetadata): ByteArray {
        val pw = PasswordCodec.toBytes(password)
        val kek = try {
            kdf.derive(pw, metadata.salt, metadata.params, AesGcm.KEY_LEN)
        } finally {
            pw.fill(0)
        }
        try {
            val dek = AesGcm.decrypt(kek, metadata.wrappedDek, metadata.header())
            if (dek.size != AesGcm.KEY_LEN) throw AuthenticationFailedException()
            return dek
        } finally {
            kek.fill(0)
        }
    }

    fun encryptPayload(dek: ByteArray, vaultId: ByteArray, plaintext: ByteArray): ByteArray =
        PAYLOAD_MAGIC + byteArrayOf(PAYLOAD_VERSION) + AesGcm.encrypt(dek, plaintext, payloadAad(vaultId))

    fun decryptPayload(dek: ByteArray, vaultId: ByteArray, blob: ByteArray): ByteArray {
        val headerLen = PAYLOAD_MAGIC.size + 1
        if (blob.size < headerLen + AesGcm.NONCE_LEN + AesGcm.TAG_LEN || blob.size > MAX_PAYLOAD_BYTES)
            throw VaultFormatException(VaultFormatException.Kind.CORRUPT)
        if (!blob.copyOfRange(0, PAYLOAD_MAGIC.size).contentEquals(PAYLOAD_MAGIC))
            throw VaultFormatException(VaultFormatException.Kind.CORRUPT)
        if (blob[PAYLOAD_MAGIC.size] != PAYLOAD_VERSION)
            throw VaultFormatException(VaultFormatException.Kind.UNSUPPORTED)
        return AesGcm.decrypt(dek, blob.copyOfRange(headerLen, blob.size), payloadAad(vaultId))
    }

    private fun wrap(password: CharArray, dek: ByteArray, vaultId: ByteArray, params: KdfParams, createdAt: Long): VaultMetadata {
        val salt = SecureBytes.random(VaultMetadata.SALT_LEN)
        val header = VaultMetadata.headerBytes(vaultId, params, salt, createdAt)
        val pw = PasswordCodec.toBytes(password)
        val kek = try {
            kdf.derive(pw, salt, params, AesGcm.KEY_LEN)
        } finally {
            pw.fill(0)
        }
        try {
            return VaultMetadata(vaultId, params, salt, createdAt, AesGcm.encrypt(kek, dek, header))
        } finally {
            kek.fill(0)
        }
    }

    private fun payloadAad(vaultId: ByteArray) = PAYLOAD_MAGIC + byteArrayOf(PAYLOAD_VERSION) + vaultId

    private companion object {
        val PAYLOAD_MAGIC = "VLTD".toByteArray(Charsets.US_ASCII)
        const val PAYLOAD_VERSION: Byte = 1
        const val MAX_PAYLOAD_BYTES = 32 * 1024 * 1024
    }
}
