package com.yoder.ui.split

import android.graphics.Canvas
import android.graphics.Paint
import com.yoder.design.Glyph

/** draws a glyph in one colour, optionally turned about its centre */
internal fun paintGlyph(
    canvas: Canvas,
    art: Glyph,
    cx: Float,
    cy: Float,
    size: Float,
    color: Int,
    rotation: Float,
    stroke: Paint,
    solid: Paint,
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
