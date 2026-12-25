package com.yoder.ui.setup

import com.yoder.design.Icons
import com.yoder.ui.split.GrantSystem
import com.yoder.ui.split.SplitCategory
import com.yoder.ui.split.SplitPanel
import com.yoder.ui.split.SplitRow.Grant
import com.yoder.ui.split.SplitRow.Nav
import com.yoder.ui.split.SplitRow.Pick
import com.yoder.ui.split.SplitRow.Toggle
import com.yoder.ui.split.SplitSet

/**
 * Setup's contents: the owner's list, row for row, in their order. Built fresh on every call
 * because the rows carry their own state and the view mutates it.
 *
 * A row's furniture is the whole rule: a picker is a dropdown, a toggle is a switch, and a row
 * with neither opens a page. Every page is the panel's width; full width has to be asked for.
 */
object SetupData {

    fun set(): SplitSet {
        val designed = designedPages()
        val categories = categories()
        val opened = categories.flatMap { it.panel.rows }.filterIsInstance<Nav>()
        val blank = opened
            .filter { it.page !in designed }
            .associate { it.page to SplitPanel(it.label, emptyList()) }
        return SplitSet(categories, designed + blank)
    }

    /** the pages that have content. The rest are named by the row that opens them. */
    private fun designedPages(): Map<String, SplitPanel> = mapOf(
        "clock" to SplitPanel(
            "Clock",
            listOf(
                Pick("Time Zone", listOf("Central", "Eastern", "Pacific"), 2),
                Toggle("Daylight Saving Time", true),
                Toggle("Auto Adjust by GPS", true),
                Toggle("24-Hour Time Format", false),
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
        "audiocommon" to SplitPanel(
            "Common",
            listOf(
                Pick("Balance / Fader", listOf("Center", "Driver"), 0),
                Pick("Equalizer", listOf("Flat", "Pop", "Rock"), 0),
                Toggle("Speed Volume Control", true),
                Pick("Source Priority", listOf("Bluetooth", "USB", "FM"), 0),
                Toggle("Surround", false),
            ),
        ),
        "permissions" to SplitPanel(
            "Permissions",
            listOf(
                Grant("Default Home App", GrantSystem.HOME),
                Grant("Location", GrantSystem.LOCATION),
                Grant("Install Apps", GrantSystem.INSTALL),
            ),
        ),
        "software" to SplitPanel("Software Update", emptyList(), view = "software"),
    )

    private fun categories(): List<SplitCategory> = listOf(
        SplitCategory(
            "general",
            "General",
            Icons.gear,
            SplitPanel(
                "General",
                listOf(
                    Nav("Clock", "clock"),
                    Pick("Language", listOf("English", "Español", "Français"), 0),
                    Nav("Customize Home Screen", "customize"),
                    Nav("Projection Settings", "projection"),
                    Toggle("Beep", true),
                    Pick("Theme Setting", listOf("Blue", "Amber", "Red", "Green"), 0, theme = true),
                    Pick("Unit of Temperature", listOf("Celsius", "Fahrenheit"), 0),
                    Pick(
                        "Unit of Measurement",
                        listOf("km (km/L)", "km (L/100km)", "miles (MPG US)", "miles (MPG imperial)"),
                        2,
                    ),
                    Toggle("Auto Change to Screen", true),
                    Pick("Keyboard Layout", listOf("QWERTY", "QWERTZ", "ABC"), 0),
                    Nav("Delete Keyboard History", "keyboardhistory"),
                    Toggle("Memorize Keyboard History", true),
                    Toggle("Animation", true),
                    Nav("Driver Setting", "driver"),
                    Nav("Delete Personal Data", "personaldata"),
                    Nav("Software Update", "software"),
                    Nav("Software Update Setting", "softwareupdatesetting"),
                    Nav("Gracenote Database Update", "gracenote"),
                    Nav("Software Information", "softwareinfo"),
                    Pick("SW Sensitivity Level", listOf("High", "Normal", "Low"), 1),
                    Nav("Permissions", "permissions"),
                ),
            ),
        ),
        SplitCategory(
            "bluetooth",
            "Bluetooth",
            Icons.bluetooth,
            SplitPanel(
                "Bluetooth",
                listOf(
                    Nav("Registered Device", "registereddevice"),
                    Nav("Add New Device", "adddevice"),
                    Nav("Remove Device", "removedevice"),
                ),
            ),
        ),
        SplitCategory(
            "audio",
            "Audio",
            Icons.music,
            SplitPanel(
                "Audio",
                listOf(
                    Nav("Common", "audiocommon"),
                    Nav("Radio", "radio"),
                ),
            ),
        ),
        SplitCategory(
            "phone",
            "Phone",
            Icons.phone,
            SplitPanel(
                "Phone",
                listOf(
                    Nav("Connect Phone", "connectphone"),
                    Nav("Sounds", "sounds"),
                    Nav("Notifications/Display", "notificationsdisplay"),
                    Nav("Contacts/Call History", "contacts"),
                    Nav("Messaging", "messaging"),
                ),
            ),
        ),
        SplitCategory(
            "voice",
            "Voice",
            Icons.speaker,
            SplitPanel(
                "Voice",
                listOf(
                    Pick("Voice Volume", listOf("1", "2", "3", "4", "5"), 2),
                    Toggle("Automatic Navigation Guidance", true),
                    Toggle("Voice Guidance in All Modes", false),
                    Pick("Voice Recognition Prompts", listOf("Long", "Short"), 0),
                    Nav("Train Voice Recognition", "trainvoice"),
                    Nav("Voice Recognition Tutorial", "tutorial"),
                    Pick("Guidance Tone Type", listOf("Tone 1", "Tone 2", "Tone 3"), 0),
                    Toggle("Voice Prompt Interrupt", true),
                    Nav("Default", "voicedefault"),
                ),
            ),
        ),
        SplitCategory(
            "vehicle",
            "Vehicle",
            Icons.car,
            SplitPanel(
                "Vehicle",
                listOf(
                    Nav("Maintenance", "maintenance"),
                    Nav("Vehicle Customization", "vehiclecustom"),
                    Nav("Valet Mode", "valetmode"),
                ),
            ),
        ),
        SplitCategory(
            "navigation",
            "Navigation",
            Icons.pin,
            SplitPanel(
                "Navigation",
                listOf(
                    Nav("Home", "navhome"),
                    Nav("Favorites", "navfavorites"),
                    Nav("Areas to Avoid", "navareas"),
                    Nav("Detailed Navi. Settings", "navsettings"),
                ),
            ),
        ),
        SplitCategory(
            "wifi",
            "Wi-Fi",
            Icons.wifi,
            SplitPanel(
                "Wi-Fi",
                listOf(
                    Toggle("Wi-Fi Hotspot", false),
                    Pick("Password", listOf("On", "Off"), 0),
                    Nav("How to Connect", "howtoconnect"),
                ),
            ),
        ),
        SplitCategory(
            "apps",
            "Apps",
            Icons.apps,
            SplitPanel(
                "Apps",
                listOf(
                    Pick("Data Usage Message", listOf("On", "Off"), 0),
                    Toggle("Auto Detect iPhone App", true),
                    Toggle("Connect USB in enhanced mode.", false),
                ),
            ),
        ),
    )
}
