package com.tkey.app.input

import android.accessibilityservice.AccessibilityService
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo

/**
 * Injects text, navigation, and shortcuts into the currently focused app
 * using Android's AccessibilityNodeInfo APIs (no root required).
 */
class AccessibilityInputInjector(
    private val service: AccessibilityService,
) {

    fun insertText(text: String): Boolean {
        val node = findFocusedInputNode() ?: return false
        try {
            if (supportsAction(node, AccessibilityNodeInfo.ACTION_SET_TEXT) && node.isEditable) {
                val current = readNodeText(node)
                val result = TextEditLogic.insertAtCursor(
                    currentText = current,
                    selStart = node.textSelectionStart,
                    selEnd = node.textSelectionEnd,
                    insert = text,
                )
                if (applyTextAndCursor(node, result)) {
                    return true
                }
            }
            return pasteTextFallback(node, text)
        } finally {
            node.recycle()
        }
    }

    fun sendKey(keyCode: Int, metaState: Int = 0, charFallback: String? = null): Boolean {
        val ctrl = (metaState and KeyEvent.META_CTRL_ON) != 0
        val shift = (metaState and KeyEvent.META_SHIFT_ON) != 0

        if (ctrl) {
            return handleCtrlKey(keyCode)
        }

        val node = findFocusedInputNode() ?: return false
        try {
            return when (keyCode) {
                KeyEvent.KEYCODE_DPAD_LEFT -> moveCursor(
                    node = node,
                    forward = false,
                    granularity = AccessibilityNodeInfo.MOVEMENT_GRANULARITY_CHARACTER,
                    extendSelection = shift,
                )
                KeyEvent.KEYCODE_DPAD_RIGHT -> moveCursor(
                    node = node,
                    forward = true,
                    granularity = AccessibilityNodeInfo.MOVEMENT_GRANULARITY_CHARACTER,
                    extendSelection = shift,
                )
                KeyEvent.KEYCODE_DPAD_UP -> moveCursor(
                    node = node,
                    forward = false,
                    granularity = AccessibilityNodeInfo.MOVEMENT_GRANULARITY_LINE,
                    extendSelection = shift,
                )
                KeyEvent.KEYCODE_DPAD_DOWN -> moveCursor(
                    node = node,
                    forward = true,
                    granularity = AccessibilityNodeInfo.MOVEMENT_GRANULARITY_LINE,
                    extendSelection = shift,
                )
                KeyEvent.KEYCODE_MOVE_HOME -> moveToEdge(node, start = true, extendSelection = shift)
                KeyEvent.KEYCODE_MOVE_END -> moveToEdge(node, start = false, extendSelection = shift)
                KeyEvent.KEYCODE_PAGE_UP -> {
                    moveCursor(node, forward = false, AccessibilityNodeInfo.MOVEMENT_GRANULARITY_PAGE, shift) ||
                        node.performAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)
                }
                KeyEvent.KEYCODE_PAGE_DOWN -> {
                    moveCursor(node, forward = true, AccessibilityNodeInfo.MOVEMENT_GRANULARITY_PAGE, shift) ||
                        node.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
                }
                KeyEvent.KEYCODE_DEL -> deleteInNode(node, forward = false)
                KeyEvent.KEYCODE_FORWARD_DEL -> deleteInNode(node, forward = true)
                KeyEvent.KEYCODE_TAB -> insertInNodeOrPaste(node, charFallback ?: "\t")
                KeyEvent.KEYCODE_ENTER -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                        supportsAction(node, AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
                    ) {
                        node.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
                    } else {
                        insertInNodeOrPaste(node, "\n")
                    }
                }
                KeyEvent.KEYCODE_ESCAPE -> pasteTextFallback(node, "\u001b")
                else -> if (charFallback != null) insertInNodeOrPaste(node, charFallback) else false
            }
        } finally {
            node.recycle()
        }
    }

    fun handleCtrlKey(keyCode: Int): Boolean {
        val node = findFocusedInputNode() ?: return false
        try {
            return when (keyCode) {
                KeyEvent.KEYCODE_A -> {
                    val len = readNodeText(node).length
                    setSelection(node, 0, len)
                }
                KeyEvent.KEYCODE_C -> {
                    if (node.isEditable && node.textSelectionStart != node.textSelectionEnd) {
                        node.performAction(AccessibilityNodeInfo.ACTION_COPY)
                    } else {
                        pasteTextFallback(node, "\u0003")
                    }
                }
                KeyEvent.KEYCODE_X -> node.performAction(AccessibilityNodeInfo.ACTION_CUT)
                KeyEvent.KEYCODE_V -> node.performAction(AccessibilityNodeInfo.ACTION_PASTE)
                KeyEvent.KEYCODE_D -> pasteTextFallback(node, "\u0004")
                KeyEvent.KEYCODE_Z -> pasteTextFallback(node, "\u001a")
                KeyEvent.KEYCODE_L -> pasteTextFallback(node, "\u000c")
                KeyEvent.KEYCODE_DPAD_LEFT -> moveCursor(
                    node = node,
                    forward = false,
                    granularity = AccessibilityNodeInfo.MOVEMENT_GRANULARITY_WORD,
                    extendSelection = false,
                )
                KeyEvent.KEYCODE_DPAD_RIGHT -> moveCursor(
                    node = node,
                    forward = true,
                    granularity = AccessibilityNodeInfo.MOVEMENT_GRANULARITY_WORD,
                    extendSelection = false,
                )
                else -> {
                    val label = KeyEvent.keyCodeToString(keyCode).removePrefix("KEYCODE_")
                    val ch = label.singleOrNull()
                    val ctrlChar = ch?.let { TextEditLogic.controlCharFor(it) }
                    if (ctrlChar != null) pasteTextFallback(node, ctrlChar) else false
                }
            }
        } finally {
            node.recycle()
        }
    }

    private fun deleteInNode(node: AccessibilityNodeInfo, forward: Boolean): Boolean {
        if (!supportsAction(node, AccessibilityNodeInfo.ACTION_SET_TEXT) || !node.isEditable) {
            return false
        }
        val current = readNodeText(node)
        val result = if (forward) {
            TextEditLogic.deleteForward(current, node.textSelectionStart, node.textSelectionEnd)
        } else {
            TextEditLogic.deleteBackward(current, node.textSelectionStart, node.textSelectionEnd)
        }
        return applyTextAndCursor(node, result)
    }

    private fun insertInNodeOrPaste(node: AccessibilityNodeInfo, text: String): Boolean {
        if (supportsAction(node, AccessibilityNodeInfo.ACTION_SET_TEXT) && node.isEditable) {
            val current = readNodeText(node)
            val result = TextEditLogic.insertAtCursor(
                currentText = current,
                selStart = node.textSelectionStart,
                selEnd = node.textSelectionEnd,
                insert = text,
            )
            if (applyTextAndCursor(node, result)) return true
        }
        return pasteTextFallback(node, text)
    }

    private fun applyTextAndCursor(node: AccessibilityNodeInfo, result: TextEditLogic.TextEditResult): Boolean {
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, result.text)
        }
        val ok = node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        if (ok) {
            setSelection(node, result.cursor, result.cursor)
        }
        return ok
    }

    private fun setSelection(node: AccessibilityNodeInfo, start: Int, end: Int): Boolean {
        val args = Bundle().apply {
            putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, start)
            putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, end)
        }
        return node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, args)
    }

    private fun moveCursor(
        node: AccessibilityNodeInfo,
        forward: Boolean,
        granularity: Int,
        extendSelection: Boolean,
    ): Boolean {
        val action = if (forward) {
            AccessibilityNodeInfo.ACTION_NEXT_AT_MOVEMENT_GRANULARITY
        } else {
            AccessibilityNodeInfo.ACTION_PREVIOUS_AT_MOVEMENT_GRANULARITY
        }
        val args = Bundle().apply {
            putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_MOVEMENT_GRANULARITY_INT, granularity)
            putBoolean(AccessibilityNodeInfo.ACTION_ARGUMENT_EXTEND_SELECTION_BOOLEAN, extendSelection)
        }
        return node.performAction(action, args)
    }

    private fun moveToEdge(
        node: AccessibilityNodeInfo,
        start: Boolean,
        extendSelection: Boolean,
    ): Boolean {
        val text = readNodeText(node)
        val target = if (start) 0 else text.length
        val selStart = if (extendSelection && node.textSelectionStart >= 0) node.textSelectionStart else target
        return setSelection(node, selStart, target)
    }

    private fun pasteTextFallback(node: AccessibilityNodeInfo, text: String): Boolean {
        val clipboard = service.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return false
        clipboard.setPrimaryClip(ClipData.newPlainText("tkey", text))
        return node.performAction(AccessibilityNodeInfo.ACTION_PASTE)
    }

    private fun readNodeText(node: AccessibilityNodeInfo): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && node.isShowingHintText) {
            return ""
        }
        return node.text?.toString() ?: ""
    }

    private fun supportsAction(node: AccessibilityNodeInfo, actionId: Int): Boolean {
        return node.actionList.any { it.id == actionId }
    }

    private fun findFocusedInputNode(): AccessibilityNodeInfo? {
        service.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?.let { return it }
        service.rootInActiveWindow?.let { root ->
            val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            root.recycle()
            if (focused != null) return focused
        }
        for (window in service.windows) {
            if (window.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD ||
                window.type == AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY
            ) {
                continue
            }
            val root = window.root ?: continue
            val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            root.recycle()
            if (focused != null) return focused
        }
        return null
    }
}
