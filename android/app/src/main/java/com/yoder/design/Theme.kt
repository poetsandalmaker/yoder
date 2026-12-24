package com.yoder.design

import android.content.Context

/** The selected palette, persisted, with a listener so views can repaint on change. */
object Theme {
    val all = listOf(BLUE, AMBER, RED, GREEN)

    var current: Palette = BLUE
        private set

    private const val PREFS = "yoder"
    private const val KEY = "theme"

    private val listeners = mutableListOf<() -> Unit>()

    fun load(context: Context) {
        val id = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, BLUE.id)
        current = all.firstOrNull { it.id == id } ?: BLUE
    }

    fun select(context: Context, palette: Palette) {
        if (palette.id == current.id) return
        current = palette
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, palette.id).apply()
        listeners.toList().forEach { it() }
    }

    fun addListener(listener: () -> Unit) {
        listeners += listener
    }

    fun removeListener(listener: () -> Unit) {
        listeners -= listener
    }
}
