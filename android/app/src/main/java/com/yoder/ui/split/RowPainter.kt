package com.yoder.ui.split

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.yoder.design.Icons
import com.yoder.design.Palette
import com.yoder.design.Scale
import com.yoder.design.Theme

/**
 * The panel's rows: labels, values, switches, the theme card and a picker's unrolled choices.
 * It records the touch targets as it draws them, so the split hit-tests what is on screen rather
 * than recomputing where it thinks things are.
 */
internal class RowPainter {

    private var hits: MutableList<Pair<RectF, Hit>>? = null

    private val unit: Float get() = Scale.u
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

    private fun rowHeight(): Float = SplitMath.rowHeight(unit)

    /**
     * Draws [rows] into the panel between [top] and [bottom], scrolled by [offset], with the
     * picker at [pickRow] unrolled by [open]. [grant] answers for a permission row's switch.
     */
    fun paint(
        canvas: Canvas,
        rows: List<SplitRow>,
        x: Float,
        w: Float,
        offset: Float,
        open: Float,
        pickRow: Int,
        top: Float,
        bottom: Float,
        live: Boolean,
        grant: ((GrantSystem) -> Boolean)?,
        into: MutableList<Pair<RectF, Hit>>,
    ) {
        hits = into
        canvas.save()
        canvas.clipRect(x, top, x + w, bottom)

        var y = top + SplitMath.ROW_PAD * unit - offset
        rows.forEachIndexed { i, row ->
            val isOpen = live && i == pickRow && open > 0f
            drawRow(canvas, row, i, x, y, w, isOpen, live, grant)
            y += rowHeight()
            if (row is SplitRow.Pick && isOpen) {
                val options = row.values.size * rowHeight() * open
                drawOptions(canvas, row, i, x, y, w, options, live)
                y += options
            }
        }
        canvas.restore()

        if (live) hits?.add(RectF(x, top, x + w, bottom) to Hit.Panel)
        hits = null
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
        grant: ((GrantSystem) -> Boolean)?,
    ) {
        val h = rowHeight()
        val mid = y + h / 2f
        val right = x + w - 2.7f * unit

        if (open) {
            surface.color = palette.accentDeep
            canvas.drawRect(x, y, x + w, y + h, surface)
        }

        hair.color = palette.rule
        if (index == 0) canvas.drawLine(x + 2.4f * unit, y, x + w, y, hair)
        canvas.drawLine(x + 2.4f * unit, y + h, x + w, y + h, hair)

        val color = if (open) Color.WHITE else palette.titleInk
        val paint = if (row is SplitRow.Header) bold else ink
        paint.textSize = Scale.head()
        paint.color = color
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText(row.label, x + 3.7f * unit, mid - (paint.ascent() + paint.descent()) / 2f, paint)

        when (row) {
            is SplitRow.Pick -> {
                if (row.theme) {
                    drawThemeCard(canvas, right - Scale.glyphMd() - 2.4f * unit, mid, row.value)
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
                paintGlyph(
                    canvas, Icons.chevron, right - Scale.glyphMd() / 2f, mid, Scale.glyphMd(),
                    0xB8E2E8FF.toInt(), if (open) 180f else 0f, stroke, solid,
                )
            }
            is SplitRow.Toggle -> drawSwitch(canvas, right, mid, row.on)
            is SplitRow.Grant -> drawSwitch(canvas, right, mid, grant?.invoke(row.system) == true)
            else -> Unit
        }

        if (live) hits?.add(RectF(x, y, x + w, y + h) to Hit.Row(index))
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

        val h = rowHeight()
        val radio = Scale.glyphLg()
        row.values.forEachIndexed { i, label ->
            val top = y + i * h
            val mid = top + h / 2f
            val cx = x + 3.7f * unit + radio / 2f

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
                cx + radio / 2f + 2.6f * unit,
                mid - (ink.ascent() + ink.descent()) / 2f,
                ink,
            )

            hair.color = OPTS_RULE
            canvas.drawLine(x + 2.4f * unit, top + h, x + w, top + h, hair)
            if (live) hits?.add(RectF(x, top, x + w, top + h) to Hit.Option(index, i))
        }
        canvas.restore()
    }

    private fun drawSwitch(canvas: Canvas, right: Float, mid: Float, on: Boolean) {
        val w = 26f * unit
        val h = 8.6f * unit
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
            if (on) rect.right - 2.2f * unit else rect.left + 2.2f * unit,
            mid - (ink.ascent() + ink.descent()) / 2f,
            ink,
        )
    }

    private fun drawThemeCard(canvas: Canvas, right: Float, mid: Float, value: Int) {
        val theme = Theme.all.getOrNull(value) ?: return
        val w = 19f * unit
        val h = 7f * unit
        val rect = RectF(right - w, mid - h / 2f, right, mid + h / 2f)
        surface.shader = LinearGradient(
            rect.left, rect.top, rect.left, rect.bottom,
            theme.cardMid, theme.cardBottom, Shader.TileMode.CLAMP,
        )
        canvas.drawRect(rect, surface)
        surface.shader = null

        val lineH = 1.1f * unit
        val inset = 1.4f * unit
        val lines = listOf(theme.accentLit, theme.titleInk, theme.accent)
        var y = rect.top + inset
        lines.forEachIndexed { i, color ->
            solid.color = color
            val lineW = if (i == lines.lastIndex) (w - inset * 2) * 0.68f else w - inset * 2
            canvas.drawRect(RectF(rect.left + inset, y, rect.left + inset + lineW, y + lineH), solid)
            y += lineH + 0.9f * unit
        }
    }

    private companion object {
        const val OPTS_BG = 0xFFA9A4B8.toInt()
        const val OPTS_INK = 0xFF16131A.toInt()
        const val OPTS_RULE = 0x2916131A
        const val OPTS_RADIO = 0x73FFFFFF
    }
}
