package com.yoder.ui.split

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.RectF
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.animation.DecelerateInterpolator
import android.widget.OverScroller
import com.yoder.design.Scale
import kotlin.math.abs
import kotlin.math.roundToInt

/** where a press landed: the list pages, the panel scrolls, anything else does neither */
internal enum class Zone { LIST, PANEL, OTHER }

/** what a finished gesture asked for; the view performs it, as it does with the painters' targets */
internal sealed class Release {
    data class Tap(val hit: Hit) : Release()
    data class PageList(val direction: Int) : Release()
    data object Fling : Release()
    data object None : Release()
}

/**
 * The tap-versus-drag rule, pure, so it can be asserted without a finger. Rows cover the panel, so
 * a press always starts on one: past the slop it is a drag and the tap is dropped.
 */
internal fun releaseOf(hit: Hit?, zone: Zone, dragged: Boolean, dy: Float): Release = when {
    !dragged -> hit?.let { Release.Tap(it) } ?: Release.None
    // the list is pages, not a scroll: a drag moves exactly one, and dragging up goes forward
    zone == Zone.LIST -> Release.PageList(if (dy < 0f) 1 else -1)
    zone == Zone.PANEL -> Release.Fling
    else -> Release.None
}

/**
 * Everything between a finger and the split: which zone the press landed in, whether it became a
 * drag, and the physics of a flick. It owns the velocity tracker, the scroller and the settle
 * animator, reaches the offset through [Host], and reports what the gesture meant.
 */
internal class SplitGestures(private val context: Context, private val host: Host) {

    internal interface Host {
        fun offset(): Float
        fun offsetTo(value: Float)
        fun maxOffset(): Float
        fun rowHeight(): Float
        fun rowsPerScreen(): Int
        fun invalidate()
        fun postFrame(step: Runnable)
    }

    private var candidate: Hit? = null
    private var zone = Zone.OTHER
    private var downY = 0f
    private var dragFrom = 0f
    private var dragged = false

    // obtained on demand: the view detaches whenever we leave Setup, and a recycled tracker
    // must never be handed a second gesture
    private var tracker: VelocityTracker? = null

    private val scroller = OverScroller(context).apply { setFriction(FLING_FRICTION) }
    private var settle: ValueAnimator? = null

    private val flingStep = object : Runnable {
        override fun run() {
            if (!scroller.computeScrollOffset()) return
            host.offsetTo(scroller.currY.toFloat())
            host.invalidate()
            host.postFrame(this)
        }
    }

    fun onTouch(event: MotionEvent, hits: List<Pair<RectF, Hit>>): Release {
        val tracker = tracker ?: VelocityTracker.obtain().also { tracker = it }
        tracker.addMovement(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                candidate = hits.firstOrNull { it.first.contains(event.x, event.y) }?.second
                zone = when (candidate) {
                    is Hit.Category, is Hit.Page, Hit.ListArea -> Zone.LIST
                    is Hit.Row, is Hit.Option, Hit.Panel -> Zone.PANEL
                    else -> Zone.OTHER
                }
                downY = event.y
                dragFrom = host.offset()
                dragged = false
                abort()
            }
            MotionEvent.ACTION_MOVE -> {
                if (!dragged && abs(event.y - downY) > Scale.px(1.2f)) dragged = true
                if (dragged && zone == Zone.PANEL) {
                    host.offsetTo(dragFrom - (event.y - downY))
                    host.invalidate()
                }
            }
            MotionEvent.ACTION_UP -> {
                val hit = candidate
                candidate = null
                return when (val release = releaseOf(hit, zone, dragged, event.y - downY)) {
                    Release.Fling -> {
                        fling()
                        Release.None
                    }
                    else -> release
                }
            }
            MotionEvent.ACTION_CANCEL -> candidate = null
        }
        return Release.None
    }

    /** a chevron press: one screenful, landing on the row grid so the two columns stay level */
    fun page(direction: Int) {
        settleTo(
            SplitMath.pageLanding(
                offset = host.offset(),
                rowHeight = host.rowHeight(),
                rowsPerScreen = host.rowsPerScreen(),
                direction = direction,
                max = host.maxOffset(),
            ),
        )
    }

    fun settleTo(target: Float) {
        abort()
        val from = host.offset()
        settle = ValueAnimator.ofFloat(from, target).apply {
            duration = 260L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                host.offsetTo(it.animatedValue as Float)
                host.invalidate()
            }
            start()
        }
    }

    fun abort() {
        scroller.abortAnimation()
        settle?.cancel()
    }

    /** the view is going away: stop everything and drop the tracker, which must not serve twice */
    fun release() {
        abort()
        tracker?.recycle()
        tracker = null
    }

    private fun fling() {
        val max = host.maxOffset()
        if (max <= 0f) return
        val tracker = tracker ?: return
        tracker.computeCurrentVelocity(1000)
        val velocity = tracker.yVelocity
        if (abs(velocity) < Scale.px(20f)) return
        scroller.fling(0, host.offset().roundToInt(), 0, -velocity.roundToInt(), 0, 0, 0, max.roundToInt())
        host.postFrame(flingStep)
    }

    private companion object {

        /** OverScroller's friction: lower than the platform's 0.015, so a flick carries further */
        const val FLING_FRICTION = 0.012f
    }
}
