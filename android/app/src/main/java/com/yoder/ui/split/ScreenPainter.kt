package com.yoder.ui.split

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.yoder.design.Icons
import com.yoder.design.Palette
import com.yoder.design.Scale
import com.yoder.design.Theme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Everything on the split that is neither a panel row nor the scroll bar: the rail's pages and
 * their chevrons, the shaded backdrop both halves sit on, and the clock chip on its own page.
 */
internal class ScreenPainter {

    private var hits: MutableList<Pair<RectF, Hit>>? = null

    private val unit: Float get() = Scale.u
    private val palette: Palette get() = Theme.current

    private val surface = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val solid = Paint(Paint.ANTI_ALIAS_FLAG)

    private fun rowHeight(): Float = SplitMath.rowHeight(unit)

    /** the gradient both halves sit on; a sub page washes the full width */
    fun wash(canvas: Canvas, left: Float, right: Float, top: Float, bottom: Float) {
        surface.shader = LinearGradient(
            0f, top, 0f, bottom,
            palette.panelTop, palette.panelBottom, Shader.TileMode.CLAMP,
        )
        canvas.drawRect(left, top, right, bottom, surface)
        surface.shader = null
    }

    /**
     * The rail: [categories] paged from [page], sliding from [pageFrom] by [pageSlide] toward
     * [pageDir], with the selection on [active]. The chevrons are furniture — the page slides
     * behind them, never with them.
     */
    fun rail(
        canvas: Canvas,
        categories: List<SplitCategory>,
        active: Int,
        page: Int,
        pageFrom: Int,
        pageDir: Int,
        pageSlide: Float,
        listW: Float,
        top: Float,
        bottom: Float,
        live: Boolean,
        into: MutableList<Pair<RectF, Hit>>,
    ) {
        hits = into
        surface.color = palette.listBg
        canvas.drawRect(0f, top, listW, bottom, surface)

        val h = rowHeight()
        val per = SplitMath.perPage(categories.size, SplitMath.slots(bottom - top, unit))
        val above = page > 0
        val below = page < SplitMath.lastPage(categories.size, per)
        val contentTop = top + SplitMath.LIST_PAD * unit + if (above) h else 0f
        val contentH = per * h

        canvas.save()
        canvas.clipRect(0f, contentTop, listW, contentTop + contentH)
        if (pageFrom >= 0 && pageSlide < 1f) {
            listPage(canvas, categories, active, pageFrom, per, contentTop, -pageDir * contentH * pageSlide, listW, live = false)
            listPage(canvas, categories, active, page, per, contentTop, (1f - pageSlide) * pageDir * contentH, listW, live)
        } else {
            listPage(canvas, categories, active, page, per, contentTop, 0f, listW, live)
        }
        canvas.restore()

        if (above) listNav(canvas, top + SplitMath.LIST_PAD * unit, listW, up = true, live)
        if (below) listNav(canvas, contentTop + contentH, listW, up = false, live)

        if (live) hits?.add(RectF(0f, top, listW, bottom) to Hit.ListArea)
        hits = null
    }

    /** one screenful of the list, shifted by [dy] so a page change can slide past its neighbour */
    private fun listPage(
        canvas: Canvas,
        categories: List<SplitCategory>,
        active: Int,
        at: Int,
        per: Int,
        origin: Float,
        dy: Float,
        listW: Float,
        live: Boolean,
    ) {
        val h = rowHeight()
        val first = at * per
        var y = origin + dy

        for (i in first until minOf(first + per, categories.size)) {
            val category = categories[i]
            val rect = RectF(0f, y, listW, y + h)
            if (i == active) {
                surface.color = palette.listSel
                canvas.drawRect(rect, surface)
            }
            val color = if (i == active) palette.listSelInk else palette.titleInk
            val glyphSize = Scale.glyphXl()
            paintGlyph(canvas, category.glyph, 4.4f * unit + glyphSize / 2f, y + h / 2f, glyphSize, color, 0f, stroke, solid)

            ink.textSize = Scale.head()
            ink.color = color
            ink.textAlign = Paint.Align.LEFT
            canvas.drawText(
                category.label,
                4.4f * unit + glyphSize + 2.4f * unit,
                y + h / 2f - (ink.ascent() + ink.descent()) / 2f,
                ink,
            )
            if (live) hits?.add(rect to Hit.Category(i))
            y += h
        }
    }

    /** an opaque row with a chevron, laid over the list so nothing shows through it */
    private fun listNav(canvas: Canvas, y: Float, listW: Float, up: Boolean, live: Boolean) {
        val h = rowHeight()
        surface.color = palette.listBg
        canvas.drawRect(0f, y, listW, y + h, surface)
        paintGlyph(
            canvas, Icons.chevron, listW / 2f, y + h / 2f, Scale.glyphMd(),
            0xB8E6EBFF.toInt(), if (up) 180f else 0f, stroke, solid,
        )
        if (live) hits?.add(RectF(0f, y, listW, y + h) to Hit.Page(if (up) -1 else 1))
    }

    /** the clock page's readout, bottom right of the panel */
    fun clock(canvas: Canvas, panel: SplitPanel, right: Float, bottom: Float) {
        val twentyFour = panel.rows.any {
            it is SplitRow.Toggle && it.label == "24-Hour Time Format" && it.on
        }
        val pattern = if (twentyFour) "HH:mm" else "h:mm a"
        val text = SimpleDateFormat(pattern, Locale.US).format(Date())

        ink.textSize = Scale.head()
        val padH = 3f * unit
        val padV = 1.4f * unit
        val w = ink.measureText(text) + padH * 2
        val h = Scale.head() + padV * 2
        val edge = right - 13f * unit
        val rect = RectF(edge - w, bottom - 6f * unit - h, edge, bottom - 6f * unit)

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
}
