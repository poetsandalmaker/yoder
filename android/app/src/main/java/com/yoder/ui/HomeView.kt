package com.yoder.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import android.view.View
import com.yoder.design.Scale
import com.yoder.design.Theme

/**
 * Home: the map with the widget grid over it. The tiles are frames for now — their content
 * comes with the widgets themselves.
 */
class HomeView(context: Context) : View(context) {

    var contentTop: Int = 0

    private val shade = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x6B04080D }
    private val divider = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x29E4E8F2 }
    private val label = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        color = 0xFFF3F2FF.toInt()
    }
    private val rect = RectF()

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()

        MapBackdrop.draw(canvas, w, h)
        canvas.drawRect(0f, 0f, w, h, shade)

        /*
          Two equal halves, each carrying the page margin on all sides. The gap where they
          meet is therefore twice the edge margin, and gets a line down its middle. Stacked
          tiles sit one margin apart, the same as the edges.
        */
        val margin = Scale.px(2f)
        val top = contentTop + margin
        val bottom = h - margin
        val half = w / 2f
        val split = (top + bottom) / 2f

        card(canvas, margin, top, half - margin, bottom, "Clock")
        card(canvas, half + margin, top, w - margin, split - margin / 2f, "Scout GPS Link")
        card(canvas, half + margin, split + margin / 2f, w - margin, bottom, "Eco")

        canvas.drawRect(half - 0.5f, contentTop.toFloat(), half + 0.5f, h, divider)
    }

    private fun card(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float, text: String) {
        rect.set(left, top, right, bottom)
        CardSurface.draw(canvas, rect, Theme.current)

        label.textSize = Scale.head()
        canvas.drawText(text, left + Scale.px(3f), top + Scale.px(3f) - label.ascent(), label)
    }
}
