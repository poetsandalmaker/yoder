package com.yoder

import android.app.Activity
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.FrameLayout
import com.yoder.design.Scale
import com.yoder.design.Theme
import com.yoder.ui.HomeView
import com.yoder.ui.TopBarView
import com.yoder.ui.menu.MenuData
import com.yoder.ui.menu.TileGridView

/**
 * One activity and a handful of screens swapped in and out of a frame. The bar stays put
 * across all of them; its title is the way between Home and the Menu.
 */
class MainActivity : Activity() {

    private enum class Screen(val title: String) { HOME("Home"), MENU("Menu") }

    private lateinit var root: FrameLayout
    private lateinit var content: FrameLayout
    private lateinit var topBar: TopBarView
    private lateinit var home: HomeView
    private lateinit var menu: TileGridView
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

        root = FrameLayout(this)
        root.setBackgroundColor(Theme.current.panelBottom)
        root.addView(content, matchParent())
        root.addView(topBar, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        setContentView(root)
        show(Screen.HOME)
        hideSystemBars()
    }

    private fun show(next: Screen) {
        screen = next
        content.removeAllViews()
        content.addView(
            when (next) {
                Screen.HOME -> home
                Screen.MENU -> menu
            },
            matchParent(),
        )
        topBar.title = next.title
    }

    /** Each destination arrives with its screen: Setup next, then Apps, Audio and the rest. */
    @Suppress("UNUSED_PARAMETER")
    private fun open(id: String) {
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
