package com.yoder

import com.yoder.ui.split.SplitMath
import com.yoder.ui.split.SplitRow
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

    @Test
    fun `a page holds every slot while the categories fit`() {
        assertEquals(8, SplitMath.perPage(count = 6, slots = 8))
        assertEquals(8, SplitMath.perPage(count = 8, slots = 8))
    }

    @Test
    fun `a page gives up a slot to a chevron, and two when a third page would appear`() {
        assertEquals("two pages", 7, SplitMath.perPage(count = 9, slots = 8))
        assertEquals("three pages", 6, SplitMath.perPage(count = 15, slots = 8))
    }

    @Test
    fun `the last page is the last one with something on it`() {
        assertEquals(0, SplitMath.lastPage(count = 6, perPage = 6))
        assertEquals(2, SplitMath.lastPage(count = 15, perPage = 6))
    }

    @Test
    fun `slots are the whole rows that fit under the rail's pad`() {
        assertEquals(3, SplitMath.slots(bodyHeight = 500f, unit = 10f))
        assertEquals(7, SplitMath.slots(bodyHeight = 1000f, unit = 10f))
    }

    @Test
    fun `an open picker adds its choices to the content`() {
        val rows = listOf(
            SplitRow.Pick("Language", listOf("English", "Français", "Español"), 0),
            SplitRow.Toggle("Beep", on = true),
        )
        val unit = 10f
        val row = SplitMath.rowHeight(unit)
        assertEquals("closed", 2 * row, SplitMath.contentHeight(rows, open = 0f, pickRow = 0, unit = unit), 0.01f)
        assertEquals("open", 5 * row, SplitMath.contentHeight(rows, open = 1f, pickRow = 0, unit = unit), 0.01f)
        assertEquals("half unrolled", 2 * row + 1.5f * row, SplitMath.contentHeight(rows, open = 0.5f, pickRow = 0, unit = unit), 0.01f)
    }

    @Test
    fun `a panel that fits cannot scroll`() {
        val rows = List(10) { SplitRow.Toggle("row $it", on = false) }
        val unit = 10f
        val content = 10 * SplitMath.rowHeight(unit)
        val fits = content + SplitMath.ROW_PAD * unit + 1.2f * unit
        assertEquals(0f, SplitMath.maxScroll(rows, 0f, -1, unit, bodyHeight = fits), 0.01f)
        // ten rows of 126 in a 1000 body: the rail shows 7, so 3 rows of travel
        assertEquals(378f, SplitMath.maxScroll(rows, 0f, -1, unit, bodyHeight = 1000f), 0.01f)
    }

    @Test
    fun `a screenful is the rows that fit, and never zero`() {
        // 12.6u rows in a 84u body, the 0.8 keeping the chevron's own height in view
        assertEquals(5, SplitMath.rowsPerScreen(bodyHeight = 840f, unit = 10f))
        assertEquals("a body shorter than one row still pages", 1, SplitMath.rowsPerScreen(10f, 10f))
    }

    @Test
    fun `a chevron press lands on the row grid`() {
        // half a row down, so the landing must round back onto the grid rather than stay offset
        // 130 is 2.6 rows, so the grid says row 3; two more lands on 250, not 230
        assertEquals(250f, SplitMath.pageLanding(offset = 130f, rowHeight = 50f, rowsPerScreen = 2, direction = 1, max = 1000f), 0.01f)
        assertEquals(50f, SplitMath.pageLanding(offset = 130f, rowHeight = 50f, rowsPerScreen = 2, direction = -1, max = 1000f), 0.01f)
    }

    @Test
    fun `paging stops at both ends`() {
        assertEquals("at the top", 0f, SplitMath.pageLanding(0f, 50f, 3, -1, 400f), 0.01f)
        assertEquals("at the bottom", 400f, SplitMath.pageLanding(400f, 50f, 3, 1, 400f), 0.01f)
        assertEquals("past the end", 400f, SplitMath.pageLanding(390f, 50f, 3, 1, 400f), 0.01f)
    }

    @Test
    fun `the panel comes to rest level with the rail's last row`() {
        val unit = 6f
        val body = 516f
        val rows = List(40) { SplitRow.Toggle("row $it", on = false) }
        val content = SplitMath.contentHeight(rows, open = 0f, pickRow = -1, unit = unit)
        val grid = SplitMath.slots(body, unit) * SplitMath.rowHeight(unit)
        val max = SplitMath.maxScroll(rows, 0f, -1, unit, bodyHeight = body)
        assertEquals("what is left on screen is exactly the rail's grid", grid, content - max, 0.01f)
    }
}
