package com.example.services

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.example.AssistantApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class AssistantNotificationListenerService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onListenerConnected() {
        super.onListenerConnected()
        RuntimeStateBus.setNotificationListenerConnected(true)
        Log.d(TAG, "Aman Chipher Notification Listener connected.")
    }

    override fun onListenerDisconnected() {
        RuntimeStateBus.setNotificationListenerConnected(false)
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        try {
            if (sbn.packageName == packageName) return
            val notification = sbn.notification ?: return
            if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
            if (sbn.isOngoing) return

            val extras = notification.extras ?: return
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
            val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
            if (title.isBlank() && text.isBlank()) return

            val appName = try {
                val ai = packageManager.getApplicationInfo(sbn.packageName, 0)
                packageManager.getApplicationLabel(ai).toString()
            } catch (_: Exception) {
                sbn.packageName
            }

            scope.launch {
                try {
                    (application as? AssistantApp)?.repository?.logEvent(
                        category = "NOTIFICATION",
                        title = title.ifBlank { appName },
                        detail = text.ifBlank { "Notification from $appName" },
                        sourcePackage = sbn.packageName
                    )
                } catch (e: Exception) {
                    Log.w(TAG, "Failed persisting notification log", e)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Notification handling warning", e)
        }
    }

    override fun onDestroy() {
        RuntimeStateBus.setNotificationListenerConnected(false)
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AmanNotifListener"
    }
}
