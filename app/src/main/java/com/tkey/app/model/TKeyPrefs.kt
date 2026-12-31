package com.tkey.app.model

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.Bundle
import java.io.File

enum class InjectionMode(val displayName: String) {
    AUTO("Auto (Accessibility + Root if available)"),
    ACCESSIBILITY_ONLY("Accessibility Only (No Root)"),
    ROOT_ONLY("Root (su input keyevent)"),
}

/**
 * Persistent preferences for the TKey overlay and key injection behavior.
 * Automatically bridges across processes via TKeyPrefsProvider when called from the UI process.
 */
class TKeyPrefs(context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val isServiceProcess: Boolean =
        currentProcessName()?.endsWith(":service") == true
    private val providerUri: Uri =
        Uri.parse("content://${appContext.packageName}.prefs")

    var overlayEnabled: Boolean
        get() = readBool(KEY_OVERLAY_ENABLED, true)
        set(value) = writeBool(KEY_OVERLAY_ENABLED, value)

    var autoHideWithKeyboard: Boolean
        get() = readBool(KEY_AUTO_HIDE, true)
        set(value) = writeBool(KEY_AUTO_HIDE, value)

    var preset: ExtraKeyPreset
        get() {
            val raw = readString(KEY_PRESET, ExtraKeyPreset.TERMUX_STANDARD.name)
            return ExtraKeyPreset.entries.firstOrNull { it.name == raw }
                ?: ExtraKeyPreset.TERMUX_STANDARD
        }
        set(value) = writeString(KEY_PRESET, value.name)

    var injectionMode: InjectionMode
        get() {
            val raw = readString(KEY_INJECTION_MODE, InjectionMode.AUTO.name)
            return InjectionMode.entries.firstOrNull { it.name == raw }
                ?: InjectionMode.AUTO
        }
        set(value) = writeString(KEY_INJECTION_MODE, value.name)

    var hapticEnabled: Boolean
        get() = readBool(KEY_HAPTIC, true)
        set(value) = writeBool(KEY_HAPTIC, value)

    var interceptGboardWithCtrl: Boolean
        get() = readBool(KEY_INTERCEPT_GBOARD, true)
        set(value) = writeBool(KEY_INTERCEPT_GBOARD, value)

    var yOffsetPx: Int
        get() = readInt(KEY_Y_OFFSET, 0)
        set(value) = writeInt(KEY_Y_OFFSET, value)

    var rowHeightDp: Int
        get() = readInt(KEY_ROW_HEIGHT_DP, 38).coerceIn(30, 56)
        set(value) = writeInt(KEY_ROW_HEIGHT_DP, value.coerceIn(30, 56))

    fun registerListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    internal fun putBooleanDirect(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }

    internal fun putIntDirect(key: String, value: Int) {
        prefs.edit().putInt(key, value).apply()
    }

    internal fun putStringDirect(key: String, value: String?) {
        prefs.edit().putString(key, value).apply()
    }

    private fun readBool(key: String, default: Boolean): Boolean {
        if (!isServiceProcess) {
            fetchRemoteBundle()?.let { return it.getBoolean(key, default) }
        }
        return prefs.getBoolean(key, default)
    }

    private fun readInt(key: String, default: Int): Int {
        if (!isServiceProcess) {
            fetchRemoteBundle()?.let { return it.getInt(key, default) }
        }
        return prefs.getInt(key, default)
    }

    private fun readString(key: String, default: String): String {
        if (!isServiceProcess) {
            fetchRemoteBundle()?.let { return it.getString(key) ?: default }
        }
        return prefs.getString(key, default) ?: default
    }

    private fun writeBool(key: String, value: Boolean) {
        if (isServiceProcess) {
            putBooleanDirect(key, value)
        } else {
            val extras = Bundle().apply {
                putString(TKeyPrefsProvider.EXTRA_TYPE, TKeyPrefsProvider.TYPE_BOOL)
                putBoolean(TKeyPrefsProvider.EXTRA_VALUE, value)
            }
            if (!pushRemote(key, extras)) putBooleanDirect(key, value)
        }
    }

    private fun writeInt(key: String, value: Int) {
        if (isServiceProcess) {
            putIntDirect(key, value)
        } else {
            val extras = Bundle().apply {
                putString(TKeyPrefsProvider.EXTRA_TYPE, TKeyPrefsProvider.TYPE_INT)
                putInt(TKeyPrefsProvider.EXTRA_VALUE, value)
            }
            if (!pushRemote(key, extras)) putIntDirect(key, value)
        }
    }

    private fun writeString(key: String, value: String) {
        if (isServiceProcess) {
            putStringDirect(key, value)
        } else {
            val extras = Bundle().apply {
                putString(TKeyPrefsProvider.EXTRA_TYPE, TKeyPrefsProvider.TYPE_STRING)
                putString(TKeyPrefsProvider.EXTRA_VALUE, value)
            }
            if (!pushRemote(key, extras)) putStringDirect(key, value)
        }
    }

    private fun fetchRemoteBundle(): Bundle? {
        return try {
            appContext.contentResolver.call(providerUri, TKeyPrefsProvider.METHOD_GET_ALL, null, null)
        } catch (_: Exception) {
            null
        }
    }

    private fun pushRemote(key: String, extras: Bundle): Boolean {
        return try {
            appContext.contentResolver.call(providerUri, TKeyPrefsProvider.METHOD_PUT, key, extras) != null
        } catch (_: Exception) {
            false
        }
    }

    private fun currentProcessName(): String? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return Application.getProcessName()
        }
        return try {
            File("/proc/self/cmdline").readText().trim('\u0000', ' ', '\n')
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val PREFS_NAME = "tkey_prefs"
        const val KEY_OVERLAY_ENABLED = "overlay_enabled"
        const val KEY_AUTO_HIDE = "auto_hide_with_keyboard"
        const val KEY_PRESET = "extra_key_preset"
        const val KEY_INJECTION_MODE = "injection_mode"
        const val KEY_HAPTIC = "haptic_enabled"
        const val KEY_INTERCEPT_GBOARD = "intercept_gboard_with_ctrl"
        const val KEY_Y_OFFSET = "y_offset_px"
        const val KEY_ROW_HEIGHT_DP = "row_height_dp"
    }
}
