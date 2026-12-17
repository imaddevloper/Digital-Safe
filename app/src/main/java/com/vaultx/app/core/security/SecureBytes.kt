package com.vaultx.app.core.security

import java.security.SecureRandom

/** The only source of cryptographic randomness (spec 10.4). */
object SecureBytes {
    private val rng = SecureRandom()
    fun random(size: Int): ByteArray = ByteArray(size).also { rng.nextBytes(it) }
}
