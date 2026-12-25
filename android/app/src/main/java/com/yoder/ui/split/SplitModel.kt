package com.yoder.ui.split

import com.yoder.design.Glyph

/**
 * The split view's data. Setup and Audio differ only in what they put in here, so nothing
 * about either page is written into the view.
 */
sealed interface SplitRow {
    val label: String

    /** a bold label with nothing to press */
    data class Header(override val label: String) : SplitRow

    /** opens a page of its own over the split */
    data class Nav(override val label: String, val page: String) : SplitRow

    /** unrolls its choices in place; [theme] picks the launcher's palette instead */
    data class Pick(
        override val label: String,
        val values: List<String>,
        var value: Int,
        val theme: Boolean = false,
    ) : SplitRow

    data class Toggle(override val label: String, var on: Boolean) : SplitRow

    /**
     * A permission. The switch shows what the system says, not what we store, and pressing it
     * hands off to whichever system screen owns the grant — nothing here can grant it itself.
     */
    data class Grant(override val label: String, val system: GrantSystem) : SplitRow
}

enum class GrantSystem { HOME, LOCATION, INSTALL }

/**
 * A page is rows, or — when [view] is set — a real view the host builds for it. Rows and a view
 * are alternatives: the update page is not rows, and forcing it into them would mean drawing
 * buttons on a canvas.
 */
data class SplitPanel(
    val title: String,
    val rows: List<SplitRow>,
    val view: String? = null,
    /** the panel's width unless set, so the rail stays and keeps working behind the page */
    val full: Boolean = false,
)

data class SplitCategory(
    val id: String,
    val label: String,
    val glyph: Glyph,
    val panel: SplitPanel,
)

/** the categories, and the pages the nav rows open, keyed by page id */
data class SplitSet(
    val categories: List<SplitCategory>,
    val pages: Map<String, SplitPanel>,
)
