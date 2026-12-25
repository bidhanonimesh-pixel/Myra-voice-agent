package com.omnipersona.ai.service

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.View
import android.view.WindowManager

/**
 * Always-on Floating AI Orb drawn over other apps (SYSTEM_ALERT_WINDOW).
 * User can talk hands-free while browsing WhatsApp, YouTube, or any other app.
 */
class FloatingOrbOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var orbView: View? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val orb = View(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#EC4899"), Color.parseColor("#8B5CF6"), Color.parseColor("#06B6D4"))
            ).apply {
                shape = GradientDrawable.OVAL
                setStroke(5, Color.WHITE)
            }
            alpha = 0.92f
        }

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else WindowManager.LayoutParams.TYPE_PHONE

        val params = WindowManager.LayoutParams(
            130, 130, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 28
            y = 280
        }

        windowManager?.addView(orb, params)
        orbView = orb
    }

    override fun onDestroy() {
        orbView?.let { windowManager?.removeView(it) }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
