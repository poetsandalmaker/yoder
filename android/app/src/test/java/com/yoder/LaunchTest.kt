package com.yoder

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [28, 34], qualifiers = "w1024dp-h600dp-land-xhdpi")
class LaunchTest {

    @Test
    fun launches() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        assertNotNull(activity)
    }

    @Test
    fun everyScreenDraws() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val open = MainActivity::class.java.getDeclaredMethod("open", String::class.java)
        open.isAccessible = true

        for (screen in listOf("", "menu", "audio", "setup")) {
            if (screen.isNotEmpty()) open.invoke(activity, screen)
            frame(activity.window.decorView)
        }
    }

    private fun frame(view: View) {
        view.measure(
            View.MeasureSpec.makeMeasureSpec(1024, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(600, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, 1024, 600)
        val bitmap = Bitmap.createBitmap(1024, 600, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
    }
}
