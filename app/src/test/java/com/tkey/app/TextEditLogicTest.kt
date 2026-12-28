package com.tkey.app.input

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TextEditLogicTest {

    @Test
    fun insertAtMiddleReplacesSelection() {
        val result = TextEditLogic.insertAtCursor("hello world", selStart = 5, selEnd = 11, insert = "!")
        assertEquals("hello!", result.text)
        assertEquals(6, result.cursor)
    }

    @Test
    fun insertWithNegativeSelectionAppendsToEnd() {
        val result = TextEditLogic.insertAtCursor("ls", selStart = -1, selEnd = -1, insert = " -la")
        assertEquals("ls -la", result.text)
        assertEquals(6, result.cursor)
    }

    @Test
    fun deleteBackwardRemovesCharBeforeCursor() {
        val result = TextEditLogic.deleteBackward("abc", selStart = 2, selEnd = 2)
        assertEquals("ac", result.text)
        assertEquals(1, result.cursor)
    }

    @Test
    fun deleteForwardRemovesCharAfterCursor() {
        val result = TextEditLogic.deleteForward("abc", selStart = 1, selEnd = 1)
        assertEquals("ac", result.text)
        assertEquals(1, result.cursor)
    }

    @Test
    fun controlCharForMapsLetters() {
        assertEquals("\u0001", TextEditLogic.controlCharFor('a'))
        assertEquals("\u0003", TextEditLogic.controlCharFor('C'))
        assertEquals("\u0004", TextEditLogic.controlCharFor('d'))
        assertEquals("\u001a", TextEditLogic.controlCharFor('z'))
        assertNull(TextEditLogic.controlCharFor('1'))
    }
}
