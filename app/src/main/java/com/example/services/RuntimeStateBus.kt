package com.example.services

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class RuntimeServiceStatus(
    val foregroundVoiceActive: Boolean = false,
    val screenCaptureActive: Boolean = false,
    val accessibilityConnected: Boolean = false,
    val notificationListenerConnected: Boolean = false,
    val lastCapturedImagePath: String? = null,
    val lastCallStateLabel: String = "Idle",
    val lastAccessibilityWindow: String? = null,
    val captureSequence: Long = 0L
)

object RuntimeStateBus {
    private val _status = MutableStateFlow(RuntimeServiceStatus())
    val status: StateFlow<RuntimeServiceStatus> = _status.asStateFlow()

    fun setForegroundVoiceActive(active: Boolean) {
        _status.value = _status.value.copy(foregroundVoiceActive = active)
    }

    fun setScreenCaptureActive(active: Boolean) {
        _status.value = _status.value.copy(screenCaptureActive = active)
    }

    fun setAccessibilityConnected(connected: Boolean) {
        _status.value = _status.value.copy(accessibilityConnected = connected)
    }

    fun setAccessibilityWindow(pkg: String?) {
        _status.value = _status.value.copy(lastAccessibilityWindow = pkg)
    }

    fun setNotificationListenerConnected(connected: Boolean) {
        _status.value = _status.value.copy(notificationListenerConnected = connected)
    }

    fun setLastCallState(label: String) {
        _status.value = _status.value.copy(lastCallStateLabel = label)
    }

    fun onScreenCaptured(path: String) {
        _status.value = _status.value.copy(
            lastCapturedImagePath = path,
            captureSequence = _status.value.captureSequence + 1L
        )
    }

    fun clearPendingScreenCapture() {
        _status.value = _status.value.copy(lastCapturedImagePath = null)
    }
}
