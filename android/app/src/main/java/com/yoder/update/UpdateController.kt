package com.yoder.update

import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/** What the update page is showing. Everything the view needs is in here, nothing else. */
sealed interface UpdateState {
    object Idle : UpdateState
    object Checking : UpdateState
    object UpToDate : UpdateState
    data class Found(val release: Release) : UpdateState
    data class Downloading(val release: Release, val fraction: Float) : UpdateState
    data class Ready(val release: Release, val apk: File) : UpdateState
    data class Failed(val message: String) : UpdateState
}

/** Where releases come from. [latest] answers null when nothing is published at all. */
fun interface ReleaseSource {
    @Throws(IOException::class)
    fun latest(): Release?
}

/** Fetches an APK to a file, reporting 0..1 as it goes. */
fun interface Downloader {
    @Throws(IOException::class)
    fun fetch(url: String, into: File, onProgress: (Float) -> Unit): File
}

/**
 * The check and the download, kept off the main thread and out of the view. The view asks and
 * listens; it never touches a socket. Both jobs are one-shot — a check while checking, or a
 * download while downloading, is ignored rather than queued, because a driver pressing a button
 * twice should not start two downloads.
 */
class UpdateController(
    private val source: ReleaseSource,
    private val downloader: Downloader,
    private val dir: File,
    private val installedCode: Int,
    private val work: (Runnable) -> Unit,
    private val post: (Runnable) -> Unit,
) {
    var listener: ((UpdateState) -> Unit)? = null

    var state: UpdateState = UpdateState.Idle
        private set(value) {
            field = value
            val sink = listener
            post { sink?.invoke(value) }
        }

    val isBusy: Boolean
        get() = state is UpdateState.Checking || state is UpdateState.Downloading

    fun check() {
        if (isBusy) return
        state = UpdateState.Checking
        work {
            state = try {
                val release = source.latest()
                when {
                    release == null -> UpdateState.UpToDate
                    release.code > installedCode -> UpdateState.Found(release)
                    else -> UpdateState.UpToDate
                }
            } catch (error: IOException) {
                UpdateState.Failed(reason(error, "check for updates"))
            }
        }
    }

    fun download(release: Release) {
        if (isBusy) return
        state = UpdateState.Downloading(release, 0f)
        work {
            // one update is worth keeping; an older download is not
            dir.listFiles()?.forEach { stale -> if (stale.name != "${release.tag}.apk") stale.delete() }
            val target = File(dir, "${release.tag}.apk")
            var lastStep = -1
            state = try {
                val apk = downloader.fetch(release.assetUrl, target) { fraction ->
                    val step = (fraction * 100).toInt()
                    if (step != lastStep) {
                        lastStep = step
                        state = UpdateState.Downloading(release, fraction)
                    }
                }
                UpdateState.Ready(release, apk)
            } catch (error: IOException) {
                target.delete()
                UpdateState.Failed(reason(error, "download the update"))
            }
        }
    }

    /** what a driver reads, instead of an exception's message */
    private fun reason(error: IOException, what: String): String = when (error) {
        is UnknownHostException ->
            "No network connection. Connect the unit to Wi-Fi or data and try again."
        is SocketTimeoutException -> "The server did not answer. Try again."
        else -> "Could not $what. Try again later."
    }
}
