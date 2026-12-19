package com.vaultx.app.core.security

import java.security.SecureRandom

fun interface RandomInt { fun next(bound: Int): Int }

/** SecureRandom.nextInt(bound) is uniform (rejection sampling): no modulo bias (spec 36.3). */
object SecureRandomInt : RandomInt {
    private val rng = SecureRandom()
    override fun next(bound: Int) = rng.nextInt(bound)
}

data class GeneratorOptions(
    val length: Int = 20,
    val lower: Boolean = true,
    val upper: Boolean = true,
    val digits: Boolean = true,
    val symbols: Boolean = true,
    val excludeAmbiguous: Boolean = false,
)

object PasswordGenerator {
    const val MIN_LENGTH = 8
    const val MAX_LENGTH = 64
    private const val LOWER = "abcdefghijklmnopqrstuvwxyz"
    private const val UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    private const val DIGITS = "0123456789"
    private const val SYMBOLS = "!@#\$%^&*()-_=+[]{};:,.?"
    private const val AMBIGUOUS = "O0oIl1|"

    /** @throws IllegalArgumentException if no group is selected or the length is out of range. */
    fun generate(o: GeneratorOptions, rng: RandomInt = SecureRandomInt): String {
        val groups = buildList {
            if (o.lower) add(LOWER); if (o.upper) add(UPPER); if (o.digits) add(DIGITS); if (o.symbols) add(SYMBOLS)
        }.map { g -> if (o.excludeAmbiguous) g.filter { it !in AMBIGUOUS } else g }
        require(groups.isNotEmpty()) { "no character group selected" }
        require(o.length in MIN_LENGTH..MAX_LENGTH && o.length >= groups.size) { "invalid length" }
        val all = groups.joinToString("")
        val out = CharArray(o.length)
        groups.forEachIndexed { i, g -> out[i] = g[rng.next(g.length)] } // one from every selected group
        for (i in groups.size until o.length) out[i] = all[rng.next(all.length)]
        for (i in out.size - 1 downTo 1) { // Fisher-Yates
            val j = rng.next(i + 1); val t = out[i]; out[i] = out[j]; out[j] = t
        }
        return String(out)
    }
}
