package com.yoder.ui.setup

import com.yoder.design.Icons
import com.yoder.design.Theme
import com.yoder.ui.split.GrantSystem
import com.yoder.ui.split.SplitCategory
import com.yoder.ui.split.SplitPanel
import com.yoder.ui.split.SplitRow
import com.yoder.ui.split.SplitRow.Grant
import com.yoder.ui.split.SplitRow.Nav
import com.yoder.ui.split.SplitRow.Pick
import com.yoder.ui.split.SplitRow.Toggle
import com.yoder.ui.split.SplitSet

/**
 * Setup's contents, taken row for row from the mockup. Built fresh on every call because the
 * rows carry their own state (a picker's choice, a switch's position) and the view mutates it.
 */
object SetupData {

    fun set(): SplitSet {
        val pages = pages()
        return SplitSet(categories(pages), pages)
    }

    private fun pages(): Map<String, SplitPanel> = mapOf(
        "clock" to SplitPanel(
            "Clock",
            listOf(
                Pick("Time Zone", listOf("Central", "Eastern", "Pacific"), 2),
                Toggle("Daylight Saving Time", true),
                Toggle("Auto Adjust by GPS", true),
                Toggle("24-Hour Time Format", false),
            ),
        ),
        "software" to SplitPanel("Software Update", emptyList(), view = "software"),
        "permissions" to SplitPanel(
            "Permissions",
            listOf(
                Grant("Default Home App", GrantSystem.HOME),
                Grant("Location", GrantSystem.LOCATION),
                Grant("Install Apps", GrantSystem.INSTALL),
            ),
        ),
        "customize" to SplitPanel(
            "Customize Home Screen",
            listOf(
                Pick(
                    "Widget Layout",
                    listOf("Clock · Eco", "Clock · Scout · Eco", "Navi half", "Phone · Audio"),
                    0,
                ),
                Toggle("Show Eco Score", true),
                Toggle("Show Audio Info", true),
            ),
        ),
        "pair" to SplitPanel(
            "Pair New Device",
            listOf(
                Pick("Available Device", listOf("iPhone 15", "Pixel 8", "Galaxy S24"), 0),
                Toggle("Auto Connect", true),
            ),
        ),
        "paired" to SplitPanel(
            "Paired Devices",
            listOf(
                Pick("Device", listOf("iPhone 15"), 0),
                Toggle("Phone Book Sync", true),
                Toggle("Message Access", false),
            ),
        ),
        "contacts" to SplitPanel(
            "Contact Sync",
            listOf(
                Toggle("Auto Sync", true),
                Pick("Sync Frequency", listOf("Daily", "Weekly", "Manual"), 0),
                Toggle("Show Photos", false),
            ),
        ),
        "tutorial" to SplitPanel(
            "Tutorial",
            listOf(
                Pick("Topic", listOf("Basic Operations", "Navigation", "Bluetooth"), 0),
                Toggle("Show Hints", true),
            ),
        ),
        "mapupdate" to SplitPanel(
            "Map Update",
            listOf(
                SplitRow.Header("Installed: 2026.1"),
                Pick("Update Source", listOf("Wi-Fi", "USB"), 0),
                Toggle("Auto Update", true),
            ),
        ),
        "calibrate" to SplitPanel(
            "Calibrate Position",
            listOf(
                SplitRow.Header("Satellites: 12"),
                Toggle("Auto Calibrate", true),
                Toggle("Show Compass", false),
            ),
        ),
        "dataplan" to SplitPanel(
            "Data Plan",
            listOf(
                SplitRow.Header("Plan: Connected Services"),
                Toggle("Roaming", false),
                Toggle("Send Diagnostics", false),
            ),
        ),
    )

    private fun categories(pages: Map<String, SplitPanel>): List<SplitCategory> {
        val theme = Pick(
            "Theme Setting",
            Theme.all.map { it.label },
            Theme.all.indexOfFirst { it.id == Theme.current.id }.coerceAtLeast(0),
            theme = true,
        )
        return listOf(
            SplitCategory(
                "general", "General", Icons.gear,
                SplitPanel(
                    "General",
                    listOf(
                        Nav("Clock", "clock"),
                        Pick("Language", listOf("English", "Español", "Français"), 0),
                        Nav("Customize Home Screen", "customize"),
                        theme,
                        Nav("Permissions", "permissions"),
                        Toggle("Beep", true),
                        Pick("Units of Measurement", listOf("mi", "km"), 0),
                        Pick("Date Format", listOf("MM/DD/YYYY", "DD/MM/YYYY"), 0),
                        Pick("Start Screen", listOf("Home", "Last Used"), 0),
                        Toggle("Auto Hide Bar", false),
                        Toggle("Confirm on Exit", true),
                        Nav("Software Update", "software"),
                    ),
                ),
            ),
            SplitCategory(
                "bluetooth", "Bluetooth", Icons.bluetooth,
                SplitPanel(
                    "Bluetooth",
                    listOf(
                        Toggle("Bluetooth", true),
                        Nav("Pair New Device", "pair"),
                        Nav("Paired Devices", "paired"),
                        Toggle("Auto Connect", true),
                        Pick("Device Name", listOf("Sienna", "Highlander"), 0),
                        Toggle("Show Notifications", false),
                    ),
                ),
            ),
            SplitCategory(
                "audio", "Audio", Icons.music,
                SplitPanel(
                    "Audio",
                    listOf(
                        Pick("Balance / Fader", listOf("Center", "Driver"), 0),
                        Pick("Equalizer", listOf("Flat", "Pop", "Rock"), 0),
                        Toggle("Speed Volume Control", true),
                        Pick("Source Priority", listOf("Bluetooth", "USB", "FM"), 0),
                        Toggle("Surround", false),
                    ),
                ),
            ),
            SplitCategory(
                "phone", "Phone", Icons.phone,
                SplitPanel(
                    "Phone",
                    listOf(
                        Toggle("Auto Answer", false),
                        Toggle("Auto Transfer", true),
                        Nav("Contact Sync", "contacts"),
                        Pick("Ringtone Volume", listOf("3", "4", "5"), 1),
                        Toggle("Message Notifications", true),
                    ),
                ),
            ),
            SplitCategory(
                "voice", "Voice", Icons.speaker,
                SplitPanel(
                    "Voice",
                    listOf(
                        Pick("Wake Word", listOf("Hey Toyota"), 0),
                        Pick("Voice Volume", listOf("3", "4", "5"), 0),
                        Toggle("Spoken Hints", true),
                        Nav("Tutorial", "tutorial"),
                    ),
                ),
            ),
            SplitCategory(
                "display", "Display", Icons.display,
                SplitPanel(
                    "Display",
                    listOf(
                        Pick("Brightness", listOf("Auto", "Day", "Night"), 0),
                        Toggle("Auto Dimmer", true),
                        Toggle("Camera Delay", false),
                        Pick("Screen Off", listOf("Never", "30 s", "1 min"), 0),
                    ),
                ),
            ),
            SplitCategory(
                "navigation", "Navigation", Icons.pin,
                SplitPanel(
                    "Navigation",
                    listOf(
                        Toggle("Show Traffic", true),
                        Pick("Map Detail", listOf("Normal", "High"), 0),
                        Nav("Map Update", "mapupdate"),
                        Nav("Calibrate Position", "calibrate"),
                    ),
                ),
            ),
            SplitCategory(
                "data", "Data", Icons.signal,
                SplitPanel(
                    "Data",
                    listOf(
                        Toggle("DCM", true),
                        Nav("Data Plan", "dataplan"),
                        Pick("Connection", listOf("4G", "3G", "Off"), 0),
                        Toggle("Send Diagnostics", false),
                    ),
                ),
            ),
        )
    }
}
