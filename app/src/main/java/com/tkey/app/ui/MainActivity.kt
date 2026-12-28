package com.tkey.app.ui

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.materialswitch.MaterialSwitch
import com.tkey.app.R
import com.tkey.app.input.ShellKeyInjector
import com.tkey.app.model.InjectionMode
import com.tkey.app.model.TKeyPrefs
import com.tkey.app.service.TKeyAccessibilityService

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: TKeyPrefs
    private lateinit var statusText: TextView
    private lateinit var rootStatusText: TextView
    private lateinit var presetBtn: MaterialButton
    private lateinit var injectionModeBtn: MaterialButton

    private val shellInjector = ShellKeyInjector()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = TKeyPrefs(this)

        statusText = findViewById(R.id.statusText)
        rootStatusText = findViewById(R.id.rootStatusText)
        presetBtn = findViewById(R.id.presetBtn)
        injectionModeBtn = findViewById(R.id.injectionModeBtn)

        val openAccessibilityBtn = findViewById<MaterialButton>(R.id.openAccessibilityBtn)
        openAccessibilityBtn.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        val overlaySwitch = findViewById<MaterialSwitch>(R.id.overlaySwitch)
        overlaySwitch.isChecked = prefs.overlayEnabled
        overlaySwitch.setOnCheckedChangeListener { _, isChecked ->
            prefs.overlayEnabled = isChecked
        }

        val autoHideSwitch = findViewById<MaterialSwitch>(R.id.autoHideSwitch)
        autoHideSwitch.isChecked = prefs.autoHideWithKeyboard
        autoHideSwitch.setOnCheckedChangeListener { _, isChecked ->
            prefs.autoHideWithKeyboard = isChecked
        }

        val hapticSwitch = findViewById<MaterialSwitch>(R.id.hapticSwitch)
        hapticSwitch.isChecked = prefs.hapticEnabled
        hapticSwitch.setOnCheckedChangeListener { _, isChecked ->
            prefs.hapticEnabled = isChecked
        }

        val interceptSwitch = findViewById<MaterialSwitch>(R.id.interceptGboardSwitch)
        interceptSwitch.isChecked = prefs.interceptGboardWithCtrl
        interceptSwitch.setOnCheckedChangeListener { _, isChecked ->
            prefs.interceptGboardWithCtrl = isChecked
        }

        presetBtn.setOnClickListener {
            prefs.preset = prefs.preset.next()
            refreshLabels()
        }

        injectionModeBtn.setOnClickListener {
            val all = InjectionMode.entries
            prefs.injectionMode = all[(prefs.injectionMode.ordinal + 1) % all.size]
            refreshLabels()
        }

        findViewById<MaterialButton>(R.id.resetOffsetBtn).setOnClickListener {
            prefs.yOffsetPx = 0
        }

        refreshLabels()
        checkRootAsync()
    }

    override fun onResume() {
        super.onResume()
        refreshLabels()
    }

    private fun refreshLabels() {
        val active = TKeyAccessibilityService.isRunning()
        statusText.text = if (active) {
            "Accessibility Overlay: Active"
        } else {
            "Accessibility Overlay: Not Enabled"
        }
        presetBtn.text = prefs.preset.displayName
        injectionModeBtn.text = prefs.injectionMode.displayName
    }

    private fun checkRootAsync() {
        rootStatusText.text = "Root (su) KeyEvent fallback: Checking..."
        Thread {
            val hasRoot = shellInjector.isRootAvailable()
            runOnUiThread {
                rootStatusText.text = if (hasRoot) {
                    "Root (su) KeyEvent fallback: Available"
                } else {
                    "Root (su) KeyEvent fallback: Not available (Accessibility mode active)"
                }
            }
        }.start()
    }
}
