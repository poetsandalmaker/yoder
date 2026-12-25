package com.yoder

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.MotionEvent
import android.view.View
import com.yoder.design.Scale
import com.yoder.ui.setup.SetupData
import com.yoder.ui.split.ScrollBar
import com.yoder.ui.split.SplitView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The scrollbar column belongs to the panel: the last 17u of the width, never the whole screen. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class SplitGeometryTest {

    @Test
    fun `the scrollbar column is the last 17u of the panel`() {
        for ((w, h) in listOf(1024 to 600, 2400 to 1080)) {
            val column = column(split(w, h))
            val at = " at ${w}x$h"
            assertEquals("left$at", w - 17 * Scale.u, column.left.toFloat(), 2f)
            assertEquals("right$at", w.toFloat(), column.right.toFloat(), 0f)
            assertEquals("bottom$at", h.toFloat(), column.bottom.toFloat(), 0f)
        }
    }

    @Test
    fun `a drag on the panel scrolls it`() {
        val split = split(2400, 1080)
        draw(split)
        val before = column(split).state.offset
        drag(split, 900f, 1200f, 500f)
        draw(split)
        assertTrue("the panel did not scroll", column(split).state.offset > before + 40f)
    }

    @Test
    fun `dragging the column's pill scrolls the panel`() {
        val split = split(2400, 1080)
        draw(split)
        val column = column(split)
        val before = column.state.offset
        column.touch(MotionEvent.ACTION_DOWN, 800f)
        column.touch(MotionEvent.ACTION_MOVE, 860f)
        column.touch(MotionEvent.ACTION_MOVE, 920f)
        column.touch(MotionEvent.ACTION_UP, 920f)
        draw(split)
        assertTrue("the pill did not move the panel", column.state.offset > before + 20f)
    }

    private fun ScrollBar.touch(action: Int, y: Float) {
        val at = android.os.SystemClock.uptimeMillis()
        val event = MotionEvent.obtain(at, at, action, width / 2f, y, 0)
        dispatchTouchEvent(event)
        event.recycle()
    }

    private fun split(w: Int, h: Int): SplitView {
        Scale.fromHeight(h)
        val split = SplitView(RuntimeEnvironment.getApplication())
        split.submit(SetupData.set())
        split.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY),
        )
        split.layout(0, 0, w, h)
        return split
    }

    private fun column(split: SplitView): ScrollBar =
        SplitView::class.java.getDeclaredField("scrollBar")
            .apply { isAccessible = true }
            .get(split) as ScrollBar

    private fun draw(split: SplitView) {
        split.draw(Canvas(Bitmap.createBitmap(split.width, split.height, Bitmap.Config.ARGB_8888)))
    }

    /** a finger going up the panel: down, a few moves, up */
    private fun drag(split: SplitView, x: Float, from: Float, to: Float) {
        val start = android.os.SystemClock.uptimeMillis()
        fun send(action: Int, y: Float, at: Long) {
            val event = MotionEvent.obtain(start, start + at, action, x, y, 0)
            split.dispatchTouchEvent(event)
            event.recycle()
        }
        send(MotionEvent.ACTION_DOWN, from, 0)
        for (i in 1..4) send(MotionEvent.ACTION_MOVE, from + (to - from) * i / 4f, i * 16L)
        send(MotionEvent.ACTION_UP, to, 80)
    }
}
