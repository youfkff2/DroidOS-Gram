package com.droidosgram.app.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.droidosgram.app.core.ChatItem
import com.droidosgram.app.core.ContactItem
import com.droidosgram.app.core.TdEngine
import com.droidosgram.app.ui.components.Avatar
import com.droidosgram.app.ui.components.ChromeFade
import com.droidosgram.app.ui.components.EmojiText
import com.droidosgram.app.ui.components.EmptyState
import com.droidosgram.app.ui.components.GlassCircleButton
import com.droidosgram.app.ui.components.GlassTextField
import com.droidosgram.app.ui.components.PremiumStar
import com.droidosgram.app.ui.components.VerifiedBadge
import com.droidosgram.app.ui.components.chromeBlur
import com.droidosgram.app.ui.components.statusBarTopPadding
import com.droidosgram.app.ui.theme.DroidTheme
import com.droidosgram.app.ui.theme.TextStyles
import com.droidosgram.app.ui.theme.iosBackground
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch

private sealed interface SearchResult {
    data class Chat(val item: ChatItem) : SearchResult
    data class Contact(val item: ContactItem) : SearchResult
}

@Composable
fun SearchScreen(
    engine: TdEngine,
    chats: List<ChatItem>,
    contacts: List<ContactItem>,
    onBack: () -> Unit,
    onOpenChat: (Long) -> Unit,
) {
    val colors = DroidTheme.colors
    val hazeState = rememberHazeState()
    val hazeInput = remember(hazeState) { HazeInput.Sources(hazeState) }
    var query by rememberSaveable { mutableStateOf("") }
    var openingUserId by remember { mutableStateOf<Long?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val results = remember(query, chats, contacts) {
        val q = query.trim().lowercase().removePrefix("@")
        if (q.isEmpty()) {
            emptyList()
        } else {
            val chatHits = chats.filter { chat ->
                chat.title.lowercase().contains(q) ||
                    chat.username?.lowercase()?.contains(q) == true ||
                    chat.preview.lowercase().contains(q)
            }.take(20).map { SearchResult.Chat(it) }
            val contactHits = contacts.filter { contact ->
                contact.name.lowercase().contains(q) ||
                    contact.username?.lowercase()?.contains(q) == true ||
                    contact.phone?.contains(q) == true
            }.take(20).map { SearchResult.Contact(it) }
            chatHits + contactHits
        }
    }

    val headerHeight = statusBarTopPadding() + 58.dp

    Box(modifier = Modifier.fillMaxSize().iosBackground()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
                .padding(top = headerHeight + 4.dp),
        ) {
            if (error != null) {
                Text(
                    text = error ?: "",
                    style = TextStyles.footnote,
                    color = colors.destructive,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
            }

            when {
                query.isBlank() -> EmptyState(
                    icon = Icons.Rounded.Search,
                    title = "Search DroidOSGram",
                    subtitle = "Find chats by name, @username or message preview, and contacts by name or phone.",
                    modifier = Modifier.weight(1f),
                )
                results.isEmpty() -> EmptyState(
                    icon = Icons.Rounded.Search,
                    title = "No results",
                    subtitle = "Nothing matches “${query.trim()}”.",
                    modifier = Modifier.weight(1f),
                )
                else -> LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    items(items = results, key = { result ->
                        when (result) {
                            is SearchResult.Chat -> "chat_${result.item.id}"
                            is SearchResult.Contact -> "user_${result.item.userId}"
                        }
                    }) { result ->
                        when (result) {
                            is SearchResult.Chat -> SearchRow(
                                title = result.item.title,
                                subtitle = result.item.preview.ifBlank {
                                    if (result.item.isChannel) "Channel" else if (result.item.isGroup) "Group" else "Chat"
                                },
                                avatarPath = result.item.avatarPath,
                                isSaved = result.item.isSaved,
                                isVerified = result.item.isVerified,
                                isPremium = result.item.isPremiumUser,
                                isOnline = result.item.isOnline && result.item.isPrivate,
                                isChannel = result.item.isChannel,
                                onClick = { onOpenChat(result.item.id) },
                            )
                            is SearchResult.Contact -> SearchRow(
                                title = result.item.name,
                                subtitle = listOfNotNull(
                                    result.item.username?.let { "@$it" },
                                    result.item.phone,
                                ).joinToString(" · ").ifBlank { "Contact" },
                                avatarPath = result.item.avatarPath,
                                isSaved = false,
                                isVerified = false,
                                isPremium = result.item.isPremium,
                                isOnline = result.item.isOnline,
                                isChannel = false,
                                busy = openingUserId == result.item.userId,
                                onClick = {
                                    if (openingUserId != null) return@SearchRow
                                    openingUserId = result.item.userId
                                    error = null
                                    scope.launch {
                                        val chatId = engine.openPrivateChat(result.item.userId)
                                        openingUserId = null
                                        if (chatId != null) onOpenChat(chatId) else error = "Couldn't open a chat with ${result.item.name}."
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .chromeBlur(hazeState, ChromeFade.Bottom)
                .statusBarsPadding()
                .padding(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassCircleButton(
                input = hazeInput,
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
                size = 42.dp,
            )
            Spacer(Modifier.width(8.dp))
            GlassTextField(
                value = query,
                onValueChange = {
                    query = it
                    error = null
                },
                placeholder = "Search chats and contacts",
                leadingIcon = Icons.Rounded.Search,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                onDone = {},
                trailing = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                } else null,
                modifier = Modifier.weight(1f).focusRequester(focusRequester),
                minHeight = 42.dp,
                hazeInput = hazeInput,
            )
        }
    }
}

@Composable
private fun SearchRow(
    title: String,
    subtitle: String,
    avatarPath: String?,
    isSaved: Boolean,
    isVerified: Boolean,
    isPremium: Boolean,
    isOnline: Boolean,
    isChannel: Boolean,
    onClick: () -> Unit,
    busy: Boolean = false,
) {
    val colors = DroidTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !busy, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(
            title = title,
            path = avatarPath,
            size = 48.dp,
            isSaved = isSaved,
            isOnline = isOnline,
            showOnlineDot = isOnline,
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EmojiText(
                    text = title,
                    style = TextStyles.headline,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (isVerified) {
                    Spacer(Modifier.width(4.dp))
                    VerifiedBadge(size = 15.dp)
                }
                if (isPremium) {
                    Spacer(Modifier.width(3.dp))
                    PremiumStar(size = 15.dp)
                }
            }
            EmojiText(
                text = subtitle,
                style = TextStyles.footnote,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (busy) {
            CircularProgressIndicator(color = colors.accent, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
        }
    }
}
