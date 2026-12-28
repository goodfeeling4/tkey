package com.tkey.app.model

import android.view.KeyEvent

enum class ModifierKey {
    SHIFT,
    CTRL,
    ALT,
}

enum class StickyState {
    OFF,
    ARMED,
    LOCKED,
}

/**
 * Tracks sticky modifier state (OFF -> ARMED -> LOCKED -> OFF) for Ctrl, Alt, and Shift.
 */
data class ModifierState(
    val shift: StickyState = StickyState.OFF,
    val ctrl: StickyState = StickyState.OFF,
    val alt: StickyState = StickyState.OFF,
    private val lastShiftTapMs: Long = 0L,
    private val lastCtrlTapMs: Long = 0L,
    private val lastAltTapMs: Long = 0L,
) {
    val isShiftActive: Boolean get() = shift != StickyState.OFF
    val isCtrlActive: Boolean get() = ctrl != StickyState.OFF
    val isAltActive: Boolean get() = alt != StickyState.OFF
    val hasAnyActive: Boolean get() = isShiftActive || isCtrlActive || isAltActive

    fun stateOf(key: ModifierKey): StickyState = when (key) {
        ModifierKey.SHIFT -> shift
        ModifierKey.CTRL -> ctrl
        ModifierKey.ALT -> alt
    }

    fun onTap(key: ModifierKey, nowMs: Long, doubleTapWindowMs: Long = 400L): ModifierState {
        return when (key) {
            ModifierKey.SHIFT -> copy(
                shift = nextStateOnTap(shift, nowMs - lastShiftTapMs, doubleTapWindowMs),
                lastShiftTapMs = nowMs,
            )
            ModifierKey.CTRL -> copy(
                ctrl = nextStateOnTap(ctrl, nowMs - lastCtrlTapMs, doubleTapWindowMs),
                lastCtrlTapMs = nowMs,
            )
            ModifierKey.ALT -> copy(
                alt = nextStateOnTap(alt, nowMs - lastAltTapMs, doubleTapWindowMs),
                lastAltTapMs = nowMs,
            )
        }
    }

    fun onLongPress(key: ModifierKey): ModifierState {
        return when (key) {
            ModifierKey.SHIFT -> copy(
                shift = if (shift == StickyState.LOCKED) StickyState.OFF else StickyState.LOCKED,
            )
            ModifierKey.CTRL -> copy(
                ctrl = if (ctrl == StickyState.LOCKED) StickyState.OFF else StickyState.LOCKED,
            )
            ModifierKey.ALT -> copy(
                alt = if (alt == StickyState.LOCKED) StickyState.OFF else StickyState.LOCKED,
            )
        }
    }

    fun consumeArmed(): ModifierState = copy(
        shift = if (shift == StickyState.ARMED) StickyState.OFF else shift,
        ctrl = if (ctrl == StickyState.ARMED) StickyState.OFF else ctrl,
        alt = if (alt == StickyState.ARMED) StickyState.OFF else alt,
    )

    fun clearAll(): ModifierState = ModifierState()

    fun toMetaState(includeShift: Boolean = true): Int {
        var meta = 0
        if (includeShift && isShiftActive) {
            meta = meta or KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
        }
        if (isCtrlActive) {
            meta = meta or KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
        }
        if (isAltActive) {
            meta = meta or KeyEvent.META_ALT_ON or KeyEvent.META_ALT_LEFT_ON
        }
        return meta
    }

    private fun nextStateOnTap(
        current: StickyState,
        elapsedMs: Long,
        doubleTapWindowMs: Long,
    ): StickyState = when (current) {
        StickyState.OFF -> StickyState.ARMED
        StickyState.ARMED -> if (elapsedMs in 1..doubleTapWindowMs) StickyState.LOCKED else StickyState.OFF
        StickyState.LOCKED -> StickyState.OFF
    }
}
