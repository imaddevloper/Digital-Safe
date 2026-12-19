package com.vaultx.app.core.security

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.spec.ECGenParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.KeyAgreement

/**
 * Portable asymmetric key bundle for unattended weekly backups (spec 15.2).
 *
 * The public key stays on disk so [VaultService] can seal a fresh `.vxb` v2 snapshot while unlocked
 * without storing the Backup Password or Master Password. The matching EC P-256 private key is
 * stored encrypted under `Argon2id(Backup Password, salt)` (AES-256-GCM) inside the bundle itself,
 * so decrypting a scheduled backup on any device still requires only the user's Backup Password.
 */
class AutoBackupKeyBundle(
    val publicKey: ByteArray,
    val params: KdfParams,
    val salt: ByteArray,
    val wrappedPrivateKey: ByteArray,
) {
    fun toBytes(): ByteArray {
        val bos = ByteArrayOutputStream()
        DataOutputStream(bos).use {
            it.write(headerBytes(publicKey, params, salt))
            it.writeShort(wrappedPrivateKey.size)
            it.write(wrappedPrivateKey)
        }
        return bos.toByteArray()
    }

    companion object {
        const val VERSION = 1
        const val MAX_PUB_LEN = 256
        const val MAX_WRAPPED_PRIV_LEN = 512
        private const val MAX_BUNDLE_BYTES = 1024
        private val MAGIC = "VXBK".toByteArray(Charsets.US_ASCII)

        fun generate(backupPassword: CharArray, kdf: PasswordKdf, params: KdfParams = KdfParams.DEFAULT): AutoBackupKeyBundle {
            require(params.isWithinBounds())
            val kp = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()
            val pub = kp.public.encoded
            val priv = kp.private.encoded
            val salt = SecureBytes.random(VaultMetadata.SALT_LEN)
            val header = headerBytes(pub, params, salt)
            val pw = PasswordCodec.toBytes(backupPassword)
            val kek = try {
                kdf.derive(pw, salt, params, AesGcm.KEY_LEN)
            } finally {
                pw.fill(0)
            }
            return try {
                val wrappedPriv = AesGcm.encrypt(kek, priv, header)
                AutoBackupKeyBundle(pub, params, salt, wrappedPriv)
            } finally {
                kek.fill(0)
                priv.fill(0)
            }
        }

        fun parse(bytes: ByteArray): AutoBackupKeyBundle {
            fun corrupt(): Nothing = throw VaultFormatException(VaultFormatException.Kind.CORRUPT)
            fun unsupported(): Nothing = throw VaultFormatException(VaultFormatException.Kind.UNSUPPORTED)
            if (bytes.size > MAX_BUNDLE_BYTES || bytes.size < MAGIC.size + 4) corrupt()
            try {
                val input = DataInputStream(ByteArrayInputStream(bytes))
                val magic = ByteArray(MAGIC.size).also { input.readFully(it) }
                if (!magic.contentEquals(MAGIC)) corrupt()
                if (input.readUnsignedByte() != VERSION) unsupported()
                if (input.readUnsignedByte() != VaultMetadata.KDF_ARGON2ID) unsupported()
                val params = KdfParams(input.readInt(), input.readInt(), input.readUnsignedByte())
                if (!params.isWithinBounds()) corrupt()
                val pubLen = input.readUnsignedShort()
                if (pubLen !in 32..MAX_PUB_LEN) corrupt()
                val pub = ByteArray(pubLen).also { input.readFully(it) }
                val salt = ByteArray(VaultMetadata.SALT_LEN).also { input.readFully(it) }
                val wrappedLen = input.readUnsignedShort()
                if (wrappedLen !in (AesGcm.NONCE_LEN + AesGcm.TAG_LEN + 1)..MAX_WRAPPED_PRIV_LEN) corrupt()
                val wrapped = ByteArray(wrappedLen).also { input.readFully(it) }
                if (input.available() != 0) corrupt()
                return AutoBackupKeyBundle(pub, params, salt, wrapped)
            } catch (_: IOException) {
                corrupt()
            }
        }

        fun headerBytes(pub: ByteArray, params: KdfParams, salt: ByteArray): ByteArray {
            val bos = ByteArrayOutputStream()
            DataOutputStream(bos).use {
                it.write(MAGIC)
                it.writeByte(VERSION)
                it.writeByte(VaultMetadata.KDF_ARGON2ID)
                it.writeInt(params.memoryKiB)
                it.writeInt(params.iterations)
                it.writeByte(params.parallelism)
                it.writeShort(pub.size)
                it.write(pub)
                it.write(salt)
            }
            return bos.toByteArray()
        }

        fun deriveSealedKey(ecPrivate: PrivateKey, peerPublic: PublicKey, ephPubBytes: ByteArray, recipientPubBytes: ByteArray): ByteArray {
            val shared = try {
                KeyAgreement.getInstance("ECDH").apply {
                    init(ecPrivate)
                    doPhase(peerPublic, true)
                }.generateSecret()
            } catch (e: GeneralSecurityException) {
                throw AuthenticationFailedException()
            }
            return try {
                val md = MessageDigest.getInstance("SHA-256")
                md.update("VaultX-Backup-V2".toByteArray(Charsets.US_ASCII))
                md.update(shared)
                md.update(ephPubBytes)
                md.update(recipientPubBytes)
                md.digest()
            } finally {
                shared.fill(0)
            }
        }

        fun decodePublicKey(bytes: ByteArray): PublicKey = try {
            KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(bytes))
        } catch (_: GeneralSecurityException) {
            throw VaultFormatException(VaultFormatException.Kind.CORRUPT)
        }

        fun decodePrivateKey(bytes: ByteArray): PrivateKey = try {
            KeyFactory.getInstance("EC").generatePrivate(PKCS8EncodedKeySpec(bytes))
        } catch (_: GeneralSecurityException) {
            throw AuthenticationFailedException()
        }
    }
}
