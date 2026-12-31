package com.tkey.app.model

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Bundle

/**
 * Runs in the :service process and serves/persists TKeyPrefs so MainActivity (main process)
 * and TKeyAccessibilityService (:service process) stay immediately synchronized.
 */
class TKeyPrefsProvider : ContentProvider() {

    private lateinit var prefs: TKeyPrefs

    override fun onCreate(): Boolean {
        val ctx = context ?: return false
        prefs = TKeyPrefs(ctx)
        return true
    }

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        if (!::prefs.isInitialized) {
            val ctx = context ?: return null
            prefs = TKeyPrefs(ctx)
        }
        return when (method) {
            METHOD_GET_ALL -> Bundle().apply {
                putBoolean(TKeyPrefs.KEY_OVERLAY_ENABLED, prefs.overlayEnabled)
                putBoolean(TKeyPrefs.KEY_AUTO_HIDE, prefs.autoHideWithKeyboard)
                putString(TKeyPrefs.KEY_PRESET, prefs.preset.name)
                putString(TKeyPrefs.KEY_INJECTION_MODE, prefs.injectionMode.name)
                putBoolean(TKeyPrefs.KEY_HAPTIC, prefs.hapticEnabled)
                putBoolean(TKeyPrefs.KEY_INTERCEPT_GBOARD, prefs.interceptGboardWithCtrl)
                putInt(TKeyPrefs.KEY_Y_OFFSET, prefs.yOffsetPx)
                putInt(TKeyPrefs.KEY_ROW_HEIGHT_DP, prefs.rowHeightDp)
            }
            METHOD_PUT -> {
                val key = arg ?: return null
                val data = extras ?: return null
                when (data.getString(EXTRA_TYPE)) {
                    TYPE_BOOL -> prefs.putBooleanDirect(key, data.getBoolean(EXTRA_VALUE))
                    TYPE_INT -> prefs.putIntDirect(key, data.getInt(EXTRA_VALUE))
                    TYPE_STRING -> prefs.putStringDirect(key, data.getString(EXTRA_VALUE))
                }
                Bundle()
            }
            else -> null
        }
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0

    companion object {
        const val METHOD_GET_ALL = "get_all"
        const val METHOD_PUT = "put"
        const val EXTRA_TYPE = "type"
        const val EXTRA_VALUE = "value"
        const val TYPE_BOOL = "bool"
        const val TYPE_INT = "int"
        const val TYPE_STRING = "string"
    }
}
