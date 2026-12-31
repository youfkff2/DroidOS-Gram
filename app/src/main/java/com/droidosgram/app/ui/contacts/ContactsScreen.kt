package com.droidosgram.app.ui.contacts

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.droidosgram.app.core.ContactItem
import com.droidosgram.app.core.TdEngine
import com.droidosgram.app.ui.components.Avatar
import com.droidosgram.app.ui.components.EmojiText
import com.droidosgram.app.ui.components.EmptyState
import com.droidosgram.app.ui.components.GlassTextField
import com.droidosgram.app.ui.components.LargeTitleHeader
import com.droidosgram.app.ui.components.LargeTitleSearchHeaderHeight
import com.droidosgram.app.ui.components.PremiumStar
import com.droidosgram.app.ui.components.statusBarTopPadding
import com.droidosgram.app.ui.theme.DroidTheme
import com.droidosgram.app.ui.theme.TextStyles
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch

@Composable
fun ContactsScreen(
    engine: TdEngine,
    contacts: List<ContactItem>,
    hazeState: HazeState,
    onOpenChat: (Long) -> Unit,
) {
    val colors = DroidTheme.colors
    val listState = rememberLazyListState()
    val hazeInput = remember(hazeState) { HazeInput.Sources(hazeState) }
    var query by remember { mutableStateOf("") }
    var openingUserId by remember { mutableStateOf<Long?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val collapsed by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8
        }
    }

    val filtered = remember(contacts, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) contacts
        else contacts.filter { contact ->
            contact.name.lowercase().contains(q) ||
                contact.username?.lowercase()?.contains(q) == true ||
                contact.phone?.contains(q) == true
        }
    }

    val headerHeight = statusBarTopPadding() + LargeTitleSearchHeaderHeight + if (error != null) 24.dp else 0.dp

    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize().hazeSource(hazeState)) {
            when {
                contacts.isEmpty() -> EmptyState(
                    icon = Icons.Rounded.PersonAdd,
                    title = "No contacts yet",
                    subtitle = "Your Telegram contacts will appear here once they're synced.",
                    modifier = Modifier.padding(top = headerHeight, bottom = 90.dp),
                )
                filtered.isEmpty() -> EmptyState(
                    icon = Icons.Rounded.Search,
                    title = "No matches",
                    subtitle = "No contact matches “${query.trim()}”.",
                    modifier = Modifier.padding(top = headerHeight, bottom = 90.dp),
                )
                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = headerHeight + 6.dp, bottom = 120.dp),
                ) {
                    items(items = filtered, key = { it.userId }) { contact ->
                        ContactRow(
                            contact = contact,
                            busy = openingUserId == contact.userId,
                            onClick = {
                                if (openingUserId != null) return@ContactRow
                                openingUserId = contact.userId
                                error = null
                                scope.launch {
                                    val chatId = engine.openPrivateChat(contact.userId)
                                    openingUserId = null
                                    if (chatId != null) {
                                        onOpenChat(chatId)
                                    } else {
                                        error = "Couldn't open a chat with ${contact.name}."
                                    }
                                }
                            },
                        )
                        Box(
                            modifier = Modifier
                                .padding(start = 78.dp, end = 16.dp)
                                .fillMaxWidth()
                                .height(0.6.dp)
                                .background(colors.separator),
                        )
                    }
                }
            }
        }

        LargeTitleHeader(
            hazeState = hazeState,
            title = "Contacts",
            collapsed = collapsed,
            modifier = Modifier.align(Alignment.TopCenter),
            bottomContent = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    GlassTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = "Search contacts",
                        leadingIcon = Icons.Rounded.Search,
                        modifier = Modifier.fillMaxWidth(),
                        minHeight = 42.dp,
                        hazeInput = hazeInput,
                    )
                    if (error != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = error.orEmpty(),
                            style = TextStyles.footnote,
                            color = colors.destructive,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            },
        )
    }
}

@Composable
private fun ContactRow(contact: ContactItem, busy: Boolean, onClick: () -> Unit) {
    val colors = DroidTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !busy, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(
            title = contact.name,
            path = contact.avatarPath,
            size = 50.dp,
            isOnline = contact.isOnline,
            showOnlineDot = true,
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EmojiText(
                    text = contact.name,
                    style = TextStyles.headline,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (contact.isPremium) {
                    Spacer(Modifier.width(4.dp))
                    PremiumStar(size = 15.dp)
                }
            }
            val secondary = listOfNotNull(
                contact.username?.let { "@$it" },
                contact.phone,
            ).joinToString(" · ")
            if (secondary.isNotBlank()) {
                EmojiText(
                    text = secondary,
                    style = TextStyles.footnote,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (busy) {
            CircularProgressIndicator(color = colors.accent, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
        }
    }
}
