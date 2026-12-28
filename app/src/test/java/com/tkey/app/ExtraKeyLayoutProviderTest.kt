package com.tkey.app.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtraKeyLayoutProviderTest {

    @Test
    fun termuxStandardHasTwoRowsOfSevenKeys() {
        val rows = ExtraKeyLayoutProvider.rowsFor(ExtraKeyPreset.TERMUX_STANDARD)
        assertEquals(2, rows.size)
        assertEquals(7, rows[0].size)
        assertEquals(7, rows[1].size)
        assertEquals("ESC", rows[0][0].label)
        assertEquals("TAB", rows[1][0].label)
        assertEquals("CTRL", rows[1][1].label)
        assertEquals("ALT", rows[1][2].label)
    }

    @Test
    fun compactOneRowHasSingleRow() {
        val rows = ExtraKeyLayoutProvider.rowsFor(ExtraKeyPreset.COMPACT_ONE_ROW)
        assertEquals(1, rows.size)
        assertTrue(rows[0].any { it.label == "ESC" })
        assertTrue(rows[0].any { it.label == "CTRL" })
    }

    @Test
    fun allPresetsProduceNonEmptyRows() {
        ExtraKeyPreset.entries.forEach { preset ->
            val rows = ExtraKeyLayoutProvider.rowsFor(preset)
            assertTrue(rows.isNotEmpty())
            assertTrue(rows.all { it.isNotEmpty() })
        }
    }
}
