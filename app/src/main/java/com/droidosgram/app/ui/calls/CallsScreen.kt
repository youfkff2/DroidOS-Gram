package com.droidosgram.app.ui.calls

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallMade
import androidx.compose.material.icons.rounded.CallMissed
import androidx.compose.material.icons.rounded.CallReceived
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidosgram.app.core.model.CallEntry
import com.droidosgram.app.core.model.formatCallDuration
import com.droidosgram.app.ui.components.Avatar
import com.droidosgram.app.ui.components.EmptyState
import com.droidosgram.app.ui.components.GlassPillButton
import com.droidosgram.app.ui.components.HairlineDivider
import com.droidosgram.app.ui.components.HapticStyle
import com.droidosgram.app.ui.components.TelegramTopBar
import com.droidosgram.app.ui.components.iosPressable
import com.droidosgram.app.ui.components.tgGlass
import com.droidosgram.app.ui.theme.IosTheme
import com.droidosgram.app.ui.util.formatChatListTime

/**
 * Calls tab in the same iPhone Telegram language as the chat list: centred title,
 * frosted header controls and flat rows on a plain canvas. Call entries come from
 * the repository; real TDLib mode has none until calling is implemented, in which
 * case an honest empty state is shown.
 */
@Composable
fun CallsScreen(
    calls: List<CallEntry>,
    demoMode: Boolean,
    bottomPadding: Dp,
    onOpenChat: (String) -> Unit,
    onShowBanner: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IosTheme.colors
    val sorted = calls.sortedByDescending { it.timestamp }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        TelegramTopBar(
            right = {
                val shape = RoundedCornerShape(percent = 50)
                Row(
                    modifier = Modifier
                        .height(44.dp)
                        .tgGlass(shape = shape, strong = true)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .iosPressable(
                                haptic = HapticStyle.Light,
                                pressScale = 0.9f,
                                highlightColor = colors.fillStrong.copy(alpha = 0.3f),
                                onClick = { onShowBanner("Calls aren't available in this alpha build", false) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = "New call",
                            tint = colors.label,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            },
        ) {
            Text(
                text = "Calls",
                color = colors.label,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        if (sorted.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.Call,
                title = "No Calls Yet",
                message = if (demoMode) {
                    "No recent calls in Demo Mode."
                } else {
                    "Voice and video calls aren't part of this alpha build yet. Once calling is supported, your recent calls will appear here."
                },
                modifier = Modifier.padding(top = 72.dp),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 4.dp, bottom = bottomPadding + 12.dp),
            ) {
                items(sorted, key = { it.id }) { entry ->
                    CallRow(
                        entry = entry,
                        onClick = {
                            if (entry.chatId != null) {
                                onOpenChat(entry.chatId)
                            } else {
                                onShowBanner("Calls aren't available in this alpha build", false)
                            }
                        },
                        onCallBack = { onShowBanner("Calls aren't available in this alpha build", false) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CallRow(
    entry: CallEntry,
    onClick: () -> Unit,
    onCallBack: () -> Unit,
) {
    val colors = IosTheme.colors
    val haptics = com.droidosgram.app.ui.components.rememberIosHaptics()
    val duration = formatCallDuration(entry.durationSeconds)
    val direction = when {
        entry.isMissed -> "Missed"
        entry.isOutgoing -> "Outgoing"
        else -> "Incoming"
    }
    val details = buildString {
        append(direction)
        if (duration.isNotBlank()) append(" · ").append(duration)
    }
    Box(modifier = Modifier.fillMaxWidth().height(72.dp)) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .iosPressable(
                    haptic = HapticStyle.None,
                    pressScale = 1f,
                    highlightColor = colors.fill.copy(alpha = 0.6f),
                    onClick = {
                        haptics.perform(HapticStyle.Light)
                        onClick()
                    },
                )
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(
                title = entry.title,
                colorIndex = entry.colorIndex,
                size = 50.dp,
                showOnlineDot = false,
                ringColor = colors.background,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    color = if (entry.isMissed) colors.destructive else colors.label,
                    fontSize = 17.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = when {
                            entry.isMissed -> Icons.Rounded.CallMissed
                            entry.isOutgoing -> Icons.Rounded.CallMade
                            else -> Icons.Rounded.CallReceived
                        },
                        contentDescription = null,
                        tint = if (entry.isMissed) colors.destructive else colors.secondaryLabel,
                        modifier = Modifier.size(14.dp),
                    )
                    if (entry.isVideo) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = "Video call",
                            tint = if (entry.isMissed) colors.destructive else colors.secondaryLabel,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = details,
                        color = if (entry.isMissed) colors.destructive else colors.secondaryLabel,
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.Center) {
                Text(
                    text = formatChatListTime(entry.timestamp),
                    color = colors.secondaryLabel,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    maxLines = 1,
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .iosPressable(
                            haptic = HapticStyle.Light,
                            pressScale = 0.88f,
                            highlightColor = colors.fillStrong.copy(alpha = 0.4f),
                            onClick = onCallBack,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhoneInTalk,
                        contentDescription = "Call back",
                        tint = colors.accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        HairlineDivider(
            modifier = Modifier.align(Alignment.BottomEnd),
            startIndent = 78.dp,
        )
    }
}
