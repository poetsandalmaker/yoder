package com.yoder

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.content.res.Configuration
import android.os.Build
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.provider.Settings
import android.view.WindowInsetsController
import android.view.animation.DecelerateInterpolator
import android.widget.Button
import android.os.Handler
import android.os.Looper
import android.widget.FrameLayout
import android.widget.LinearLayout
import com.yoder.ui.update.UpdateView
import com.yoder.update.ApkDownloader
import com.yoder.update.GitHubSource
import com.yoder.update.Installer
import com.yoder.update.Release
import com.yoder.update.UpdateController
import com.yoder.update.UpdateState
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import android.widget.ScrollView
import android.widget.TextView
import com.yoder.design.Scale
import com.yoder.design.Theme
import com.yoder.ui.HomeView
import com.yoder.ui.TopBarView
import com.yoder.ui.audio.AudioData
import com.yoder.ui.menu.MenuData
import com.yoder.ui.setup.SetupData
import com.yoder.ui.split.GrantSystem
import com.yoder.ui.split.SplitSet
import com.yoder.ui.split.SplitView
import com.yoder.ui.menu.TileGridView

/**
 * One activity and a handful of screens swapped in and out of a frame. The bar stays put
 * across all of them; its title is the way between Home and the Menu.
 */
class MainActivity : Activity() {

    private enum class Screen(val title: String) {
        HOME("Home"),
        MENU("Menu"),
        AUDIO("Audio"),
        SETUP("Setup"),
    }

    private lateinit var root: FrameLayout
    private lateinit var content: FrameLayout
    private lateinit var topBar: TopBarView
    private lateinit var home: HomeView
    private lateinit var menu: TileGridView
    private lateinit var audio: SplitView
    private lateinit var setup: SplitView
    private lateinit var update: UpdateView
    private lateinit var updater: UpdateController
    private val worker: ExecutorService = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    /** what the system last said about each permission; re-read whenever we come back to front */
    private val grants = HashMap<GrantSystem, Boolean>()
    private var askedLocation = false
    private var screen = Screen.HOME

    /** the title of the page over the split, or null while the split itself is showing */
    private var subTitle: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // A crash that killed the last run is worth more on screen than in logcat, and there is
        // no adb on the unit. Same for a crash that happens on this run: catch it, show it.
        Yoder.pending(this)?.let { return showCrash(it) }
        try {
            build()
        } catch (error: Throwable) {
            Yoder.record(this, error)
            showCrash(Yoder.pending(this) ?: error.toString())
        }
    }

    private fun build() {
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
        topBar.onTitleClick = { pressTitle() }

        readGrants()
        setup = newSplit(SetupData.set(), Screen.SETUP.title, barHeight).apply {
            grantState = { system -> grants[system] == true }
            onGrant = { system -> handOff(system) }
        }
        // Audio is the same view again: the two pages differ in their data, not in their code
        audio = newSplit(AudioData.set(), Screen.AUDIO.title, barHeight)
        buildUpdater()
        setup.customView = { id -> if (id == "software") update else null }
        update.host = setup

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

    /**
     * The split view, filled with one page's data. Setup, Audio and whatever follows share it, so
     * a difference between them is a difference in the [SplitSet], never in this activity.
     */
    private fun newSplit(data: SplitSet, title: String, barHeight: Int): SplitView =
        SplitView(this).apply {
            contentTop = barHeight
            submit(data)
            // a page over the split takes the bar's title, the split itself is the screen's
            onTitle = { page ->
                subTitle = page
                topBar.title = page ?: title
            }
        }

    private fun show(next: Screen) {
        val incoming = when (next) {
            Screen.HOME -> home
            Screen.MENU -> menu
            Screen.AUDIO -> audio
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

    /**
     * The updater: GitHub for the release, the network thread for the work, and the system
     * installer for the last step. Nothing here draws anything — [UpdateView] does, from the
     * states this pushes at it.
     */
    private fun buildUpdater() {
        val info = runCatching { packageManager.getPackageInfo(packageName, 0) }.getOrNull()
        val installedCode = info?.longVersionCode?.toInt() ?: 0
        val installedName = info?.versionName ?: "unknown"

        update = UpdateView(this).apply {
            installedLabel = installedName
            onPrimary = {
                when (val state = updater.state) {
                    is UpdateState.Found -> confirmDownload(state.release)
                    is UpdateState.Ready -> handToInstaller(state.apk)
                    else -> updater.check()
                }
            }
        }

        updater = UpdateController(
            source = GitHubSource(),
            downloader = ApkDownloader(),
            dir = File(filesDir, "updates"),
            installedCode = installedCode,
            work = { task -> worker.execute(task) },
            post = { task -> main.post(task) },
        )
        updater.listener = { state ->
            update.render(state)
            if (state is UpdateState.Ready) handToInstaller(state.apk)
        }
    }

    private fun confirmDownload(release: Release) {
        update.confirm(
            lines = listOf(
                "The new software is ${release.sizeLabel()}.",
                "Would you like to start the software update?",
            ),
            yes = "Yes",
            no = "No",
        ) { updater.download(release) }
    }

    /** the installer is a system screen: we hand it the APK and step back */
    private fun handToInstaller(apk: File) {
        if (!Installer.canInstall(this)) {
            update.alert("Allow Yoder to install apps, then press Install again.") {
                runCatching { startActivity(Installer.settings(this)) }
            }
            return
        }
        runCatching { startActivity(Installer.install(this, apk)) }
            .onFailure { update.alert("Could not open the installer.") }
    }

    /**
     * The Home key, wherever it comes from: Home toggles to the Menu, and everything else goes
     * Home. The asymmetry is the OEM's — on Home, Home is the way into the Menu.
     */
    private fun pressHome() {
        show(if (screen == Screen.HOME) Screen.MENU else Screen.HOME)
    }

    /**
     * The title is the way back up, not a second Home key: a page over the split closes to the
     * split, the split goes to the Menu, and the Menu goes Home. Home's own title opens the Menu,
     * so the two ends of the bar do the same thing from Home.
     */
    private fun pressTitle() {
        when {
            screen == Screen.HOME -> show(Screen.MENU)
            screen == Screen.SETUP && subTitle != null -> setup.dismissPage()
            screen == Screen.SETUP || screen == Screen.AUDIO -> show(Screen.MENU)
            else -> show(Screen.HOME)
        }
    }

    /** the unit's Home button arrives as a HOME intent on this singleTask activity */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) pressHome()
    }

    private fun showCrash(trace: String) {
        val version = runCatching {
            packageManager.getPackageInfo(packageName, 0).versionName
        }.getOrNull().orEmpty()

        val body = TextView(this).apply {
            text = "yoder $version\n\n$trace"
            typeface = Typeface.MONOSPACE
            setTextColor(Color.WHITE)
            textSize = 11f
            setPadding(32, 32, 32, 48)
        }
        val dismiss = Button(this).apply {
            text = "Dismiss"
            setOnClickListener {
                Yoder.clear(this@MainActivity)
                recreate()
            }
        }
        setContentView(
            ScrollView(this).apply {
                setBackgroundColor(0xFF101218.toInt())
                addView(
                    LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        addView(dismiss)
                        addView(body)
                    },
                )
            },
        )
    }

    // ---- permissions ---------------------------------------------------------------------

    private fun readGrants() {
        // every one of these asks the system a question it is allowed to refuse
        grants[GrantSystem.HOME] = runCatching { holdsHome() }.getOrDefault(false)
        grants[GrantSystem.LOCATION] = runCatching {
            checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        grants[GrantSystem.INSTALL] = runCatching {
            packageManager.canRequestPackageInstalls()
        }.getOrDefault(false)
    }

    private fun holdsHome(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) return Roles.holdsHome(this)
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)
        return resolved?.activityInfo?.packageName == packageName
    }

    /**
     * None of these can be granted from inside the launcher, so each row hands off to the screen
     * that owns it: the home-app picker, the runtime dialog (and app settings once it has been
     * asked), and the install-unknown-apps page.
     */
    private fun handOff(system: GrantSystem) {
        val intent = when (system) {
            GrantSystem.HOME -> Intent(Settings.ACTION_HOME_SETTINGS)
            GrantSystem.INSTALL ->
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName"))
            GrantSystem.LOCATION -> {
                if (!askedLocation && grants[GrantSystem.LOCATION] != true) {
                    askedLocation = true
                    requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), LOCATION_REQUEST)
                    return
                }
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
            }
        }
        runCatching { startActivity(intent) }
            .onFailure { runCatching { startActivity(Intent(Settings.ACTION_SETTINGS)) } }
    }

    override fun onResume() {
        super.onResume()
        readGrants()
        setup.refreshGrants()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        readGrants()
        setup.refreshGrants()
    }

    /** Each destination arrives with its screen: Apps next, then the rest. */
    private fun open(id: String) {
        when (id) {
            "setup" -> show(Screen.SETUP)
            "audio" -> show(Screen.AUDIO)
        }
    }

    private companion object {
        const val SLIDE = 280L
        const val LOCATION_REQUEST = 41
    }

    private fun matchParent() = FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT,
    )

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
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
