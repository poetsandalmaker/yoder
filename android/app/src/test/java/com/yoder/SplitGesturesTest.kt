package com.yoder

import com.yoder.ui.split.Hit
import com.yoder.ui.split.Release
import com.yoder.ui.split.Zone
import com.yoder.ui.split.releaseOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The tap-versus-drag rule, asserted without a finger. Rows cover the panel, so a press always
 * starts on one: past the slop the drag wins and the tap is dropped.
 */
class SplitGesturesTest {

    private val row = Hit.Row(3)

    @Test
    fun `a press that never moved is a tap on whatever it landed on`() {
        assertEquals(Release.Tap(row), releaseOf(row, Zone.PANEL, dragged = false, dy = 0f))
        assertEquals(Release.Tap(row), releaseOf(row, Zone.PANEL, dragged = false, dy = 40f))
    }

    @Test
    fun `a tap that landed on nothing is nothing`() {
        assertEquals(Release.None, releaseOf(null, Zone.OTHER, dragged = false, dy = 0f))
        assertEquals(Release.None, releaseOf(null, Zone.PANEL, dragged = false, dy = 0f))
    }

    @Test
    fun `a drag on the list pages once, in the direction of the finger`() {
        assertEquals("up goes forward", Release.PageList(1), releaseOf(row, Zone.LIST, dragged = true, dy = -30f))
        assertEquals("down goes back", Release.PageList(-1), releaseOf(row, Zone.LIST, dragged = true, dy = 30f))
    }

    @Test
    fun `a drag on the panel flings, and the tap it started as is dropped`() {
        assertEquals(Release.Fling, releaseOf(row, Zone.PANEL, dragged = true, dy = -30f))
        assertTrue(releaseOf(row, Zone.PANEL, dragged = true, dy = -30f) !is Release.Tap)
    }

    @Test
    fun `a drag outside both columns does nothing`() {
        assertEquals(Release.None, releaseOf(null, Zone.OTHER, dragged = true, dy = 50f))
    }
}
