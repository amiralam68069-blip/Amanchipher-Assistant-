package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.util.Log
import com.example.data.AppDatabase
import com.example.data.AssistantRepository

class AssistantApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val repository: AssistantRepository by lazy { AssistantRepository(database) }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        // Note: Firebase App Check is intentionally initialized in MainActivity.onCreate() with launch intent.
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val manager = getSystemService(NotificationManager::class.java) ?: return
                val voiceChannel = NotificationChannel(
                    CHANNEL_VOICE_ID,
                    getString(R.string.channel_voice_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = getString(R.string.channel_voice_desc)
                    setShowBadge(false)
                }
                val screenChannel = NotificationChannel(
                    CHANNEL_SCREEN_ID,
                    getString(R.string.channel_screen_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = getString(R.string.channel_screen_desc)
                    setShowBadge(false)
                }
                manager.createNotificationChannel(voiceChannel)
                manager.createNotificationChannel(screenChannel)
            } catch (e: Exception) {
                Log.e(TAG, "Failed creating notification channels", e)
            }
        }
    }

    companion object {
        private const val TAG = "AssistantApp"
        const val CHANNEL_VOICE_ID = "aman_chipher_voice_channel"
        const val CHANNEL_SCREEN_ID = "aman_chipher_screen_channel"
    }
}
