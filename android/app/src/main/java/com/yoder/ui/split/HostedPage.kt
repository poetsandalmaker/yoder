package com.yoder.ui.split

import android.graphics.RectF
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup

/**
 * The page over the panel when it is a real view rather than rows: mounting it, sliding it in
 * with the page, and laying it out inside the panel. The host owns the built view — it keeps its
 * state across visits — so this only decides when one is attached and where it sits.
 */
internal class HostedPage(private val parent: ViewGroup) {

    var build: ((String) -> View?)? = null

    private var child: View? = null
    private var id: String? = null

    /** mounts the page's view, or drops the one that was there; nothing happens if it is the same */
    fun sync(wanted: String?) {
        if (wanted == id) return

        child?.let { parent.removeView(it) }
        child = null
        id = wanted

        val build = build
        if (wanted != null && build != null) {
            val next = build(wanted) ?: return
            parent.addView(next, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            child = next
        }
        parent.requestLayout()
        parent.invalidate()
    }

    /** the panel is the view's frame; the slide is the same 260ms the rows get */
    fun slide(slide: Float, width: Float) {
        val child = child ?: return
        child.translationX = width * (1f - slide)
        child.alpha = slide.coerceIn(0f, 1f)
    }

    /**
     * Measured at the panel, not at the split: laid out narrower than it was measured, its
     * weighted buttons and its right-hand column hang off the panel's edge.
     */
    fun layout(content: RectF) {
        val child = child ?: return
        child.measure(
            MeasureSpec.makeMeasureSpec(content.width().toInt(), MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(content.height().toInt(), MeasureSpec.EXACTLY),
        )
        child.layout(content.left.toInt(), content.top.toInt(), content.right.toInt(), content.bottom.toInt())
    }
}
