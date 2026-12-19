package com.vaultx.app.core.security

import java.security.GeneralSecurityException
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * AES-256-GCM. Output layout: nonce(12) || ciphertext || tag(16).
 * Each call draws a fresh random 96-bit nonce; keys here encrypt far fewer than 2^32 messages.
 * Any authentication problem raises [AuthenticationFailedException]; partial plaintext is never returned.
 */
object AesGcm {
    const val KEY_LEN = 32
    const val NONCE_LEN = 12
    const val TAG_LEN = 16

    fun encrypt(key: ByteArray, plaintext: ByteArray, aad: ByteArray): ByteArray {
        require(key.size == KEY_LEN) { "bad key size" }
        val nonce = SecureBytes.random(NONCE_LEN)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_LEN * 8, nonce))
        cipher.updateAAD(aad)
        return nonce + cipher.doFinal(plaintext)
    }

    fun decrypt(key: ByteArray, blob: ByteArray, aad: ByteArray): ByteArray {
        require(key.size == KEY_LEN) { "bad key size" }
        if (blob.size < NONCE_LEN + TAG_LEN) throw AuthenticationFailedException()
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"),
                GCMParameterSpec(TAG_LEN * 8, blob, 0, NONCE_LEN),
            )
            cipher.updateAAD(aad)
            cipher.doFinal(blob, NONCE_LEN, blob.size - NONCE_LEN)
        } catch (e: GeneralSecurityException) {
            throw AuthenticationFailedException()
        }
    }
}
