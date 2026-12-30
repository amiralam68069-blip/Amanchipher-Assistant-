package com.example.services

import android.accessibilityservice.AccessibilityService
import android.util.Log
import android.view.accessibility.AccessibilityEvent

class AssistantAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        RuntimeStateBus.setAccessibilityConnected(true)
        Log.d(TAG, "Aman Chipher Accessibility connected.")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        try {
            val pkg = event?.packageName?.toString()
            if (!pkg.isNullOrBlank()) {
                RuntimeStateBus.setAccessibilityWindow(pkg)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Accessibility event handling warning", e)
        }
    }

    override fun onInterrupt() {
        Log.w(TAG, "Aman Chipher Accessibility interrupted.")
    }

    override fun onDestroy() {
        if (instance === this) {
            instance = null
        }
        RuntimeStateBus.setAccessibilityConnected(false)
        super.onDestroy()
    }

    fun triggerGlobalBack(): Boolean = safeGlobalAction(GLOBAL_ACTION_BACK)
    fun triggerGlobalHome(): Boolean = safeGlobalAction(GLOBAL_ACTION_HOME)
    fun triggerGlobalRecents(): Boolean = safeGlobalAction(GLOBAL_ACTION_RECENTS)
    fun triggerGlobalNotifications(): Boolean = safeGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)

    private fun safeGlobalAction(action: Int): Boolean {
        return try {
            performGlobalAction(action)
        } catch (e: Exception) {
            Log.e(TAG, "Global action $action failed", e)
            false
        }
    }

    companion object {
        private const val TAG = "AmanAccessibility"

        @Volatile
        var instance: AssistantAccessibilityService? = null
            private set
    }
}
