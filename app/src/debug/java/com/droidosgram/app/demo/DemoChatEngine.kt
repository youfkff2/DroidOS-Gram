package com.droidosgram.app.demo

import com.droidosgram.app.core.data.AuthState
import com.droidosgram.app.core.data.ConnectionState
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
import com.droidosgram.app.core.model.MessageReaction
import com.droidosgram.app.core.model.MessageSearchResult
import com.droidosgram.app.core.model.ProfileMusic
import com.droidosgram.app.core.model.Story
import com.droidosgram.app.core.model.UserProfile
import com.droidosgram.app.core.model.toPreview
import com.droidosgram.app.core.model.toReplyPreview
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * In-memory Telegram-like backend used only by debug builds so the full UI can be
 * evaluated without credentials or network access. Not referenced by release code.
 */
class DemoChatEngine(
    private val scope: CoroutineScope,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private data class Participant(val id: String, val name: String, val colorIndex: Int, val outgoing: Boolean = false)

    private data class GroupMember(val id: String, val name: String, val colorIndex: Int)

    private val _authState = MutableStateFlow<AuthState>(AuthState.Ready)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _currentUser = MutableStateFlow<UserProfile?>(null)
    val currentUser: StateFlow<UserProfile?> = _currentUser.asStateFlow()

    private val _chats = MutableStateFlow<List<Chat>>(emptyList())
    val chats: StateFlow<List<Chat>> = _chats.asStateFlow()

    private val _contacts = MutableStateFlow<List<Contact>>(emptyList())
    val contacts: StateFlow<List<Contact>> = _contacts.asStateFlow()

    private val _folders = MutableStateFlow(DEFAULT_FOLDERS)

    val folders: StateFlow<List<ChatFolder>> = _folders.asStateFlow()

    val connection: StateFlow<ConnectionState> = MutableStateFlow(ConnectionState.Connected).asStateFlow()

    private val _stories = MutableStateFlow<List<Story>>(emptyList())
    val stories: StateFlow<List<Story>> = _stories.asStateFlow()

    private val _calls = MutableStateFlow<List<CallEntry>>(emptyList())
    val calls: StateFlow<List<CallEntry>> = _calls.asStateFlow()

    private val messageFlows = mutableMapOf<String, MutableStateFlow<List<Message>>>()
    private val typingFlows = mutableMapOf<String, MutableStateFlow<Boolean>>()
    private val pendingJobs = mutableMapOf<String, Job>()
    private val deliveryJobs = mutableMapOf<String, Job>()
    private val groupMembers = mutableMapOf<String, List<GroupMember>>()

    private var idCounter = 1L
    private var replyCounter = 0
    private var activeChatId: String? = null
    private var seededAt: Long = 0L

    init {
        reset()
    }

    fun messagesFlow(chatId: String): StateFlow<List<Message>> =
        messageFlows.getOrPut(chatId) { MutableStateFlow(emptyList()) }

    fun typingFlow(chatId: String): MutableStateFlow<Boolean> =
        typingFlows.getOrPut(chatId) { MutableStateFlow(false) }

    fun setActiveChat(chatId: String?) {
        activeChatId = chatId
        if (chatId != null) clearUnread(chatId)
    }

    fun reset() {
        pendingJobs.values.forEach { it.cancel() }
        pendingJobs.clear()
        deliveryJobs.values.forEach { it.cancel() }
        deliveryJobs.clear()
        messageFlows.clear()
        typingFlows.clear()
        groupMembers.clear()
        idCounter = 1L
        replyCounter = 0
        activeChatId = null
        seededAt = clock()
        _authState.value = AuthState.Ready
        _folders.value = DEFAULT_FOLDERS

        val me = Participant(ME_ID, "Alex Morgan", 0, outgoing = true)
        _currentUser.value = UserProfile(
            id = ME_ID,
            firstName = "Alex",
            lastName = "Morgan",
            username = "alexmorgan",
            phone = "+1 (415) 555-0132",
            bio = "Building calm, thoughtful software. Coffee and long walks.",
            colorIndex = 0,
            music = ProfileMusic("Dance of the Knights", "Symphony Orchestra"),
        )

        _stories.value = listOf(
            Story(
                id = "chat_mia",
                title = "Mia",
                colorIndex = 2,
                hasUnread = true,
                caption = "Studio moodboard for the new onboarding flow \u2728",
                emoji = "\uD83C\uDFA8",
                minutesAgo = 12,
            ),
            Story(
                id = "chat_noah",
                title = "Noah",
                colorIndex = 1,
                hasUnread = true,
                isLive = true,
                caption = "Live from the print studio \u2014 sketching new stickers",
                emoji = "\uD83C\uDF99\uFE0F",
                minutesAgo = 0,
            ),
            Story(
                id = "chat_sara",
                title = "Sara",
                colorIndex = 5,
                hasUnread = true,
                caption = "Sunset run by the harbor \uD83C\uDF07",
                emoji = "\uD83C\uDFC3\u200D\u2640\uFE0F",
                minutesAgo = 45,
            ),
            Story(
                id = "chat_lucas",
                title = "Lucas",
                colorIndex = 6,
                hasUnread = false,
                caption = "Espresso #3 today \u2615",
                emoji = "\u2615",
                minutesAgo = 180,
            ),
            Story(
                id = "chat_mom",
                title = "Mom",
                colorIndex = 7,
                hasUnread = false,
                caption = "Garden tomatoes are finally ripe \uD83C\uDF45",
                emoji = "\uD83C\uDF45",
                minutesAgo = 300,
            ),
        )
        _calls.value = listOf(
            CallEntry(
                id = "call_1",
                chatId = "chat_mia",
                title = "Mia Chen",
                colorIndex = 2,
                isOutgoing = true,
                isVideo = true,
                timestamp = timeAgo(12),
                durationSeconds = 272,
            ),
            CallEntry(
                id = "call_2",
                chatId = "chat_design",
                title = "Design Crew",
                colorIndex = 5,
                isOutgoing = false,
                isMissed = true,
                timestamp = timeAgo(126),
            ),
            CallEntry(
                id = "call_3",
                chatId = "chat_dad",
                title = "Dad",
                colorIndex = 3,
                isOutgoing = false,
                timestamp = timeAgo(310),
                durationSeconds = 754,
            ),
            CallEntry(
                id = "call_4",
                chatId = "chat_sara",
                title = "Sara Lindqvist",
                colorIndex = 5,
                isOutgoing = true,
                timestamp = timeAgo(1460),
                durationSeconds = 72,
            ),
        )

        val chats = listOf(
            Chat(
                id = "chat_mia",
                title = "Mia Chen",
                kind = ChatKind.Private,
                colorIndex = 2,
                username = "miachen",
                phone = "+1 (415) 555-0177",
                bio = "Product designer in San Francisco. Tea, typography and tiny details.",
                isOnline = true,
                isPinned = true,
                unreadCount = 2,
                folderIds = setOf("personal", "work"),
                lastSeenText = "online",
                music = ProfileMusic("Morning Light", "Quiet Piano"),
            ),
            Chat(
                id = "chat_design",
                title = "Design Crew",
                kind = ChatKind.Group,
                colorIndex = 5,
                memberCount = 8,
                bio = "Weekly critiques, motion studies and shipping notes.",
                isPinned = true,
                unreadCount = 5,
                folderIds = setOf("work"),
            ),
            Chat(
                id = "chat_saved",
                title = "Saved Messages",
                kind = ChatKind.Saved,
                colorIndex = 0,
                isPinned = true,
            ),
            Chat(
                id = "chat_dad",
                title = "Dad",
                kind = ChatKind.Private,
                colorIndex = 3,
                phone = "+1 (503) 555-0119",
                bio = "Retired teacher. Fly fishing and good bread.",
                isOnline = false,
                lastSeenText = "last seen 2 hours ago",
                folderIds = setOf("personal"),
            ),
            Chat(
                id = "chat_sara",
                title = "Sara Lindqvist",
                kind = ChatKind.Private,
                colorIndex = 5,
                username = "saralind",
                phone = "+46 70 555 0142",
                bio = "Frontend engineer. Probably outside.",
                isOnline = true,
                isMuted = true,
                unreadCount = 1,
                folderIds = setOf("personal", "work"),
            ),
            Chat(
                id = "chat_hikers",
                title = "Weekend Hikers",
                kind = ChatKind.Group,
                colorIndex = 4,
                memberCount = 12,
                bio = "Trail plans, carpooling and snack coordination.",
                isMuted = true,
                unreadCount = 2,
                folderIds = setOf("personal", "groups"),
            ),
            Chat(
                id = "chat_lucas",
                title = "Lucas Rivera",
                kind = ChatKind.Private,
                colorIndex = 6,
                username = "lucasrivera",
                phone = "+1 (646) 555-0164",
                bio = "Android developer. Espresso enthusiast.",
                isOnline = false,
                lastSeenText = "last seen recently",
                folderIds = setOf("work"),
            ),
            Chat(
                id = "chat_noah",
                title = "Noah Kim",
                kind = ChatKind.Private,
                colorIndex = 1,
                username = "noahkim",
                phone = "+1 (206) 555-0188",
                bio = "Illustrator and part-time baker.",
                isOnline = true,
                unreadCount = 1,
                folderIds = setOf("work", "personal"),
            ),
            Chat(
                id = "chat_mom",
                title = "Mom",
                kind = ChatKind.Private,
                colorIndex = 7,
                phone = "+1 (503) 555-0108",
                bio = "Gardener, reader, excellent cook.",
                isOnline = false,
                lastSeenText = "last seen yesterday",
                folderIds = setOf("personal"),
            ),
            Chat(
                id = "chat_weather",
                title = "Weather Bot",
                kind = ChatKind.Private,
                colorIndex = 4,
                username = "weather_bot",
                bio = "Daily forecast and trail conditions for your saved places.",
                isVerified = true,
                folderIds = setOf("bots"),
            ),
        )

        val chatMap = chats.associateBy { it.id }.toMutableMap()
        chats.forEach { chat ->
            messageFlows[chat.id] = MutableStateFlow(emptyList())
            typingFlows[chat.id] = MutableStateFlow(false)
        }

        groupMembers["chat_design"] = listOf(
            GroupMember("member_jonas", "Jonas Weber", 6),
            GroupMember("member_priya", "Priya Nair", 4),
            GroupMember("member_mia", "Mia Chen", 2),
            GroupMember("member_lucas", "Lucas Rivera", 1),
        )
        groupMembers["chat_hikers"] = listOf(
            GroupMember("member_priya", "Priya Nair", 4),
            GroupMember("member_lucas", "Lucas Rivera", 1),
            GroupMember("member_sara", "Sara Lindqvist", 5),
            GroupMember("member_omar", "Omar Haddad", 3),
        )

        fun add(chatId: String, message: Message) {
            val current = messageFlows.getValue(chatId).value
            messageFlows.getValue(chatId).value = current + message
        }

        fun pm(chat: Chat, outgoing: Boolean, text: String, minutesAgo: Long, edited: Boolean = false): Message {
            val sender = if (outgoing) {
                me
            } else {
                Participant("peer_${chat.id}", chat.title, chat.colorIndex)
            }
            return Message(
                id = nextId(),
                chatId = chat.id,
                senderId = sender.id,
                senderName = sender.name,
                senderColorIndex = sender.colorIndex,
                text = text,
                timestamp = timeAgo(minutesAgo),
                isOutgoing = outgoing,
                delivery = if (outgoing) DeliveryState.Read else DeliveryState.Read,
                isEdited = edited,
            )
        }

        fun gm(chatId: String, member: GroupMember, text: String, minutesAgo: Long): Message = Message(
            id = nextId(),
            chatId = chatId,
            senderId = member.id,
            senderName = member.name,
            senderColorIndex = member.colorIndex,
            text = text,
            timestamp = timeAgo(minutesAgo),
        )

        // Mia Chen
        run {
            val chat = chatMap.getValue("chat_mia")
            val m1 = pm(chat, false, "Hey Alex! Did you get a chance to look at the new chat bubble specs?", 1540)
            val m2 = pm(chat, false, "The motion pass is ready too — it finally feels like the reference.", 1536).copy(
                reactions = listOf(MessageReaction("👍", 2, isChosen = true)),
            )
            val m3 = pm(chat, true, "Just opened them. The grouping and tighter corners feel very iOS — I like it.", 1532)
            val m4 = pm(chat, false, "Right? I was worried the blue was too bright, but #007AFF holds up nicely in both themes.", 1528)
            val m5 = pm(chat, true, "Agreed. The timestamp inside the bubble keeps things clean too.", 1522)
            val m6 = pm(chat, false, "A few references for the wallpaper and spacing.", 1518).copy(
                kind = MessageKind.Photo,
                media = MediaInfo(
                    kind = MediaKind.Photo,
                    uri = "demo://photo/moodboard",
                    fileName = "moodboard.png",
                    width = 1200,
                    height = 900,
                ),
            )
            val m7 = pm(chat, true, "", 1516).copy(
                kind = MessageKind.Document,
                media = MediaInfo(
                    kind = MediaKind.Document,
                    uri = "demo://doc/moodboard-notes.pdf",
                    fileName = "moodboard-notes.pdf",
                    sizeBytes = 248_320,
                ),
            )
            val m8 = pm(chat, true, "Saved. I'll try the soft blue-gray wallpaper first.", 1512, edited = true)
            val m9 = pm(chat, false, "Morning! Ready for the design review at 10?", 34)
            val m10 = pm(chat, false, "", 30).copy(
                kind = MessageKind.Voice,
                media = MediaInfo(
                    kind = MediaKind.Voice,
                    uri = "demo://voice/21",
                    fileName = "Voice message",
                    durationSeconds = 21,
                ),
                reactions = listOf(MessageReaction("❤️", 2)),
            )
            val m11 = pm(chat, true, "Yep — just grabbing coffee ☕", 28).copy(
                replyToId = m9.id,
                replyToPreview = m9.toReplyPreview(),
                reactions = listOf(
                    MessageReaction("👍", 2, isChosen = true),
                    MessageReaction("😁", 5),
                ),
            )
            val m12 = pm(chat, false, "Perfect. I'll share my screen.", 23)
            val m13 = pm(chat, false, "Also, the composer feels much better with the send arrow disabled when empty.", 21)
            val m14 = pm(chat, false, "See you in five!", 18)
            listOf(m1, m2, m3, m4, m5, m6, m7, m8, m9, m10, m11, m12, m13, m14).forEach { add(chat.id, it) }
            chatMap[chat.id] = chat.copy(lastMessage = m14.toPreview())
        }

        // Design Crew
        run {
            val members = groupMembers.getValue("chat_design")
            val jonas = members[0]
            val priya = members[1]
            val mia = members[2]
            val lucas = members[3]
            val chat = chatMap.getValue("chat_design")
            val joined = Message(
                id = nextId(),
                chatId = chat.id,
                senderId = me.id,
                senderName = me.name,
                text = "You joined Design Crew",
                timestamp = timeAgo(131),
                isService = true,
            )
            val m1 = gm(chat.id, jonas, "Morning everyone 👋", 128)
            val m2 = gm(chat.id, priya, "The new motion spec feels so much smoother now ✨", 124).copy(
                reactions = listOf(MessageReaction("❤️", 3), MessageReaction("🔥", 1)),
            )
            val m3 = gm(chat.id, lucas, "320ms springs feel right on the Pixel 8. Not too bouncy.", 119)
            val m4 = gm(chat.id, mia, "Can we ship the first alpha build today?", 112)
            val m5 = Message(
                id = nextId(),
                chatId = chat.id,
                senderId = me.id,
                senderName = me.name,
                senderColorIndex = me.colorIndex,
                text = "CI is green — building the APK now. Artifact should be on the run in a few minutes.",
                timestamp = timeAgo(108),
                isOutgoing = true,
            )
            val m6 = gm(chat.id, jonas, "Nice. I'll take the login screen and chat list for a spin.", 104)
            val m7 = gm(chat.id, priya, "Please check dark mode too — especially the bottom sheets and unread badges.", 99)
            val m8 = Message(
                id = nextId(),
                chatId = chat.id,
                senderId = me.id,
                senderName = me.name,
                senderColorIndex = me.colorIndex,
                text = "Will do. Keep the feedback coming in this thread.",
                timestamp = timeAgo(94),
                isOutgoing = true,
            )
            val m9 = gm(chat.id, mia, "The contact list looks super clean on the small screen.", 31)
            val m10 = gm(chat.id, priya, "Second that. The A–Z rail is a nice touch.", 26)
            val m11 = gm(chat.id, jonas, "The new motion spec feels so much smoother now ✨", 12)
            listOf(joined, m1, m2, m3, m4, m5, m6, m7, m8, m9, m10, m11).forEach { add(chat.id, it) }
            chatMap[chat.id] = chat.copy(lastMessage = m11.toPreview())
            typingFlows[chat.id] = MutableStateFlow(false)
        }

        // Saved Messages — also seeds the own-profile media, files and links tabs.
        run {
            val chat = chatMap.getValue("chat_saved")
            val m1 = pm(chat, true, "Gift ideas: ceramic mug, film camera, hiking socks", 2880)
            val m2 = pm(chat, true, "Design notes: fewer borders, quieter surfaces, generous spacing.", 1440)
            val m3 = pm(chat, true, "Remember to book the train tickets for Saturday 🚆", 420)
            fun photo(uri: String, name: String, minutesAgo: Long, w: Int = 1200, h: Int = 1200) =
                pm(chat, true, "", minutesAgo).copy(
                    kind = MessageKind.Photo,
                    media = MediaInfo(kind = MediaKind.Photo, uri = uri, fileName = name, width = w, height = h),
                )
            fun video(uri: String, name: String, minutesAgo: Long, seconds: Int) =
                pm(chat, true, "", minutesAgo).copy(
                    kind = MessageKind.Video,
                    media = MediaInfo(
                        kind = MediaKind.Video,
                        uri = uri,
                        fileName = name,
                        width = 1280,
                        height = 720,
                        durationSeconds = seconds,
                    ),
                )
            val m4 = photo("demo://photo/trail", "ridge-trail.png", 410, 1200, 1500)
            val m5 = video("demo://photo/art?i=1", "road-trip.mp4", 405, 92)
            val m6 = photo("demo://photo/art?i=2", "photo-2.png", 400, 1500, 1200)
            val m7 = photo("demo://photo/art?i=3", "photo-3.png", 395, 1200, 1200)
            val m8 = video("demo://photo/art?i=4", "breakfast.mp4", 392, 14)
            val m9 = photo("demo://photo/art?i=5", "photo-5.png", 390, 1200, 1500)
            val m10 = photo("demo://photo/art?i=6", "photo-6.png", 388, 1500, 1200)
            val m11 = photo("demo://photo/art?i=7", "photo-7.png", 386, 1200, 1200)
            val m12 = video("demo://photo/art?i=8", "coffee.mp4", 384, 47)
            val link = pm(chat, true, "Weekend reading: https://example.com/trails", 380)
            val doc = pm(chat, true, "", 370).copy(
                kind = MessageKind.Document,
                media = MediaInfo(
                    kind = MediaKind.Document,
                    uri = "demo://doc/trip-plan.pdf",
                    fileName = "trip-plan.pdf",
                    sizeBytes = 1_240_000,
                ),
            )
            listOf(m1, m2, m3, m4, m5, m6, m7, m8, m9, m10, m11, m12, link, doc).forEach { add(chat.id, it) }
            chatMap[chat.id] = chat.copy(lastMessage = doc.toPreview())
        }

        // Dad
        run {
            val chat = chatMap.getValue("chat_dad")
            val m1 = pm(chat, false, "Did you land okay?", 190)
            val m2 = pm(chat, true, "Just got in! Waiting for my bag.", 184)
            val m3 = pm(chat, false, "Call me when you land ✈️", 180)
            val m4 = pm(chat, true, "Will do, Dad. Love you.", 176)
            listOf(m1, m2, m3, m4).forEach { add(chat.id, it) }
            chatMap[chat.id] = chat.copy(lastMessage = m3.toPreview())
            // Keep unread at zero: the last incoming message was already read by the user.
            chatMap[chat.id] = chatMap.getValue(chat.id).copy(lastMessage = m4.toPreview())
        }

        // Sara
        run {
            val chat = chatMap.getValue("chat_sara")
            val m1 = pm(chat, false, "The build artifact from CI works on my Pixel!", 96)
            val m2 = pm(chat, true, "Amazing. Any layout issues in dark mode?", 92)
            val m3 = pm(chat, false, "Only one tiny thing — the reply preview was a little cramped.", 90)
            val m4 = pm(chat, true, "Fixed in the next slice. Thanks for testing!", 86)
            val m5 = pm(chat, false, "Thank you! Sending the files tonight 📎", 45)
            listOf(m1, m2, m3, m4, m5).forEach { add(chat.id, it) }
            chatMap[chat.id] = chat.copy(lastMessage = m5.toPreview())
        }

        // Weekend Hikers
        run {
            val members = groupMembers.getValue("chat_hikers")
            val priya = members[0]
            val lucas = members[1]
            val sara = members[2]
            val omar = members[3]
            val chat = chatMap.getValue("chat_hikers")
            val m1 = gm(chat.id, sara, "Weather looks perfect for Saturday ☀️", 310)
            val m2 = gm(chat.id, omar, "I can drive four people. Leaving at 7:30?", 298)
            val m3 = Message(
                id = nextId(),
                chatId = chat.id,
                senderId = me.id,
                senderName = me.name,
                senderColorIndex = me.colorIndex,
                text = "Count me in! I'll bring snacks.",
                timestamp = timeAgo(290),
                isOutgoing = true,
            )
            val m4 = gm(chat.id, priya, "Trail map for Saturday is in the pinned message 🥾", 74).copy(
                kind = MessageKind.Photo,
                media = MediaInfo(
                    kind = MediaKind.Photo,
                    uri = "demo://photo/trail",
                    fileName = "ridge-trail.png",
                    width = 1200,
                    height = 900,
                ),
            )
            val m5 = gm(chat.id, omar, "", 73).copy(
                kind = MessageKind.Photo,
                media = MediaInfo(
                    kind = MediaKind.Photo,
                    uri = "demo://photo/art?i=4",
                    fileName = "lake.png",
                    width = 1200,
                    height = 1500,
                ),
            )
            val m6 = gm(chat.id, sara, "", 72).copy(
                kind = MessageKind.Photo,
                media = MediaInfo(
                    kind = MediaKind.Photo,
                    uri = "demo://photo/art?i=5",
                    fileName = "summit.png",
                    width = 1500,
                    height = 1200,
                ),
            )
            listOf(m1, m2, m3, m4, m5, m6).forEach { add(chat.id, it) }
            chatMap[chat.id] = chat.copy(lastMessage = m6.toPreview())
        }

        // Weather Bot
        run {
            val chat = chatMap.getValue("chat_weather")
            val m1 = pm(chat, false, "Good morning! Today in San Francisco: 18°C, light fog clearing by noon.", 210)
            val m2 = pm(chat, false, "Trail tip: Golden Gate Park is dry and quiet this weekend.", 205)
            listOf(m1, m2).forEach { add(chat.id, it) }
            chatMap[chat.id] = chat.copy(lastMessage = m2.toPreview())
        }

        // Lucas
        run {
            val chat = chatMap.getValue("chat_lucas")
            val m1 = pm(chat, false, "Want to pair on the TDLib session handling tomorrow?", 520)
            val m2 = pm(chat, true, "Sure — 10:30 works for me.", 512)
            val m3 = pm(chat, false, "Deal. I'll bring coffee ☕", 506)
            val m4 = pm(chat, true, "Perfect, see you at 7!", 480)
            listOf(m1, m2, m3, m4).forEach { add(chat.id, it) }
            chatMap[chat.id] = chat.copy(lastMessage = m4.toPreview())
        }

        // Noah
        run {
            val chat = chatMap.getValue("chat_noah")
            val m1 = pm(chat, true, "Could you send over the sticker drafts when they're ready?", 240)
            val m2 = pm(chat, false, "Just exported them. The set has 12 expressions.", 56)
            val m3 = pm(chat, false, "That works for me 👍", 52)
            listOf(m1, m2, m3).forEach { add(chat.id, it) }
            chatMap[chat.id] = chat.copy(lastMessage = m3.toPreview())
        }

        // Mom
        run {
            val chat = chatMap.getValue("chat_mom")
            val m1 = pm(chat, false, "Are you coming home this weekend?", 1320)
            val m2 = pm(chat, true, "Trying to! I'll know by Thursday.", 1310)
            val m3 = pm(chat, false, "Made your favorite soup 🍲", 620)
            val m4 = pm(chat, true, "Save me a bowl 😄", 600)
            listOf(m1, m2, m3, m4).forEach { add(chat.id, it) }
            chatMap[chat.id] = chat.copy(lastMessage = m4.toPreview())
        }

        _chats.value = chatMap.values.toList()
        _contacts.value = chatMap.values
            .filter { it.kind == ChatKind.Private && "bots" !in it.folderIds }
            .map { chat ->
                val parts = chat.title.split(" ", limit = 2)
                Contact(
                    id = "peer_${chat.id}",
                    chatId = chat.id,
                    firstName = parts.first(),
                    lastName = parts.getOrElse(1) { "" },
                    username = chat.username,
                    phone = chat.phone,
                    bio = chat.bio,
                    colorIndex = chat.colorIndex,
                    isOnline = chat.isOnline,
                    lastSeenText = chat.lastSeenText,
                )
            }
            .sortedBy { it.firstName.lowercase() }
    }

    private fun timeAgo(minutesAgo: Long): Long = seededAt - minutesAgo * 60_000L

    private fun nextId(): String = "m_${idCounter++}"

    private fun updateChat(chatId: String, transform: (Chat) -> Chat): Chat? {
        var updated: Chat? = null
        _chats.value = _chats.value.map { chat ->
            if (chat.id == chatId) transform(chat).also { updated = it } else chat
        }
        return updated
    }

    private fun refreshPreview(chatId: String, incrementUnread: Boolean = false) {
        val last = messageFlows[chatId]?.value?.lastOrNull()?.toPreview()
        updateChat(chatId) { chat ->
            chat.copy(
                lastMessage = last,
                unreadCount = if (incrementUnread) chat.unreadCount + 1 else chat.unreadCount,
            )
        }
    }

    private fun appendMessage(chatId: String, message: Message, incrementUnread: Boolean = false) {
        val flow = messageFlows.getOrPut(chatId) { MutableStateFlow(emptyList()) }
        flow.value = flow.value + message
        val active = activeChatId == chatId
        updateChat(chatId) { chat ->
            chat.copy(
                lastMessage = message.toPreview(),
                unreadCount = if (incrementUnread && !active) chat.unreadCount + 1 else if (active) 0 else chat.unreadCount,
            )
        }
    }

    private fun clearUnread(chatId: String) {
        updateChat(chatId) { chat -> if (chat.unreadCount == 0) chat else chat.copy(unreadCount = 0) }
    }

    private fun setMessageDelivery(chatId: String, messageId: String, delivery: DeliveryState) {
        val flow = messageFlows[chatId] ?: return
        flow.value = flow.value.map { if (it.id == messageId) it.copy(delivery = delivery) else it }
        if (flow.value.lastOrNull()?.id == messageId) {
            updateChat(chatId) { chat ->
                chat.copy(lastMessage = chat.lastMessage?.copy(delivery = delivery))
            }
        }
    }

    private fun scheduleDelivery(chatId: String, messageId: String) {
        deliveryJobs["$chatId/$messageId"]?.cancel()
        val job = scope.launch {
            delay(320)
            setMessageDelivery(chatId, messageId, DeliveryState.Sent)
            delay(520)
            setMessageDelivery(chatId, messageId, DeliveryState.Read)
        }
        deliveryJobs["$chatId/$messageId"] = job
    }

    private fun scheduleAutoReply(chatId: String) {
        val chat = _chats.value.firstOrNull { it.id == chatId } ?: return
        if (chat.kind == ChatKind.Saved) return
        pendingJobs[chatId]?.cancel()
        pendingJobs[chatId] = scope.launch {
            delay(850)
            if (_chats.value.firstOrNull { it.id == chatId }?.isBlocked == true) return@launch
            typingFlow(chatId).value = true
            delay(1300L + Random.nextLong(0, 500))
            typingFlow(chatId).value = false
            val currentChat = _chats.value.firstOrNull { it.id == chatId } ?: return@launch
            if (currentChat.isBlocked) return@launch
            val responder = chooseResponder(currentChat)
            val replyText = nextReplyText()
            val reply = Message(
                id = nextId(),
                chatId = chatId,
                senderId = responder.id,
                senderName = responder.name,
                senderColorIndex = responder.colorIndex,
                text = replyText,
                timestamp = clock(),
                isOutgoing = false,
            )
            appendMessage(chatId, reply, incrementUnread = true)
        }
    }

    private fun chooseResponder(chat: Chat): Participant = when (chat.kind) {
        ChatKind.Private -> Participant("peer_${chat.id}", chat.title, chat.colorIndex)
        ChatKind.Group -> {
            val members = groupMembers[chat.id].orEmpty()
            val member = members[replyCounter % members.size.coerceAtLeast(1)]
            Participant(member.id, member.name, member.colorIndex)
        }
        ChatKind.Saved -> Participant(ME_ID, "Alex Morgan", 0)
    }

    private fun nextReplyText(): String {
        val text = REPLY_POOL[replyCounter % REPLY_POOL.size]
        replyCounter += 1
        return text
    }

    fun sendText(chatId: String, text: String, replyToId: String? = null): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return false
        val chat = _chats.value.firstOrNull { it.id == chatId } ?: return false
        if (chat.isBlocked) return false
        val replySource = replyToId?.let { rid -> messageFlows[chatId]?.value?.firstOrNull { it.id == rid } }
        val message = Message(
            id = nextId(),
            chatId = chatId,
            senderId = ME_ID,
            senderName = "Alex Morgan",
            senderColorIndex = 0,
            text = trimmed,
            timestamp = clock(),
            isOutgoing = true,
            delivery = DeliveryState.Sending,
            replyToId = replySource?.id,
            replyToPreview = replySource?.toReplyPreview(),
        )
        appendMessage(chatId, message)
        scheduleDelivery(chatId, message.id)
        scheduleAutoReply(chatId)
        return true
    }

    fun editMessage(chatId: String, messageId: String, newText: String): Boolean {
        val trimmed = newText.trim()
        if (trimmed.isEmpty()) return false
        val flow = messageFlows[chatId] ?: return false
        val existing = flow.value.firstOrNull { it.id == messageId } ?: return false
        if (!existing.isOutgoing) return false
        flow.value = flow.value.map {
            if (it.id == messageId) it.copy(text = trimmed, isEdited = true) else it
        }
        if (flow.value.lastOrNull()?.id == messageId) refreshPreview(chatId)
        return true
    }

    fun deleteMessage(chatId: String, messageId: String): Boolean {
        val flow = messageFlows[chatId] ?: return false
        val target = flow.value.firstOrNull { it.id == messageId } ?: return false
        flow.value = flow.value.filterNot { it.id == messageId }
        if (target.isOutgoing && target.replyToId != null) {
            // no-op: replies keep their preview snapshot in this demo engine
        }
        if (flow.value.lastOrNull()?.id != target.id) {
            return true
        }
        refreshPreview(chatId)
        return true
    }

    fun forwardMessages(fromChatId: String, messageIds: List<String>, toChatId: String): Boolean {
        val target = _chats.value.firstOrNull { it.id == toChatId } ?: return false
        if (target.isBlocked) return false
        val sourceChat = _chats.value.firstOrNull { it.id == fromChatId } ?: return false
        val sourceMessages = messageFlows[fromChatId]?.value.orEmpty()
        val ids = messageIds.toSet()
        val toForward = sourceMessages.filter { it.id in ids }.sortedBy { it.timestamp }
        if (toForward.isEmpty()) return false
        var last: Message? = null
        toForward.forEach { source ->
            val copy = source.copy(
                id = nextId(),
                chatId = toChatId,
                senderId = ME_ID,
                senderName = "Alex Morgan",
                senderColorIndex = 0,
                timestamp = clock(),
                isOutgoing = true,
                delivery = DeliveryState.Sending,
                replyToId = null,
                replyToPreview = null,
                forwardedFrom = sourceChat.title,
                isEdited = false,
            )
            appendMessage(toChatId, copy)
            scheduleDelivery(toChatId, copy.id)
            last = copy
        }
        scheduleAutoReply(toChatId)
        return last != null
    }

    fun sendPhoto(chatId: String, uri: String, caption: String?): Boolean {
        val chat = _chats.value.firstOrNull { it.id == chatId } ?: return false
        if (chat.isBlocked) return false
        val message = Message(
            id = nextId(),
            chatId = chatId,
            senderId = ME_ID,
            senderName = "Alex Morgan",
            senderColorIndex = 0,
            text = caption.orEmpty().trim(),
            timestamp = clock(),
            isOutgoing = true,
            delivery = DeliveryState.Sending,
            kind = MessageKind.Photo,
            media = MediaInfo(kind = MediaKind.Photo, uri = uri, width = 1200, height = 900),
        )
        appendMessage(chatId, message)
        scheduleDelivery(chatId, message.id)
        scheduleAutoReply(chatId)
        return true
    }

    fun sendDocument(chatId: String, uri: String, fileName: String?, sizeBytes: Long?): Boolean {
        val chat = _chats.value.firstOrNull { it.id == chatId } ?: return false
        if (chat.isBlocked) return false
        val message = Message(
            id = nextId(),
            chatId = chatId,
            senderId = ME_ID,
            senderName = "Alex Morgan",
            senderColorIndex = 0,
            timestamp = clock(),
            isOutgoing = true,
            delivery = DeliveryState.Sending,
            kind = MessageKind.Document,
            media = MediaInfo(
                kind = MediaKind.Document,
                uri = uri,
                fileName = fileName ?: "Document",
                sizeBytes = sizeBytes,
            ),
        )
        appendMessage(chatId, message)
        scheduleDelivery(chatId, message.id)
        scheduleAutoReply(chatId)
        return true
    }

    fun setPinned(chatId: String, pinned: Boolean): Boolean {
        val chat = updateChat(chatId) { it.copy(isPinned = pinned) } ?: return false
        return chat.isPinned == pinned
    }

    fun setMuted(chatId: String, muted: Boolean): Boolean {
        val chat = updateChat(chatId) { it.copy(isMuted = muted) } ?: return false
        return chat.isMuted == muted
    }

    fun deleteChat(chatId: String): Boolean {
        val existing = _chats.value.firstOrNull { it.id == chatId } ?: return false
        pendingJobs.remove(chatId)?.cancel()
        typingFlows.remove(chatId)?.value = false
        messageFlows.remove(chatId)
        _chats.value = _chats.value.filterNot { it.id == chatId }
        _contacts.value = _contacts.value.filterNot { it.chatId == existing.id }
        return true
    }

    fun markAsRead(chatId: String) {
        clearUnread(chatId)
    }

    fun blockUser(chatId: String, blocked: Boolean): Boolean {
        val chat = _chats.value.firstOrNull { it.id == chatId } ?: return false
        if (chat.kind != ChatKind.Private) return false
        updateChat(chatId) { it.copy(isBlocked = blocked) }
        if (blocked) {
            pendingJobs.remove(chatId)?.cancel()
            typingFlow(chatId).value = false
        }
        return true
    }

    fun updateProfile(firstName: String, lastName: String, bio: String): Boolean {
        val first = firstName.trim()
        if (first.isEmpty()) return false
        val current = _currentUser.value ?: return false
        _currentUser.value = current.copy(firstName = first, lastName = lastName.trim(), bio = bio.trim())
        return true
    }

    suspend fun searchChats(query: String): List<Chat> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        return _chats.value.filter { chat ->
            chat.title.lowercase().contains(q) ||
                chat.username?.lowercase()?.contains(q) == true ||
                chat.lastMessage?.text?.lowercase()?.contains(q) == true
        }.sortedByDescending { it.lastMessage?.timestamp ?: 0L }
    }

    suspend fun searchMessages(query: String): List<MessageSearchResult> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        val results = mutableListOf<MessageSearchResult>()
        _chats.value.forEach { chat ->
            val flow = messageFlows[chat.id] ?: return@forEach
            flow.value.forEach { message ->
                val haystack = buildString {
                    append(message.text)
                    append(' ')
                    append(message.media?.fileName.orEmpty())
                }.lowercase()
                if (haystack.contains(q)) {
                    results.add(MessageSearchResult(chat = chat, message = message))
                }
            }
        }
        return results.sortedByDescending { it.message.timestamp }.take(60)
    }

    suspend fun logout() {
        pendingJobs.values.forEach { it.cancel() }
        pendingJobs.clear()
        typingFlows.values.forEach { it.value = false }
        _authState.value = AuthState.LoggedOut
    }

    fun close() {
        pendingJobs.values.forEach { it.cancel() }
        pendingJobs.clear()
        deliveryJobs.values.forEach { it.cancel() }
        deliveryJobs.clear()
    }

    companion object {
        const val ME_ID = "me"

        private val DEFAULT_FOLDERS = listOf(
            ChatFolder("all", "All"),
            ChatFolder("groups", "Groups"),
            ChatFolder("work", "WORK"),
            ChatFolder("bots", "Bots"),
            ChatFolder("personal", "Personal"),
            ChatFolder("unread", "Unread"),
        )

        private val REPLY_POOL = listOf(
            "Sounds good to me 👍",
            "Love that — let's do it.",
            "Got it, thanks!",
            "Haha, exactly 😄",
            "On it. I'll send an update in a bit.",
            "That's really helpful, thank you!",
            "Perfect timing. Talk soon!",
            "Nice one 👌",
            "Makes sense. I'll take a look.",
            "Okay, keep me posted!",
        )
    }
}
