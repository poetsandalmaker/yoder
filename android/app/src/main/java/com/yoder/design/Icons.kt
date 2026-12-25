package com.yoder.design

import com.yoder.design.Glyph.Part

/** The mockup's icon set, path data copied across as is. */
object Icons {

    val pin = Glyph(
        listOf(
            Part.Ink("M12 21.2c3.6-4 6.4-7 6.4-10.6a6.4 6.4 0 1 0-12.8 0c0 3.6 2.8 6.6 6.4 10.6Z"),
            Part.Circle(12f, 10.4f, 2.3f),
        ),
    )

    val music = Glyph(
        listOf(
            Part.Ink("M9.2 17.4V6.2l9.6-1.9v11.2"),
            Part.Circle(6.6f, 17.6f, 2.6f),
            Part.Circle(16.2f, 15.7f, 2.6f),
        ),
    )

    val phone = Glyph(
        listOf(
            Part.Ink(
                "M6.4 3.6h3.1l1.6 4-2.1 1.5a12.4 12.4 0 0 0 6 6l1.5-2.1 4 1.6v3.1a2.1 2.1 0 0 1-2.3 " +
                    "2.1A17.4 17.4 0 0 1 4.3 5.9a2.1 2.1 0 0 1 2.1-2.3Z",
            ),
        ),
    )

    val apps = Glyph(
        listOf(
            Part.Box(3.2f, 3.2f, 7.4f, 7.4f, 0.8f),
            Part.Box(13.4f, 3.2f, 7.4f, 7.4f, 0.8f),
            Part.Box(3.2f, 13.4f, 7.4f, 7.4f, 0.8f),
            Part.Box(13.4f, 13.4f, 7.4f, 7.4f, 0.8f),
        ),
    )

    val info = Glyph(
        listOf(
            Part.Circle(12f, 12f, 8.6f),
            Part.Ink("M12 11.2v5.4"),
            Part.Circle(12f, 8.1f, 0.95f, filled = true),
        ),
    )

    val gear = Glyph(
        listOf(
            Part.Circle(12f, 12f, 6.3f),
            Part.Circle(12f, 12f, 2.2f),
            Part.Spokes(9, -9.3f, -7.4f),
        ),
    )

    val display = Glyph(
        listOf(
            Part.Box(2.8f, 5f, 18.4f, 11.6f, 1.2f),
            Part.Ink("M9.2 20.2h5.6"),
            Part.Ink("M12 16.6v3.6"),
        ),
    )

    val bluetooth = Glyph(
        listOf(Part.Ink("M7.2 7.6 16.8 16.2 12 21V3l4.8 4.8L7.2 16.4")),
    )

    val speaker = Glyph(
        listOf(
            Part.Ink("M4 9.4h3.1L11.4 6v12L7.1 14.6H4z"),
            Part.Ink("M14.8 9.2a4.2 4.2 0 0 1 0 5.6"),
            Part.Ink("M17.9 6.6a8.2 8.2 0 0 1 0 10.8"),
        ),
    )

    val signal = Glyph(
        listOf(
            Part.Ink("M4.5 19v-4"),
            Part.Ink("M9.5 19v-7"),
            Part.Ink("M14.5 19v-10"),
            Part.Ink("M19.5 19V5"),
        ),
    )

    val wifi = Glyph(
        listOf(
            Part.Ink("M4 9.4a12 12 0 0 1 16 0"),
            Part.Ink("M7 12.8a7.6 7.6 0 0 1 10 0"),
            Part.Ink("M9.8 16.2a3.4 3.4 0 0 1 4.4 0"),
            Part.Circle(12f, 19.4f, 0.7f),
        ),
    )

    val car = Glyph(
        listOf(
            Part.Ink("M4.4 15.4h15.2v2.4H4.4z"),
            Part.Ink("M5.8 15.4 7.6 9.6h8.8l1.8 5.8"),
            Part.Circle(7.6f, 17.8f, 1.4f),
            Part.Circle(16.4f, 17.8f, 1.4f),
        ),
    )

    /** points down; rotate 180 to point up, -90 to point right */
    val chevron = Glyph(
        listOf(Part.Ink("M6.5 9.5 12 15.2l5.5-5.7")),
    )

    val back = Glyph(
        listOf(
            Part.Ink("M9 8h6.9a4.1 4.1 0 0 1 0 8.2h-4.6"),
            Part.Ink("M9.6 3.9 4.4 8l5.2 4.1z"),
        ),
    )
}
