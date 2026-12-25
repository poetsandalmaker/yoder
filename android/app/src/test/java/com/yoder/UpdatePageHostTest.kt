package com.yoder

import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.yoder.design.Scale
import com.yoder.ui.split.SplitView
import com.yoder.ui.update.UpdateView
import com.yoder.update.UpdateState
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The page inside its host, on a phone. The split lays a page out narrower than the split, so it
 * has to measure it at the panel too — measured at the full width and laid out narrower, the
 * page's right-hand column and its weighted buttons end up past the panel's edge, which is what
 * "no buttons, just back" looked like on the phone.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class UpdatePageHostTest {

    @Test
    fun `the hosted page is measured at the panel, not the split`() {
        for ((w, h) in listOf(1024 to 600, 2400 to 1080)) {
            Scale.fromHeight(h)
            val context = RuntimeEnvironment.getApplication()
            val page = UpdateView(context).apply {
                installedLabel = "alpha-2026.12.25.0824"
                render(UpdateState.Idle)
            }
            val split = SplitView(context)
            split.addView(page, ViewGroup.LayoutParams(-1, -1))
            SplitView::class.java.getDeclaredField("customChild")
                .apply { isAccessible = true }
                .set(split, page)

            split.measure(
                View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY),
            )
            split.layout(0, 0, w, h)

            val panel = page.width
            assertTrue("${w}x$h: page is $panel of $w", panel in 1 until w)
            for (text in listOf("Model Info", "History", "Check for Update")) {
                val button = find(page, text) ?: error("no '$text' button at ${w}x$h")
                val right = rightOf(button, page)
                assertTrue("${w}x$h: '$text' ends at $right, past the panel's $panel", right <= panel)
            }
        }
    }

    private fun rightOf(view: View, root: View): Int {
        var x = view.right
        var parent = view.parent as? View
        while (parent != null && parent !== root) {
            x += parent.left
            parent = parent.parent as? View
        }
        return x
    }

    private fun find(view: View, text: String): View? {
        if (view is TextView && view.text.toString() == text) return view
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) find(view.getChildAt(i), text)?.let { return it }
        }
        return null
    }
}
