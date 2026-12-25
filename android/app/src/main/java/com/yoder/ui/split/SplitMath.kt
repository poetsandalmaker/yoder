package com.yoder.ui.split

import kotlin.math.max

/**
 * The split's arithmetic: how tall a row is, how many fit, how the rail's pages fall, how far
 * the panel can travel, and where the scroll bar's pill sits. Pure, so all of it is asserted on
 * the JVM instead of by scrolling on a device.
 */
internal object SplitMath {

    const val ROW_UNITS = 12.6f
    const val ROW_PAD = 3.5f
    const val LIST_PAD = 3.5f

    fun rowHeight(unit: Float): Float = ROW_UNITS * unit

    /** whole rows that fit the rail, before one is given up to a chevron */
    fun slots(bodyHeight: Float, unit: Float): Int =
        max(1, ((bodyHeight - LIST_PAD * unit) / rowHeight(unit)).toInt())

    /**
     * How many categories a page holds. Every slot when they all fit; when they do not, one slot
     * goes to a chevron, and two when a third page would otherwise be needed.
     */
    fun perPage(count: Int, slots: Int): Int {
        if (count <= slots) return slots
        val single = max(1, slots - 1)
        val pages = (count + single - 1) / single
        return if (pages <= 2) single else max(1, slots - 2)
    }

    fun lastPage(count: Int, perPage: Int): Int = max(0, (count - 1) / perPage)

    /** the panel's content, including the choices unrolling under the open picker */
    fun contentHeight(rows: List<SplitRow>, open: Float, pickRow: Int, unit: Float): Float {
        val row = rowHeight(unit)
        var h = 0f
        rows.forEachIndexed { i, r ->
            h += row
            if (r is SplitRow.Pick && i == pickRow) h += r.values.size * row * open
        }
        return h
    }

    fun maxScroll(rows: List<SplitRow>, open: Float, pickRow: Int, unit: Float, bodyHeight: Float): Float =
        max(0f, ROW_PAD * unit + 1.2f * unit + contentHeight(rows, open, pickRow, unit) - bodyHeight)

    /** the pill's height: the share of the content that is on screen, times the track */
    fun thumbHeight(track: Float, viewport: Float, max: Float): Float =
        if (max <= 0f || viewport <= 0f) 0f else track * viewport / (viewport + max)

    /** where the pill sits: the top of the track at 0, the bottom at max */
    fun thumbTop(trackTop: Float, track: Float, thumb: Float, offset: Float, max: Float): Float =
        if (max <= 0f) trackTop
        else trackTop + (track - thumb) * (offset / max).coerceIn(0f, 1f)
}
