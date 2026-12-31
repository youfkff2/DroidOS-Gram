package com.droidosgram.app.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidosgram.app.core.data.RepositoryMode
import com.droidosgram.app.core.data.TelegramRepository
import com.droidosgram.app.core.model.Chat
import com.droidosgram.app.core.model.ChatKind
import com.droidosgram.app.ui.components.Avatar
import com.droidosgram.app.ui.components.GroupedCard
import com.droidosgram.app.ui.components.IosButton
import com.droidosgram.app.ui.components.IosButtonStyle
import com.droidosgram.app.ui.components.IosDivider
import com.droidosgram.app.ui.components.IosSheet
import com.droidosgram.app.ui.components.IosSwitch
import com.droidosgram.app.ui.components.SheetHeader
import com.droidosgram.app.ui.components.iosPressable
import com.droidosgram.app.ui.theme.IosTheme
import kotlinx.coroutines.launch

@Composable
fun ChatInfoSheet(
    chat: Chat,
    repo: TelegramRepository,
    onDismiss: () -> Unit,
    onShowBanner: (String, Boolean) -> Unit,
) {
    val colors = IosTheme.colors
    val scope = rememberCoroutineScope()
    var actionInFlight by remember { mutableStateOf(false) }
    val demoMode = repo.mode == RepositoryMode.Demo

    IosSheet(onDismiss = onDismiss) {
        SheetHeader(
            title = when (chat.kind) {
                ChatKind.Group -> "Group Info"
                ChatKind.Saved -> "Saved Messages"
                ChatKind.Private -> "Profile"
            },
            subtitle = if (demoMode) "Demo Mode · sample data" else null,
            onClose = onDismiss,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(4.dp))
            Avatar(
                title = chat.title,
                colorIndex = chat.colorIndex,
                size = 88.dp,
                isGroup = chat.kind == ChatKind.Group,
                isSaved = chat.kind == ChatKind.Saved,
                isOnline = chat.isOnline,
                showOnlineDot = chat.kind == ChatKind.Private && chat.isOnline,
                ringColor = colors.background,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = chat.title,
                color = colors.label,
                fontSize = 24.sp,
                lineHeight = 29.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            val status = when {
                chat.kind == ChatKind.Saved -> "Your private cloud notes"
                chat.kind == ChatKind.Group -> "${chat.memberCount ?: 0} members"
                chat.isOnline -> "online"
                chat.kind == ChatKind.Private -> chat.lastSeenText ?: "last seen recently"
                else -> ""
            }
            if (status.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = status,
                    color = if (chat.isOnline) colors.online else colors.secondaryLabel,
                    fontSize = 14.sp,
                    fontWeight = if (chat.isOnline) FontWeight.Medium else FontWeight.Normal,
                )
            }
            if (chat.isBlocked) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.destructive.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = null,
                        tint = colors.destructive,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Blocked",
                        color = colors.destructive,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            if (!chat.bio.isNullOrBlank()) {
                Spacer(Modifier.height(16.dp))
                GroupedCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "About",
                            color = colors.secondaryLabel,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = chat.bio.orEmpty(),
                            color = colors.label,
                            fontSize = 15.sp,
                            lineHeight = 21.sp,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            if (!chat.username.isNullOrBlank() || !chat.phone.isNullOrBlank() || chat.kind == ChatKind.Group) {
                Spacer(Modifier.height(12.dp))
                GroupedCard {
                    if (!chat.username.isNullOrBlank()) {
                        InfoRow(
                            icon = Icons.Rounded.AlternateEmail,
                            label = "Username",
                            value = "@${chat.username}",
                        )
                    }
                    if (!chat.username.isNullOrBlank() && (!chat.phone.isNullOrBlank() || chat.kind == ChatKind.Group)) {
                        IosDivider(inset = 58.dp)
                    }
                    if (!chat.phone.isNullOrBlank()) {
                        InfoRow(
                            icon = Icons.Rounded.Phone,
                            label = "Phone",
                            value = chat.phone.orEmpty(),
                        )
                    }
                    if (chat.kind == ChatKind.Group) {
                        if (!chat.username.isNullOrBlank() || !chat.phone.isNullOrBlank()) IosDivider(inset = 58.dp)
                        InfoRow(
                            icon = Icons.Rounded.Group,
                            label = "Members",
                            value = "${chat.memberCount ?: 0}",
                            showChevron = false,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            GroupedCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (chat.isMuted) colors.badgeMuted else Color(0xFFFF3B30)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (chat.isMuted) Icons.Rounded.NotificationsOff else Icons.Rounded.Notifications,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (chat.isMuted) "Muted" else "Notifications",
                            color = colors.label,
                            fontSize = 16.sp,
                        )
                        Text(
                            text = if (chat.isMuted) "You won't get alerts for this chat" else "Alerts are on for this chat",
                            color = colors.secondaryLabel,
                            fontSize = 12.sp,
                        )
                    }
                    IosSwitch(
                        checked = !chat.isMuted,
                        onCheckedChange = { enabled ->
                            if (!actionInFlight) {
                                actionInFlight = true
                                scope.launch {
                                    val ok = repo.setMuted(chat.id, !enabled)
                                    actionInFlight = false
                                    if (!ok) onShowBanner("Couldn't update notifications", true)
                                }
                            }
                        },
                    )
                }
            }

            if (chat.kind == ChatKind.Private) {
                Spacer(Modifier.height(12.dp))
                GroupedCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .iosPressable(
                                enabled = !actionInFlight,
                                pressScale = 1f,
                                highlightColor = colors.fill,
                                onClick = {
                                    if (!actionInFlight) {
                                        actionInFlight = true
                                        scope.launch {
                                            val blocked = !chat.isBlocked
                                            val ok = repo.blockUser(chat.id, blocked)
                                            actionInFlight = false
                                            if (ok) {
                                                onShowBanner(if (blocked) "${chat.title} was blocked" else "${chat.title} was unblocked", false)
                                                if (blocked) onDismiss()
                                            } else {
                                                onShowBanner("Couldn't update this contact", true)
                                            }
                                        }
                                    }
                                },
                            )
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Block,
                            contentDescription = null,
                            tint = colors.destructive,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (chat.isBlocked) "Unblock User" else "Block User",
                            color = colors.destructive,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            IosButton(
                text = "Done",
                style = IosButtonStyle.Secondary,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun InfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    showChevron: Boolean = false,
) {
    val colors = IosTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(colors.accentSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(17.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = colors.secondaryLabel,
                fontSize = 12.sp,
                lineHeight = 15.sp,
            )
            Text(
                text = value,
                color = colors.label,
                fontSize = 15.5.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
