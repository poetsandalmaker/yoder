package com.yoder.ui.split

import android.view.View

/** Where a page's modal actually lives. The host owns the screen; the page owns the box. */
interface ModalHost {
    /** shades every pixel and centres [content]; returns the shade, for fading */
    fun presentModal(content: View): View

    fun dismissModal()
}
