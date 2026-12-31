package com.droidosgram.app.ui.search

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidosgram.app.core.data.TelegramRepository
import com.droidosgram.app.core.data.sortedForDisplay
import com.droidosgram.app.core.model.Chat
import com.droidosgram.app.core.model.ChatKind
import com.droidosgram.app.core.model.Contact
import com.droidosgram.app.core.model.Message
import com.droidosgram.app.core.model.MessageSearchResult
import com.droidosgram.app.core.model.previewText
import com.droidosgram.app.core.model.toPreview
import com.droidosgram.app.ui.components.Avatar
import com.droidosgram.app.ui.components.EmptyState
import com.droidosgram.app.ui.components.GlassCircleButton
import com.droidosgram.app.ui.components.HairlineDivider
import com.droidosgram.app.ui.components.HapticStyle
import com.droidosgram.app.ui.components.IosSpinner
import com.droidosgram.app.ui.components.IosTextField
import com.droidosgram.app.ui.components.UnreadBadge
import com.droidosgram.app.ui.components.iosPressable
import com.droidosgram.app.ui.theme.IosTheme
import com.droidosgram.app.ui.util.formatChatListTime
import kotlinx.coroutines.delay

@Composable
fun SearchScreen(
    repo: TelegramRepository,
    chats: List<Chat>,
    contacts: List<Contact>,
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenContactChat: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IosTheme.colors
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var query by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var chatResults by remember { mutableStateOf<List<Chat>>(emptyList()) }
    var messageResults by remember { mutableStateOf<List<MessageSearchResult>>(emptyList()) }
    var searchedQuery by remember { mutableStateOf("") }

    BackHandler(onBack = onBack)

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
        keyboard?.show()
    }

    val trimmed = query.trim()
    LaunchedEffect(trimmed) {
        if (trimmed.isEmpty()) {
            loading = false
            chatResults = emptyList()
            messageResults = emptyList()
            searchedQuery = ""
            return@LaunchedEffect
        }
        loading = true
        delay(170)
        val chatsFound = runCatching { repo.searchChats(trimmed) }.getOrDefault(emptyList())
        val messagesFound = runCatching { repo.searchMessages(trimmed) }.getOrDefault(emptyList())
        chatResults = chatsFound
        messageResults = messagesFound
        searchedQuery = trimmed
        loading = false
    }

    val contactResults = remember(contacts, trimmed) {
        if (trimmed.isEmpty()) emptyList()
        else contacts.filter { contact ->
            contact.fullName.lowercase().contains(trimmed.lowercase()) ||
                contact.username?.lowercase()?.contains(trimmed.lowercase()) == true ||
                contact.phone?.contains(trimmed) == true
        }.take(12)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .imePadding(),
    ) {
        // Official Telegram-iOS search header: circular glass back + glass search pill.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 12.dp, end = 14.dp, top = 6.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassCircleButton(
                onClick = onBack,
                size = 42.dp,
                strong = true,
                elevation = 4.dp,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Back",
                    tint = colors.label,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            IosTextField(
                value = query,
                onValueChange = { query = it.take(120) },
                placeholder = "Search",
                leadingIcon = Icons.Rounded.Search,
                imeAction = ImeAction.Search,
                onImeAction = { keyboard?.hide() },
                minHeight = 42.dp,
                shape = RoundedCornerShape(percent = 50),
                glassTint = colors.glassStrong,
                trailing = when {
                    loading && trimmed.isNotEmpty() -> {
                        { IosSpinner(size = 18.dp) }
                    }
                    query.isNotEmpty() -> {
                        {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .iosPressable(
                                        haptic = HapticStyle.Light,
                                        pressScale = 0.86f,
                                        onClick = { query = "" },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = colors.secondaryLabel,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                    else -> null
                },
                modifier = Modifier.weight(1f).focusRequester(focusRequester),
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            if (trimmed.isEmpty()) {
                item(key = "search-hint") {
                    Text(
                        text = "Search across your chats, contacts and message history. Try a name, @username, or a phrase.",
                        color = colors.secondaryLabel,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    )
                }
                val recent = chats.sortedForDisplay().take(4)
                if (recent.isNotEmpty()) {
                    item(key = "recent-header") { SearchSectionHeader("Recent Chats") }
                    item(key = "recent-list") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            recent.forEachIndexed { index, chat ->
                                SearchChatRow(chat = chat, onClick = { onOpenChat(chat.id) })
                                if (index < recent.lastIndex) HairlineDivider(startIndent = 76.dp)
                            }
                        }
                    }
                }
            } else if (!loading && contactResults.isEmpty() && chatResults.isEmpty() && messageResults.isEmpty()) {
                item(key = "search-empty") {
                    EmptyState(
                        icon = Icons.Rounded.Search,
                        title = "No Results",
                        message = "Nothing matches \"$trimmed\". Check the spelling or try a different name, username, or phrase.",
                        modifier = Modifier.padding(top = 48.dp),
                    )
                }
            } else {
                if (contactResults.isNotEmpty()) {
                    item(key = "contacts-header") { SearchSectionHeader("Contacts") }
                    item(key = "contacts-list") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            contactResults.forEachIndexed { index, contact ->
                                SearchContactRow(contact = contact, onClick = { onOpenContactChat(contact.chatId) })
                                if (index < contactResults.lastIndex) HairlineDivider(startIndent = 76.dp)
                            }
                        }
                    }
                }
                if (chatResults.isNotEmpty()) {
                    item(key = "chats-header") { SearchSectionHeader("Chats") }
                    item(key = "chats-list") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            chatResults.forEachIndexed { index, chat ->
                                SearchChatRow(chat = chat, onClick = { onOpenChat(chat.id) })
                                if (index < chatResults.lastIndex) HairlineDivider(startIndent = 76.dp)
                            }
                        }
                    }
                }
                if (messageResults.isNotEmpty()) {
                    item(key = "messages-header") { SearchSectionHeader("Messages") }
                    item(key = "messages-list") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            messageResults.forEachIndexed { index, result ->
                                SearchMessageRow(
                                    result = result,
                                    query = searchedQuery.ifEmpty { trimmed },
                                    onClick = { onOpenChat(result.chat.id) },
                                )
                                if (index < messageResults.lastIndex) HairlineDivider(startIndent = 76.dp)
                            }
                        }
                    }
                }
                if (loading && chatResults.isEmpty() && messageResults.isEmpty() && contactResults.isEmpty()) {
                    item(key = "search-loading") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IosSpinner(size = 20.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Searching…", color = colors.secondaryLabel, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSectionHeader(title: String) {
    val colors = IosTheme.colors
    Text(
        text = title,
        color = colors.secondaryLabel,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 6.dp),
    )
}

@Composable
private fun SearchContactRow(
    contact: Contact,
    onClick: () -> Unit,
) {
    val colors = IosTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp)
            .iosPressable(pressScale = 1f, highlightColor = colors.fill.copy(alpha = 0.7f), onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(
            title = contact.fullName,
            colorIndex = contact.colorIndex,
            size = 48.dp,
            isOnline = contact.isOnline,
            showOnlineDot = true,
            ringColor = colors.background,
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = contact.fullName,
                color = colors.label,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle = when {
                contact.isOnline -> "online"
                !contact.username.isNullOrBlank() -> "@${contact.username}"
                else -> contact.phone.orEmpty()
            }
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    color = if (contact.isOnline) colors.online else colors.secondaryLabel,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SearchChatRow(
    chat: Chat,
    onClick: () -> Unit,
) {
    val colors = IosTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .iosPressable(pressScale = 1f, highlightColor = colors.fill.copy(alpha = 0.7f), onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(
            title = chat.title,
            colorIndex = chat.colorIndex,
            size = 48.dp,
            isGroup = chat.kind == ChatKind.Group,
            isSaved = chat.kind == ChatKind.Saved,
            isOnline = chat.isOnline,
            showOnlineDot = chat.kind == ChatKind.Private,
            ringColor = colors.background,
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = chat.title,
                    color = colors.label,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                chat.lastMessage?.let { preview ->
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = formatChatListTime(preview.timestamp),
                        color = colors.secondaryLabel,
                        fontSize = 13.sp,
                    )
                }
            }
            val preview = chat.lastMessage
            if (preview != null) {
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val prefix = when {
                        preview.isOutgoing -> "You: "
                        chat.kind == ChatKind.Group && preview.senderName != null -> "${preview.senderName}: "
                        else -> ""
                    }
                    Text(
                        text = prefix + previewText(preview),
                        color = colors.secondaryLabel,
                        fontSize = 14.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (chat.unreadCount > 0) {
                        Spacer(Modifier.width(8.dp))
                        UnreadBadge(count = chat.unreadCount, muted = chat.isMuted)
                    }
                }
            } else if (!chat.username.isNullOrBlank()) {
                Text(
                    text = "@${chat.username}",
                    color = colors.secondaryLabel,
                    fontSize = 14.5.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun SearchMessageRow(
    result: MessageSearchResult,
    query: String,
    onClick: () -> Unit,
) {
    val colors = IosTheme.colors
    val chat = result.chat
    val message = result.message
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 78.dp)
            .iosPressable(pressScale = 1f, highlightColor = colors.fill.copy(alpha = 0.7f), onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Avatar(
            title = chat.title,
            colorIndex = chat.colorIndex,
            size = 48.dp,
            isGroup = chat.kind == ChatKind.Group,
            isSaved = chat.kind == ChatKind.Saved,
            ringColor = colors.background,
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = chat.title,
                    color = colors.label,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = formatChatListTime(message.timestamp),
                    color = colors.secondaryLabel,
                    fontSize = 13.sp,
                )
            }
            if (!message.isOutgoing && (chat.kind == ChatKind.Group || message.senderName != chat.title)) {
                Spacer(Modifier.height(1.dp))
                Text(
                    text = message.senderName,
                    color = colors.secondaryLabel,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(2.dp))
            val snippet = messageBodyForSearch(message)
            Text(
                text = highlightMatch(snippet, query, colors.accent),
                color = colors.secondaryLabel,
                fontSize = 14.5.sp,
                lineHeight = 19.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun messageBodyForSearch(message: Message): String = when {
    message.text.isNotBlank() -> message.text
    message.media?.fileName != null -> "File · ${message.media?.fileName}"
    else -> previewText(message.toPreview())
}

private fun highlightMatch(text: String, query: String, highlight: Color): AnnotatedString {
    val q = query.trim()
    if (q.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        var start = 0
        while (start < text.length) {
            val index = text.indexOf(q, startIndex = start, ignoreCase = true)
            if (index < 0) {
                append(text.substring(start))
                break
            }
            if (index > start) append(text.substring(start, index))
            pushStyle(SpanStyle(color = highlight, fontWeight = FontWeight.SemiBold))
            append(text.substring(index, index + q.length))
            pop()
            start = index + q.length
        }
    }
}
