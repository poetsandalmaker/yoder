package com.yoder

import com.yoder.update.Downloader
import com.yoder.update.Release
import com.yoder.update.ReleaseSource
import com.yoder.update.UpdateController
import com.yoder.update.UpdateState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

/**
 * The check and the download, driven with a direct executor so a test sees the same states the
 * view would, in order, without a thread in the way.
 */
class UpdateControllerTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val release = Release("alpha-2026.12.26.0900", 515_000, "https://example.invalid/a.apk", 1234)

    private fun controller(
        source: ReleaseSource,
        downloader: Downloader = Downloader { _, _, _ -> throw IOException("no download expected") },
        installed: Int = 514_000,
    ) = UpdateController(
        source = source,
        downloader = downloader,
        dir = folder.newFolder(),
        installedCode = installed,
        work = { it.run() },
        post = { it.run() },
    )

    @Test
    fun `a newer release is offered`() {
        val controller = controller({ release })
        controller.check()
        assertEquals(UpdateState.Found(release), controller.state)
    }

    @Test
    fun `the same release, or an older one, is not`() {
        assertEquals(UpdateState.UpToDate, controller({ release }, installed = release.code).also { it.check() }.state)
        assertEquals(UpdateState.UpToDate, controller({ release }, installed = release.code + 1).also { it.check() }.state)
    }

    @Test
    fun `nothing published is up to date, not a failure`() {
        assertEquals(UpdateState.UpToDate, controller({ null }).also { it.check() }.state)
    }

    @Test
    fun `a failed check is reported, never thrown at the view`() {
        val controller = controller({ throw IOException("GitHub answered 500") })
        controller.check()
        assertEquals(UpdateState.Failed("Could not check for updates. Try again later."), controller.state)
        assertFalse(controller.isBusy)
    }

    @Test
    fun `a download ends ready with the file, and progress is reported`() {
        val seen = ArrayList<Float>()
        val downloader = Downloader { url, into, onProgress ->
            assertEquals(release.assetUrl, url)
            into.writeBytes(ByteArray(1234))
            onProgress(0.5f)
            onProgress(1f)
            into
        }
        val controller = controller({ release }, downloader)
        controller.listener = { state -> if (state is UpdateState.Downloading) seen += state.fraction }

        controller.download(release)

        val ready = controller.state as UpdateState.Ready
        assertEquals(release, ready.release)
        assertTrue(ready.apk.exists())
        // the download announces itself at zero before the first chunk lands
        assertEquals(listOf(0f, 0.5f, 1f), seen)
    }

    @Test
    fun `a failed download leaves nothing behind`() {
        val dir = folder.newFolder()
        val controller = UpdateController(
            source = { release },
            downloader = { _, into, _ ->
                into.writeBytes(ByteArray(10))
                throw IOException("connection reset")
            },
            dir = dir,
            installedCode = 0,
            work = { it.run() },
            post = { it.run() },
        )

        controller.download(release)

        assertEquals(UpdateState.Failed("Could not download the update. Try again later."), controller.state)
        assertEquals(0, File(dir, "${release.tag}.apk").let { if (it.exists()) it.length() else 0L })
    }
}
