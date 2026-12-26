package com.yoder.ui.audio

import com.yoder.design.Icons
import com.yoder.ui.split.SplitCategory
import com.yoder.ui.split.SplitPanel
import com.yoder.ui.split.SplitSet

/**
 * Audio's contents. It is Setup's split view filled differently: one category, Source, and a
 * panel with no rows yet. The rail is the part the owner asked for first; the rows follow the
 * mockup when they are designed, and nothing about this page belongs in the view.
 */
object AudioData {

    fun set(): SplitSet = SplitSet(
        categories = listOf(
            SplitCategory("source", "Source", Icons.music, SplitPanel("Source", emptyList())),
        ),
        pages = emptyMap(),
    )
}
