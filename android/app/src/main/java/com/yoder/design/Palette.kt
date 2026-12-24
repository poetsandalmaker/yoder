package com.yoder.design

/**
 * Everything a hue touches. Blue is the reference; the other three retint the same structure
 * rather than restyling it, so nothing needs re-measuring between them.
 */
data class Palette(
    val id: String,
    val label: String,
    val titleInk: Int,
    val accent: Int,
    val accentInk: Int,
    val accentLit: Int,
    val accentDeep: Int,
    val panelTop: Int,
    val panelBottom: Int,
    val listBg: Int,
    val listSel: Int,
    val listSelInk: Int,
    val rule: Int,
    val cardMid: Int,
    val cardBottom: Int,
    val cardGlow: Int,
    val dot: Int,
)

val BLUE = Palette(
    id = "blue", label = "Blue",
    titleInk = 0xFFF4F4F6.toInt(),
    accent = 0xFF7E8ECB.toInt(), accentInk = 0xFF0B0D14.toInt(),
    accentLit = 0xFF9AA2D8.toInt(), accentDeep = 0xFF5B6CA8.toInt(),
    panelTop = 0xFF21274E.toInt(), panelBottom = 0xFF0B0D10.toInt(),
    listBg = 0xFF35343F.toInt(), listSel = 0xFF63607A.toInt(), listSelInk = 0xFFD8D3F6.toInt(),
    rule = 0x57A0A8D7.toInt(),
    cardMid = 0xFF141A27.toInt(), cardBottom = 0xFF262B52.toInt(),
    cardGlow = 0x616074D6.toInt(), dot = 0x8C9BAFFF.toInt(),
)

val AMBER = Palette(
    id = "amber", label = "Amber",
    titleInk = 0xFFEFB469.toInt(),
    accent = 0xFFDB8F3A.toInt(), accentInk = 0xFF1A1004.toInt(),
    accentLit = 0xFFEAB072.toInt(), accentDeep = 0xFFA3621F.toInt(),
    panelTop = 0xFF2A2118.toInt(), panelBottom = 0xFF0D0A07.toInt(),
    listBg = 0xFF4A3520.toInt(), listSel = 0xFF96602A.toInt(), listSelInk = 0xFFFBE6C8.toInt(),
    rule = 0x47E0BE96.toInt(),
    cardMid = 0xFF1D150E.toInt(), cardBottom = 0xFF4A2A0E.toInt(),
    cardGlow = 0x57D67D28.toInt(), dot = 0x80FFBE7D.toInt(),
)

val RED = Palette(
    id = "red", label = "Red",
    titleInk = 0xFFC9566B.toInt(),
    accent = 0xFFB8344C.toInt(), accentInk = 0xFF17050A.toInt(),
    accentLit = 0xFFCF6B84.toInt(), accentDeep = 0xFF8C2438.toInt(),
    panelTop = 0xFF2D2730.toInt(), panelBottom = 0xFF0E0C0F.toInt(),
    listBg = 0xFF4F2433.toInt(), listSel = 0xFF9C3450.toInt(), listSelInk = 0xFFF7DFE6.toInt(),
    rule = 0x42E2AABA.toInt(),
    cardMid = 0xFF1D1116.toInt(), cardBottom = 0xFF4A1524.toInt(),
    cardGlow = 0x57BE3250.toInt(), dot = 0x80FF96AF.toInt(),
)

val GREEN = Palette(
    id = "green", label = "Green",
    titleInk = 0xFFA3D6B0.toInt(),
    accent = 0xFF4F9C66.toInt(), accentInk = 0xFF04120A.toInt(),
    accentLit = 0xFF7FC494.toInt(), accentDeep = 0xFF2F6B45.toInt(),
    panelTop = 0xFF1D2721.toInt(), panelBottom = 0xFF090C0A.toInt(),
    listBg = 0xFF2C4234.toInt(), listSel = 0xFF3F7F55.toInt(), listSelInk = 0xFFDFF3E5.toInt(),
    rule = 0x42AADCBA.toInt(),
    cardMid = 0xFF0E1A13.toInt(), cardBottom = 0xFF123520.toInt(),
    cardGlow = 0x523CAF6E.toInt(), dot = 0x8096EBAF.toInt(),
)
