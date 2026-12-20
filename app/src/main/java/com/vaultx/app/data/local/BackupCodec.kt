package com.vaultx.app.data.local

import com.vaultx.app.core.security.*
import com.vaultx.app.domain.model.VaultPayload
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.security.KeyPairGenerator
import java.security.spec.ECGenParameterSpec

/**
 * Portable encrypted backup, independent of the device and of the Master Password (spec 13-14).
 *
 * Container v1 (manual password-based):
 * "VLTX" | 1 | kdfId u8 | cipherId u8 | memKiB u32 | iterations u32 | parallelism u8 |
 * salt[16] | ciphertextLen u32 | ciphertext
 *
 * Container v2 (sealed portable automatic backup):
 * "VLTX" | 2 | kdfId u8 | cipherId u8 | memKiB u32 | iterations u32 | parallelism u8 |
 * salt[16] | recipientPubLen u16 | recipientPub | wrappedPrivLen u16 | wrappedPriv |
 * ephPubLen u16 | ephPub | ciphertextLen u32 | ciphertext
 *
 * Parsing validates magic, version, KDF parameter bounds, and exact length BEFORE any expensive work.
 */
class BackupCodec(val kdf: PasswordKdf) {

    class Header(
        val version: Int,
        val params: KdfParams,
        val salt: ByteArray,
        val aad: ByteArray,
        val ciphertextOffset: Int,
        val recipientPub: ByteArray? = null,
        val wrappedPriv: ByteArray? = null,
        val ephPub: ByteArray? = null,
    )

    fun encode(payload: VaultPayload, password: CharArray, params: KdfParams = KdfParams.DEFAULT): ByteArray {
        require(params.isWithinBounds())
        val salt = SecureBytes.random(SALT_LEN)
        val header = v1HeaderBytes(params, salt)
        val key = deriveKey(password, salt, params)
        try {
            val ct = AesGcm.encrypt(key, VaultPayloadCodec.encode(payload), header)
            val bos = ByteArrayOutputStream()
            DataOutputStream(bos).use { it.write(header); it.writeInt(ct.size); it.write(ct) }
            return bos.toByteArray()
        } finally {
            key.fill(0)
        }
    }

    /** Seals [payload] for unattended scheduled backup using only the public part of [bundle]. */
    fun encodeSealed(payload: VaultPayload, bundle: AutoBackupKeyBundle): ByteArray {
        require(bundle.params.isWithinBounds())
        val recipientPubKey = AutoBackupKeyBundle.decodePublicKey(bundle.publicKey)
        val eph = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()
        val ephPub = eph.public.encoded
        val aesKey = AutoBackupKeyBundle.deriveSealedKey(eph.private, recipientPubKey, ephPub, bundle.publicKey)
        return try {
            val header = v2HeaderBytes(bundle.params, bundle.salt, bundle.publicKey, bundle.wrappedPrivateKey, ephPub)
            val ct = AesGcm.encrypt(aesKey, VaultPayloadCodec.encode(payload), header)
            val bos = ByteArrayOutputStream()
            DataOutputStream(bos).use { it.write(header); it.writeInt(ct.size); it.write(ct) }
            bos.toByteArray()
        } finally {
            aesKey.fill(0)
        }
    }

    /** Validates container magic, version, KDF bounds, and exact length without decrypting. */
    fun isValidContainer(bytes: ByteArray): Boolean = try {
        parseHeader(bytes)
        true
    } catch (_: VaultFormatException) {
        false
    }

    fun parseHeader(bytes: ByteArray): Header {
        fun corrupt(): Nothing = throw VaultFormatException(VaultFormatException.Kind.CORRUPT)
        fun unsupported(): Nothing = throw VaultFormatException(VaultFormatException.Kind.UNSUPPORTED)
        if (bytes.size < V1_HEADER_LEN + 4 + AesGcm.NONCE_LEN + AesGcm.TAG_LEN || bytes.size > MAX_FILE_BYTES) corrupt()
        try {
            val input = DataInputStream(ByteArrayInputStream(bytes))
            val magic = ByteArray(MAGIC.size).also { input.readFully(it) }
            if (!magic.contentEquals(MAGIC)) corrupt()
            val ver = input.readUnsignedByte()
            if (ver != VERSION_1 && ver != VERSION_2) unsupported()
            if (input.readUnsignedByte() != VaultMetadata.KDF_ARGON2ID) unsupported()
            if (input.readUnsignedByte() != VaultMetadata.CIPHER_AES256GCM) unsupported()
            val params = KdfParams(input.readInt(), input.readInt(), input.readUnsignedByte())
            if (!params.isWithinBounds()) corrupt() // crafted memory/time bombs are rejected here
            val salt = ByteArray(SALT_LEN).also { input.readFully(it) }

            if (ver == VERSION_1) {
                val len = input.readInt()
                if (len < AesGcm.NONCE_LEN + AesGcm.TAG_LEN || len != bytes.size - V1_HEADER_LEN - 4) corrupt()
                return Header(ver, params, salt, bytes.copyOf(V1_HEADER_LEN), V1_HEADER_LEN + 4)
            }

            // Version 2
            val pubLen = input.readUnsignedShort()
            if (pubLen !in 32..AutoBackupKeyBundle.MAX_PUB_LEN) corrupt()
            val recipientPub = ByteArray(pubLen).also { input.readFully(it) }
            val wrappedLen = input.readUnsignedShort()
            if (wrappedLen !in (AesGcm.NONCE_LEN + AesGcm.TAG_LEN + 1)..AutoBackupKeyBundle.MAX_WRAPPED_PRIV_LEN) corrupt()
            val wrappedPriv = ByteArray(wrappedLen).also { input.readFully(it) }
            val ephLen = input.readUnsignedShort()
            if (ephLen !in 32..AutoBackupKeyBundle.MAX_PUB_LEN) corrupt()
            val ephPub = ByteArray(ephLen).also { input.readFully(it) }

            val headerLen = V1_HEADER_LEN + 2 + pubLen + 2 + wrappedLen + 2 + ephLen
            val ctLen = input.readInt()
            if (ctLen < AesGcm.NONCE_LEN + AesGcm.TAG_LEN || ctLen != bytes.size - headerLen - 4) corrupt()
            return Header(
                version = ver,
                params = params,
                salt = salt,
                aad = bytes.copyOf(headerLen),
                ciphertextOffset = headerLen + 4,
                recipientPub = recipientPub,
                wrappedPriv = wrappedPriv,
                ephPub = ephPub,
            )
        } catch (_: IOException) {
            corrupt()
        }
    }

    /**
     * @throws VaultFormatException for malformed/unsupported files
     * @throws AuthenticationFailedException for a wrong password OR any tampering (indistinguishable by design)
     */
    fun decode(bytes: ByteArray, password: CharArray): VaultPayload {
        val h = parseHeader(bytes)
        if (h.version == VERSION_1) {
            val key = deriveKey(password, h.salt, h.params)
            var plain: ByteArray? = null
            try {
                plain = AesGcm.decrypt(key, bytes.copyOfRange(h.ciphertextOffset, bytes.size), h.aad)
                return VaultPayloadCodec.decode(plain)
            } finally {
                plain?.fill(0)
                key.fill(0)
            }
        }
        val recipientPub = h.recipientPub ?: throw VaultFormatException(VaultFormatException.Kind.CORRUPT)
        val wrappedPriv = h.wrappedPriv ?: throw VaultFormatException(VaultFormatException.Kind.CORRUPT)
        val ephPub = h.ephPub ?: throw VaultFormatException(VaultFormatException.Kind.CORRUPT)
        val bundleAad = AutoBackupKeyBundle.headerBytes(recipientPub, h.params, h.salt)
        val kek = deriveKey(password, h.salt, h.params)
        val privBytes = try {
            AesGcm.decrypt(kek, wrappedPriv, bundleAad)
        } finally {
            kek.fill(0)
        }
        val aesKey = try {
            val privKey = AutoBackupKeyBundle.decodePrivateKey(privBytes)
            val ephKey = AutoBackupKeyBundle.decodePublicKey(ephPub)
            AutoBackupKeyBundle.deriveSealedKey(privKey, ephKey, ephPub, recipientPub)
        } finally {
            privBytes.fill(0)
        }
        var plain: ByteArray? = null
        try {
            plain = AesGcm.decrypt(aesKey, bytes.copyOfRange(h.ciphertextOffset, bytes.size), h.aad)
            return VaultPayloadCodec.decode(plain)
        } finally {
            plain?.fill(0)
            aesKey.fill(0)
        }
    }

    private fun deriveKey(password: CharArray, salt: ByteArray, params: KdfParams): ByteArray {
        val pw = PasswordCodec.toBytes(password)
        try { return kdf.derive(pw, salt, params, AesGcm.KEY_LEN) } finally { pw.fill(0) }
    }

    private fun v1HeaderBytes(params: KdfParams, salt: ByteArray): ByteArray {
        val bos = ByteArrayOutputStream()
        DataOutputStream(bos).use {
            it.write(MAGIC); it.writeByte(VERSION_1); it.writeByte(VaultMetadata.KDF_ARGON2ID); it.writeByte(VaultMetadata.CIPHER_AES256GCM)
            it.writeInt(params.memoryKiB); it.writeInt(params.iterations); it.writeByte(params.parallelism); it.write(salt)
        }
        return bos.toByteArray()
    }

    private fun v2HeaderBytes(
        params: KdfParams,
        salt: ByteArray,
        recipientPub: ByteArray,
        wrappedPriv: ByteArray,
        ephPub: ByteArray,
    ): ByteArray {
        val bos = ByteArrayOutputStream()
        DataOutputStream(bos).use {
            it.write(MAGIC); it.writeByte(VERSION_2); it.writeByte(VaultMetadata.KDF_ARGON2ID); it.writeByte(VaultMetadata.CIPHER_AES256GCM)
            it.writeInt(params.memoryKiB); it.writeInt(params.iterations); it.writeByte(params.parallelism); it.write(salt)
            it.writeShort(recipientPub.size); it.write(recipientPub)
            it.writeShort(wrappedPriv.size); it.write(wrappedPriv)
            it.writeShort(ephPub.size); it.write(ephPub)
        }
        return bos.toByteArray()
    }

    companion object {
        const val VERSION = 1
        const val VERSION_1 = 1
        const val VERSION_2 = 2
        const val SALT_LEN = 16
        const val V1_HEADER_LEN = 4 + 3 + 4 + 4 + 1 + SALT_LEN // 32
        const val HEADER_LEN = V1_HEADER_LEN
        const val MAX_FILE_BYTES = 32 * 1024 * 1024
        private val MAGIC = "VLTX".toByteArray(Charsets.US_ASCII)

        /** Pure structural validation (magic, version, KDF bounds, exact length) without needing a KDF instance. */
        fun isValidHeader(bytes: ByteArray): Boolean {
            if (bytes.size < V1_HEADER_LEN + 4 + AesGcm.NONCE_LEN + AesGcm.TAG_LEN || bytes.size > MAX_FILE_BYTES) return false
            return try {
                val input = DataInputStream(ByteArrayInputStream(bytes))
                val magic = ByteArray(MAGIC.size).also { input.readFully(it) }
                if (!magic.contentEquals(MAGIC)) return false
                val ver = input.readUnsignedByte()
                if (ver != VERSION_1 && ver != VERSION_2) return false
                if (input.readUnsignedByte() != VaultMetadata.KDF_ARGON2ID) return false
                if (input.readUnsignedByte() != VaultMetadata.CIPHER_AES256GCM) return false
                val params = KdfParams(input.readInt(), input.readInt(), input.readUnsignedByte())
                if (!params.isWithinBounds()) return false
                input.skipBytes(SALT_LEN)
                if (ver == VERSION_1) {
                    val len = input.readInt()
                    len >= AesGcm.NONCE_LEN + AesGcm.TAG_LEN && len == bytes.size - V1_HEADER_LEN - 4
                } else {
                    val pubLen = input.readUnsignedShort()
                    if (pubLen !in 32..AutoBackupKeyBundle.MAX_PUB_LEN) return false
                    input.skipBytes(pubLen)
                    val wrappedLen = input.readUnsignedShort()
                    if (wrappedLen !in (AesGcm.NONCE_LEN + AesGcm.TAG_LEN + 1)..AutoBackupKeyBundle.MAX_WRAPPED_PRIV_LEN) return false
                    input.skipBytes(wrappedLen)
                    val ephLen = input.readUnsignedShort()
                    if (ephLen !in 32..AutoBackupKeyBundle.MAX_PUB_LEN) return false
                    input.skipBytes(ephLen)
                    val headerLen = V1_HEADER_LEN + 2 + pubLen + 2 + wrappedLen + 2 + ephLen
                    val ctLen = input.readInt()
                    ctLen >= AesGcm.NONCE_LEN + AesGcm.TAG_LEN && ctLen == bytes.size - headerLen - 4
                }
            } catch (_: IOException) {
                false
            }
        }
    }
}
