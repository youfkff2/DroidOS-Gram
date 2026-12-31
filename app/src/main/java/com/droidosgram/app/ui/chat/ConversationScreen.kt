package com.droidosgram.app.ui.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forward
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidosgram.app.core.data.ConnectionState
import com.droidosgram.app.core.data.RepositoryMode
import com.droidosgram.app.core.data.TelegramRepository
import com.droidosgram.app.core.data.sortedForDisplay
import com.droidosgram.app.core.model.Chat
import com.droidosgram.app.core.model.ChatKind
import com.droidosgram.app.core.model.Message
import com.droidosgram.app.core.model.MessageKind
import com.droidosgram.app.core.model.previewText
import com.droidosgram.app.ui.components.ActionSheet
import com.droidosgram.app.ui.components.Avatar
import com.droidosgram.app.ui.components.ChatWallpaper
import com.droidosgram.app.ui.components.EmptyState
import com.droidosgram.app.ui.components.GlassCircleButton
import com.droidosgram.app.ui.components.HapticStyle
import com.droidosgram.app.ui.components.IosDivider
import com.droidosgram.app.ui.components.IosSheet
import com.droidosgram.app.ui.components.IosSpinner
import com.droidosgram.app.ui.components.IosTextField
import com.droidosgram.app.ui.components.IosTopBar
import com.droidosgram.app.ui.components.RedCounterBadge
import com.droidosgram.app.ui.components.SheetAction
import com.droidosgram.app.ui.components.SheetHeader
import com.droidosgram.app.ui.components.glassSurface
import com.droidosgram.app.ui.components.glossySurface
import com.droidosgram.app.ui.components.iosPressable
import com.droidosgram.app.ui.components.tgGlass
import com.droidosgram.app.ui.theme.Inter
import com.droidosgram.app.ui.theme.IosTheme
import kotlinx.coroutines.launch

@Composable
fun ConversationScreen(
    repo: TelegramRepository,
    chatId: String,
    onBack: () -> Unit,
    onOpenProfile: (String) -> Unit,
    onShowBanner: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IosTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val chats by repo.chats.collectAsState()
    val chat = chats.firstOrNull { it.id == chatId }
    val messagesFlow = remember(chatId) { repo.messages(chatId) }
    val typingFlow = remember(chatId) { repo.typing(chatId) }
    val messages by messagesFlow.collectAsState()
    val typing by typingFlow.collectAsState()
    val connection by repo.connection.collectAsState()

    var input by rememberSaveable(chatId) { mutableStateOf("") }
    var replyTarget by remember(chatId) { mutableStateOf<Message?>(null) }
    var editing by remember(chatId) { mutableStateOf<Message?>(null) }
    var actionMessage by remember { mutableStateOf<Message?>(null) }
    var forwardMessage by remember { mutableStateOf<Message?>(null) }
    var showAttachSheet by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    DisposableEffect(chatId) {
        repo.setActiveChat(chatId)
        onDispose { repo.setActiveChat(null) }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val caption = input.trim().takeIf { it.isNotEmpty() }
            scope.launch {
                val ok = repo.sendPhoto(chatId, uri.toString(), caption)
                if (ok) {
                    input = ""
                    replyTarget = null
                    editing = null
                } else {
                    onShowBanner("Couldn't send photo", true)
                }
            }
        }
    }
    val documentPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val (name, size) = queryDocumentMeta(context, uri)
            scope.launch {
                val ok = repo.sendDocument(chatId, uri.toString(), name, size)
                if (!ok) onShowBanner("Couldn't send document", true)
            }
        }
    }

    if (chat == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(colors.background),
        ) {
            IosTopBar(title = "Chat", onBack = onBack)
            EmptyState(
                icon = Icons.Rounded.ChatBubbleOutline,
                title = "Chat Unavailable",
                message = "This conversation isn't in your chat list anymore. Go back to pick another chat.",
                modifier = Modifier.padding(top = 56.dp),
            )
        }
        return
    }

    val items = remember(messages) { buildConversationItems(messages) }
    val listState = rememberLazyListState()
    val lastMessageId = messages.lastOrNull()?.id
    // Unread messages waiting in other chats, shown on the glass back button like iOS Telegram.
    val otherUnread = remember(chats, chatId) {
        chats.filter { it.id != chatId }.sumOf { it.unreadCount }
    }
    val showScrollDown by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 1 }
    }

    LaunchedEffect(lastMessageId, typing) {
        if (items.isEmpty()) return@LaunchedEffect
        val newest = messages.lastOrNull()
        val nearBottom = listState.firstVisibleItemIndex <= 2
        if ((newest?.isOutgoing == true || nearBottom || typing) && listState.firstVisibleItemIndex != 0) {
            listState.animateScrollToItem(0)
        }
    }

    fun submitComposer() {
        val text = input.trim()
        if (text.isEmpty()) return
        val reply = replyTarget
        val edit = editing
        input = ""
        replyTarget = null
        editing = null
        scope.launch {
            val ok = if (edit != null) {
                repo.editMessage(chatId, edit.id, text)
            } else {
                repo.sendText(chatId, text, reply?.id)
            }
            if (!ok) {
                onShowBanner(if (edit != null) "Couldn't edit message" else "Message couldn't be sent", true)
                if (input.isBlank()) {
                    input = text
                    if (edit != null) editing = edit else replyTarget = reply
                }
            }
        }
    }

    fun beginReply(message: Message) {
        if (editing != null) input = ""
        editing = null
        replyTarget = message
    }

    fun beginEdit(message: Message) {
        replyTarget = null
        editing = message
        input = message.text
    }

    fun copyMessage(message: Message) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Message", message.text))
        onShowBanner("Copied to clipboard", false)
    }

    ChatWallpaper(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
        ) {
            ConversationTopBar(
                chat = chat,
                typing = typing,
                demoMode = repo.mode == RepositoryMode.Demo,
                backUnread = otherUnread,
                onBack = onBack,
                onProfile = { onOpenProfile(chat.id) },
            )
            if (connection != ConnectionState.Connected) {
                ConversationConnectionStrip(connection)
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    reverseLayout = true,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 8.dp),
                ) {
                    if (typing) {
                        item(key = "typing-indicator") {
                            ConversationTypingIndicator(chat = chat)
                        }
                    }
                    if (items.isEmpty() && !typing) {
                        item(key = "empty-conversation") {
                            EmptyConversation(
                                chat = chat,
                                demoMode = repo.mode == RepositoryMode.Demo,
                                modifier = Modifier.fillParentMaxSize(),
                            )
                        }
                    }
                    items(
                        items = items.asReversed(),
                        key = { it.key },
                    ) { item ->
                        when (item) {
                            is ConversationItem.DateHeader -> ConversationDateHeader(label = item.label)
                            is ConversationItem.Bubble -> ConversationMessageItem(
                                item = item,
                                chat = chat,
                                onLongPress = { actionMessage = it },
                                onVoiceAction = { message -> onShowBanner(message, false) },
                            )
                        }
                    }
                }
                if (showScrollDown) {
                    GlassCircleButton(
                        onClick = { scope.launch { listState.animateScrollToItem(0) } },
                        size = 40.dp,
                        strong = false,
                        elevation = 3.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 12.dp, bottom = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Scroll to latest messages",
                            tint = colors.label,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            if (chat.isBlocked) {
                BlockedComposer(
                    chatTitle = chat.title,
                    onUnblock = {
                        scope.launch {
                            val ok = repo.blockUser(chat.id, false)
                            if (ok) onShowBanner("${chat.title} was unblocked", false) else onShowBanner("Couldn't unblock this user", true)
                        }
                    },
                )
            } else {
                MessageComposer(
                    input = input,
                    onInputChange = { input = it.take(4096) },
                    replyTarget = replyTarget,
                    editing = editing,
                    onCancelReply = { replyTarget = null },
                    onCancelEdit = {
                        editing = null
                        input = ""
                    },
                    onSend = { submitComposer() },
                    onAttach = {
                        if (editing != null) {
                            onShowBanner("Finish editing before attaching media", false)
                        } else {
                            showAttachSheet = true
                        }
                    },
                    onMic = { onShowBanner("Voice messages are coming in a later alpha", false) },
                )
            }
        }
    }

    actionMessage?.let { message ->
        ActionSheet(
            onDismiss = { actionMessage = null },
            title = "Message",
            actions = buildList {
                add(
                    SheetAction(
                        label = "Reply",
                        icon = Icons.Rounded.Reply,
                        onClick = { beginReply(message) },
                    ),
                )
                if (message.text.isNotBlank()) {
                    add(
                        SheetAction(
                            label = "Copy Text",
                            icon = Icons.Rounded.ContentCopy,
                            onClick = { copyMessage(message) },
                        ),
                    )
                }
                if (message.isOutgoing && message.kind == MessageKind.Text && message.text.isNotBlank()) {
                    add(
                        SheetAction(
                            label = "Edit",
                            icon = Icons.Rounded.Edit,
                            onClick = { beginEdit(message) },
                        ),
                    )
                }
                add(
                    SheetAction(
                        label = "Forward",
                        icon = Icons.Rounded.Forward,
                        onClick = { forwardMessage = message },
                    ),
                )
                add(
                    SheetAction(
                        label = if (message.isOutgoing) "Delete for Everyone" else "Delete for Me",
                        icon = Icons.Rounded.Delete,
                        destructive = true,
                        onClick = {
                            scope.launch {
                                val ok = repo.deleteMessage(chatId, message.id, message.isOutgoing)
                                if (ok) {
                                    if (editing?.id == message.id) {
                                        editing = null
                                        input = ""
                                    }
                                    if (replyTarget?.id == message.id) replyTarget = null
                                } else {
                                    onShowBanner("Couldn't delete this message", true)
                                }
                            }
                        },
                    ),
                )
            },
        )
    }

    if (showAttachSheet) {
        ActionSheet(
            onDismiss = { showAttachSheet = false },
            title = "Attach",
            actions = listOf(
                SheetAction(
                    label = "Photo",
                    icon = Icons.Rounded.Photo,
                    onClick = { photoPicker.launch("image/*") },
                ),
                SheetAction(
                    label = "Document",
                    icon = Icons.Rounded.Description,
                    onClick = { documentPicker.launch("*/*") },
                ),
            ),
        )
    }

    forwardMessage?.let { message ->
        ForwardSheet(
            chats = chats.sortedForDisplay(),
            onDismiss = { forwardMessage = null },
            onSelect = { target ->
                forwardMessage = null
                scope.launch {
                    val ok = repo.forwardMessage(chatId, message.id, target.id)
                    if (ok) {
                        onShowBanner("Forwarded to ${target.title}", false)
                    } else {
                        onShowBanner("Couldn't forward this message", true)
                    }
                }
            },
        )
    }
}

@Composable
private fun ConversationTopBar(
    chat: Chat,
    typing: Boolean,
    demoMode: Boolean,
    backUnread: Int,
    onBack: () -> Unit,
    onProfile: () -> Unit,
) {
    val colors = IosTheme.colors
    val subtitle = when {
        typing && chat.kind == ChatKind.Group -> "typing…"
        typing -> "typing…"
        chat.kind == ChatKind.Saved -> "your cloud storage"
        chat.kind == ChatKind.Group -> "${chat.memberCount ?: 0} members"
        chat.isOnline -> "online"
        else -> chat.lastSeenText ?: "last seen recently"
    }
    val subtitleAccent = typing || chat.isOnline
    val pillShape = RoundedCornerShape(percent = 50)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .height(46.dp),
    ) {
        // Circular frosted back button with the unread counter for other chats.
        Box(modifier = Modifier.align(Alignment.CenterStart)) {
            GlassCircleButton(
                onClick = onBack,
                size = 44.dp,
                strong = false,
                elevation = 3.dp,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Back",
                    tint = colors.label,
                    modifier = Modifier.size(26.dp),
                )
            }
            if (backUnread > 0) {
                RedCounterBadge(
                    count = backUnread,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 5.dp, y = (-4).dp),
                )
            }
        }

        // Centred glass title pill: chat name + status.
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 58.dp)
                .heightIn(max = 46.dp)
                .tgGlass(shape = pillShape, strong = false, elevation = 3.dp)
                .iosPressable(
                    haptic = HapticStyle.None,
                    pressScale = 0.98f,
                    highlightColor = colors.fillStrong.copy(alpha = 0.2f),
                    onClick = onProfile,
                )
                .padding(horizontal = 16.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = chat.title,
                        color = colors.label,
                        fontSize = 16.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (demoMode) {
                        Spacer(Modifier.width(5.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.accent)
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = "DEMO",
                                color = Color.White,
                                fontSize = 8.sp,
                                lineHeight = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.4.sp,
                            )
                        }
                    }
                }
                Text(
                    text = subtitle,
                    color = if (subtitleAccent) colors.accent else colors.secondaryLabel,
                    fontSize = 11.5.sp,
                    lineHeight = 14.sp,
                    fontWeight = if (subtitleAccent) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Circular frosted avatar button on the right.
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(44.dp)
                .tgGlass(shape = CircleShape, strong = false, elevation = 3.dp)
                .iosPressable(
                    haptic = HapticStyle.Light,
                    pressScale = 0.92f,
                    highlightColor = colors.fillStrong.copy(alpha = 0.2f),
                    onClick = onProfile,
                )
                .padding(3.dp),
            contentAlignment = Alignment.Center,
        ) {
            Avatar(
                title = chat.title,
                colorIndex = chat.colorIndex,
                size = 38.dp,
                isGroup = chat.kind == ChatKind.Group,
                isSaved = chat.kind == ChatKind.Saved,
                isOnline = chat.isOnline,
                showOnlineDot = false,
                ringColor = colors.avatarRing,
            )
        }
    }
}

@Composable
private fun ConversationConnectionStrip(state: ConnectionState) {
    val colors = IosTheme.colors
    val text = when (state) {
        ConnectionState.Connecting -> "Connecting to Telegram…"
        ConnectionState.WaitingForNetwork -> "Waiting for network…"
        ConnectionState.Offline -> "No connection — messages will send when you're back online"
        ConnectionState.Connected -> return
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .tgGlass(shape = RoundedCornerShape(percent = 50), strong = false, elevation = 2.dp)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (state == ConnectionState.Connecting) {
                IosSpinner(size = 13.dp, color = colors.warning)
            } else {
                Icon(
                    imageVector = Icons.Rounded.WifiOff,
                    contentDescription = null,
                    tint = colors.warning,
                    modifier = Modifier.size(14.dp),
                )
            }
            Spacer(Modifier.width(7.dp))
            Text(
                text = text,
                color = colors.warning,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EmptyConversation(
    chat: Chat,
    demoMode: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = IosTheme.colors
    val hint = when (chat.kind) {
        ChatKind.Saved -> "Forward messages here or send a note to yourself. Only you can see this chat."
        ChatKind.Group -> "This is the start of ${chat.title}. Send a message to say hello to the group."
        ChatKind.Private -> "No messages yet. Send a message to start the conversation with ${chat.title}."
    }
    Box(
        modifier = modifier.padding(horizontal = 34.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Avatar(
                title = chat.title,
                colorIndex = chat.colorIndex,
                size = 84.dp,
                isGroup = chat.kind == ChatKind.Group,
                isSaved = chat.kind == ChatKind.Saved,
                isOnline = chat.isOnline,
                showOnlineDot = chat.kind == ChatKind.Private && chat.isOnline,
                ringColor = colors.avatarRing,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = chat.title,
                color = colors.label,
                fontSize = 22.sp,
                lineHeight = 27.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = hint,
                color = colors.label.copy(alpha = 0.72f),
                fontSize = 14.5.sp,
                lineHeight = 21.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            val hintShape = RoundedCornerShape(14.dp)
            Box(
                modifier = Modifier
                    .clip(hintShape)
                    .glassSurface(
                        shape = hintShape,
                        tint = colors.glass,
                        borderTop = colors.glassBorder,
                        borderBottom = colors.glassBorderSoft,
                        glare = 0.7f,
                    )
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text(
                    text = if (demoMode) "Demo conversation · sample data only" else "Messages sync with your Telegram account",
                    color = colors.secondaryLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun BlockedComposer(
    chatTitle: String,
    onUnblock: () -> Unit,
) {
    val colors = IosTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .tgGlass(shape = RoundedCornerShape(22.dp), strong = false, elevation = 4.dp)
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Block,
                contentDescription = null,
                tint = colors.destructive,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "You blocked $chatTitle.",
                color = colors.secondaryLabel,
                fontSize = 14.5.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "Unblock",
                color = colors.accent,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .iosPressable(
                        haptic = HapticStyle.Light,
                        pressScale = 0.94f,
                        highlightColor = colors.fillStrong.copy(alpha = 0.25f),
                        onClick = onUnblock,
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun MessageComposer(
    input: String,
    onInputChange: (String) -> Unit,
    replyTarget: Message?,
    editing: Message?,
    onCancelReply: () -> Unit,
    onCancelEdit: () -> Unit,
    onSend: () -> Unit,
    onAttach: () -> Unit,
    onMic: () -> Unit,
) {
    val colors = IosTheme.colors
    val canSend = input.isNotBlank()
    val bannerMessage = editing ?: replyTarget
    val editingMode = editing != null

    // Floating glass composer: circular paperclip, glass input pill, circular mic/send.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        if (bannerMessage != null) {
            val accent = if (editingMode) colors.warning else colors.accent
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .tgGlass(shape = RoundedCornerShape(20.dp), strong = false, elevation = 3.dp)
                    .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(34.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
                Spacer(Modifier.width(9.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (editingMode) {
                            "Editing Message"
                        } else {
                            "Reply to ${if (replyTarget?.isOutgoing == true) "yourself" else replyTarget?.senderName.orEmpty()}"
                        },
                        color = accent,
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val snippet = when {
                        editingMode -> editing?.text.orEmpty()
                        replyTarget?.kind == MessageKind.Photo -> "Photo" + (replyTarget.text.takeIf { it.isNotBlank() }?.let { " · $it" } ?: "")
                        replyTarget?.kind == MessageKind.Video -> "Video" + (replyTarget.text.takeIf { it.isNotBlank() }?.let { " · $it" } ?: "")
                        replyTarget?.kind == MessageKind.Document -> replyTarget.media?.fileName ?: "Document"
                        else -> replyTarget?.text.orEmpty()
                    }
                    Text(
                        text = snippet,
                        color = colors.secondaryLabel,
                        fontSize = 13.5.sp,
                        lineHeight = 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .iosPressable(
                            haptic = HapticStyle.Light,
                            pressScale = 0.88f,
                            highlightColor = colors.fillStrong.copy(alpha = 0.25f),
                            onClick = { if (editingMode) onCancelEdit() else onCancelReply() },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = if (editingMode) "Cancel edit" else "Cancel reply",
                        tint = colors.secondaryLabel,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
        ) {
            GlassCircleButton(
                onClick = onAttach,
                size = 44.dp,
                strong = false,
                elevation = 4.dp,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AttachFile,
                    contentDescription = "Attach",
                    tint = colors.label,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            val inputShape = RoundedCornerShape(22.dp)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .tgGlass(shape = inputShape, strong = false, elevation = 4.dp)
                    .padding(start = 16.dp, end = 14.dp, top = 11.dp, bottom = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (input.isEmpty()) {
                        Text(
                            text = if (editingMode) "Edit message…" else "Message",
                            color = colors.secondaryLabel,
                            fontSize = 16.sp,
                            lineHeight = 21.sp,
                        )
                    }
                    BasicTextField(
                        value = input,
                        onValueChange = onInputChange,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(
                            color = colors.label,
                            fontSize = 16.sp,
                            lineHeight = 21.sp,
                            fontFamily = Inter,
                            fontWeight = FontWeight.Normal,
                        ),
                        cursorBrush = SolidColor(colors.accent),
                        maxLines = 5,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Send,
                        ),
                        keyboardActions = KeyboardActions(
                            onSend = { if (canSend) onSend() },
                        ),
                    )
                }
                if (input.isEmpty() && !editingMode) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Rounded.Keyboard,
                        contentDescription = null,
                        tint = colors.secondaryLabel,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            if (canSend) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .shadow(
                            elevation = 6.dp,
                            shape = CircleShape,
                            clip = false,
                            ambientColor = colors.outgoingGradientEnd.copy(alpha = 0.4f),
                            spotColor = colors.outgoingGradientEnd.copy(alpha = 0.4f),
                        )
                        .clip(CircleShape)
                        .glossySurface(
                            shape = CircleShape,
                            top = colors.outgoingGradientStart,
                            bottom = colors.outgoingGradientEnd,
                            glare = 0.7f,
                        )
                        .iosPressable(
                            haptic = HapticStyle.Light,
                            pressScale = 0.88f,
                            onClick = onSend,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Send,
                        contentDescription = "Send",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            } else {
                GlassCircleButton(
                    onClick = onMic,
                    size = 44.dp,
                    strong = false,
                    elevation = 4.dp,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Voice message",
                        tint = colors.label,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ForwardSheet(
    chats: List<Chat>,
    onDismiss: () -> Unit,
    onSelect: (Chat) -> Unit,
) {
    val colors = IosTheme.colors
    var query by remember { mutableStateOf("") }
    val filtered = remember(chats, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) chats
        else chats.filter { chat ->
            chat.title.lowercase().contains(q) || chat.username?.lowercase()?.contains(q) == true
        }
    }
    IosSheet(onDismiss = onDismiss) {
        SheetHeader(title = "Forward To", onClose = onDismiss)
        IosTextField(
            value = query,
            onValueChange = { query = it.take(80) },
            placeholder = "Search chats",
            leadingIcon = Icons.Rounded.Search,
            imeAction = ImeAction.Search,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Spacer(Modifier.height(8.dp))
        if (filtered.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.ChatBubbleOutline,
                title = "No Chats Found",
                message = "No conversation matches \"${query.trim()}\".",
                modifier = Modifier.padding(vertical = 18.dp),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 430.dp),
                contentPadding = PaddingValues(bottom = 8.dp),
            ) {
                items(filtered, key = { it.id }) { chat ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .iosPressable(
                                pressScale = 1f,
                                highlightColor = colors.fill,
                                onClick = { onSelect(chat) },
                            )
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Avatar(
                            title = chat.title,
                            colorIndex = chat.colorIndex,
                            size = 44.dp,
                            isGroup = chat.kind == ChatKind.Group,
                            isSaved = chat.kind == ChatKind.Saved,
                            isOnline = chat.isOnline,
                            showOnlineDot = chat.kind == ChatKind.Private && chat.isOnline,
                            ringColor = colors.background,
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = chat.title,
                                color = colors.label,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val subtitle = when {
                                chat.kind == ChatKind.Group -> "${chat.memberCount ?: 0} members"
                                chat.kind == ChatKind.Saved -> "Saved Messages"
                                !chat.username.isNullOrBlank() -> "@${chat.username}"
                                chat.isOnline -> "online"
                                else -> chat.lastSeenText ?: "private chat"
                            }
                            Text(
                                text = subtitle,
                                color = colors.secondaryLabel,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Forward,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    IosDivider(inset = 72.dp)
                }
            }
        }
    }
}

private fun queryDocumentMeta(context: Context, uri: Uri): Pair<String?, Long?> {
    var name: String? = null
    var size: Long? = null
    runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && !cursor.isNull(nameIndex)) name = cursor.getString(nameIndex)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) size = cursor.getLong(sizeIndex)
            }
        }
    }
    if (name.isNullOrBlank()) {
        name = uri.lastPathSegment?.substringAfterLast('/') ?: "Document"
    }
    return name to size
}
