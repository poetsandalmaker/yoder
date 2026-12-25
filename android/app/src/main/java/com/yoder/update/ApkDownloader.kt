package com.yoder.update

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Streams a release asset to disk. The file is written beside its name and moved into place only
 * when it is whole, so a dropped connection can never leave a half APK for the installer to
 * reject. GitHub redirects the asset to a CDN; HttpURLConnection follows that itself.
 */
class ApkDownloader : Downloader {

    override fun fetch(url: String, into: File, onProgress: (Float) -> Unit): File {
        into.parentFile?.mkdirs()
        val part = File(into.parentFile, "${into.name}.part")
        part.delete()

        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/octet-stream")
            setRequestProperty("User-Agent", "yoder-updater")
        }

        try {
            if (connection.responseCode !in 200..299) {
                throw IOException("Download answered ${connection.responseCode}")
            }
            val expected = connection.contentLengthLong
            var written = 0L

            connection.inputStream.use { input ->
                part.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        written += read
                        if (expected > 0) onProgress((written.toFloat() / expected).coerceIn(0f, 1f))
                    }
                }
            }

            if (expected > 0 && written != expected) {
                throw IOException("Download stopped at $written of $expected bytes")
            }
            if (into.exists()) into.delete()
            if (!part.renameTo(into)) throw IOException("Could not keep the download")
            onProgress(1f)
            return into
        } catch (error: Throwable) {
            part.delete()
            throw if (error is IOException) error else IOException(error.message, error)
        } finally {
            connection.disconnect()
        }
    }
}
