package com.vaultx.app.core.update

/**
 * Strictly parsed 3-component stable semantic version (`major.minor.patch`).
 * Prerelease suffixes and build metadata are intentionally rejected by [GitHubUpdateParser.parseStableVersion].
 */
data class SemanticVersion(
    val major: Int,
    val minor: Int,
    val patch: Int,
) : Comparable<SemanticVersion> {
    init {
        require(major >= 0 && minor >= 0 && patch >= 0) { "Version components must be non-negative" }
    }

    override fun compareTo(other: SemanticVersion): Int {
        val majorCmp = major.compareTo(other.major)
        if (majorCmp != 0) return majorCmp
        val minorCmp = minor.compareTo(other.minor)
        if (minorCmp != 0) return minorCmp
        return patch.compareTo(other.patch)
    }

    override fun toString(): String = "$major.$minor.$patch"

    fun toTag(): String = "v$major.$minor.$patch"
}

data class ReleaseInfo(
    val version: SemanticVersion,
    val tagName: String,
    val htmlUrl: String,
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: ReleaseInfo) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data class Ignored(val reason: String) : UpdateCheckResult
}

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data class Available(val release: ReleaseInfo) : UpdateUiState
}
