package com.yoder.ui.split

import android.content.Context
import android.graphics.Canvas
import android.graphics.RectF
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import com.yoder.design.Icons
import com.yoder.design.Palette
import com.yoder.design.Scale
import com.yoder.design.Theme

/**
 * The settings split: a paged category column on the left, the panel of rows beside it and a
 * scroll column on the panel's right edge. Setup is the first user and Audio the second, so
 * everything that differs between them is [SplitSet] data rather than a branch in here.
 *
 * The arithmetic is [SplitMath], the geometry [SplitLayout], the drawing [RowPainter] and
 * [ScreenPainter], the finger [SplitGestures], the animations [SplitTransitions]. What is left
 * here is glue: the data and the state the painters read, the intents those seams report, and the
 * mounting of a page that is a real view.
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
    private var panelScroll = 0f

    // the picker unrolling, the page sliding in and the rail changing page: all three in there
    private val transitions = SplitTransitions(object : SplitTransitions.Host {
        override fun invalidate() = this@SplitView.invalidate()
        override fun offset(): Float = scroll()
        override fun offsetTo(value: Float) = setScroll(value)
        override fun settleTo(target: Float) = animateScrollTo(target)
        override fun maxOffset(): Float = liveMax()
        override fun rowTop(index: Int): Float = SplitMath.ROW_PAD * mu + index * rowH()
        override fun rowBlockHeight(index: Int): Float {
            val row = liveRows()?.getOrNull(index) as? SplitRow.Pick
            return rowH() + (row?.values?.size ?: 0) * rowH()
        }
        override fun panelHeight(): Float = this@SplitView.bodyHeight()
        override fun stopFling() = abortScroll()
        override fun onPageSlide(slide: Float) = slideCustom()
        override fun onPageChanged() = syncCustom()
        override fun onTitle(title: String?) {
            this@SplitView.onTitle?.invoke(title)
        }
    })

    // the finger: zone, slop, fling and settle all live in SplitGestures, which reports intents
    private val gestures = SplitGestures(context, object : SplitGestures.Host {
        override fun offset(): Float = scroll()
        override fun offsetTo(value: Float) = setScroll(value)
        override fun maxOffset(): Float = liveMax()
        override fun rowHeight(): Float = rowH()
        override fun rowsPerScreen(): Int = SplitMath.rowsPerScreen(bodyHeight(), mu)
        override fun invalidate() = this@SplitView.invalidate()
        override fun postFrame(step: Runnable) {
            this@SplitView.postOnAnimation(step)
        }
    })

    private val hits = ArrayList<Pair<RectF, Hit>>()

    private val mu: Float get() = Scale.u
    private val palette: Palette get() = Theme.current

    private val themeListener: () -> Unit = { invalidate() }

    // ---- content -------------------------------------------------------------------------

    fun submit(next: SplitSet) {
        data = next
        active = 0
        page = 0
        panelScroll = 0f
        transitions.reset()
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
        transitions.dropPage()
        syncCustom()
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        Theme.addListener(themeListener)
    }

    override fun onDetachedFromWindow() {
        Theme.removeListener(themeListener)
        transitions.release()
        gestures.release()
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
        transitions.sub?.let { data.pages[it]?.rows } ?: data.categories.getOrNull(active)?.panel?.rows

    private fun maxScroll(rows: List<SplitRow>, open: Float): Float =
        SplitMath.maxScroll(rows, open, transitions.pickRow, mu, bodyHeight())

    /** the live content's travel, for the two seams that ask while they move */
    private fun liveMax(): Float =
        liveRows()?.let { SplitMath.maxScroll(it, transitions.pickOpen, transitions.pickRow, mu, bodyHeight()) } ?: 0f

    private fun scroll(): Float = if (transitions.sub != null) transitions.subScroll else panelScroll

    private fun setScroll(value: Float) {
        val rows = liveRows() ?: return
        val top = value.coerceIn(0f, maxScroll(rows, transitions.pickOpen))
        if (transitions.sub != null) transitions.subScroll = top else panelScroll = top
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
        val splitLive = transitions.sub == null
        val splitOpen = if (splitLive) transitions.pickOpen else 0f
        val splitRows = data.categories.getOrNull(active)?.panel?.rows.orEmpty()
        // the rail stays reachable while a page sits over the panel; only a page that is the whole
        // width covers it, and then its own targets must win
        val railCovered = transitions.sub?.let { data.pages[it]?.full } == true

        screenPainter.rail(
            canvas, data.categories, active, page, transitions.pageFrom, transitions.pageDir,
            transitions.pageSlide, listW, bodyTop(), height.toFloat(), !railCovered, hits,
        )
        rowPainter.paint(
            canvas, splitRows, listW, panelW, panelScroll, splitOpen, transitions.pickRow,
            bodyTop(), height.toFloat(), splitLive, grantState, hits,
        )

        scrollBar.unit = mu
        subScrollBar.unit = mu
        scrollBar.state = ScrollBarState(panelScroll, maxScroll(splitRows, splitOpen))
        scrollBar.visibility = VISIBLE
        val subRows = transitions.sub?.let { data.pages[it]?.rows.orEmpty() }.orEmpty()
        subScrollBar.state = ScrollBarState(
            transitions.subScroll, maxScroll(subRows, splitOpen),
            back = true, plain = transitions.sub?.let { data.pages[it]?.view != null } == true,
        )
        subScrollBar.translationX = subPageWidth() * (1f - transitions.subSlide)
        subScrollBar.visibility = if (transitions.sub == null) INVISIBLE else VISIBLE

        drawSub(canvas)

        if (transitions.sub == "clock") postInvalidateDelayed(1000)
        canvas.restoreToCount(save)
    }

    /** the page is the whole width for a sub page, and the panel when the scrollBar is showing */
    private fun pageBounds() {
        val areaLeft = if (transitions.sub == null) metrics.contentLeft else subPageLeft()
        panelPage.bounds(areaLeft, metrics.top, metrics.right, metrics.bottom, metrics.scrollBarWidth)
    }

    /** where the open page starts: the panel's edge, or the screen's when the page is marked full */
    private fun subPageLeft(): Float =
        if (transitions.sub?.let { data.pages[it]?.full } == true) metrics.fullPageLeft else metrics.panelPageLeft

    private fun subPageWidth(): Float = metrics.pageRight - subPageLeft()

    private fun drawSub(canvas: Canvas) {
        val id = transitions.sub ?: return
        val panel = data.pages[id] ?: return
        canvas.save()
        canvas.translate(subPageWidth() * (1f - transitions.subSlide), 0f)
        screenPainter.wash(canvas, subPageLeft(), width.toFloat(), bodyTop(), height.toFloat())
        if (panel.view == null) {
            rowPainter.paint(
                canvas, panel.rows, subPageLeft(), subPageWidth(),
                transitions.subScroll, transitions.pickOpen, transitions.pickRow,
                bodyTop(), height.toFloat(), live = true, grant = grantState, into = hits,
            )
        }
        if (id == "clock") screenPainter.clock(canvas, panel, width - scrollWidth(), height.toFloat())
        canvas.restore()
    }

    // ---- touch ---------------------------------------------------------------------------

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) parent?.requestDisallowInterceptTouchEvent(true)
        when (val release = gestures.onTouch(event, hits)) {
            is Release.Tap -> activate(release.hit)
            is Release.PageList -> pageList(release.direction)
            else -> Unit
        }
        return true
    }

    private fun abortScroll() {
        gestures.abort()
    }

    /** the chevrons move a screenful and land on the row grid, so the columns stay level */
    private fun pageScroll(direction: Int) {
        gestures.page(direction)
    }

    private fun animateScrollTo(target: Float) {
        gestures.settleTo(target)
    }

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
        // a page over the panel belongs to the category that opened it, so choosing another
        // category returns to the panel rather than swapping what is behind the page
        closeSub()
        active = index
        page = index / perPage()
        transitions.endListSlide()
        panelScroll = 0f
        transitions.closePickNow()
        invalidate()
    }

    private fun pageList(direction: Int) {
        val next = (page + direction).coerceIn(0, lastPage())
        if (next == page) return
        transitions.slideList(page, direction)
        page = next
        invalidate()
    }

    private fun pressRow(index: Int) {
        val rows = liveRows() ?: return
        when (val row = rows.getOrNull(index)) {
            is SplitRow.Nav -> openSub(row.page)
            is SplitRow.Pick ->
                if (transitions.pickRow == index) transitions.closePick() else transitions.openPick(index)
            is SplitRow.Toggle -> {
                row.on = !row.on
                invalidate()
            }
            is SplitRow.Grant -> onGrant?.invoke(row.system)
            else -> Unit
        }
    }

    private fun openSub(id: String) {
        val panel = data.pages[id] ?: return
        transitions.openSub(id, panel.title)
    }

    private fun choose(rowIndex: Int, value: Int) {
        val rows = liveRows() ?: return
        val row = rows.getOrNull(rowIndex) as? SplitRow.Pick ?: return
        row.value = value
        if (row.theme) Theme.all.getOrNull(value)?.let { Theme.select(context, it) }
        transitions.closePick()
    }

    private fun closeSub() {
        transitions.closeSub()
    }

    // ---- hosted view ---------------------------------------------------------------------

    private fun syncCustom() {
        val wanted = transitions.sub?.let { data.pages[it]?.view }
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
        child.translationX = subPageWidth() * (1f - transitions.subSlide)
        child.alpha = transitions.subSlide.coerceIn(0f, 1f)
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

    private companion object {

        /** the panel's top margin, the same 3.5u the list pads its first row by */
        const val ROW_PAD = SplitMath.ROW_PAD

        /** the list's own top margin, above its first row or its up chevron */
        const val LIST_PAD = SplitMath.LIST_PAD
    }
}
