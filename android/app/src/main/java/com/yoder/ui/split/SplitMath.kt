package com.yoder.ui.split

/**
 * The scroll bar's arithmetic. Pure, so the pill's size and travel are asserted on the JVM
 * instead of by eye.
 */
internal object SplitMath {

    /** the pill's height: the share of the content that is on screen, times the track */
    fun thumbHeight(track: Float, viewport: Float, max: Float): Float =
        if (max <= 0f || viewport <= 0f) 0f else track * viewport / (viewport + max)

    /** where the pill sits: the top of the track at 0, the bottom at max */
    fun thumbTop(trackTop: Float, track: Float, thumb: Float, offset: Float, max: Float): Float =
        if (max <= 0f) trackTop
        else trackTop + (track - thumb) * (offset / max).coerceIn(0f, 1f)
}
