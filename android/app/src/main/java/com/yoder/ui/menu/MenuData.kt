package com.yoder.ui.menu

import com.yoder.design.Icons

/** The menu's six entries, and the display pill beneath them. */
object MenuData {

    val tiles = listOf(
        TileGridView.Tile("destination", "Destination", Icons.pin),
        TileGridView.Tile("audio", "Audio", Icons.music),
        TileGridView.Tile("phone", "Phone", Icons.phone),
        TileGridView.Tile("apps", "Apps", Icons.apps),
        TileGridView.Tile("info", "Info", Icons.info),
        TileGridView.Tile("setup", "Setup", Icons.gear),
    )

    val display = TileGridView.Tile("display", "Display", Icons.display)
}
