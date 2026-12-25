package com.yoder

import com.yoder.ui.setup.SetupData
import com.yoder.ui.split.SplitRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The list is data, so its shape is checkable without a device: every row that opens a page
 * lands on one, and a page that nothing designed is named by the row that opens it.
 */
class SetupDataTest {

    private val set = SetupData.set()

    @Test
    fun `every nav row opens a page`() {
        val navs = set.categories.flatMap { it.panel.rows }.filterIsInstance<SplitRow.Nav>()
        assertTrue("the list has nav rows", navs.size > 20)
        navs.forEach { nav ->
            assertTrue("${nav.label} opens ${nav.page}", set.pages.containsKey(nav.page))
        }
    }

    @Test
    fun `a page nothing designed carries its row's words`() {
        val navs = set.categories.flatMap { it.panel.rows }.filterIsInstance<SplitRow.Nav>()
        navs.forEach { nav ->
            val page = set.pages.getValue(nav.page)
            if (page.rows.isEmpty() && page.view == null) {
                assertEquals("${nav.page} is titled by its row", nav.label, page.title)
            }
        }
    }

    @Test
    fun `pages are the panel's width unless asked otherwise`() {
        set.pages.forEach { (id, page) -> assertFalse("$id asks for full width", page.full) }
    }

    @Test
    fun `the categories are the owner's nine, in their order`() {
        assertEquals(
            listOf(
                "General", "Bluetooth", "Audio", "Phone", "Voice",
                "Vehicle", "Navigation", "Wi-Fi", "Apps",
            ),
            set.categories.map { it.label },
        )
    }

    @Test
    fun `permissions is the last row of General`() {
        val general = set.categories.first { it.id == "general" }.panel.rows
        assertEquals("Permissions", general.last().label)
    }
}
