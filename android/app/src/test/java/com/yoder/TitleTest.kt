package com.yoder

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import com.yoder.ui.TopBarView
import com.yoder.ui.split.SplitView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

/**
 * The title is the way back up: a page over the split closes to the split, the split goes to the
 * Menu, the Menu goes Home. It used to take the page's silent exit, so the bar kept the page's
 * title and stood there doing nothing — the activity held its own copy of "a page is open" and
 * never cleared it.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1024dp-h600dp-land-mdpi")
class TitleTest {

    private fun idle(ms: Long) = ShadowLooper.idleMainLooper(ms, TimeUnit.MILLISECONDS)

    private fun field(owner: Any, name: String): Any? =
        owner.javaClass.getDeclaredField(name).apply { isAccessible = true }.get(owner)

    private fun pressTitle(activity: MainActivity) {
        MainActivity::class.java.getDeclaredMethod("pressTitle").apply { isAccessible = true }
            .invoke(activity)
    }

    private fun pressHome(activity: MainActivity) {
        MainActivity::class.java.getDeclaredMethod("pressHome").apply { isAccessible = true }
            .invoke(activity)
    }

    private fun open(activity: MainActivity, screen: String) {
        MainActivity::class.java.getDeclaredMethod("open", String::class.java)
            .apply { isAccessible = true }.invoke(activity, screen)
        idle(600)
    }

    private fun frame(activity: MainActivity) {
        val decor = activity.window.decorView
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(1024, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(600, View.MeasureSpec.EXACTLY),
        )
        decor.layout(0, 0, 1024, 600)
        field(activity, "setup")!!.let { it as View }
            .draw(Canvas(Bitmap.createBitmap(1024, 600, Bitmap.Config.ARGB_8888)))
    }

    private fun tap(activity: MainActivity, x: Float, y: Float) {
        val split = field(activity, "setup") as SplitView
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

    private fun title(activity: MainActivity) = (field(activity, "topBar") as TopBarView).title

    private fun pageOpen(activity: MainActivity): Any? {
        val split = field(activity, "setup")!!
        val transitions = field(split, "transitions")!!
        return field(transitions, "sub")
    }

    @Test
    fun `the title closes a page with the slide, then goes to the Menu`() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        open(activity, "setup")
        frame(activity)

        tap(activity, 460f, 140f)
        assertEquals("the Clock page is open", "clock", pageOpen(activity))
        assertEquals("the bar took the page's title", "Clock", title(activity))

        pressTitle(activity)
        assertNotNull("the page slides out rather than vanishing", pageOpen(activity))
        assertEquals("the bar is the screen's again at once", "Setup", title(activity))

        idle(600)
        assertNull("the page is gone", pageOpen(activity))
        assertEquals("Setup", title(activity))

        pressTitle(activity)
        idle(600)
        assertEquals("the split goes to the Menu", "Menu", title(activity))
    }

    @Test
    fun `the title still works after leaving Setup and coming back`() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        open(activity, "setup")
        frame(activity)
        tap(activity, 460f, 140f)
        assertEquals("clock", pageOpen(activity))

        // Home key out of a page, Home key again for the Menu, then back into Setup
        pressHome(activity)
        idle(600)
        pressHome(activity)
        idle(600)
        open(activity, "setup")
        frame(activity)
        assertEquals("Setup", title(activity))

        pressTitle(activity)
        idle(600)
        assertEquals("the title reaches the Menu", "Menu", title(activity))
    }
}
