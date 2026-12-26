package com.yoder

import com.yoder.ui.audio.AudioData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Audio is the split view filled with data, so the page's shape is checkable without a device:
 * one category, Source, and nothing in its panel yet.
 */
class AudioDataTest {

    private val set = AudioData.set()

    @Test
    fun `the rail is Source, alone`() {
        assertEquals(listOf("Source"), set.categories.map { it.label })
        assertEquals(listOf("source"), set.categories.map { it.id })
    }

    @Test
    fun `the panel is empty and opens nothing`() {
        assertTrue("Source has no rows yet", set.categories.single().panel.rows.isEmpty())
        assertEquals("Source opens no pages", emptyMap<String, Any>(), set.pages)
    }

    @Test
    fun `the rail's words are its panel's words`() {
        val category = set.categories.single()
        assertEquals(category.label, category.panel.title)
    }
}
