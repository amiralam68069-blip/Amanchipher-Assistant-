package com.example

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.system.PermissionActionType
import com.example.system.PermissionManager
import com.example.ui.components.AmanBackdrop
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AssistantScreen
import com.example.ui.theme.AmanChipherTheme
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.ArcCyanContainer
import com.example.ui.theme.IceWhite
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.MutedSlate

enum class AmanTab(val labelRes: Int, val icon: ImageVector, val testTag: String) {
    ASSISTANT(R.string.nav_assistant, Icons.Rounded.AutoAwesome, "tab_assistant"),
    ACTIVITY(R.string.nav_activity, Icons.Rounded.Radar, "tab_activity"),
    ADMIN(R.string.nav_admin, Icons.Rounded.AdminPanelSettings, "tab_admin")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            AmanChipherTheme {
                AmanChipherApp()
            }
        }
    }
}

@Composable
fun AmanChipherApp(
    viewModel: AssistantViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by remember { mutableStateOf(AmanTab.ASSISTANT) }

    val settings by viewModel.adminSettings.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val events by viewModel.filteredEvents.collectAsStateWithLifecycle()
    val activityFilter by viewModel.activityFilter.collectAsStateWithLifecycle()
    val activityQuery by viewModel.activityQuery.collectAsStateWithLifecycle()
    val coreState by viewModel.coreState.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.voiceController.rmsLevel.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.voiceController.partialText.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val networkOnline by viewModel.networkOnline.collectAsStateWithLifecycle()
    val attachedImagePath by viewModel.attachedImagePath.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val runtimeStatus by viewModel.runtimeStatus.collectAsStateWithLifecycle()
    val isAdminUnlocked by viewModel.isAdminUnlocked.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val notificationAccessEnabled = remember(permissions) {
        permissions.firstOrNull { it.id == "notif_listener" }?.isGranted == true
    }

    // Back handler returns secondary tabs cleanly to Assistant home
    BackHandler(enabled = activeTab != AmanTab.ASSISTANT) {
        activeTab = AmanTab.ASSISTANT
    }

    // Refresh permission statuses whenever returning from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Snackbar feedback
    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissBanner()
        }
    }

    val singlePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshSystemStatus()
        viewModel.showBanner(
            if (granted) "Permission granted." else "Permission denied — you can enable it anytime in Admin."
        )
    }

    val micForVoiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshSystemStatus()
        if (granted) {
            viewModel.toggleVoiceListening()
        } else {
            viewModel.showBanner("Microphone access is needed for voice commands.")
        }
    }

    val onOrbClick = {
        if (PermissionManager.isGranted(context, Manifest.permission.RECORD_AUDIO)) {
            viewModel.toggleVoiceListening()
        } else {
            micForVoiceLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    AmanBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 680.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MidnightSlate.copy(alpha = 0.96f),
                            tonalElevation = 0.dp
                        ) {
                            AmanTab.entries.forEach { tab ->
                                val selected = tab == activeTab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { activeTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ArcCyan,
                                        selectedTextColor = ArcCyan,
                                        indicatorColor = ArcCyanContainer,
                                        unselectedIconColor = MutedSlate,
                                        unselectedTextColor = MutedSlate
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MidnightSlate.copy(alpha = 0.92f),
                            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                        ) {
                            AmanTab.entries.forEach { tab ->
                                val selected = tab == activeTab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { activeTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = ArcCyan,
                                        selectedTextColor = IceWhite,
                                        indicatorColor = ArcCyanContainer,
                                        unselectedIconColor = MutedSlate,
                                        unselectedTextColor = MutedSlate
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (activeTab) {
                            AmanTab.ASSISTANT -> AssistantScreen(
                                settings = settings,
                                messages = messages,
                                coreState = coreState,
                                rmsLevel = rmsLevel,
                                partialTranscript = partialTranscript,
                                isGenerating = isGenerating,
                                networkOnline = networkOnline,
                                attachedImagePath = attachedImagePath,
                                onOrbClick = onOrbClick,
                                onStopSpeaking = viewModel::stopSpeaking,
                                onSendCommand = { viewModel.sendCommand(it) },
                                onAttachImage = viewModel::attachImageFromUri,
                                onClearImage = viewModel::clearAttachedImage,
                                onCaptureScreen = viewModel::requestScreenCapture,
                                onSpeakMessage = viewModel::speakMessage,
                                onRetryMessage = viewModel::retryMessage,
                                onClearChat = viewModel::clearChat,
                                onCopiedNotice = { viewModel.showBanner("Reply copied.") }
                            )

                            AmanTab.ACTIVITY -> ActivityScreen(
                                events = events,
                                selectedFilter = activityFilter,
                                query = activityQuery,
                                notificationAccessEnabled = notificationAccessEnabled,
                                onFilterChange = viewModel::setActivityFilter,
                                onQueryChange = viewModel::setActivityQuery,
                                onEnableNotifications = {
                                    viewModel.openSpecialPermission(
                                        PermissionActionType.NOTIFICATION_LISTENER_SETTINGS
                                    )
                                },
                                onClearLogs = viewModel::clearActivityLogs
                            )

                            AmanTab.ADMIN -> AdminScreen(
                                settings = settings,
                                isUnlocked = isAdminUnlocked,
                                permissions = permissions,
                                runtimeStatus = runtimeStatus,
                                onUnlockAttempt = viewModel::unlockAdmin,
                                onLockAdmin = viewModel::lockAdmin,
                                onSaveSettings = viewModel::saveAdminSettings,
                                onPermissionClick = { item ->
                                    if (item.actionType == PermissionActionType.RUNTIME && item.runtimePermission != null) {
                                        if (item.isGranted) {
                                            viewModel.openSpecialPermission(PermissionActionType.APP_DETAILS)
                                        } else {
                                            singlePermissionLauncher.launch(item.runtimePermission)
                                        }
                                    } else {
                                        viewModel.openSpecialPermission(item.actionType)
                                    }
                                },
                                onToggleVoiceService = viewModel::toggleForegroundVoiceService,
                                onCaptureScreen = viewModel::requestScreenCapture,
                                onAccessibilityAction = viewModel::performAccessibilityAction,
                                onLaunchApp = viewModel::launchBridgeApp,
                                onOpenTtsSettings = viewModel::openTtsSettings
                            )
                        }
                    }
                }
            }
        }
    }
}
