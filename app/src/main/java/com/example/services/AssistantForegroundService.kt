package com.example.services

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.AssistantApp
import com.example.MainActivity
import com.example.R

class AssistantForegroundService : Service() {

    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopGracefully()
            return START_NOT_STICKY
        }

        val hasMic = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasMic) {
            Log.w(TAG, "RECORD_AUDIO not granted; refusing to start microphone foreground service.")
            RuntimeStateBus.setForegroundVoiceActive(false)
            stopSelf()
            return START_NOT_STICKY
        }

        try {
            val notification = buildNotification()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            acquireWakeLock()
            RuntimeStateBus.setForegroundVoiceActive(true)
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException starting microphone foreground service", e)
            RuntimeStateBus.setForegroundVoiceActive(false)
            stopSelf()
        } catch (e: Exception) {
            Log.e(TAG, "Error starting foreground service", e)
            RuntimeStateBus.setForegroundVoiceActive(false)
            stopSelf()
        }

        return START_STICKY
    }

    private fun acquireWakeLock() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            if (wakeLock?.isHeld == true) return
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AmanChipher:VoiceCore").apply {
                setReferenceCounted(false)
                acquire(30 * 60 * 1000L) // Safe 30-min cap
            }
        } catch (e: Exception) {
            Log.w(TAG, "WakeLock acquisition skipped", e)
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (e: Exception) {
            Log.w(TAG, "WakeLock release warning", e)
        } finally {
            wakeLock = null
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            10,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, AssistantForegroundService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            11,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, AssistantApp.CHANNEL_VOICE_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Aman Chipher Active")
            .setContentText("Voice core standby • Admin controlled")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPending)
            .addAction(0, "Stop", stopPending)
            .build()
    }

    private fun stopGracefully() {
        releaseWakeLock()
        RuntimeStateBus.setForegroundVoiceActive(false)
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (e: Exception) {
            Log.w(TAG, "stopForeground warning", e)
        }
        stopSelf()
    }

    override fun onDestroy() {
        releaseWakeLock()
        RuntimeStateBus.setForegroundVoiceActive(false)
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AssistantFgService"
        private const val NOTIFICATION_ID = 7001
        const val ACTION_START = "com.example.action.VOICE_START"
        const val ACTION_STOP = "com.example.action.VOICE_STOP"

        fun start(context: Context): Boolean {
            return try {
                val intent = Intent(context, AssistantForegroundService::class.java).apply {
                    action = ACTION_START
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                true
            } catch (e: Exception) {
                Log.e(TAG, "Failed to launch AssistantForegroundService", e)
                false
            }
        }

        fun stop(context: Context) {
            try {
                val intent = Intent(context, AssistantForegroundService::class.java).apply {
                    action = ACTION_STOP
                }
                context.startService(intent)
            } catch (e: Exception) {
                Log.w(TAG, "Failed stopping service via intent", e)
            }
        }
    }
}
