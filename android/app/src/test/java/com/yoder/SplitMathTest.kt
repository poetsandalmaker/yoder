package com.yoder

import com.yoder.ui.split.SplitMath
import org.junit.Assert.assertEquals
import org.junit.Test

/** The pill shows how much of the list is on screen, and travels the whole track. */
class SplitMathTest {

    @Test
    fun `the pill is sized by how much of the list is visible`() {
        assertEquals("half visible", 300f, SplitMath.thumbHeight(600f, 1000f, 1000f), 0.01f)
        assertEquals("a fifth visible", 120f, SplitMath.thumbHeight(600f, 1000f, 4000f), 0.01f)
        assertEquals("nothing to scroll", 0f, SplitMath.thumbHeight(600f, 1000f, 0f), 0.01f)
    }

    @Test
    fun `the pill travels the track`() {
        val top = 100f
        val track = 600f
        val thumb = 120f
        assertEquals("at the top", top, SplitMath.thumbTop(top, track, thumb, 0f, 4000f), 0.01f)
        assertEquals("at the bottom", top + track - thumb, SplitMath.thumbTop(top, track, thumb, 4000f, 4000f), 0.01f)
        assertEquals("halfway", top + (track - thumb) / 2f, SplitMath.thumbTop(top, track, thumb, 2000f, 4000f), 0.01f)
    }
}
