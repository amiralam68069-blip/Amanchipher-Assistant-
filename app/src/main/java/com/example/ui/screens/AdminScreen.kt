package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AdminSettingsEntity
import com.example.services.RuntimeServiceStatus
import com.example.system.DeviceActionBridge
import com.example.system.PermissionActionType
import com.example.system.PermissionCategory
import com.example.system.PermissionStatusItem
import com.example.ui.components.GlassCard
import com.example.ui.components.LocalAssetImage
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.GlassCharcoal
import com.example.ui.theme.IceWhite
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.VoidObsidian

@Composable
fun AdminScreen(
    settings: AdminSettingsEntity,
    isUnlocked: Boolean,
    permissions: List<PermissionStatusItem>,
    runtimeStatus: RuntimeServiceStatus,
    onUnlockAttempt: (String) -> Boolean,
    onLockAdmin: () -> Unit,
    onSaveSettings: (AdminSettingsEntity) -> Unit,
    onPermissionClick: (PermissionStatusItem) -> Unit,
    onToggleVoiceService: () -> Unit,
    onCaptureScreen: () -> Unit,
    onAccessibilityAction: (String) -> Unit,
    onLaunchApp: (pkg: String, label: String, fallbackUrl: String?) -> Unit,
    onOpenTtsSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isUnlocked && !settings.adminPin.isNullOrBlank()) {
        AdminPinGate(
            ownerName = settings.ownerName,
            onUnlockAttempt = onUnlockAttempt,
            modifier = modifier
        )
        return
    }

    var ownerName by remember(settings.ownerName) { mutableStateOf(settings.ownerName) }
    var assistantName by remember(settings.assistantName) { mutableStateOf(settings.assistantName) }
    var language by remember(settings.language) { mutableStateOf(settings.language) }
    var speakReplies by remember(settings.speakReplies) { mutableStateOf(settings.speakReplies) }
    var systemPrompt by remember(settings.customSystemPrompt) { mutableStateOf(settings.customSystemPrompt) }
    var pinInput by remember(settings.adminPin) { mutableStateOf(settings.adminPin.orEmpty()) }

    val grantedCount = permissions.count { it.isGranted }
    val grouped = remember(permissions) {
        PermissionCategory.entries.map { cat -> cat to permissions.filter { it.category == cat } }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Hero Admin Banner Card with custom generated banner & avatar
        item(key = "admin_hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .aspectRatio(16f / 8.2f)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, ArcCyan.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
            ) {
                LocalAssetImage(
                    drawableRes = R.drawable.img_admin_banner_1798642830922,
                    contentDescription = stringResource(R.string.cd_admin_banner),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    VoidObsidian.copy(alpha = 0.92f),
                                    VoidObsidian.copy(alpha = 0.58f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatusPill(
                            text = "PERMISSIONS $grantedCount/${permissions.size}",
                            accentColor = if (grantedCount >= permissions.size - 2) SignalEmerald else AmberGold
                        )
                        if (!settings.adminPin.isNullOrBlank()) {
                            IconButton(
                                onClick = onLockAdmin,
                                modifier = Modifier.testTag("lock_admin_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = stringResource(R.string.cd_lock_admin),
                                    tint = IceWhite
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LocalAssetImage(
                            drawableRes = R.drawable.img_admin_avatar_1798642831467,
                            contentDescription = stringResource(R.string.cd_admin_avatar),
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .border(2.dp, ArcCyan, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = settings.ownerName,
                                style = MaterialTheme.typography.headlineSmall,
                                color = IceWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "SOLE ADMIN • ${settings.adminEmail}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ArcCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Service Controls
        item(key = "service_controls") {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = ArcCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "LIVE SYSTEM SERVICES",
                            style = MaterialTheme.typography.labelLarge,
                            color = IceWhite
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ServiceTileButton(
                            title = if (runtimeStatus.foregroundVoiceActive) "Voice Active" else "Start Voice",
                            subtitle = "FG Mic Service",
                            icon = Icons.Rounded.Mic,
                            active = runtimeStatus.foregroundVoiceActive,
                            onClick = onToggleVoiceService,
                            modifier = Modifier.weight(1f),
                            tag = "toggle_voice_service_button"
                        )
                        ServiceTileButton(
                            title = "Capture Screen",
                            subtitle = "MediaProjection",
                            icon = Icons.Rounded.Screenshot,
                            active = runtimeStatus.screenCaptureActive,
                            onClick = onCaptureScreen,
                            modifier = Modifier.weight(1f),
                            tag = "capture_screen_button"
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Accessibility Global Actions (${if (runtimeStatus.accessibilityConnected) "Connected" else "Off"})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MiniActionButton("Back", Icons.AutoMirrored.Rounded.ArrowBack, { onAccessibilityAction("back") }, Modifier.weight(1f))
                        MiniActionButton("Home", Icons.Rounded.Home, { onAccessibilityAction("home") }, Modifier.weight(1f))
                        MiniActionButton("Recents", Icons.Rounded.ViewCarousel, { onAccessibilityAction("recents") }, Modifier.weight(1f))
                    }
                }
            }
        }

        // App Bridges matching manifest <queries>
        item(key = "app_bridges") {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "APP & TTS BRIDGES",
                        style = MaterialTheme.typography.labelLarge,
                        color = IceWhite
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BridgePill("YouTube", Modifier.weight(1f)) {
                            onLaunchApp(DeviceActionBridge.PKG_YOUTUBE, "YouTube", "https://www.youtube.com")
                        }
                        BridgePill("WhatsApp", Modifier.weight(1f)) {
                            onLaunchApp(DeviceActionBridge.PKG_WHATSAPP, "WhatsApp", "https://wa.me/")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BridgePill("WA Business", Modifier.weight(1f)) {
                            onLaunchApp(DeviceActionBridge.PKG_WHATSAPP_BUSINESS, "WhatsApp Business", "https://wa.me/")
                        }
                        BridgePill("TTS Engine", Modifier.weight(1f), icon = Icons.Rounded.RecordVoiceOver) {
                            onOpenTtsSettings()
                        }
                    }
                }
            }
        }

        // Admin Identity & Persona Settings
        item(key = "admin_editor") {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = SignalEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ADMIN IDENTITY & AI PERSONA",
                            style = MaterialTheme.typography.labelLarge,
                            color = IceWhite
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = ownerName,
                        onValueChange = { ownerName = it },
                        label = { Text("Admin Owner Name") },
                        singleLine = true,
                        colors = adminFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_owner_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = assistantName,
                        onValueChange = { assistantName = it },
                        label = { Text("Assistant Display Name") },
                        singleLine = true,
                        colors = adminFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Response Language",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Hinglish", "English", "Hindi").forEach { lang ->
                            val selected = language == lang
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) ArcCyan.copy(alpha = 0.2f) else VoidObsidian)
                                    .border(1.dp, if (selected) ArcCyan else SlateBorder, RoundedCornerShape(12.dp))
                                    .clickable { language = lang },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = lang,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) ArcCyan else IceWhite
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Speak Replies Aloud (TTS)",
                                style = MaterialTheme.typography.titleSmall,
                                color = IceWhite
                            )
                            Text(
                                text = "Auto-read assistant responses with voice",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = speakReplies,
                            onCheckedChange = { speakReplies = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = VoidObsidian,
                                checkedTrackColor = ArcCyan
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = systemPrompt,
                        onValueChange = { systemPrompt = it },
                        label = { Text("Custom AI Instructions") },
                        minLines = 2,
                        maxLines = 4,
                        colors = adminFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pinInput = it },
                        label = { Text("Optional 4-digit Admin PIN (blank = unlocked)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        colors = adminFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            onSaveSettings(
                                settings.copy(
                                    ownerName = ownerName.trim().ifBlank { "Aman Chipher" },
                                    assistantName = assistantName.trim().ifBlank { "Aman Chipher" },
                                    language = language,
                                    speakReplies = speakReplies,
                                    customSystemPrompt = systemPrompt.trim(),
                                    adminPin = pinInput.takeIf { it.length == 4 }
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ArcCyan,
                            contentColor = VoidObsidian
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_admin_button")
                    ) {
                        Text(
                            text = "Save Admin Profile",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // Complete 18-Permission Matrix header
        item(key = "perm_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(top = 6.dp)
            ) {
                Text(
                    text = "MANIFEST PERMISSION MATRIX (${permissions.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = IceWhite
                )
                Text(
                    text = "All declared permissions preserved from uploaded manifest. Tap any pending item to grant or open OS settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        grouped.forEach { (category, list) ->
            item(key = "cat_${category.name}") {
                Text(
                    text = category.label.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = ArcCyan,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .padding(top = 4.dp)
                )
            }
            items(
                items = list,
                key = { it.id }
            ) { perm ->
                PermissionRowCard(
                    item = perm,
                    onClick = { onPermissionClick(perm) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                )
            }
        }
    }
}

@Composable
private fun AdminPinGate(
    ownerName: String,
    onUnlockAttempt: (String) -> Boolean,
    modifier: Modifier = Modifier
) {
    var entered by remember { mutableStateOf("") }
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp),
            borderColor = ArcCyan.copy(alpha = 0.4f)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LocalAssetImage(
                    drawableRes = R.drawable.img_admin_avatar_1798642831467,
                    contentDescription = stringResource(R.string.cd_admin_avatar),
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .border(2.dp, ArcCyan, CircleShape)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Admin Lock Active",
                    style = MaterialTheme.typography.headlineSmall,
                    color = IceWhite
                )
                Text(
                    text = "Enter 4-digit PIN for $ownerName",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(18.dp))
                OutlinedTextField(
                    value = entered,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) entered = it },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    label = { Text("4-Digit PIN") },
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = {
                        if (!onUnlockAttempt(entered)) {
                            entered = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArcCyan,
                        contentColor = VoidObsidian
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("unlock_admin_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockOpen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Unlock Console")
                }
            }
        }
    }
}

@Composable
private fun PermissionRowCard(
    item: PermissionStatusItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (item.isGranted) SignalEmerald else AmberGold
    GlassCard(
        modifier = modifier.clickable(
            enabled = item.actionType != PermissionActionType.NORMAL_AUTO,
            onClick = onClick
        ),
        borderColor = accent.copy(alpha = 0.25f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (item.isGranted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = IceWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.manifestName,
                    style = MaterialTheme.typography.labelSmall,
                    color = ArcCyan.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (item.actionType == PermissionActionType.NORMAL_AUTO) {
                StatusPill(
                    text = if (item.isGranted) "ACTIVE" else "REQ",
                    accentColor = accent
                )
            } else {
                OutlinedButton(
                    onClick = onClick,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("perm_${item.id}")
                ) {
                    Text(
                        text = if (item.isGranted) "Manage" else "Grant",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (item.isGranted) SignalEmerald else AmberGold
                    )
                }
            }
        }
    }
}

@Composable
private fun ServiceTileButton(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String
) {
    val accent = if (active) SignalEmerald else ArcCyan
    Row(
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) SignalEmerald.copy(alpha = 0.16f) else VoidObsidian)
            .border(1.dp, accent.copy(alpha = 0.48f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = IceWhite,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MiniActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(GlassCharcoal)
            .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ArcCyan,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = IceWhite,
            maxLines = 1
        )
    }
}

@Composable
private fun BridgePill(
    label: String,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Rounded.OpenInNew,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(VoidObsidian)
            .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ArcCyan,
            modifier = Modifier.size(16.dp)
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
private fun adminFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ArcCyan,
    unfocusedBorderColor = SlateBorder,
    focusedContainerColor = MidnightSlate,
    unfocusedContainerColor = VoidObsidian,
    cursorColor = ArcCyan,
    focusedTextColor = IceWhite,
    unfocusedTextColor = IceWhite,
    focusedLabelColor = ArcCyan,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
)
