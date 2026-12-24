package com.yoder.design

import kotlin.math.roundToInt

/**
 * One unit of scale: u is one percent of the window height, the same --u the mockup uses.
 * Every measurement in the launcher is a multiple of it, so the design holds its proportions
 * on the unit (1024x600) and on a phone whose landscape is much wider.
 */
object Scale {
    @Volatile
    var u: Float = 6f
        private set

    fun fromHeight(heightPx: Int) {
        if (heightPx > 0) u = heightPx / 100f
    }

    fun px(n: Float): Float = n * u
    fun i(n: Float): Int = (n * u).roundToInt()

    // The type ladder. Seven steps, no per-view sizes.
    fun micro(): Float = px(2.4f)
    fun caption(): Float = px(2.8f)
    fun body(): Float = px(3.9f)
    fun head(): Float = px(5f)
    fun display(): Float = px(6.9f)
    fun time(): Float = px(10f)
    fun clock(): Float = px(14.4f)

    // Glyph ladder. Four steps.
    fun glyphSm(): Float = px(3.6f)
    fun glyphMd(): Float = px(5f)
    fun glyphLg(): Float = px(6.2f)
    fun glyphXl(): Float = px(7.4f)
}
