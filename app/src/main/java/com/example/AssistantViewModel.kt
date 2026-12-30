package com.example

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiAssistantEngine
import com.example.data.ActivityEventEntity
import com.example.data.AdminSettingsEntity
import com.example.data.ChatMessageEntity
import com.example.services.AssistantAccessibilityService
import com.example.services.AssistantForegroundService
import com.example.services.RuntimeServiceStatus
import com.example.services.RuntimeStateBus
import com.example.system.DeviceActionBridge
import com.example.system.PermissionActionType
import com.example.system.PermissionManager
import com.example.system.PermissionStatusItem
import com.example.system.VoiceController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ActivityFilter(val label: String) {
    ALL("All"),
    NOTIFICATION("Alerts"),
    CALL("Calls"),
    ACTION("Actions"),
    SCREEN("Screens")
}

sealed interface CoreState {
    data object Idle : CoreState
    data object Listening : CoreState
    data object Thinking : CoreState
    data object Speaking : CoreState
    data class Error(val message: String) : CoreState
}

class AssistantViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as AssistantApp
    private val repository = app.repository
    private val aiEngine = GeminiAssistantEngine()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _attachedImagePath = MutableStateFlow<String?>(null)
    val attachedImagePath: StateFlow<String?> = _attachedImagePath.asStateFlow()

    private val _permissions = MutableStateFlow<List<PermissionStatusItem>>(emptyList())
    val permissions: StateFlow<List<PermissionStatusItem>> = _permissions.asStateFlow()

    private val _activityFilter = MutableStateFlow(ActivityFilter.ALL)
    val activityFilter: StateFlow<ActivityFilter> = _activityFilter.asStateFlow()

    private val _activityQuery = MutableStateFlow("")
    val activityQuery: StateFlow<String> = _activityQuery.asStateFlow()

    private val _isAdminUnlocked = MutableStateFlow(true)
    val isAdminUnlocked: StateFlow<Boolean> = _isAdminUnlocked.asStateFlow()

    private val _networkOnline = MutableStateFlow(true)
    val networkOnline: StateFlow<Boolean> = _networkOnline.asStateFlow()

    val runtimeStatus: StateFlow<RuntimeServiceStatus> = RuntimeStateBus.status

    val adminSettings: StateFlow<AdminSettingsEntity> = repository.adminSettings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AdminSettingsEntity()
    )

    val messages: StateFlow<List<ChatMessageEntity>> = repository.messages.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val filteredEvents: StateFlow<List<ActivityEventEntity>> = combine(
        repository.events,
        _activityFilter,
        _activityQuery
    ) { events, filter, query ->
        val byCat = if (filter == ActivityFilter.ALL) events else events.filter { it.category == filter.name }
        if (query.isBlank()) byCat else {
            val q = query.trim().lowercase()
            byCat.filter {
                it.title.lowercase().contains(q) ||
                    it.detail.lowercase().contains(q) ||
                    it.sourcePackage.orEmpty().lowercase().contains(q)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val voiceController = VoiceController(
        context = app,
        onTranscriptReady = { spoken ->
            sendCommand(spoken, fromVoice = true)
        },
        onVoiceError = { err ->
            showBanner(err)
        }
    )

    val coreState: StateFlow<CoreState> = combine(
        voiceController.isListening,
        _isGenerating,
        voiceController.isSpeaking
    ) { listening, thinking, speaking ->
        when {
            listening -> CoreState.Listening
            thinking -> CoreState.Thinking
            speaking -> CoreState.Speaking
            else -> CoreState.Idle
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CoreState.Idle
    )

    init {
        refreshSystemStatus()
        viewModelScope.launch {
            val settings = repository.getAdminSettings()
            if (!settings.adminPin.isNullOrBlank()) {
                _isAdminUnlocked.value = false
            }
        }
        viewModelScope.launch {
            RuntimeStateBus.status.collect { rt ->
                val captured = rt.lastCapturedImagePath
                if (!captured.isNullOrBlank()) {
                    _attachedImagePath.value = captured
                    RuntimeStateBus.clearPendingScreenCapture()
                    showBanner("Screen snapshot attached — tap Send or ask a question!")
                }
            }
        }
    }

    fun refreshSystemStatus() {
        _permissions.value = PermissionManager.loadAllPermissions(app)
        _networkOnline.value = DeviceActionBridge.isNetworkOnline(app)
    }

    fun showBanner(message: String) {
        _statusBanner.value = message
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    fun setActivityFilter(filter: ActivityFilter) {
        _activityFilter.value = filter
    }

    fun setActivityQuery(query: String) {
        _activityQuery.value = query
    }

    fun toggleVoiceListening() {
        if (voiceController.isListening.value) {
            voiceController.stopListening()
        } else {
            voiceController.startListening(adminSettings.value.language)
        }
    }

    fun stopSpeaking() {
        voiceController.stopSpeaking()
    }

    fun speakMessage(text: String) {
        voiceController.speak(text, adminSettings.value.language)
    }

    fun attachImageFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val bmp = DeviceActionBridge.loadSafeBitmapFromUri(app, uri)
            if (bmp == null) {
                showBanner("Could not load selected image.")
                return@launch
            }
            val savedPath = DeviceActionBridge.cacheBitmap(app, bmp)
            bmp.recycle()
            if (savedPath != null) {
                _attachedImagePath.value = savedPath
                showBanner("Image attached for Gemini analysis.")
            } else {
                showBanner("Could not prepare attached image.")
            }
        }
    }

    fun clearAttachedImage() {
        _attachedImagePath.value = null
    }

    fun requestScreenCapture() {
        val launched = ScreenCaptureActivity.launch(app)
        if (!launched) {
            showBanner("Screen capture permission dialog is unavailable on this device.")
        }
    }

    fun toggleForegroundVoiceService() {
        if (runtimeStatus.value.foregroundVoiceActive) {
            AssistantForegroundService.stop(app)
            showBanner("Foreground voice service stopped.")
        } else {
            if (!PermissionManager.isGranted(app, android.Manifest.permission.RECORD_AUDIO)) {
                showBanner("Grant Microphone Access first to run the voice service.")
                return
            }
            val ok = AssistantForegroundService.start(app)
            showBanner(
                if (ok) "Aman Chipher Voice Core service started."
                else "Unable to start foreground service right now."
            )
        }
        refreshSystemStatus()
    }

    fun openSpecialPermission(type: PermissionActionType) {
        if (type == PermissionActionType.SCREEN_CAPTURE_CONSENT) {
            requestScreenCapture()
            return
        }
        val opened = PermissionManager.openSpecialSetting(app, type)
        if (!opened) {
            showBanner("Could not open system settings screen.")
        }
    }

    fun launchBridgeApp(pkg: String, label: String, fallbackUrl: String? = null) {
        val ok = DeviceActionBridge.launchApp(app, pkg, fallbackUrl)
        viewModelScope.launch {
            repository.logEvent(
                category = "ACTION",
                title = "Launch $label",
                detail = if (ok) "Opened $label successfully." else "$label not installed.",
                sourcePackage = pkg
            )
        }
        showBanner(if (ok) "Opening $label..." else "$label is not installed on this device.")
    }

    fun openTtsSettings() {
        val ok = DeviceActionBridge.openTtsSettings(app)
        if (!ok) showBanner("TTS settings unavailable.")
    }

    fun performAccessibilityAction(action: String) {
        val svc = AssistantAccessibilityService.instance
        if (svc == null) {
            showBanner("Enable Aman Chipher Accessibility in Admin first.")
            return
        }
        val ok = when (action) {
            "back" -> svc.triggerGlobalBack()
            "home" -> svc.triggerGlobalHome()
            "recents" -> svc.triggerGlobalRecents()
            "notifications" -> svc.triggerGlobalNotifications()
            else -> false
        }
        showBanner(if (ok) "Executed global $action action." else "Global $action action declined by OS.")
    }

    fun sendCommand(rawInput: String, fromVoice: Boolean = false) {
        val prompt = rawInput.trim()
        val imagePath = _attachedImagePath.value
        if (prompt.isBlank() && imagePath == null) return
        if (_isGenerating.value) return

        _attachedImagePath.value = null
        val displayText = prompt.ifBlank { "Analyze this screenshot" }

        viewModelScope.launch {
            val settings = repository.getAdminSettings()
            repository.addMessage(
                role = "user",
                content = displayText,
                imagePath = imagePath
            )

            // Check instant local device command router when no image is attached
            if (imagePath == null) {
                val handledReply = tryLocalCommand(displayText, settings)
                if (handledReply != null) {
                    repository.addMessage(
                        role = "assistant",
                        content = handledReply,
                        modelUsed = "local-core"
                    )
                    if (settings.speakReplies || fromVoice) {
                        voiceController.speak(handledReply, settings.language)
                    }
                    return@launch
                }
            }

            _isGenerating.value = true
            val placeholderId = repository.addMessage(
                role = "assistant",
                content = "",
                modelUsed = "gemini-4-hydrogen"
            )

            try {
                val history = repository.getRecentMessages(14).filter { it.id != placeholderId }
                val bitmap: Bitmap? = imagePath?.let { path ->
                    withContext(Dispatchers.IO) { DeviceActionBridge.loadSafeBitmapFromPath(path) }
                }
                val result = try {
                    aiEngine.streamReply(
                        prompt = displayText,
                        bitmap = bitmap,
                        history = history,
                        settings = settings,
                        onPartialText = { partial, modelUsed ->
                            viewModelScope.launch {
                                repository.updateMessage(placeholderId, partial, modelUsed, false)
                            }
                        }
                    )
                } finally {
                    bitmap?.recycle()
                }

                if (result.text.isNotBlank()) {
                    repository.updateMessage(placeholderId, result.text, result.modelUsed, false)
                    if (settings.speakReplies || fromVoice) {
                        voiceController.speak(result.text, settings.language)
                    }
                } else {
                    repository.updateMessage(
                        placeholderId,
                        "Gemini returned an empty response. Please try again.",
                        result.modelUsed,
                        true
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI request timed out", e)
                repository.updateMessage(
                    placeholderId,
                    "Request timed out. Check your internet connection and tap Retry.",
                    null,
                    true
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed", e)
                val friendly = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Could not reach Aman Chipher AI core right now."
                repository.updateMessage(placeholderId, friendly, null, true)
            } finally {
                _isGenerating.value = false
            }
        }
    }

    private suspend fun tryLocalCommand(command: String, settings: AdminSettingsEntity): String? {
        val lower = command.lowercase()
        val admin = settings.ownerName

        if ("open youtube" in lower || "launch youtube" in lower || lower == "youtube") {
            val ok = DeviceActionBridge.launchApp(app, DeviceActionBridge.PKG_YOUTUBE, "https://www.youtube.com")
            repository.logEvent("ACTION", "Open YouTube", if (ok) "Launched YouTube" else "YouTube missing", DeviceActionBridge.PKG_YOUTUBE)
            return if (ok) "Sure $admin, YouTube open kar raha hoon." else "YouTube app installed nahi mila."
        }

        if ("whatsapp business" in lower) {
            val ok = DeviceActionBridge.openWhatsAppChat(app, useBusiness = true)
            repository.logEvent("ACTION", "Open WhatsApp Business", if (ok) "Launched WA Business" else "Missing", DeviceActionBridge.PKG_WHATSAPP_BUSINESS)
            return if (ok) "WhatsApp Business khol diya, $admin." else "WhatsApp Business install nahi hai."
        }

        if ("open whatsapp" in lower || "launch whatsapp" in lower) {
            val ok = DeviceActionBridge.openWhatsAppChat(app, useBusiness = false)
            repository.logEvent("ACTION", "Open WhatsApp", if (ok) "Launched WhatsApp" else "Missing", DeviceActionBridge.PKG_WHATSAPP)
            return if (ok) "Sure $admin, WhatsApp open ho gaya." else "WhatsApp install nahi mila."
        }

        if ("wifi" in lower || "wi-fi" in lower) {
            val ok = DeviceActionBridge.openWifiPanel(app)
            repository.logEvent("ACTION", "Wi-Fi Panel", "Opened system Wi-Fi panel", "android.settings")
            return if (ok) "Android 10+ par direct toggle blocked hota hai, isliye Wi-Fi panel khol diya hai $admin." else "Wi-Fi settings open nahi ho saki."
        }

        if ("read notification" in lower || "check notification" in lower || "latest alert" in lower) {
            val recent = repository.getRecentNotifications(5)
            return if (recent.isEmpty()) {
                "Abhi koi saved notification nahi hai, $admin. Admin tab me Aman Chipher Notification Access enable karein."
            } else {
                buildString {
                    appendLine("Recent notifications for $admin:")
                    recent.forEach { n ->
                        appendLine("• ${n.title}: ${n.detail}")
                    }
                }.trim()
            }
        }

        if (lower.startsWith("call ")) {
            val target = command.substringAfter("call ", "").trim()
            if (target.any { it.isDigit() }) {
                val (_, msg) = DeviceActionBridge.placeCallOrDial(app, target)
                repository.logEvent("CALL", "Voice Call Command", msg, "android.telephony")
                return msg
            }
            val match = DeviceActionBridge.findContactNumber(app, target)
            return if (match != null) {
                val (_, msg) = DeviceActionBridge.placeCallOrDial(app, match.second)
                repository.logEvent("CALL", "Call ${match.first}", msg, "android.telephony")
                "${match.first} ko call laga raha hoon — $msg"
            } else {
                "Contact '$target' nahi mila ya READ_CONTACTS permission off hai, $admin."
            }
        }

        if ("system status" in lower || "permission status" in lower) {
            refreshSystemStatus()
            val list = _permissions.value
            val granted = list.count { it.isGranted }
            val net = if (DeviceActionBridge.isNetworkOnline(app)) "Online" else "Offline"
            return "Aman Chipher Status — Admin: $admin | Network: $net | Permissions Granted: $granted/${list.size} | Voice Service: ${if (runtimeStatus.value.foregroundVoiceActive) "Active" else "Standby"}."
        }

        if ("capture screen" in lower || "screenshot" in lower) {
            requestScreenCapture()
            return "Screen capture consent dialog launch kar diya, $admin. Allow karte hi snapshot attach ho jayega."
        }

        return null
    }

    fun retryMessage(msg: ChatMessageEntity) {
        val current = messages.value
        val idx = current.indexOfFirst { it.id == msg.id }
        val prevUser = if (idx > 0) current.subList(0, idx).lastOrNull { it.role == "user" } else null
        if (prevUser != null) {
            sendCommand(prevUser.content)
        }
    }

    fun clearChat() {
        viewModelScope.launch {
            repository.clearChat()
            showBanner("Conversation cleared.")
        }
    }

    fun clearActivityLogs() {
        viewModelScope.launch {
            repository.clearEvents()
            showBanner("Activity logs cleared.")
        }
    }

    fun saveAdminSettings(updated: AdminSettingsEntity) {
        viewModelScope.launch {
            repository.saveAdminSettings(updated)
            showBanner("Admin settings saved for ${updated.ownerName}.")
        }
    }

    fun unlockAdmin(pinAttempt: String): Boolean {
        val saved = adminSettings.value.adminPin
        val ok = saved.isNullOrBlank() || pinAttempt == saved
        if (ok) {
            _isAdminUnlocked.value = true
            showBanner("Admin console unlocked.")
        } else {
            showBanner("Incorrect Admin PIN.")
        }
        return ok
    }

    fun lockAdmin() {
        if (!adminSettings.value.adminPin.isNullOrBlank()) {
            _isAdminUnlocked.value = false
            showBanner("Admin console locked.")
        }
    }

    override fun onCleared() {
        voiceController.release()
        super.onCleared()
    }

    companion object {
        private const val TAG = "AssistantViewModel"
    }
}
