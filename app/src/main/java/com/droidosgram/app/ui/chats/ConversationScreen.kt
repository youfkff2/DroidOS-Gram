package com.droidosgram.app.ui.chats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.droidosgram.app.core.ChatInputMode
import com.droidosgram.app.core.ChatItem
import com.droidosgram.app.core.ConversationState
import com.droidosgram.app.core.TdEngine
import com.droidosgram.app.core.UiMessage
import com.droidosgram.app.core.dayKey
import com.droidosgram.app.core.formatDayHeader
import com.droidosgram.app.ui.components.Avatar
import com.droidosgram.app.ui.components.ChromeFade
import com.droidosgram.app.ui.components.EmojiText
import com.droidosgram.app.ui.components.EmptyState
import com.droidosgram.app.ui.components.ErrorBanner
import com.droidosgram.app.ui.components.GlassButton
import com.droidosgram.app.ui.components.GlassCircleButton
import com.droidosgram.app.ui.components.GlassPillButton
import com.droidosgram.app.ui.components.GlassTextField
import com.droidosgram.app.ui.components.PremiumStar
import com.droidosgram.app.ui.components.VerifiedBadge
import com.droidosgram.app.ui.components.chromeBlur
import com.droidosgram.app.ui.components.liquidGlass
import com.droidosgram.app.ui.components.statusBarTopPadding
import com.droidosgram.app.ui.theme.DroidTheme
import com.droidosgram.app.ui.theme.TextStyles
import com.droidosgram.app.ui.theme.iosBackground
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch

@Composable
fun ConversationScreen(
    chatId: Long,
    engine: TdEngine,
    onBack: () -> Unit,
    onOpenProfile: (Long) -> Unit,
    onOpenMedia: (String) -> Unit,
) {
    val colors = DroidTheme.colors
    val raw by engine.conversation.collectAsState()
    val conv = if (raw.chatId == chatId) raw else ConversationState(chatId = chatId, loadingInitial = true)
    val hazeState = rememberHazeState()
    val hazeInput = remember(hazeState) { HazeInput.Sources(hazeState) }
    val topInset = statusBarTopPadding() + 72.dp

    LaunchedEffect(chatId) {
        engine.openConversation(chatId)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .iosBackground()
            .imePadding(),
    ) {
        Box(modifier = Modifier.fillMaxSize().hazeSource(hazeState)) {
            when {
                conv.loadingInitial && conv.messages.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.accent, strokeWidth = 3.dp, modifier = Modifier.size(30.dp))
                    }
                }
                conv.loadError != null && conv.messages.isEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = topInset, bottom = 96.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        ErrorBanner(conv.loadError ?: "")
                        Spacer(Modifier.height(14.dp))
                        GlassButton(
                            text = "Try again",
                            icon = Icons.Rounded.Refresh,
                            onClick = { engine.retryHistory(chatId) },
                            hazeInput = hazeInput,
                        )
                    }
                }
                conv.messages.isEmpty() && !conv.loadingInitial -> {
                    EmptyState(
                        icon = Icons.Rounded.ChatBubbleOutline,
                        title = "No messages yet",
                        subtitle = if (conv.chat?.inputMode == ChatInputMode.Composer) "Say hello to get the conversation started."
                        else "Messages will appear here when they arrive.",
                        modifier = Modifier.padding(top = topInset, bottom = 96.dp),
                    )
                }
                else -> {
                    MessageList(
                        messages = conv.messages,
                        chat = conv.chat,
                        loadingOlder = conv.loadingOlder,
                        endReached = conv.endReached,
                        topInset = topInset,
                        bottomInset = 104.dp,
                        onLoadOlder = { engine.loadOlder(chatId) },
                        onOpenMedia = onOpenMedia,
                    )
                }
            }
        }

        ConversationTopBar(
            hazeState = hazeState,
            hazeInput = hazeInput,
            chat = conv.chat,
            typing = conv.typing,
            onBack = onBack,
            onOpenProfile = { onOpenProfile(chatId) },
            modifier = Modifier.align(Alignment.TopCenter),
        )

        if (conv.loadError != null && conv.messages.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 62.dp, start = 12.dp, end = 12.dp),
            ) {
                ErrorBanner(text = conv.loadError ?: "")
            }
        }

        InputPanel(
            chatId = chatId,
            chat = conv.chat,
            engine = engine,
            hazeState = hazeState,
            hazeInput = hazeInput,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun ConversationTopBar(
    hazeState: HazeState,
    hazeInput: HazeInput,
    chat: ChatItem?,
    typing: String?,
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DroidTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .chromeBlur(hazeState, ChromeFade.Bottom)
            .statusBarsPadding()
            .padding(start = 10.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassCircleButton(
            input = hazeInput,
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            onClick = onBack,
            size = 42.dp,
        )
        Spacer(Modifier.width(10.dp))
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(ContinuousRoundedCornerShape(22.dp))
                .clickable(onClick = onOpenProfile)
                .padding(horizontal = 2.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(
                title = chat?.title ?: "Chat",
                path = chat?.avatarPath,
                size = 36.dp,
                isSaved = chat?.isSaved == true,
                isOnline = chat?.isOnline == true,
                showOnlineDot = chat?.isPrivate == true && chat?.isBot != true,
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EmojiText(
                        text = chat?.title ?: "Chat",
                        style = TextStyles.headline,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (chat?.isVerified == true) {
                        Spacer(Modifier.width(4.dp))
                        VerifiedBadge(size = 15.dp)
                    }
                    if (chat?.isPremiumUser == true) {
                        Spacer(Modifier.width(3.dp))
                        PremiumStar(size = 15.dp)
                    }
                }
                val subtitle = when {
                    !typing.isNullOrBlank() -> typing
                    chat == null -> ""
                    chat.isChannel -> formatSubtitle(chat.members, "subscriber")
                    chat.isGroup -> formatSubtitle(chat.members, "member")
                    chat.isBot -> "bot"
                    chat.isOnline -> "online"
                    else -> chat.username?.let { "@$it" }.orEmpty()
                }
                if (subtitle.isNotBlank()) {
                    EmojiText(
                        text = subtitle,
                        style = TextStyles.caption,
                        color = if (!typing.isNullOrBlank()) colors.accent else colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun formatSubtitle(count: Int, noun: String): String {
    if (count <= 0) return ""
    val formatted = String.format(java.util.Locale.US, "%,d", count)
    return "$formatted $noun" + if (count == 1) "" else "s"
}

@Composable
private fun MessageList(
    messages: List<UiMessage>,
    chat: ChatItem?,
    loadingOlder: Boolean,
    endReached: Boolean,
    topInset: androidx.compose.ui.unit.Dp,
    bottomInset: androidx.compose.ui.unit.Dp,
    onLoadOlder: () -> Unit,
    onOpenMedia: (String) -> Unit,
) {
    val colors = DroidTheme.colors
    val listState = rememberLazyListState()
    val ordered = remember(messages) { messages.asReversed() }
    val isGroupChat = chat?.isGroup == true

    val shouldLoadOlder by remember(ordered, loadingOlder, endReached) {
        derivedStateOf {
            if (loadingOlder || endReached) return@derivedStateOf false
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount > 0 && lastVisible >= info.totalItemsCount - 6
        }
    }
    LaunchedEffect(shouldLoadOlder) {
        if (shouldLoadOlder) onLoadOlder()
    }

    LazyColumn(
        state = listState,
        reverseLayout = true,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        colors.background,
                        colors.accent.copy(alpha = if (colors.isDark) 0.06f else 0.05f),
                        colors.background,
                    ),
                ),
            ),
        contentPadding = PaddingValues(top = topInset, bottom = bottomInset),
    ) {
        itemsIndexed(
            items = ordered,
            key = { _, message -> message.id },
        ) { index, message ->
            val newer = ordered.getOrNull(index - 1)
            val older = ordered.getOrNull(index + 1)
            val sameDayAsNewer = newer != null && dayKey(newer.date) == dayKey(message.date)
            val showDayHeader = !sameDayAsNewer
            val sameBurstAsNewer = newer != null &&
                newer.senderId == message.senderId &&
                sameDayAsNewer &&
                kotlin.math.abs(newer.date - message.date) <= 600
            val sameBurstAsOlder = older != null &&
                older.senderId == message.senderId &&
                dayKey(older.date) == dayKey(message.date) &&
                kotlin.math.abs(older.date - message.date) <= 600

            Column(modifier = Modifier.fillMaxWidth()) {
                if (showDayHeader) {
                    DayPill(formatDayHeader(message.date))
                }
                MessageRow(
                    message = message,
                    isGroupChat = isGroupChat,
                    showSenderName = !sameBurstAsNewer && !message.isService,
                    showAvatar = !sameBurstAsOlder && !message.isService,
                    onOpenMedia = onOpenMedia,
                )
                if (index == ordered.lastIndex && loadingOlder) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = colors.accent, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun InputPanel(
    chatId: Long,
    chat: ChatItem?,
    engine: TdEngine,
    hazeState: HazeState,
    hazeInput: HazeInput,
    modifier: Modifier = Modifier,
) {
    val colors = DroidTheme.colors
    val mode = chat?.inputMode ?: ChatInputMode.Restricted
    val scope = rememberCoroutineScope()
    var joinBusy by remember(chatId) { mutableStateOf(false) }
    var joinError by remember(chatId) { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .chromeBlur(hazeState, ChromeFade.Top)
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        when (mode) {
            ChatInputMode.Composer -> Composer(
                chatId = chatId,
                engine = engine,
                hazeInput = hazeInput,
            )

            ChatInputMode.Join -> PanelBar(
                icon = Icons.Rounded.ChatBubbleOutline,
                title = if (chat?.isChannel == true) "Join to see channel updates" else "Join this chat",
                subtitle = joinError ?: "You're not a member yet. Joining happens only when you tap the button.",
                titleColor = colors.textPrimary,
                actionLabel = "Join",
                busy = joinBusy,
                hazeInput = hazeInput,
                onAction = {
                    if (joinBusy) return@PanelBar
                    joinBusy = true
                    joinError = null
                    engine.joinChat(chatId)
                    // The panel updates automatically from TDLib's chat/member updates;
                    // release the spinner shortly after in case the request was rejected.
                    scope.launch {
                        kotlinx.coroutines.delay(2_500)
                        joinBusy = false
                    }
                },
            )

            ChatInputMode.ChannelBar -> {
                val muted = chat?.isMuted == true
                PanelBar(
                    icon = if (muted) Icons.Rounded.NotificationsOff else Icons.Rounded.NotificationsActive,
                    title = "You can't post in this channel",
                    subtitle = if (muted) "Channel is muted" else "Only channel admins can post",
                    titleColor = colors.textPrimary,
                    actionLabel = if (muted) "Unmute" else "Mute",
                    busy = false,
                    hazeInput = hazeInput,
                    onAction = { engine.toggleMute(chatId) },
                )
            }

            ChatInputMode.Restricted -> PanelBar(
                icon = Icons.Rounded.Lock,
                title = "You can't send messages here",
                subtitle = if (chat?.isGroup == true) "Only admins can post in this chat." else "Posting is restricted in this chat.",
                titleColor = colors.textPrimary,
                actionLabel = null,
                busy = false,
                hazeInput = hazeInput,
                onAction = null,
            )

            ChatInputMode.Blocked -> PanelBar(
                icon = Icons.Rounded.Lock,
                title = "You blocked this user",
                subtitle = "Unblocking from DroidOSGram isn't available yet.",
                titleColor = colors.textPrimary,
                actionLabel = null,
                busy = false,
                hazeInput = hazeInput,
                onAction = null,
            )
        }
    }
}

@Composable
private fun PanelBar(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    titleColor: androidx.compose.ui.graphics.Color,
    actionLabel: String?,
    busy: Boolean,
    hazeInput: HazeInput,
    onAction: (() -> Unit)?,
) {
    val colors = DroidTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            EmojiText(text = title, style = TextStyles.subhead, color = titleColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            EmojiText(text = subtitle, style = TextStyles.caption, color = colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.width(10.dp))
            GlassPillButton(
                text = actionLabel,
                onClick = onAction,
                input = hazeInput,
                busy = busy,
            )
        }
    }
}

@Composable
private fun Composer(chatId: Long, engine: TdEngine, hazeInput: HazeInput) {
    val colors = DroidTheme.colors
    val scope = rememberCoroutineScope()
    var draft by rememberSaveable(chatId) { mutableStateOf("") }
    var sending by remember(chatId) { mutableStateOf(false) }
    var sendError by remember(chatId) { mutableStateOf<String?>(null) }
    val sendInteraction = remember { MutableInteractionSource() }

    fun submit() {
        val text = draft.trim()
        if (text.isEmpty() || sending) return
        sending = true
        sendError = null
        scope.launch {
            val error = engine.sendMessage(chatId, text)
            sending = false
            if (error == null) {
                draft = ""
            } else {
                sendError = error
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (sendError != null) {
            ErrorBanner(text = sendError ?: "", modifier = Modifier.padding(bottom = 6.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassTextField(
                value = draft,
                onValueChange = {
                    draft = it
                    if (sendError != null) sendError = null
                },
                placeholder = "Message",
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Send,
                ),
                onDone = { submit() },
                leadingIcon = null,
                minHeight = 46.dp,
                hazeInput = hazeInput,
            )
            Spacer(Modifier.width(8.dp))
            val canSend = draft.isNotBlank() && !sending
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .liquidGlass(
                        input = hazeInput,
                        shape = CircleShape,
                        interactionSource = if (canSend) sendInteraction else null,
                        tint = if (canSend) colors.accent.copy(alpha = 0.35f) else null,
                        backgroundColor = if (canSend) {
                            colors.accent.copy(alpha = 0.86f)
                        } else {
                            colors.backgroundElevated.copy(alpha = 0.55f)
                        },
                    )
                    .clickable(
                        interactionSource = sendInteraction,
                        indication = null,
                        enabled = canSend,
                        onClick = { submit() },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (sending) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send",
                        tint = if (canSend) Color.White else colors.textTertiary,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
        }
    }
}
