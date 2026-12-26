package com.yoder.ui.split

/**
 * Where the split's regions are: the rail is the left 30% at any aspect, the panel is everything
 * right of it, and the scrollbar column is the last 17u of the width — inside the panel, never
 * beside the whole split.
 *
 * Plain floats and no Android types, so the geometry is asserted on the JVM without a device.
 */
class SplitLayout(width: Int, height: Int, contentTop: Int, unit: Float) {

    val left = 0f
    val right = width.toFloat()
    val top = contentTop.toFloat()
    val bottom = height.toFloat()

    /** the rail: the category list, the left 30% */
    val railRight = right * RAIL_SHARE

    val panelLeft = railRight

    /** capped on a narrow display, where 17u of a phone's width would swallow the panel */
    val scrollBarWidth = minOf(COLUMN_UNITS * unit, (right - panelLeft) * MAX_COLUMN_SHARE)

    val scrollBarLeft = right - scrollBarWidth

    /** what the panel's rows and its hosted page may occupy: the panel without the column */
    val contentLeft = panelLeft
    val contentRight = scrollBarLeft

    /** a page starts at the panel's edge, so the rail stays; one marked full takes the rail too.
     *  Either way it stops at the column. */
    val panelPageLeft = panelLeft
    val fullPageLeft = left
    val pageRight = scrollBarLeft

    /** where a page begins: the panel's edge, or the screen's when the page is marked full */
    fun pageLeft(full: Boolean): Float = if (full) fullPageLeft else panelPageLeft

    fun pageWidth(full: Boolean): Float = pageRight - pageLeft(full)

    private companion object {
        const val RAIL_SHARE = 0.30f
        const val COLUMN_UNITS = 17f
        const val MAX_COLUMN_SHARE = 0.4f
    }
}
