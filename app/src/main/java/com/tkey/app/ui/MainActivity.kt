package com.tkey.app.ui

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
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
    private lateinit var batteryStatusText: TextView
    private lateinit var batteryOptBtn: MaterialButton
    private lateinit var presetBtn: MaterialButton
    private lateinit var injectionModeBtn: MaterialButton

    private val shellInjector = ShellKeyInjector()

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        refreshLabels()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = TKeyPrefs(this)

        statusText = findViewById(R.id.statusText)
        rootStatusText = findViewById(R.id.rootStatusText)
        batteryStatusText = findViewById(R.id.batteryStatusText)
        batteryOptBtn = findViewById(R.id.batteryOptBtn)
        presetBtn = findViewById(R.id.presetBtn)
        injectionModeBtn = findViewById(R.id.injectionModeBtn)

        val openAccessibilityBtn = findViewById<MaterialButton>(R.id.openAccessibilityBtn)
        openAccessibilityBtn.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        batteryOptBtn.setOnClickListener {
            requestAlwaysOnPermissions()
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

    @SuppressLint("BatteryLife")
    private fun requestAlwaysOnPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        val pm = getSystemService(POWER_SERVICE) as? PowerManager
        if (pm != null && !pm.isIgnoringBatteryOptimizations(packageName)) {
            startActivity(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:$packageName")
                },
            )
        } else {
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:$packageName")
                },
            )
        }
    }

    private fun refreshLabels() {
        val active = isAccessibilityServiceBound()
        val enabledInSettings = isAccessibilityEnabledInSettings()
        statusText.text = when {
            active -> "Accessibility Overlay: Active (Always-On)"
            enabledInSettings -> "Accessibility Overlay: System paused (re-toggle in Accessibility Settings)"
            else -> "Accessibility Overlay: Not Enabled"
        }

        val pm = getSystemService(POWER_SERVICE) as? PowerManager
        val ignoringBattery = pm?.isIgnoringBatteryOptimizations(packageName) == true
        if (ignoringBattery) {
            batteryStatusText.text = "Background Battery: Unrestricted (also enable Autostart in App Info on Xiaomi/MIUI)"
            batteryOptBtn.text = "Open App Info (Autostart & Battery)"
        } else {
            batteryStatusText.text = "Background Battery: Restricted (allow Unrestricted so closing app won't kill TKey)"
            batteryOptBtn.text = "Allow Unrestricted Background"
        }

        presetBtn.text = prefs.preset.displayName
        injectionModeBtn.text = prefs.injectionMode.displayName
    }

    private fun isAccessibilityServiceBound(): Boolean {
        val am = getSystemService(ACCESSIBILITY_SERVICE) as? AccessibilityManager ?: return false
        val enabled = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        return enabled.any {
            it.resolveInfo?.serviceInfo?.packageName == packageName &&
                it.resolveInfo?.serviceInfo?.name == TKeyAccessibilityService::class.java.name
        }
    }

    private fun isAccessibilityEnabledInSettings(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        val expected = "$packageName/${TKeyAccessibilityService::class.java.name}"
        val shortExpected = "$packageName/.service.TKeyAccessibilityService"
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) || it.equals(shortExpected, ignoreCase = true) }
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
