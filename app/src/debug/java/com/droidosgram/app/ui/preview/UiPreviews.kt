package com.droidosgram.app.ui.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.droidosgram.app.core.data.AuthState
import com.droidosgram.app.core.data.ConnectionState
import com.droidosgram.app.core.data.RepositoryMode
import com.droidosgram.app.core.data.TelegramRepository
import com.droidosgram.app.core.model.CallEntry
import com.droidosgram.app.core.model.Chat
import com.droidosgram.app.core.model.ChatFolder
import com.droidosgram.app.core.model.ChatKind
import com.droidosgram.app.core.model.Contact
import com.droidosgram.app.core.model.DeliveryState
import com.droidosgram.app.core.model.MediaInfo
import com.droidosgram.app.core.model.MediaKind
import com.droidosgram.app.core.model.Message
import com.droidosgram.app.core.model.MessageKind
import com.droidosgram.app.core.model.MessagePreview
import com.droidosgram.app.core.model.MessageReaction
import com.droidosgram.app.core.model.MessageSearchResult
import com.droidosgram.app.core.model.ProfileMusic
import com.droidosgram.app.core.model.Story
import com.droidosgram.app.core.model.UserProfile
import com.droidosgram.app.ui.HomeTab
import com.droidosgram.app.ui.HomeTabBar
import com.droidosgram.app.ui.auth.AuthScreen
import com.droidosgram.app.ui.calls.CallsScreen
import com.droidosgram.app.ui.chat.ConversationScreen
import com.droidosgram.app.ui.chats.ChatsScreen
import com.droidosgram.app.ui.components.glassBackdrop
import com.droidosgram.app.ui.contacts.ContactsScreen
import com.droidosgram.app.ui.onboarding.WelcomeScreen
import com.droidosgram.app.ui.profile.ProfileScreen
import com.droidosgram.app.ui.search.SearchScreen
import com.droidosgram.app.ui.settings.EditProfileScreen
import com.droidosgram.app.ui.settings.SettingsScreen
import com.droidosgram.app.ui.theme.DroidOsGramTheme
import com.droidosgram.app.ui.theme.IosTheme
import com.droidosgram.app.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Debug-only Compose previews used for visual QA (rendered with Android CLI preview
 * or Android Studio). They use a tiny in-memory fake and never touch TDLib.
 */

private class PreviewRepository(
    chats: List<Chat>,
    messages: Map<String, List<Message>>,
) : TelegramRepository {
    override val mode: RepositoryMode = RepositoryMode.Demo
    override val authState: StateFlow<AuthState> = MutableStateFlow(AuthState.Ready)
    override val currentUser: StateFlow<UserProfile?> = MutableStateFlow(PreviewData.user)
    override val chats: StateFlow<List<Chat>> = MutableStateFlow(chats)
    override val contacts: StateFlow<List<Contact>> = MutableStateFlow(PreviewData.contacts)
    override val folders: StateFlow<List<ChatFolder>> = MutableStateFlow(PreviewData.folders)
    override val connection: StateFlow<ConnectionState> = MutableStateFlow(ConnectionState.Connected)
    override val stories: StateFlow<List<Story>> = MutableStateFlow(PreviewData.stories)
    override val calls: StateFlow<List<CallEntry>> = MutableStateFlow(PreviewData.calls)
    private val messageFlows = messages.mapValues { (_, list) -> MutableStateFlow(list) }
    override fun messages(chatId: String): StateFlow<List<Message>> =
        messageFlows[chatId] ?: MutableStateFlow(emptyList())

    override fun typing(chatId: String): StateFlow<Boolean> = MutableStateFlow(chatId == "1")
    override fun setActiveChat(chatId: String?) = Unit
    override suspend fun sendText(chatId: String, text: String, replyToId: String?) = false
    override suspend fun editMessage(chatId: String, messageId: String, text: String) = false
    override suspend fun deleteMessage(chatId: String, messageId: String, forEveryone: Boolean) = false
    override suspend fun forwardMessage(fromChatId: String, messageId: String, toChatId: String) = false
    override suspend fun forwardMessages(fromChatId: String, messageIds: List<String>, toChatId: String) = false
    override suspend fun sendPhoto(chatId: String, uri: String, caption: String?) = false
    override suspend fun sendDocument(chatId: String, uri: String, fileName: String?, sizeBytes: Long?) = false
    override suspend fun setPinned(chatId: String, pinned: Boolean) = false
    override suspend fun setMuted(chatId: String, muted: Boolean) = false
    override suspend fun deleteChat(chatId: String) = false
    override suspend fun markAsRead(chatId: String) = Unit
    override suspend fun blockUser(chatId: String, blocked: Boolean) = false
    override suspend fun updateProfile(firstName: String, lastName: String, bio: String) = false
    override suspend fun createPrivateChat(contactChatId: String): String? = null
    override suspend fun searchChats(query: String): List<Chat> = emptyList()
    override suspend fun searchMessages(query: String): List<MessageSearchResult> = emptyList()
    override suspend fun submitPhoneNumber(phoneNumber: String) = Unit
    override suspend fun submitCode(code: String) = Unit
    override suspend fun submitPassword(password: String) = Unit
    override suspend fun resetDemoData() = false
    override suspend fun logout(allDevices: Boolean) = Unit
    override fun close() = Unit
}

private object PreviewData {
    private val now = System.currentTimeMillis()

    val user = UserProfile(
        id = "me",
        firstName = "Alex",
        lastName = "Morgan",
        username = "alexmorgan",
        phone = "+1 555 010 0199",
        bio = "Building things for Android. Coffee-powered.",
        colorIndex = 0,
        music = ProfileMusic("Dance of the Knights", "Symphony Orchestra"),
    )

    val folders = listOf(
        ChatFolder("all", "All"),
        ChatFolder("groups", "Groups"),
        ChatFolder("work", "WORK"),
        ChatFolder("bots", "Bots"),
        ChatFolder("personal", "Personal"),
        ChatFolder("unread", "Unread"),
    )

    val stories = listOf(
        Story(
            id = "1",
            title = "Mia",
            colorIndex = 2,
            hasUnread = true,
            caption = "Studio moodboard for the new onboarding flow \u2728",
            emoji = "\uD83C\uDFA8",
            minutesAgo = 12,
        ),
        Story(
            id = "2",
            title = "Noah",
            colorIndex = 1,
            hasUnread = true,
            isLive = true,
            caption = "Live from the print studio \u2014 sketching new stickers",
            emoji = "\uD83C\uDF99\uFE0F",
            minutesAgo = 0,
        ),
        Story(
            id = "3",
            title = "Sara",
            colorIndex = 5,
            hasUnread = true,
            caption = "Sunset run by the harbor \uD83C\uDF07",
            emoji = "\uD83C\uDFC3\u200D\u2640\uFE0F",
            minutesAgo = 45,
        ),
        Story(
            id = "4",
            title = "Lucas",
            colorIndex = 6,
            hasUnread = false,
            caption = "Espresso #3 today \u2615",
            emoji = "\u2615",
            minutesAgo = 180,
        ),
        Story(
            id = "5",
            title = "Mom",
            colorIndex = 7,
            hasUnread = false,
            caption = "Garden tomatoes are finally ripe \uD83C\uDF45",
            emoji = "\uD83C\uDF45",
            minutesAgo = 300,
        ),
    )

    val calls = listOf(
        CallEntry(
            id = "call_1",
            chatId = "1",
            title = "Mia Chen",
            colorIndex = 2,
            isOutgoing = true,
            isVideo = true,
            timestamp = now - 12 * 60_000L,
            durationSeconds = 272,
        ),
        CallEntry(
            id = "call_2",
            chatId = "2",
            title = "Design Team",
            colorIndex = 5,
            isOutgoing = false,
            isMissed = true,
            timestamp = now - 126 * 60_000L,
        ),
        CallEntry(
            id = "call_3",
            chatId = "3",
            title = "Mom",
            colorIndex = 1,
            isOutgoing = false,
            timestamp = now - 310 * 60_000L,
            durationSeconds = 754,
        ),
        CallEntry(
            id = "call_4",
            chatId = "6",
            title = "Sara Lindqvist",
            colorIndex = 5,
            isOutgoing = true,
            timestamp = now - 1460 * 60_000L,
            durationSeconds = 72,
        ),
    )

    val contacts = listOf(
        Contact(
            id = "101",
            chatId = "1",
            firstName = "Mia",
            lastName = "Chen",
            username = "miachen",
            phone = "+1 555 010 0142",
            bio = "Product designer",
            colorIndex = 2,
            isOnline = true,
        ),
        Contact(
            id = "102",
            chatId = "2",
            firstName = "Jonas",
            lastName = "Weber",
            username = "jonasw",
            phone = "+49 151 555 0199",
            colorIndex = 5,
            lastSeenText = "last seen 12 min ago",
        ),
        Contact(
            id = "103",
            chatId = "3",
            firstName = "Mom",
            lastName = "",
            username = null,
            phone = "+1 555 010 0100",
            colorIndex = 1,
            lastSeenText = "last seen recently",
        ),
        Contact(
            id = "104",
            chatId = "5",
            firstName = "Leo",
            lastName = "Park",
            username = "leopark",
            phone = "+1 555 010 0177",
            colorIndex = 7,
            isOnline = true,
        ),
    )

    val chats = listOf(
        Chat(
            id = "1",
            title = "Mia Chen",
            kind = ChatKind.Private,
            colorIndex = 2,
            username = "miachen",
            phone = "+1 555 010 0142",
            bio = "Product designer in San Francisco. Tea, typography and tiny details.",
            isOnline = true,
            isPinned = true,
            unreadCount = 2,
            folderIds = setOf("personal", "work"),
            music = ProfileMusic("Morning Light", "Quiet Piano"),
            lastMessage = MessagePreview(
                text = "See you at the coffee place at 6?",
                timestamp = now - 4 * 60_000L,
                isOutgoing = false,
                senderName = "Mia Chen",
            ),
        ),
        Chat(
            id = "2",
            title = "Design Team",
            kind = ChatKind.Group,
            colorIndex = 5,
            username = "designteam",
            bio = "Weekly design sync and critiques.",
            memberCount = 12,
            unreadCount = 5,
            folderIds = setOf("work"),
            lastMessage = MessagePreview(
                text = "Uploaded the new iOS mockups",
                timestamp = now - 22 * 60_000L,
                isOutgoing = false,
                senderName = "Jonas",
            ),
        ),
        Chat(
            id = "3",
            title = "Mom",
            kind = ChatKind.Private,
            colorIndex = 1,
            phone = "+1 555 010 0100",
            bio = "Gardener, reader, excellent cook.",
            lastSeenText = "last seen recently",
            folderIds = setOf("personal"),
            lastMessage = MessagePreview(
                text = "Calling you tonight \u2764\uFE0F",
                timestamp = now - 2 * 3_600_000L,
                isOutgoing = true,
                delivery = DeliveryState.Read,
            ),
        ),
        Chat(
            id = "4",
            title = "Saved Messages",
            kind = ChatKind.Saved,
            colorIndex = 0,
            lastMessage = MessagePreview(
                text = "trip-plan.pdf",
                timestamp = now - 26 * 3_600_000L,
                isOutgoing = true,
                delivery = DeliveryState.Sent,
            ),
        ),
        Chat(
            id = "5",
            title = "Weekend Trip \uD83C\uDFD4",
            kind = ChatKind.Group,
            colorIndex = 7,
            memberCount = 6,
            isMuted = true,
            unreadCount = 2,
            folderIds = setOf("personal", "groups"),
            lastMessage = MessagePreview(
                text = "I'll bring the tent",
                timestamp = now - 3 * 86_400_000L,
                isOutgoing = false,
                senderName = "Leo",
            ),
        ),
        Chat(
            id = "6",
            title = "Weather Bot",
            kind = ChatKind.Private,
            colorIndex = 4,
            username = "weather_bot",
            bio = "Daily forecast and trail conditions for your saved places.",
            isVerified = true,
            folderIds = setOf("bots"),
            lastMessage = MessagePreview(
                text = "Trail tip: Golden Gate Park is dry and quiet this weekend.",
                timestamp = now - 5 * 3_600_000L,
                isOutgoing = false,
            ),
        ),
    )

    private fun message(
        id: String,
        chatId: String = "1",
        senderId: String,
        senderName: String,
        text: String,
        minutesAgo: Long,
        outgoing: Boolean = false,
        delivery: DeliveryState = DeliveryState.Read,
        kind: MessageKind = MessageKind.Text,
        replyToId: String? = null,
        replySender: String? = null,
        replyText: String? = null,
        forwardedFrom: String? = null,
        edited: Boolean = false,
        senderColor: Int = 2,
        media: MediaInfo? = null,
        reactions: List<MessageReaction> = emptyList(),
        isService: Boolean = false,
    ) = Message(
        id = id,
        chatId = chatId,
        senderId = senderId,
        senderName = senderName,
        senderColorIndex = senderColor,
        text = text,
        timestamp = now - minutesAgo * 60_000L,
        isOutgoing = outgoing,
        delivery = delivery,
        kind = kind,
        replyToId = replyToId,
        replyToPreview = if (replyToId != null && replyText != null) {
            com.droidosgram.app.core.model.ReplyPreview(
                senderName = replySender ?: "Mia Chen",
                text = replyText,
                kind = MessageKind.Text,
            )
        } else {
            null
        },
        forwardedFrom = forwardedFrom,
        isEdited = edited,
        media = media,
        reactions = reactions,
        isService = isService,
    )

    private fun photo(
        id: String,
        chatId: String,
        senderId: String,
        senderName: String,
        uri: String,
        name: String,
        minutesAgo: Long,
        senderColor: Int = 2,
        outgoing: Boolean = true,
    ) = message(
        id = id,
        chatId = chatId,
        senderId = senderId,
        senderName = senderName,
        text = "",
        minutesAgo = minutesAgo,
        outgoing = outgoing,
        kind = MessageKind.Photo,
        senderColor = senderColor,
        media = MediaInfo(kind = MediaKind.Photo, uri = uri, fileName = name, width = 1200, height = 1500),
    )

    private fun video(
        id: String,
        chatId: String,
        senderId: String,
        senderName: String,
        uri: String,
        name: String,
        minutesAgo: Long,
        seconds: Int,
    ) = message(
        id = id,
        chatId = chatId,
        senderId = senderId,
        senderName = senderName,
        text = "",
        minutesAgo = minutesAgo,
        outgoing = true,
        kind = MessageKind.Video,
        senderColor = 0,
        media = MediaInfo(
            kind = MediaKind.Video,
            uri = uri,
            fileName = name,
            width = 1280,
            height = 720,
            durationSeconds = seconds,
        ),
    )

    val messages = mapOf(
        "1" to listOf(
            message(
                id = "m1",
                senderId = "101",
                senderName = "Mia Chen",
                text = "Hey Alex! Did you get a chance to look at the onboarding flow?",
                minutesAgo = 64,
            ),
            message(
                id = "m2",
                senderId = "101",
                senderName = "Mia Chen",
                text = "The welcome screen feels much calmer now.",
                minutesAgo = 63,
                reactions = listOf(MessageReaction("\uD83D\uDC4D", 1, isChosen = true)),
            ),
            message(
                id = "m3",
                senderId = "me",
                senderName = "Alex Morgan",
                text = "Yes! The spacing is way better. I only tweaked the primary button label.",
                minutesAgo = 58,
                outgoing = true,
                delivery = DeliveryState.Read,
                senderColor = 0,
                replyToId = "m2",
                replySender = "Mia Chen",
                replyText = "The welcome screen feels much calmer now.",
            ),
            message(
                id = "m4",
                senderId = "me",
                senderName = "Alex Morgan",
                text = "Also pushed the dark palette to the branch \u2014 let me know what you think.",
                minutesAgo = 57,
                outgoing = true,
                delivery = DeliveryState.Read,
                senderColor = 0,
                edited = true,
                reactions = listOf(
                    MessageReaction("\u2764\uFE0F", 2, isChosen = true),
                    MessageReaction("\uD83D\uDE01", 1),
                ),
            ),
            message(
                id = "m4v",
                senderId = "101",
                senderName = "Mia Chen",
                text = "",
                minutesAgo = 10,
                kind = MessageKind.Voice,
                media = MediaInfo(
                    kind = MediaKind.Voice,
                    uri = "demo://voice/21",
                    fileName = "Voice message",
                    durationSeconds = 21,
                ),
                senderColor = 2,
                reactions = listOf(MessageReaction("\u2764\uFE0F", 2)),
            ),
            message(
                id = "m5",
                senderId = "101",
                senderName = "Mia Chen",
                text = "Looks great in both themes.",
                minutesAgo = 6,
            ),
            message(
                id = "m6",
                senderId = "101",
                senderName = "Mia Chen",
                text = "See you at the coffee place at 6?",
                minutesAgo = 4,
                reactions = listOf(MessageReaction("\uD83D\uDC4D", 1)),
            ),
            message(
                id = "m7",
                senderId = "me",
                senderName = "Alex Morgan",
                text = "On my way!",
                minutesAgo = 1,
                outgoing = true,
                delivery = DeliveryState.Sending,
                senderColor = 0,
            ),
        ),
        "2" to listOf(
            message(
                id = "svc1",
                chatId = "2",
                senderId = "me",
                senderName = "Alex Morgan",
                text = "You joined Design Team",
                minutesAgo = 131,
                senderColor = 0,
                isService = true,
            ),
            message(
                id = "g1",
                chatId = "2",
                senderId = "102",
                senderName = "Jonas Weber",
                text = "Uploaded the new iOS mockups to the shared folder.",
                minutesAgo = 22,
                senderColor = 6,
                reactions = listOf(MessageReaction("\u2764\uFE0F", 3), MessageReaction("\uD83D\uDD25", 1)),
            ),
            photo(
                id = "g2",
                chatId = "2",
                senderId = "101",
                senderName = "Mia Chen",
                uri = "demo://photo/art?i=2",
                name = "mockup.png",
                minutesAgo = 21,
                outgoing = false,
            ),
        ),
        "4" to listOf(
            message(
                id = "s1",
                chatId = "4",
                senderId = "me",
                senderName = "Alex Morgan",
                text = "Gift ideas: ceramic mug, film camera, hiking socks",
                minutesAgo = 2880,
                outgoing = true,
                senderColor = 0,
            ),
            message(
                id = "s2",
                chatId = "4",
                senderId = "me",
                senderName = "Alex Morgan",
                text = "Remember to book the train tickets for Saturday \uD83D\uDE86",
                minutesAgo = 420,
                outgoing = true,
                senderColor = 0,
            ),
            photo("s3", "4", "me", "Alex Morgan", "demo://photo/trail", "ridge-trail.png", 410),
            video("s4", "4", "me", "Alex Morgan", "demo://photo/art?i=1", "road-trip.mp4", 405, 92),
            photo("s5", "4", "me", "Alex Morgan", "demo://photo/art?i=2", "photo-2.png", 400),
            photo("s6", "4", "me", "Alex Morgan", "demo://photo/art?i=3", "photo-3.png", 395),
            video("s7", "4", "me", "Alex Morgan", "demo://photo/art?i=4", "breakfast.mp4", 392, 14),
            photo("s8", "4", "me", "Alex Morgan", "demo://photo/art?i=5", "photo-5.png", 390),
            photo("s9", "4", "me", "Alex Morgan", "demo://photo/art?i=6", "photo-6.png", 388),
            photo("s10", "4", "me", "Alex Morgan", "demo://photo/art?i=7", "photo-7.png", 386),
            video("s11", "4", "me", "Alex Morgan", "demo://photo/art?i=8", "coffee.mp4", 384, 47),
            message(
                id = "s12",
                chatId = "4",
                senderId = "me",
                senderName = "Alex Morgan",
                text = "Weekend reading: https://example.com/trails",
                minutesAgo = 380,
                outgoing = true,
                senderColor = 0,
            ),
            message(
                id = "s13",
                chatId = "4",
                senderId = "me",
                senderName = "Alex Morgan",
                text = "",
                minutesAgo = 370,
                outgoing = true,
                senderColor = 0,
                kind = MessageKind.Document,
                media = MediaInfo(
                    kind = MediaKind.Document,
                    uri = "demo://doc/trip-plan.pdf",
                    fileName = "trip-plan.pdf",
                    sizeBytes = 1_240_000,
                ),
            ),
        ),
        "5" to listOf(
            message(
                id = "w1",
                chatId = "5",
                senderId = "104",
                senderName = "Leo Park",
                text = "I'll bring the tent",
                minutesAgo = 3 * 1440,
                senderColor = 7,
            ),
        ),
        "6" to listOf(
            message(
                id = "b1",
                chatId = "6",
                senderId = "bot_weather",
                senderName = "Weather Bot",
                text = "Good morning! Today in San Francisco: 18\u00B0C, light fog clearing by noon.",
                minutesAgo = 210,
                senderColor = 4,
            ),
        ),
    )
}

@Composable
private fun PreviewFrame(dark: Boolean, content: @Composable () -> Unit) {
    DroidOsGramTheme(themeMode = if (dark) ThemeMode.Dark else ThemeMode.Light) {
        Box(modifier = Modifier.fillMaxSize().background(IosTheme.colors.background)) {
            content()
        }
    }
}

@Composable
private fun previewRepository() = PreviewRepository(PreviewData.chats, PreviewData.messages)

@Preview(name = "Welcome \u00B7 Light", widthDp = 393, heightDp = 852)
@Composable
private fun WelcomeLightPreview() {
    PreviewFrame(dark = false) {
        WelcomeScreen(
            missingConfig = false,
            demoAvailable = true,
            debugBuild = true,
            onSignIn = {},
            onTryDemo = {},
            onDismissMissingConfig = {},
            onSaveCredentials = { _, _ -> null },
            onShowBanner = { _, _ -> },
        )
    }
}

@Preview(name = "Welcome \u00B7 Dark", widthDp = 393, heightDp = 852)
@Composable
private fun WelcomeDarkPreview() {
    PreviewFrame(dark = true) {
        WelcomeScreen(
            missingConfig = false,
            demoAvailable = true,
            debugBuild = true,
            onSignIn = {},
            onTryDemo = {},
            onDismissMissingConfig = {},
            onSaveCredentials = { _, _ -> null },
            onShowBanner = { _, _ -> },
        )
    }
}

@Preview(name = "Chats \u00B7 Light", widthDp = 393, heightDp = 852)
@Composable
private fun ChatsLightPreview() {
    val repo = previewRepository()
    PreviewFrame(dark = false) {
        ChatsScreen(
            repo = repo,
            chats = PreviewData.chats,
            connection = ConnectionState.Connected,
            bottomPadding = 88.dp,
            onOpenChat = {},
            onOpenSearch = {},
            onNewChat = {},
            onOpenStories = {},
            onShowBanner = { _, _ -> },
        )
    }
}

@Preview(name = "Chats \u00B7 Dark", widthDp = 393, heightDp = 852)
@Composable
private fun ChatsDarkPreview() {
    val repo = previewRepository()
    PreviewFrame(dark = true) {
        ChatsScreen(
            repo = repo,
            chats = PreviewData.chats,
            connection = ConnectionState.Connected,
            bottomPadding = 88.dp,
            onOpenChat = {},
            onOpenSearch = {},
            onNewChat = {},
            onOpenStories = {},
            onShowBanner = { _, _ -> },
        )
    }
}

@Preview(name = "Conversation \u00B7 Light", widthDp = 393, heightDp = 852)
@Composable
private fun ConversationLightPreview() {
    val repo = previewRepository()
    PreviewFrame(dark = false) {
        ConversationScreen(
            repo = repo,
            chatId = "1",
            onBack = {},
            onOpenProfile = {},
            onShowBanner = { _, _ -> },
        )
    }
}

@Preview(name = "Conversation \u00B7 Dark", widthDp = 393, heightDp = 852)
@Composable
private fun ConversationDarkPreview() {
    val repo = previewRepository()
    PreviewFrame(dark = true) {
        ConversationScreen(
            repo = repo,
            chatId = "1",
            onBack = {},
            onOpenProfile = {},
            onShowBanner = { _, _ -> },
        )
    }
}

@Preview(name = "Group Conversation \u00B7 Light", widthDp = 393, heightDp = 852)
@Composable
private fun GroupConversationLightPreview() {
    val repo = previewRepository()
    PreviewFrame(dark = false) {
        ConversationScreen(
            repo = repo,
            chatId = "2",
            onBack = {},
            onOpenProfile = {},
            onShowBanner = { _, _ -> },
        )
    }
}

@Preview(name = "Contacts \u00B7 Light", widthDp = 393, heightDp = 852)
@Composable
private fun ContactsLightPreview() {
    PreviewFrame(dark = false) {
        ContactsScreen(
            contacts = PreviewData.contacts,
            bottomPadding = 88.dp,
            onOpenChat = {},
        )
    }
}

@Preview(name = "Settings \u00B7 Dark", widthDp = 393, heightDp = 852)
@Composable
private fun SettingsDarkPreview() {
    PreviewFrame(dark = true) {
        SettingsScreen(
            user = PreviewData.user,
            themeMode = ThemeMode.Dark,
            hapticsEnabled = true,
            demoMode = true,
            bottomPadding = 88.dp,
            onOpenProfile = {},
            onThemeChange = {},
            onHapticsChange = {},
            onSignOut = {},
            onResetDemo = {},
        )
    }
}

@Preview(name = "Sign in \u00B7 Code \u00B7 Light", widthDp = 393, heightDp = 852)
@Composable
private fun AuthCodePreview() {
    PreviewFrame(dark = false) {
        AuthScreen(
            authState = AuthState.WaitCode(
                phone = "+1 555 010 0199",
                error = "That code is incorrect. Check it and try again.",
            ),
            onBack = {},
            onRetry = {},
            onSubmitPhone = {},
            onSubmitCode = {},
            onSubmitPassword = {},
        )
    }
}

@Preview(name = "Tab bar \u00B7 Light", widthDp = 393, heightDp = 852)
@Composable
private fun TabBarLightPreview() {
    DroidOsGramTheme(themeMode = ThemeMode.Light) {
        Box(modifier = Modifier.fillMaxSize().glassBackdrop()) {
            HomeTabBar(
                selected = HomeTab.Chats,
                unread = 7,
                onSelect = {},
                onOpenSearch = {},
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
            )
        }
    }
}

@Preview(name = "Tab bar \u00B7 Dark", widthDp = 393, heightDp = 852)
@Composable
private fun TabBarDarkPreview() {
    DroidOsGramTheme(themeMode = ThemeMode.Dark) {
        Box(modifier = Modifier.fillMaxSize().glassBackdrop()) {
            HomeTabBar(
                selected = HomeTab.Contacts,
                unread = 7,
                onSelect = {},
                onOpenSearch = {},
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
            )
        }
    }
}

@Preview(name = "Contacts \u00B7 Dark", widthDp = 393, heightDp = 852)
@Composable
private fun ContactsDarkPreview() {
    PreviewFrame(dark = true) {
        ContactsScreen(
            contacts = PreviewData.contacts,
            bottomPadding = 88.dp,
            onOpenChat = {},
        )
    }
}

@Preview(name = "Settings \u00B7 Light", widthDp = 393, heightDp = 852)
@Composable
private fun SettingsLightPreview() {
    PreviewFrame(dark = false) {
        SettingsScreen(
            user = PreviewData.user,
            themeMode = ThemeMode.Light,
            hapticsEnabled = true,
            demoMode = true,
            bottomPadding = 88.dp,
            onOpenProfile = {},
            onThemeChange = {},
            onHapticsChange = {},
            onSignOut = {},
            onResetDemo = {},
        )
    }
}

@Preview(name = "Home Chats \u00B7 Light", widthDp = 393, heightDp = 852)
@Composable
private fun HomeChatsLightPreview() {
    val repo = previewRepository()
    PreviewFrame(dark = false) {
        Box(modifier = Modifier.fillMaxSize()) {
            ChatsScreen(
                repo = repo,
                chats = PreviewData.chats,
                connection = ConnectionState.Connected,
                bottomPadding = 108.dp,
                onOpenChat = {},
                onOpenSearch = {},
                onNewChat = {},
                onOpenStories = {},
                onShowBanner = { _, _ -> },
            )
            HomeTabBar(
                selected = HomeTab.Chats,
                unread = PreviewData.chats.sumOf { it.unreadCount },
                onSelect = {},
                onOpenSearch = {},
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Preview(name = "Home Chats \u00B7 Dark", widthDp = 393, heightDp = 852)
@Composable
private fun HomeChatsDarkPreview() {
    val repo = previewRepository()
    PreviewFrame(dark = true) {
        Box(modifier = Modifier.fillMaxSize()) {
            ChatsScreen(
                repo = repo,
                chats = PreviewData.chats,
                connection = ConnectionState.Connected,
                bottomPadding = 108.dp,
                onOpenChat = {},
                onOpenSearch = {},
                onNewChat = {},
                onOpenStories = {},
                onShowBanner = { _, _ -> },
            )
            HomeTabBar(
                selected = HomeTab.Chats,
                unread = PreviewData.chats.sumOf { it.unreadCount },
                onSelect = {},
                onOpenSearch = {},
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Preview(name = "Home Calls \u00B7 Light", widthDp = 393, heightDp = 852)
@Composable
private fun HomeCallsLightPreview() {
    PreviewFrame(dark = false) {
        Box(modifier = Modifier.fillMaxSize()) {
            CallsScreen(
                calls = PreviewData.calls,
                demoMode = true,
                bottomPadding = 108.dp,
                onOpenChat = {},
                onShowBanner = { _, _ -> },
            )
            HomeTabBar(
                selected = HomeTab.Calls,
                unread = PreviewData.chats.sumOf { it.unreadCount },
                onSelect = {},
                onOpenSearch = {},
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Preview(name = "Calls \u00B7 Dark", widthDp = 393, heightDp = 852)
@Composable
private fun CallsDarkPreview() {
    PreviewFrame(dark = true) {
        CallsScreen(
            calls = PreviewData.calls,
            demoMode = true,
            bottomPadding = 88.dp,
            onOpenChat = {},
            onShowBanner = { _, _ -> },
        )
    }
}

@Preview(name = "Profile \u00B7 Light", widthDp = 393, heightDp = 852)
@Composable
private fun ProfileLightPreview() {
    val repo = previewRepository()
    PreviewFrame(dark = false) {
        ProfileScreen(
            repo = repo,
            chatId = null,
            onBack = {},
            onOpenEditProfile = {},
            onOpenSearch = {},
            onOpenChat = {},
            onShowBanner = { _, _ -> },
        )
    }
}

@Preview(name = "Profile \u00B7 Dark", widthDp = 393, heightDp = 1400)
@Composable
private fun ProfileDarkPreview() {
    val repo = previewRepository()
    PreviewFrame(dark = true) {
        ProfileScreen(
            repo = repo,
            chatId = null,
            onBack = {},
            onOpenEditProfile = {},
            onOpenSearch = {},
            onOpenChat = {},
            onShowBanner = { _, _ -> },
        )
    }
}

@Preview(name = "Chat Profile \u00B7 Light", widthDp = 393, heightDp = 852)
@Composable
private fun ChatProfileLightPreview() {
    val repo = previewRepository()
    PreviewFrame(dark = false) {
        ProfileScreen(
            repo = repo,
            chatId = "1",
            onBack = {},
            onOpenEditProfile = {},
            onOpenSearch = {},
            onOpenChat = {},
            onShowBanner = { _, _ -> },
        )
    }
}

@Preview(name = "Search \u00B7 Light", widthDp = 393, heightDp = 852)
@Composable
private fun SearchLightPreview() {
    val repo = previewRepository()
    PreviewFrame(dark = false) {
        SearchScreen(
            repo = repo,
            chats = PreviewData.chats,
            contacts = PreviewData.contacts,
            onBack = {},
            onOpenChat = {},
            onOpenContactChat = {},
        )
    }
}

@Preview(name = "Edit Profile \u00B7 Light", widthDp = 393, heightDp = 852)
@Composable
private fun EditProfileLightPreview() {
    val repo = previewRepository()
    PreviewFrame(dark = false) {
        EditProfileScreen(
            user = PreviewData.user,
            repo = repo,
            onBack = {},
            onShowBanner = { _, _ -> },
        )
    }
}
