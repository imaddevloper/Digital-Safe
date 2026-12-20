package com.vaultx.app.domain

import com.vaultx.app.domain.model.LoginEntry
import com.vaultx.app.domain.usecase.AuditEntryRef
import com.vaultx.app.domain.usecase.AuditSeverity
import com.vaultx.app.domain.usecase.SecurityAudit
import org.junit.Assert.*
import org.junit.Test

class SecurityAuditExtendedTest {
    private val day = 24L * 60 * 60 * 1000
    private val now = 400L * day

    private fun entry(
        id: String,
        pw: String,
        url: String = "https://example.com",
        updatedAt: Long = now,
        deletedAt: Long? = null,
    ) = LoginEntry(
        id = id,
        title = "Title-$id",
        username = "user-$id",
        password = pw,
        websiteUrl = url,
        createdAt = now - 10 * day,
        updatedAt = updatedAt,
        deletedAt = deletedAt,
    )

    @Test
    fun shortPasswords_distinctFromWeakAndUsesCodePoints() {
        val r = SecurityAudit.run(
            listOf(
                entry("short", "Ab1!x"),
                entry("exact8", "Ab1!xYz9"),
                entry("unicode8", "كلمةمرور"),
            ),
            now,
        )
        assertEquals(listOf("short"), r.short.map { it.id })
        assertTrue(r.short.none { it.id == "exact8" })
        assertTrue(r.short.none { it.id == "unicode8" })
    }

    @Test
    fun reusedPasswords_caseSensitiveExactComparison_andNoPrefixCollision() {
        val r = SecurityAudit.run(
            listOf(
                entry("a", "ExactMatch!99"),
                entry("b", "ExactMatch!99"),
                entry("c", "exactmatch!99"),
                entry("d", "ExactMatch!99 "),
                entry("e", "ExactMatch!9"),
            ),
            now,
        )
        assertEquals(1, r.reused.size)
        assertEquals(listOf("a", "b"), r.reused.single().map { it.id })
    }

    @Test
    fun deletedEntries_andFutureOrNegativeTimestamps_handledSafely() {
        val r = SecurityAudit.run(
            listOf(
                entry("del", "1234", updatedAt = 1L, deletedAt = now),
                entry("future", "Zq8#vL2!mXp9@w", updatedAt = now + 10 * day),
                entry("negative", "Zq8#vL2!mXp9@w", updatedAt = -5L),
                entry("old", "Zq8#vL2!mXp9@w", updatedAt = now - 181 * day),
                entry("boundary", "Zq8#vL2!mXp9@w", updatedAt = now - 180 * day),
            ),
            now,
        )
        assertTrue(r.missingPassword.isEmpty())
        assertTrue(r.short.isEmpty())
        assertEquals(listOf("old"), r.old.map { it.id })
    }

    @Test
    fun unassociatedEntries_flaggedInformationalWithoutMakingVaultUnclean() {
        val r = SecurityAudit.run(
            listOf(
                entry("good", "Zq8#vL2!mXp9@w", url = "https://github.com"),
                entry("app", "Kt4\\$mP8@wR2!qL", url = "androidapp://com.example.app"),
                entry("none", "Vx7%nC3#zB5!jM", url = ""),
            ),
            now,
        )
        assertTrue(r.isClean)
        assertEquals(AuditSeverity.INFO, r.severity)
        assertEquals(listOf("none"), r.unassociated.map { it.id })
    }

    @Test
    fun auditReportUsesSafeDtos_andNeverExposesPasswords() {
        val secret = "SuperSecret!Pass#2026"
        val input = listOf(entry("a", secret), entry("b", secret), entry("c", "123"))
        val snapshot = input.toList()
        val r = SecurityAudit.run(input, now)

        assertEquals(snapshot, input) // does not mutate input
        assertFalse(r.toString().contains(secret))
        assertFalse(r.toString().contains("123"))

        val allRefs: List<AuditEntryRef> = r.weak + r.short + r.old + r.missingPassword + r.missingDetails + r.unassociated + r.reused.flatten()
        assertTrue(allRefs.isNotEmpty())
        for (ref in allRefs) {
            assertFalse(ref.toString().contains(secret))
            assertFalse(ref.accountLabel.contains(secret))
        }
        // Determinism
        assertEquals(r, SecurityAudit.run(input, now))
    }

    @Test
    fun largeVault_auditCompletesQuicklyAndDeterministically() {
        val large = (1..1000).map { i ->
            entry("id-$i", if (i % 5 == 0) "shared-pw-99" else "Uniq#$i!PassXw")
        }
        val r1 = SecurityAudit.run(large, now)
        val r2 = SecurityAudit.run(large, now)
        assertEquals(r1, r2)
        assertEquals(1, r1.reused.size)
        assertEquals(200, r1.reused.single().size)
    }
}
