package com.vaultx.app.core.security

/**
 * Argon2id parameters. Stored values are untrusted (corrupt or crafted backups), so they are
 * range-checked BEFORE any expensive work (spec 10.2).
 */
data class KdfParams(val memoryKiB: Int, val iterations: Int, val parallelism: Int) {
    fun isWithinBounds(): Boolean =
        memoryKiB in MIN_MEMORY_KIB..MAX_MEMORY_KIB && iterations in 1..MAX_ITERATIONS && parallelism in 1..MAX_PARALLELISM

    companion object {
        const val MIN_MEMORY_KIB = 8 * 1024
        const val MAX_MEMORY_KIB = 256 * 1024
        const val MAX_ITERATIONS = 10
        const val MAX_PARALLELISM = 4

        /** PROVISIONAL (64 MiB, t=3, p=1): must be calibrated on low/mid/high devices (ADR 4, Milestone 10). */
        val DEFAULT = KdfParams(memoryKiB = 64 * 1024, iterations = 3, parallelism = 1)
    }
}
