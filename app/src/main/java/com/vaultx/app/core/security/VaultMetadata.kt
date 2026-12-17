package com.vaultx.app.core.security

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException

/**
 * Binary vault header (big-endian):
 * "VLTM" | ver u8 | kdfId u8 | cipherId u8 | memKiB u32 | iterations u32 | parallelism u8 |
 * vaultId[16] | salt[16] | createdAt i64 | wrappedLen u16 | wrappedDek (nonce12+dek32+tag16)
 * Everything before wrappedLen is the AAD of the DEK wrap, so header tampering fails authentication.
 */
class VaultMetadata(
    val vaultId: ByteArray,
    val params: KdfParams,
    val salt: ByteArray,
    val createdAtMillis: Long,
    val wrappedDek: ByteArray,
) {
    fun header(): ByteArray = headerBytes(vaultId, params, salt, createdAtMillis)

    fun toBytes(): ByteArray {
        val bos = ByteArrayOutputStream()
        DataOutputStream(bos).use {
            it.write(header()); it.writeShort(wrappedDek.size); it.write(wrappedDek)
        }
        return bos.toByteArray()
    }

    companion object {
        const val VERSION = 1
        const val KDF_ARGON2ID = 1
        const val CIPHER_AES256GCM = 1
        const val ID_LEN = 16
        const val SALT_LEN = 16
        const val WRAPPED_LEN = AesGcm.NONCE_LEN + AesGcm.KEY_LEN + AesGcm.TAG_LEN
        private const val MAX_SIZE = 512
        private val MAGIC = "VLTM".toByteArray(Charsets.US_ASCII)

        fun headerBytes(vaultId: ByteArray, params: KdfParams, salt: ByteArray, createdAt: Long): ByteArray {
            val bos = ByteArrayOutputStream()
            DataOutputStream(bos).use {
                it.write(MAGIC); it.writeByte(VERSION); it.writeByte(KDF_ARGON2ID); it.writeByte(CIPHER_AES256GCM)
                it.writeInt(params.memoryKiB); it.writeInt(params.iterations); it.writeByte(params.parallelism)
                it.write(vaultId); it.write(salt); it.writeLong(createdAt)
            }
            return bos.toByteArray()
        }

        fun parse(bytes: ByteArray): VaultMetadata {
            fun corrupt(): Nothing = throw VaultFormatException(VaultFormatException.Kind.CORRUPT)
            fun unsupported(): Nothing = throw VaultFormatException(VaultFormatException.Kind.UNSUPPORTED)
            if (bytes.size > MAX_SIZE || bytes.size < MAGIC.size) corrupt()
            try {
                val input = DataInputStream(ByteArrayInputStream(bytes))
                val magic = ByteArray(MAGIC.size).also { input.readFully(it) }
                if (!magic.contentEquals(MAGIC)) corrupt()
                if (input.readUnsignedByte() != VERSION) unsupported()
                if (input.readUnsignedByte() != KDF_ARGON2ID) unsupported()
                if (input.readUnsignedByte() != CIPHER_AES256GCM) unsupported()
                val params = KdfParams(input.readInt(), input.readInt(), input.readUnsignedByte())
                if (!params.isWithinBounds()) corrupt() // reject BEFORE any KDF work
                val id = ByteArray(ID_LEN).also { input.readFully(it) }
                val salt = ByteArray(SALT_LEN).also { input.readFully(it) }
                val created = input.readLong()
                if (input.readUnsignedShort() != WRAPPED_LEN) corrupt()
                val wrapped = ByteArray(WRAPPED_LEN).also { input.readFully(it) }
                if (input.available() != 0) corrupt()
                return VaultMetadata(id, params, salt, created, wrapped)
            } catch (e: IOException) {
                corrupt()
            }
        }
    }
}
