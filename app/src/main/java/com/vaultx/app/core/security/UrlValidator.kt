package com.vaultx.app.core.security

import java.net.URI

/**
 * Validates and normalizes website URLs before launching an external browser intent (spec 34.4, 52 #15).
 * Only http and https URLs with a non-blank host are permitted.
 */
object UrlValidator {
    private val ALLOWED_SCHEMES = setOf("http", "https")

    fun safeBrowserUriString(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() || it.isISOControl() }) return null
        val candidate = if ("://" in trimmed) trimmed else if (':' in trimmed) return null else "https://$trimmed"
        return try {
            val uri = URI(candidate)
            val scheme = uri.scheme?.lowercase() ?: return null
            if (scheme !in ALLOWED_SCHEMES) return null
            val host = uri.host ?: return null
            if (host.isBlank() || '.' !in host) return null
            uri.toASCIIString()
        } catch (_: Exception) {
            null
        }
    }
}
