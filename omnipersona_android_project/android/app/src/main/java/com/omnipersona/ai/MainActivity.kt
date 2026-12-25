package com.omnipersona.ai

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.omnipersona.ai.service.FloatingOrbOverlayService
import com.omnipersona.ai.service.LiveVoiceForegroundService

/**
 * OmniPersona AI Main Entry Point (Kotlin)
 * Requests runtime + special OS permissions and launches always-on Live Voice & Floating Orb.
 */
class MainActivity : AppCompatActivity() {

    private val runtimePermissions = buildList {
        add(Manifest.permission.RECORD_AUDIO)
        add(Manifest.permission.READ_PHONE_STATE)
        add(Manifest.permission.ANSWER_PHONE_CALLS)
        add(Manifest.permission.CALL_PHONE)
        add(Manifest.permission.SEND_SMS)
        add(Manifest.permission.READ_CONTACTS)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
            add(Manifest.permission.READ_MEDIA_IMAGES)
        }
    }.toTypedArray()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results[Manifest.permission.RECORD_AUDIO] == true) {
            startLiveVoiceService()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestAllOmniPermissions()
    }

    fun requestAllOmniPermissions() {
        permissionLauncher.launch(runtimePermissions)
        if (!Settings.canDrawOverlays(this)) {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
        }
    }

    fun openAccessibilitySettings() {
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    fun startLiveVoiceService() {
        val voiceIntent = Intent(this, LiveVoiceForegroundService::class.java).apply {
            action = LiveVoiceForegroundService.ACTION_START
        }
        ContextCompat.startForegroundService(this, voiceIntent)

        if (Settings.canDrawOverlays(this)) {
            startService(Intent(this, FloatingOrbOverlayService::class.java))
        }
    }

    fun stopLiveVoiceService() {
        stopService(Intent(this, LiveVoiceForegroundService::class.java))
        stopService(Intent(this, FloatingOrbOverlayService::class.java))
    }
}
