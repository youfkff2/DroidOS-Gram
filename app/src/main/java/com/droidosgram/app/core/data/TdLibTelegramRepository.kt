package com.droidosgram.app.core.data

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.droidosgram.app.BuildConfig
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
import com.droidosgram.app.core.model.ReplyPreview
import com.droidosgram.app.core.model.Story
import com.droidosgram.app.core.model.UserProfile
import com.droidosgram.app.core.model.toPreview
import com.droidosgram.app.ui.util.formatLastSeen
import dev.g000sha256.tdl.TdlClient
import dev.g000sha256.tdl.TdlResult
import dev.g000sha256.tdl.dto.AuthorizationState
import dev.g000sha256.tdl.dto.AuthorizationStateClosed
import dev.g000sha256.tdl.dto.AuthorizationStateClosing
import dev.g000sha256.tdl.dto.AuthorizationStateLoggingOut
import dev.g000sha256.tdl.dto.AuthorizationStateReady
import dev.g000sha256.tdl.dto.AuthorizationStateWaitCode
import dev.g000sha256.tdl.dto.AuthorizationStateWaitEmailAddress
import dev.g000sha256.tdl.dto.AuthorizationStateWaitEmailCode
import dev.g000sha256.tdl.dto.AuthorizationStateWaitOtherDeviceConfirmation
import dev.g000sha256.tdl.dto.AuthorizationStateWaitPassword
import dev.g000sha256.tdl.dto.AuthorizationStateWaitPhoneNumber
import dev.g000sha256.tdl.dto.AuthorizationStateWaitRegistration
import dev.g000sha256.tdl.dto.AuthorizationStateWaitTdlibParameters
import dev.g000sha256.tdl.dto.BasicGroup
import dev.g000sha256.tdl.dto.BlockList
import dev.g000sha256.tdl.dto.BlockListMain
import dev.g000sha256.tdl.dto.ChatActiveStories
import dev.g000sha256.tdl.dto.ChatActionTyping
import dev.g000sha256.tdl.dto.ChatList
import dev.g000sha256.tdl.dto.ChatListArchive
import dev.g000sha256.tdl.dto.ChatListFolder
import dev.g000sha256.tdl.dto.ChatListMain
import dev.g000sha256.tdl.dto.ChatNotificationSettings
import dev.g000sha256.tdl.dto.ChatPosition
import dev.g000sha256.tdl.dto.ChatType
import dev.g000sha256.tdl.dto.ChatTypeBasicGroup
import dev.g000sha256.tdl.dto.ChatTypePrivate
import dev.g000sha256.tdl.dto.ChatTypeSecret
import dev.g000sha256.tdl.dto.ChatTypeSupergroup
import dev.g000sha256.tdl.dto.ConnectionStateConnecting
import dev.g000sha256.tdl.dto.ConnectionStateConnectingToProxy
import dev.g000sha256.tdl.dto.ConnectionStateReady
import dev.g000sha256.tdl.dto.ConnectionStateUpdating
import dev.g000sha256.tdl.dto.ConnectionStateWaitingForNetwork
import dev.g000sha256.tdl.dto.FormattedText
import dev.g000sha256.tdl.dto.InputDocument
import dev.g000sha256.tdl.dto.InputFileLocal
import dev.g000sha256.tdl.dto.InputMessageContent
import dev.g000sha256.tdl.dto.InputMessageDocument
import dev.g000sha256.tdl.dto.InputMessagePhoto
import dev.g000sha256.tdl.dto.InputMessageReplyToMessage
import dev.g000sha256.tdl.dto.InputMessageText
import dev.g000sha256.tdl.dto.InputPhoto
import dev.g000sha256.tdl.dto.MessageAnimation
import dev.g000sha256.tdl.dto.MessageContent
import dev.g000sha256.tdl.dto.MessageDocument
import dev.g000sha256.tdl.dto.MessageOrigin
import dev.g000sha256.tdl.dto.MessageOriginChannel
import dev.g000sha256.tdl.dto.MessageOriginChat
import dev.g000sha256.tdl.dto.MessageOriginHiddenUser
import dev.g000sha256.tdl.dto.MessageOriginUser
import dev.g000sha256.tdl.dto.MessagePhoto
import dev.g000sha256.tdl.dto.MessageReplyToMessage
import dev.g000sha256.tdl.dto.MessageSender
import dev.g000sha256.tdl.dto.MessageSenderChat
import dev.g000sha256.tdl.dto.MessageSenderUser
import dev.g000sha256.tdl.dto.MessageSendingStateFailed
import dev.g000sha256.tdl.dto.MessageSendingStatePending
import dev.g000sha256.tdl.dto.MessageSourceChatHistory
import dev.g000sha256.tdl.dto.MessageSourceChatList
import dev.g000sha256.tdl.dto.MessageSticker
import dev.g000sha256.tdl.dto.MessageText
import dev.g000sha256.tdl.dto.MessageVideo
import dev.g000sha256.tdl.dto.MessageVoiceNote
import dev.g000sha256.tdl.dto.ReactionTypeEmoji
import dev.g000sha256.tdl.dto.StoryListMain
import dev.g000sha256.tdl.dto.Supergroup
import dev.g000sha256.tdl.dto.Update
import dev.g000sha256.tdl.dto.UpdateAuthorizationState
import dev.g000sha256.tdl.dto.UpdateChatAction
import dev.g000sha256.tdl.dto.UpdateChatActiveStories
import dev.g000sha256.tdl.dto.UpdateChatAddedToList
import dev.g000sha256.tdl.dto.UpdateChatBlockList
import dev.g000sha256.tdl.dto.UpdateChatFolders
import dev.g000sha256.tdl.dto.UpdateChatIsMarkedAsUnread
import dev.g000sha256.tdl.dto.UpdateChatLastMessage
import dev.g000sha256.tdl.dto.UpdateChatNotificationSettings
import dev.g000sha256.tdl.dto.UpdateChatPosition
import dev.g000sha256.tdl.dto.UpdateChatReadInbox
import dev.g000sha256.tdl.dto.UpdateChatReadOutbox
import dev.g000sha256.tdl.dto.UpdateChatRemovedFromList
import dev.g000sha256.tdl.dto.UpdateChatTitle
import dev.g000sha256.tdl.dto.UpdateConnectionState
import dev.g000sha256.tdl.dto.UpdateDeleteMessages
import dev.g000sha256.tdl.dto.UpdateFile
import dev.g000sha256.tdl.dto.UpdateMessageContent
import dev.g000sha256.tdl.dto.UpdateMessageEdited
import dev.g000sha256.tdl.dto.UpdateMessageSendFailed
import dev.g000sha256.tdl.dto.UpdateMessageSendSucceeded
import dev.g000sha256.tdl.dto.UpdateNewChat
import dev.g000sha256.tdl.dto.UpdateNewMessage
import dev.g000sha256.tdl.dto.UpdateSupergroup
import dev.g000sha256.tdl.dto.UpdateUser
import dev.g000sha256.tdl.dto.UpdateUserFullInfo
import dev.g000sha256.tdl.dto.UpdateUserStatus
import dev.g000sha256.tdl.dto.UserFullInfo
import dev.g000sha256.tdl.dto.UserStatus
import dev.g000sha256.tdl.dto.UserStatusEmpty
import dev.g000sha256.tdl.dto.UserStatusLastMonth
import dev.g000sha256.tdl.dto.UserStatusLastWeek
import dev.g000sha256.tdl.dto.UserStatusOffline
import dev.g000sha256.tdl.dto.UserStatusOnline
import dev.g000sha256.tdl.dto.UserStatusRecently
import dev.g000sha256.tdl.dto.Usernames
import dev.g000sha256.tdl.dto.Chat as TdChat
import dev.g000sha256.tdl.dto.File as TdFile
import dev.g000sha256.tdl.dto.Message as TdMessage
import dev.g000sha256.tdl.dto.User as TdUser
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Real Telegram backend built on TDLib (via the tdl-coroutines wrapper).
 *
 * All state is owned by a single-threaded dispatcher, so update handling and request
 * handling are serialized. Message flows and typing flows are concurrent maps because
 * they are read from the main thread through [messages] and [typing].
 */
class TdLibTelegramRepository(
    context: Context,
    private val apiId: Int,
    private val apiHash: String,
) : TelegramRepository {

    private val appContext = context.applicationContext
    private val client = TdlClient.create()
    private val dispatcher = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "tdlib-state").apply { isDaemon = true }
    }.asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)

    override val mode: RepositoryMode = RepositoryMode.Real

    private val _authState = MutableStateFlow<AuthState>(AuthState.Initializing)
    override val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _currentUser = MutableStateFlow<UserProfile?>(null)
    override val currentUser: StateFlow<UserProfile?> = _currentUser.asStateFlow()

    private val _chats = MutableStateFlow<List<Chat>>(emptyList())
    override val chats: StateFlow<List<Chat>> = _chats.asStateFlow()

    private val _contacts = MutableStateFlow<List<Contact>>(emptyList())
    override val contacts: StateFlow<List<Contact>> = _contacts.asStateFlow()

    private val _folders = MutableStateFlow(
        listOf(
            ChatFolder("all", "All"),
            ChatFolder("unread", "Unread"),
        ),
    )
    override val folders: StateFlow<List<ChatFolder>> = _folders.asStateFlow()

    private val _stories = MutableStateFlow<List<Story>>(emptyList())
    override val stories: StateFlow<List<Story>> = _stories.asStateFlow()

    private val _calls = MutableStateFlow<List<CallEntry>>(emptyList())
    override val calls: StateFlow<List<CallEntry>> = _calls.asStateFlow()

    private val activeStories = mutableMapOf<Long, ChatActiveStories>()

    private val _connection = MutableStateFlow(ConnectionState.Connecting)
    override val connection: StateFlow<ConnectionState> = _connection.asStateFlow()

    // Accessed from the main thread (accessor + computeIfAbsent) and from the state dispatcher.
    // Every mutation of the state flows themselves happens on the dispatcher.
    private val messageFlows = ConcurrentHashMap<String, MutableStateFlow<List<Message>>>()
    private val typingFlows = ConcurrentHashMap<String, MutableStateFlow<Boolean>>()

    // Everything below is confined to the single-threaded state dispatcher.
    private inner class ChatRecord(chat: TdChat) {
        val id: Long = chat.id
        var type: ChatType = chat.type
        var title: String = chat.title
        var accentColorId: Int = chat.accentColorId
        var lastMessage: TdMessage? = chat.lastMessage
        val positions: MutableList<ChatPosition> =
            chat.positions.filter { it.order != 0L && it.list !is ChatListArchive }.toMutableList()
        val chatLists: MutableSet<String> =
            chat.chatLists.mapNotNull { list -> if (list is ChatListArchive) null else listKey(list) }.toMutableSet()
        var unreadCount: Int = chat.unreadCount
        var lastReadInboxMessageId: Long = chat.lastReadInboxMessageId
        var lastReadOutboxMessageId: Long = chat.lastReadOutboxMessageId
        var notificationSettings: ChatNotificationSettings = chat.notificationSettings
        var blockList: BlockList? = chat.blockList
        var isMarkedAsUnread: Boolean = chat.isMarkedAsUnread
        var forceVisible: Boolean = false
        var locallyHidden: Boolean = false
    }

    private data class SenderInfo(val id: String, val name: String, val numericId: Long)

    private data class MappedContent(
        val kind: MessageKind,
        val text: String,
        val media: MediaInfo? = null,
    )

    private val chatRecords = mutableMapOf<Long, ChatRecord>()
    private val rawMessages = mutableMapOf<Long, MutableMap<Long, TdMessage>>()
    private val contentOverrides = mutableMapOf<String, MessageContent>()
    private val editedOverrides = mutableSetOf<String>()
    private val users = mutableMapOf<Long, TdUser>()
    private val userStatuses = mutableMapOf<Long, UserStatus>()
    private val userBios = mutableMapOf<Long, String?>()
    private val bioRequested = mutableSetOf<Long>()
    private val basicGroups = mutableMapOf<Long, BasicGroup>()
    private val supergroups = mutableMapOf<Long, Supergroup>()
    private val contactIds = mutableListOf<Long>()
    private val downloadedFiles = mutableMapOf<Int, String>()
    private val fileChatRefs = mutableMapOf<Int, MutableSet<Long>>()
    private val requestedDownloads = mutableSetOf<Int>()
    private val loadedHistories = mutableSetOf<Long>()
    private val typingResetJobs = mutableMapOf<Long, Job>()

    private val authMutex = Mutex()
    private var pendingPhone: String? = null
    private var parametersRequested = false
    private var bootstrapped = false
    private var loggingOut = false
    private var myUserId: Long = 0L
    private var meUser: TdUser? = null
    private var activeChatId: String? = null
    private var closed = false

    init {
        // Subscribe to the unified update stream before the very first request.
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            client.allUpdates.collect { update ->
                runCatching { handleUpdate(update) }
            }
        }

        val pendingClose = takePreviousClose()
        scope.launch {
            pendingClose?.join()
            if (apiId <= 0 || apiHash.isBlank()) {
                _authState.value = AuthState.Fatal(
                    "Telegram API credentials are missing. Build with TELEGRAM_API_ID and TELEGRAM_API_HASH set.",
                )
                return@launch
            }
            when (val result = client.getAuthorizationState()) {
                is TdlResult.Success -> handleAuthorizationState(result.result)
                is TdlResult.Failure -> _authState.value =
                    AuthState.Fatal("Couldn't start Telegram: ${friendlyError(result.code, result.message)}")
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Flows exposed to the UI
    // ---------------------------------------------------------------------------------------------

    override fun messages(chatId: String): StateFlow<List<Message>> {
        val flow = messageFlows.computeIfAbsent(chatId) { MutableStateFlow(emptyList()) }
        chatId.toLongOrNull()?.let { id -> scope.launch { loadHistory(id) } }
        return flow
    }

    override fun typing(chatId: String): StateFlow<Boolean> =
        typingFlows.computeIfAbsent(chatId) { MutableStateFlow(false) }

    override fun setActiveChat(chatId: String?) {
        scope.launch {
            val previous = activeChatId
            activeChatId = chatId
            if (previous != null && previous != chatId) {
                previous.toLongOrNull()?.let { id -> runCatching { client.closeChat(chatId = id) } }
            }
            val activeId = chatId?.toLongOrNull() ?: return@launch
            runCatching { client.openChat(chatId = activeId) }
            val record = chatRecords[activeId] ?: fetchRecord(activeId)
            if (record != null) {
                val type = record.type
                if (type is ChatTypePrivate && type.userId != myUserId) {
                    ensureUserBioOnce(type.userId)
                    publishChats()
                }
                markChatRead(activeId)
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Auth
    // ---------------------------------------------------------------------------------------------

    private suspend fun handleAuthorizationState(state: AuthorizationState) {
        authMutex.withLock {
            when (state) {
                is AuthorizationStateWaitTdlibParameters -> {
                    if (parametersRequested) return@withLock
                    parametersRequested = true
                    val baseDir = File(appContext.filesDir, "tdlib")
                    val result = client.setTdlibParameters(
                        useTestDc = false,
                        databaseDirectory = File(baseDir, "database").absolutePath,
                        filesDirectory = File(baseDir, "files").absolutePath,
                        databaseEncryptionKey = ByteArray(0),
                        useFileDatabase = true,
                        useChatInfoDatabase = true,
                        useMessageDatabase = true,
                        useSecretChats = false,
                        apiId = apiId,
                        apiHash = apiHash,
                        systemLanguageCode = "en",
                        deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim().ifBlank { "Android" },
                        systemVersion = "Android ${Build.VERSION.RELEASE}",
                        applicationVersion = BuildConfig.APP_VERSION_NAME,
                    )
                    if (result is TdlResult.Failure) {
                        _authState.value = AuthState.Fatal(
                            "Couldn't initialize Telegram: ${friendlyError(result.code, result.message)}",
                        )
                    }
                }

                is AuthorizationStateWaitPhoneNumber -> {
                    _authState.value = AuthState.WaitPhone()
                }

                is AuthorizationStateWaitCode -> {
                    val current = _authState.value
                    val phone = pendingPhone ?: state.codeInfo.phoneNumber
                    _authState.value = AuthState.WaitCode(
                        phone = phone,
                        error = (current as? AuthState.WaitCode)?.error,
                    )
                }

                is AuthorizationStateWaitPassword -> {
                    val current = _authState.value
                    _authState.value = AuthState.WaitPassword(
                        hint = state.passwordHint.takeIf { it.isNotBlank() },
                        error = (current as? AuthState.WaitPassword)?.error,
                    )
                }

                is AuthorizationStateReady -> {
                    _authState.value = AuthState.Ready
                    bootstrap()
                }

                is AuthorizationStateLoggingOut -> _authState.value = AuthState.LoggingOut

                is AuthorizationStateClosed, is AuthorizationStateClosing -> {
                    if (loggingOut) _authState.value = AuthState.LoggedOut
                }

                is AuthorizationStateWaitOtherDeviceConfirmation,
                is AuthorizationStateWaitEmailAddress,
                is AuthorizationStateWaitEmailCode,
                is AuthorizationStateWaitRegistration,
                -> {
                    _authState.value = AuthState.Fatal(
                        "This account needs an extra sign-in step that isn't supported yet. " +
                            "Finish signing in from another Telegram app first, then retry.",
                    )
                }

                else -> {
                    _authState.value = AuthState.Fatal("Unsupported sign-in state. Please retry.")
                }
            }
        }
    }

    override suspend fun submitPhoneNumber(phoneNumber: String) {
        val cleaned = normalizePhone(phoneNumber)
        if (cleaned.count { it.isDigit() } < 5) {
            withContext(dispatcher) {
                _authState.value = AuthState.WaitPhone("Enter your phone number with its country code.")
            }
            return
        }
        withContext(dispatcher) {
            pendingPhone = cleaned
            when (val result = client.setAuthenticationPhoneNumber(phoneNumber = cleaned, settings = null)) {
                is TdlResult.Success -> Unit
                is TdlResult.Failure -> {
                    _authState.value = AuthState.WaitPhone(friendlyError(result.code, result.message))
                }
            }
        }
    }

    override suspend fun submitCode(code: String) {
        val trimmed = code.filter { it.isDigit() }
        if (trimmed.isEmpty()) {
            withContext(dispatcher) {
                val current = _authState.value
                if (current is AuthState.WaitCode) {
                    _authState.value = current.copy(error = "Enter the code from the Telegram message.")
                }
            }
            return
        }
        withContext(dispatcher) {
            when (val result = client.checkAuthenticationCode(code = trimmed)) {
                is TdlResult.Success -> Unit
                is TdlResult.Failure -> {
                    val current = _authState.value
                    val phone = (current as? AuthState.WaitCode)?.phone ?: pendingPhone.orEmpty()
                    _authState.value = AuthState.WaitCode(
                        phone = phone,
                        error = friendlyError(result.code, result.message),
                    )
                }
            }
        }
    }

    override suspend fun submitPassword(password: String) {
        if (password.isEmpty()) {
            withContext(dispatcher) {
                val current = _authState.value
                if (current is AuthState.WaitPassword) {
                    _authState.value = current.copy(error = "Enter your two-step verification password.")
                }
            }
            return
        }
        withContext(dispatcher) {
            when (val result = client.checkAuthenticationPassword(password = password)) {
                is TdlResult.Success -> Unit
                is TdlResult.Failure -> {
                    val current = _authState.value
                    val hint = (current as? AuthState.WaitPassword)?.hint
                    _authState.value = AuthState.WaitPassword(
                        hint = hint,
                        error = friendlyError(result.code, result.message),
                    )
                }
            }
        }
    }

    override suspend fun logout(allDevices: Boolean) {
        withContext(dispatcher) {
            if (loggingOut) return@withContext
            loggingOut = true
            if (allDevices) {
                // Best effort: end other sessions before terminating this one.
                runCatching { client.terminateAllOtherSessions() }
            }
            when (val result = client.logOut()) {
                is TdlResult.Success -> {
                    _authState.value = AuthState.LoggingOut
                    scope.launch {
                        delay(8_000)
                        if (loggingOut) _authState.value = AuthState.LoggedOut
                    }
                }
                is TdlResult.Failure -> {
                    loggingOut = false
                    throw IllegalStateException(friendlyError(result.code, result.message))
                }
            }
        }
    }

    private suspend fun bootstrap() {
        if (bootstrapped) return
        bootstrapped = true

        val me = client.getMe().valueOrNull()
        if (me == null) {
            bootstrapped = false
            _authState.value = AuthState.Fatal("Couldn't load your Telegram profile. Check your connection and retry.")
            return
        }
        myUserId = me.id
        meUser = me
        users[me.id] = me
        ensureUserBioOnce(me.id)
        _currentUser.value = mapUserProfile(me)

        val main = ChatListMain()
        runCatching { client.loadChats(chatList = main, limit = 100) }
        val chatsResult = client.getChats(chatList = main, limit = 100)
        if (chatsResult is TdlResult.Success) {
            for (chatId in chatsResult.result.chatIds) {
                val tdChat = client.getChat(chatId = chatId).valueOrNull() ?: continue
                ensureRecord(tdChat)
            }
        }
        publishChats()
        loadContacts()
    }

    private suspend fun loadContacts() {
        val result = client.getContacts().valueOrNull() ?: return
        contactIds.clear()
        contactIds.addAll(result.userIds.toList())
        publishContacts()
    }

    // ---------------------------------------------------------------------------------------------
    // Update handling (always on the state dispatcher)
    // ---------------------------------------------------------------------------------------------

    private suspend fun handleUpdate(update: Update) {
        when (update) {
            is UpdateAuthorizationState -> handleAuthorizationState(update.authorizationState)

            is UpdateConnectionState -> _connection.value = mapConnection(update.state)

            is UpdateNewChat -> {
                if (chatRecords[update.chat.id] == null) {
                    ensureRecord(update.chat)
                    publishChats()
                }
            }

            is UpdateChatTitle -> {
                updateRecord(update.chatId) { it.title = update.title }
                publishChats()
            }

            is UpdateChatLastMessage -> {
                val record = updateRecord(update.chatId) { r ->
                    r.lastMessage = update.lastMessage
                    r.positions.clear()
                    for (position in update.positions) {
                        if (position.order != 0L && position.list !is ChatListArchive) r.positions.add(position)
                    }
                    if (r.positions.any { it.list is ChatListMain }) r.locallyHidden = false
                }
                if (record != null) publishChats()
            }

            is UpdateChatPosition -> {
                val record = updateRecord(update.chatId) { r -> applyPosition(r, update.position) }
                if (record != null) publishChats()
            }

            is UpdateChatAddedToList -> {
                val record = updateRecord(update.chatId) { r ->
                    if (update.chatList !is ChatListArchive) r.chatLists.add(listKey(update.chatList))
                }
                if (record != null) publishChats()
            }

            is UpdateChatRemovedFromList -> {
                val record = updateRecord(update.chatId) { r ->
                    r.chatLists.remove(listKey(update.chatList))
                }
                if (record != null) publishChats()
            }

            is UpdateChatReadInbox -> {
                val record = updateRecord(update.chatId) { r ->
                    r.unreadCount = update.unreadCount
                    r.lastReadInboxMessageId = update.lastReadInboxMessageId
                }
                if (record != null) publishChats()
            }

            is UpdateChatReadOutbox -> {
                val record = updateRecord(update.chatId) { r ->
                    r.lastReadOutboxMessageId = update.lastReadOutboxMessageId
                }
                if (record != null) {
                    rebuildMessages(update.chatId)
                    publishChats()
                }
            }

            is UpdateChatNotificationSettings -> {
                updateRecord(update.chatId) { it.notificationSettings = update.notificationSettings }
                publishChats()
            }

            is UpdateChatBlockList -> {
                updateRecord(update.chatId) { it.blockList = update.blockList }
                publishChats()
            }

            is UpdateChatIsMarkedAsUnread -> {
                updateRecord(update.chatId) { it.isMarkedAsUnread = update.isMarkedAsUnread }
                publishChats()
            }

            is UpdateChatFolders -> {
                val custom = update.chatFolders.mapNotNull { info ->
                    val title = info.name.text.text.trim()
                    if (title.isEmpty() || title.equals("all", ignoreCase = true) || title.equals("archive", ignoreCase = true)) {
                        null
                    } else {
                        ChatFolder(id = info.id.toString(), title = title)
                    }
                }.distinctBy { it.id }
                _folders.value = listOf(ChatFolder("all", "All"), ChatFolder("unread", "Unread")) + custom
            }

            is UpdateChatAction -> handleChatAction(update)

            is UpdateChatActiveStories -> {
                val stories = update.activeStories
                if (stories.stories.isEmpty()) {
                    activeStories.remove(stories.chatId)
                } else {
                    activeStories[stories.chatId] = stories
                }
                publishStories()
            }

            is UpdateNewMessage -> {
                val message = update.message
                if (chatRecords[message.chatId]?.type is ChatTypeSecret) return
                rawMessages.getOrPut(message.chatId) { linkedMapOf() }[message.id] = message
                rebuildMessages(message.chatId)
                if (message.chatId.toString() == activeChatId && !message.isOutgoing) {
                    runCatching {
                        client.viewMessages(
                            chatId = message.chatId,
                            messageIds = longArrayOf(message.id),
                            source = MessageSourceChatHistory(),
                            forceRead = true,
                        )
                    }
                }
            }

            is UpdateMessageSendSucceeded -> {
                val message = update.message
                val map = rawMessages.getOrPut(message.chatId) { linkedMapOf() }
                map.remove(update.oldMessageId)
                map[message.id] = message
                contentOverrides.remove(mkey(message.chatId, update.oldMessageId))
                contentOverrides.remove(mkey(message.chatId, message.id))
                editedOverrides.remove(mkey(message.chatId, update.oldMessageId))
                rebuildMessages(message.chatId)
                publishChats()
            }

            is UpdateMessageSendFailed -> {
                val message = update.message
                val map = rawMessages.getOrPut(message.chatId) { linkedMapOf() }
                map.remove(update.oldMessageId)
                map[message.id] = message
                rebuildMessages(message.chatId)
                publishChats()
            }

            is UpdateMessageContent -> {
                contentOverrides[mkey(update.chatId, update.messageId)] = update.newContent
                rebuildMessages(update.chatId)
                if (chatRecords[update.chatId]?.lastMessage?.id == update.messageId) publishChats()
            }

            is UpdateMessageEdited -> {
                editedOverrides.add(mkey(update.chatId, update.messageId))
                rebuildMessages(update.chatId)
                if (chatRecords[update.chatId]?.lastMessage?.id == update.messageId) publishChats()
            }

            is UpdateDeleteMessages -> {
                val map = rawMessages[update.chatId] ?: return
                var changed = false
                for (id in update.messageIds) {
                    if (map.remove(id) != null) changed = true
                    contentOverrides.remove(mkey(update.chatId, id))
                    editedOverrides.remove(mkey(update.chatId, id))
                }
                if (changed) {
                    rebuildMessages(update.chatId)
                    publishChats()
                }
            }

            is UpdateUser -> {
                val user = update.user
                users[user.id] = user
                if (user.id == myUserId) {
                    meUser = user
                    _currentUser.value = mapUserProfile(user)
                }
                publishChats()
                publishContacts()
            }

            is UpdateUserStatus -> {
                userStatuses[update.userId] = update.status
                publishChats()
                publishContacts()
            }

            is UpdateUserFullInfo -> {
                userBios[update.userId] = update.userFullInfo.bio?.text?.trim()?.takeIf { it.isNotEmpty() }
                if (update.userId == myUserId) {
                    meUser?.let { _currentUser.value = mapUserProfile(it) }
                }
                publishChats()
                publishContacts()
            }

            is UpdateSupergroup -> {
                supergroups[update.supergroup.id] = update.supergroup
                publishChats()
            }

            is UpdateFile -> {
                val file = update.file
                if (file.local.isDownloadingCompleted && file.local.path.isNotBlank()) {
                    if (downloadedFiles.put(file.id, file.local.path) != file.local.path) {
                        fileChatRefs[file.id]?.toList()?.forEach { chatId -> rebuildMessages(chatId) }
                    }
                }
            }

            else -> Unit
        }
    }

    private suspend fun handleChatAction(update: UpdateChatAction) {
        val sender = update.senderId
        val fromMe = sender is MessageSenderUser && sender.userId == myUserId
        if (fromMe) return
        val flow = typingFlows.computeIfAbsent(update.chatId.toString()) { MutableStateFlow(false) }
        if (update.action is ChatActionTyping) {
            flow.value = true
            typingResetJobs.remove(update.chatId)?.cancel()
            typingResetJobs[update.chatId] = scope.launch {
                delay(6_000)
                flow.value = false
            }
        } else {
            typingResetJobs.remove(update.chatId)?.cancel()
            flow.value = false
        }
    }

    private suspend fun updateRecord(chatId: Long, block: (ChatRecord) -> Unit): ChatRecord? {
        val record = chatRecords[chatId] ?: fetchRecord(chatId) ?: return null
        block(record)
        return record
    }

    private fun applyPosition(record: ChatRecord, position: ChatPosition) {
        if (position.list is ChatListArchive) return
        val key = listKey(position.list)
        record.positions.removeAll { listKey(it.list) == key }
        if (position.order != 0L) {
            record.positions.add(position)
            if (position.list is ChatListMain) record.locallyHidden = false
        }
    }

    private fun listKey(list: ChatList): String = when (list) {
        is ChatListMain -> "main"
        is ChatListArchive -> "archive"
        is ChatListFolder -> "folder:${list.chatFolderId}"
        else -> list::class.java.simpleName
    }

    // ---------------------------------------------------------------------------------------------
    // Loading and record caches
    // ---------------------------------------------------------------------------------------------

    private suspend fun loadHistory(chatId: Long) {
        if (!loadedHistories.add(chatId)) return
        val result = client.getChatHistory(
            chatId = chatId,
            fromMessageId = 0L,
            offset = 0,
            limit = 50,
            onlyLocal = false,
        )
        when (result) {
            is TdlResult.Success -> {
                val map = rawMessages.getOrPut(chatId) { linkedMapOf() }
                for (message in result.result.messages) {
                    if (message != null) map[message.id] = message
                }
                rebuildMessages(chatId)
            }

            is TdlResult.Failure -> {
                loadedHistories.remove(chatId)
                if (rawMessages[chatId].isNullOrEmpty()) {
                    messageFlows[chatId.toString()]?.value = emptyList()
                }
            }
        }
    }

    private suspend fun ensureRecord(tdChat: TdChat): ChatRecord {
        chatRecords[tdChat.id]?.let { return it }
        val record = ChatRecord(tdChat)
        chatRecords[tdChat.id] = record
        prefetchDeps(tdChat)
        return record
    }

    private suspend fun fetchRecord(chatId: Long): ChatRecord? {
        chatRecords[chatId]?.let { return it }
        val tdChat = client.getChat(chatId = chatId).valueOrNull() ?: return null
        return ensureRecord(tdChat)
    }

    private suspend fun prefetchDeps(tdChat: TdChat) {
        when (val type = tdChat.type) {
            is ChatTypePrivate -> resolveUser(type.userId)

            is ChatTypeBasicGroup -> fetchBasicGroup(type.basicGroupId)
            is ChatTypeSupergroup -> fetchSupergroup(type.supergroupId)
            else -> Unit
        }
    }

    private suspend fun resolveUser(userId: Long): TdUser? {
        users[userId]?.let { return it }
        val fetched = client.getUser(userId = userId).valueOrNull() ?: return null
        users[userId] = fetched
        if (fetched.id == myUserId) meUser = fetched
        return fetched
    }

    private suspend fun ensureUserBioOnce(userId: Long) {
        if (userBios.containsKey(userId) || !bioRequested.add(userId)) return
        val bio = client.getUserFullInfo(userId = userId).valueOrNull()?.bio?.text?.trim()?.takeIf { it.isNotEmpty() }
        userBios[userId] = bio
    }

    private suspend fun fetchBasicGroup(groupId: Long): BasicGroup? {
        basicGroups[groupId]?.let { return it }
        val fetched = client.getBasicGroup(basicGroupId = groupId).valueOrNull() ?: return null
        basicGroups[groupId] = fetched
        return fetched
    }

    private suspend fun fetchSupergroup(groupId: Long): Supergroup? {
        supergroups[groupId]?.let { return it }
        val fetched = client.getSupergroup(supergroupId = groupId).valueOrNull() ?: return null
        supergroups[groupId] = fetched
        return fetched
    }

    private suspend fun ensureChatTitle(chatId: Long): String {
        val record = chatRecords[chatId] ?: fetchRecord(chatId)
        return record?.title?.takeIf { it.isNotBlank() } ?: "Chat"
    }

    // ---------------------------------------------------------------------------------------------
    // Publishing chats / contacts
    // ---------------------------------------------------------------------------------------------

    private suspend fun publishChats() {
        if (myUserId == 0L) return
        val mapped = chatRecords.values
            .filter { it.type !is ChatTypeSecret }
            .filter { !it.locallyHidden && (it.forceVisible || it.positions.isNotEmpty()) }
            .map { mapChat(it) }
        _chats.value = mapped.sortedForDisplay()
        publishStories()
    }

    private suspend fun publishStories() {
        if (myUserId == 0L) return
        val main = activeStories.values.filter { it.list is StoryListMain && it.stories.isNotEmpty() }
        val list = main.sortedByDescending { it.order }.mapNotNull { active ->
            val record = chatRecords[active.chatId] ?: fetchRecord(active.chatId) ?: return@mapNotNull null
            val maxRead = active.maxReadStoryId
            Story(
                id = active.chatId.toString(),
                title = record.title.ifBlank { "Story" },
                colorIndex = colorIndex(active.chatId),
                hasUnread = active.stories.any { it.storyId > maxRead },
                isLive = active.stories.any { it.isLive },
            )
        }
        _stories.value = list
    }

    private suspend fun publishContacts() {
        val list = contactIds.mapNotNull { id -> resolveUser(id)?.let { mapContact(it) } }
        _contacts.value = list.sortedBy { it.fullName.lowercase() }
    }

    private suspend fun mapChat(record: ChatRecord): Chat {
        var kind = ChatKind.Group
        var title = record.title
        var username: String? = null
        var phone: String? = null
        var bio: String? = null
        var memberCount: Int? = null
        var isOnline = false
        var lastSeen: String? = null
        var isVerified = false
        var peerId = record.id

        when (val type = record.type) {
            is ChatTypePrivate -> {
                peerId = type.userId
                if (type.userId == myUserId) {
                    kind = ChatKind.Saved
                    title = "Saved Messages"
                } else {
                    kind = ChatKind.Private
                    val user = resolveUser(type.userId)
                    if (user != null) {
                        if (title.isBlank()) title = fullName(user)
                        username = primaryUsername(user)
                        phone = user.phoneNumber.takeIf { it.isNotBlank() }
                        bio = userBios[type.userId]
                        val status = statusOf(user)
                        isOnline = status.first
                        lastSeen = status.second
                        isVerified = user.verificationStatus != null
                    }
                }
            }

            is ChatTypeBasicGroup -> {
                val group = fetchBasicGroup(type.basicGroupId)
                memberCount = group?.memberCount
            }

            is ChatTypeSupergroup -> {
                val group = fetchSupergroup(type.supergroupId)
                username = group?.usernames?.let { primaryUsername(it) }
                memberCount = group?.memberCount
                isVerified = group?.verificationStatus != null
            }

            else -> Unit
        }

        val lastPreview = record.lastMessage?.let { last ->
            val current = rawMessages[record.id]?.get(last.id) ?: last
            mapMessage(record.id, current, record).toPreview()
        }

        val mainPosition = record.positions.firstOrNull { it.list is ChatListMain }
        val folderIds = buildSet {
            record.positions.forEach { position ->
                (position.list as? ChatListFolder)?.let { add(it.chatFolderId.toString()) }
            }
            record.chatLists.forEach { key ->
                if (key.startsWith("folder:")) add(key.removePrefix("folder:"))
            }
        }
        val notifications = record.notificationSettings
        val isMuted = !notifications.useDefaultMuteFor && notifications.muteFor > 0

        return Chat(
            id = record.id.toString(),
            title = title.ifBlank { "Chat" },
            kind = kind,
            colorIndex = colorIndex(record.id),
            username = username,
            phone = phone,
            bio = bio,
            memberCount = memberCount,
            isOnline = isOnline,
            lastSeenText = lastSeen,
            isPinned = mainPosition?.isPinned == true,
            isMuted = isMuted,
            isVerified = isVerified,
            isBlocked = record.blockList != null,
            unreadCount = record.unreadCount,
            folderIds = folderIds,
            peerId = peerId,
            lastMessage = lastPreview,
        )
    }

    private fun mapContact(user: TdUser): Contact {
        val status = statusOf(user)
        return Contact(
            id = user.id.toString(),
            chatId = user.id.toString(),
            firstName = user.firstName.ifBlank { "User" },
            lastName = user.lastName,
            username = primaryUsername(user),
            phone = user.phoneNumber.takeIf { it.isNotBlank() },
            bio = userBios[user.id],
            colorIndex = colorIndex(user.id),
            isOnline = status.first,
            lastSeenText = status.second,
        )
    }

    private fun mapUserProfile(user: TdUser): UserProfile = UserProfile(
        id = user.id.toString(),
        firstName = user.firstName,
        lastName = user.lastName,
        username = primaryUsername(user),
        phone = user.phoneNumber.takeIf { it.isNotBlank() },
        bio = userBios[user.id],
        colorIndex = colorIndex(user.id),
    )

    private fun statusOf(user: TdUser): Pair<Boolean, String?> {
        val status = userStatuses[user.id] ?: user.status
        return when (status) {
            is UserStatusOnline -> true to null
            is UserStatusOffline -> false to formatLastSeen(status.wasOnline * 1000L)
            is UserStatusRecently -> false to "last seen recently"
            is UserStatusLastWeek -> false to "last seen within a week"
            is UserStatusLastMonth -> false to "last seen within a month"
            is UserStatusEmpty -> false to "last seen a long time ago"
            else -> false to null
        }
    }

    private fun fullName(user: TdUser): String =
        listOf(user.firstName, user.lastName).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "User" }

    private fun primaryUsername(user: TdUser): String? = primaryUsername(user.usernames)

    private fun primaryUsername(usernames: Usernames?): String? =
        usernames?.activeUsernames?.firstOrNull { it.isNotBlank() }

    private fun colorIndex(key: Long): Int = ((key % AVATAR_PALETTE_SIZE + AVATAR_PALETTE_SIZE) % AVATAR_PALETTE_SIZE).toInt()

    // ---------------------------------------------------------------------------------------------
    // Message mapping
    // ---------------------------------------------------------------------------------------------

    private suspend fun rebuildMessages(chatId: Long) {
        val record = chatRecords[chatId]
        val raw = rawMessages[chatId]
        val list = if (raw == null) {
            emptyList()
        } else {
            raw.values
                .map { message -> mapMessage(chatId, message, record) }
                .sortedWith(compareBy({ it.timestamp }, { it.id.toLongOrNull() ?: 0L }))
        }
        messageFlows.computeIfAbsent(chatId.toString()) { MutableStateFlow(emptyList()) }.value = list
    }

    private suspend fun mapMessage(chatId: Long, message: TdMessage, record: ChatRecord? = chatRecords[chatId]): Message {
        val key = mkey(chatId, message.id)
        val content = contentOverrides[key] ?: message.content
        val service = serviceTextOf(content)
        val mappedContent = if (service != null) MappedContent(MessageKind.Text, service) else mapContent(chatId, content)
        val sender = senderInfo(message.senderId)
        val reply = (message.replyTo as? MessageReplyToMessage)?.let { mapReply(it) }
        val forwardedFrom = message.forwardInfo?.let { forwardLabel(it.origin) }
        val delivery = when {
            message.sendingState is MessageSendingStatePending -> DeliveryState.Sending
            message.sendingState is MessageSendingStateFailed -> DeliveryState.Failed
            !message.isOutgoing -> DeliveryState.Read
            record != null && record.lastReadOutboxMessageId >= message.id -> DeliveryState.Read
            else -> DeliveryState.Sent
        }
        return Message(
            id = message.id.toString(),
            chatId = chatId.toString(),
            senderId = sender.id,
            senderName = sender.name,
            senderColorIndex = colorIndex(sender.numericId),
            text = mappedContent.text,
            timestamp = message.date * 1000L,
            isOutgoing = message.isOutgoing,
            delivery = delivery,
            kind = mappedContent.kind,
            media = mappedContent.media,
            replyToId = reply?.first,
            replyToPreview = reply?.second,
            forwardedFrom = forwardedFrom,
            isEdited = message.editDate != 0 || key in editedOverrides,
            reactions = mapReactions(message),
            isService = service != null,
        )
    }

    private fun mapReactions(message: TdMessage): List<MessageReaction> {
        val reactions = message.interactionInfo?.reactions?.reactions ?: return emptyList()
        return reactions.mapNotNull { reaction ->
            val emoji = (reaction.type as? ReactionTypeEmoji)?.emoji ?: return@mapNotNull null
            if (reaction.totalCount <= 0) null else MessageReaction(
                emoji = emoji,
                count = reaction.totalCount,
                isChosen = reaction.isChosen,
            )
        }.take(4)
    }

    private fun serviceTextOf(content: MessageContent): String? = when (content::class.java.simpleName) {
        "MessagePinMessage" -> "Message pinned"
        "MessageChatJoinByLink" -> "Joined by link"
        "MessageChatJoinByRequest" -> "Joined by request"
        "MessageChatAddMembers" -> "Members added"
        "MessageChatDeleteMember" -> "Member removed"
        "MessageChatChangeTitle" -> "Group name changed"
        "MessageChatChangePhoto", "MessageChatDeletePhoto" -> "Group photo changed"
        "MessageChatSetTheme" -> "Theme changed"
        "MessageChatSetBackground" -> "Background changed"
        else -> null
    }

    private suspend fun senderInfo(sender: MessageSender): SenderInfo = when (sender) {
        is MessageSenderUser -> SenderInfo(
            id = sender.userId.toString(),
            name = userDisplayName(sender.userId),
            numericId = sender.userId,
        )

        is MessageSenderChat -> SenderInfo(
            id = "chat_${sender.chatId}",
            name = ensureChatTitle(sender.chatId),
            numericId = sender.chatId,
        )

        else -> SenderInfo("unknown", "Unknown", 0L)
    }

    private suspend fun userDisplayName(userId: Long): String {
        if (userId == myUserId) {
            val me = users[userId] ?: meUser
            if (me != null) return fullName(me)
        }
        val user = resolveUser(userId) ?: return if (userId == myUserId) "You" else "User $userId"
        return fullName(user)
    }

    private suspend fun mapReply(reply: MessageReplyToMessage): Pair<String, ReplyPreview> {
        val originName = when (val origin = reply.origin) {
            is MessageOriginUser -> if (origin.senderUserId == myUserId) "You" else userDisplayName(origin.senderUserId)
            is MessageOriginChat -> ensureChatTitle(origin.senderChatId)
            is MessageOriginChannel -> ensureChatTitle(origin.chatId)
            is MessageOriginHiddenUser -> origin.senderName
            else -> null
        }
        val summary = reply.content?.let { contentSummary(it) }
        val text = reply.quote?.text?.text?.takeIf { it.isNotBlank() } ?: summary?.first ?: "Message"
        val kind = summary?.second ?: MessageKind.Text
        return reply.messageId.toString() to ReplyPreview(
            senderName = originName ?: "Reply",
            text = text,
            kind = kind,
        )
    }

    private suspend fun forwardLabel(origin: MessageOrigin): String = when (origin) {
        is MessageOriginUser -> if (origin.senderUserId == myUserId) "You" else userDisplayName(origin.senderUserId)
        is MessageOriginChat -> ensureChatTitle(origin.senderChatId)
        is MessageOriginChannel -> ensureChatTitle(origin.chatId)
        is MessageOriginHiddenUser -> origin.senderName
        else -> "Forwarded"
    }

    private fun contentSummary(content: MessageContent): Pair<String, MessageKind> = when (content) {
        is MessageText -> content.text.text to MessageKind.Text
        is MessagePhoto -> content.caption.text.ifBlank { "Photo" } to MessageKind.Photo
        is MessageDocument -> content.caption.text.ifBlank { content.document.fileName.ifBlank { "Document" } } to MessageKind.Document
        is MessageVoiceNote -> content.caption.text.ifBlank { "Voice message" } to MessageKind.Voice
        is MessageVideo -> content.caption.text.ifBlank { content.video.fileName.ifBlank { "Video" } } to MessageKind.Video
        is MessageAnimation -> (content.animation.fileName.ifBlank { "Animation" }) to MessageKind.Document
        is MessageSticker -> (content.sticker.emoji.ifBlank { "[Sticker]" }) to MessageKind.Text
        else -> "[Message]" to MessageKind.Text
    }

    private fun mapContent(chatId: Long, content: MessageContent): MappedContent = when (content) {
        is MessageText -> MappedContent(MessageKind.Text, content.text.text)

        is MessagePhoto -> {
            val best = content.photo.sizes.maxByOrNull { it.width.toLong() * it.height.toLong() }
            val media = mediaInfo(
                chatId = chatId,
                file = best?.photo,
                kind = MediaKind.Photo,
                fileName = "Photo",
                width = best?.width,
                height = best?.height,
            )
            MappedContent(MessageKind.Photo, content.caption.text, media)
        }

        is MessageDocument -> {
            val media = mediaInfo(
                chatId = chatId,
                file = content.document.document,
                kind = MediaKind.Document,
                fileName = content.document.fileName.ifBlank { "Document" },
            )
            MappedContent(MessageKind.Document, content.caption.text, media)
        }

        is MessageVoiceNote -> {
            val media = mediaInfo(
                chatId = chatId,
                file = content.voiceNote.voice,
                kind = MediaKind.Voice,
                fileName = "Voice message",
                durationSeconds = content.voiceNote.duration,
            )
            MappedContent(MessageKind.Voice, content.caption.text, media)
        }

        is MessageVideo -> {
            val media = mediaInfo(
                chatId = chatId,
                file = content.video.video,
                kind = MediaKind.Video,
                fileName = content.video.fileName.ifBlank { "Video" },
                width = content.video.width,
                height = content.video.height,
                durationSeconds = content.video.duration,
            )
            MappedContent(MessageKind.Video, content.caption.text.ifBlank { content.video.fileName.ifBlank { "Video" } }, media)
        }

        is MessageAnimation -> {
            val media = mediaInfo(
                chatId = chatId,
                file = content.animation.animation,
                kind = MediaKind.Document,
                fileName = content.animation.fileName.ifBlank { "Animation" },
                width = content.animation.width,
                height = content.animation.height,
            )
            MappedContent(MessageKind.Document, "", media)
        }

        is MessageSticker -> MappedContent(MessageKind.Text, content.sticker.emoji.ifBlank { "[Sticker]" })

        else -> MappedContent(MessageKind.Text, unsupportedLabel(content))
    }

    private fun unsupportedLabel(content: MessageContent): String = when (content::class.java.simpleName) {
        "MessageVideoNote" -> "[Video message]"
        "MessageAudio" -> "[Audio]"
        "MessageLocation", "MessageVenue" -> "[Location]"
        "MessageContact" -> "[Contact]"
        "MessagePoll" -> "[Poll]"
        "MessageDice" -> "[Dice]"
        "MessageGame" -> "[Game]"
        "MessageInvoice" -> "[Invoice]"
        else -> "[Unsupported message]"
    }

    private fun mediaInfo(
        chatId: Long,
        file: TdFile?,
        kind: MediaKind,
        fileName: String?,
        width: Int? = null,
        height: Int? = null,
        durationSeconds: Int? = null,
    ): MediaInfo {
        if (file == null) {
            return MediaInfo(kind = kind, fileName = fileName, width = width, height = height, durationSeconds = durationSeconds, isDownloaded = false)
        }
        fileChatRefs.getOrPut(file.id) { mutableSetOf() }.add(chatId)
        val localPath = downloadedFiles[file.id]
            ?: file.local.path.takeIf { file.local.isDownloadingCompleted && it.isNotBlank() }
        if (localPath == null) ensureDownload(file)
        val uri = localPath?.let { path -> Uri.fromFile(File(path)).toString() }
        return MediaInfo(
            kind = kind,
            uri = uri,
            fileName = fileName,
            sizeBytes = file.size.takeIf { it > 0 },
            width = width,
            height = height,
            durationSeconds = durationSeconds,
            isDownloaded = uri != null,
            remoteFileId = file.remote.id,
        )
    }

    private fun ensureDownload(file: TdFile) {
        if (file.local.isDownloadingCompleted || file.local.isDownloadingActive) return
        if (!requestedDownloads.add(file.id)) return
        scope.launch {
            runCatching {
                client.downloadFile(
                    fileId = file.id,
                    priority = 1,
                    offset = 0L,
                    limit = 0L,
                    synchronous = false,
                )
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Messaging actions
    // ---------------------------------------------------------------------------------------------

    private suspend fun sendContent(chatId: Long, content: InputMessageContent): Boolean {
        val result = client.sendMessage(
            chatId = chatId,
            topicId = null,
            replyTo = null,
            options = null,
            replyMarkup = null,
            inputMessageContent = content,
        )
        return when (result) {
            is TdlResult.Success -> {
                val message = result.result
                rawMessages.getOrPut(chatId) { linkedMapOf() }[message.id] = message
                rebuildMessages(chatId)
                true
            }

            is TdlResult.Failure -> false
        }
    }

    override suspend fun sendText(chatId: String, text: String, replyToId: String?): Boolean =
        withContext(dispatcher) {
            val cid = chatId.toLongOrNull() ?: return@withContext false
            val trimmed = text.trim()
            if (trimmed.isEmpty()) return@withContext false
            val replyTo = replyToId?.toLongOrNull()?.let { id ->
                InputMessageReplyToMessage(
                    messageId = id,
                    quote = null,
                    checklistTaskId = 0,
                    pollOptionId = "",
                )
            }
            val content = InputMessageText(
                text = FormattedText(text = trimmed, entities = emptyArray()),
                linkPreviewOptions = null,
                clearDraft = true,
            )
            val result = client.sendMessage(
                chatId = cid,
                topicId = null,
                replyTo = replyTo,
                options = null,
                replyMarkup = null,
                inputMessageContent = content,
            )
            when (result) {
                is TdlResult.Success -> {
                    val message = result.result
                    rawMessages.getOrPut(cid) { linkedMapOf() }[message.id] = message
                    rebuildMessages(cid)
                    true
                }

                is TdlResult.Failure -> false
            }
        }

    override suspend fun editMessage(chatId: String, messageId: String, text: String): Boolean =
        withContext(dispatcher) {
            val cid = chatId.toLongOrNull() ?: return@withContext false
            val mid = messageId.toLongOrNull() ?: return@withContext false
            val trimmed = text.trim()
            if (trimmed.isEmpty()) return@withContext false
            val content = InputMessageText(
                text = FormattedText(text = trimmed, entities = emptyArray()),
                linkPreviewOptions = null,
                clearDraft = false,
            )
            when (val result = client.editMessageText(chatId = cid, messageId = mid, replyMarkup = null, inputMessageContent = content)) {
                is TdlResult.Success -> {
                    val edited = result.result
                    rawMessages.getOrPut(cid) { linkedMapOf() }[edited.id] = edited
                    contentOverrides.remove(mkey(cid, edited.id))
                    editedOverrides.remove(mkey(cid, edited.id))
                    rebuildMessages(cid)
                    publishChats()
                    true
                }

                is TdlResult.Failure -> false
            }
        }

    override suspend fun deleteMessage(chatId: String, messageId: String, forEveryone: Boolean): Boolean =
        withContext(dispatcher) {
            val cid = chatId.toLongOrNull() ?: return@withContext false
            val mid = messageId.toLongOrNull() ?: return@withContext false
            when (client.deleteMessages(chatId = cid, messageIds = longArrayOf(mid), revoke = forEveryone)) {
                is TdlResult.Success -> {
                    rawMessages[cid]?.remove(mid)
                    contentOverrides.remove(mkey(cid, mid))
                    editedOverrides.remove(mkey(cid, mid))
                    rebuildMessages(cid)
                    publishChats()
                    true
                }

                is TdlResult.Failure -> false
            }
        }

    override suspend fun forwardMessage(fromChatId: String, messageId: String, toChatId: String): Boolean =
        forwardMessages(fromChatId, listOf(messageId), toChatId)

    override suspend fun forwardMessages(fromChatId: String, messageIds: List<String>, toChatId: String): Boolean =
        withContext(dispatcher) {
            val from = fromChatId.toLongOrNull() ?: return@withContext false
            val to = toChatId.toLongOrNull() ?: return@withContext false
            val ids = messageIds.mapNotNull { it.toLongOrNull() }.toLongArray()
            if (ids.isEmpty()) return@withContext false
            val result = client.forwardMessages(
                chatId = to,
                topicId = null,
                fromChatId = from,
                messageIds = ids,
                options = null,
                sendCopy = false,
                removeCaption = false,
            )
            when (result) {
                is TdlResult.Success -> {
                    val map = rawMessages.getOrPut(to) { linkedMapOf() }
                    for (message in result.result.messages) {
                        if (message != null) map[message.id] = message
                    }
                    rebuildMessages(to)
                    true
                }

                is TdlResult.Failure -> false
            }
        }

    override suspend fun sendPhoto(chatId: String, uri: String, caption: String?): Boolean =
        withContext(dispatcher) {
            val cid = chatId.toLongOrNull() ?: return@withContext false
            val path = withContext(Dispatchers.IO) { resolveLocalFile(uri, "photo") } ?: return@withContext false
            val (width, height) = withContext(Dispatchers.IO) { readImageSize(path) }
            val inputPhoto = InputPhoto(
                photo = InputFileLocal(path = path),
                thumbnail = null,
                video = null,
                addedStickerFileIds = intArrayOf(),
                width = width,
                height = height,
            )
            val captionText = caption?.trim()?.takeIf { it.isNotEmpty() }
            val content = InputMessagePhoto(
                photo = inputPhoto,
                caption = captionText?.let { FormattedText(text = it, entities = emptyArray()) },
                showCaptionAboveMedia = false,
                selfDestructType = null,
                hasSpoiler = false,
            )
            sendContent(cid, content)
        }

    override suspend fun sendDocument(chatId: String, uri: String, fileName: String?, sizeBytes: Long?): Boolean =
        withContext(dispatcher) {
            val cid = chatId.toLongOrNull() ?: return@withContext false
            val path = withContext(Dispatchers.IO) { resolveLocalFile(uri, "document") } ?: return@withContext false
            val content = InputMessageDocument(
                document = InputDocument(
                    document = InputFileLocal(path = path),
                    thumbnail = null,
                    disableContentTypeDetection = false,
                ),
                caption = null,
            )
            sendContent(cid, content)
        }

    // ---------------------------------------------------------------------------------------------
    // Chat actions
    // ---------------------------------------------------------------------------------------------

    override suspend fun setPinned(chatId: String, pinned: Boolean): Boolean = withContext(dispatcher) {
        val cid = chatId.toLongOrNull() ?: return@withContext false
        when (client.toggleChatIsPinned(chatList = ChatListMain(), chatId = cid, isPinned = pinned)) {
            is TdlResult.Success -> {
                chatRecords[cid]?.let { record ->
                    val existing = record.positions.firstOrNull { it.list is ChatListMain }
                    if (existing != null) {
                        record.positions.removeAll { it.list is ChatListMain }
                        if (existing.order != 0L) {
                            record.positions.add(
                                ChatPosition(
                                    list = existing.list,
                                    order = existing.order,
                                    isPinned = pinned,
                                    source = existing.source,
                                ),
                            )
                        }
                    }
                }
                publishChats()
                true
            }

            is TdlResult.Failure -> false
        }
    }

    override suspend fun setMuted(chatId: String, muted: Boolean): Boolean = withContext(dispatcher) {
        val cid = chatId.toLongOrNull() ?: return@withContext false
        val record = chatRecords[cid] ?: fetchRecord(cid) ?: return@withContext false
        val updated = record.notificationSettings.withMuted(muted)
        when (client.setChatNotificationSettings(chatId = cid, notificationSettings = updated)) {
            is TdlResult.Success -> {
                record.notificationSettings = updated
                publishChats()
                true
            }

            is TdlResult.Failure -> false
        }
    }

    override suspend fun deleteChat(chatId: String): Boolean = withContext(dispatcher) {
        val cid = chatId.toLongOrNull() ?: return@withContext false
        when (client.deleteChatHistory(chatId = cid, removeFromChatList = true, revoke = false)) {
            is TdlResult.Success -> {
                chatRecords[cid]?.let { record ->
                    record.locallyHidden = true
                    record.forceVisible = false
                    record.unreadCount = 0
                }
                rawMessages.remove(cid)
                loadedHistories.remove(cid)
                contentOverrides.keys.removeAll { it.startsWith("$cid:") }
                editedOverrides.removeAll { it.startsWith("$cid:") }
                messageFlows[chatId]?.value = emptyList()
                publishChats()
                true
            }

            is TdlResult.Failure -> false
        }
    }

    override suspend fun markAsRead(chatId: String) {
        withContext(dispatcher) {
            chatId.toLongOrNull()?.let { markChatRead(it) }
        }
    }

    private suspend fun markChatRead(chatId: Long) {
        val record = chatRecords[chatId] ?: return
        if (record.unreadCount == 0) return
        val lastId = record.lastMessage?.id ?: rawMessages[chatId]?.values?.maxOfOrNull { it.id } ?: return
        val result = client.viewMessages(
            chatId = chatId,
            messageIds = longArrayOf(lastId),
            source = MessageSourceChatList(),
            forceRead = true,
        )
        if (result is TdlResult.Success && record.unreadCount != 0) {
            record.unreadCount = 0
            publishChats()
        }
    }

    override suspend fun blockUser(chatId: String, blocked: Boolean): Boolean = withContext(dispatcher) {
        val cid = chatId.toLongOrNull() ?: return@withContext false
        val record = chatRecords[cid] ?: fetchRecord(cid) ?: return@withContext false
        val type = record.type as? ChatTypePrivate ?: return@withContext false
        if (type.userId == myUserId) return@withContext false
        val blockList: BlockList? = if (blocked) BlockListMain() else null
        when (client.setMessageSenderBlockList(senderId = MessageSenderUser(userId = type.userId), blockList = blockList)) {
            is TdlResult.Success -> {
                record.blockList = blockList
                publishChats()
                true
            }

            is TdlResult.Failure -> false
        }
    }

    override suspend fun updateProfile(firstName: String, lastName: String, bio: String): Boolean =
        withContext(dispatcher) {
            val first = firstName.trim()
            if (first.isEmpty()) return@withContext false
            val last = lastName.trim()
            when (client.setName(firstName = first, lastName = last)) {
                is TdlResult.Success -> Unit
                is TdlResult.Failure -> return@withContext false
            }
            val cleanBio = bio.trim()
            when (client.setBio(bio = cleanBio)) {
                is TdlResult.Success -> Unit
                is TdlResult.Failure -> return@withContext false
            }
            val refreshed = client.getMe().valueOrNull()
            if (refreshed != null) {
                users[refreshed.id] = refreshed
                meUser = refreshed
                userBios[refreshed.id] = cleanBio.takeIf { it.isNotEmpty() }
                _currentUser.value = mapUserProfile(refreshed)
            }
            rawMessages.keys.toList().forEach { chatId -> rebuildMessages(chatId) }
            publishChats()
            publishContacts()
            true
        }

    override suspend fun createPrivateChat(contactChatId: String): String? = withContext(dispatcher) {
        val userId = contactChatId.toLongOrNull() ?: return@withContext null
        when (val result = client.createPrivateChat(userId = userId, force = false)) {
            is TdlResult.Success -> {
                val chat = result.result
                val record = chatRecords[chat.id] ?: ensureRecord(chat)
                record.forceVisible = true
                record.locallyHidden = false
                publishChats()
                chat.id.toString()
            }

            is TdlResult.Failure -> null
        }
    }

    override suspend fun searchChats(query: String): List<Chat> = withContext(dispatcher) {
        val q = query.trim()
        if (q.isEmpty()) return@withContext emptyList()
        when (val result = client.searchChats(query = q, typeFilter = null, limit = 20)) {
            is TdlResult.Success -> result.result.chatIds.toList().mapNotNull { id ->
                val record = chatRecords[id] ?: fetchRecord(id) ?: return@mapNotNull null
                if (record.type is ChatTypeSecret) null else mapChat(record)
            }

            is TdlResult.Failure -> localSearchChats(q)
        }
    }

    private fun localSearchChats(q: String): List<Chat> = _chats.value.filter { chat ->
        chat.title.contains(q, ignoreCase = true) || chat.username?.contains(q, ignoreCase = true) == true
    }

    override suspend fun searchMessages(query: String): List<MessageSearchResult> = withContext(dispatcher) {
        val q = query.trim()
        if (q.isEmpty()) return@withContext emptyList()
        val result = client.searchMessages(
            chatList = null,
            query = q,
            offset = "",
            limit = 30,
            filter = null,
            chatTypeFilter = null,
            minDate = 0,
            maxDate = 0,
        )
        when (result) {
            is TdlResult.Success -> result.result.messages.mapNotNull { message ->
                val record = chatRecords[message.chatId] ?: fetchRecord(message.chatId) ?: return@mapNotNull null
                if (record.type is ChatTypeSecret) return@mapNotNull null
                val chat = mapChat(record)
                val existing = messageFlows[message.chatId.toString()]?.value?.firstOrNull { it.id == message.id.toString() }
                MessageSearchResult(
                    chat = chat,
                    message = existing ?: mapMessage(message.chatId, message, record),
                )
            }

            is TdlResult.Failure -> localSearchMessages(q)
        }
    }

    private suspend fun localSearchMessages(q: String): List<MessageSearchResult> {
        val results = mutableListOf<MessageSearchResult>()
        for ((chatId, messages) in rawMessages) {
            val record = chatRecords[chatId] ?: continue
            if (record.type is ChatTypeSecret) continue
            var chat: Chat? = null
            for (raw in messages.values) {
                val mapped = mapMessage(chatId, raw, record)
                val haystack = buildString {
                    append(mapped.text)
                    append(' ')
                    append(mapped.media?.fileName.orEmpty())
                }
                if (haystack.contains(q, ignoreCase = true)) {
                    val resolvedChat = chat ?: mapChat(record).also { chat = it }
                    results.add(MessageSearchResult(chat = resolvedChat, message = mapped))
                }
            }
        }
        return results.sortedByDescending { it.message.timestamp }.take(60)
    }

    override suspend fun resetDemoData(): Boolean = false

    // ---------------------------------------------------------------------------------------------
    // Local file helpers
    // ---------------------------------------------------------------------------------------------

    private suspend fun resolveLocalFile(uriString: String, prefix: String): String? = runCatching {
        val uri = Uri.parse(uriString)
        when (uri.scheme?.lowercase()) {
            "file" -> uri.path

            "content", "android.resource" -> {
                val dir = File(appContext.cacheDir, "outgoing").apply { mkdirs() }
                val rawName = queryDisplayName(uri) ?: "upload"
                val safeName = rawName.replace(Regex("[^A-Za-z0-9._-]"), "_").take(80).ifBlank { "upload" }
                val target = File(dir, "${prefix}_${System.currentTimeMillis()}_$safeName")
                val input = appContext.contentResolver.openInputStream(uri) ?: return null
                input.use { source ->
                    target.outputStream().use { sink -> source.copyTo(sink) }
                }
                target.absolutePath
            }

            null -> uriString.takeIf { it.startsWith("/") }
            else -> null
        }
    }.getOrNull()

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index) else null
            } else {
                null
            }
        }
    }.getOrNull()

    private fun readImageSize(path: String): Pair<Int, Int> {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching { BitmapFactory.decodeFile(path, options) }
        val width = options.outWidth.takeIf { it > 0 } ?: 1280
        val height = options.outHeight.takeIf { it > 0 } ?: 960
        return width to height
    }

    // ---------------------------------------------------------------------------------------------
    // Lifecycle
    // ---------------------------------------------------------------------------------------------

    override fun close() {
        if (closed) return
        closed = true
        scope.cancel()
        typingResetJobs.clear()
        val job = lifecycleScope.launch {
            runCatching { withTimeoutOrNullCompat { client.close() } }
        }
        rememberClose(job)
        runCatching { dispatcher.close() }
    }

    // ---------------------------------------------------------------------------------------------
    // Small helpers
    // ---------------------------------------------------------------------------------------------

    private fun mapConnection(state: dev.g000sha256.tdl.dto.ConnectionState): ConnectionState = when (state) {
        is ConnectionStateReady -> ConnectionState.Connected
        is ConnectionStateWaitingForNetwork -> ConnectionState.WaitingForNetwork
        is ConnectionStateConnecting, is ConnectionStateConnectingToProxy, is ConnectionStateUpdating -> ConnectionState.Connecting
        else -> ConnectionState.Connecting
    }

    private fun normalizePhone(input: String): String {
        val trimmed = input.trim()
        val digits = trimmed.filter { it.isDigit() }
        return if (trimmed.startsWith("+")) "+$digits" else digits
    }

    private fun friendlyError(code: Int, message: String): String {
        val raw = message.trim()
        return when {
            raw.startsWith("PHONE_NUMBER_INVALID") -> "That phone number doesn't look valid. Include your country code."
            raw.startsWith("PHONE_CODE_INVALID") -> "That code is incorrect. Check it and try again."
            raw.startsWith("PHONE_CODE_EXPIRED") -> "That code has expired. Go back and request a new one."
            raw.startsWith("PHONE_CODE_EMPTY") -> "Enter the code from the Telegram message."
            raw.startsWith("PASSWORD_HASH_INVALID") -> "Incorrect password. Try again."
            raw.startsWith("FLOOD_WAIT_") -> {
                val seconds = raw.substringAfter("FLOOD_WAIT_").substringBefore(' ').toIntOrNull()
                if (seconds != null) "Too many attempts. Try again in $seconds seconds." else "Too many attempts. Try again later."
            }
            raw.startsWith("API_ID_INVALID") -> "The Telegram API ID or API hash is invalid. Check your credentials."
            raw.startsWith("API_ID_PUBLISHED_FLOOD") ->
                "This API ID can't be used to sign in. Create your own API credentials at my.telegram.org."
            raw.startsWith("PHONE_NUMBER_FLOOD") -> "Too many attempts for this number. Try again later."
            raw.isNotBlank() -> raw.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
            else -> "Telegram request failed ($code). Please try again."
        }
    }

    private fun mkey(chatId: Long, messageId: Long): String = "$chatId:$messageId"

    private fun ChatNotificationSettings.withMuted(muted: Boolean): ChatNotificationSettings = ChatNotificationSettings(
        useDefaultMuteFor = false,
        muteFor = if (muted) Int.MAX_VALUE else 0,
        useDefaultSound = useDefaultSound,
        soundId = soundId,
        useDefaultShowPreview = useDefaultShowPreview,
        showPreview = showPreview,
        useDefaultMuteStories = useDefaultMuteStories,
        muteStories = muteStories,
        useDefaultStorySound = useDefaultStorySound,
        storySoundId = storySoundId,
        useDefaultShowStoryPoster = useDefaultShowStoryPoster,
        showStoryPoster = showStoryPoster,
        useDefaultDisablePinnedMessageNotifications = useDefaultDisablePinnedMessageNotifications,
        disablePinnedMessageNotifications = disablePinnedMessageNotifications,
        useDefaultDisableMentionNotifications = useDefaultDisableMentionNotifications,
        disableMentionNotifications = disableMentionNotifications,
    )

    private fun <T> TdlResult<T>.valueOrNull(): T? = when (this) {
        is TdlResult.Success -> result
        is TdlResult.Failure -> null
    }

    private suspend fun withTimeoutOrNullCompat(block: suspend () -> Unit) {
        kotlinx.coroutines.withTimeoutOrNull(6_000) { block() }
    }

    companion object {
        private const val AVATAR_PALETTE_SIZE = 10
        private val lifecycleScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val closeLock = Any()
        private var previousCloseJob: Job? = null

        private fun rememberClose(job: Job) {
            synchronized(closeLock) { previousCloseJob = job }
        }

        private fun takePreviousClose(): Job? = synchronized(closeLock) {
            val job = previousCloseJob
            previousCloseJob = null
            job
        }
    }
}
