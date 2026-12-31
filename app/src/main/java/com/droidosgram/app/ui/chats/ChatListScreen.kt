package com.droidosgram.app.ui.chats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidosgram.app.core.ChatItem
import com.droidosgram.app.core.Me
import com.droidosgram.app.core.TdEngine
import com.droidosgram.app.core.formatChatListTime
import com.droidosgram.app.ui.components.Avatar
import com.droidosgram.app.ui.components.EmojiText
import com.droidosgram.app.ui.components.EmptyState
import com.droidosgram.app.ui.components.LargeTitleHeader
import com.droidosgram.app.ui.components.LargeTitleSearchHeaderHeight
import com.droidosgram.app.ui.components.PremiumStar
import com.droidosgram.app.ui.components.VerifiedBadge
import com.droidosgram.app.ui.components.liquidGlass
import com.droidosgram.app.ui.components.statusBarTopPadding
import com.droidosgram.app.ui.theme.DroidTheme
import com.droidosgram.app.ui.theme.TextStyles
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape
import dev.chrisbanes.haze.hazeSource

@Composable
fun ChatListScreen(
    engine: TdEngine,
    me: Me?,
    chats: List<ChatItem>,
    loading: Boolean,
    connection: String?,
    hazeState: HazeState,
    onOpenChat: (Long) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val colors = DroidTheme.colors
    val listState = rememberLazyListState()
    val hazeInput = remember(hazeState) { HazeInput.Sources(hazeState) }

    val collapsed by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8
        }
    }

    val nearEnd by remember(chats.size) {
        derivedStateOf {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount > 0 && last >= info.totalItemsCount - 8
        }
    }
    LaunchedEffect(nearEnd, chats.size) {
        if (nearEnd) engine.loadMoreChats()
    }

    val statusTop = statusBarTopPadding()
    val hasConnectionBanner = !connection.isNullOrBlank()
    val headerHeight =
        statusTop + LargeTitleSearchHeaderHeight + if (hasConnectionBanner) 33.dp else 0.dp

    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize().hazeSource(hazeState)) {
            when {
                chats.isEmpty() && loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.accent, strokeWidth = 3.dp, modifier = Modifier.size(30.dp))
                    }
                }
                chats.isEmpty() -> {
                    EmptyState(
                        icon = Icons.Rounded.ChatBubbleOutline,
                        title = "No chats yet",
                        subtitle = "Start a conversation from Contacts, or wait for new messages to arrive.",
                        modifier = Modifier.padding(top = headerHeight, bottom = 90.dp),
                    )
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = headerHeight + 6.dp, bottom = 120.dp),
                    ) {
                        items(items = chats, key = { it.id }) { chat ->
                            ChatRow(chat = chat, onClick = { onOpenChat(chat.id) })
                            Box(
                                modifier = Modifier
                                    .padding(start = 86.dp, end = 16.dp)
                                    .fillMaxWidth()
                                    .height(0.6.dp)
                                    .background(colors.separator),
                            )
                        }
                    }
                }
            }
        }

        LargeTitleHeader(
            hazeState = hazeState,
            title = "Chats",
            collapsed = collapsed,
            modifier = Modifier.align(Alignment.TopCenter),
            largeTitleTrailing = {
                if (me?.isPremium == true) {
                    Spacer(Modifier.width(8.dp))
                    PremiumStar(size = 26.dp)
                }
            },
            compactTitleTrailing = {
                if (me?.isPremium == true) {
                    Spacer(Modifier.width(6.dp))
                    PremiumStar(size = 17.dp)
                }
            },
            trailing = {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenSettings),
                ) {
                    Avatar(
                        title = me?.displayName ?: "Me",
                        path = me?.avatarPath,
                        size = 40.dp,
                    )
                }
            },
            bottomContent = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .liquidGlass(
                                input = hazeInput,
                                shape = ContinuousRoundedCornerShape(21.dp),
                            )
                            .clickable(onClick = onOpenSearch)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(text = "Search", style = TextStyles.body, color = colors.textSecondary)
                    }
                    if (hasConnectionBanner) {
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.accent.copy(alpha = 0.12f))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = connection.orEmpty(),
                                style = TextStyles.footnote,
                                color = colors.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun ChatRow(chat: ChatItem, onClick: () -> Unit) {
    val colors = DroidTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(
            title = chat.title,
            path = chat.avatarPath,
            size = 56.dp,
            isSaved = chat.isSaved,
            isOnline = chat.isOnline,
            showOnlineDot = chat.isPrivate && !chat.isBot && !chat.isSaved,
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EmojiText(
                    text = chat.title,
                    style = TextStyles.headline,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (chat.isVerified) {
                    Spacer(Modifier.width(4.dp))
                    VerifiedBadge(size = 15.dp)
                }
                if (chat.isPremiumUser) {
                    Spacer(Modifier.width(3.dp))
                    PremiumStar(size = 15.dp)
                }
                Spacer(Modifier.weight(1f))
                if (chat.isMuted) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsOff,
                        contentDescription = "Muted",
                        tint = colors.textTertiary,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                }
                if (chat.isPinned) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = "Pinned",
                        tint = colors.textTertiary,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                }
                Text(
                    text = formatChatListTime(chat.time),
                    style = TextStyles.caption,
                    color = if (chat.hasUnread) colors.accent else colors.textSecondary,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                EmojiText(
                    text = chat.preview.ifBlank { if (chat.isChannel) "Channel" else if (chat.isBot) "Bot" else "No messages yet" },
                    style = TextStyles.callout.copy(
                        fontWeight = if (chat.unreadCount > 0) FontWeight.Medium else FontWeight.Normal,
                    ),
                    color = if (chat.unreadCount > 0 || chat.markedAsUnread) colors.textSecondary else colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                when {
                    chat.unreadCount > 0 -> {
                        Box(
                            modifier = Modifier
                                .height(22.dp)
                                .widthIn(min = 22.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    if (chat.isMuted) Brush.horizontalGradient(listOf(colors.textTertiary, colors.textTertiary))
                                    else Brush.horizontalGradient(listOf(colors.accent, colors.accentSecondary)),
                                )
                                .padding(horizontal = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (chat.unreadCount > 99) "99+" else chat.unreadCount.toString(),
                                style = TextStyles.caption2.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                                color = Color.White,
                            )
                        }
                    }
                    chat.markedAsUnread -> {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(colors.accent),
                        )
                    }
                }
            }
        }
    }
}
