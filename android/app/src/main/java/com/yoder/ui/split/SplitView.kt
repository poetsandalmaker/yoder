package com.yoder.ui.split

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.view.Gravity
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.View.MeasureSpec
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.OverScroller
import com.yoder.design.Glyph
import com.yoder.design.Icons
import com.yoder.design.Palette
import com.yoder.design.Scale
import com.yoder.design.Theme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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

    /** the panel: its rect, its surface, and the rect a hosted page is allowed to fill */
    private val panelPage = SplitPage()
    private var customId: String? = null

    init {
        setWillNotDraw(false)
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
    private val scroller = OverScroller(context)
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

    private val surface = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
    }
    private val hair = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f
    }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val solid = Paint(Paint.ANTI_ALIAS_FLAG)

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

    private fun rowH(): Float = 12.6f * mu
    /** 30% of the width at any aspect: 307px at 1024x600, and still 30% on a wide phone */
    private fun listWidth(): Float = width * 0.30f
    override fun presentModal(content: View): View {
        dismissModal()
        val layer = FrameLayout(context).apply {
            setBackgroundColor(0x9403050A.toInt())
            isClickable = true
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

    private fun scrollWidth(): Float = 17f * mu
    private fun bodyTop(): Float = contentTop.toFloat()
    private fun bodyHeight(): Float = height - contentTop.toFloat()

    /** whole rows that fit the list column, before one is given up to a chevron */
    private fun slots(): Int = max(1, ((bodyHeight() - LIST_PAD * mu) / rowH()).toInt())

    private fun perPage(): Int {
        val slots = slots()
        if (data.categories.size <= slots) return slots
        val single = max(1, slots - 1)
        val pages = (data.categories.size + single - 1) / single
        return if (pages <= 2) single else max(1, slots - 2)
    }

    private fun lastPage(): Int = max(0, (data.categories.size - 1) / perPage())

    private fun liveRows(): List<SplitRow>? =
        sub?.let { data.pages[it]?.rows } ?: data.categories.getOrNull(active)?.panel?.rows

    private fun contentHeight(rows: List<SplitRow>, open: Float): Float {
        var h = 0f
        rows.forEachIndexed { i, row ->
            h += rowH()
            if (row is SplitRow.Pick && i == pickRow) h += row.values.size * rowH() * open
        }
        return h
    }

    private fun maxScroll(rows: List<SplitRow>, open: Float): Float =
        max(0f, ROW_PAD * mu + 1.2f * mu + contentHeight(rows, open) - bodyHeight())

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
        wash(canvas, 0f, panelPage.rect.left)
        panelPage.surface(canvas, palette.panelTop, palette.panelBottom)

        val listW = listWidth()
        val panelW = width - listW - scrollWidth()
        val splitLive = sub == null
        val splitOpen = if (splitLive) pickOpen else 0f
        val splitRows = data.categories.getOrNull(active)?.panel?.rows.orEmpty()

        drawList(canvas, listW)
        drawPanel(canvas, splitRows, listW, panelW, panelScroll, splitOpen, splitLive)
        drawScrollColumn(canvas, splitRows, panelScroll, splitOpen, splitLive, back = false)

        sub?.let { drawSub(canvas, it) }

        if (sub == "clock") postInvalidateDelayed(1000)
        canvas.restoreToCount(save)
    }

    /** the page is the whole width for a sub page, and the panel when the rail is showing */
    private fun pageBounds() {
        panelPage.bounds(
            if (sub == null) listWidth() else 0f,
            bodyTop(),
            width.toFloat(),
            height.toFloat(),
            scrollWidth(),
        )
    }

    private fun wash(canvas: Canvas, left: Float, right: Float) {
        surface.shader = LinearGradient(
            0f, bodyTop(), 0f, height.toFloat(),
            palette.panelTop, palette.panelBottom, Shader.TileMode.CLAMP,
        )
        canvas.drawRect(left, bodyTop(), right, height.toFloat(), surface)
        surface.shader = null
    }

    private fun drawList(canvas: Canvas, listW: Float) {
        surface.color = palette.listBg
        canvas.drawRect(0f, bodyTop(), listW, height.toFloat(), surface)

        val h = rowH()
        val above = page > 0
        val below = page < lastPage()
        val contentTop = bodyTop() + LIST_PAD * mu + if (above) h else 0f
        val contentH = perPage() * h
        val live = sub == null

        canvas.save()
        canvas.clipRect(0f, contentTop, listW, contentTop + contentH)
        if (pageFrom >= 0 && pageSlide < 1f) {
            drawListPage(canvas, pageFrom, contentTop, -pageDir * contentH * pageSlide, listW, live = false)
            drawListPage(canvas, page, contentTop, (1f - pageSlide) * pageDir * contentH, listW, live)
        } else {
            drawListPage(canvas, page, contentTop, 0f, listW, live)
        }
        canvas.restore()

        // the chevrons are furniture, not content: the list slides behind them, never with them
        if (above) drawListNav(canvas, bodyTop() + LIST_PAD * mu, listW, up = true, live)
        if (below) drawListNav(canvas, contentTop + contentH, listW, up = false, live)

        if (live) hits += RectF(0f, bodyTop(), listW, height.toFloat()) to Hit.ListArea
    }

    /** one screenful of the list, shifted by [dy] so a page change can slide past its neighbour */
    private fun drawListPage(canvas: Canvas, at: Int, origin: Float, dy: Float, listW: Float, live: Boolean) {
        val h = rowH()
        val per = perPage()
        val first = at * per
        var y = origin + dy

        for (i in first until min(first + per, data.categories.size)) {
            val category = data.categories[i]
            val rect = RectF(0f, y, listW, y + h)
            if (i == active) {
                surface.color = palette.listSel
                canvas.drawRect(rect, surface)
            }
            val color = if (i == active) palette.listSelInk else palette.titleInk
            val glyphSize = Scale.glyphXl()
            glyph(canvas, category.glyph, 4.4f * mu + glyphSize / 2f, y + h / 2f, glyphSize, color)

            ink.textSize = Scale.head()
            ink.color = color
            ink.textAlign = Paint.Align.LEFT
            canvas.drawText(
                category.label,
                4.4f * mu + glyphSize + 2.4f * mu,
                y + h / 2f - (ink.ascent() + ink.descent()) / 2f,
                ink,
            )
            if (live) hits += rect to Hit.Category(i)
            y += h
        }
    }

    /** an opaque row with a chevron, laid over the list so nothing shows through it */
    private fun drawListNav(canvas: Canvas, y: Float, listW: Float, up: Boolean, live: Boolean) {
        surface.color = palette.listBg
        canvas.drawRect(0f, y, listW, y + rowH(), surface)
        glyph(
            canvas, Icons.chevron, listW / 2f, y + rowH() / 2f, Scale.glyphMd(),
            0xB8E6EBFF.toInt(), if (up) 180f else 0f,
        )
        if (live) hits += RectF(0f, y, listW, y + rowH()) to Hit.Page(if (up) -1 else 1)
    }

    private fun drawPanel(
        canvas: Canvas,
        rows: List<SplitRow>,
        x: Float,
        w: Float,
        offset: Float,
        open: Float,
        live: Boolean,
    ) {
        canvas.save()
        canvas.clipRect(x, bodyTop(), x + w, height.toFloat())

        var y = bodyTop() + ROW_PAD * mu - offset
        rows.forEachIndexed { i, row ->
            val isOpen = live && i == pickRow && open > 0f
            drawRow(canvas, row, i, x, y, w, isOpen, live)
            y += rowH()
            if (row is SplitRow.Pick && isOpen) {
                val options = row.values.size * rowH() * open
                drawOptions(canvas, row, i, x, y, w, options, live)
                y += options
            }
        }
        canvas.restore()

        if (live) hits += RectF(x, bodyTop(), x + w, height.toFloat()) to Hit.Panel
    }

    private fun drawRow(
        canvas: Canvas,
        row: SplitRow,
        index: Int,
        x: Float,
        y: Float,
        w: Float,
        open: Boolean,
        live: Boolean,
    ) {
        val h = rowH()
        val mid = y + h / 2f
        val right = x + w - 2.7f * mu

        if (open) {
            surface.color = palette.accentDeep
            canvas.drawRect(x, y, x + w, y + h, surface)
        }

        hair.color = palette.rule
        if (index == 0) canvas.drawLine(x + 2.4f * mu, y, x + w, y, hair)
        canvas.drawLine(x + 2.4f * mu, y + h, x + w, y + h, hair)

        val color = if (open) Color.WHITE else palette.titleInk
        val paint = if (row is SplitRow.Header) bold else ink
        paint.textSize = Scale.head()
        paint.color = color
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText(row.label, x + 3.7f * mu, mid - (paint.ascent() + paint.descent()) / 2f, paint)

        when (row) {
            is SplitRow.Pick -> {
                if (row.theme) {
                    drawThemeCard(canvas, right - Scale.glyphMd() - 2.4f * mu, mid, row.value)
                } else {
                    ink.textSize = Scale.head()
                    ink.color = color
                    ink.textAlign = Paint.Align.RIGHT
                    canvas.drawText(
                        row.values.getOrElse(row.value) { "" },
                        x + w * 0.8f,
                        mid - (ink.ascent() + ink.descent()) / 2f,
                        ink,
                    )
                }
                glyph(
                    canvas, Icons.chevron, right - Scale.glyphMd() / 2f, mid, Scale.glyphMd(),
                    0xB8E2E8FF.toInt(), if (open) 180f else 0f,
                )
            }
            is SplitRow.Toggle -> drawSwitch(canvas, right, mid, row.on)
            is SplitRow.Grant -> drawSwitch(canvas, right, mid, grantState?.invoke(row.system) == true)
            else -> Unit
        }

        if (live) hits += RectF(x, y, x + w, y + h) to Hit.Row(index)
    }

    private fun drawOptions(
        canvas: Canvas,
        row: SplitRow.Pick,
        index: Int,
        x: Float,
        y: Float,
        w: Float,
        height: Float,
        live: Boolean,
    ) {
        canvas.save()
        canvas.clipRect(x, y, x + w, y + height)
        surface.color = OPTS_BG
        canvas.drawRect(x, y, x + w, y + height, surface)

        val h = rowH()
        val radio = Scale.glyphLg()
        row.values.forEachIndexed { i, label ->
            val top = y + i * h
            val mid = top + h / 2f
            val cx = x + 3.7f * mu + radio / 2f

            solid.color = if (i == row.value) palette.accent else OPTS_RADIO
            canvas.drawCircle(cx, mid, radio / 2f, solid)
            if (i == row.value) {
                solid.color = 0xFF10121C.toInt()
                canvas.drawCircle(cx, mid, radio * 0.18f, solid)
            }

            ink.textSize = Scale.head()
            ink.color = OPTS_INK
            ink.textAlign = Paint.Align.LEFT
            canvas.drawText(
                label,
                cx + radio / 2f + 2.6f * mu,
                mid - (ink.ascent() + ink.descent()) / 2f,
                ink,
            )

            hair.color = OPTS_RULE
            canvas.drawLine(x + 2.4f * mu, top + h, x + w, top + h, hair)
            if (live) hits += RectF(x, top, x + w, top + h) to Hit.Option(index, i)
        }
        canvas.restore()
    }

    private fun drawSwitch(canvas: Canvas, right: Float, mid: Float, on: Boolean) {
        val w = 26f * mu
        val h = 8.6f * mu
        val rect = RectF(right - w, mid - h / 2f, right, mid + h / 2f)

        solid.color = 0x1AFFFFFF
        canvas.drawRect(rect, solid)
        hair.color = 0x2EE2E8FF
        canvas.drawRect(rect, hair)

        val fillW = w * 0.42f
        solid.color = palette.accentLit
        if (on) {
            canvas.drawRect(RectF(rect.left, rect.top, rect.left + fillW, rect.bottom), solid)
        } else {
            canvas.drawRect(RectF(rect.right - fillW, rect.top, rect.right, rect.bottom), solid)
        }

        ink.textSize = Scale.head()
        ink.color = palette.titleInk
        ink.textAlign = if (on) Paint.Align.RIGHT else Paint.Align.LEFT
        canvas.drawText(
            if (on) "On" else "Off",
            if (on) rect.right - 2.2f * mu else rect.left + 2.2f * mu,
            mid - (ink.ascent() + ink.descent()) / 2f,
            ink,
        )
    }

    private fun drawThemeCard(canvas: Canvas, right: Float, mid: Float, value: Int) {
        val theme = Theme.all.getOrNull(value) ?: return
        val w = 19f * mu
        val h = 7f * mu
        val rect = RectF(right - w, mid - h / 2f, right, mid + h / 2f)
        surface.shader = LinearGradient(
            rect.left, rect.top, rect.left, rect.bottom,
            theme.cardMid, theme.cardBottom, Shader.TileMode.CLAMP,
        )
        canvas.drawRect(rect, surface)
        surface.shader = null

        val lineH = 1.1f * mu
        val inset = 1.4f * mu
        val lines = listOf(theme.accentLit, theme.titleInk, theme.accent)
        var y = rect.top + inset
        lines.forEachIndexed { i, color ->
            solid.color = color
            val lineW = if (i == lines.lastIndex) (w - inset * 2) * 0.68f else w - inset * 2
            canvas.drawRect(RectF(rect.left + inset, y, rect.left + inset + lineW, y + lineH), solid)
            y += lineH + 0.9f * mu
        }
    }

    private fun drawScrollColumn(
        canvas: Canvas,
        rows: List<SplitRow>,
        offset: Float,
        open: Float,
        live: Boolean,
        back: Boolean,
        plain: Boolean = false,
    ) {
        val w = scrollWidth()
        val x = width - w
        val pad = 1.4f * mu
        val chip = 8.8f * mu
        val max = maxScroll(rows, open)

        if (back) {
            // a view page has no rows to page, so the column carries the return chip and stops
            if (plain) {
                val h = 10.8f * mu
                val rect = RectF(x + 0.6f * mu, bodyTop() + pad, x + w - 0.6f * mu, bodyTop() + pad + h)
                surface.color = alpha(palette.accent, 0.62f)
                canvas.drawRect(rect, surface)
                glyph(canvas, Icons.back, rect.centerX(), rect.centerY(), 6f * mu, Color.WHITE)
                if (live) hits += rect to Hit.Back
                return
            }
            val h = 10.8f * mu
            val rect = RectF(x + 0.6f * mu, bodyTop() + pad, x + w - 0.6f * mu, bodyTop() + pad + h)
            surface.color = alpha(palette.accent, 0.62f)
            canvas.drawRect(rect, surface)
            glyph(canvas, Icons.back, rect.centerX(), rect.centerY(), 6f * mu, Color.WHITE)
            if (live) hits += rect to Hit.Back
        } else {
            val top = RectF(x, bodyTop() + pad, x + w, bodyTop() + pad + chip)
            drawChip(canvas, top, up = true, enabled = offset > 1f)
            if (live) hits += top to Hit.Chip(-1)
        }

        val topY = bodyTop() + pad + if (back) 10.8f * mu else chip
        val bottomY = height - pad - chip
        val track = RectF(x, topY + mu, x + w, bottomY - mu)
        if (max > 0f) {
            hair.color = OPTS_RADIO
            hair.strokeWidth = 2f
            canvas.drawLine(track.centerX(), track.top, track.centerX(), track.bottom, hair)
            hair.strokeWidth = 1f

            val thumbH = track.height() * bodyHeight() / (bodyHeight() + max)
            val travel = track.height() - thumbH
            val top = track.top + travel * (offset / max).coerceIn(0f, 1f)
            solid.color = palette.accentLit
            canvas.drawRoundRect(
                RectF(track.centerX() - mu, top, track.centerX() + mu, top + thumbH),
                mu, mu, solid,
            )
        }

        val bottom = RectF(x, bottomY, x + w, bottomY + chip)
        drawChip(canvas, bottom, up = false, enabled = offset < max - 1f)
        if (live) hits += bottom to Hit.Chip(1)
    }

    private fun drawChip(canvas: Canvas, rect: RectF, up: Boolean, enabled: Boolean) {
        solid.color = 0x12FFFFFF
        canvas.drawCircle(rect.centerX(), rect.centerY(), 4.4f * mu, solid)
        glyph(
            canvas, Icons.chevron, rect.centerX(), rect.centerY(), Scale.glyphMd(),
            if (enabled) 0xD9E2E8FF.toInt() else 0x52E2E8FF, if (up) 180f else 0f,
        )
    }

    private fun drawSub(canvas: Canvas, id: String) {
        val panel = data.pages[id] ?: return
        val hosted = panel.view != null
        canvas.save()
        canvas.translate(width * (1f - subSlide), 0f)
        wash(canvas, 0f, width.toFloat())
        if (!hosted) {
            drawPanel(canvas, panel.rows, 0f, width - scrollWidth(), subScroll, pickOpen, live = true)
        }
        drawScrollColumn(
            canvas, panel.rows, subScroll, pickOpen, live = true, back = true, plain = hosted,
        )
        if (id == "clock") drawClockReadout(canvas, panel)
        canvas.restore()
    }

    private fun drawClockReadout(canvas: Canvas, panel: SplitPanel) {
        val twentyFour = panel.rows.any {
            it is SplitRow.Toggle && it.label == "24-Hour Time Format" && it.on
        }
        val pattern = if (twentyFour) "HH:mm" else "h:mm a"
        val text = SimpleDateFormat(pattern, Locale.US).format(Date())

        ink.textSize = Scale.head()
        val padH = 3f * mu
        val padV = 1.4f * mu
        val w = ink.measureText(text) + padH * 2
        val h = Scale.head() + padV * 2
        val right = width - scrollWidth() - 13f * mu
        val rect = RectF(right - w, height - 6f * mu - h, right, height - 6f * mu)

        solid.color = 0xE6E2EAFA.toInt()
        canvas.drawRect(rect, solid)
        ink.color = 0xFF10121C.toInt()
        ink.textAlign = Paint.Align.LEFT
        canvas.drawText(
            text,
            rect.left + padH,
            rect.centerY() - (ink.ascent() + ink.descent()) / 2f,
            ink,
        )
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
        if (abs(velocity) < Scale.px(40f)) return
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
            is Hit.Chip -> pageScroll(target.dir)
            Hit.Back -> closeSub()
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
        child.translationX = width * (1f - subSlide)
        child.alpha = subSlide.coerceIn(0f, 1f)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        val child = customChild ?: return
        // measured at the panel, not at the split: laid out narrower than it was measured, its
        // weighted buttons and its right-hand column hang off the panel's edge
        pageBounds()
        val content = panelPage.content
        child.measure(
            MeasureSpec.makeMeasureSpec(content.width().toInt(), MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(content.height().toInt(), MeasureSpec.EXACTLY),
        )
        child.layout(content.left.toInt(), content.top.toInt(), content.right.toInt(), content.bottom.toInt())
        slideCustom()
    }

    // ---- helpers -------------------------------------------------------------------------

    private fun glyph(
        canvas: Canvas,
        art: Glyph,
        cx: Float,
        cy: Float,
        size: Float,
        color: Int,
        rotation: Float = 0f,
    ) {
        stroke.color = color
        solid.color = color
        if (rotation == 0f) {
            art.draw(canvas, cx, cy, size, stroke, solid)
            return
        }
        canvas.save()
        canvas.rotate(rotation, cx, cy)
        art.draw(canvas, cx, cy, size, stroke, solid)
        canvas.restore()
    }

    private fun alpha(color: Int, amount: Float): Int =
        (color and 0x00FFFFFF) or ((amount.coerceIn(0f, 1f) * 255).toInt() shl 24)

    private enum class Zone { LIST, PANEL, OTHER }

    private sealed interface Hit {
        data class Category(val index: Int) : Hit
        data class Page(val dir: Int) : Hit
        data class Row(val index: Int) : Hit
        data class Option(val row: Int, val index: Int) : Hit
        data class Chip(val dir: Int) : Hit
        data object Back : Hit
        data object ListArea : Hit
        data object Panel : Hit
    }

    private companion object {
        /** the expanded choices sit on a light plane in every theme, as they do in the OEM */
        const val OPTS_BG = 0xFFA9A4B8.toInt()
        const val OPTS_INK = 0xFF16131A.toInt()
        const val OPTS_RULE = 0x2916131A
        const val OPTS_RADIO = 0x73FFFFFF

        /** the panel's top margin, the same 3.5u the list pads its first row by */
        const val ROW_PAD = 3.5f

        /** the list's own top margin, above its first row or its up chevron */
        const val LIST_PAD = 3.5f
    }
}
