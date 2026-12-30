package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.CoreState
import com.example.R
import com.example.data.AdminSettingsEntity
import com.example.data.ChatMessageEntity
import com.example.ui.components.CoreOrb
import com.example.ui.components.GlassCard
import com.example.ui.components.LocalAssetImage
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CoralRed
import com.example.ui.theme.GlassCharcoal
import com.example.ui.theme.IceWhite
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.VoidObsidian
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AssistantScreen(
    settings: AdminSettingsEntity,
    messages: List<ChatMessageEntity>,
    coreState: CoreState,
    rmsLevel: Float,
    partialTranscript: String,
    isGenerating: Boolean,
    networkOnline: Boolean,
    attachedImagePath: String?,
    onOrbClick: () -> Unit,
    onStopSpeaking: () -> Unit,
    onSendCommand: (String) -> Unit,
    onAttachImage: (Uri) -> Unit,
    onClearImage: () -> Unit,
    onCaptureScreen: () -> Unit,
    onSpeakMessage: (String) -> Unit,
    onRetryMessage: (ChatMessageEntity) -> Unit,
    onClearChat: () -> Unit,
    onCopiedNotice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onAttachImage(uri)
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.content?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LocalAssetImage(
                drawableRes = R.drawable.img_admin_avatar_1798642831467,
                contentDescription = stringResource(R.string.cd_admin_avatar),
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, ArcCyan.copy(alpha = 0.6f), CircleShape)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = settings.assistantName.uppercase(),
                    style = MaterialTheme.typography.titleLarge,
                    color = IceWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "ADMIN • ${settings.ownerName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(
                text = if (networkOnline) "ONLINE" else "OFFLINE",
                accentColor = if (networkOnline) SignalEmerald else AmberGold
            )
            if (messages.isNotEmpty()) {
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                    onClick = onClearChat,
                    modifier = Modifier.testTag("clear_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_clear_chat),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Scrollable Core + Messages
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item(key = "hero_core") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .padding(top = if (messages.isEmpty()) 20.dp else 4.dp, bottom = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CoreOrb(
                        coreState = coreState,
                        rmsLevel = rmsLevel,
                        onClick = onOrbClick,
                        size = if (messages.isEmpty()) 212.dp else 132.dp
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    val stateLabel = when (coreState) {
                        CoreState.Listening -> partialTranscript.ifBlank { "Listening to ${settings.ownerName}..." }
                        CoreState.Thinking -> "Thinking with Gemini Core..."
                        CoreState.Speaking -> "Speaking reply aloud..."
                        else -> "Tap the core or type a command"
                    }
                    val stateColor = when (coreState) {
                        CoreState.Listening -> SignalEmerald
                        CoreState.Thinking -> ArcCyan
                        CoreState.Speaking -> Color(0xFF38BDF8)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    Text(
                        text = stateLabel,
                        style = if (coreState == CoreState.Idle) {
                            MaterialTheme.typography.bodyMedium
                        } else {
                            MaterialTheme.typography.titleSmall
                        },
                        color = stateColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    AnimatedVisibility(visible = coreState == CoreState.Speaking) {
                        Row(
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(CoralRed.copy(alpha = 0.16f))
                                .border(1.dp, CoralRed.copy(alpha = 0.5f), RoundedCornerShape(50))
                                .clickable(onClick = onStopSpeaking)
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = stringResource(R.string.cd_stop_speaking),
                                tint = CoralRed,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Stop Voice",
                                style = MaterialTheme.typography.labelLarge,
                                color = CoralRed
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Quick command chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickCommandChip(
                            label = "YouTube",
                            icon = Icons.Rounded.PlayArrow,
                            onClick = { onSendCommand("Open YouTube") },
                            tag = "chip_youtube"
                        )
                        QuickCommandChip(
                            label = "Alerts",
                            icon = Icons.Rounded.NotificationsActive,
                            onClick = { onSendCommand("Read notifications") },
                            tag = "chip_alerts"
                        )
                        QuickCommandChip(
                            label = "Screen",
                            icon = Icons.Rounded.Screenshot,
                            onClick = onCaptureScreen,
                            tag = "chip_screen"
                        )
                        QuickCommandChip(
                            label = "WhatsApp",
                            icon = Icons.Rounded.GraphicEq,
                            onClick = { onSendCommand("Open WhatsApp") },
                            tag = "chip_whatsapp"
                        )
                        QuickCommandChip(
                            label = "Wi-Fi",
                            icon = Icons.Rounded.Wifi,
                            onClick = { onSendCommand("Open Wi-Fi panel") },
                            tag = "chip_wifi"
                        )
                        QuickCommandChip(
                            label = "Status",
                            icon = Icons.Rounded.Security,
                            onClick = { onSendCommand("System status") },
                            tag = "chip_status"
                        )
                    }
                }
            }

            if (messages.isEmpty()) {
                item(key = "welcome_hint") {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .padding(top = 8.dp),
                        borderColor = ArcCyan.copy(alpha = 0.25f)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "Namaste, ${settings.ownerName}",
                                style = MaterialTheme.typography.titleLarge,
                                color = IceWhite
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Aapka private AI assistant ready hai. Bol kar ya type karke poochein — apps kholna, calls lagana, notifications summarize karna, ya screenshot analyze karwana.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(
                    items = messages,
                    key = { it.id }
                ) { msg ->
                    ChatBubbleItem(
                        message = msg,
                        onSpeak = { onSpeakMessage(msg.content) },
                        onRetry = { onRetryMessage(msg) },
                        onCopy = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Aman Chipher Reply", msg.content))
                            onCopiedNotice()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                    )
                }
            }
        }

        // Attached image preview strip
        AnimatedVisibility(visible = !attachedImagePath.isNullOrBlank()) {
            attachedImagePath?.let { path ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(GlassCharcoal)
                        .border(1.dp, ArcCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = File(path),
                        contentDescription = "Attached preview",
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Image Ready",
                            style = MaterialTheme.typography.titleSmall,
                            color = IceWhite
                        )
                        Text(
                            text = "Ask Gemini anything about this frame.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onClearImage) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_clear_image),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Bottom command composer bar
        Surface(
            color = MidnightSlate.copy(alpha = 0.94f),
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(width = 1.dp, color = SlateBorder, shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("attach_image_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = stringResource(R.string.cd_attach_image),
                        tint = ArcCyan
                    )
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = "Command Aman Chipher...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ArcCyan,
                        unfocusedBorderColor = SlateBorder,
                        focusedContainerColor = VoidObsidian,
                        unfocusedContainerColor = VoidObsidian,
                        cursorColor = ArcCyan,
                        focusedTextColor = IceWhite,
                        unfocusedTextColor = IceWhite
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (inputText.isNotBlank() || attachedImagePath != null) {
                                onSendCommand(inputText)
                                inputText = ""
                            }
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("command_input_field")
                )

                Spacer(modifier = Modifier.width(8.dp))

                val canSend = inputText.isNotBlank() || attachedImagePath != null
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isGenerating -> GlassCharcoal
                                canSend -> ArcCyan
                                coreState == CoreState.Listening -> SignalEmerald
                                else -> ArcCyan.copy(alpha = 0.2f)
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = if (canSend) ArcCyan else ArcCyan.copy(alpha = 0.55f),
                            shape = CircleShape
                        )
                        .clickable(enabled = !isGenerating) {
                            if (canSend) {
                                onSendCommand(inputText)
                                inputText = ""
                            } else {
                                onOrbClick()
                            }
                        }
                        .testTag(if (canSend) "send_command_button" else "mic_toggle_button"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = ArcCyan,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = if (canSend) Icons.AutoMirrored.Rounded.Send else Icons.Rounded.Mic,
                            contentDescription = stringResource(
                                if (canSend) R.string.cd_send_command else R.string.cd_mic_toggle
                            ),
                            tint = if (canSend || coreState == CoreState.Listening) VoidObsidian else ArcCyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickCommandChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(GlassCharcoal.copy(alpha = 0.9f))
            .border(1.dp, SlateBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ArcCyan,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = IceWhite,
            maxLines = 1
        )
    }
}

@Composable
private fun ChatBubbleItem(
    message: ChatMessageEntity,
    onSpeak: () -> Unit,
    onCopy: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isUser = message.role == "user"
    val timeStr = remember(message.timestamp) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestamp))
    }

    Row(
        modifier = modifier,
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        val bg = when {
            message.isError -> CoralRed.copy(alpha = 0.14f)
            isUser -> ArcCyan.copy(alpha = 0.18f)
            else -> MidnightSlate.copy(alpha = 0.92f)
        }
        val border = when {
            message.isError -> CoralRed.copy(alpha = 0.55f)
            isUser -> ArcCyan.copy(alpha = 0.45f)
            else -> SlateBorder
        }

        Column(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (isUser) 18.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 18.dp
                    )
                )
                .background(bg)
                .border(
                    1.dp,
                    border,
                    RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (isUser) 18.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 18.dp
                    )
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            if (!message.imagePath.isNullOrBlank()) {
                AsyncImage(
                    model = File(message.imagePath),
                    contentDescription = "Sent image",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (message.content.isBlank() && !isUser) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = ArcCyan,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Streaming response...",
                        style = MaterialTheme.typography.bodySmall,
                        color = ArcCyan
                    )
                }
            } else {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (message.isError) CoralRed else IceWhite
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = buildString {
                        append(timeStr)
                        if (!isUser && !message.modelUsed.isNullOrBlank()) {
                            append(" • ")
                            append(message.modelUsed)
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!isUser && message.content.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (message.isError) {
                            IconButton(onClick = onRetry) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.cd_retry),
                                    tint = CoralRed,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            IconButton(onClick = onSpeak) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = stringResource(R.string.cd_speak_reply),
                                    tint = ArcCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        IconButton(onClick = onCopy) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy_reply),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
