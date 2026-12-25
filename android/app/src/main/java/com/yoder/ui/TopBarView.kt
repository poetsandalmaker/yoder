package com.yoder.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import android.view.MotionEvent
import android.view.View
import com.yoder.design.Scale
import com.yoder.design.Theme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The bar that runs across every page except the full screen map: page title on the left,
 * clock and status cluster on the right. Drawn rather than composed so its metrics follow u
 * exactly, and so it costs one view.
 */
class TopBarView(context: Context) : View(context) {

    var title: String = "Home"
        set(value) {
            field = value
            invalidate()
        }

    /** The title doubles as a button: Home opens the Menu, Menu goes back. */
    var onTitleClick: (() -> Unit)? = null

    private val titleHit = RectF()
    private var titlePressed = false

    private val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val timePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
        color = 0xFFF4F4F6.toInt()
        // Tabular figures: every digit the same advance, so the clock does not shimmer as
        // the digits change and the colon stays put.
        fontFeatureSettings = "'tnum' 1"
    }
    private val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        letterSpacing = 0.06f
        color = 0xE0FFFFFF.toInt()
    }
    private val chipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x0FFFFFFF }
    private val badgeBox = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = 0x80FFFFFF.toInt()
    }
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xE0FFFFFF.toInt()
    }
    private val iconStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = 0xE0FFFFFF.toInt()
    }

    private val clockFormat = SimpleDateFormat("h:mm", Locale.US)
    private var timeText: String = ""

    private val tick = object : Runnable {
        override fun run() {
            val next = clockFormat.format(Date())
            if (next != timeText) {
                timeText = next
                invalidate()
            }
            postDelayed(this, 1000)
        }
    }

    init {
        timeText = clockFormat.format(Date())
        setBackgroundColor(Color.BLACK)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        post(tick)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(tick)
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        super.onMeasure(widthSpec, heightSpec)
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), Scale.i(14f))
    }

    override fun onDraw(canvas: Canvas) {
        val h = height.toFloat()
        val mid = h / 2f

        titlePaint.textSize = Scale.display()
        titlePaint.color = Theme.current.titleInk
        titlePaint.alpha = if (titlePressed) 150 else 255
        canvas.drawText(title, Scale.px(2f), mid - (titlePaint.ascent() + titlePaint.descent()) / 2f, titlePaint)

        // The tap target is the full height of the bar and runs a little past the word, so it
        // is easy to hit without having to aim at the letters.
        titleHit.set(0f, 0f, Scale.px(2f) + titlePaint.measureText(title) + Scale.px(4f), h)

        // Right to left: the status cluster sits against the edge, the clock to its left.
        val clusterLeft = drawStatus(canvas, width - Scale.px(2.4f), mid)

        /*
          The clock is right aligned against the cluster, the way the reference does it, so
          its right edge is pinned. With tabular figures every digit has the same advance, so
          going from 12:59 to 1:00 opens exactly one digit's worth of space on the left and
          moves nothing else. The gap to the cluster never changes either.
        */
        timePaint.textSize = Scale.time()
        val timeRight = clusterLeft - Scale.px(2.6f)
        val timeX = timeRight - timePaint.measureText(timeText)
        canvas.drawText(timeText, timeX, mid - (timePaint.ascent() + timePaint.descent()) / 2f, timePaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> if (titleHit.contains(event.x, event.y)) {
                titlePressed = true
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP -> {
                val fire = titlePressed && titleHit.contains(event.x, event.y)
                titlePressed = false
                invalidate()
                if (fire) {
                    onTitleClick?.invoke()
                    return true
                }
            }
            MotionEvent.ACTION_CANCEL -> if (titlePressed) {
                titlePressed = false
                invalidate()
            }
        }
        return super.onTouchEvent(event)
    }

    /** DCM badge, signal, wifi, battery, in one chip. Returns its left edge. */
    private fun drawStatus(canvas: Canvas, right: Float, mid: Float): Float {
        val pad = Scale.px(1.5f)
        val gap = Scale.px(1.5f)
        val icon = Scale.glyphSm()

        badgePaint.textSize = Scale.micro()
        val badgeTextWidth = badgePaint.measureText("DCM")
        val badgePad = Scale.px(0.7f)
        val badgeWidth = badgeTextWidth + badgePad * 2
        val badgeHeight = Scale.px(2.9f)

        val contentWidth = badgeWidth + gap + icon * 3 + gap * 2
        val chipLeft = right - contentWidth - pad * 2
        val chipTop = mid - Scale.px(2.2f)
        val chipBottom = mid + Scale.px(2.2f)
        canvas.drawRect(chipLeft, chipTop, right, chipBottom, chipPaint)

        var x = chipLeft + pad
        val badgeTop = mid - badgeHeight / 2f
        canvas.drawRect(x, badgeTop, x + badgeWidth, badgeTop + badgeHeight, badgeBox)
        canvas.drawText(
            "DCM",
            x + badgePad,
            mid - (badgePaint.ascent() + badgePaint.descent()) / 2f,
            badgePaint,
        )
        x += badgeWidth + gap

        drawSignal(canvas, x, mid, icon)
        x += icon + gap
        drawWifi(canvas, x, mid, icon)
        x += icon + gap
        drawBattery(canvas, x, mid, icon)

        return chipLeft
    }

    private fun drawSignal(canvas: Canvas, x: Float, mid: Float, size: Float) {
        val barWidth = size * 0.2f
        val gap = size * 0.12f
        val baseY = mid + size * 0.42f
        for (i in 0 until 3) {
            val barHeight = size * (0.34f + i * 0.24f)
            val left = x + i * (barWidth + gap)
            canvas.drawRect(left, baseY - barHeight, left + barWidth, baseY, iconPaint)
        }
    }

    private fun drawWifi(canvas: Canvas, x: Float, mid: Float, size: Float) {
        iconStroke.strokeWidth = size * 0.12f
        val cx = x + size / 2f
        val cy = mid + size * 0.3f
        val radius = size * 0.34f
        canvas.drawArc(
            RectF(cx - radius, cy - radius, cx + radius, cy + radius),
            225f, 90f, false, iconStroke,
        )
        val radius2 = size * 0.6f
        canvas.drawArc(
            RectF(cx - radius2, cy - radius2, cx + radius2, cy + radius2),
            225f, 90f, false, iconStroke,
        )
        canvas.drawCircle(cx, cy, size * 0.09f, iconPaint)
    }

    private fun drawBattery(canvas: Canvas, x: Float, mid: Float, size: Float) {
        val w = size * 0.78f
        val hh = size * 0.42f
        val top = mid - hh / 2f
        iconStroke.strokeWidth = size * 0.09f
        canvas.drawRect(x, top, x + w, top + hh, iconStroke)
        canvas.drawRect(x + w, mid - hh * 0.18f, x + w + size * 0.09f, mid + hh * 0.18f, iconPaint)
        canvas.drawRect(
            x + iconStroke.strokeWidth * 2,
            top + iconStroke.strokeWidth * 2,
            x + w - iconStroke.strokeWidth * 2,
            top + hh - iconStroke.strokeWidth * 2,
            iconPaint,
        )
    }
}
