package com.tkey.app.service

import android.accessibilityservice.AccessibilityService
import android.content.SharedPreferences
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import com.tkey.app.input.AccessibilityInputInjector
import com.tkey.app.input.KeyDispatcher
import com.tkey.app.input.ShellKeyInjector
import com.tkey.app.model.ExtraKeyLayoutProvider
import com.tkey.app.model.TKeyPrefs
import com.tkey.app.ui.ExtraKeysOverlayView

/**
 * AccessibilityService that renders the Termux Extra Keys overlay directly above
 * Gboard (or any active IME) using TYPE_ACCESSIBILITY_OVERLAY and dispatches keystrokes.
 */
class TKeyAccessibilityService : AccessibilityService() {

    private lateinit var prefs: TKeyPrefs
    private lateinit var windowManager: WindowManager
    private lateinit var dispatcher: KeyDispatcher
    private var overlayView: ExtraKeysOverlayView? = null
    private var overlayParams: WindowManager.LayoutParams? = null
    private var isImeVisible: Boolean = false
    private var currentImeBottomOffsetPx: Int = 0
    private var isInternalEdit: Boolean = false

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        refreshFromPrefs()
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        prefs = TKeyPrefs(this)
        prefs.registerListener(prefsListener)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val accInjector = AccessibilityInputInjector(this)
        val shellInjector = ShellKeyInjector()
        dispatcher = KeyDispatcher(
            prefs = prefs,
            accessibilityInjector = accInjector,
            shellInjector = shellInjector,
            onStateChanged = { state -> overlayView?.updateModifierState(state) },
            onPresetCycleRequested = { cyclePreset() },
        )

        ensureOverlayAttached()
        updateImeTracking()
        refreshFromPrefs()
        TKeyKeepAliveService.start(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOWS_CHANGED,
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
            AccessibilityEvent.TYPE_VIEW_FOCUSED -> {
                updateImeTracking()
            }
            AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED -> {
                if (!isInternalEdit && event.addedCount == 1 && event.removedCount == 0) {
                    val inserted = event.text.firstOrNull()?.getOrNull(event.fromIndex)
                    if (inserted != null) {
                        isInternalEdit = true
                        try {
                            dispatcher.onExternalSingleCharTyped(inserted)
                        } finally {
                            isInternalEdit = false
                        }
                    }
                }
            }
        }
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onDestroy() {
        instance = null
        TKeyKeepAliveService.stop(this)
        if (::prefs.isInitialized) {
            prefs.unregisterListener(prefsListener)
        }
        detachOverlay()
        super.onDestroy()
    }

    private fun ensureOverlayAttached() {
        if (overlayView != null) return
        val view = ExtraKeysOverlayView(
            context = this,
            onKeyTap = { spec ->
                isInternalEdit = true
                try {
                    dispatcher.onKeyTap(spec)
                } finally {
                    isInternalEdit = false
                }
            },
            onKeyLongPress = { spec ->
                isInternalEdit = true
                try {
                    dispatcher.onKeyLongPress(spec)
                } finally {
                    isInternalEdit = false
                }
            },
            onKeyRepeat = { spec ->
                isInternalEdit = true
                try {
                    dispatcher.onKeyRepeat(spec)
                } finally {
                    isInternalEdit = false
                }
            },
            onCollapseChanged = { collapsed ->
                val params = overlayParams ?: return@ExtraKeysOverlayView
                params.width = if (collapsed) {
                    WindowManager.LayoutParams.WRAP_CONTENT
                } else {
                    WindowManager.LayoutParams.MATCH_PARENT
                }
                params.gravity = if (collapsed) {
                    Gravity.BOTTOM or Gravity.END
                } else {
                    Gravity.BOTTOM or Gravity.START
                }
                updateOverlayLayout()
            },
            onDragYDelta = { dy ->
                prefs.yOffsetPx = (prefs.yOffsetPx + dy).coerceIn(-300, 900)
                applyOverlayPosition()
            },
            onDragFinished = {
                applyOverlayPosition()
            },
        )

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.START
            x = 0
            y = 0
        }

        windowManager.addView(view, params)
        overlayView = view
        overlayParams = params
    }

    private fun detachOverlay() {
        val view = overlayView ?: return
        try {
            windowManager.removeView(view)
        } catch (_: Exception) {
            // View may already be detached
        }
        overlayView = null
        overlayParams = null
    }

    private fun cyclePreset() {
        prefs.preset = prefs.preset.next()
        refreshFromPrefs()
    }

    private fun refreshFromPrefs() {
        val view = overlayView ?: return
        val preset = prefs.preset
        view.updateLayout(
            newRows = ExtraKeyLayoutProvider.rowsFor(preset),
            preset = preset,
            rowHeightDp = prefs.rowHeightDp,
            hapticEnabled = prefs.hapticEnabled,
        )
        updateVisibility()
        applyOverlayPosition()
    }

    private fun updateImeTracking() {
        val imeRect = Rect()
        var foundIme = false
        for (window in windows) {
            if (window.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD) {
                window.getBoundsInScreen(imeRect)
                if (imeRect.height() > MIN_IME_HEIGHT_PX) {
                    foundIme = true
                    break
                }
            }
        }

        isImeVisible = foundIme
        currentImeBottomOffsetPx = if (foundIme) {
            (getScreenHeightPx() - imeRect.top).coerceAtLeast(0)
        } else {
            0
        }

        updateVisibility()
        applyOverlayPosition()
    }

    private fun updateVisibility() {
        val view = overlayView ?: return
        val shouldShow = prefs.overlayEnabled && (!prefs.autoHideWithKeyboard || isImeVisible)
        view.visibility = if (shouldShow) View.VISIBLE else View.GONE
    }

    private fun applyOverlayPosition() {
        val params = overlayParams ?: return
        params.y = (currentImeBottomOffsetPx + prefs.yOffsetPx).coerceAtLeast(0)
        updateOverlayLayout()
    }

    private fun updateOverlayLayout() {
        val view = overlayView ?: return
        val params = overlayParams ?: return
        if (view.isAttachedToWindow) {
            windowManager.updateViewLayout(view, params)
        }
    }

    private fun getScreenHeightPx(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            windowManager.currentWindowMetrics.bounds.height()
        } else {
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealMetrics(metrics)
            metrics.heightPixels
        }
    }

    companion object {
        private const val MIN_IME_HEIGHT_PX = 100

        @Volatile
        var instance: TKeyAccessibilityService? = null
            private set

        fun isRunning(): Boolean = instance != null
    }
}
