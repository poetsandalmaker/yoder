package com.yoder.ui.split

import android.view.View

/** Where a page's modal actually lives. The host owns the screen; the page owns the box. */
interface ModalHost {
    /**
     * shades every pixel and centres [content]; returns the shade. [onTap] makes a tap anywhere
     * dismiss it, for a message the driver can wave away.
     */
    fun presentModal(content: View, onTap: (() -> Unit)? = null): View

    fun dismissModal()
}
