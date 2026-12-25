package com.yoder

import com.yoder.design.Scale
import com.yoder.ui.split.SplitLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The column is inside the panel and against the right edge, at every size the app runs at. */
class SplitLayoutTest {

    @Test
    fun `the column is the last 17u of the panel`() {
        for ((w, h) in listOf(1024 to 600, 2400 to 1080, 1080 to 2400)) {
            Scale.fromHeight(h)
            val layout = SplitLayout(w, h, 0, Scale.u)
            val at = " at ${w}x$h"

            assertEquals("scrollBar width$at", w * 0.30f, layout.railRight, 0.5f)
            assertEquals("column right$at", w.toFloat(), layout.right, 0f)
            assertEquals("content ends at the column$at", layout.scrollBarLeft, layout.contentRight, 0f)
            assertEquals("page ends at the column$at", layout.scrollBarLeft, layout.pageRight, 0f)
            assertTrue("the column overlaps the scrollBar$at", layout.scrollBarLeft >= layout.panelLeft)
            assertTrue("the column is empty$at", layout.scrollBarWidth > 0f)
        }
    }

    @Test
    fun `the column keeps its width on the sizes we ship`() {
        Scale.fromHeight(600)
        assertEquals(102f, SplitLayout(1024, 600, 0, Scale.u).scrollBarWidth, 0.5f)
        Scale.fromHeight(1080)
        assertEquals(183.6f, SplitLayout(2400, 1080, 0, Scale.u).scrollBarWidth, 0.5f)
    }
}
