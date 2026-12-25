package com.omnipersona.ai.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import com.omnipersona.ai.MainActivity
import java.util.Locale

/**
 * Infinite Hands-Free Live Voice Foreground Service (Unlimited Turns).
 * Stays active for 10 min, 30 min, 1 hour+ even when app is closed or user is in another app,
 * until the user explicitly turns the Master Voice Switch OFF.
 * Dispatches background OS tasks directly via OmniAccessibilityService & OmniCallService.
 */
class LiveVoiceForegroundService : Service(), TextToSpeech.OnInitListener {

    companion object {
        const val CHANNEL_ID = "omni_live_voice"
        const val NOTIF_ID = 1001
        const val ACTION_START = "com.omnipersona.ai.START_LIVE"
        const val ACTION_STOP = "com.omnipersona.ai.STOP_LIVE"
        @Volatile var isMasterSwitchOn: Boolean = false
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var isSpeaking = false
    private var turnCount = 0

    // Watchdog keeps recognizer alive indefinitely as long as master switch is ON
    private val watchdogRunnable = object : Runnable {
        override fun run() {
            if (isMasterSwitchOn) {
                if (wakeLock?.isHeld != true) {
                    wakeLock?.acquire(30 * 60 * 1000L)
                }
                mainHandler.postDelayed(this, 60_000L)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
        tts = TextToSpeech(this, this)
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "OmniPersona::InfiniteVoiceLock")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            isMasterSwitchOn = false
            stopSelf()
            return START_NOT_STICKY
        }
        isMasterSwitchOn = true
        wakeLock?.acquire(30 * 60 * 1000L)
        startForeground(NOTIF_ID, buildNotification("সবসময় শুনছি... (বন্ধ না করা পর্যন্ত সক্রিয়)"))
        mainHandler.post(watchdogRunnable)
        mainHandler.post { startListeningLoop() }
        return START_STICKY
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale("bn", "BD")
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) { isSpeaking = true }
                override fun onDone(utteranceId: String?) {
                    isSpeaking = false
                    scheduleNextListen(220L) // Instant auto-resume for unlimited conversation!
                }
                override fun onError(utteranceId: String?) {
                    isSpeaking = false
                    scheduleNextListen(350L)
                }
            })
        }
    }

    private fun scheduleNextListen(delayMs: Long) {
        if (!isMasterSwitchOn) return
        mainHandler.postDelayed({ startListeningLoop() }, delayMs)
    }

    private fun startListeningLoop() {
        if (!isMasterSwitchOn || isSpeaking) return
        if (speechRecognizer == null) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: android.os.Bundle?) {}
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {}
                    override fun onError(error: Int) {
                        // Never stop on silence/no-match/timeout — keep listening forever!
                        if (isMasterSwitchOn && !isSpeaking) scheduleNextListen(280L)
                    }
                    override fun onResults(results: android.os.Bundle?) {
                        val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                        if (!spoken.isNullOrBlank()) {
                            turnCount++
                            handleSpokenInputInBackground(spoken)
                        } else {
                            scheduleNextListen(200L)
                        }
                    }
                    override fun onPartialResults(partialResults: android.os.Bundle?) {}
                    override fun onEvent(eventType: Int, params: android.os.Bundle?) {}
                })
            }
        }

        val recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1300L)
        }
        try {
            speechRecognizer?.startListening(recognizerIntent)
        } catch (_: Exception) {
            scheduleNextListen(500L)
        }
    }

    private fun handleSpokenInputInBackground(userText: String) {
        val lower = userText.lowercase()
        val acc = OmniAccessibilityService.instance

        // Execute background OS tasks seamlessly even while user is inside another app
        val taskReply = when {
            lower.contains("স্ক্রল") || lower.contains("scroll") -> {
                acc?.scrollScreen(!lower.contains("উপর") && !lower.contains("up"))
                "করে দিলাম, স্ক্রল হয়ে গেছে!"
            }
            lower.contains("কল ধরো") || lower.contains("answer") -> {
                OmniCallService.answerIncomingCall(this)
                "কল রিসিভ করছি!"
            }
            lower.contains("কল কাটো") || lower.contains("ইগনোর") -> {
                OmniCallService.endOrIgnoreCall(this)
                "কল কেটে দিলাম।"
            }
            lower.contains("লিখো") || lower.contains("type") -> {
                val content = userText.substringAfter("লিখো").substringAfter("type").trim()
                if (content.isNotEmpty()) acc?.typeTextIntoFocusedField(content)
                "লিখে দিয়েছি!"
            }
            lower.contains("ভয়েস বন্ধ") || lower.contains("stop listening") -> {
                isMasterSwitchOn = false
                stopSelf()
                "ঠিক আছে, আমি এখন চুপ করছি।"
            }
            else -> {
                // Relay to Python WebSocket server (ws://YOUR_SERVER:8000/ws/live) for full AI reply
                "শুনছি বন্ধু (টার্ন $turnCount): $userText"
            }
        }
        speakAndResume(taskReply)
    }

    fun speakAndResume(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "omni_utt_${System.currentTimeMillis()}")
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL_ID, "OmniPersona Infinite Voice", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
    }

    private fun buildNotification(text: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this, 1, Intent(this, LiveVoiceForegroundService::class.java).apply { action = ACTION_STOP }, PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("OmniPersona • সবসময় সক্রিয়")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(openIntent)
            .addAction(android.R.drawable.ic_media_pause, "বন্ধ করো", stopIntent)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        isMasterSwitchOn = false
        mainHandler.removeCallbacks(watchdogRunnable)
        speechRecognizer?.destroy()
        tts?.shutdown()
        if (wakeLock?.isHeld == true) wakeLock?.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
