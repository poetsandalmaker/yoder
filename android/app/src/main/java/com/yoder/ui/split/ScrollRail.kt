package com.yoder.ui.split

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import com.yoder.design.Glyph
import com.yoder.design.Icons
import com.yoder.design.Theme
import kotlin.math.abs

/** what the rail needs to know to draw itself */
data class RailState(
    val offset: Float = 0f,
    val max: Float = 0f,
    val back: Boolean = false,
    /** a view page has nothing to page, so the column carries the return chip and stops */
    val plain: Boolean = false,
)

/**
 * The panel's scroll column: two chevrons and a thumb, or a view page's return chip. It owns its
 * own pixels and its own hit areas; the split decides what it wants drawn and performs the action.
 */
class ScrollRail(context: Context) : View(context) {

    /** 1u, handed over by the host so the rail measures exactly like the rest of the split */
    var unit = 1f

    var state = RailState()

    var onUp: (() -> Unit)? = null
    var onDown: (() -> Unit)? = null
    var onBack: (() -> Unit)? = null

    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val solid = Paint(Paint.ANTI_ALIAS_FLAG)
    private val hair = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    private var downY = 0f
    private var pressed: (() -> Unit)? = null

    init {
        isClickable = true
    }

    override fun onDraw(canvas: Canvas) {
        val pad = 1.4f * unit
        val chip = 8.8f * unit
        val w = width.toFloat()
        val h = height.toFloat()
        val s = state

        if (s.back) {
            val backH = 10.8f * unit
            rect.set(0.6f * unit, pad, w - 0.6f * unit, pad + backH)
            solid.color = alpha(Theme.current.accent, 0.62f)
            canvas.drawRect(rect, solid)
            glyph(canvas, Icons.back, rect.centerX(), rect.centerY(), 6f * unit, Color.WHITE)
            if (s.plain) return
        } else {
            rect.set(0f, pad, w, pad + chip)
            chevron(canvas, rect, up = true, enabled = s.offset > 1f)
        }

        val topY = pad + if (s.back) 10.8f * unit else chip
        val bottomY = h - pad - chip
        val trackTop = topY + unit
        val trackBottom = bottomY - unit

        if (s.max > 0f) {
            hair.color = TRACK
            hair.strokeWidth = 2f
            canvas.drawLine(w / 2f, trackTop, w / 2f, trackBottom, hair)
            val span = trackBottom - trackTop
            val thumb = span * h / (h + s.max)
            val travel = span - thumb
            val at = trackTop + travel * (s.offset / s.max).coerceIn(0f, 1f)
            solid.color = Theme.current.accentLit
            canvas.drawRoundRect(RectF(w / 2f - unit, at, w / 2f + unit, at + thumb), unit, unit, solid)
        }

        rect.set(0f, bottomY, w, bottomY + chip)
        chevron(canvas, rect, up = false, enabled = s.offset < s.max - 1f)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downY = event.y
                pressed = actionAt(event.y)
            }
            MotionEvent.ACTION_UP -> {
                val action = pressed
                pressed = null
                if (action != null && abs(event.y - downY) <= 1.2f * unit) action.invoke()
            }
            MotionEvent.ACTION_CANCEL -> pressed = null
        }
        return true
    }

    /** the chip or chip-less slot under a y, in this view's own coordinates */
    private fun actionAt(y: Float): (() -> Unit)? {
        val pad = 1.4f * unit
        val chip = 8.8f * unit
        val s = state
        if (s.back) {
            return if (y in pad..(pad + 10.8f * unit)) onBack else null
        }
        if (y in pad..(pad + chip)) return onUp
        val bottom = height - pad - chip
        if (y in bottom..(bottom + chip)) return onDown
        return null
    }

    private fun chevron(canvas: Canvas, at: RectF, up: Boolean, enabled: Boolean) {
        solid.color = 0x12FFFFFF
        canvas.drawCircle(at.centerX(), at.centerY(), 4.4f * unit, solid)
        glyph(
            canvas, Icons.chevron, at.centerX(), at.centerY(), 5f * unit,
            if (enabled) 0xD9E2E8FF.toInt() else 0x52E2E8FF, if (up) 180f else 0f,
        )
    }

    private fun glyph(canvas: Canvas, art: Glyph, cx: Float, cy: Float, size: Float, color: Int, rotation: Float = 0f) {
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

    private companion object {
        const val TRACK = 0x73FFFFFF
    }
}
