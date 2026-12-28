package com.tkey.app.input

/**
 * Pure text-editing helpers for splicing characters and deletions into an input field.
 */
object TextEditLogic {

    data class TextEditResult(
        val text: String,
        val cursor: Int,
    )

    fun insertAtCursor(
        currentText: String,
        selStart: Int,
        selEnd: Int,
        insert: String,
    ): TextEditResult {
        val (start, end) = normalizedRange(currentText.length, selStart, selEnd)
        val updated = buildString(currentText.length - (end - start) + insert.length) {
            append(currentText, 0, start)
            append(insert)
            append(currentText, end, currentText.length)
        }
        return TextEditResult(updated, start + insert.length)
    }

    fun deleteBackward(
        currentText: String,
        selStart: Int,
        selEnd: Int,
    ): TextEditResult {
        val (start, end) = normalizedRange(currentText.length, selStart, selEnd)
        if (start != end) {
            val updated = currentText.removeRange(start, end)
            return TextEditResult(updated, start)
        }
        if (start <= 0) return TextEditResult(currentText, 0)
        val updated = currentText.removeRange(start - 1, start)
        return TextEditResult(updated, start - 1)
    }

    fun deleteForward(
        currentText: String,
        selStart: Int,
        selEnd: Int,
    ): TextEditResult {
        val (start, end) = normalizedRange(currentText.length, selStart, selEnd)
        if (start != end) {
            val updated = currentText.removeRange(start, end)
            return TextEditResult(updated, start)
        }
        if (start >= currentText.length) return TextEditResult(currentText, currentText.length)
        val updated = currentText.removeRange(start, start + 1)
        return TextEditResult(updated, start)
    }

    /**
     * Converts an ASCII letter (A-Z / a-z) to its ASCII control character (Ctrl+A = 0x01, Ctrl+C = 0x03, etc.).
     */
    fun controlCharFor(ch: Char): String? {
        val upper = ch.uppercaseChar()
        return if (upper in 'A'..'Z') {
            (upper.code - 'A'.code + 1).toChar().toString()
        } else {
            null
        }
    }

    private fun normalizedRange(length: Int, selStart: Int, selEnd: Int): Pair<Int, Int> {
        if (selStart < 0 || selEnd < 0) {
            return length to length
        }
        val a = selStart.coerceIn(0, length)
        val b = selEnd.coerceIn(0, length)
        return minOf(a, b) to maxOf(a, b)
    }
}
