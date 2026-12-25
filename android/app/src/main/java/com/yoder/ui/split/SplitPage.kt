package com.yoder.ui.split

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader

/**
 * The split's panel: the region right of the category column. It owns its surface, so the gradient
 * runs under the scroll column as well, and it owns the rect a hosted page may occupy — the panel
 * minus the scroll column, never the column itself.
 */
class SplitPage {

    val rect = RectF()

    /** where content goes: the panel without the scroll column */
    val content = RectF()

    private val paint = Paint()

    fun bounds(left: Float, top: Float, right: Float, bottom: Float, column: Float) {
        rect.set(left, top, right, bottom)
        content.set(left, top, right - column, bottom)
    }

    /** one surface for the whole panel, column included */
    fun surface(canvas: Canvas, top: Int, bottom: Int) {
        paint.shader = LinearGradient(
            rect.left, rect.top, rect.left, rect.bottom, top, bottom, Shader.TileMode.CLAMP,
        )
        canvas.drawRect(rect, paint)
        paint.shader = null
    }
}
