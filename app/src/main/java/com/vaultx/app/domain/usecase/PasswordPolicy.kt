package com.vaultx.app.domain.usecase

import com.vaultx.app.core.security.PasswordCodec

enum class PasswordIssue { EMPTY, TOO_SHORT }

/** No arbitrary composition rules (spec 4.2). Length counts Unicode code points. */
object PasswordPolicy {
    const val MIN_LENGTH = 8
    const val RECOMMENDED_LENGTH = 12

    fun validate(password: String): PasswordIssue? = when {
        password.isEmpty() -> PasswordIssue.EMPTY
        password.codePointCount(0, password.length) < MIN_LENGTH -> PasswordIssue.TOO_SHORT
        else -> null
    }

    fun meetsRecommendedLength(password: String) = password.codePointCount(0, password.length) >= RECOMMENDED_LENGTH
    fun matches(a: String, b: String) = PasswordCodec.normalized(a) == PasswordCodec.normalized(b)
}
