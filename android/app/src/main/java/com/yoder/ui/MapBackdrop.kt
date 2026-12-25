package com.yoder.ui

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import com.yoder.design.Scale

/**
 * A stand-in for the moving map: a dark gradient with a few roads across it, so the cards
 * have something to sit on. MapLibre replaces this once there are tiles to draw.
 */
object MapBackdrop {

    private val base = Paint(Paint.ANTI_ALIAS_FLAG)
    private val road = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    fun draw(canvas: Canvas, w: Float, h: Float) {
        base.shader = LinearGradient(
            0f, 0f, 0f, h,
            0xFF0E1218.toInt(), 0xFF1B2231.toInt(), Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, base)

        road.strokeWidth = Scale.px(0.7f)
        road.color = 0x1FFFFFFF
        for (i in 1..6) {
            val y = h * (0.14f + i * 0.12f)
            canvas.drawLine(0f, y, w, y - Scale.px(2f), road)
        }
        road.color = 0x14FFFFFF
        for (i in 1..9) {
            val x = w * (0.06f + i * 0.1f)
            canvas.drawLine(x, 0f, x + Scale.px(3f), h, road)
        }
    }
}
