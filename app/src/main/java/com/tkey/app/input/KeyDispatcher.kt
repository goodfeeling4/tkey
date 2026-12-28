package com.tkey.app.input

import android.view.KeyEvent
import com.tkey.app.model.ExtraKeyAction
import com.tkey.app.model.ExtraKeySpec
import com.tkey.app.model.InjectionMode
import com.tkey.app.model.ModifierState
import com.tkey.app.model.TKeyPrefs

/**
 * Coordinates sticky modifiers and dispatches ExtraKeyActions through either
 * Accessibility APIs or optional Root (`su`) key-event injection.
 */
class KeyDispatcher(
    private val prefs: TKeyPrefs,
    private val accessibilityInjector: AccessibilityInputInjector,
    private val shellInjector: ShellKeyInjector,
    private val onStateChanged: (ModifierState) -> Unit,
    private val onPresetCycleRequested: () -> Unit,
) {
    var modifierState: ModifierState = ModifierState()
        private set

    fun onKeyTap(spec: ExtraKeySpec, nowMs: Long = System.currentTimeMillis()) {
        when (val action = spec.action) {
            is ExtraKeyAction.Modifier -> {
                modifierState = modifierState.onTap(action.key, nowMs)
                onStateChanged(modifierState)
            }
            else -> dispatchAction(action)
        }
    }

    fun onKeyLongPress(spec: ExtraKeySpec): Boolean {
        val action = spec.action
        if (action is ExtraKeyAction.Modifier) {
            modifierState = modifierState.onLongPress(action.key)
            onStateChanged(modifierState)
            return true
        }
        val longAction = spec.longPressAction ?: return false
        dispatchAction(longAction)
        return true
    }

    fun onKeyRepeat(spec: ExtraKeySpec) {
        if (!spec.repeatable) return
        if (spec.action is ExtraKeyAction.Modifier) return
        dispatchAction(spec.action)
    }

    /**
     * When CTRL is armed on TKey and the user types a single letter on Gboard,
     * converts it into Ctrl+<letter> and consumes the armed modifier.
     */
    fun onExternalSingleCharTyped(ch: Char): Boolean {
        if (!prefs.interceptGboardWithCtrl || !modifierState.isCtrlActive) return false
        val upper = ch.uppercaseChar()
        if (upper !in 'A'..'Z') return false
        val keyCode = KeyEvent.KEYCODE_A + (upper.code - 'A'.code)
        val meta = modifierState.toMetaState()
        // Remove the just-typed literal character first when using Accessibility
        accessibilityInjector.sendKey(KeyEvent.KEYCODE_DEL)
        val handled = dispatchKeyCode(keyCode, meta, charFallback = null)
        modifierState = modifierState.consumeArmed()
        onStateChanged(modifierState)
        return handled
    }

    private fun dispatchAction(action: ExtraKeyAction) {
        val meta = modifierState.toMetaState()
        when (action) {
            is ExtraKeyAction.Text -> {
                if (modifierState.isCtrlActive && action.text.length == 1) {
                    val ch = action.text[0].uppercaseChar()
                    if (ch in 'A'..'Z') {
                        val code = KeyEvent.KEYCODE_A + (ch.code - 'A'.code)
                        dispatchKeyCode(code, meta, charFallback = null)
                    } else {
                        dispatchText(action.text)
                    }
                } else {
                    dispatchText(action.text)
                }
                modifierState = modifierState.consumeArmed()
                onStateChanged(modifierState)
            }
            is ExtraKeyAction.KeyCode -> {
                dispatchKeyCode(action.keyCode, meta, action.charFallback)
                modifierState = modifierState.consumeArmed()
                onStateChanged(modifierState)
            }
            is ExtraKeyAction.Combo -> {
                dispatchKeyCode(action.keyCode, action.metaState, charFallback = null)
                modifierState = modifierState.consumeArmed()
                onStateChanged(modifierState)
            }
            is ExtraKeyAction.Modifier -> Unit
            is ExtraKeyAction.CyclePreset -> onPresetCycleRequested()
        }
    }

    private fun dispatchText(text: String): Boolean {
        return when (prefs.injectionMode) {
            InjectionMode.ROOT_ONLY -> {
                shellInjector.sendText(text)
            }
            InjectionMode.ACCESSIBILITY_ONLY -> {
                accessibilityInjector.insertText(text)
            }
            InjectionMode.AUTO -> {
                accessibilityInjector.insertText(text) ||
                    (shellInjector.isRootAvailable() && shellInjector.sendText(text))
            }
        }
    }

    private fun dispatchKeyCode(keyCode: Int, metaState: Int, charFallback: String?): Boolean {
        return when (prefs.injectionMode) {
            InjectionMode.ROOT_ONLY -> {
                shellInjector.sendKey(keyCode, metaState)
            }
            InjectionMode.ACCESSIBILITY_ONLY -> {
                accessibilityInjector.sendKey(keyCode, metaState, charFallback)
            }
            InjectionMode.AUTO -> {
                if (shellInjector.isRootAvailable() && shellInjector.sendKey(keyCode, metaState)) {
                    true
                } else {
                    accessibilityInjector.sendKey(keyCode, metaState, charFallback)
                }
            }
        }
    }
}
