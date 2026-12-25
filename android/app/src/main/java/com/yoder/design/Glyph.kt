package com.yoder.design

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.core.graphics.PathParser

/**
 * Line art on a 24 unit grid, the viewBox the mockup's icons are drawn in, so the same path
 * data carries over unchanged and one draw call scales it to whatever size a view needs.
 */
class Glyph(private val parts: List<Part>) {

    sealed interface Part {
        data class Ink(val d: String) : Part
        data class Circle(val cx: Float, val cy: Float, val r: Float, val filled: Boolean = false) : Part
        data class Box(val x: Float, val y: Float, val w: Float, val h: Float, val r: Float) : Part
        /** Radial ticks, drawn from the centre outwards. */
        data class Spokes(val count: Int, val from: Float, val to: Float) : Part
    }

    private val parsed = HashMap<String, Path>()

    fun draw(canvas: Canvas, cx: Float, cy: Float, size: Float, stroke: Paint, fill: Paint) {
        val restoreWidth = stroke.strokeWidth
        canvas.save()
        canvas.translate(cx - size / 2f, cy - size / 2f)
        canvas.scale(size / 24f, size / 24f)
        stroke.strokeWidth = 1.8f
        for (part in parts) {
            when (part) {
                is Part.Ink -> canvas.drawPath(path(part.d), stroke)
                is Part.Circle ->
                    if (part.filled) canvas.drawCircle(part.cx, part.cy, part.r, fill)
                    else canvas.drawCircle(part.cx, part.cy, part.r, stroke)
                is Part.Box -> canvas.drawRoundRect(
                    RectF(part.x, part.y, part.x + part.w, part.y + part.h),
                    part.r, part.r, stroke,
                )
                is Part.Spokes -> {
                    canvas.save()
                    canvas.translate(12f, 12f)
                    repeat(part.count) {
                        canvas.rotate(360f / part.count)
                        canvas.drawLine(0f, part.from, 0f, part.to, stroke)
                    }
                    canvas.restore()
                }
            }
        }
        stroke.strokeWidth = restoreWidth
        canvas.restore()
    }

    private fun path(d: String): Path = parsed.getOrPut(d) { PathParser.createPathFromPathData(d) ?: Path() }
}
