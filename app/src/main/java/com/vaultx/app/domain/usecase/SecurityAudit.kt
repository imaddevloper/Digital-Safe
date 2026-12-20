package com.vaultx.app.domain.usecase

import com.vaultx.app.autofill.AutofillDomainMatcher
import com.vaultx.app.core.security.PasswordStrength
import com.vaultx.app.core.security.Strength
import com.vaultx.app.domain.model.LoginEntry

enum class AuditSeverity { CRITICAL, WARNING, INFO, GOOD }

/**
 * Safe, immutable audit finding reference.
 * Contains ONLY non-secret metadata needed for display and navigation;
 * never retains a [LoginEntry] reference or any password/secret value.
 */
data class AuditEntryRef(
    val id: String,
    val title: String,
    val accountLabel: String = "",
)

data class AuditReport(
    val missingPassword: List<AuditEntryRef>,
    val weak: List<AuditEntryRef>,
    val reused: List<List<AuditEntryRef>>,
    val old: List<AuditEntryRef>,
    val missingDetails: List<AuditEntryRef> = emptyList(),
    val short: List<AuditEntryRef> = emptyList(),
    val unassociated: List<AuditEntryRef> = emptyList(),
) {
    /** Security issues only; informational items (missingDetails, unassociated) do not mark the vault unclean. */
    val isClean get() =
        missingPassword.isEmpty() && weak.isEmpty() && short.isEmpty() && reused.isEmpty() && old.isEmpty()

    /** Count of distinct entries affected by security findings (excluding informational items). */
    val totalIssues: Int
        get() = missingPassword.size +
            weak.size +
            short.size +
            reused.flatten().distinctBy { it.id }.size +
            old.size

    val severity: AuditSeverity
        get() = when {
            missingPassword.isNotEmpty() || reused.isNotEmpty() -> AuditSeverity.CRITICAL
            weak.isNotEmpty() || short.isNotEmpty() -> AuditSeverity.WARNING
            old.isNotEmpty() || missingDetails.isNotEmpty() || unassociated.isNotEmpty() -> AuditSeverity.INFO
            else -> AuditSeverity.GOOD
        }

    /** Safe representation that never includes plaintext passwords or sensitive entry fields. */
    override fun toString(): String =
        "AuditReport(missingPassword=${missingPassword.size}, weak=${weak.size}, short=${short.size}, " +
            "reusedGroups=${reused.size}, old=${old.size}, missingDetails=${missingDetails.size}, " +
            "unassociated=${unassociated.size})"
}

/**
 * Pure, in-memory, local-only audit (spec 37).
 * - Never writes hashes, fingerprints, or indexes to disk.
 * - Compares passwords strictly as exact, case-sensitive strings in memory.
 * - Returns only [AuditEntryRef] DTOs with zero references to [LoginEntry] or passwords.
 * - Ignores deleted entries and guards against negative or future timestamps.
 */
object SecurityAudit {
    const val OLD_AFTER_MILLIS = 180L * 24 * 60 * 60 * 1000
    const val SHORT_POLICY_MIN_LENGTH = PasswordPolicy.MIN_LENGTH

    private fun LoginEntry.toSafeRef(): AuditEntryRef = AuditEntryRef(
        id = id,
        title = title,
        accountLabel = username.ifEmpty { email },
    )

    fun run(entries: List<LoginEntry>, nowMillis: Long): AuditReport {
        val active = entries.filter { it.deletedAt == null }
        val withPw = active.filter { it.password.isNotEmpty() }

        val short = withPw
            .filter { it.password.codePointCount(0, it.password.length) < SHORT_POLICY_MIN_LENGTH }
            .map { it.toSafeRef() }
        val weak = withPw
            .filter { PasswordStrength.estimate(it.password) <= Strength.WEAK }
            .map { it.toSafeRef() }
        // Exact, case-sensitive in-memory duplicate detection; deterministic group ordering by entry id.
        val reused = withPw
            .groupBy { it.password }
            .values
            .filter { it.size > 1 }
            .map { group -> group.sortedBy { it.id }.map { it.toSafeRef() } }
            .sortedBy { it.firstOrNull()?.id.orEmpty() }

        // Age reminder only when updatedAt is non-negative and not in the future.
        val old = withPw
            .filter { entry ->
                entry.updatedAt >= 0L && entry.updatedAt <= nowMillis && (nowMillis - entry.updatedAt) > OLD_AFTER_MILLIS
            }
            .map { it.toSafeRef() }

        val missingDetails = active
            .filter { it.username.isBlank() && it.email.isBlank() && it.websiteUrl.isBlank() }
            .map { it.toSafeRef() }
        val unassociated = active
            .filter { it.password.isNotEmpty() && !AutofillDomainMatcher.hasTrustedAssociation(it) }
            .map { it.toSafeRef() }

        return AuditReport(
            missingPassword = active.filter { it.password.isEmpty() }.map { it.toSafeRef() },
            weak = weak,
            reused = reused,
            old = old,
            missingDetails = missingDetails,
            short = short,
            unassociated = unassociated,
        )
    }
}
