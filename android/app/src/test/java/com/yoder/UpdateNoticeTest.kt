package com.yoder

import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.yoder.design.Scale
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

/** A failure waits for OK, so OK has to exist, have a size, and actually close the box. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class UpdateNoticeTest {

    @Test
    fun `the failure notice has an OK that closes it`() {
        Scale.fromHeight(600)
        val page = UpdateView(RuntimeEnvironment.getApplication()).apply {
            installedLabel = "alpha-2026.12.25.0841"
            render(UpdateState.Failed("No network connection."))
        }
        lay(page, 922, 516)

        val ok = find(page, "OK") ?: error("the notice has no OK button")
        assertTrue("OK is ${ok.width}x${ok.height}", ok.width > 0 && ok.height > 0)

        ok.performClick()
        lay(page, 922, 516)
        assertNull("the notice is still up after OK", find(page, "OK"))
    }

    private fun lay(page: View, w: Int, h: Int) {
        page.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY),
        )
        page.layout(0, 0, w, h)
    }

    private fun find(view: View, text: String): TextView? {
        if (view is TextView && view.text.toString() == text) return view
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) find(view.getChildAt(i), text)?.let { return it }
        }
        return null
    }
}
