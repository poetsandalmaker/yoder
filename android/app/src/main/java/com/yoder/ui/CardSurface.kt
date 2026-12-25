package com.yoder.ui

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.yoder.design.Palette
import com.yoder.design.Scale

/**
 * The card every widget and menu tile sits on: a dark gradient that warms toward the bottom,
 * a glow rising from below the lower edge, a hairline border, and a halftone band across the
 * bottom third.
 */
object CardSurface {

    private const val TOP = 0xFF0C0F11.toInt()
    private const val BORDER = 0x29D7DDF6
    private const val CLEAR = 0x00000000

    private val body = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f
        color = BORDER
    }
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG)

    fun draw(canvas: Canvas, rect: RectF, palette: Palette) {
        body.shader = LinearGradient(
            rect.left, rect.top, rect.left, rect.bottom,
            intArrayOf(TOP, palette.cardMid, palette.cardBottom),
            floatArrayOf(0f, 0.58f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(rect, body)

        glow.shader = RadialGradient(
            rect.centerX(), rect.bottom + rect.height() * 0.22f, rect.width() * 0.65f,
            palette.cardGlow, CLEAR, Shader.TileMode.CLAMP,
        )
        canvas.drawRect(rect, glow)

        halftone(canvas, rect, palette)
        canvas.drawRect(rect, border)
    }

    /** Dots, finer than the original screenshots, fading out as they climb. */
    private fun halftone(canvas: Canvas, rect: RectF, palette: Palette) {
        val step = Scale.px(1.5f)
        if (step < 2f) return
        val bandTop = rect.bottom - rect.height() * 0.38f
        val radius = (step * 0.1f).coerceAtLeast(0.6f)
        var y = bandTop
        while (y < rect.bottom) {
            val climb = (y - bandTop) / (rect.bottom - bandTop)
            val alpha = (255 * 0.5f * climb * climb).toInt()
            dot.color = palette.dot
            dot.alpha = alpha
            var x = rect.left + step / 2f
            while (x < rect.right) {
                canvas.drawCircle(x, y, radius, dot)
                x += step
            }
            y += step
        }
    }
}
