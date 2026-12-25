package com.yoder.ui.split

import kotlin.math.max
import kotlin.math.roundToInt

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

    /**
     * How far the panel can travel. It comes to rest level with the rail's last row: both columns
     * share the 3.5u pad and the row grid, so the travel is the content less the rows the rail
     * shows. The bottom margin is therefore whatever the rail leaves below its last row, never a
     * fixed inset — a fixed inset leaves the panel's last row lower than the last category.
     */
    fun maxScroll(rows: List<SplitRow>, open: Float, pickRow: Int, unit: Float, bodyHeight: Float): Float =
        max(0f, contentHeight(rows, open, pickRow, unit) - slots(bodyHeight, unit) * rowHeight(unit))

    /** how many rows a screenful holds; the 0.8 keeps the chevron's own height in view */
    fun rowsPerScreen(bodyHeight: Float, unit: Float): Int {
        val row = rowHeight(unit)
        return if (row <= 0f) 1 else max(1, (bodyHeight * 0.8f / row).toInt())
    }

    /**
     * Where a chevron press lands: a screenful further on, rounded onto the row grid so the two
     * columns stay level, and never past either end.
     */
    fun pageLanding(offset: Float, rowHeight: Float, rowsPerScreen: Int, direction: Int, max: Float): Float {
        if (rowHeight <= 0f) return 0f
        val rows = (offset / rowHeight).roundToInt() + direction * rowsPerScreen
        return (rows * rowHeight).coerceIn(0f, max)
    }

    /** the pill's height: the share of the content that is on screen, times the track */
    fun thumbHeight(track: Float, viewport: Float, max: Float): Float =
        if (max <= 0f || viewport <= 0f) 0f else track * viewport / (viewport + max)

    /** where the pill sits: the top of the track at 0, the bottom at max */
    fun thumbTop(trackTop: Float, track: Float, thumb: Float, offset: Float, max: Float): Float =
        if (max <= 0f) trackTop
        else trackTop + (track - thumb) * (offset / max).coerceIn(0f, 1f)
}
