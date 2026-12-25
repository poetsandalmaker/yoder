package com.yoder.ui.menu

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import android.view.MotionEvent
import android.view.View
import com.yoder.design.Glyph
import com.yoder.design.Palette
import com.yoder.design.Scale
import com.yoder.design.Theme
import com.yoder.ui.CardSurface
import com.yoder.ui.MapBackdrop
import kotlin.math.max
import kotlin.math.min

/**
 * A grid of square tiles, four across and as many rows as the list needs, with an optional
 * pill beneath it. The Menu fills it with six entries; the Apps page will fill the same grid
 * with whatever is installed, which is why the tiles are data rather than a fixed layout.
 *
 * Measurements follow the mockup: 33u tiles, 4u apart, the grid 5u under the bar and the pill
 * 1u off the bottom. The block caps its unit against the screen width so a narrow display
 * shrinks the tiles instead of overflowing.
 */
class TileGridView(context: Context) : View(context) {

    data class Tile(val id: String, val label: String, val glyph: Glyph)

    var tiles: List<Tile> = emptyList()
        set(value) {
            field = value
            invalidate()
        }

    var footer: Tile? = null
        set(value) {
            field = value
            invalidate()
        }

    var contentTop: Int = 0
        set(value) {
            field = value
            invalidate()
        }

    var onTile: ((Tile) -> Unit)? = null

    private val label = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
        color = INK
    }
    private val footLabel = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        color = Color.WHITE
    }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = INK
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK }
    private val pill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xDB60687E.toInt() }
    private val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f
        color = 0x29FFFFFF
    }
    private val press = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x1FFFFFFF }

    private var pressed: Tile? = null

    private fun unit(w: Float): Float = min(Scale.u, w * 0.00586f)

    private fun blockWidth(w: Float): Float = (TILE * 4f + GAP * 3f) * unit(w)

    private fun tileRects(): List<RectF> {
        val w = width.toFloat()
        val mu = unit(w)
        val size = TILE * mu
        val step = size + GAP * mu
        val left = (w - blockWidth(w)) / 2f
        val top = contentTop + TOP * mu
        return tiles.indices.map { index ->
            val x = left + (index % 4) * step
            val y = top + (index / 4) * step
            RectF(x, y, x + size, y + size)
        }
    }

    private fun footerRect(tile: Tile): RectF {
        val w = width.toFloat()
        val mu = unit(w)
        footLabel.textSize = min(Scale.head(), 5f * mu)
        val glyph = min(Scale.glyphSm(), 3.6f * mu)
        val content = glyph + 1.2f * mu + footLabel.measureText(tile.label)
        val pillHeight = max(glyph, footLabel.textSize) + 3.6f * mu
        val right = (w + blockWidth(w)) / 2f
        val bottom = height.toFloat() - BOTTOM * mu
        return RectF(right - content - 8.8f * mu, bottom - pillHeight, right, bottom)
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        MapBackdrop.draw(canvas, w, height.toFloat())
        // the tiles are the only thing to look at here, so the map is shaded far harder
        canvas.drawColor(0xB804080E.toInt())

        val palette = Theme.current
        val mu = unit(w)
        val rects = tileRects()
        tiles.forEachIndexed { index, tile -> drawTile(canvas, rects[index], tile, mu, palette) }
        footer?.let { drawFooter(canvas, it, mu) }
    }

    private fun drawTile(canvas: Canvas, rect: RectF, tile: Tile, mu: Float, palette: Palette) {
        CardSurface.draw(canvas, rect, palette)
        if (pressed?.id == tile.id) canvas.drawRect(rect, press)

        label.textSize = min(Scale.head(), 5f * mu)
        val baseline = rect.bottom - 2.6f * mu - label.descent()
        val artTop = rect.top + 2.4f * mu
        val artBottom = baseline + label.ascent()
        val art = min(11.5f * mu, rect.width() * 0.44f)

        stroke.color = INK
        fill.color = INK
        tile.glyph.draw(canvas, rect.centerX(), (artTop + artBottom) / 2f, art, stroke, fill)
        canvas.drawText(tile.label, rect.centerX(), baseline, label)
    }

    private fun drawFooter(canvas: Canvas, tile: Tile, mu: Float) {
        val rect = footerRect(tile)
        val radius = rect.height() / 2f
        val down = pressed?.id == tile.id
        val ink = if (down) 0xFF0B0D14.toInt() else Color.WHITE

        pill.color = if (down) 0xB8C8D0E8.toInt() else 0xDB60687E.toInt()
        canvas.drawRoundRect(rect, radius, radius, pill)
        canvas.drawRoundRect(rect, radius, radius, pillBorder)

        footLabel.textSize = min(Scale.head(), 5f * mu)
        footLabel.color = ink
        stroke.color = ink
        fill.color = ink
        val glyph = min(Scale.glyphSm(), 3.6f * mu)
        val gap = 1.2f * mu
        val left = rect.centerX() - (glyph + gap + footLabel.measureText(tile.label)) / 2f

        tile.glyph.draw(canvas, left + glyph / 2f, rect.centerY(), glyph, stroke, fill)
        canvas.drawText(
            tile.label,
            left + glyph + gap,
            rect.centerY() - (footLabel.ascent() + footLabel.descent()) / 2f,
            footLabel,
        )
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                pressed = tileAt(event.x, event.y)
                if (pressed != null) {
                    invalidate()
                    return true
                }
            }
            MotionEvent.ACTION_MOVE -> {
                val hit = tileAt(event.x, event.y)
                if (hit?.id != pressed?.id) {
                    pressed = hit
                    invalidate()
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                val hit = tileAt(event.x, event.y)
                val tapped = pressed
                pressed = null
                invalidate()
                if (hit != null && hit.id == tapped?.id) onTile?.invoke(hit)
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                pressed = null
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun tileAt(x: Float, y: Float): Tile? {
        val rects = tileRects()
        tiles.forEachIndexed { index, tile -> if (rects[index].contains(x, y)) return tile }
        footer?.let { if (footerRect(it).contains(x, y)) return it }
        return null
    }

    private companion object {
        const val INK = 0xFFF3F2FF.toInt()

        /** Tuned on the mockup's grid page: tile, gap, space under the bar, space to the pill. */
        const val TILE = 33f
        const val GAP = 4f
        const val TOP = 5f
        const val BOTTOM = 1f
    }
}
