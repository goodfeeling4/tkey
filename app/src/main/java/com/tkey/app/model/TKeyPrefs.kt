package com.tkey.app.model

import android.content.Context
import android.content.SharedPreferences

enum class InjectionMode(val displayName: String) {
    AUTO("Auto (Accessibility + Root if available)"),
    ACCESSIBILITY_ONLY("Accessibility Only (No Root)"),
    ROOT_ONLY("Root (su input keyevent)"),
}

/**
 * Persistent preferences for the TKey overlay and key injection behavior.
 */
class TKeyPrefs(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var overlayEnabled: Boolean
        get() = prefs.getBoolean(KEY_OVERLAY_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_OVERLAY_ENABLED, value).apply()

    var autoHideWithKeyboard: Boolean
        get() = prefs.getBoolean(KEY_AUTO_HIDE, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_HIDE, value).apply()

    var preset: ExtraKeyPreset
        get() {
            val raw = prefs.getString(KEY_PRESET, ExtraKeyPreset.TERMUX_STANDARD.name)
            return ExtraKeyPreset.entries.firstOrNull { it.name == raw }
                ?: ExtraKeyPreset.TERMUX_STANDARD
        }
        set(value) = prefs.edit().putString(KEY_PRESET, value.name).apply()

    var injectionMode: InjectionMode
        get() {
            val raw = prefs.getString(KEY_INJECTION_MODE, InjectionMode.AUTO.name)
            return InjectionMode.entries.firstOrNull { it.name == raw }
                ?: InjectionMode.AUTO
        }
        set(value) = prefs.edit().putString(KEY_INJECTION_MODE, value.name).apply()

    var hapticEnabled: Boolean
        get() = prefs.getBoolean(KEY_HAPTIC, true)
        set(value) = prefs.edit().putBoolean(KEY_HAPTIC, value).apply()

    var interceptGboardWithCtrl: Boolean
        get() = prefs.getBoolean(KEY_INTERCEPT_GBOARD, true)
        set(value) = prefs.edit().putBoolean(KEY_INTERCEPT_GBOARD, value).apply()

    var yOffsetPx: Int
        get() = prefs.getInt(KEY_Y_OFFSET, 0)
        set(value) = prefs.edit().putInt(KEY_Y_OFFSET, value).apply()

    var rowHeightDp: Int
        get() = prefs.getInt(KEY_ROW_HEIGHT_DP, 38).coerceIn(30, 56)
        set(value) = prefs.edit().putInt(KEY_ROW_HEIGHT_DP, value.coerceIn(30, 56)).apply()

    fun registerListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    companion object {
        private const val PREFS_NAME = "tkey_prefs"
        private const val KEY_OVERLAY_ENABLED = "overlay_enabled"
        private const val KEY_AUTO_HIDE = "auto_hide_with_keyboard"
        private const val KEY_PRESET = "extra_key_preset"
        private const val KEY_INJECTION_MODE = "injection_mode"
        private const val KEY_HAPTIC = "haptic_enabled"
        private const val KEY_INTERCEPT_GBOARD = "intercept_gboard_with_ctrl"
        private const val KEY_Y_OFFSET = "y_offset_px"
        private const val KEY_ROW_HEIGHT_DP = "row_height_dp"
    }
}
