package com.tkey.app.model

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModifierStateTest {

    @Test
    fun tapArmAndConsume() {
        var state = ModifierState()
        state = state.onTap(ModifierKey.CTRL, nowMs = 100L)
        assertEquals(StickyState.ARMED, state.ctrl)
        assertTrue(state.isCtrlActive)

        state = state.consumeArmed()
        assertEquals(StickyState.OFF, state.ctrl)
        assertFalse(state.isCtrlActive)
    }

    @Test
    fun doubleTapLocksAndSurvivesConsume() {
        var state = ModifierState()
        state = state.onTap(ModifierKey.ALT, nowMs = 100L)
        state = state.onTap(ModifierKey.ALT, nowMs = 250L)
        assertEquals(StickyState.LOCKED, state.alt)

        state = state.consumeArmed()
        assertEquals(StickyState.LOCKED, state.alt)

        state = state.onTap(ModifierKey.ALT, nowMs = 500L)
        assertEquals(StickyState.OFF, state.alt)
    }

    @Test
    fun longPressTogglesLock() {
        var state = ModifierState()
        state = state.onLongPress(ModifierKey.CTRL)
        assertEquals(StickyState.LOCKED, state.ctrl)

        state = state.onLongPress(ModifierKey.CTRL)
        assertEquals(StickyState.OFF, state.ctrl)
    }

    @Test
    fun metaStateIncludesActiveModifiers() {
        var state = ModifierState()
        state = state.onTap(ModifierKey.CTRL, nowMs = 100L)
        state = state.onTap(ModifierKey.ALT, nowMs = 100L)

        val meta = state.toMetaState()
        assertTrue((meta and KeyEvent.META_CTRL_ON) != 0)
        assertTrue((meta and KeyEvent.META_ALT_ON) != 0)
        assertEquals(0, meta and KeyEvent.META_SHIFT_ON)
    }
}
