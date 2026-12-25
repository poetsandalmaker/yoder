package com.yoder.update

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Releases come from the repository's own release feed. Unauthenticated, so the API allows 60
 * requests an hour per address — plenty for a button, never enough for a poll. Nothing here
 * retries: a failed check is reported and the driver presses again.
 */
class GitHubSource(
    private val repo: String = "poetsandalmaker/yoder",
) : ReleaseSource {

    override fun latest(): Release? {
        val connection = open("https://api.github.com/repos/$repo/releases/latest")
        return try {
            when (val code = connection.responseCode) {
                200 -> ReleaseJson.parse(connection.inputStream.bufferedReader().use { it.readText() })
                404 -> null
                403 -> throw IOException("GitHub rate limit reached")
                else -> throw IOException("GitHub answered $code")
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun open(url: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "yoder-updater")
        }
}
