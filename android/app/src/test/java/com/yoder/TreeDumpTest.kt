package com.yoder

import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.yoder.design.Scale
import com.yoder.ui.update.UpdateView
import com.yoder.update.Release
import com.yoder.update.UpdateState
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class TreeDumpTest {
    @Test
    fun dump() {
        Scale.fromHeight(600)
        val page = UpdateView(RuntimeEnvironment.getApplication()).apply {
            installedLabel = "alpha-2026.12.25.0627"
            render(UpdateState.Idle)
        }
        page.measure(
            View.MeasureSpec.makeMeasureSpec(922, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(516, View.MeasureSpec.EXACTLY),
        )
        page.layout(0, 0, 922, 516)
        walk(page, 0)
    }

    private fun walk(view: View, depth: Int) {
        val text = (view as? TextView)?.text?.let { " text='$it'" } ?: ""
        println(
            "  ".repeat(depth) + view.javaClass.simpleName +
                " [${view.left},${view.top} ${view.right},${view.bottom}]" +
                " vis=${view.visibility} a=${view.alpha}$text",
        )
        if (view is ViewGroup) for (i in 0 until view.childCount) walk(view.getChildAt(i), depth + 1)
    }
}
