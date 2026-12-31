package com.tkey.app.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtraKeyLayoutProviderTest {

    @Test
    fun termuxStandardHasTwoAlignedSlidableRowsWithExtraKeys() {
        val rows = ExtraKeyLayoutProvider.rowsFor(ExtraKeyPreset.TERMUX_STANDARD)
        assertEquals(2, rows.size)
        assertEquals(rows[0].size, rows[1].size)
        assertTrue(rows[0].size > 7)
        assertEquals("ESC", rows[0][0].label)
        assertEquals("TAB", rows[1][0].label)
        assertEquals("CTRL", rows[1][1].label)
        assertEquals("ALT", rows[1][2].label)

        val allLabels = rows.flatten().map { it.label }.toSet()
        assertEquals("^C", rows[0][6].label)
        assertEquals("|", rows[1][6].label)
        assertTrue("{" in allLabels)
        assertTrue("^R" in allLabels)
        assertTrue("DEL" in allLabels)
        assertTrue("\"" in allLabels)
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
