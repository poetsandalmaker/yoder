package com.yoder

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import com.yoder.design.Icons
import com.yoder.design.Scale
import com.yoder.design.Theme
import com.yoder.ui.setup.SetupData
import com.yoder.ui.split.SplitCategory
import com.yoder.ui.split.SplitPanel
import com.yoder.ui.split.SplitRow
import com.yoder.ui.split.SplitRow.Toggle
import com.yoder.ui.split.SplitSet
import com.yoder.ui.split.SplitView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

/**
 * The column is the panel's surface plus furniture, and a page over the panel is a surface of its
 * own. Both were once drawn at the same time, so the panel's thumb hung under every page and the
 * page's dead chevrons drew over its own chip. These check pixels, because the bug was pixels.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1024dp-h600dp-land-mdpi")
class ScrollColumnTest {

    private val w = 1024
    private val h = 600

    private fun idle(ms: Long) = ShadowLooper.idleMainLooper(ms, TimeUnit.MILLISECONDS)

    private fun split(data: SplitSet): SplitView {
        Scale.fromHeight(h)
        val split = SplitView(RuntimeEnvironment.getApplication())
        split.contentTop = Scale.i(14f)
        split.submit(data)
        split.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY),
        )
        split.layout(0, 0, w, h)
        return split
    }

    private fun shot(split: SplitView): Bitmap {
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        split.draw(Canvas(bitmap))
        return bitmap
    }

    private fun tap(split: SplitView, x: Float, y: Float) {
        val at = SystemClock.uptimeMillis()
        fun send(action: Int) {
            val event = MotionEvent.obtain(at, at, action, x, y, 0)
            split.dispatchTouchEvent(event)
            event.recycle()
        }
        send(MotionEvent.ACTION_DOWN)
        send(MotionEvent.ACTION_UP)
        idle(600)
    }

    private fun drag(split: SplitView, x: Float, from: Float, to: Float) {
        val start = SystemClock.uptimeMillis()
        fun send(action: Int, y: Float, at: Long) {
            val event = MotionEvent.obtain(start, start + at, action, x, y, 0)
            split.dispatchTouchEvent(event)
            event.recycle()
        }
        send(MotionEvent.ACTION_DOWN, from, 0)
        for (i in 1..5) send(MotionEvent.ACTION_MOVE, from + (to - from) * i / 5f, i * 16L)
        send(MotionEvent.ACTION_UP, to, 100)
        idle(800)
    }

    private val columnLeft: Int get() = w - Scale.i(17f)

    private fun stripHas(bitmap: Bitmap, colour: Int): Boolean {
        for (y in Scale.i(14f) until h) {
            for (x in columnLeft until w) if (bitmap.getPixel(x, y) == colour) return true
        }
        return false
    }

    /** the strip at one y. One colour across it, clear of the chip's band, means it is surface. */
    private fun assertStripIsSurface(bitmap: Bitmap, y: Int) {
        val first = bitmap.getPixel(columnLeft + 1, y)
        for (x in columnLeft + 1 until w) {
            assertEquals("something is drawn in the column at y=$y", first, bitmap.getPixel(x, y))
        }
    }

    private val thumb: Int get() = Theme.current.accentLit

    /** the chevron's glyph, dimmed when it has nowhere to go */
    private val chevron: Int get() = 0x52E2E8FF.toInt()

    @Test
    fun `a page covers the panel, thumb and all`() {
        val split = split(SetupData.set())
        shot(split)

        // General scrolled, the way the owner reproduced it: the thumb is somewhere down the track
        drag(split, 460f, 320f, 280f)
        assertTrue("General's own thumb is there to hide", stripHas(shot(split), thumb))

        // Clock has four rows, so nothing scrolls there: the page's column is its own surface
        tap(split, 460f, 120f)
        val transitions = field(split, "transitions")!!
        assertEquals("the Clock page is open", "clock", field(transitions, "sub"))

        assertFalse("the panel's thumb showed through", stripHas(shot(split), thumb))
    }

    @Test
    fun `a page that fits draws no chevrons`() {
        val split = split(SetupData.set())
        shot(split)
        tap(split, 460f, 140f)
        val bitmap = shot(split)
        assertFalse("a dead chevron is drawn", stripHas(bitmap, chevron))
        for (y in listOf(200, 300, 400, 500)) assertStripIsSurface(bitmap, y)
    }

    @Test
    fun `the return chip survives, and closes the page`() {
        val split = split(SetupData.set())
        shot(split)
        tap(split, 460f, 140f)
        shot(split)

        val transitions = field(split, "transitions")!!
        assertEquals("clock", field(transitions, "sub"))

        tap(split, (w - Scale.i(8.5f)).toFloat(), (Scale.i(14f) + Scale.i(6f)).toFloat())
        assertNull("the chip closes the page", field(transitions, "sub"))
    }

    @Test
    fun `an empty panel draws no column furniture at all`() {
        // Audio's page, for now: one category, no rows
        val split = split(
            SplitSet(
                listOf(SplitCategory("source", "Source", Icons.music, SplitPanel("Source", emptyList()))),
                emptyMap(),
            ),
        )
        val bitmap = shot(split)
        assertFalse("an empty panel has no thumb", stripHas(bitmap, thumb))
        assertFalse("an empty panel has no chevrons", stripHas(bitmap, chevron))
        for (y in listOf(200, 300, 400, 500)) assertStripIsSurface(bitmap, y)
    }

    @Test
    fun `a page with rows to scroll keeps its thumb`() {
        val long = (1..20).map { Toggle("Row $it", true) }
        val split = split(
            SplitSet(
                listOf(
                    SplitCategory("a", "A", Icons.gear, SplitPanel("A", listOf(SplitRow.Nav("Long", "long")))),
                ),
                mapOf("long" to SplitPanel("Long", long)),
            ),
        )
        shot(split)
        tap(split, 460f, 140f)
        assertTrue("a page longer than the panel keeps its thumb", stripHas(shot(split), thumb))
    }

    private fun field(owner: Any, name: String): Any? =
        owner.javaClass.getDeclaredField(name).apply { isAccessible = true }.get(owner)
}
