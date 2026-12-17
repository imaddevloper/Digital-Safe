package com.vaultx.app.domain.usecase

import com.vaultx.app.core.security.PasswordStrength
import com.vaultx.app.core.security.Strength
import com.vaultx.app.domain.model.LoginEntry

data class AuditReport(
    val missingPassword: List<LoginEntry>,
    val weak: List<LoginEntry>,
    val reused: List<List<LoginEntry>>,
    val old: List<LoginEntry>,
    val missingDetails: List<LoginEntry> = emptyList(),
) {
    val isClean get() = missingPassword.isEmpty() && weak.isEmpty() && reused.isEmpty() && old.isEmpty()
    val totalIssues get() = missingPassword.size + weak.size + reused.flatten().distinctBy { it.id }.size + old.size
}

/** Pure, in-memory, local-only audit (spec 37). No hashes or indexes are written anywhere. */
object SecurityAudit {
    private const val OLD_AFTER_MILLIS = 180L * 24 * 60 * 60 * 1000

    fun run(entries: List<LoginEntry>, nowMillis: Long): AuditReport {
        val active = entries.filter { it.deletedAt == null }
        val withPw = active.filter { it.password.isNotEmpty() }
        return AuditReport(
            missingPassword = active.filter { it.password.isEmpty() },
            weak = withPw.filter { PasswordStrength.estimate(it.password) <= Strength.WEAK },
            reused = withPw.groupBy { it.password }.values.filter { it.size > 1 },
            old = withPw.filter { nowMillis - it.updatedAt > OLD_AFTER_MILLIS },
            missingDetails = active.filter { it.username.isBlank() && it.email.isBlank() && it.websiteUrl.isBlank() },
        )
    }
}
