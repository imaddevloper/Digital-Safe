package com.vaultx.app.core.update

import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.URI
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets
import java.nio.ByteBuffer

/**
 * Pure, deterministic parser and validator for official GitHub latest-release responses.
 * Zero network calls; safe for direct JVM unit testing.
 */
object GitHubUpdateParser {
    const val OFFICIAL_OWNER = "imaddevloper"
    const val OFFICIAL_REPO = "Digital-Safe"
    const val OFFICIAL_LATEST_RELEASE_ENDPOINT =
        "https://api.github.com/repos/$OFFICIAL_OWNER/$OFFICIAL_REPO/releases/latest"

    private const val OFFICIAL_HOST = "github.com"
    private const val OFFICIAL_RELEASE_TAG_PREFIX = "/$OFFICIAL_OWNER/$OFFICIAL_REPO/releases/tag/"

    // Strictly 3 numeric components, optionally preceded by a single 'v' or 'V'.
    private val STABLE_VERSION_REGEX = Regex("^(\\d+)\\.(\\d+)\\.(\\d+)$")

    fun parseStableVersion(raw: String?): SemanticVersion? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        val normalized = if (trimmed.startsWith('v') || trimmed.startsWith('V')) {
            trimmed.substring(1)
        } else {
            trimmed
        }
        val match = STABLE_VERSION_REGEX.matchEntire(normalized) ?: return null
        val major = match.groupValues[1].toIntOrNull() ?: return null
        val minor = match.groupValues[2].toIntOrNull() ?: return null
        val patch = match.groupValues[3].toIntOrNull() ?: return null
        return SemanticVersion(major, minor, patch)
    }

    /**
     * Strict validation policy for official GitHub release URLs:
     * - Scheme must be `https` (case-insensitive).
     * - Host must be exactly `github.com` (case-insensitive), with no user-info and no port
     *   other than default (`-1`) or `443`.
     * - Query strings and fragments are rejected so only canonical release-tag URLs are opened.
     * - Raw path must start with `/imaddevloper/Digital-Safe/releases/tag/` followed by a single
     *   non-empty path segment.
     * - The tag segment is percent-decoded **exactly once** as strict UTF-8 (rejecting malformed
     *   escapes or invalid UTF-8 sequences). Decoded segments containing `/`, `\`, `..`, `.`,
     *   whitespace, or ISO control characters are rejected.
     * - When [expectedTagName] is provided, the decoded tag segment must match it verbatim.
     */
    fun isValidOfficialReleaseUrl(rawUrl: String?, expectedTagName: String? = null): Boolean {
        if (rawUrl.isNullOrBlank()) return false
        val trimmed = rawUrl.trim()
        if (trimmed.any { it.isWhitespace() || it.isISOControl() }) return false

        val uri = try {
            URI(trimmed)
        } catch (_: Exception) {
            return false
        }

        val scheme = uri.scheme ?: return false
        if (!scheme.equals("https", ignoreCase = true)) return false

        if (uri.userInfo != null || uri.rawUserInfo != null) return false

        val rawAuthority = uri.rawAuthority ?: return false
        if (rawAuthority.contains('@')) return false

        val host = uri.host ?: return false
        if (!host.equals(OFFICIAL_HOST, ignoreCase = true)) return false

        val port = uri.port
        if (port != -1 && port != 443) return false

        if (uri.rawQuery != null || uri.rawFragment != null) return false

        val rawPath = uri.rawPath ?: return false
        if (!rawPath.startsWith(OFFICIAL_RELEASE_TAG_PREFIX)) return false

        val rawTagSegment = rawPath.removePrefix(OFFICIAL_RELEASE_TAG_PREFIX)
        if (rawTagSegment.isEmpty() || rawTagSegment.contains('/')) return false

        val decodedTag = decodePercentOnceStrict(rawTagSegment) ?: return false
        if (
            decodedTag.isEmpty() ||
            decodedTag == "." ||
            decodedTag == ".." ||
            decodedTag.contains('/') ||
            decodedTag.contains('\\') ||
            decodedTag.contains("..") ||
            decodedTag.any { it.isWhitespace() || it.isISOControl() }
        ) {
            return false
        }

        if (expectedTagName != null && decodedTag != expectedTagName.trim()) {
            return false
        }

        return true
    }

    /**
     * Decodes percent-encoded octets exactly once using strict UTF-8 validation.
     * Returns `null` on truncated escapes, non-hex digits, or invalid UTF-8 byte sequences.
     */
    private fun decodePercentOnceStrict(encoded: String): String? {
        val out = ByteArrayOutputStream(encoded.length)
        var i = 0
        while (i < encoded.length) {
            val ch = encoded[i]
            if (ch == '%') {
                if (i + 2 >= encoded.length) return null
                val hi = Character.digit(encoded[i + 1], 16)
                val lo = Character.digit(encoded[i + 2], 16)
                if (hi == -1 || lo == -1) return null
                out.write((hi shl 4) + lo)
                i += 3
            } else {
                val bytes = ch.toString().toByteArray(StandardCharsets.UTF_8)
                out.write(bytes)
                i += 1
            }
        }
        val decoder = StandardCharsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        return try {
            decoder.decode(ByteBuffer.wrap(out.toByteArray())).toString()
        } catch (_: CharacterCodingException) {
            null
        }
    }

    fun parseLatestReleaseJson(jsonText: String, currentVersionRaw: String): UpdateCheckResult {
        val currentVersion = parseStableVersion(currentVersionRaw)
            ?: return UpdateCheckResult.Ignored("invalid_current_version")

        val json = try {
            JSONObject(jsonText)
        } catch (_: Exception) {
            return UpdateCheckResult.Ignored("invalid_json")
        }

        if (json.optBoolean("draft", false)) {
            return UpdateCheckResult.Ignored("draft_release")
        }
        if (json.optBoolean("prerelease", false)) {
            return UpdateCheckResult.Ignored("prerelease")
        }

        if (json.isNull("tag_name")) {
            return UpdateCheckResult.Ignored("missing_tag_name")
        }
        val tagName = json.optString("tag_name", "").trim()
        val remoteVersion = parseStableVersion(tagName)
            ?: return UpdateCheckResult.Ignored("invalid_tag_name")

        if (json.isNull("html_url")) {
            return UpdateCheckResult.Ignored("missing_html_url")
        }
        val htmlUrl = json.optString("html_url", "").trim()
        if (!isValidOfficialReleaseUrl(htmlUrl, expectedTagName = tagName)) {
            return UpdateCheckResult.Ignored("invalid_html_url")
        }

        return if (remoteVersion > currentVersion) {
            UpdateCheckResult.UpdateAvailable(
                ReleaseInfo(
                    version = remoteVersion,
                    tagName = tagName,
                    htmlUrl = htmlUrl,
                ),
            )
        } else {
            UpdateCheckResult.UpToDate
        }
    }
}
