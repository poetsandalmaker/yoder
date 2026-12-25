package com.yoder

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.yoder.design.Scale
import com.yoder.design.Theme
import com.yoder.ui.update.UpdateView
import com.yoder.update.Release
import com.yoder.update.UpdateState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * The page on the two shapes it has to survive: the unit (1024x600) and a phone whose landscape
 * is much wider (2400x1080). Type comes off the `u` ladder in px, so a label that fits on one
 * does not get to wrap on the other — that is the failure this pins down, and it shipped once.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class UpdatePageLayoutTest {

    private val release = Release("alpha-2026.12.25.0627", 515_907, "https://example.invalid/a.apk", 4_611_856)

    @Test
    fun `the page fits the unit`() = render(1024, 600, "update-unit")

    @Test
    fun `the page fits a phone`() = render(2400, 1080, "update-phone")

    private fun render(width: Int, height: Int, name: String) {
        Scale.fromHeight(height)
        val context = RuntimeEnvironment.getApplication()

        val page = UpdateView(context).apply {
            installedLabel = "alpha-2026.12.25.0627"
            render(UpdateState.Idle)
        }

        // the panel's frame: everything but the scroll column, below the bar
        val panelWidth = width - Scale.i(17f)
        val panelHeight = height - Scale.i(14f)
        page.measure(
            View.MeasureSpec.makeMeasureSpec(panelWidth, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(panelHeight, View.MeasureSpec.EXACTLY),
        )
        page.layout(0, 0, panelWidth, panelHeight)

        capture(page, panelWidth, panelHeight, "$name-idle.png")

        page.render(UpdateState.Found(release))
        capture(page, panelWidth, panelHeight, "$name-found.png")

        page.render(UpdateState.Downloading(release, 0.42f))
        capture(page, panelWidth, panelHeight, "$name-installing.png")

        val texts = ArrayList<TextView>()
        collect(page, texts)
        for (text in texts) {
            if (text.text.toString() in SINGLE_LINE) {
                assertEquals("'${text.text}' wrapped at ${width}x$height", 1, text.lineCount)
            }
        }
        assertTrue("nothing to check at ${width}x$height", texts.isNotEmpty())
    }

    private fun capture(page: UpdateView, width: Int, height: Int, name: String) {
        // a notice is added after the page was laid out, so lay it out again before drawing
        page.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
        )
        page.layout(0, 0, width, height)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        // the split paints the panel gradient behind a hosted page, so the page has no background
        val palette = Theme.current
        val wash = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                palette.panelTop, palette.panelBottom, Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), wash)
        page.draw(canvas)
        val out = File("build/reports/$name")
        out.parentFile?.mkdirs()
        FileOutputStream(out).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun collect(view: View, into: MutableList<TextView>) {
        if (view is TextView) into += view
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) collect(view.getChildAt(index), into)
        }
    }

    private companion object {
        val SINGLE_LINE = setOf(
            "Device", "Android", "Current", "New", "Software",
            "Model Info", "History", "Check for Update", "Update Software",
        )
    }
}
