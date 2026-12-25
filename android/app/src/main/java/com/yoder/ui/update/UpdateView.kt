package com.yoder.ui.update

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import com.yoder.design.Scale
import com.yoder.design.Theme
import com.yoder.ui.split.HostedPage
import com.yoder.update.UpdateState

/**
 * The update page, as a real view rather than rows: the split view draws rows on a canvas, and a
 * page with buttons, a notice and a progress bar has no business being painted by hand.
 *
 * It shows the state it is handed and reports presses. It never checks, downloads or installs —
 * the controller does that, and the activity decides what a press means.
 */
class UpdateView(context: Context) : FrameLayout(context), HostedPage {

    /** the version this build carries, shown as the Current column */
    var installedLabel: String = ""

    /** the main button: what it does depends on the state the host is holding */
    var onPrimary: (() -> Unit)? = null

    /** true while a modal is up, so the host can keep its own furniture out of the way */
    var onModal: ((Boolean) -> Unit)? = null

    /** the scroll column beside the panel, which a modal's shade has to cover too */
    override var shadeReach: Int = 0

    private val handler = Handler(Looper.getMainLooper())

    private companion object {
        const val IDENTITY_H = 9f
        const val HEADER_H = 7f
        const val ROW_H = 10.8f
        const val BUTTON_H = 9.6f
        const val CURRENT_W = 24f
        const val NEW_W = 18f
    }
    private val ink = ArrayList<TextView>()
    private val muted = ArrayList<TextView>()

    private lateinit var currentValue: TextView
    private lateinit var newValue: TextView
    private lateinit var currentHead: TextView
    private lateinit var newHead: TextView
    private lateinit var primary: TextView
    private var notice: View? = null
    private var install: View? = null
    private var percent: TextView? = null

    init {
        // the shade runs past this frame, over the column the split keeps for itself
        clipChildren = false
        build()
    }

    // ---- construction ----------------------------------------------------------------------

    private fun build() {
        val body = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(Scale.i(4.6f), Scale.i(3.2f), Scale.i(4.6f), Scale.i(3f))
        }

        body.addView(identity("Device", Build.MODEL), fixed(IDENTITY_H))
        body.addView(identity("Android", Build.VERSION.RELEASE), fixed(IDENTITY_H))

        currentValue = value(CURRENT_W)
        newValue = value(NEW_W)

        body.addView(header(), fixed(HEADER_H))
        body.addView(row { line ->
            line.addView(label("Software"), LinearLayout.LayoutParams(0, MATCH_PARENT, 1f))
            line.addView(currentValue)
            line.addView(newValue)
        }, fixed(ROW_H))

        body.addView(View(context), LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))

        val footer = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(button("Model Info") {}, weight())
            addView(button("History") {}, weight())
            primary = button("Check for Update") { onPrimary?.invoke() }
            addView(primary, weight())
        }
        body.addView(footer, fixed(BUTTON_H).apply { topMargin = Scale.i(3f) })

        addView(body, LayoutParams(MATCH_PARENT, MATCH_PARENT))
        paint()
    }

    private fun identity(name: String, value: String): View = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(
            TextView(context).apply {
                text = name
                setTextSize(TypedValue.COMPLEX_UNIT_PX, Scale.head())
                gravity = Gravity.CENTER_VERTICAL
                ink += this
            },
            LinearLayout.LayoutParams(Scale.i(36f), MATCH_PARENT),
        )
        addView(
            TextView(context).apply {
                text = value
                setTextSize(TypedValue.COMPLEX_UNIT_PX, Scale.head())
                gravity = Gravity.CENTER_VERTICAL
                ink += this
            },
            LinearLayout.LayoutParams(0, MATCH_PARENT, 1f),
        )
    }

    private fun header(): View = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        currentHead = column("Current", CURRENT_W)
        newHead = column("New", NEW_W)
        addView(View(context), LinearLayout.LayoutParams(0, MATCH_PARENT, 1f))
        addView(currentHead)
        addView(newHead)
    }

    private fun column(text: String, width: Float): TextView = TextView(context).apply {
        this.text = text
        setTextSize(TypedValue.COMPLEX_UNIT_PX, Scale.body())
        gravity = Gravity.END or Gravity.CENTER_VERTICAL
        muted += this
        layoutParams = LinearLayout.LayoutParams(Scale.i(width), MATCH_PARENT)
    }

    private fun row(fill: (LinearLayout) -> Unit): View {
        val rule = View(context).apply { setBackgroundColor(Theme.current.rule) }
        val line = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            fill(this)
        }
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(rule, LinearLayout.LayoutParams(MATCH_PARENT, 1))
            addView(line, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        }
    }

    private fun label(text: String): TextView = TextView(context).apply {
        this.text = text
        setTextSize(TypedValue.COMPLEX_UNIT_PX, Scale.head())
        ink += this
    }

    private fun value(width: Float): TextView = TextView(context).apply {
        text = "–"
        setTextSize(TypedValue.COMPLEX_UNIT_PX, Scale.head())
        gravity = Gravity.END or Gravity.CENTER_VERTICAL
        ink += this
        layoutParams = LinearLayout.LayoutParams(Scale.i(width), MATCH_PARENT)
    }

    private fun button(text: String, press: () -> Unit): TextView = TextView(context).apply {
        this.text = text
        setTextSize(TypedValue.COMPLEX_UNIT_PX, Scale.head())
        gravity = Gravity.CENTER
        setOnClickListener { press() }
        ink += this
    }

    private fun fixed(height: Float) = LinearLayout.LayoutParams(MATCH_PARENT, Scale.i(height))

    private fun weight() = LinearLayout.LayoutParams(0, MATCH_PARENT, 1f).apply {
        marginStart = Scale.i(1.6f)
    }

    // ---- state -----------------------------------------------------------------------------

    fun render(state: UpdateState) {
        currentValue.text = installedLabel
        when (state) {
            UpdateState.Idle -> {
                newValue.text = "–"
                primary.text = "Check for Update"
                primary.isEnabled = true
                hideInstall()
            }
            UpdateState.Checking -> {
                newValue.text = "…"
                primary.text = "Checking…"
                primary.isEnabled = false
            }
            UpdateState.UpToDate -> {
                newValue.text = installedLabel
                primary.text = "Check for Update"
                primary.isEnabled = true
                hideInstall()
                notice("Your software is up to date.", fade = true)
            }
            is UpdateState.Found -> {
                newValue.text = state.release.tag
                requestLayout()
                primary.text = "Update Software"
                primary.isEnabled = true
                hideInstall()
                notice("New software was found.", fade = true)
            }
            is UpdateState.Downloading -> {
                primary.isEnabled = false
                showInstall(state.fraction)
            }
            is UpdateState.Ready -> {
                newValue.text = state.release.tag
                primary.text = "Install"
                primary.isEnabled = true
                hideInstall()
            }
            is UpdateState.Failed -> {
                primary.text = "Check for Update"
                primary.isEnabled = true
                hideInstall()
                notice(state.message, fade = false)
            }
        }
        paint()
    }

    /**
     * A version label is not a module number: "alpha-2026.12.25.0627" is four times the width of
     * "1162", so the two columns take the width their own text needs and stay a column. It has to
     * happen before the children are measured, hence in onMeasure — setting params from
     * onSizeChanged would only take effect a frame later, with a visibly wrong first draw.
     */
    private fun applyColumnWidth(available: Int) {
        if (available <= 0) return
        val paint = currentValue.paint
        val widest = maxOf(
            paint.measureText(currentValue.text.toString()),
            paint.measureText(newValue.text.toString()),
            paint.measureText(currentHead.text.toString()),
        )
        val size = (widest + Scale.px(2.4f)).toInt().coerceAtMost((available * 0.42f).toInt())
        for (view in listOf(currentValue, newValue, currentHead, newHead)) {
            (view.layoutParams as? LinearLayout.LayoutParams)?.width = size
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val available = View.MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight
        applyColumnWidth(available)
        notice?.let { dim ->
            (dim.layoutParams as? LayoutParams)?.width = available + shadeReach
            // the shade reaches over the column, the box stays centred on the panel
            dim.setPadding(0, 0, shadeReach, 0)
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    // ---- notice and confirm ----------------------------------------------------------------

    private fun notice(text: String, fade: Boolean) {
        dismissNotice()
        val box = box(text)
        if (!fade) box.addView(dialogButton("OK") { dismissNotice() }, boxButton())
        val dim = dim(box)
        addView(dim, LayoutParams(MATCH_PARENT, MATCH_PARENT))
        notice = dim
        onModal?.invoke(true)

        if (fade) {
            handler.postDelayed({
                dim.animate().alpha(0f).setDuration(420).withEndAction { dismissNotice() }.start()
            }, 1600)
        }
    }

    /** something the host has to say, e.g. that installing needs a permission first */
    fun alert(text: String, onOk: (() -> Unit)? = null) {
        dismissNotice()
        val box = box(text)
        box.addView(dialogButton("OK") { dismissNotice(); onOk?.invoke() }, boxButton())
        val dim = dim(box)
        addView(dim, LayoutParams(MATCH_PARENT, MATCH_PARENT))
        notice = dim
        onModal?.invoke(true)
    }

    /** the size and the question, with the two choices the OEM gives */
    fun confirm(lines: List<String>, yes: String, no: String, onYes: () -> Unit) {
        dismissNotice()
        val box = box(lines.joinToString("\n"))
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(dialogButton(yes) { dismissNotice(); onYes() }, rowButton())
            addView(dialogButton(no) { dismissNotice() }, rowButton())
        }
        box.addView(row, LinearLayout.LayoutParams(MATCH_PARENT, Scale.i(BUTTON_H)).apply {
            topMargin = Scale.i(3.4f)
        })

        val dim = dim(box)
        addView(dim, LayoutParams(MATCH_PARENT, MATCH_PARENT))
        notice = dim
        onModal?.invoke(true)
    }

    private fun box(text: String): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(Scale.i(4f), Scale.i(4.4f), Scale.i(4f), Scale.i(4.4f))
        background = GradientDrawable().apply {
            setColor(0xB8090C14.toInt())
            setStroke(Scale.i(0.12f).coerceAtLeast(1), 0x8CFFFFFF.toInt())
        }
        addView(
            TextView(context).apply {
                this.text = text
                setTextSize(TypedValue.COMPLEX_UNIT_PX, Scale.head())
                gravity = Gravity.CENTER
                setTextColor(Theme.current.titleInk)
                setLineSpacing(0f, 1.28f)
            },
        )
    }

    private fun dim(content: View): FrameLayout = FrameLayout(context).apply {
        setBackgroundColor(0x9403050A.toInt())
        addView(
            content,
            LayoutParams(MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                marginStart = Scale.i(4.5f)
                marginEnd = Scale.i(4.5f)
                gravity = Gravity.CENTER
            },
        )
    }

    private fun dialogButton(text: String, press: () -> Unit): TextView = TextView(context).apply {
        this.text = text
        setTextSize(TypedValue.COMPLEX_UNIT_PX, Scale.head())
        gravity = Gravity.CENTER
        setTextColor(Theme.current.titleInk)
        background = GradientDrawable().apply {
            setColor(0x1FFFFFFF)
            setStroke(Scale.i(0.12f).coerceAtLeast(1), 0x59FFFFFF)
        }
        setOnClickListener { press() }
    }

    private fun rowButton() = LinearLayout.LayoutParams(0, MATCH_PARENT, 1f).apply {
        marginStart = Scale.i(0.8f)
        marginEnd = Scale.i(0.8f)
    }

    private fun boxButton() = LinearLayout.LayoutParams(MATCH_PARENT, Scale.i(BUTTON_H)).apply {
        topMargin = Scale.i(3.4f)
    }

    private fun dismissNotice() {
        val was = notice != null
        notice?.let { removeView(it) }
        notice = null
        if (was) onModal?.invoke(false)
        handler.removeCallbacksAndMessages(null)
    }

    // ---- install screen --------------------------------------------------------------------

    private fun showInstall(fraction: Float) {
        if (install == null) {
            install = buildInstall()
            addView(install, LayoutParams(MATCH_PARENT, MATCH_PARENT))
        }
        percent?.text = "${(fraction * 100).toInt()}%"
    }

    private fun hideInstall() {
        install?.let { removeView(it) }
        install = null
        percent = null
    }

    private fun buildInstall(): View {
        val palette = Theme.current
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(Scale.i(4.6f), Scale.i(5f), Scale.i(4.6f), Scale.i(6f))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(palette.panelTop, palette.panelBottom),
            )
        }

        column.addView(
            TextView(context).apply {
                text = "Downloading the new software…"
                setTextSize(TypedValue.COMPLEX_UNIT_PX, Scale.head())
                setTextColor(palette.titleInk)
            },
        )

        column.addView(
            ProgressBar(context).apply {
                layoutParams = LinearLayout.LayoutParams(Scale.i(7f), Scale.i(7f)).apply {
                    topMargin = Scale.i(2.6f)
                }
            },
        )

        percent = TextView(context).apply {
            text = "0%"
            setTextSize(TypedValue.COMPLEX_UNIT_PX, Scale.body())
            setTextColor(palette.titleInk)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = Scale.i(1.6f) }
        }
        column.addView(percent)

        column.addView(View(context), LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))

        val warn = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        warn.addView(warnMark(palette.titleInk), LinearLayout.LayoutParams(Scale.i(7.4f), Scale.i(7.4f)))
        warn.addView(
            TextView(context).apply {
                text = "Please keep the media inserted and do not turn off the engine.\n" +
                    "Do not connect or disconnect USB devices."
                setTextSize(TypedValue.COMPLEX_UNIT_PX, Scale.head())
                setTextColor(palette.titleInk)
                setLineSpacing(Scale.px(1.8f), 1f)
                setPadding(Scale.i(3f), 0, 0, 0)
            },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
        )
        column.addView(warn)

        column.addView(
            View(context).apply { setBackgroundColor(palette.rule) },
            LinearLayout.LayoutParams(MATCH_PARENT, 1).apply { topMargin = Scale.i(6f) },
        )

        return column
    }

    /** the OEM's warning: a diamond with an exclamation in it */
    private fun warnMark(tint: Int): View = FrameLayout(context).apply {
        addView(
            View(context).apply {
                setBackgroundColor(tint)
                rotation = 45f
                layoutParams = FrameLayout.LayoutParams(
                    Scale.i(4.6f), Scale.i(4.6f), Gravity.CENTER,
                )
            },
        )
        addView(
            TextView(context).apply {
                text = "!"
                setTextSize(TypedValue.COMPLEX_UNIT_PX, Scale.glyphMd())
                gravity = Gravity.CENTER
                setTextColor(Theme.current.panelBottom)
                layoutParams = FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)
            },
        )
    }

    // ---- theme -----------------------------------------------------------------------------

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        Theme.addListener(themeListener)
        paint()
    }

    override fun onDetachedFromWindow() {
        Theme.removeListener(themeListener)
        handler.removeCallbacksAndMessages(null)
        super.onDetachedFromWindow()
    }

    private val themeListener: () -> Unit = { paint() }

    private fun paint() {
        val palette = Theme.current
        ink.forEach { it.setTextColor(palette.titleInk) }
        muted.forEach { it.setTextColor(0xB3F3F2FF.toInt()) }

        primary.background = GradientDrawable().apply {
            setColor(palette.accentDeep)
            setStroke(Scale.i(0.12f).coerceAtLeast(1), 0x73FFFFFF)
        }
        for (index in 0 until (primary.parent as LinearLayout).childCount) {
            val child = (primary.parent as LinearLayout).getChildAt(index) as? TextView ?: continue
            if (child === primary) continue
            child.background = GradientDrawable().apply {
                setColor(0x1AFFFFFF)
                setStroke(Scale.i(0.12f).coerceAtLeast(1), 0x4DFFFFFF)
            }
        }
    }
}
