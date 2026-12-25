package com.yoder

import com.yoder.ui.split.Reveal
import org.junit.Assert.assertEquals
import org.junit.Test

class RevealTest {

    private val view = 600f

    @Test
    fun alreadyVisibleDoesNotMove() {
        assertEquals(0f, Reveal.target(100f, 300f, view, 0f), 0.01f)
    }

    @Test
    fun choicesBelowTheFoldPullUpJustEnough() {
        // block 700..1000, view 0..600: 400 short
        assertEquals(400f, Reveal.target(700f, 300f, view, 0f), 0.01f)
    }

    @Test
    fun rowAboveTheFoldGoesBackToTheTop() {
        assertEquals(300f, Reveal.target(300f, 300f, view, 500f), 0.01f)
    }

    @Test
    fun blockTallerThanTheViewPutsItsRowAtTheTop() {
        assertEquals(500f, Reveal.target(500f, 800f, view, 900f), 0.01f)
    }

    @Test
    fun blockEndingExactlyAtTheFoldStaysPut() {
        assertEquals(200f, Reveal.target(200f, 400f, view, 200f), 0.01f)
    }

    @Test
    fun aBlockBelowTheFoldMovesByExactlyItsOverflow() {
        // block 500..800 against a view 0..600
        assertEquals(200f, Reveal.target(500f, 300f, view, 0f), 0.01f)
    }
}
