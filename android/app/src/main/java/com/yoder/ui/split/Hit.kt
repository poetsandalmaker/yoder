package com.yoder.ui.split

/**
 * What a touch landed on. The painter records these while it draws, so a target cannot drift
 * from what it looks like.
 */
internal sealed interface Hit {
    data class Category(val index: Int) : Hit
    data class Page(val dir: Int) : Hit
    data class Row(val index: Int) : Hit
    data class Option(val row: Int, val index: Int) : Hit
    data object ListArea : Hit
    data object Panel : Hit
}
