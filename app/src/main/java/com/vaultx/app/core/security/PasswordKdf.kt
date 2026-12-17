package com.vaultx.app.core.security

import com.lambdapioneer.argon2kt.Argon2Kt
import com.lambdapioneer.argon2kt.Argon2Mode

interface PasswordKdf {
    /** Blocking and CPU/memory heavy: never call on the main thread. */
    fun derive(password: ByteArray, salt: ByteArray, params: KdfParams, outLen: Int): ByteArray
}

/** Argon2id via the argon2kt wrapper of the reference C implementation. Verify API on version bumps. */
class Argon2KtKdf : PasswordKdf {
    private val argon2 = Argon2Kt()
    override fun derive(password: ByteArray, salt: ByteArray, params: KdfParams, outLen: Int): ByteArray {
        require(params.isWithinBounds()) { "KDF parameters out of bounds" }
        val result = argon2.hash(
            Argon2Mode.ARGON2_ID, password, salt,
            params.iterations, params.memoryKiB, params.parallelism, outLen,
        )
        return result.rawHashAsByteArray()
    }
}
