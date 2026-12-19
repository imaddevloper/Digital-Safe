package com.vaultx.app.core

import com.vaultx.app.core.security.KdfParams
import com.vaultx.app.core.security.PasswordKdf
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** JVM unit tests cannot load the native Argon2 library; this fast stand-in tests everything around it. */
class FastKdf : PasswordKdf {
    override fun derive(password: ByteArray, salt: ByteArray, params: KdfParams, outLen: Int): ByteArray {
        val spec = PBEKeySpec(String(password, Charsets.UTF_8).toCharArray(), salt, 1000, outLen * 8)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }
}
