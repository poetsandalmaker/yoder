package com.yoder.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.view.View
import com.yoder.design.Scale
import com.yoder.design.Theme

/**
 * The home page's backdrop: a stand-in for the moving map, plus the frame the widget grid
 * will sit in. The map is drawn, not real — MapLibre arrives later and replaces onDraw.
 */
class HomeView(context: Context) : View(context) {

    var contentTop: Int = 0

    private val mapPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val roadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val shade = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x6B04080D }
    private val divider = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x29E4E8F2 }
    private val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f
        color = 0xE0D6DAEE.toInt()
    }
    private val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        color = 0xFFF3F2FF.toInt()
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()

        mapPaint.shader = LinearGradient(0f, 0f, 0f, h, 0xFF0E1218.toInt(), 0xFF1B2231.toInt(), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, mapPaint)

        // a few roads so the backdrop reads as a map rather than a panel
        roadPaint.strokeWidth = Scale.px(0.7f)
        roadPaint.color = 0x1FFFFFFF
        for (i in 1..6) {
            val y = h * (0.14f + i * 0.12f)
            canvas.drawLine(0f, y, w, y - Scale.px(2f), roadPaint)
        }
        roadPaint.color = 0x14FFFFFF
        for (i in 1..9) {
            val x = w * (0.06f + i * 0.1f)
            canvas.drawLine(x, 0f, x + Scale.px(3f), h, roadPaint)
        }

        canvas.drawRect(0f, 0f, w, h, shade)

        /*
          Two equal halves, each carrying the page margin on all sides. The gap where
          they meet is therefore twice the edge margin, and gets a line down its middle.
          Stacked tiles sit one margin apart, the same as the edges.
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

    private fun card(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float, label: String) {
        val palette = Theme.current
        cardPaint.shader = LinearGradient(
            left, top, left, bottom,
            intArrayOf(palette.cardMid, palette.cardBottom),
            floatArrayOf(0.28f, 1f),
            Shader.TileMode.CLAMP,
        )
        val rect = RectF(left, top, right, bottom)
        canvas.drawRect(rect, cardPaint)
        canvas.drawRect(rect, cardBorder)

        labelPaint.textSize = Scale.head()
        canvas.drawText(label, left + Scale.px(3f), top + Scale.px(3f) - labelPaint.ascent(), labelPaint)
    }
}
