package com.vaultx.app.core.update

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

data class HttpResponse(
    val code: Int,
    val body: String?,
)

fun interface HttpTextFetcher {
    fun get(
        url: String,
        headers: Map<String, String>,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
    ): HttpResponse
}

/**
 * Minimal HTTPS client using the standard JDK [HttpURLConnection] with strict timeouts,
 * disabled redirects, bounded body reading, and guaranteed cleanup.
 */
class HttpUrlConnectionFetcher(
    private val maxResponseBytes: Int = DEFAULT_MAX_RESPONSE_BYTES,
) : HttpTextFetcher {
    override fun get(
        url: String,
        headers: Map<String, String>,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
    ): HttpResponse {
        val parsed = URL(url)
        require(parsed.protocol.equals("https", ignoreCase = true)) { "HTTPS required" }

        var connection: HttpURLConnection? = null
        return try {
            connection = (parsed.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                useCaches = false
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                headers.forEach { (name, value) -> setRequestProperty(name, value) }
            }
            val statusCode = connection.responseCode
            val body = if (statusCode in 200..299) {
                connection.inputStream.use { readUtf8Bounded(it, maxResponseBytes) }
            } else {
                null
            }
            HttpResponse(code = statusCode, body = body)
        } finally {
            connection?.disconnect()
        }
    }

    private fun readUtf8Bounded(input: InputStream, maxBytes: Int): String? {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) return null
            out.write(buffer, 0, read)
        }
        return out.toString(StandardCharsets.UTF_8.name())
    }

    companion object {
        const val DEFAULT_MAX_RESPONSE_BYTES = 512 * 1024
    }
}

/**
 * Fetches the official GitHub latest-release metadata off the main thread.
 * Fails silently with [UpdateCheckResult.Ignored] on any HTTP, timeout, or network failure.
 */
class GitHubUpdateClient(
    private val currentVersion: String,
    private val fetcher: HttpTextFetcher = HttpUrlConnectionFetcher(),
    private val connectTimeoutMs: Int = DEFAULT_TIMEOUT_MS,
    private val readTimeoutMs: Int = DEFAULT_TIMEOUT_MS,
) {
    suspend fun checkForUpdate(): UpdateCheckResult = withContext(Dispatchers.IO) {
        val headers = mapOf(
            "Accept" to "application/vnd.github+json",
            "User-Agent" to "Digital-Safe/$currentVersion",
        )
        val response = try {
            fetcher.get(
                url = GitHubUpdateParser.OFFICIAL_LATEST_RELEASE_ENDPOINT,
                headers = headers,
                connectTimeoutMs = connectTimeoutMs,
                readTimeoutMs = readTimeoutMs,
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            return@withContext UpdateCheckResult.Ignored("network_error")
        }

        if (response.code !in 200..299) {
            return@withContext UpdateCheckResult.Ignored("http_${response.code}")
        }
        val body = response.body
        if (body.isNullOrBlank()) {
            return@withContext UpdateCheckResult.Ignored("empty_body")
        }
        GitHubUpdateParser.parseLatestReleaseJson(body, currentVersion)
    }

    companion object {
        const val DEFAULT_TIMEOUT_MS = 5_000
    }
}
