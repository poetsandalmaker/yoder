package com.yoder

import com.yoder.update.ReleaseJson
import com.yoder.update.UpdateVersion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UpdateVersionTest {

    // The two anchors are real builds: their versionName and versionCode were read back out of
    // the APKs, so the formula is checked against what Android actually shipped, not against
    // itself.
    @Test
    fun `reads the code of a shipped release`() {
        assertEquals(515836, UpdateVersion.codeOf("alpha-2026.12.25.0516"))
        assertEquals(515069, UpdateVersion.codeOf("alpha-2026.12.24.1629"))
    }

    @Test
    fun `codes climb with the label`() {
        val early = UpdateVersion.codeOf("alpha-2026.12.24.1703")!!
        val late = UpdateVersion.codeOf("alpha-2026.12.24.1925")!!
        assertEquals(142, late - early)
    }

    @Test
    fun `a label survives a round trip in either season`() {
        listOf("alpha-2026.07.04.1200", "alpha-2026.11.01.0130", "alpha-2026.12.31.2359")
            .forEach { tag ->
                assertEquals(tag, UpdateVersion.PREFIX + UpdateVersion.labelOf(UpdateVersion.codeOf(tag)!!))
            }
    }

    @Test
    fun `anything that is not one of ours is not an update`() {
        assertNull(UpdateVersion.codeOf("v1.2.3"))
        assertNull(UpdateVersion.codeOf("alpha-tomorrow"))
        assertNull(UpdateVersion.codeOf("alpha-2026.12.25"))
        assertNull(UpdateVersion.codeOf("alpha-2025.12.31.2359"))
    }

    @Test
    fun `release json gives the apk and its size`() {
        val body = """
            {"tag_name":"alpha-2026.12.25.0516","assets":[
              {"name":"notes.txt","browser_download_url":"https://example.invalid/notes.txt","size":12},
              {"name":"yoder-alpha-2026.12.25.0516.apk","browser_download_url":"https://example.invalid/a.apk","size":4568700}
            ]}
        """.trimIndent()

        val release = ReleaseJson.parse(body)!!
        assertEquals("alpha-2026.12.25.0516", release.tag)
        assertEquals(515836, release.code)
        assertEquals("https://example.invalid/a.apk", release.assetUrl)
        assertEquals("5 MB", release.sizeLabel())
    }

    @Test
    fun `a release without an apk is nothing to offer`() {
        assertNull(ReleaseJson.parse("""{"tag_name":"alpha-2026.12.25.0516","assets":[]}"""))
        assertNull(ReleaseJson.parse("""{"tag_name":"nightly","assets":[{"name":"a.apk"}]}"""))
        assertNull(ReleaseJson.parse("<html>not json</html>"))
    }
}
