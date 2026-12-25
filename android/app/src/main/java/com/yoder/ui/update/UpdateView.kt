package com.yoder.ui.update

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import com.yoder.design.Scale
import com.yoder.design.Theme
import com.yoder.update.UpdateState

/**
 * The update page, as a real view rather than rows: the split view draws rows on a canvas, and a
 * page with buttons, a notice and a progress bar has no business being painted by hand.
 *
 * It shows the state it is handed and reports presses. It never checks, downloads or installs —
 * the controller does that, and the activity decides what a press means.
 */
class UpdateView(context: Context) : FrameLayout(context) {

    /** the version this build carries, shown as the Current column */
    var installedLabel: String = ""

    /** the main button: what it does depends on the state the host is holding */
    var onPrimary: (() -> Unit)? = null

    private val handler = Handler(Looper.getMainLooper())
    private val ink = ArrayList<TextView>()
    private val muted = ArrayList<TextView>()

    private lateinit var currentValue: TextView
    private lateinit var newValue: TextView
    private lateinit var primary: TextView
    private var notice: View? = null
    private var install: View? = null
    private var percent: TextView? = null

    init {
        build()
    }

    // ---- construction ----------------------------------------------------------------------

    private fun build() {
        val body = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(Scale.i(4.6f), Scale.i(3.2f), Scale.i(4.6f), Scale.i(3f))
        }

        body.addView(identity("Device", Build.MODEL))
        body.addView(identity("Android", Build.VERSION.RELEASE))

        body.addView(header())

        currentValue = value(24f, Theme.current.titleInk)
        newValue = value(18f, Theme.current.titleInk)

        body.addView(
            row { line ->
                line.addView(label("Software"), weight(1f))
                line.addView(currentValue)
                line.addView(newValue)
            },
        )

        body.addView(View(context), LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))

        val footer = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, Scale.i(3f), 0, 0)
        }
        footer.addView(button("Model Info") {})
        footer.addView(button("History") {})
        primary = button("Check for Update") { onPrimary?.invoke() }
        footer.addView(primary)
        body.addView(footer)

        addView(body, LayoutParams(MATCH_PARENT, MATCH_PARENT))
        paint()
    }

    private fun identity(name: String, value: String): View = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = Scale.i(9f)
        addView(
            TextView(context).apply {
                text = name
                textSize = Scale.head()
                ink += this
                layoutParams = LinearLayout.LayoutParams(Scale.i(36f), LinearLayout.LayoutParams.WRAP_CONTENT)
            },
        )
        addView(
            TextView(context).apply {
                text = value
                textSize = Scale.head()
                ink += this
            },
        )
    }

    private fun header(): View = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, Scale.i(4.2f), 0, 0)
        addView(View(context), weight(1f))
        addView(column("Current", 24f))
        addView(column("New", 18f))
    }

    private fun column(text: String, width: Float): View = TextView(context).apply {
        this.text = text
        textSize = Scale.body()
        gravity = Gravity.END
        muted += this
        layoutParams = LinearLayout.LayoutParams(Scale.i(width), LinearLayout.LayoutParams.WRAP_CONTENT)
    }

    private fun row(fill: (LinearLayout) -> Unit): View {
        val rule = View(context)
        val line = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = Scale.i(10.8f)
            fill(this)
        }
        val stack = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            rule.layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, 1)
            rule.setBackgroundColor(Theme.current.rule)
            addView(rule)
            addView(line)
        }
        return stack
    }

    private fun label(text: String): TextView = TextView(context).apply {
        this.text = text
        textSize = Scale.head()
        ink += this
    }

    private fun value(width: Float, tint: Int): TextView = TextView(context).apply {
        text = "–"
        textSize = Scale.head()
        gravity = Gravity.END
        ink += this
        layoutParams = LinearLayout.LayoutParams(Scale.i(width), LinearLayout.LayoutParams.WRAP_CONTENT)
    }

    private fun button(text: String, press: () -> Unit): TextView = TextView(context).apply {
        this.text = text
        textSize = Scale.head()
        gravity = Gravity.CENTER
        setOnClickListener { press() }
        ink += this
        layoutParams = LinearLayout.LayoutParams(0, Scale.i(9.6f), 1f).apply {
            marginStart = Scale.i(1.6f)
            marginEnd = 0
        }
    }

    private fun weight(weight: Float) = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight)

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

    // ---- notice and confirm ----------------------------------------------------------------

    private fun notice(text: String, fade: Boolean) {
        dismissNotice()
        val box = box(text)
        if (!fade) box.addView(dialogButton("OK") { dismissNotice() })
        val dim = dim(box)
        addView(dim, LayoutParams(MATCH_PARENT, MATCH_PARENT))
        notice = dim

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
        box.addView(dialogButton("OK") { dismissNotice(); onOk?.invoke() })
        val dim = dim(box)
        addView(dim, LayoutParams(MATCH_PARENT, MATCH_PARENT))
        notice = dim
    }

    /** the size and the question, with the two choices the OEM gives */
    fun confirm(lines: List<String>, yes: String, no: String, onYes: () -> Unit) {
        dismissNotice()
        val box = box(lines.joinToString("\n"))
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, Scale.i(3.4f), 0, 0)
        }
        row.addView(dialogButton(yes) { dismissNotice(); onYes() })
        row.addView(dialogButton(no) { dismissNotice() })
        box.addView(row)

        val dim = dim(box)
        addView(dim, LayoutParams(MATCH_PARENT, MATCH_PARENT))
        notice = dim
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
                textSize = Scale.head()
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
        textSize = Scale.head()
        gravity = Gravity.CENTER
        setTextColor(Theme.current.titleInk)
        background = GradientDrawable().apply {
            setColor(0x1FFFFFFF)
            setStroke(Scale.i(0.12f).coerceAtLeast(1), 0x59FFFFFF)
        }
        setOnClickListener { press() }
        layoutParams = LinearLayout.LayoutParams(0, Scale.i(9.6f), 1f).apply {
            marginStart = Scale.i(0.8f)
            marginEnd = Scale.i(0.8f)
        }
    }

    private fun dismissNotice() {
        notice?.let { removeView(it) }
        notice = null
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
                textSize = Scale.head()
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
            textSize = Scale.body()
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
                textSize = Scale.head()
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
                textSize = Scale.glyphMd()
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
