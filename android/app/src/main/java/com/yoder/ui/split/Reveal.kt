package com.yoder.ui.split

/**
 * Where a picker's block — its row plus the choices unrolled under it — should sit once it opens.
 * All of it in view when it fits; when it cannot fit, its row goes to the top so the choices get
 * the most room the panel has.
 */
object Reveal {

    fun target(blockTop: Float, blockHeight: Float, viewHeight: Float, scroll: Float): Float = when {
        blockHeight > viewHeight -> blockTop
        scroll > blockTop -> blockTop
        scroll + viewHeight < blockTop + blockHeight -> blockTop + blockHeight - viewHeight
        else -> scroll
    }
}
