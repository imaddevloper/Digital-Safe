package com.vaultx.app.core.security

import kotlin.math.log2

enum class Strength { VERY_WEAK, WEAK, FAIR, STRONG, VERY_STRONG }

/**
 * Transparent local HEURISTIC, not a cryptographic measurement (spec 28.2): character-pool entropy,
 * discounted for repeats, sequences and human patterns, with a tiny common-password list.
 */
object PasswordStrength {
    private val common = listOf(
        "password", "12345678", "123456789", "1234567890", "qwerty", "iloveyou", "admin", "letmein", "welcome", "abc123",
    )

    fun estimate(password: String): Strength {
        if (password.isEmpty()) return Strength.VERY_WEAK
        val lower = password.lowercase()
        if (common.any { lower.contains(it) && lower.length <= it.length + 4 }) return Strength.VERY_WEAK
        val cps = password.codePoints().toArray()
        var pool = 0
        if (cps.any { it in 'a'.code..'z'.code }) pool += 26
        if (cps.any { it in 'A'.code..'Z'.code }) pool += 26
        if (cps.any { it in '0'.code..'9'.code }) pool += 10
        if (cps.any { it < 128 && !Character.isLetterOrDigit(it) }) pool += 33
        if (cps.any { it >= 128 }) pool += 100
        if (pool == 0) return Strength.VERY_WEAK
        val distinct = cps.toSet().size
        var effective = distinct + (cps.size - distinct) * 0.3
        for (i in 2 until cps.size) {
            val d1 = cps[i] - cps[i - 1]; val d2 = cps[i - 1] - cps[i - 2]
            if ((d1 == 1 || d1 == -1) && d1 == d2) effective -= 1.0
        }
        val bits = maxOf(0.0, effective) * log2(pool.toDouble()) * 0.75
        return when {
            bits < 25 -> Strength.VERY_WEAK
            bits < 40 -> Strength.WEAK
            bits < 60 -> Strength.FAIR
            bits < 80 -> Strength.STRONG
            else -> Strength.VERY_STRONG
        }
    }
}
