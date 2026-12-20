package com.vaultx.app.core.update

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger

@OptIn(ExperimentalCoroutinesApi::class)
class UpdateCheckerTest {

    // --- Version Parsing & Comparison ---

    @Test
    fun parseStableVersion_acceptsLeadingVAndPlainSemver() {
        assertEquals(SemanticVersion(1, 1, 1), GitHubUpdateParser.parseStableVersion("1.1.1"))
        assertEquals(SemanticVersion(1, 1, 1), GitHubUpdateParser.parseStableVersion("v1.1.1"))
        assertEquals(SemanticVersion(1, 2, 0), GitHubUpdateParser.parseStableVersion("  V1.2.0  "))
    }

    @Test
    fun parseStableVersion_rejectsMalformedAndPrereleaseTags() {
        assertNull(GitHubUpdateParser.parseStableVersion(null))
        assertNull(GitHubUpdateParser.parseStableVersion(""))
        assertNull(GitHubUpdateParser.parseStableVersion("   "))
        assertNull(GitHubUpdateParser.parseStableVersion("1.2"))
        assertNull(GitHubUpdateParser.parseStableVersion("v1.2.3.4"))
        assertNull(GitHubUpdateParser.parseStableVersion("v1.2.0-beta.1"))
        assertNull(GitHubUpdateParser.parseStableVersion("1.2.0-rc.1"))
        assertNull(GitHubUpdateParser.parseStableVersion("v1.2.0+build.5"))
        assertNull(GitHubUpdateParser.parseStableVersion("vv1.2.0"))
        assertNull(GitHubUpdateParser.parseStableVersion("release-1.2.0"))
    }

    @Test
    fun semanticVersionComparison_handlesNumericOrderingCorrectly() {
        val v111 = SemanticVersion(1, 1, 1)
        val v112 = SemanticVersion(1, 1, 2)
        val v120 = SemanticVersion(1, 2, 0)
        val v1100 = SemanticVersion(1, 10, 0)
        val v200 = SemanticVersion(2, 0, 0)

        assertTrue(v112 > v111)
        assertTrue(v120 > v112)
        assertTrue(v1100 > v120)
        assertTrue(v200 > v1100)
        assertEquals(0, v111.compareTo(SemanticVersion(1, 1, 1)))
        assertFalse(SemanticVersion(1, 1, 0) > v111)
    }

    // --- API Parsing & Filtering ---

    private fun releaseJson(
        tag: String = "v1.2.0",
        htmlUrl: String = "https://github.com/imaddevloper/Digital-Safe/releases/tag/v1.2.0",
        draft: Boolean = false,
        prerelease: Boolean = false,
    ): String = """
        {
          "tag_name": "$tag",
          "html_url": "$htmlUrl",
          "draft": $draft,
          "prerelease": $prerelease
        }
    """.trimIndent()

    @Test
    fun parseLatestReleaseJson_newerValidStableReleaseReturnsUpdateAvailable() {
        val result = GitHubUpdateParser.parseLatestReleaseJson(
            jsonText = releaseJson(
                tag = "v1.10.0",
                htmlUrl = "https://github.com/imaddevloper/Digital-Safe/releases/tag/v1.10.0",
            ),
            currentVersionRaw = "1.1.1",
        )
        assertTrue(result is UpdateCheckResult.UpdateAvailable)
        val release = (result as UpdateCheckResult.UpdateAvailable).release
        assertEquals(SemanticVersion(1, 10, 0), release.version)
        assertEquals("v1.10.0", release.tagName)
        assertEquals("https://github.com/imaddevloper/Digital-Safe/releases/tag/v1.10.0", release.htmlUrl)
    }

    @Test
    fun parseLatestReleaseJson_rejectsMismatchedTagAndUrl() {
        val result = GitHubUpdateParser.parseLatestReleaseJson(
            jsonText = releaseJson(
                tag = "v1.2.0",
                htmlUrl = "https://github.com/imaddevloper/Digital-Safe/releases/tag/v9.9.9",
            ),
            currentVersionRaw = "1.1.1",
        )
        assertTrue(result is UpdateCheckResult.Ignored)
    }

    @Test
    fun parseLatestReleaseJson_equalOrLowerReturnsUpToDate() {
        assertEquals(
            UpdateCheckResult.UpToDate,
            GitHubUpdateParser.parseLatestReleaseJson(
                releaseJson(
                    tag = "v1.1.1",
                    htmlUrl = "https://github.com/imaddevloper/Digital-Safe/releases/tag/v1.1.1",
                ),
                "1.1.1",
            ),
        )
        assertEquals(
            UpdateCheckResult.UpToDate,
            GitHubUpdateParser.parseLatestReleaseJson(
                releaseJson(
                    tag = "v1.1.0",
                    htmlUrl = "https://github.com/imaddevloper/Digital-Safe/releases/tag/v1.1.0",
                ),
                "1.1.1",
            ),
        )
    }

    @Test
    fun parseLatestReleaseJson_filtersDraftPrereleaseAndInvalidFields() {
        assertTrue(GitHubUpdateParser.parseLatestReleaseJson(releaseJson(draft = true), "1.1.1") is UpdateCheckResult.Ignored)
        assertTrue(GitHubUpdateParser.parseLatestReleaseJson(releaseJson(prerelease = true), "1.1.1") is UpdateCheckResult.Ignored)
        assertTrue(GitHubUpdateParser.parseLatestReleaseJson(releaseJson(tag = "v1.2.0-beta.1"), "1.1.1") is UpdateCheckResult.Ignored)
        assertTrue(GitHubUpdateParser.parseLatestReleaseJson("""{"html_url":"https://github.com/imaddevloper/Digital-Safe/releases/tag/v1.2.0"}""", "1.1.1") is UpdateCheckResult.Ignored)
        assertTrue(GitHubUpdateParser.parseLatestReleaseJson("""{"tag_name":"v1.2.0"}""", "1.1.1") is UpdateCheckResult.Ignored)
        assertTrue(GitHubUpdateParser.parseLatestReleaseJson("{not valid json", "1.1.1") is UpdateCheckResult.Ignored)
    }

    // --- Task A: Strict URL Validation & Release Identity ---

    @Test
    fun isValidOfficialReleaseUrl_acceptsOfficialHttpsMatchingTagAndValidSinglePercentEncoding() {
        assertTrue(
            GitHubUpdateParser.isValidOfficialReleaseUrl(
                "https://github.com/imaddevloper/Digital-Safe/releases/tag/v1.2.0",
                expectedTagName = "v1.2.0",
            ),
        )
        assertTrue(
            GitHubUpdateParser.isValidOfficialReleaseUrl(
                "https://github.com:443/imaddevloper/Digital-Safe/releases/tag/1.2.0",
                expectedTagName = "1.2.0",
            ),
        )
        // Single valid percent-encoding of 'v' (%76) matches v1.2.0 once decoded.
        assertTrue(
            GitHubUpdateParser.isValidOfficialReleaseUrl(
                "https://github.com/imaddevloper/Digital-Safe/releases/tag/%761.2.0",
                expectedTagName = "v1.2.0",
            ),
        )
    }

    @Test
    fun isValidOfficialReleaseUrl_rejectsMismatchedHostRepoCredentialsPortQueryFragmentAndEncoding() {
        // Mismatched tag
        assertFalse(GitHubUpdateParser.isValidOfficialReleaseUrl("https://github.com/imaddevloper/Digital-Safe/releases/tag/v1.2.1", expectedTagName = "v1.2.0"))
        // Wrong owner / repo
        assertFalse(GitHubUpdateParser.isValidOfficialReleaseUrl("https://github.com/other/Digital-Safe/releases/tag/v1.2.0"))
        assertFalse(GitHubUpdateParser.isValidOfficialReleaseUrl("https://github.com/imaddevloper/Other-Repo/releases/tag/v1.2.0"))
        // Wrong / lookalike hostname
        assertFalse(GitHubUpdateParser.isValidOfficialReleaseUrl("https://example.org/imaddevloper/Digital-Safe/releases/tag/v1.2.0"))
        assertFalse(GitHubUpdateParser.isValidOfficialReleaseUrl("https://github.com.example.org/imaddevloper/Digital-Safe/releases/tag/v1.2.0"))
        assertFalse(GitHubUpdateParser.isValidOfficialReleaseUrl("https://evil.github.com/imaddevloper/Digital-Safe/releases/tag/v1.2.0"))
        // HTTP instead of HTTPS
        assertFalse(GitHubUpdateParser.isValidOfficialReleaseUrl("http://github.com/imaddevloper/Digital-Safe/releases/tag/v1.2.0"))
        // Credentials
        assertFalse(GitHubUpdateParser.isValidOfficialReleaseUrl("https://user:pass@github.com/imaddevloper/Digital-Safe/releases/tag/v1.2.0"))
        assertFalse(GitHubUpdateParser.isValidOfficialReleaseUrl("https://@github.com/imaddevloper/Digital-Safe/releases/tag/v1.2.0"))
        // Unexpected port
        assertFalse(GitHubUpdateParser.isValidOfficialReleaseUrl("https://github.com:8443/imaddevloper/Digital-Safe/releases/tag/v1.2.0"))
        // Malformed URL / scheme
        assertFalse(GitHubUpdateParser.isValidOfficialReleaseUrl("javascript:alert(1)"))
        assertFalse(GitHubUpdateParser.isValidOfficialReleaseUrl("not a url"))
        // Invalid percent encoding
        assertFalse(GitHubUpdateParser.isValidOfficialReleaseUrl("https://github.com/imaddevloper/Digital-Safe/releases/tag/v1.2%ZZ"))
        assertFalse(GitHubUpdateParser.isValidOfficialReleaseUrl("https://github.com/imaddevloper/Digital-Safe/releases/tag/v1.2%2"))
        // Path traversal / encoded slash / backslash / extra segments
        assertFalse(GitHubUpdateParser.isValidOfficialReleaseUrl("https://github.com/imaddevloper/Digital-Safe/releases/tag/.."))
        assertFalse(GitHubUpdateParser.isValidOfficialReleaseUrl("https://github.com/imaddevloper/Digital-Safe/releases/tag/%2e%2e"))
        assertFalse(GitHubUpdateParser.isValidOfficialReleaseUrl("https://github.com/imaddevloper/Digital-Safe/releases/tag/v1.2.0%2Fextra"))
        assertFalse(GitHubUpdateParser.isValidOfficialReleaseUrl("https://github.com/imaddevloper/Digital-Safe/releases/tag/v1.2.0%5Cextra"))
        assertFalse(GitHubUpdateParser.isValidOfficialReleaseUrl("https://github.com/imaddevloper/Digital-Safe/releases/tag/"))
        assertFalse(GitHubUpdateParser.isValidOfficialReleaseUrl("https://github.com/imaddevloper/Digital-Safe/releases/tag/v1.2.0/extra"))
        // Strict query & fragment rejection
        assertFalse(GitHubUpdateParser.isValidOfficialReleaseUrl("https://github.com/imaddevloper/Digital-Safe/releases/tag/v1.2.0?ref=evil"))
        assertFalse(GitHubUpdateParser.isValidOfficialReleaseUrl("https://github.com/imaddevloper/Digital-Safe/releases/tag/v1.2.0#section"))
    }

    // --- Client HTTP / Network Failure Behavior ---

    @Test
    fun client_handlesHttpErrorsEmptyBodyAndNetworkFailureSilently() = runTest {
        val serverErrorClient = GitHubUpdateClient(
            currentVersion = "1.1.1",
            fetcher = { _, _, _, _ -> HttpResponse(code = 500, body = "err") },
        )
        assertTrue(serverErrorClient.checkForUpdate() is UpdateCheckResult.Ignored)

        val emptyBodyClient = GitHubUpdateClient(
            currentVersion = "1.1.1",
            fetcher = { _, _, _, _ -> HttpResponse(code = 200, body = "   ") },
        )
        assertTrue(emptyBodyClient.checkForUpdate() is UpdateCheckResult.Ignored)

        val timeoutClient = GitHubUpdateClient(
            currentVersion = "1.1.1",
            fetcher = { _, _, _, _ -> throw IOException("timeout") },
        )
        assertTrue(timeoutClient.checkForUpdate() is UpdateCheckResult.Ignored)
    }

    @Test
    fun client_sendsOfficialEndpointAndReturnsReleaseWhenValid() = runTest {
        var capturedUrl: String? = null
        val client = GitHubUpdateClient(
            currentVersion = "1.1.1",
            fetcher = { url, _, connectTimeout, readTimeout ->
                capturedUrl = url
                assertTrue(connectTimeout > 0)
                assertTrue(readTimeout > 0)
                HttpResponse(code = 200, body = releaseJson(tag = "v1.2.0"))
            },
        )
        val result = client.checkForUpdate()
        assertEquals(GitHubUpdateParser.OFFICIAL_LATEST_RELEASE_ENDPOINT, capturedUrl)
        assertNotNull(result as? UpdateCheckResult.UpdateAvailable)
    }

    // --- Task B: Retry Cooldown, Completion, Cancellation & Dismissal ---

    @Test
    fun controller_failedCheckAllowsRetryOnlyAfterCooldownAndSuccessStopsRepeats() = runTest {
        var nowMs = 1_000L
        val attempts = AtomicInteger(0)
        val release = ReleaseInfo(
            version = SemanticVersion(1, 2, 0),
            tagName = "v1.2.0",
            htmlUrl = "https://github.com/imaddevloper/Digital-Safe/releases/tag/v1.2.0",
        )
        val controller = UpdateCheckerController(
            checkAction = {
                if (attempts.incrementAndGet() == 1) {
                    UpdateCheckResult.Ignored("network_error")
                } else {
                    UpdateCheckResult.UpdateAvailable(release)
                }
            },
            clockMs = { nowMs },
            retryCooldownMs = 60_000L,
        )

        // First attempt fails
        controller.checkIfEligible(this)
        advanceUntilIdle()
        assertEquals(1, attempts.get())
        assertEquals(UpdateUiState.Idle, controller.state.value)

        // Blocked before cooldown expires (no tight retry loop)
        nowMs += 30_000L
        controller.checkIfEligible(this)
        advanceUntilIdle()
        assertEquals(1, attempts.get())

        // Allowed once cooldown expires and succeeds
        nowMs += 30_000L
        controller.checkIfEligible(this)
        advanceUntilIdle()
        assertEquals(2, attempts.get())
        assertEquals(UpdateUiState.Available(release), controller.state.value)

        // Subsequent calls after success do not repeat request
        nowMs += 120_000L
        controller.checkIfEligible(this)
        advanceUntilIdle()
        assertEquals(2, attempts.get())
    }

    @Test
    fun controller_upToDateMarksCheckCompletedAndDoesNotRepeat() = runTest {
        val attempts = AtomicInteger(0)
        val controller = UpdateCheckerController(
            checkAction = {
                attempts.incrementAndGet()
                UpdateCheckResult.UpToDate
            },
        )
        controller.checkIfEligible(this)
        advanceUntilIdle()
        controller.checkIfEligible(this)
        advanceUntilIdle()
        assertEquals(1, attempts.get())
        assertEquals(UpdateUiState.Idle, controller.state.value)
    }

    @Test
    fun controller_cancellationResetsInFlightAndAllowsRecovery() = runTest {
        val attempts = AtomicInteger(0)
        val controller = UpdateCheckerController(
            checkAction = {
                if (attempts.incrementAndGet() == 1) {
                    throw CancellationException("cancelled")
                }
                UpdateCheckResult.UpToDate
            },
        )
        var cancelled = false
        try {
            controller.performCheck()
        } catch (_: CancellationException) {
            cancelled = true
        }
        assertTrue(cancelled)
        assertEquals(1, attempts.get())

        // Controller must not remain stuck in-flight after cancellation
        val recovered = controller.performCheck()
        assertEquals(UpdateCheckResult.UpToDate, recovered)
        assertEquals(2, attempts.get())
    }

    @Test
    fun controller_preservesPreviousValidUpdateStateAfterLaterFailure() = runTest {
        val release = ReleaseInfo(
            version = SemanticVersion(1, 2, 0),
            tagName = "v1.2.0",
            htmlUrl = "https://github.com/imaddevloper/Digital-Safe/releases/tag/v1.2.0",
        )
        val attempts = AtomicInteger(0)
        val controller = UpdateCheckerController(
            checkAction = {
                if (attempts.incrementAndGet() == 1) {
                    UpdateCheckResult.UpdateAvailable(release)
                } else {
                    UpdateCheckResult.Ignored("timeout")
                }
            },
        )
        controller.performCheck()
        assertEquals(UpdateUiState.Available(release), controller.state.value)

        controller.performCheck()
        assertEquals(UpdateUiState.Available(release), controller.state.value)
    }

    @Test
    fun controller_dismissSuppressesSameVersionButAllowsHigherVersion() = runTest {
        var nextVersion = ReleaseInfo(
            version = SemanticVersion(1, 2, 0),
            tagName = "v1.2.0",
            htmlUrl = "https://github.com/imaddevloper/Digital-Safe/releases/tag/v1.2.0",
        )
        val controller = UpdateCheckerController(
            checkAction = {
                UpdateCheckResult.UpdateAvailable(nextVersion)
            },
        )

        controller.performCheck()
        assertEquals(UpdateUiState.Available(nextVersion), controller.state.value)

        controller.dismissCurrent()
        assertEquals(UpdateUiState.Idle, controller.state.value)

        // Same version remains dismissed
        controller.performCheck()
        assertEquals(UpdateUiState.Idle, controller.state.value)

        // Higher version is NOT suppressed
        val higherVersion = ReleaseInfo(
            version = SemanticVersion(1, 3, 0),
            tagName = "v1.3.0",
            htmlUrl = "https://github.com/imaddevloper/Digital-Safe/releases/tag/v1.3.0",
        )
        nextVersion = higherVersion
        controller.performCheck()
        assertEquals(UpdateUiState.Available(higherVersion), controller.state.value)
    }

    @Test
    fun controller_preventsDuplicateConcurrentChecks() = runTest {
        val callCount = AtomicInteger(0)
        val controller = UpdateCheckerController(
            checkAction = {
                callCount.incrementAndGet()
                delay(50)
                UpdateCheckResult.UpToDate
            },
        )
        val first = async { controller.performCheck() }
        val second = async { controller.performCheck() }
        first.await()
        val secondResult = second.await()
        assertEquals(1, callCount.get())
        assertTrue(secondResult is UpdateCheckResult.Ignored)
    }
}
