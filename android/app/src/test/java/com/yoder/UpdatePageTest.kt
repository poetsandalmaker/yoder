package com.yoder

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import com.yoder.ui.split.SplitView
import com.yoder.ui.update.UpdateView
import com.yoder.update.Release
import com.yoder.update.UpdateState
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The update page is the first page that is not rows, so it is worth proving that the split view
 * hosts it, that it survives being drawn, and that every state it can be handed lays out.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1024dp-h600dp-land-xhdpi")
class UpdatePageTest {

    private val release = Release("alpha-2026.12.26.0900", 515_000, "https://example.invalid/a.apk", 4_568_700)

    @Test
    fun `the split hosts the update page and it draws every state`() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()

        val open = MainActivity::class.java.getDeclaredMethod("open", String::class.java)
            .apply { isAccessible = true }
        open.invoke(activity, "setup")

        val split = MainActivity::class.java.getDeclaredField("setup")
            .apply { isAccessible = true }
            .get(activity) as SplitView

        val openSub = SplitView::class.java.getDeclaredMethod("openSub", String::class.java)
            .apply { isAccessible = true }
        openSub.invoke(split, "software")
        frame(activity.window.decorView)

        val page = (0 until split.childCount)
            .map { split.getChildAt(it) }
            .filterIsInstance<UpdateView>()
            .firstOrNull()
        assertNotNull("the update page is hosted by the split", page)

        for (state in listOf(
            UpdateState.Idle,
            UpdateState.Checking,
            UpdateState.UpToDate,
            UpdateState.Found(release),
            UpdateState.Downloading(release, 0.42f),
            UpdateState.Ready(release, java.io.File("/tmp/none.apk")),
            UpdateState.Failed("GitHub answered 500"),
        )) {
            page!!.render(state)
            frame(activity.window.decorView)
        }
    }

    private fun frame(view: View) {
        view.measure(
            View.MeasureSpec.makeMeasureSpec(1024, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(600, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, 1024, 600)
        view.draw(Canvas(Bitmap.createBitmap(1024, 600, Bitmap.Config.ARGB_8888)))
    }
}
