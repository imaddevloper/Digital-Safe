package com.vaultx.app.autofill

import com.vaultx.app.domain.model.LoginEntry
import java.net.IDN
import java.net.URI
import java.util.Locale

/**
 * Pure, conservative domain and Android package matcher for Autofill (API-independent).
 *
 * Security invariants:
 * - Exact host matching by default (case-insensitive, default ports and trailing dot normalized).
 * - Conservative `www.` equivalence only when explicitly normalized; never matches arbitrary
 *   subdomains or lookalike suffixes (e.g. `evil-example.com` or `example.com.evil.com`).
 * - Never uses substring matching or display labels for trusted identity decisions.
 * - Native Android apps match ONLY via explicit `androidapp://<package.name>` association.
 * - Deleted entries and entries with empty passwords are always excluded from filling.
 */
object AutofillDomainMatcher {
    const val ANDROID_APP_SCHEME = "androidapp://"
    private val PACKAGE_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+$")

    /** Normalizes a URL or bare web domain into an ASCII lowercase host, or null if malformed. */
    fun normalizeHost(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        if (trimmed.startsWith(ANDROID_APP_SCHEME, ignoreCase = true)) return null
        if (trimmed.any { it.isWhitespace() || it.isISOControl() }) return null

        val candidate = when {
            "://" in trimmed -> trimmed
            ':' in trimmed -> return null
            else -> "https://$trimmed"
        }

        val uri = try {
            URI(candidate)
        } catch (_: Exception) {
            return null
        }

        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
        if (scheme != "https" && scheme != "http") return null

        // Reject explicit non-default malformed hosts or empty hosts
        val rawHost = uri.host ?: return null
        val cleanedHost = rawHost.trimEnd('.').lowercase(Locale.ROOT)
        if (cleanedHost.isEmpty() || '.' !in cleanedHost) return null
        if (cleanedHost.startsWith('.') || cleanedHost.contains("..")) return null


        return try {
            val ascii = IDN.toASCII(cleanedHost, IDN.ALLOW_UNASSIGNED).lowercase(Locale.ROOT)
            if (ascii.isBlank() || '.' !in ascii) null else ascii
        } catch (_: Exception) {
            null
        }
    }

    /** Extracts a validated Android package name from an `androidapp://<pkg>` URI string. */
    fun extractAndroidPackage(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (!trimmed.startsWith(ANDROID_APP_SCHEME, ignoreCase = true)) return null
        val pkg = trimmed.substring(ANDROID_APP_SCHEME.length).trimEnd('/').trim()
        return if (PACKAGE_REGEX.matches(pkg)) pkg else null
    }

    /** Checks whether [entry] has a trustworthy website host or explicit `androidapp://` association. */
    fun hasTrustedAssociation(entry: LoginEntry): Boolean {
        return normalizeHost(entry.websiteUrl) != null || extractAndroidPackage(entry.websiteUrl) != null
    }

    /**
     * Returns true if [entry] safely matches the requested [webDomain] and/or [packageName].
     * Deleted entries and entries without a password never match.
     */
    fun matches(
        entry: LoginEntry,
        webDomain: String?,
        packageName: String?,
    ): Boolean {
        if (entry.deletedAt != null || entry.password.isEmpty()) return false
        // A web origin is authoritative. Never fall back to the hosting browser's
        // package name when a domain is present: doing so could expose a browser-linked
        // credential on an unrelated website.
        if (!webDomain.isNullOrBlank()) {
            val normalizedTargetDomain = normalizeHost(webDomain) ?: return false
            val entryHost = normalizeHost(entry.websiteUrl) ?: return false
            return hostsMatch(entryHost, normalizedTargetDomain)
        }

        // Package matching is reserved for native-app forms that provide no web domain.
        val targetPackage = packageName?.trim()?.takeIf { PACKAGE_REGEX.matches(it) } ?: return false
        val entryPackage = extractAndroidPackage(entry.websiteUrl) ?: return false
        return entryPackage == targetPackage
    }

    /** Finds all active matching entries for [webDomain] and/or [packageName], sorted deterministically. */
    fun findMatches(
        entries: List<LoginEntry>,
        webDomain: String?,
        packageName: String?,
    ): List<LoginEntry> {
        if (normalizeHost(webDomain) == null && packageName.isNullOrBlank()) return emptyList()
        return entries
            .filter { matches(it, webDomain, packageName) }
            .sortedWith(
                compareByDescending<LoginEntry> { it.isFavorite }
                    .thenByDescending { it.lastUsedAt ?: 0L }
                    .thenByDescending { it.updatedAt }
                    .thenBy { it.title.lowercase(Locale.ROOT) },
            )
    }

    /**
     * Exact host comparison, plus conservative `www.<host>` <-> `<host>` equivalence only.
     * Does NOT equate arbitrary subdomains (e.g., `sub.example.com` != `example.com`).
     */
    fun hostsMatch(entryHost: String, targetHost: String): Boolean {
        if (entryHost == targetHost) return true
        val strippedEntry = entryHost.removePrefix("www.")
        val strippedTarget = targetHost.removePrefix("www.")
        return strippedEntry == strippedTarget &&
            (entryHost == "www.$strippedEntry" || targetHost == "www.$strippedTarget")
    }

    /**
     * Produces a safe, non-sensitive masked identifier for pre-authentication presentations.
     * Never pass passwords into this function.
     */
    fun maskIdentifier(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val at = trimmed.indexOf('@')
        if (at > 0 && at < trimmed.lastIndex) {
            val local = trimmed.substring(0, at)
            val domain = trimmed.substring(at)
            return if (local.length <= 1) "*$domain" else "${local.first()}***$domain"
        }
        return when {
            trimmed.length <= 2 -> "${trimmed.first()}*"
            trimmed.length <= 4 -> "${trimmed.first()}***"
            else -> "${trimmed.take(2)}***${trimmed.last()}"
        }
    }
}
