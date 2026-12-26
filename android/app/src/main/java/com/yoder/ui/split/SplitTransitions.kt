package com.yoder.ui.split

import android.animation.ValueAnimator
import android.view.animation.DecelerateInterpolator
import kotlin.math.abs

/**
 * The transitions the split runs — the picker unrolling, the page sliding in and out, and the
 * reveal that pulls an open picker into view — with the state they drive. The view performs them
 * through [Host]: it moves a hosted child, re-mounts it, retitles the bar.
 */
internal class SplitTransitions(private val host: Host) {

    interface Host {
        fun invalidate()
        fun offset(): Float
        fun offsetTo(value: Float)
        fun settleTo(target: Float)
        fun maxOffset(): Float
        fun rowTop(index: Int): Float
        fun rowBlockHeight(index: Int): Float
        fun panelHeight(): Float
        fun stopFling()
        fun onPageSlide(slide: Float)
        fun onPageChanged()
        fun onTitle(title: String?)
    }

    /** the open picker's row, or -1 */
    var pickRow = -1
        private set

    /** 0 closed, 1 fully unrolled */
    var pickOpen = 0f
        private set

    /** the page over the panel, by [SplitPanel.id], or null */
    var sub: String? = null
        private set

    /** 0 off to the right, 1 in place */
    var subSlide = 1f
        private set

    var subScroll = 0f

    /** the rail's page slide: the page it came from, which way, and how far along it is */
    var pageFrom = -1
        private set

    var pageDir = 1
        private set

    var pageSlide = 1f
        private set

    private var unroll: ValueAnimator? = null
    private var slide: ValueAnimator? = null
    private var pager: ValueAnimator? = null

    // ---- rail ----------------------------------------------------------------------------

    /** slides the rail's old page out and its new one in; the view moves its own page index */
    fun slideList(from: Int, direction: Int) {
        pager?.cancel()
        pageFrom = from
        pageDir = direction
        pageSlide = 0f
        pager = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 260L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                pageSlide = it.animatedValue as Float
                if (pageSlide >= 1f) pageFrom = -1
                host.invalidate()
            }
            start()
        }
        host.invalidate()
    }

    /** a page chosen by tap rather than by the chevrons: the rail arrives without sliding */
    fun endListSlide() {
        pager?.cancel()
        pageFrom = -1
        pageSlide = 1f
    }

    // ---- picker --------------------------------------------------------------------------

    fun openPick(index: Int) {
        unroll?.cancel()
        pickRow = index
        unroll = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 240L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                pickOpen = it.animatedValue as Float
                host.offsetTo(host.offset())
                host.invalidate()
                if (pickOpen >= 1f) reveal()
            }
            start()
        }
        host.invalidate()
    }

    fun closePick() {
        unroll?.cancel()
        unroll = ValueAnimator.ofFloat(pickOpen, 0f).apply {
            duration = 200L
            addUpdateListener {
                pickOpen = it.animatedValue as Float
                if (pickOpen <= 0f) pickRow = -1
                host.offsetTo(host.offset())
                host.invalidate()
            }
            start()
        }
    }

    fun closePickNow() {
        unroll?.cancel()
        pickRow = -1
        pickOpen = 0f
    }

    /**
     * A picker near the fold opens below it, so without this the press would show its choices off
     * the edge of the panel. It runs on a timer after the unroll, because the height is not final
     * until the unroll ends.
     */
    private fun reveal() {
        val target = Reveal.target(
            host.rowTop(pickRow), host.rowBlockHeight(pickRow), host.panelHeight(), host.offset(),
        )
        if (abs(target - host.offset()) < 0.5f) return
        host.settleTo(target.coerceIn(0f, host.maxOffset()))
    }

    // ---- page ----------------------------------------------------------------------------

    fun openSub(id: String, title: String?) {
        closePickNow()
        host.stopFling()
        sub = id
        subScroll = 0f
        subSlide = 0f
        host.onPageChanged()
        host.onTitle(title)
        slide?.cancel()
        slide = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 260L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                subSlide = it.animatedValue as Float
                host.onPageSlide(subSlide)
                host.invalidate()
            }
            start()
        }
        host.invalidate()
    }

    fun closeSub() {
        if (sub == null) return
        closePickNow()
        host.stopFling()
        host.onTitle(null)
        slide?.cancel()
        slide = ValueAnimator.ofFloat(subSlide, 0f).apply {
            duration = 240L
            addUpdateListener {
                subSlide = it.animatedValue as Float
                host.onPageSlide(subSlide)
                if (subSlide <= 0f) {
                    sub = null
                    host.onPageChanged()
                }
                host.invalidate()
            }
            start()
        }
    }

    /** drops the page without animating, for coming back to the split from another screen */
    fun dropPage() {
        closePickNow()
        host.stopFling()
        slide?.cancel()
        sub = null
        subSlide = 1f
        subScroll = 0f
    }

    /** new data: back to a closed split, on the first rail page */
    fun reset() {
        dropPage()
        pager?.cancel()
        pageFrom = -1
        pageSlide = 1f
    }

    fun release() {
        unroll?.cancel()
        slide?.cancel()
        pager?.cancel()
    }
}
