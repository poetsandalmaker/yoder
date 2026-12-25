package com.yoder

import android.app.Activity
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import com.yoder.design.Scale
import com.yoder.design.Theme
import com.yoder.ui.HomeView
import com.yoder.ui.TopBarView
import com.yoder.ui.menu.MenuData
import com.yoder.ui.setup.SetupData
import com.yoder.ui.split.SplitView
import com.yoder.ui.menu.TileGridView

/**
 * One activity and a handful of screens swapped in and out of a frame. The bar stays put
 * across all of them; its title is the way between Home and the Menu.
 */
class MainActivity : Activity() {

    private enum class Screen(val title: String) { HOME("Home"), MENU("Menu"), SETUP("Setup") }

    private lateinit var root: FrameLayout
    private lateinit var content: FrameLayout
    private lateinit var topBar: TopBarView
    private lateinit var home: HomeView
    private lateinit var menu: TileGridView
    private lateinit var setup: SplitView
    private var screen = Screen.HOME

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Scale.fromHeight(resources.displayMetrics.heightPixels)
        Theme.load(this)

        val barHeight = Scale.i(14f)

        home = HomeView(this).apply { contentTop = barHeight }
        menu = TileGridView(this).apply {
            contentTop = barHeight
            tiles = MenuData.tiles
            footer = MenuData.display
            onTile = { tile -> open(tile.id) }
        }

        content = FrameLayout(this)
        topBar = TopBarView(this)
        topBar.onTitleClick = { show(if (screen == Screen.HOME) Screen.MENU else Screen.HOME) }

        setup = SplitView(this).apply {
            contentTop = barHeight
            submit(SetupData.set())
            // a page over the split takes the bar's title, the split itself is Setup
            onTitle = { title -> topBar.title = title ?: Screen.SETUP.title }
        }
        // the theme picker lives in Setup, so the other screens follow it
        Theme.addListener { home.invalidate(); menu.invalidate(); topBar.invalidate() }

        root = FrameLayout(this)
        root.setBackgroundColor(Theme.current.panelBottom)
        root.addView(content, matchParent())
        root.addView(topBar, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        setContentView(root)
        show(Screen.HOME)
        hideSystemBars()
    }

    private fun show(next: Screen) {
        val incoming = when (next) {
            Screen.HOME -> home
            Screen.MENU -> menu
            Screen.SETUP -> setup
        }
        if (screen == next && content.childCount > 0 && content.getChildAt(content.childCount - 1) === incoming) {
            return
        }

        val outgoing = if (content.childCount > 0) content.getChildAt(content.childCount - 1) else null
        screen = next
        topBar.title = next.title
        // Setup keeps its pages between visits; entering it always starts at the split
        if (next == Screen.SETUP) setup.dismissPage()
        content.addView(incoming, matchParent())

        val span = content.width.toFloat()
        if (outgoing == null || span <= 0f) {
            outgoing?.let(content::removeView)
            return
        }

        // Home is leftmost, so it always arrives from the left; the Menu and anything deeper
        // arrive from the right. The page underneath never moves.
        incoming.translationX = if (next == Screen.HOME) -span else span
        incoming.animate()
            .translationX(0f)
            .setDuration(SLIDE)
            .setInterpolator(DecelerateInterpolator(1.8f))
            .withEndAction { content.removeView(outgoing) }
            .start()

        // an interrupted slide leaves its page behind; drop anything that is not part of this one
        for (index in content.childCount - 1 downTo 0) {
            val child = content.getChildAt(index)
            if (child !== incoming && child !== outgoing) content.removeView(child)
        }
    }

    /** Each destination arrives with its screen: Apps next, then Audio and the rest. */
    private fun open(id: String) {
        if (id == "setup") show(Screen.SETUP)
    }

    private companion object {
        const val SLIDE = 280L
    }

    private fun matchParent() = FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT,
    )

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        Scale.fromHeight(resources.displayMetrics.heightPixels)
        root.requestLayout()
    }

    /** Immersive and sticky: the launcher owns the whole screen, as the OEM one does. */
    private fun hideSystemBars() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.apply {
                hide(WindowInsets.Type.systemBars())
                systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                )
        }
    }
}
