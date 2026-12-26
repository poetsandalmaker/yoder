package com.yoder.ui.split

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.view.MotionEvent
import android.view.View
import com.yoder.design.Glyph
import com.yoder.design.Icons
import com.yoder.design.Theme
import kotlin.math.abs

/** what the column needs to know to draw itself */
data class ScrollBarState(
    val offset: Float = 0f,
    val max: Float = 0f,
    /** a page's column carries the return chip in the top slot instead of an up chevron */
    val back: Boolean = false,
)

/**
 * The panel's scroll column: two chevrons and a thumb on the panel's surface, or — on a page over
 * the panel — the return chip. It owns its own pixels and its own hit areas; the split decides
 * what it wants drawn and performs the action.
 *
 * A page's column is part of the page, so it paints the panel's own wash behind itself: the page
 * is then an opaque panel-sized surface and covers the panel rather than letting the panel's
 * thumb show through under its column.
 */
class ScrollBar(context: Context) : View(context) {

    /** 1u, handed over by the host so the column measures exactly like the rest of the split */
    var unit = 1f

    /** paints the panel's wash behind the furniture; on for a page's column, never the panel's */
    var surface = false
        set(value) {
            field = value
            invalidate()
        }

    var state = ScrollBarState()
        set(value) {
            if (value != field) {
                field = value
                invalidate()
            }
        }

    var onUp: (() -> Unit)? = null
    var onDown: (() -> Unit)? = null
    var onBack: (() -> Unit)? = null

    /** the panel's new offset while the pill is dragged, in the split's own units */
    var onScroll: ((Float) -> Unit)? = null

    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val solid = Paint(Paint.ANTI_ALIAS_FLAG)
    private val backdrop = Paint()
    private val hair = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    private var downY = 0f
    private var pressed: (() -> Unit)? = null
    private var dragging = false
    private var dragFrom = 0f
    private var dragY = 0f

    init {
        isClickable = true
    }

    override fun onDraw(canvas: Canvas) {
        val pad = 1.4f * unit
        val chip = 8.8f * unit
        val w = width.toFloat()
        val h = height.toFloat()
        val s = state

        // the panel's wash, vertical and x-independent, so this is the same surface the panel
        // already has under this strip — a page's column repaints it to cover what is behind
        if (surface) {
            backdrop.shader = LinearGradient(
                0f, 0f, 0f, h, Theme.current.panelTop, Theme.current.panelBottom, Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, w, h, backdrop)
            backdrop.shader = null
        }

        if (s.back) {
            val backH = 10.8f * unit
            rect.set(0.6f * unit, pad, w - 0.6f * unit, pad + backH)
            solid.color = alpha(Theme.current.accent, 0.62f)
            canvas.drawRect(rect, solid)
            glyph(canvas, Icons.back, rect.centerX(), rect.centerY(), 6f * unit, Color.WHITE)
        }

        // nothing to page: the column keeps its surface and draws no furniture at all
        if (s.max <= 0f) return

        if (!s.back) {
            rect.set(0f, pad, w, pad + chip)
            chevron(canvas, rect, up = true, enabled = s.offset > 1f)
        }

        val bottomY = h - pad - chip

        hair.color = TRACK
        hair.strokeWidth = 2f
        canvas.drawLine(w / 2f, trackTop(), w / 2f, trackBottom(), hair)
        val at = thumbTop() ?: 0f
        solid.color = Theme.current.accentLit
        canvas.drawRoundRect(
            RectF(w / 2f - unit, at, w / 2f + unit, at + thumbHeight()), unit, unit, solid,
        )

        rect.set(0f, bottomY, w, bottomY + chip)
        chevron(canvas, rect, up = false, enabled = s.offset < s.max - 1f)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downY = event.y
                pressed = actionAt(event.y)
                dragging = pressed == null && event.y >= trackTop() && event.y <= trackBottom()
                dragFrom = state.offset
                dragY = event.y
            }
            MotionEvent.ACTION_MOVE -> {
                if (dragging) {
                    val travel = trackBottom() - trackTop() - thumbHeight()
                    if (travel > 0f) {
                        val moved = dragFrom + (event.y - dragY) * state.max / travel
                        onScroll?.invoke(moved.coerceIn(0f, state.max))
                    }
                }
            }
            MotionEvent.ACTION_UP -> {
                val action = pressed
                val tapped = abs(event.y - downY) <= 1.2f * unit
                pressed = null
                when {
                    action != null && tapped -> action.invoke()
                    dragging && tapped -> pageTowards(event.y)
                }
                dragging = false
            }
            MotionEvent.ACTION_CANCEL -> {
                pressed = null
                dragging = false
            }
        }
        return true
    }

    /** the track, between the chevrons; the pill travels inside it */
    private fun trackTop(): Float = 1.4f * unit + (if (state.back) 10.8f * unit else 8.8f * unit) + unit

    private fun trackBottom(): Float = height - 1.4f * unit - 8.8f * unit - unit

    private fun thumbHeight(): Float =
        SplitMath.thumbHeight(trackBottom() - trackTop(), height.toFloat(), state.max)

    private fun thumbTop(): Float? {
        if (state.max <= 0f) return null
        return SplitMath.thumbTop(trackTop(), trackBottom() - trackTop(), thumbHeight(), state.offset, state.max)
    }

    /** a tap in the track moves one screen, the way a scrollbar's track does */
    private fun pageTowards(y: Float) {
        val at = thumbTop() ?: return
        if (y >= at && y <= at + thumbHeight()) return
        if (y < at) onUp?.invoke() else onDown?.invoke()
    }

    /** the chip or chip-less slot under a y, in this view's own coordinates */
    private fun actionAt(y: Float): (() -> Unit)? {
        val pad = 1.4f * unit
        val chip = 8.8f * unit
        val s = state
        if (s.back) {
            return if (y in pad..(pad + 10.8f * unit)) onBack else null
        }
        // nothing is drawn when there is nothing to page, so nothing here is pressable
        if (s.max <= 0f) return null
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
