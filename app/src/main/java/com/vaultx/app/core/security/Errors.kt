package com.vaultx.app.core.security

import java.security.GeneralSecurityException

/** Wrong key, tampered data or truncated ciphertext. Deliberately indistinguishable (spec 30.2). */
class AuthenticationFailedException : GeneralSecurityException("authentication failed")

/** Malformed or unsupported container. Messages never contain data. */
class VaultFormatException(val kind: Kind) : Exception(kind.name) {
    enum class Kind { CORRUPT, UNSUPPORTED }
}
