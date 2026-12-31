package com.droidosgram.app.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PeopleOutline
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidosgram.app.core.ChatItem
import com.droidosgram.app.core.ContactItem
import com.droidosgram.app.core.Me
import com.droidosgram.app.core.TdEngine
import com.droidosgram.app.ui.chats.ChatListScreen
import com.droidosgram.app.ui.components.liquidGlass
import com.droidosgram.app.ui.contacts.ContactsScreen
import com.droidosgram.app.ui.settings.SettingsScreen
import com.droidosgram.app.ui.theme.AppPrefs
import com.droidosgram.app.ui.theme.DroidTheme
import com.droidosgram.app.ui.theme.TextStyles
import com.droidosgram.app.ui.theme.iosBackground
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape
import dev.chrisbanes.haze.rememberHazeState

@Composable
fun HomeScreen(
    engine: TdEngine,
    me: Me?,
    chats: List<ChatItem>,
    contacts: List<ContactItem>,
    loadingChats: Boolean,
    connection: String?,
    prefs: AppPrefs,
    onOpenChat: (Long) -> Unit,
    onOpenSearch: () -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var settingsDetail by rememberSaveable { mutableStateOf(false) }
    val unreadTotal = remember(chats) { chats.sumOf { it.unreadCount }.coerceAtMost(999) }
    val hazeState = rememberHazeState()
    BackHandler(enabled = tab != 0) { tab = 0 }

    Box(modifier = Modifier.fillMaxSize().iosBackground()) {
        when (tab) {
            0 -> ChatListScreen(
                engine = engine,
                me = me,
                chats = chats,
                loading = loadingChats,
                connection = connection,
                hazeState = hazeState,
                onOpenChat = onOpenChat,
                onOpenSearch = onOpenSearch,
                onOpenSettings = { tab = 2 },
            )
            1 -> ContactsScreen(
                engine = engine,
                contacts = contacts,
                hazeState = hazeState,
                onOpenChat = onOpenChat,
            )
            else -> SettingsScreen(
                engine = engine,
                me = me,
                prefs = prefs,
                hazeState = hazeState,
                onOpenChat = onOpenChat,
                onDetailChanged = { settingsDetail = it },
            )
        }

        if (!(tab == 2 && settingsDetail)) {
            FloatingTabBar(
                selected = tab,
                unreadTotal = unreadTotal,
                hazeState = hazeState,
                onSelect = { tab = it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun FloatingTabBar(
    selected: Int,
    unreadTotal: Int,
    hazeState: HazeState,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hazeInput = remember(hazeState) { HazeInput.Sources(hazeState) }
    Row(
        modifier = modifier
            .widthIn(max = 380.dp)
            .fillMaxWidth()
            .height(64.dp)
            .liquidGlass(
                input = hazeInput,
                shape = ContinuousRoundedCornerShape(32.dp),
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TabItem(
            label = "Chats",
            icon = Icons.Rounded.ChatBubble,
            iconOutline = Icons.Rounded.ChatBubbleOutline,
            selected = selected == 0,
            badge = unreadTotal,
            onClick = { onSelect(0) },
            modifier = Modifier.weight(1f),
        )
        TabItem(
            label = "Contacts",
            icon = Icons.Rounded.People,
            iconOutline = Icons.Rounded.PeopleOutline,
            selected = selected == 1,
            badge = 0,
            onClick = { onSelect(1) },
            modifier = Modifier.weight(1f),
        )
        TabItem(
            label = "Settings",
            icon = Icons.Rounded.Settings,
            iconOutline = Icons.Rounded.Settings,
            selected = selected == 2,
            badge = 0,
            onClick = { onSelect(2) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun TabItem(
    label: String,
    icon: ImageVector,
    iconOutline: ImageVector,
    selected: Boolean,
    badge: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DroidTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(if (selected) colors.accent.copy(alpha = 0.13f) else Color.Transparent)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        Box {
            Icon(
                imageVector = if (selected) icon else iconOutline,
                contentDescription = label,
                tint = if (selected) colors.accent else colors.textSecondary,
                modifier = Modifier.size(22.dp),
            )
            if (badge > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 0.dp)
                        .widthIn(min = 16.dp)
                        .height(16.dp)
                        .clip(CircleShape)
                        .background(colors.destructive)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (badge > 99) "99+" else badge.toString(),
                        style = TextStyles.caption2.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = TextStyles.caption2.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
            color = if (selected) colors.accent else colors.textSecondary,
            fontSize = 11.sp,
        )
    }
}
