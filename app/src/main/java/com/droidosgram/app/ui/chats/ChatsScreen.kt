package com.droidosgram.app.ui.chats

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MarkChatRead
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidosgram.app.core.data.ConnectionState
import com.droidosgram.app.core.data.RepositoryMode
import com.droidosgram.app.core.data.TelegramRepository
import com.droidosgram.app.core.data.matchesFolder
import com.droidosgram.app.core.data.sortedForDisplay
import com.droidosgram.app.core.model.Chat
import com.droidosgram.app.core.model.ChatFolder
import com.droidosgram.app.core.model.ChatKind
import com.droidosgram.app.core.model.MessageKind
import com.droidosgram.app.core.model.Story
import com.droidosgram.app.core.model.UserProfile
import com.droidosgram.app.core.model.previewText
import com.droidosgram.app.ui.components.ActionSheet
import com.droidosgram.app.ui.components.Avatar
import com.droidosgram.app.ui.components.DeliveryTicks
import com.droidosgram.app.ui.components.EmptyState
import com.droidosgram.app.ui.components.GlassPillButton
import com.droidosgram.app.ui.components.HairlineDivider
import com.droidosgram.app.ui.components.HapticStyle
import com.droidosgram.app.ui.components.IosSpinner
import com.droidosgram.app.ui.components.SheetAction
import com.droidosgram.app.ui.components.TelegramTopBar
import com.droidosgram.app.ui.components.UnreadBadge
import com.droidosgram.app.ui.components.glassBackdrop
import com.droidosgram.app.ui.components.iosPressable
import com.droidosgram.app.ui.components.rememberIosHaptics
import com.droidosgram.app.ui.components.tgGlass
import com.droidosgram.app.ui.theme.IosTheme
import com.droidosgram.app.ui.util.formatChatListTime
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatsScreen(
    repo: TelegramRepository,
    chats: List<Chat>,
    connection: ConnectionState,
    bottomPadding: Dp,
    onOpenChat: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onNewChat: () -> Unit,
    onOpenStories: (Int) -> Unit,
    onShowBanner: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IosTheme.colors
    val scope = rememberCoroutineScope()
    val folders by repo.folders.collectAsState()
    val stories by repo.stories.collectAsState()
    val currentUser by repo.currentUser.collectAsState()
    val listState = rememberLazyListState()
    var selectedFolderId by rememberSaveable { mutableStateOf("all") }
    var actionChat by remember { mutableStateOf<Chat?>(null) }
    var deleteChat by remember { mutableStateOf<Chat?>(null) }
    var editSheet by remember { mutableStateOf(false) }

    val selectedFolder = folders.firstOrNull { it.id == selectedFolderId }?.id ?: "all"
    val filtered = remember(chats, selectedFolder) {
        chats.filter { it.matchesFolder(selectedFolder) }.sortedForDisplay()
    }
    val demoMode = repo.mode == RepositoryMode.Demo
    val unreadChats = remember(chats) { chats.filter { it.unreadCount > 0 } }

    // Index of the stories row in the list; above it sit optional strips.
    val storiesIndex = (if (demoMode) 1 else 0) + (if (connection != ConnectionState.Connected) 1 else 0)
    val storiesScrolledAway by remember(storiesIndex) {
        derivedStateOf {
            val index = listState.firstVisibleItemIndex
            index > storiesIndex || (index == storiesIndex && listState.firstVisibleItemScrollOffset > 44)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .glassBackdrop(),
    ) {
        ChatsTopBar(
            showMiniStories = storiesScrolledAway && stories.isNotEmpty(),
            miniStories = stories.take(2),
            onEdit = { editSheet = true },
            onNewChat = onNewChat,
        )

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding + 10.dp),
        ) {
            if (demoMode) {
                item(key = "demo-strip") {
                    DemoModeStrip()
                }
            }

            if (connection != ConnectionState.Connected) {
                item(key = "connection-strip") {
                    ConnectionStrip(connection)
                }
            }

            item(key = "stories") {
                StoriesRow(
                    user = currentUser,
                    stories = stories,
                    onMyStory = { onOpenStories(0) },
                    onOpenStory = { index -> onOpenStories(index + 1) },
                )
            }

            // Folder strip stays pinned under the header once the stories row scrolls away.
            stickyHeader(key = "folders") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.background)
                        .padding(vertical = 4.dp),
                ) {
                    FolderStrip(
                        folders = folders,
                        selectedId = selectedFolder,
                        chats = chats,
                        onSelect = { selectedFolderId = it },
                    )
                }
            }

            if (filtered.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        icon = Icons.Rounded.ChatBubbleOutline,
                        title = when (selectedFolder) {
                            "unread" -> "All Caught Up"
                            "all" -> "No Chats Yet"
                            else -> "Nothing Here Yet"
                        },
                        message = when (selectedFolder) {
                            "unread" -> "You have no unread conversations. Enjoy the quiet."
                            "all" -> "Start a conversation from Contacts or search for someone."
                            else -> "No conversations match this folder right now."
                        },
                        modifier = Modifier.padding(top = 36.dp),
                    )
                }
            } else {
                items(items = filtered, key = { it.id }) { chat ->
                    SwipeableChatRow(
                        chat = chat,
                        onOpen = {
                            if (chat.unreadCount > 0) {
                                scope.launch { repo.markAsRead(chat.id) }
                            }
                            onOpenChat(chat.id)
                        },
                        onLongPress = { actionChat = chat },
                        onMuteToggle = {
                            scope.launch {
                                val ok = repo.setMuted(chat.id, !chat.isMuted)
                                if (!ok) onShowBanner("Couldn't update notification settings", true)
                            }
                        },
                        onDelete = { deleteChat = chat },
                    )
                }
            }
        }
    }

    if (editSheet) {
        ActionSheet(
            onDismiss = { editSheet = false },
            title = "Chats",
            message = "${chats.size} chats · ${unreadChats.size} unread",
            actions = listOf(
                SheetAction(
                    label = if (unreadChats.isEmpty()) "All Chats Read" else "Mark All as Read",
                    icon = Icons.Rounded.MarkChatRead,
                    enabled = unreadChats.isNotEmpty(),
                    onClick = {
                        scope.launch {
                            unreadChats.forEach { chat -> repo.markAsRead(chat.id) }
                        }
                    },
                ),
                SheetAction(
                    label = "New Chat",
                    icon = Icons.Rounded.Create,
                    onClick = onNewChat,
                ),
            ),
        )
    }

    actionChat?.let { chat ->
        ActionSheet(
            onDismiss = { actionChat = null },
            title = chat.title,
            message = when {
                chat.kind == ChatKind.Group && chat.memberCount != null -> "${chat.memberCount} members"
                chat.username != null -> "@${chat.username}"
                chat.phone != null -> chat.phone
                else -> null
            },
            actions = listOf(
                SheetAction(
                    label = if (chat.isPinned) "Unpin Chat" else "Pin Chat",
                    icon = Icons.Rounded.PushPin,
                    onClick = {
                        scope.launch {
                            val ok = repo.setPinned(chat.id, !chat.isPinned)
                            if (!ok) onShowBanner("Couldn't update pinned chats", true)
                        }
                    },
                ),
                SheetAction(
                    label = if (chat.isMuted) "Unmute Notifications" else "Mute Notifications",
                    icon = if (chat.isMuted) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                    onClick = {
                        scope.launch {
                            val ok = repo.setMuted(chat.id, !chat.isMuted)
                            if (!ok) onShowBanner("Couldn't update notification settings", true)
                        }
                    },
                ),
                if (chat.unreadCount > 0) {
                    SheetAction(
                        label = "Mark as Read",
                        icon = Icons.Rounded.MarkChatRead,
                        onClick = {
                            scope.launch { repo.markAsRead(chat.id) }
                        },
                    )
                } else {
                    SheetAction(
                        label = "Mark as Unread",
                        icon = Icons.Rounded.MarkChatRead,
                        enabled = false,
                        onClick = {},
                    )
                },
                SheetAction(
                    label = "Delete Chat",
                    icon = Icons.Rounded.Delete,
                    destructive = true,
                    onClick = { deleteChat = chat },
                ),
            ),
        )
    }

    deleteChat?.let { chat ->
        ActionSheet(
            onDismiss = { deleteChat = null },
            title = "Delete Chat?",
            message = "\"${chat.title}\" will be removed from your chat list along with your copy of its history. " +
                if (demoMode) "This can't be undone in Demo Mode." else "This can't be undone.",
            actions = listOf(
                SheetAction(
                    label = "Delete Chat",
                    icon = Icons.Rounded.Delete,
                    destructive = true,
                    onClick = {
                        scope.launch {
                            val ok = repo.deleteChat(chat.id)
                            if (ok) onShowBanner("Chat deleted", false) else onShowBanner("Couldn't delete this chat", true)
                        }
                    },
                ),
            ),
        )
    }
}

@Composable
private fun ChatsTopBar(
    showMiniStories: Boolean,
    miniStories: List<Story>,
    onEdit: () -> Unit,
    onNewChat: () -> Unit,
) {
    val colors = IosTheme.colors
    TelegramTopBar(
        height = 54.dp,
        left = {
            GlassPillButton(
                text = "Edit",
                onClick = onEdit,
                height = 46.dp,
                horizontalPadding = 17.dp,
                fontSize = 16.5.sp,
            )
        },
        right = {
            val capsuleShape = RoundedCornerShape(percent = 50)
            Row(
                modifier = Modifier
                    .height(46.dp)
                    .tgGlass(shape = capsuleShape, strong = true)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                TopCapsuleIcon(Icons.Rounded.AddCircleOutline, "New chat", onNewChat)
                TopCapsuleIcon(Icons.Rounded.Create, "New message", onNewChat)
            }
        },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Collapsed stories peek: two overlapping mini avatars beside the title once
            // the stories strip has scrolled under the header (App Store "Public" frame).
            if (showMiniStories && miniStories.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy((-9).dp)) {
                    miniStories.forEach { story -> MiniStoryAvatar(story) }
                }
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = "Chats",
                color = colors.label,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.width(3.dp))
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

@Composable
private fun TopCapsuleIcon(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val colors = IosTheme.colors
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .iosPressable(
                haptic = HapticStyle.Light,
                pressScale = 0.9f,
                highlightColor = colors.fillStrong.copy(alpha = 0.3f),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colors.label,
            modifier = Modifier.size(24.dp),
        )
    }
}

private val StoryRingGradients = listOf(
    listOf(Color(0xFFFF5FA2), Color(0xFFC135FF), Color(0xFF4C7DFF)),
    listOf(Color(0xFF2BC7C3), Color(0xFF49D17A), Color(0xFFFFB13B)),
    listOf(Color(0xFF3D9BFF), Color(0xFF35C8D8), Color(0xFF6BE0B4)),
    listOf(Color(0xFFFF8A3D), Color(0xFFFF4E7A), Color(0xFFB54BFF)),
    listOf(Color(0xFFFFC53D), Color(0xFFFF7A45), Color(0xFFE0457B)),
)

/** Gradient story ring with a background-coloured gap around the avatar. */
@Composable
private fun StoryRing(
    colorIndex: Int,
    hasUnread: Boolean,
    size: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = IosTheme.colors
    val ringStroke = 2.6.dp
    val brush = if (hasUnread) {
        val g = StoryRingGradients[colorIndex.mod(StoryRingGradients.size)]
        Brush.sweepGradient(listOf(g[0], g[1], g[2], g[1], g[0]))
    } else {
        SolidColor(if (colors.isDark) Color(0xFF48484A) else Color(0xFFD4D4DA))
    }
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = ringStroke.toPx()
            drawCircle(
                brush = brush,
                radius = this.size.minDimension / 2f - stroke / 2f,
                style = Stroke(width = stroke),
            )
        }
        Box(
            modifier = Modifier
                .size(size - ringStroke * 2)
                .clip(CircleShape)
                .background(colors.background),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
private fun StoriesRow(
    user: UserProfile?,
    stories: List<Story>,
    onMyStory: () -> Unit,
    onOpenStory: (Int) -> Unit,
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 2.dp),
        contentPadding = PaddingValues(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        item(key = "my_story") {
            MyStoryItem(user = user, onClick = onMyStory)
        }
        items(stories.size, key = { index -> stories[index].id }) { index ->
            val story = stories[index]
            StoryItem(story = story, onClick = { onOpenStory(index) })
        }
    }
}

@Composable
private fun MyStoryItem(
    user: UserProfile?,
    onClick: () -> Unit,
) {
    val colors = IosTheme.colors
    val title = user?.firstName?.takeIf { it.isNotBlank() } ?: "My Story"
    Column(
        modifier = Modifier
            .width(66.dp)
            .clip(RoundedCornerShape(14.dp))
            .iosPressable(
                haptic = HapticStyle.Light,
                pressScale = 0.95f,
                highlightColor = Color.Transparent,
                onClick = onClick,
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.size(58.dp), contentAlignment = Alignment.Center) {
            StoryRing(colorIndex = user?.colorIndex ?: 0, hasUnread = true, size = 58.dp) {
                Avatar(
                    title = title,
                    colorIndex = user?.colorIndex ?: 0,
                    size = 48.dp,
                    ringColor = Color.Transparent,
                )
            }
            // Blue "+" badge on the bottom-right corner for adding to My Story.
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-5).dp, y = (-5).dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(colors.accent)
                    .border(2.dp, colors.background, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add to My Story",
                    tint = Color.White,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = "My Story",
            color = colors.label,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StoryItem(
    story: Story,
    onClick: () -> Unit,
) {
    val colors = IosTheme.colors
    Column(
        modifier = Modifier
            .width(66.dp)
            .clip(RoundedCornerShape(14.dp))
            .iosPressable(
                haptic = HapticStyle.Light,
                pressScale = 0.95f,
                highlightColor = Color.Transparent,
                onClick = onClick,
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.size(58.dp), contentAlignment = Alignment.Center) {
            StoryRing(colorIndex = story.colorIndex, hasUnread = story.hasUnread, size = 58.dp) {
                Avatar(
                    title = story.title,
                    colorIndex = story.colorIndex,
                    size = 48.dp,
                    ringColor = Color.Transparent,
                )
            }
            if (story.isLive) {
                // Red LIVE pill overlapping the bottom of the avatar.
                Text(
                    text = "LIVE",
                    color = Color.White,
                    fontSize = 8.5.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.3.sp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = (-1).dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(Color(0xFFFF2D55))
                        .border(1.5.dp, Color.White, RoundedCornerShape(percent = 50))
                        .padding(horizontal = 5.dp, vertical = 1.5.dp),
                )
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = story.title,
            color = colors.label,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MiniStoryAvatar(story: Story) {
    StoryRing(colorIndex = story.colorIndex, hasUnread = true, size = 28.dp) {
        Avatar(
            title = story.title,
            colorIndex = story.colorIndex,
            size = 20.dp,
            ringColor = Color.Transparent,
        )
    }
}

@Composable
private fun FolderStrip(
    folders: List<ChatFolder>,
    selectedId: String,
    chats: List<Chat>,
    onSelect: (String) -> Unit,
) {
    val colors = IosTheme.colors
    val stripShape = RoundedCornerShape(22.dp)
    val segmentShape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(44.dp)
            .tgGlass(shape = stripShape, strong = false, elevation = 4.dp),
    ) {
        LazyRow(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(folders, key = { it.id }) { folder ->
                val selected = folder.id == selectedId
                val scoped = chats.filter { it.matchesFolder(folder.id) }
                // Folder counters show how many chats inside are still unread.
                val unreadChats = scoped.count { it.unreadCount > 0 }
                val unreadUnmuted = scoped.any { it.unreadCount > 0 && !it.isMuted }
                val badgeCount = if (folder.id == "all") 0 else unreadChats
                Row(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(segmentShape)
                        .then(
                            if (selected) {
                                Modifier.background(
                                    color = if (colors.isDark) {
                                        colors.fillStrong.copy(alpha = 0.9f)
                                    } else {
                                        Color(0xFFE4E4E8)
                                    },
                                    shape = segmentShape,
                                )
                            } else {
                                Modifier
                            },
                        )
                        .iosPressable(
                            haptic = HapticStyle.Selection,
                            pressScale = 0.96f,
                            highlightColor = colors.fillStrong.copy(alpha = 0.3f),
                            onClick = { onSelect(folder.id) },
                        )
                        .padding(horizontal = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = folder.title,
                        color = if (!selected && unreadUnmuted) colors.accent else colors.label,
                        fontSize = 16.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                    if (badgeCount > 0) {
                        Spacer(Modifier.width(5.dp))
                        Box(
                            modifier = Modifier
                                .height(20.dp)
                                .widthIn(min = 20.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        unreadUnmuted -> colors.accent
                                        colors.isDark -> Color(0xFF48484A)
                                        else -> Color(0xFFAEAEB2)
                                    },
                                )
                                .padding(horizontal = 5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 14.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DemoModeStrip() {
    val colors = IosTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.accent.copy(alpha = if (colors.isDark) 0.16f else 0.08f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Science,
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "Demo Mode · sample conversations, never connected to Telegram",
            color = colors.secondaryLabel,
            fontSize = 12.5.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ConnectionStrip(state: ConnectionState) {
    val colors = IosTheme.colors
    val text = when (state) {
        ConnectionState.Connecting -> "Connecting to Telegram…"
        ConnectionState.WaitingForNetwork -> "Waiting for network…"
        ConnectionState.Offline -> "No connection — showing saved chats"
        ConnectionState.Connected -> return
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.warning.copy(alpha = if (colors.isDark) 0.16f else 0.10f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (state == ConnectionState.Connecting) {
            IosSpinner(size = 15.dp, color = colors.warning)
        } else {
            Icon(
                imageVector = Icons.Rounded.WifiOff,
                contentDescription = null,
                tint = colors.warning,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            color = colors.warning,
            fontSize = 12.5.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun SwipeableChatRow(
    chat: Chat,
    onOpen: () -> Unit,
    onLongPress: () -> Unit,
    onMuteToggle: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IosTheme.colors
    val haptics = rememberIosHaptics()
    val scope = rememberCoroutineScope()
    var offsetPx by remember(chat.id) { mutableFloatStateOf(0f) }
    var settleJob by remember(chat.id) { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val maxRevealPx = with(LocalDensity.current) { 152.dp.toPx() }
    val settleSpec = remember { spring<Float>(dampingRatio = 0.82f, stiffness = 520f) }
    val currentOnOpen by rememberUpdatedState(onOpen)
    val currentOnLongPress by rememberUpdatedState(onLongPress)
    val actionWidthPx = maxRevealPx.roundToInt()

    fun settleTo(target: Float) {
        settleJob?.cancel()
        settleJob = scope.launch {
            animate(
                initialValue = offsetPx,
                targetValue = target,
                animationSpec = settleSpec,
            ) { value, _ ->
                offsetPx = value
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(78.dp),
    ) {
        // Actions revealed beneath the row when swiping left. The container is laid out
        // only as wide as the currently revealed gap and clips the fixed-width button
        // row inside it, so buttons never paint underneath the opaque row at rest.
        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .clipToBounds()
                .layout { measurable, constraints ->
                    val reveal = (-offsetPx).coerceIn(0f, maxRevealPx).roundToInt()
                    val placeable = measurable.measure(
                        Constraints.fixed(actionWidthPx, constraints.maxHeight),
                    )
                    layout(reveal, constraints.maxHeight) {
                        placeable.place(reveal - placeable.width, 0)
                    }
                }
                .width(152.dp)
                .fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SwipeActionButton(
                icon = if (chat.isMuted) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                label = if (chat.isMuted) "Unmute" else "Mute",
                background = if (chat.isMuted) colors.success else colors.warning,
                modifier = Modifier.weight(1f),
                onClick = {
                    settleJob?.cancel()
                    offsetPx = 0f
                    onMuteToggle()
                },
            )
            SwipeActionButton(
                icon = Icons.Rounded.Delete,
                label = "Delete",
                background = colors.destructive,
                modifier = Modifier.weight(1f),
                onClick = {
                    settleJob?.cancel()
                    offsetPx = 0f
                    onDelete()
                },
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationX = offsetPx }
                .clip(if (offsetPx != 0f) RoundedCornerShape(topEnd = 22.dp, bottomEnd = 22.dp) else RectangleShape)
                .background(colors.background)
                .pointerInput(chat.id) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val slop = viewConfiguration.touchSlop
                        val timeout = viewConfiguration.longPressTimeoutMillis
                        val decision = withTimeoutOrNull(timeout) {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: return@withTimeoutOrNull 4
                                if (!change.pressed) return@withTimeoutOrNull 1
                                val dx = change.position.x - down.position.x
                                val dy = change.position.y - down.position.y
                                if (abs(dx) > slop || abs(dy) > slop) {
                                    return@withTimeoutOrNull if (abs(dx) > abs(dy)) 2 else 4
                                }
                            }
                            @Suppress("UNREACHABLE_CODE")
                            4
                        }
                        when (decision) {
                            null -> {
                                // Long press: open the chat action sheet.
                                haptics.perform(HapticStyle.Medium)
                                settleJob?.cancel()
                                offsetPx = 0f
                                currentOnLongPress()
                                do {
                                    val event = awaitPointerEvent()
                                } while (event.changes.any { it.pressed })
                            }

                            1 -> {
                                if (offsetPx < -8f) {
                                    settleTo(0f)
                                } else {
                                    currentOnOpen()
                                }
                            }

                            2 -> {
                                settleJob?.cancel()
                                var lastX = down.position.x
                                do {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    if (change == null || !change.pressed) break
                                    val drag = change.position.x - lastX
                                    lastX = change.position.x
                                    if (drag != 0f) {
                                        offsetPx = (offsetPx + drag).coerceIn(-maxRevealPx, 0f)
                                        change.consume()
                                    }
                                } while (true)
                                val target = if (offsetPx <= -maxRevealPx * 0.38f) -maxRevealPx else 0f
                                settleTo(target)
                            }

                            else -> Unit
                        }
                    }
                },
        ) {
            ChatRowContent(chat)
        }
    }
}

@Composable
private fun SwipeActionButton(
    icon: ImageVector,
    label: String,
    background: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberIosHaptics()
    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(background)
            .clickable {
                haptics.perform(HapticStyle.Light)
                onClick()
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun ChatRowContent(chat: Chat) {
    val colors = IosTheme.colors
    val preview = chat.lastMessage
    Box(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(
                title = chat.title,
                colorIndex = chat.colorIndex,
                size = 54.dp,
                isGroup = chat.kind == ChatKind.Group,
                isSaved = chat.kind == ChatKind.Saved,
                isOnline = chat.isOnline,
                showOnlineDot = chat.kind == ChatKind.Private && chat.id != "chat_saved",
                ringColor = colors.background,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = chat.title,
                        color = colors.label,
                        fontSize = 17.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (chat.isVerified) {
                        Spacer(Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Verified",
                            tint = colors.accent,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    if (chat.isMuted) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.VolumeOff,
                            contentDescription = "Muted",
                            tint = colors.tertiaryLabel,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (preview != null && preview.isOutgoing) {
                        DeliveryTicks(
                            delivery = preview.delivery,
                            tint = colors.secondaryLabel,
                            readTint = if (colors.isDark) colors.accent else colors.success,
                            size = 16.dp,
                        )
                        Spacer(Modifier.width(3.dp))
                    }
                    if (preview != null) {
                        val showSender = chat.kind == ChatKind.Group && !preview.isOutgoing && preview.senderName != null
                        if (showSender) {
                            Text(
                                text = "${preview.senderName}: ",
                                color = colors.secondaryLabel,
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                        Text(
                            text = buildString {
                                if (preview.kind != MessageKind.Text && preview.kind != MessageKind.Voice && preview.text.isNotBlank()) {
                                    append("Photo  ")
                                }
                                append(previewText(preview))
                            },
                            color = colors.secondaryLabel,
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(
                modifier = Modifier.widthIn(min = 42.dp),
                horizontalAlignment = Alignment.End,
            ) {
                if (preview != null) {
                    Text(
                        text = formatChatListTime(preview.timestamp),
                        color = colors.secondaryLabel,
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        maxLines = 1,
                    )
                }
                if (preview != null && (chat.unreadCount > 0 || chat.isPinned)) {
                    Spacer(Modifier.height(6.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (chat.isPinned) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Pinned",
                            tint = colors.tertiaryLabel,
                            modifier = Modifier.size(15.dp),
                        )
                        if (chat.unreadCount > 0) Spacer(Modifier.width(5.dp))
                    }
                    if (chat.unreadCount > 0) {
                        UnreadBadge(count = chat.unreadCount, muted = chat.isMuted)
                    }
                }
            }
        }
        HairlineDivider(
            modifier = Modifier.align(Alignment.BottomEnd),
            startIndent = 82.dp,
        )
    }
}
