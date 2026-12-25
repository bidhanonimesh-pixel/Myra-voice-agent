package com.omnipersona.ai

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.provider.Settings.Secure
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.omnipersona.ai.service.FloatingOrbOverlayService
import com.omnipersona.ai.service.LiveVoiceForegroundService

class MainActivity : AppCompatActivity() {

    private lateinit var voiceStatus: TextView
    private lateinit var voiceDetails: TextView
    private lateinit var voiceButton: MaterialButton
    private lateinit var overlayStatus: TextView
    private lateinit var accessibilityStatus: TextView
    private var voiceEnabled = false

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results[Manifest.permission.RECORD_AUDIO] == true) {
            startLiveVoiceService()
        } else {
            voiceStatus.setText(R.string.microphone_permission_needed)
            voiceDetails.setText(R.string.microphone_permission_explanation)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        voiceStatus = findViewById(R.id.voiceStatus)
        voiceDetails = findViewById(R.id.voiceDetails)
        voiceButton = findViewById(R.id.voiceButton)
        overlayStatus = findViewById(R.id.overlayStatus)
        accessibilityStatus = findViewById(R.id.accessibilityStatus)
        voiceEnabled = LiveVoiceForegroundService.isMasterSwitchOn

        voiceButton.setOnClickListener {
            if (voiceEnabled) {
                stopLiveVoiceService()
            } else {
                requestVoicePermissions()
            }
        }
        findViewById<MaterialButton>(R.id.overlayButton).setOnClickListener {
            openOverlaySettingsOrStartService()
        }
        findViewById<MaterialButton>(R.id.accessibilityButton).setOnClickListener {
            openAccessibilitySettings()
        }
        findViewById<MaterialButton>(R.id.keyboardButton).setOnClickListener {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }
    }

    override fun onResume() {
        super.onResume()
        voiceEnabled = LiveVoiceForegroundService.isMasterSwitchOn
        updateDashboard()
    }

    private fun requestVoicePermissions() {
        val permissions = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        permissionLauncher.launch(permissions.toTypedArray())
    }

    private fun openOverlaySettingsOrStartService() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
        } else {
            startService(Intent(this, FloatingOrbOverlayService::class.java))
        }
    }

    private fun openAccessibilitySettings() {
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    private fun startLiveVoiceService() {
        val voiceIntent = Intent(this, LiveVoiceForegroundService::class.java).apply {
            action = LiveVoiceForegroundService.ACTION_START
        }
        ContextCompat.startForegroundService(this, voiceIntent)
        voiceEnabled = true
        updateDashboard()

        if (Settings.canDrawOverlays(this)) {
            startService(Intent(this, FloatingOrbOverlayService::class.java))
        }
    }

    private fun stopLiveVoiceService() {
        stopService(Intent(this, LiveVoiceForegroundService::class.java))
        stopService(Intent(this, FloatingOrbOverlayService::class.java))
        voiceEnabled = false
        updateDashboard()
    }

    private fun updateDashboard() {
        voiceStatus.setText(
            if (voiceEnabled) R.string.voice_status_active else R.string.voice_status_inactive
        )
        voiceDetails.setText(
            if (voiceEnabled) R.string.voice_details_active else R.string.voice_details_inactive
        )
        voiceButton.setText(
            if (voiceEnabled) R.string.stop_listening else R.string.start_listening
        )
        overlayStatus.setText(
            if (Settings.canDrawOverlays(this)) R.string.status_access_granted
            else R.string.status_setup_needed
        )
        accessibilityStatus.setText(
            if (isAccessibilityServiceEnabled()) R.string.status_access_granted
            else R.string.status_setup_needed
        )
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val enabledServices = Secure.getString(
            contentResolver,
            Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty()
        val serviceName = ComponentName(this, com.omnipersona.ai.service.OmniAccessibilityService::class.java)
            .flattenToString()
        return enabledServices.split(':').any { it.equals(serviceName, ignoreCase = true) }
    }
}
