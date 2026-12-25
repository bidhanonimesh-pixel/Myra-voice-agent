package com.omnipersona.ai.service

import android.content.Context
import android.os.Build
import android.telecom.TelecomManager

/**
 * Call handling helper (Answer / Ignore incoming calls) via TelecomManager.
 */
object OmniCallService {

    fun answerIncomingCall(context: Context): Boolean {
        val tm = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                tm.acceptRingingCall()
                true
            } else false
        } catch (e: SecurityException) {
            false
        }
    }

    fun endOrIgnoreCall(context: Context): Boolean {
        val tm = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                tm.endCall()
            } else false
        } catch (e: SecurityException) {
            false
        }
    }
}
