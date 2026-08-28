package com.example.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.SanaApplication
import com.example.audio.AudioPlayer
import com.example.wakeword.WakeWordDetector

class SanaWakeWordService : Service() {

    private var wakeWordDetector: WakeWordDetector? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val audioPlayer = AudioPlayer()

    override fun onCreate() {
        super.onCreate()
        acquireWakeLock()
        initWakeWord()
    }

    private fun acquireWakeLock() {
        val powerManager = getSystemService(POWER_SERVICE) as? PowerManager
        wakeLock = powerManager?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "Sana::WakeWordServiceWakeLock"
        )?.apply {
            setReferenceCounted(false)
            acquire(10 * 60 * 1000L) // 10 minutes max per acquisition
        }
    }

    private fun initWakeWord() {
        wakeWordDetector = WakeWordDetector(
            context = this,
            onWakeWord = {
                Log.d("SanaWakeWordService", "Wake word detected in background service!")
                // Play "হ্যাঁ"
                val hyaAudio = audioPlayer.generateHyaWakeWordAudio()
                audioPlayer.playChunk(hyaAudio)

                // Launch Sana UI
                val intent = Intent(this, MainActivity::class.java).apply {
                    action = ACTION_WAKE_ACTIVATION
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                startActivity(intent)
            }
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = createNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        wakeWordDetector?.startListening()
        return START_STICKY
    }

    private fun createNotification(): Notification {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, SanaApplication.CHANNEL_WAKE_WORD)
            .setContentTitle("Sana Assistant")
            .setContentText("Listening for 'Hey Sana'...")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        wakeWordDetector?.stopListening()
        audioPlayer.stop()
        if (wakeLock?.isHeld == true) {
            wakeLock?.release()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val NOTIFICATION_ID = 1001
        const val ACTION_WAKE_ACTIVATION = "com.example.sana.WAKE_ACTIVATION"
    }
}
