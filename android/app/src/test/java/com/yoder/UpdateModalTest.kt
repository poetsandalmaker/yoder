package com.yoder

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.yoder.design.Scale
import com.yoder.ui.split.SplitView
import com.yoder.ui.update.UpdateView
import com.yoder.update.UpdateState
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/** A modal belongs to the split: it shades the whole screen, column included, and closes on OK. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class UpdateModalTest {

    @Test
    fun `a modal shades the column, centres on the screen, and closes`() {
        Scale.fromHeight(1080)
        val context = RuntimeEnvironment.getApplication()
        val plainPixels = render(split(context, UpdateState.Idle))
        val split = split(context, UpdateState.Failed("No network connection."))
        val pixels = render(split)

        assertTrue("the column is not shaded", pixels.getPixel(2300, 700) != plainPixels.getPixel(2300, 700))

        val ok = find(split, "OK") ?: error("the modal has no OK")
        assertTrue("the box is not centred on the screen", abs(centre(ok, split) - 1200) < 60)

        ok.performClick()
        lay(split)
        assertNull("the modal survived OK", find(split, "OK"))
    }

    private fun split(context: android.content.Context, state: UpdateState): SplitView {
        val page = UpdateView(context).apply { installedLabel = "alpha-2026.12.25.1050" }
        val split = SplitView(context)
        page.host = split
        split.addView(page, ViewGroup.LayoutParams(-1, -1))
        SplitView::class.java.getDeclaredField("customChild")
            .apply { isAccessible = true }
            .set(split, page)
        lay(split)
        page.render(state)
        lay(split)
        return split
    }

    private fun lay(split: SplitView) {
        split.measure(
            View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
        )
        split.layout(0, 0, 2400, 1080)
    }

    private fun render(view: View): Bitmap {
        val bitmap = Bitmap.createBitmap(2400, 1080, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        return bitmap
    }

    private fun centre(view: View, root: View): Int {
        var x = view.left + view.width / 2
        var parent = view.parent as? View
        while (parent != null && parent !== root) {
            x += parent.left
            parent = parent.parent as? View
        }
        return x
    }

    private fun find(view: View, text: String): TextView? {
        if (view is TextView && view.text.toString() == text) return view
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) find(view.getChildAt(i), text)?.let { return it }
        }
        return null
    }
}
