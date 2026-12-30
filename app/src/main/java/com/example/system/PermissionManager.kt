package com.example.system

import android.Manifest
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.services.AssistantAccessibilityService
import com.example.services.AssistantNotificationListenerService

enum class PermissionCategory(val label: String) {
    CORE_VOICE("Core & Voice"),
    PHONE_CONTACTS("Phone & Contacts"),
    SYSTEM_SERVICES("System Services"),
    POWER_NETWORK("Power & Network")
}

enum class PermissionActionType {
    RUNTIME,
    ACCESSIBILITY_SETTINGS,
    NOTIFICATION_LISTENER_SETTINGS,
    BATTERY_OPTIMIZATION,
    APP_DETAILS,
    SCREEN_CAPTURE_CONSENT,
    NORMAL_AUTO
}

data class PermissionStatusItem(
    val id: String,
    val title: String,
    val manifestName: String,
    val description: String,
    val category: PermissionCategory,
    val isGranted: Boolean,
    val actionType: PermissionActionType,
    val runtimePermission: String? = null
)

object PermissionManager {

    private const val TAG = "PermissionManager"

    fun loadAllPermissions(context: Context): List<PermissionStatusItem> {
        val items = mutableListOf<PermissionStatusItem>()

        // Core & Voice
        items += runtimeItem(
            context = context,
            id = "record_audio",
            title = "Microphone Access",
            manifestName = "RECORD_AUDIO",
            description = "Voice commands and live listening core.",
            category = PermissionCategory.CORE_VOICE,
            permission = Manifest.permission.RECORD_AUDIO
        )
        items += normalItem(
            context = context,
            id = "modify_audio",
            title = "Modify Audio Settings",
            manifestName = "MODIFY_AUDIO_SETTINGS",
            description = "Controls speaker routing and voice playback.",
            category = PermissionCategory.CORE_VOICE,
            permission = Manifest.permission.MODIFY_AUDIO_SETTINGS
        )
        items += if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runtimeItem(
                context = context,
                id = "post_notifications",
                title = "Post Notifications",
                manifestName = "POST_NOTIFICATIONS",
                description = "Shows foreground service and assistant alerts.",
                category = PermissionCategory.CORE_VOICE,
                permission = Manifest.permission.POST_NOTIFICATIONS
            )
        } else {
            PermissionStatusItem(
                id = "post_notifications",
                title = "Post Notifications",
                manifestName = "POST_NOTIFICATIONS",
                description = "Automatically granted below Android 13.",
                category = PermissionCategory.CORE_VOICE,
                isGranted = true,
                actionType = PermissionActionType.NORMAL_AUTO
            )
        }
        items += PermissionStatusItem(
            id = "fgs_microphone",
            title = "Foreground Voice Service",
            manifestName = "FOREGROUND_SERVICE_MICROPHONE",
            description = "Allows active microphone session while multitasking.",
            category = PermissionCategory.CORE_VOICE,
            isGranted = isGranted(context, Manifest.permission.RECORD_AUDIO),
            actionType = if (isGranted(context, Manifest.permission.RECORD_AUDIO)) {
                PermissionActionType.NORMAL_AUTO
            } else {
                PermissionActionType.RUNTIME
            },
            runtimePermission = Manifest.permission.RECORD_AUDIO
        )

        // Phone & Contacts
        items += runtimeItem(
            context = context,
            id = "call_phone",
            title = "Direct Calling",
            manifestName = "CALL_PHONE",
            description = "Places phone calls on your voice command.",
            category = PermissionCategory.PHONE_CONTACTS,
            permission = Manifest.permission.CALL_PHONE
        )
        items += runtimeItem(
            context = context,
            id = "read_phone_state",
            title = "Phone State Listener",
            manifestName = "READ_PHONE_STATE",
            description = "Tracks incoming, active, and ended calls.",
            category = PermissionCategory.PHONE_CONTACTS,
            permission = Manifest.permission.READ_PHONE_STATE
        )
        items += runtimeItem(
            context = context,
            id = "read_call_log",
            title = "Call Log Access",
            manifestName = "READ_CALL_LOG",
            description = "Displays caller details in call state events.",
            category = PermissionCategory.PHONE_CONTACTS,
            permission = Manifest.permission.READ_CALL_LOG
        )
        items += runtimeItem(
            context = context,
            id = "read_contacts",
            title = "Contacts Lookup",
            manifestName = "READ_CONTACTS",
            description = "Finds contact numbers when calling by name.",
            category = PermissionCategory.PHONE_CONTACTS,
            permission = Manifest.permission.READ_CONTACTS
        )

        // System Services
        items += PermissionStatusItem(
            id = "accessibility",
            title = "Aman Chipher Accessibility",
            manifestName = "BIND_ACCESSIBILITY_SERVICE",
            description = "Opt-in helper for global Back/Home/Recents actions.",
            category = PermissionCategory.SYSTEM_SERVICES,
            isGranted = isAccessibilityServiceEnabled(context),
            actionType = PermissionActionType.ACCESSIBILITY_SETTINGS
        )
        items += PermissionStatusItem(
            id = "notif_listener",
            title = "Aman Chipher Notification Access",
            manifestName = "BIND_NOTIFICATION_LISTENER_SERVICE",
            description = "Reads & logs incoming alerts for your summary.",
            category = PermissionCategory.SYSTEM_SERVICES,
            isGranted = isNotificationListenerEnabled(context),
            actionType = PermissionActionType.NOTIFICATION_LISTENER_SETTINGS
        )
        items += PermissionStatusItem(
            id = "media_projection",
            title = "Screen Context Capture",
            manifestName = "FOREGROUND_SERVICE_MEDIA_PROJECTION",
            description = "On-demand snapshot sent to Gemini vision.",
            category = PermissionCategory.SYSTEM_SERVICES,
            isGranted = false,
            actionType = PermissionActionType.SCREEN_CAPTURE_CONSENT
        )

        // Power & Network
        items += PermissionStatusItem(
            id = "battery_opt",
            title = "Unrestricted Battery",
            manifestName = "REQUEST_IGNORE_BATTERY_OPTIMIZATIONS",
            description = "Prevents OS from sleeping active voice service.",
            category = PermissionCategory.POWER_NETWORK,
            isGranted = isIgnoringBatteryOptimizations(context),
            actionType = PermissionActionType.BATTERY_OPTIMIZATION
        )
        items += normalItem(
            context = context,
            id = "foreground_service",
            title = "Foreground Service",
            manifestName = "FOREGROUND_SERVICE",
            description = "Core background execution privilege.",
            category = PermissionCategory.POWER_NETWORK,
            permission = Manifest.permission.FOREGROUND_SERVICE
        )
        items += normalItem(
            context = context,
            id = "wake_lock",
            title = "CPU Wake Lock",
            manifestName = "WAKE_LOCK",
            description = "Keeps active command processing responsive.",
            category = PermissionCategory.POWER_NETWORK,
            permission = Manifest.permission.WAKE_LOCK
        )
        items += normalItem(
            context = context,
            id = "internet",
            title = "Internet Access",
            manifestName = "INTERNET",
            description = "Connects to Firebase AI Logic (Gemini).",
            category = PermissionCategory.POWER_NETWORK,
            permission = Manifest.permission.INTERNET
        )
        items += normalItem(
            context = context,
            id = "access_network",
            title = "Network State",
            manifestName = "ACCESS_NETWORK_STATE",
            description = "Detects online/offline connectivity status.",
            category = PermissionCategory.POWER_NETWORK,
            permission = Manifest.permission.ACCESS_NETWORK_STATE
        )
        items += normalItem(
            context = context,
            id = "access_wifi",
            title = "Read Wi-Fi State",
            manifestName = "ACCESS_WIFI_STATE",
            description = "Reads Wi-Fi connection status.",
            category = PermissionCategory.POWER_NETWORK,
            permission = Manifest.permission.ACCESS_WIFI_STATE
        )
        items += normalItem(
            context = context,
            id = "change_wifi",
            title = "Change Wi-Fi State",
            manifestName = "CHANGE_WIFI_STATE",
            description = "Opens Wi-Fi controls / panel on Android 10+.",
            category = PermissionCategory.POWER_NETWORK,
            permission = Manifest.permission.CHANGE_WIFI_STATE
        )

        return items
    }

    fun isGranted(context: Context, permission: String): Boolean {
        return try {
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        } catch (_: Exception) {
            false
        }
    }

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        return try {
            val expected = ComponentName(context, AssistantAccessibilityService::class.java).flattenToString()
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            enabled.split(':').any { it.equals(expected, ignoreCase = true) } ||
                AssistantAccessibilityService.instance != null
        } catch (_: Exception) {
            false
        }
    }

    fun isNotificationListenerEnabled(context: Context): Boolean {
        return try {
            val expected = ComponentName(context, AssistantNotificationListenerService::class.java).flattenToString()
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            enabled.split(':').any { it.equals(expected, ignoreCase = true) }
        } catch (_: Exception) {
            false
        }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        return try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
            pm.isIgnoringBatteryOptimizations(context.packageName)
        } catch (_: Exception) {
            false
        }
    }

    @SuppressLint("BatteryLife")
    fun openSpecialSetting(context: Context, type: PermissionActionType): Boolean {
        val intent = when (type) {
            PermissionActionType.ACCESSIBILITY_SETTINGS ->
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            PermissionActionType.NOTIFICATION_LISTENER_SETTINGS ->
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            PermissionActionType.BATTERY_OPTIMIZATION ->
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
            PermissionActionType.APP_DETAILS ->
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
            else -> return false
        }
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Primary setting intent failed, falling back to app details", e)
            try {
                val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    private fun runtimeItem(
        context: Context,
        id: String,
        title: String,
        manifestName: String,
        description: String,
        category: PermissionCategory,
        permission: String
    ) = PermissionStatusItem(
        id = id,
        title = title,
        manifestName = manifestName,
        description = description,
        category = category,
        isGranted = isGranted(context, permission),
        actionType = PermissionActionType.RUNTIME,
        runtimePermission = permission
    )

    private fun normalItem(
        context: Context,
        id: String,
        title: String,
        manifestName: String,
        description: String,
        category: PermissionCategory,
        permission: String
    ) = PermissionStatusItem(
        id = id,
        title = title,
        manifestName = manifestName,
        description = description,
        category = category,
        isGranted = isGranted(context, permission),
        actionType = PermissionActionType.NORMAL_AUTO
    )
}
