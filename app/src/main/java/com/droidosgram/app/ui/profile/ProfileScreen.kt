package com.droidosgram.app.ui.profile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.core.net.toUri
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.droidosgram.app.core.data.RepositoryMode
import com.droidosgram.app.core.data.TelegramRepository
import com.droidosgram.app.core.model.Chat
import com.droidosgram.app.core.model.ChatKind
import com.droidosgram.app.core.model.Message
import com.droidosgram.app.core.model.MessageKind
import com.droidosgram.app.core.model.ProfileLink
import com.droidosgram.app.core.model.ProfileMusic
import com.droidosgram.app.core.model.profileDocuments
import com.droidosgram.app.core.model.profileLinks
import com.droidosgram.app.core.model.profileMedia
import com.droidosgram.app.ui.chat.DemoPhotoArtwork
import com.droidosgram.app.ui.components.ActionSheet
import com.droidosgram.app.ui.components.Avatar
import com.droidosgram.app.ui.components.EmptyState
import com.droidosgram.app.ui.components.GroupedCard
import com.droidosgram.app.ui.components.HapticStyle
import com.droidosgram.app.ui.components.IosDivider
import com.droidosgram.app.ui.components.IosTopBar
import com.droidosgram.app.ui.components.SheetAction
import com.droidosgram.app.ui.components.iosPressable
import com.droidosgram.app.ui.components.rememberIosHaptics
import com.droidosgram.app.ui.components.tgGlass
import com.droidosgram.app.ui.theme.IosTheme
import com.droidosgram.app.ui.util.formatFileSize
import kotlinx.coroutines.launch

/**
 * iPhone Telegram 2026 profile page (App Store "Cloud-based" frame): a full-bleed
 * coloured gradient header with the cat pattern, glass back / Edit controls, a ringed
 * avatar, five translucent action tiles, an optional music strip, then a grouped grey
 * canvas with the bio card, a segmented glass tab switcher and edge-to-edge tabs.
 *
 * Passing a null [chatId] shows the signed-in user's own profile.
 */
@Composable
fun ProfileScreen(
    repo: TelegramRepository,
    chatId: String?,
    onBack: () -> Unit,
    onOpenEditProfile: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenChat: (String) -> Unit,
    onShowBanner: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IosTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val chats by repo.chats.collectAsState()
    val user by repo.currentUser.collectAsState()
    val chat = remember(chats, chatId) { chats.firstOrNull { it.id == chatId } }
    val isOwn = chatId == null
    val demoMode = repo.mode == RepositoryMode.Demo

    if (!isOwn && chat == null) {
        Column(modifier = modifier.fillMaxSize().background(colors.background)) {
            IosTopBar(title = "Profile", onBack = onBack)
            EmptyState(
                icon = Icons.Rounded.ChatBubbleOutline,
                title = "Profile Unavailable",
                message = "This profile isn't in your chat list anymore. Go back to pick another chat.",
                modifier = Modifier.padding(top = 56.dp),
            )
        }
        return
    }

    // Shared media for the tabs: a chat's own history, or Saved Messages for the own profile.
    val savedChat = remember(chats) { chats.firstOrNull { it.kind == ChatKind.Saved } }
    val sourceId = if (isOwn) savedChat?.id else chat?.id
    val sourceMessages by remember(repo, sourceId) {
        repo.messages(sourceId ?: "__profile_none__")
    }.collectAsState()

    val media = remember(sourceMessages) { profileMedia(sourceMessages) }
    val documents = remember(sourceMessages) { profileDocuments(sourceMessages) }
    val links = remember(sourceMessages) { profileLinks(sourceMessages) }

    val title = if (isOwn) user?.fullName?.takeIf { it.isNotBlank() } ?: "My Profile" else chat!!.title
    val status = when {
        isOwn -> "online"
        chat!!.kind == ChatKind.Saved -> "your cloud storage"
        chat!!.kind == ChatKind.Group -> "${chat!!.memberCount ?: 0} members"
        chat!!.isOnline -> "online"
        else -> chat!!.lastSeenText ?: "last seen recently"
    }
    val isOnline = isOwn || chat?.isOnline == true
    val colorIndex = if (isOwn) user?.colorIndex ?: 0 else chat!!.colorIndex
    val bio = if (isOwn) user?.bio else chat?.bio
    val music = if (isOwn) user?.music else chat?.music
    val isVerified = !isOwn && chat?.isVerified == true
    val isBlocked = !isOwn && chat?.isBlocked == true
    val isMuted = !isOwn && chat?.isMuted == true
    val username = if (isOwn) user?.username else chat?.username
    val isGroup = !isOwn && chat?.kind == ChatKind.Group
    val isSaved = !isOwn && chat?.kind == ChatKind.Saved

    var selectedTab by rememberSaveable { mutableIntStateOf(TAB_MEDIA) }
    var showMore by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var actionInFlight by remember { mutableStateOf(false) }

    val canvas = if (colors.isDark) colors.background else Color(0xFFF2F2F7)

    fun copyText(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
        onShowBanner("Copied to clipboard", false)
    }

    fun toggleMute() {
        val target = chat ?: return
        if (actionInFlight) return
        actionInFlight = true
        scope.launch {
            val ok = repo.setMuted(target.id, !target.isMuted)
            actionInFlight = false
            if (!ok) onShowBanner("Couldn't update notification settings", true)
        }
    }

    fun toggleBlock() {
        val target = chat ?: return
        if (actionInFlight) return
        actionInFlight = true
        scope.launch {
            val blocked = !target.isBlocked
            val ok = repo.blockUser(target.id, blocked)
            actionInFlight = false
            if (ok) {
                onShowBanner(if (blocked) "${target.title} was blocked" else "${target.title} was unblocked", false)
            } else {
                onShowBanner("Couldn't update this contact", true)
            }
        }
    }

    fun togglePin() {
        val target = chat ?: return
        if (actionInFlight) return
        actionInFlight = true
        scope.launch {
            val ok = repo.setPinned(target.id, !target.isPinned)
            actionInFlight = false
            if (!ok) onShowBanner("Couldn't update pinned chats", true)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(canvas)
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 28.dp),
    ) {
        item(key = "profile-header") {
            ProfileHeader(
                title = title,
                status = status,
                isOnline = isOnline,
                isVerified = isVerified,
                isBlocked = isBlocked,
                colorIndex = colorIndex,
                isGroup = isGroup,
                isSaved = isSaved,
                music = music,
                isOwn = isOwn,
                isMuted = isMuted,
                onBack = onBack,
                onEdit = { if (isOwn) onOpenEditProfile() else showMore = true },
                onCall = { onShowBanner("Calls aren't available in this alpha build", false) },
                onVideo = { onShowBanner("Video calls aren't available in this alpha build", false) },
                onMute = { if (isOwn) onShowBanner("You can't mute your own profile", false) else toggleMute() },
                onSearch = onOpenSearch,
                onMore = { showMore = true },
                onOwnEdit = onOpenEditProfile,
                onOwnQr = { onShowBanner("Profile QR codes aren't available in this alpha build", false) },
                onOwnShare = {
                    val handle = username?.takeIf { it.isNotBlank() }
                    if (handle != null) {
                        copyText("Profile link", "https://t.me/$handle")
                    } else {
                        onShowBanner("Add a username to share your profile", false)
                    }
                },
                onMusic = { onShowBanner("Music playback isn't available in this alpha build", false) },
            )
        }

        if (!bio.isNullOrBlank()) {
            item(key = "profile-bio") {
                BioCard(bio = bio)
            }
        }

        item(key = "profile-tabs") {
            ProfileTabs(
                selected = selectedTab,
                onSelect = { selectedTab = it },
                modifier = Modifier.padding(top = if (bio.isNullOrBlank()) 14.dp else 12.dp, bottom = 10.dp),
            )
        }

        when (selectedTab) {
            TAB_GIFTS -> item(key = "tab-gifts") {
                EmptyState(
                    icon = Icons.Rounded.CardGiftcard,
                    title = "No Gifts Yet",
                    message = "Sending and receiving gifts isn't part of this alpha build yet. When gifts arrive they'll be shown here on the profile's orbits.",
                    modifier = Modifier.padding(top = 34.dp, start = 20.dp, end = 20.dp),
                )
            }

            TAB_MEDIA -> if (media.isEmpty()) {
                item(key = "tab-media-empty") {
                    EmptyState(
                        icon = Icons.Rounded.PlayArrow,
                        title = "No Media Yet",
                        message = if (isOwn) {
                            "Photos and videos you share in Saved Messages will appear here."
                        } else {
                            "Photos and videos shared in this chat will appear here."
                        },
                        modifier = Modifier.padding(top = 34.dp, start = 20.dp, end = 20.dp),
                    )
                }
            } else {
                items(
                    items = media.chunked(3),
                    key = { row -> "media_" + row.joinToString("_") { it.id } },
                ) { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        row.forEach { message ->
                            ProfileMediaCell(
                                message = message,
                                modifier = Modifier.weight(1f),
                                onClick = { onShowBanner("Media viewer isn't available in this alpha build", false) },
                            )
                        }
                        repeat(3 - row.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            TAB_FILES -> if (documents.isEmpty()) {
                item(key = "tab-files-empty") {
                    EmptyState(
                        icon = Icons.Rounded.Description,
                        title = "No Files Yet",
                        message = "Documents shared in this chat will appear here.",
                        modifier = Modifier.padding(top = 34.dp, start = 20.dp, end = 20.dp),
                    )
                }
            } else {
                item(key = "tab-files") {
                    GroupedCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                        documents.forEachIndexed { index, message ->
                            if (index > 0) IosDivider(inset = 60.dp)
                            FileRow(message = message)
                        }
                    }
                }
            }

            TAB_LINKS -> if (links.isEmpty()) {
                item(key = "tab-links-empty") {
                    EmptyState(
                        icon = Icons.Rounded.Link,
                        title = "No Links Yet",
                        message = "Links shared in this chat will appear here.",
                        modifier = Modifier.padding(top = 34.dp, start = 20.dp, end = 20.dp),
                    )
                }
            } else {
                item(key = "tab-links") {
                    GroupedCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                        links.forEachIndexed { index, link ->
                            if (index > 0) IosDivider(inset = 60.dp)
                            LinkRow(
                                link = link,
                                onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW, link.url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    val opened = runCatching { context.startActivity(intent) }.isSuccess
                                    if (!opened) onShowBanner("Couldn't open this link", true)
                                },
                            )
                        }
                    }
                }
            }

            TAB_MUSIC -> item(key = "tab-music") {
                EmptyState(
                    icon = Icons.Rounded.MusicNote,
                    title = "No Music Yet",
                    message = "Music attached to this profile or shared in the chat will appear here.",
                    modifier = Modifier.padding(top = 34.dp, start = 20.dp, end = 20.dp),
                )
            }
        }
    }

    if (showMore) {
        ActionSheet(
            onDismiss = { showMore = false },
            title = title,
            message = when {
                isOwn -> username?.let { "@$it" }
                chat?.kind == ChatKind.Group && chat?.memberCount != null -> "${chat?.memberCount} members"
                chat?.username != null -> "@${chat?.username}"
                chat?.phone != null -> chat?.phone
                else -> null
            },
            actions = buildList {
                if (isOwn) {
                    add(
                        SheetAction(
                            label = "Edit Name and Bio",
                            icon = Icons.Rounded.Edit,
                            onClick = onOpenEditProfile,
                        ),
                    )
                    if (!username.isNullOrBlank()) {
                        add(
                            SheetAction(
                                label = "Copy Profile Link",
                                icon = Icons.Rounded.Share,
                                onClick = { copyText("Profile link", "https://t.me/$username") },
                            ),
                        )
                    }
                } else if (chat != null) {
                    add(
                        SheetAction(
                            label = "Open Chat",
                            icon = Icons.Rounded.ChatBubbleOutline,
                            onClick = { onOpenChat(chat.id) },
                        ),
                    )
                    add(
                        SheetAction(
                            label = if (chat.isPinned) "Unpin Chat" else "Pin Chat",
                            icon = Icons.Rounded.PushPin,
                            onClick = ::togglePin,
                        ),
                    )
                    add(
                        SheetAction(
                            label = if (chat.isMuted) "Unmute Notifications" else "Mute Notifications",
                            icon = if (chat.isMuted) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                            onClick = ::toggleMute,
                        ),
                    )
                    if (chat.kind == ChatKind.Private) {
                        add(
                            SheetAction(
                                label = if (chat.isBlocked) "Unblock User" else "Block User",
                                icon = Icons.Rounded.Block,
                                onClick = ::toggleBlock,
                            ),
                        )
                    }
                    add(
                        SheetAction(
                            label = "Delete Chat",
                            icon = Icons.Rounded.Delete,
                            destructive = true,
                            onClick = { showDeleteConfirm = true },
                        ),
                    )
                }
            },
        )
    }

    if (showDeleteConfirm && chat != null) {
        ActionSheet(
            onDismiss = { showDeleteConfirm = false },
            title = "Delete Chat?",
            message = "\"${chat.title}\" will be removed from your chat list along with your copy of its history. " +
                if (demoMode) "This can't be undone in Demo Mode." else "This can't be undone.",
            actions = listOf(
                SheetAction(
                    label = "Delete Chat",
                    icon = Icons.Rounded.Delete,
                    destructive = true,
                    onClick = {
                        val target = chat
                        showDeleteConfirm = false
                        scope.launch {
                            val ok = repo.deleteChat(target.id)
                            if (ok) {
                                onShowBanner("Chat deleted", false)
                                onBack()
                            } else {
                                onShowBanner("Couldn't delete this chat", true)
                            }
                        }
                    },
                ),
            ),
        )
    }
}

private const val TAB_GIFTS = 0
private const val TAB_MEDIA = 1
private const val TAB_FILES = 2
private const val TAB_LINKS = 3
private const val TAB_MUSIC = 4
private val PROFILE_TABS = listOf("Gifts 🎁", "Media", "Files", "Links", "Music")

@Composable
private fun ProfileHeader(
    title: String,
    status: String,
    isOnline: Boolean,
    isVerified: Boolean,
    isBlocked: Boolean,
    colorIndex: Int,
    isGroup: Boolean,
    isSaved: Boolean,
    music: ProfileMusic?,
    isOwn: Boolean,
    isMuted: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onCall: () -> Unit,
    onVideo: () -> Unit,
    onMute: () -> Unit,
    onSearch: () -> Unit,
    onMore: () -> Unit,
    onOwnEdit: () -> Unit,
    onOwnQr: () -> Unit,
    onOwnShare: () -> Unit,
    onMusic: () -> Unit,
) {
    val colors = IosTheme.colors
    val palette = colors.avatarColors[colorIndex.mod(colors.avatarColors.size)]
    // Header gradient: the peer colour lifted toward Telegram's blue/indigo profile backdrop.
    val top = lerp(palette[0], Color(0xFF6D9BFF), 0.30f)
    val middle = lerp(palette[1], Color(0xFF4C6BF0), 0.35f)
    val bottom = lerp(palette[1], Color(0xFF5B4BD8), 0.55f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(top, middle, bottom)))
            .profileCatPattern(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.statusBarsPadding())
        // Glassy back circle and Edit pill sitting directly on the gradient.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 16.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                    .iosPressable(
                        haptic = HapticStyle.Light,
                        pressScale = 0.92f,
                        highlightColor = Color.White.copy(alpha = 0.20f),
                        onClick = onBack,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp),
                )
            }
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .height(42.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(Color.White.copy(alpha = 0.16f))
                    .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(percent = 50))
                    .iosPressable(
                        haptic = HapticStyle.Light,
                        pressScale = 0.94f,
                        highlightColor = Color.White.copy(alpha = 0.20f),
                        onClick = onEdit,
                    )
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isOwn) "Edit" else "More",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .size(106.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.18f))
                .padding(4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Avatar(
                title = title,
                colorIndex = colorIndex,
                size = 98.dp,
                isGroup = isGroup,
                isSaved = isSaved,
                isOnline = isOnline,
                showOnlineDot = false,
                ringColor = Color.Transparent,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 24.dp),
        ) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 24.sp,
                lineHeight = 29.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (isVerified) {
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = "Verified",
                    tint = Color.White,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = status,
            color = Color.White.copy(alpha = if (isOnline) 0.92f else 0.74f),
            fontSize = 15.sp,
            lineHeight = 19.sp,
            fontWeight = if (isOnline) FontWeight.Medium else FontWeight.Normal,
        )
        if (isBlocked) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.18f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Block,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Blocked",
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (isOwn) {
                ProfileActionTile(icon = Icons.Rounded.Edit, label = "edit", onClick = onOwnEdit)
                ProfileActionTile(icon = Icons.Rounded.QrCode2, label = "qr", onClick = onOwnQr)
                ProfileActionTile(icon = Icons.Rounded.Share, label = "share", onClick = onOwnShare)
                ProfileActionTile(icon = Icons.Rounded.Search, label = "search", onClick = onSearch)
                ProfileActionTile(icon = Icons.Rounded.MoreHoriz, label = "more", onClick = onMore)
            } else {
                ProfileActionTile(icon = Icons.Rounded.Call, label = "call", onClick = onCall)
                ProfileActionTile(icon = Icons.Rounded.Videocam, label = "video", onClick = onVideo)
                ProfileActionTile(
                    icon = if (isMuted) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                    label = if (isMuted) "unmute" else "mute",
                    onClick = onMute,
                )
                ProfileActionTile(icon = Icons.Rounded.Search, label = "search", onClick = onSearch)
                ProfileActionTile(icon = Icons.Rounded.MoreHoriz, label = "more", onClick = onMore)
            }
        }
        if (music != null) {
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0x4D15155C))
                    .clickable(onClick = onMusic)
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(music.title) }
                        append(" - ")
                        withStyle(SpanStyle(color = Color.White.copy(alpha = 0.82f), fontWeight = FontWeight.Normal)) {
                            append(music.artist)
                        }
                    },
                    color = Color.White,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Open music",
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(19.dp),
                )
            }
        } else {
            Spacer(Modifier.height(22.dp))
        }
    }
}

@Composable
private fun RowScope.ProfileActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .weight(1f)
            .height(62.dp)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.16f))
            .border(0.75f.dp, Color.White.copy(alpha = 0.20f), shape)
            .iosPressable(
                haptic = HapticStyle.Light,
                pressScale = 0.94f,
                highlightColor = Color.White.copy(alpha = 0.20f),
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(23.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

/** Subtle repeating row of outlined cat faces, echoing the official profile pattern. */
private fun Modifier.profileCatPattern(): Modifier = this.then(
    Modifier.drawBehind {
        val cellX = 52.dp.toPx()
        val cellY = 44.dp.toPx()
        val radius = 6.2.dp.toPx()
        val stroke = 1.1.dp.toPx()
        val ink = Color.White.copy(alpha = 0.11f)
        var rowIndex = 0
        var cy = 14.dp.toPx()
        while (cy < size.height - 2.dp.toPx()) {
            var cx = if (rowIndex % 2 == 0) cellX * 0.55f else cellX * 1.05f
            while (cx < size.width) {
                // Faces near the bottom edge are skipped so the pattern never crowds the tiles.
                if (cy < size.height - 70.dp.toPx()) {
                    drawPath(catFacePath(cx, cy, radius), ink, style = Stroke(width = stroke))
                    drawCircle(ink, radius = radius * 0.12f, center = Offset(cx - radius * 0.36f, cy))
                    drawCircle(ink, radius = radius * 0.12f, center = Offset(cx + radius * 0.36f, cy))
                    // Whiskers.
                    val whisker = radius * 0.55f
                    drawLine(ink, Offset(cx - radius * 0.45f, cy + radius * 0.42f), Offset(cx - radius - whisker * 0.4f, cy + radius * 0.30f), strokeWidth = stroke * 0.75f)
                    drawLine(ink, Offset(cx + radius * 0.45f, cy + radius * 0.42f), Offset(cx + radius + whisker * 0.4f, cy + radius * 0.30f), strokeWidth = stroke * 0.75f)
                }
                cx += cellX
            }
            cy += cellY
            rowIndex++
        }
    },
)

private fun catFacePath(cx: Float, cy: Float, r: Float): Path {
    val p = Path()
    val ear = r * 0.42f
    p.moveTo(cx - r, cy + r * 0.10f)
    p.lineTo(cx - r, cy - r * 0.95f)
    p.lineTo(cx - r * 0.30f, cy - r * 0.52f)
    p.quadraticTo(cx, cy - r * 0.86f, cx + r * 0.30f, cy - r * 0.52f)
    p.lineTo(cx + r, cy - r * 0.95f)
    p.lineTo(cx + r, cy + r * 0.10f)
    p.cubicTo(cx + r, cy + r * 1.02f, cx - r, cy + r * 1.02f, cx - r, cy + r * 0.10f)
    p.close()
    return p
}

@Composable
private fun BioCard(bio: String) {
    val colors = IosTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(colors.card)
            .padding(horizontal = 16.dp, vertical = 13.dp),
    ) {
        Text(
            text = "bio",
            color = colors.secondaryLabel,
            fontSize = 12.5.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = bio,
            color = colors.label,
            fontSize = 15.5.sp,
            lineHeight = 21.sp,
        )
    }
}

@Composable
private fun ProfileTabs(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IosTheme.colors
    val haptics = rememberIosHaptics()
    val capsule = RoundedCornerShape(23.dp)
    val pill = RoundedCornerShape(19.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(46.dp)
            .tgGlass(shape = capsule, strong = false, elevation = 4.dp)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LazyRow(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(PROFILE_TABS.size) { index ->
                val isSelected = index == selected
                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(pill)
                        .then(
                            if (isSelected) {
                                Modifier.background(
                                    if (colors.isDark) colors.fillStrong.copy(alpha = 0.9f) else colors.fillStrong,
                                    pill,
                                )
                            } else {
                                Modifier
                            },
                        )
                        .iosPressable(
                            haptic = HapticStyle.Selection,
                            pressScale = 0.96f,
                            highlightColor = colors.fillStrong.copy(alpha = 0.3f),
                            onClick = {
                                if (!isSelected) {
                                    haptics.perform(HapticStyle.Selection)
                                    onSelect(index)
                                }
                            },
                        )
                        .padding(horizontal = 15.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = PROFILE_TABS[index],
                        color = colors.label,
                        fontSize = 15.5.sp,
                        lineHeight = 19.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileMediaCell(
    message: Message,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IosTheme.colors
    val media = message.media ?: return
    val uri = media.uri
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .background(colors.fillStrong.copy(alpha = 0.5f))
            .clickable(onClick = onClick),
    ) {
        if (uri == null) {
            Icon(
                imageVector = when (message.kind) {
                    MessageKind.Video -> Icons.Rounded.PlayArrow
                    else -> Icons.Rounded.ChatBubbleOutline
                },
                contentDescription = null,
                tint = colors.secondaryLabel,
                modifier = Modifier.align(Alignment.Center).size(28.dp),
            )
        } else if (uri.startsWith("demo://")) {
            DemoPhotoArtwork(
                uri = uri,
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 0.dp,
            )
        } else {
            val context = LocalContext.current
            AsyncImage(
                model = ImageRequest.Builder(context).data(uri).crossfade(true).build(),
                contentDescription = media.fileName ?: "Photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        val duration = media.durationSeconds
        if (message.kind == MessageKind.Video && duration != null && duration > 0) {
            Text(
                text = "%d:%02d".format(duration / 60, duration % 60),
                color = Color.White,
                fontSize = 11.5.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(Color.Black.copy(alpha = 0.42f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun FileRow(message: Message) {
    val colors = IosTheme.colors
    val media = message.media
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(colors.accent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Description,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = media?.fileName ?: "Document",
                color = colors.label,
                fontSize = 15.5.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val size = formatFileSize(media?.sizeBytes)
            if (size.isNotBlank()) {
                Spacer(Modifier.height(1.dp))
                Text(
                    text = size,
                    color = colors.secondaryLabel,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                )
            }
        }
    }
}

@Composable
private fun LinkRow(
    link: ProfileLink,
    onClick: () -> Unit,
) {
    val colors = IosTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .iosPressable(
                haptic = HapticStyle.Light,
                pressScale = 1f,
                highlightColor = colors.fill,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(colors.accentSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Link,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = link.host,
                color = colors.label,
                fontSize = 15.5.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = link.url,
                color = colors.secondaryLabel,
                fontSize = 12.5.sp,
                lineHeight = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = "Open link",
            tint = colors.tertiaryLabel,
            modifier = Modifier.size(18.dp),
        )
    }
}
