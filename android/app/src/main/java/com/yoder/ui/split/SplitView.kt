package com.yoder.ui.split

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.RectF
import android.view.Gravity
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.View.MeasureSpec
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.OverScroller
import com.yoder.design.Icons
import com.yoder.design.Palette
import com.yoder.design.Scale
import com.yoder.design.Theme
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The settings split: a paged category column on the left, the panel of rows beside it and a
 * scroll column on the panel's right edge. Setup is the first user and Audio the second, so
 * everything that differs between them is [SplitSet] data rather than a branch in here.
 *
 * A row's shape decides its furniture. A picker shows its value and a chevron and unrolls its
 * choices in place; a toggle carries a switch; a nav row opens a page over the split; a header
 * is a bold label with nothing to press.
 */
class SplitView(context: Context) : FrameLayout(context), ModalHost {

    /**
     * Builds the real view for a page that is not rows, keyed by [SplitPanel.view]. The host owns
     * that view — it keeps its state across visits, which a rebuilt one could not.
     */
    var customView: ((String) -> View?)? = null

    private var customChild: View? = null

    private var scrim: View? = null

    /** rebuilt whenever the size or the bar's height changes; see [metrics] */
    private var cached: SplitLayout? = null

    /** the panel: its rect, its surface, and the rect a hosted page is allowed to fill */
    private val panelPage = SplitPage()

    private val scrollBar = ScrollBar(context)
    private val subScrollBar = ScrollBar(context)
    private val rowPainter = RowPainter()
    private val screenPainter = ScreenPainter()
    private var customId: String? = null

    init {
        setWillNotDraw(false)
        scrollBar.onUp = { pageScroll(-1) }
        scrollBar.onDown = { pageScroll(1) }
        subScrollBar.onBack = { closeSub() }
        scrollBar.onScroll = { at -> abortScroll(); setScroll(at); invalidate() }
        subScrollBar.onScroll = { at -> abortScroll(); setScroll(at); invalidate() }
        addView(scrollBar, LayoutParams(0, 0))
        addView(subScrollBar, LayoutParams(0, 0))
    }


    /** null while the split is showing, the open page's title while a page is over it */
    var onTitle: ((String?) -> Unit)? = null

    /** what the system currently says about a permission, asked again on every draw */
    var grantState: ((GrantSystem) -> Boolean)? = null

    /** a permission row was pressed: hand off to the screen that owns the grant */
    var onGrant: ((GrantSystem) -> Unit)? = null

    /** the top bar overlays this view, so both columns start below it */
    var contentTop: Int = 0
        set(value) {
            field = value
            invalidate()
        }

    private var data = SplitSet(emptyList(), emptyMap())
    private var active = 0
    private var page = 0
    private var pageFrom = -1
    private var pageDir = 1
    private var pageSlide = 1f
    private var panelScroll = 0f
    private var pickRow = -1
    private var pickOpen = 0f
    private var sub: String? = null
    private var subSlide = 1f
    private var subScroll = 0f

    private var candidate: Hit? = null
    private var zone = Zone.OTHER
    private var downY = 0f
    private var dragFrom = 0f
    private var dragged = false

    // obtained on demand: the view detaches whenever we leave Setup, and a recycled tracker
    // must never be handed a second gesture
    private var tracker: VelocityTracker? = null
    private val scroller = OverScroller(context).apply { setFriction(FLING_FRICTION) }
    private var flingInSub = false
    private var scrollAnim: ValueAnimator? = null

    private val flingStep = object : Runnable {
        override fun run() {
            if (!scroller.computeScrollOffset()) return
            val y = scroller.currY.toFloat()
            if (flingInSub) subScroll = y else panelScroll = y
            invalidate()
            postOnAnimation(this)
        }
    }

    private val hits = ArrayList<Pair<RectF, Hit>>()
    private var unroll: ValueAnimator? = null
    private var slide: ValueAnimator? = null
    private var pager: ValueAnimator? = null

    private val mu: Float get() = Scale.u
    private val palette: Palette get() = Theme.current

    private val themeListener: () -> Unit = { invalidate() }

    // ---- content -------------------------------------------------------------------------

    fun submit(next: SplitSet) {
        data = next
        active = 0
        page = 0
        panelScroll = 0f
        pickRow = -1
        pickOpen = 0f
        sub = null
        subSlide = 1f
        subScroll = 0f
        syncCustom()
        onTitle?.invoke(null)
        invalidate()
    }

    /** re-reads the permission rows, which the system may have changed while we were away */
    fun refreshGrants() {
        invalidate()
    }

    /** drops any page over the split, so coming back to Setup starts at the split again */
    fun dismissPage() {
        abortScroll()
        slide?.cancel()
        sub = null
        subSlide = 1f
        subScroll = 0f
        closePickNow()
        syncCustom()
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        Theme.addListener(themeListener)
    }

    override fun onDetachedFromWindow() {
        Theme.removeListener(themeListener)
        unroll?.cancel()
        slide?.cancel()
        pager?.cancel()
        abortScroll()
        tracker?.recycle()
        tracker = null
        super.onDetachedFromWindow()
    }

    // ---- geometry ------------------------------------------------------------------------

    private fun rowH(): Float = SplitMath.rowHeight(mu)
    private fun listWidth(): Float = metrics.panelLeft
    override fun presentModal(content: View, onTap: (() -> Unit)?): View {
        dismissModal()
        val layer = FrameLayout(context).apply {
            setBackgroundColor(0x9403050A.toInt())
            isClickable = true
            if (onTap != null) setOnClickListener { onTap() }
            addView(content, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        }
        addView(layer, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        scrim = layer
        return layer
    }

    override fun dismissModal() {
        scrim?.let { removeView(it) }
        scrim = null
    }

    private val metrics: SplitLayout
        get() = cached ?: SplitLayout(width, height, contentTop, mu).also { cached = it }

    private fun scrollWidth(): Float = metrics.scrollBarWidth
    private fun bodyTop(): Float = metrics.top
    private fun bodyHeight(): Float = metrics.bottom - metrics.top

    private fun slots(): Int = SplitMath.slots(bodyHeight(), mu)

    private fun perPage(): Int = SplitMath.perPage(data.categories.size, slots())

    private fun lastPage(): Int = SplitMath.lastPage(data.categories.size, perPage())

    private fun liveRows(): List<SplitRow>? =
        sub?.let { data.pages[it]?.rows } ?: data.categories.getOrNull(active)?.panel?.rows

    private fun contentHeight(rows: List<SplitRow>, open: Float): Float =
        SplitMath.contentHeight(rows, open, pickRow, mu)

    private fun maxScroll(rows: List<SplitRow>, open: Float): Float =
        SplitMath.maxScroll(rows, open, pickRow, mu, bodyHeight())

    private fun scroll(): Float = if (sub != null) subScroll else panelScroll

    private fun setScroll(value: Float) {
        val rows = liveRows() ?: return
        val top = value.coerceIn(0f, maxScroll(rows, pickOpen))
        if (sub != null) subScroll = top else panelScroll = top
    }

    // ---- drawing -------------------------------------------------------------------------

    override fun onDraw(canvas: Canvas) {
        // a clipRect left behind here would also clip the hosted page, which draws after this
        val save = canvas.save()
        hits.clear()
        pageBounds()
        screenPainter.wash(canvas, 0f, panelPage.rect.left, bodyTop(), height.toFloat())
        panelPage.surface(canvas, palette.panelTop, palette.panelBottom)

        val listW = listWidth()
        val panelW = width - listW - scrollWidth()
        val splitLive = sub == null
        val splitOpen = if (splitLive) pickOpen else 0f
        val splitRows = data.categories.getOrNull(active)?.panel?.rows.orEmpty()

        screenPainter.rail(
            canvas, data.categories, active, page, pageFrom, pageDir, pageSlide,
            listW, bodyTop(), height.toFloat(), sub == null, hits,
        )
        rowPainter.paint(
            canvas, splitRows, listW, panelW, panelScroll, splitOpen, pickRow,
            bodyTop(), height.toFloat(), splitLive, grantState, hits,
        )

        scrollBar.unit = mu
        subScrollBar.unit = mu
        scrollBar.state = ScrollBarState(panelScroll, maxScroll(splitRows, splitOpen))
        scrollBar.visibility = VISIBLE
        val subRows = sub?.let { data.pages[it]?.rows.orEmpty() }.orEmpty()
        subScrollBar.state = ScrollBarState(
            subScroll, maxScroll(subRows, splitOpen),
            back = true, plain = sub?.let { data.pages[it]?.view != null } == true,
        )
        subScrollBar.translationX = subPageWidth() * (1f - subSlide)
        subScrollBar.visibility = if (sub == null) INVISIBLE else VISIBLE

        sub?.let { drawSub(canvas, it) }

        if (sub == "clock") postInvalidateDelayed(1000)
        canvas.restoreToCount(save)
    }

    /** the page is the whole width for a sub page, and the panel when the scrollBar is showing */
    private fun pageBounds() {
        val areaLeft = if (sub == null) metrics.contentLeft else subPageLeft()
        panelPage.bounds(areaLeft, metrics.top, metrics.right, metrics.bottom, metrics.scrollBarWidth)
    }

    /** where the open page starts: the panel's edge, or the screen's when the page is marked full */
    private fun subPageLeft(): Float =
        if (sub?.let { data.pages[it]?.full } == true) metrics.fullPageLeft else metrics.panelPageLeft

    private fun subPageWidth(): Float = metrics.pageRight - subPageLeft()

    private fun drawSub(canvas: Canvas, id: String) {
        val panel = data.pages[id] ?: return
        val hosted = panel.view != null
        canvas.save()
        canvas.translate(subPageWidth() * (1f - subSlide), 0f)
        screenPainter.wash(canvas, subPageLeft(), width.toFloat(), bodyTop(), height.toFloat())
        if (!hosted) {
            rowPainter.paint(
                canvas, panel.rows, subPageLeft(), subPageWidth(),
                subScroll, pickOpen, pickRow, bodyTop(), height.toFloat(), live = true,
                grant = grantState, into = hits,
            )
        }
        if (id == "clock") screenPainter.clock(canvas, panel, width - scrollWidth(), height.toFloat())
        canvas.restore()
    }

    // ---- touch ---------------------------------------------------------------------------

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val tracker = tracker ?: VelocityTracker.obtain().also { tracker = it }
        tracker.addMovement(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                candidate = hitAt(event.x, event.y)
                zone = when (candidate) {
                    is Hit.Category, is Hit.Page, Hit.ListArea -> Zone.LIST
                    is Hit.Row, is Hit.Option, Hit.Panel -> Zone.PANEL
                    else -> Zone.OTHER
                }
                downY = event.y
                dragFrom = scroll()
                dragged = false
                abortScroll()
                parent?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_MOVE -> {
                if (!dragged && abs(event.y - downY) > Scale.px(1.2f)) dragged = true
                if (dragged && zone == Zone.PANEL) {
                    setScroll(dragFrom - (event.y - downY))
                    invalidate()
                }
            }
            MotionEvent.ACTION_UP -> {
                val target = candidate
                candidate = null
                if (!dragged) {
                    target?.let { activate(it) }
                } else {
                    when (zone) {
                        // the list is pages, not a scroll: any drag moves exactly one page
                        Zone.LIST -> pageList(if (event.y < downY) 1 else -1)
                        // the panel scrolls like any scroller, momentum and all
                        Zone.PANEL -> fling()
                        Zone.OTHER -> Unit
                    }
                }
            }
            MotionEvent.ACTION_CANCEL -> candidate = null
        }
        return true
    }

    private fun fling() {
        val rows = liveRows() ?: return
        val max = maxScroll(rows, pickOpen)
        if (max <= 0f) return
        val tracker = tracker ?: return
        tracker.computeCurrentVelocity(1000)
        val velocity = tracker.yVelocity
        if (abs(velocity) < Scale.px(20f)) return
        flingInSub = sub != null
        scroller.fling(0, scroll().roundToInt(), 0, -velocity.roundToInt(), 0, 0, 0, max.roundToInt())
        postOnAnimation(flingStep)
    }

    private fun abortScroll() {
        scroller.abortAnimation()
        scrollAnim?.cancel()
    }

    /** the chevrons move a screenful and land on the row grid, so the columns stay level */
    private fun pageScroll(direction: Int) {
        val rows = liveRows() ?: return
        val h = rowH()
        val rowsPerPage = max(1, (bodyHeight() * 0.8f / h).toInt())
        val landing = (scroll() / h).roundToInt() + direction * rowsPerPage
        animateScrollTo((landing * h).coerceIn(0f, maxScroll(rows, pickOpen)))
    }

    private fun animateScrollTo(target: Float) {
        abortScroll()
        val inSub = sub != null
        val from = scroll()
        scrollAnim = ValueAnimator.ofFloat(from, target).apply {
            duration = 260L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                val value = it.animatedValue as Float
                if (inSub) subScroll = value else panelScroll = value
                invalidate()
            }
            start()
        }
    }

    private fun hitAt(x: Float, y: Float): Hit? =
        hits.firstOrNull { it.first.contains(x, y) }?.second

    private fun activate(target: Hit) {
        when (target) {
            is Hit.Category -> select(target.index)
            is Hit.Page -> pageList(target.dir)
            is Hit.Row -> pressRow(target.index)
            is Hit.Option -> choose(target.row, target.index)
            Hit.ListArea, Hit.Panel -> Unit
        }
    }

    // ---- behaviour -----------------------------------------------------------------------

    private fun select(index: Int) {
        if (index !in data.categories.indices) return
        active = index
        page = index / perPage()
        pageFrom = -1
        panelScroll = 0f
        closePickNow()
        invalidate()
    }

    private fun pageList(direction: Int) {
        val next = (page + direction).coerceIn(0, lastPage())
        if (next == page) return
        pager?.cancel()
        pageFrom = page
        pageDir = direction
        page = next
        pageSlide = 0f
        pager = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 260L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                pageSlide = it.animatedValue as Float
                if (pageSlide >= 1f) pageFrom = -1
                invalidate()
            }
            start()
        }
        invalidate()
    }

    private fun pressRow(index: Int) {
        val rows = liveRows() ?: return
        when (val row = rows.getOrNull(index)) {
            is SplitRow.Nav -> openSub(row.page)
            is SplitRow.Pick -> if (pickRow == index) closePick() else openPick(index)
            is SplitRow.Toggle -> {
                row.on = !row.on
                invalidate()
            }
            is SplitRow.Grant -> onGrant?.invoke(row.system)
            else -> Unit
        }
    }

    private fun choose(rowIndex: Int, value: Int) {
        val rows = liveRows() ?: return
        val row = rows.getOrNull(rowIndex) as? SplitRow.Pick ?: return
        row.value = value
        if (row.theme) Theme.all.getOrNull(value)?.let { Theme.select(context, it) }
        closePick()
    }

    private fun openPick(index: Int) {
        unroll?.cancel()
        pickRow = index
        unroll = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 240L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                pickOpen = it.animatedValue as Float
                setScroll(scroll())
                invalidate()
                if (pickOpen >= 1f) revealPicker()
            }
            start()
        }
        invalidate()
    }

    /**
     * A picker near the fold opens below it, so without this the press would show its choices
     * off the edge of the panel. Matches the mockup, which pulls the block up once it unrolls.
     */
    private fun revealPicker() {
        val rows = liveRows() ?: return
        val row = rows.getOrNull(pickRow) as? SplitRow.Pick ?: return
        val top = ROW_PAD * mu + pickRow * rowH()
        val height = rowH() + row.values.size * rowH()
        val target = Reveal.target(top, height, bodyHeight(), scroll())
        if (abs(target - scroll()) < 0.5f) return
        animateScrollTo(target.coerceIn(0f, maxScroll(rows, 1f)))
    }

    private fun closePick() {
        unroll?.cancel()
        unroll = ValueAnimator.ofFloat(pickOpen, 0f).apply {
            duration = 200L
            addUpdateListener {
                pickOpen = it.animatedValue as Float
                if (pickOpen <= 0f) pickRow = -1
                setScroll(scroll())
                invalidate()
            }
            start()
        }
    }

    private fun closePickNow() {
        unroll?.cancel()
        pickRow = -1
        pickOpen = 0f
    }

    private fun openSub(id: String) {
        val panel = data.pages[id] ?: return
        abortScroll()
        closePickNow()
        sub = id
        subScroll = 0f
        subSlide = 0f
        syncCustom()
        onTitle?.invoke(panel.title)
        slide?.cancel()
        slide = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 260L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                subSlide = it.animatedValue as Float
                slideCustom()
                invalidate()
            }
            start()
        }
        invalidate()
    }

    private fun closeSub() {
        if (sub == null) return
        abortScroll()
        closePickNow()
        onTitle?.invoke(null)
        slide?.cancel()
        slide = ValueAnimator.ofFloat(subSlide, 0f).apply {
            duration = 240L
            addUpdateListener {
                subSlide = it.animatedValue as Float
                slideCustom()
                if (subSlide <= 0f) {
                    sub = null
                    syncCustom()
                }
                invalidate()
            }
            start()
        }
    }

    // ---- hosted view ---------------------------------------------------------------------

    private fun syncCustom() {
        val wanted = sub?.let { data.pages[it]?.view }
        if (wanted == customId) return

        customChild?.let { removeView(it) }
        customChild = null
        customId = wanted

        val build = customView
        if (wanted != null && build != null) {
            val child = build(wanted) ?: return
            addView(child, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
            customChild = child
        }
        requestLayout()
        invalidate()
    }

    /** the panel is the hosted view's frame; the slide is the same 260ms the rows get */
    private fun slideCustom() {
        val child = customChild ?: return
        child.translationX = subPageWidth() * (1f - subSlide)
        child.alpha = subSlide.coerceIn(0f, 1f)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        cached = null
        super.onLayout(changed, left, top, right, bottom)
        pageBounds()
        // every layout, hosted page or not: the column is the panel's, not the page's
        scrollBar.layout(metrics.scrollBarLeft.toInt(), metrics.top.toInt(), metrics.right.toInt(), metrics.bottom.toInt())
        subScrollBar.layout(metrics.scrollBarLeft.toInt(), metrics.top.toInt(), metrics.right.toInt(), metrics.bottom.toInt())

        val child = customChild ?: return
        // measured at the panel, not at the split: laid out narrower than it was measured, its
        // weighted buttons and its right-hand column hang off the panel's edge
        val content = panelPage.content
        child.measure(
            MeasureSpec.makeMeasureSpec(content.width().toInt(), MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(content.height().toInt(), MeasureSpec.EXACTLY),
        )
        child.layout(content.left.toInt(), content.top.toInt(), content.right.toInt(), content.bottom.toInt())
        slideCustom()
    }

    // ---- helpers -------------------------------------------------------------------------

    private enum class Zone { LIST, PANEL, OTHER }

    private companion object {

        /** the panel's top margin, the same 3.5u the list pads its first row by */
        const val ROW_PAD = SplitMath.ROW_PAD

        /** the list's own top margin, above its first row or its up chevron */
        const val LIST_PAD = SplitMath.LIST_PAD

        /** OverScroller's friction: lower than the platform's 0.015, so a flick carries further */
        const val FLING_FRICTION = 0.012f
    }
}
