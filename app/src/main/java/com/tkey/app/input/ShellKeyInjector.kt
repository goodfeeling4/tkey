package com.tkey.app.input

import android.os.Build
import android.view.KeyEvent
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Optional root (`su`) key-event injector for true hardware-level KeyEvents
 * (including ESC, TAB, DPAD, and simultaneous Ctrl/Alt combinations) in terminals and games.
 */
class ShellKeyInjector {

    @Volatile
    private var cachedRootAvailable: Boolean? = null

    fun isRootAvailable(forceRecheck: Boolean = false): Boolean {
        if (!forceRecheck) {
            cachedRootAvailable?.let { return it }
        }
        val hasSuBinary = SU_PATHS.any { File(it).exists() }
        if (!hasSuBinary) {
            cachedRootAvailable = false
            return false
        }
        val granted = runSuCommand("id")?.contains("uid=0") == true
        cachedRootAvailable = granted
        return granted
    }

    fun sendKey(keyCode: Int, metaState: Int = 0): Boolean {
        val modifiers = mutableListOf<Int>()
        if ((metaState and KeyEvent.META_CTRL_ON) != 0) {
            modifiers.add(KeyEvent.KEYCODE_CTRL_LEFT)
        }
        if ((metaState and KeyEvent.META_ALT_ON) != 0) {
            modifiers.add(KeyEvent.KEYCODE_ALT_LEFT)
        }
        if ((metaState and KeyEvent.META_SHIFT_ON) != 0) {
            modifiers.add(KeyEvent.KEYCODE_SHIFT_LEFT)
        }

        val cmd = if (modifiers.isNotEmpty()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val allCodes = (modifiers + keyCode).joinToString(" ")
                "input keycombination $allCodes"
            } else {
                // Pre-Android 12 lacks `input keycombination`; cannot reliably hold modifiers via `input`.
                return false
            }
        } else {
            "input keyevent $keyCode"
        }

        return runSuCommand(cmd) != null
    }

    fun sendText(text: String): Boolean {
        if (text.isEmpty()) return false
        val escaped = text
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("$", "\\$")
            .replace("`", "\\`")
        return runSuCommand("input text \"$escaped\"") != null
    }

    private fun runSuCommand(command: String): String? {
        return try {
            val process = ProcessBuilder("su", "-c", command)
                .redirectErrorStream(true)
                .start()
            val finished = process.waitFor(COMMAND_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            if (!finished) {
                process.destroyForcibly()
                return null
            }
            if (process.exitValue() == 0) {
                process.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val COMMAND_TIMEOUT_MS = 1200L
        private val SU_PATHS = listOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/su/bin/su",
            "/data/local/xbin/su",
            "/data/local/bin/su",
        )
    }
}
