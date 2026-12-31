package com.droidosgram.app.core

import android.content.Context
import android.os.Build
import android.util.Log
import com.droidosgram.app.BuildConfig
import dev.g000sha256.tdl.TdlClient
import dev.g000sha256.tdl.TdlResult
import dev.g000sha256.tdl.dto.*
import dev.g000sha256.tdl.dto.Chat as TdChat
import dev.g000sha256.tdl.dto.File as TdFile
import dev.g000sha256.tdl.dto.Message as TdMessage
import dev.g000sha256.tdl.dto.User as TdUser
import java.io.File
import java.util.TreeMap
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * DroidOSGram's Telegram backend, built directly on TDLib's coroutine bindings.
 *
 * Design follows https://core.telegram.org/tdlib/getting-started:
 *  - every update and request is handled in order on one dedicated dispatcher;
 *  - `updateNewChat`, `updateUser`, `updateSupergroup`, `updateBasicGroup`, `updateFile` and
 *    all chat updates maintain local caches, which are the single source of truth for the UI;
 *  - chat ordering comes from TDLib's `ChatPosition` values, never from local timestamps;
 *  - history comes from `getChatHistory`, paging with the oldest received message id;
 *  - files are downloaded through `downloadFile` and observed through `updateFile`.
 */
class TdEngine(
    context: Context,
    private val apiId: Int = BuildConfig.TELEGRAM_API_ID,
    private val apiHash: String = BuildConfig.TELEGRAM_API_HASH,
) {
    private val appContext = context.applicationContext
    private val client = TdlClient.create()
    private val dispatcher = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "droidosgram-td").apply { isDaemon = true }
    }.asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)

    // ---------------------------------------------------------------------------------------------
    // Flows consumed by Compose
    // ---------------------------------------------------------------------------------------------

    private val _auth = MutableStateFlow<AuthState>(AuthState.Starting)
    val auth: StateFlow<AuthState> = _auth.asStateFlow()

    private val _connection = MutableStateFlow<String?>(null)
    val connection: StateFlow<String?> = _connection.asStateFlow()

    private val _me = MutableStateFlow<Me?>(null)
    val me: StateFlow<Me?> = _me.asStateFlow()

    private val _chats = MutableStateFlow<List<ChatItem>>(emptyList())
    val chats: StateFlow<List<ChatItem>> = _chats.asStateFlow()

    private val _loadingChats = MutableStateFlow(true)
    val loadingChats: StateFlow<Boolean> = _loadingChats.asStateFlow()

    private val _contacts = MutableStateFlow<List<ContactItem>>(emptyList())
    val contacts: StateFlow<List<ContactItem>> = _contacts.asStateFlow()

    private val _conversation = MutableStateFlow(ConversationState())
    val conversation: StateFlow<ConversationState> = _conversation.asStateFlow()

    private val _profile = MutableStateFlow<PeerProfile?>(null)
    val profile: StateFlow<PeerProfile?> = _profile.asStateFlow()

    // ---------------------------------------------------------------------------------------------
    // Confined state (dispatcher thread only)
    // ---------------------------------------------------------------------------------------------

    private class ChatRec(chat: TdChat) {
        val id: Long = chat.id
        var type: ChatType = chat.type
        var title: String = chat.title
        var photo: ChatPhotoInfo? = chat.photo
        var permissions: ChatPermissions = chat.permissions
        var lastMessage: TdMessage? = chat.lastMessage
        var positions: MutableList<ChatPosition> = chat.positions.toMutableList()
        var blockList: BlockList? = chat.blockList
        var unreadCount: Int = chat.unreadCount
        var lastReadInboxMessageId: Long = chat.lastReadInboxMessageId
        var lastReadOutboxMessageId: Long = chat.lastReadOutboxMessageId
        var notificationSettings: ChatNotificationSettings = chat.notificationSettings
        var defaultDisableNotification: Boolean = chat.defaultDisableNotification
        var isMarkedAsUnread: Boolean = chat.isMarkedAsUnread
        var draftMessage: DraftMessage? = chat.draftMessage
    }

    private class PhotoResult(val path: String?, val width: Int, val height: Int)

    private val chatCache = HashMap<Long, ChatRec>()
    private val users = HashMap<Long, TdUser>()
    private val statusOverrides = HashMap<Long, UserStatus>()
    private val supergroups = HashMap<Long, Supergroup>()
    private val basicGroups = HashMap<Long, BasicGroup>()
    private val files = HashMap<Int, TdFile>()
    private val requestingDownload = HashSet<Int>()
    private val downloadFailures = HashSet<Int>()

    /** Raw messages per chat, keyed by message id (ascending). */
    private val messages = HashMap<Long, TreeMap<Long, TdMessage>>()
    private val contentOverrides = HashMap<Pair<Long, Long>, MessageContent>()
    private val editOverrides = HashMap<Pair<Long, Long>, Int>()
    private val interactionOverrides = HashMap<Pair<Long, Long>, MessageInteractionInfo?>()
    private val loadedHistories = HashSet<Long>()
    private val initialLoading = HashSet<Long>()
    private val olderLoading = HashSet<Long>()
    private val endReachedSet = HashSet<Long>()
    private val historyErrors = HashMap<Long, String>()

    private val customEmojiStickers = HashMap<Long, Sticker>()
    private val requestedCustomEmoji = HashSet<Long>()
    private val failedCustomEmoji = HashSet<Long>()

    private val userBios = HashMap<Long, String>()
    private val supergroupBios = HashMap<Long, String>()
    private val basicGroupBios = HashMap<Long, String>()
    private val userFullLoaded = HashSet<Long>()
    private val supergroupFullLoaded = HashSet<Long>()
    private val basicGroupFullLoaded = HashSet<Long>()
    private val requestedUserFull = HashSet<Long>()
    private val requestedSupergroupFull = HashSet<Long>()
    private val requestedBasicGroupFull = HashSet<Long>()

    private val contactIds = ArrayList<Long>()
    private var contactsLoaded = false
    private val typingByChat = HashMap<Long, String>()
    private val typingJobs = HashMap<Long, Job>()

    private var activeChatId: Long? = null
    private var myId: Long = 0L
    private var bootstrapped = false
    private var parametersRequested = false
    private var finishingLogout = false
    private var pendingPhone: String? = null
    private var chatsFullyLoaded = false
    private var loadingMoreChats = false
    private var republishJob: Job? = null

    // ---------------------------------------------------------------------------------------------
    // Init
    // ---------------------------------------------------------------------------------------------

    init {
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            client.allUpdates.collect { update ->
                try {
                    handleUpdate(update)
                } catch (t: Throwable) {
                    Log.e(TAG, "update ${update::class.simpleName} failed: ${t.message}", t)
                }
            }
        }
        scope.launch {
            if (apiId <= 0 || apiHash.isBlank()) {
                _auth.value = AuthState.Fatal(
                    "Telegram API credentials are missing. Build with TELEGRAM_API_ID and TELEGRAM_API_HASH set.",
                )
                return@launch
            }
            when (val result = client.getAuthorizationState()) {
                is TdlResult.Success -> handleAuthState(result.result)
                is TdlResult.Failure -> _auth.value =
                    AuthState.Fatal("Couldn't start Telegram: ${friendlyTdError(result.code, result.message)}")
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Public API
    // ---------------------------------------------------------------------------------------------

    fun submitPhone(raw: String) {
        scope.launch {
            if (!isValidPhone(raw)) {
                val current = _auth.value as? AuthState.WaitPhone ?: AuthState.WaitPhone()
                _auth.value = current.copy(error = "Enter your phone number with its country code.", busy = false)
                return@launch
            }
            val phone = normalizePhone(raw)
            pendingPhone = phone
            val current = _auth.value as? AuthState.WaitPhone ?: AuthState.WaitPhone()
            _auth.value = current.copy(error = null, busy = true)
            when (val result = client.setAuthenticationPhoneNumber(phone, null)) {
                is TdlResult.Success -> Unit
                is TdlResult.Failure -> _auth.value = AuthState.WaitPhone(
                    error = friendlyTdError(result.code, result.message),
                    busy = false,
                )
            }
        }
    }

    fun submitCode(rawCode: String) {
        scope.launch {
            val code = rawCode.filter { it.isDigit() }
            if (code.isEmpty()) {
                val current = _auth.value as? AuthState.WaitCode ?: return@launch
                _auth.value = current.copy(error = "Enter the code from the Telegram message.", busy = false)
                return@launch
            }
            val current = _auth.value as? AuthState.WaitCode
            if (current != null) _auth.value = current.copy(error = null, busy = true)
            when (val result = client.checkAuthenticationCode(code)) {
                is TdlResult.Success -> Unit
                is TdlResult.Failure -> {
                    val state = _auth.value as? AuthState.WaitCode ?: AuthState.WaitCode(pendingPhone.orEmpty())
                    _auth.value = state.copy(error = friendlyTdError(result.code, result.message), busy = false)
                }
            }
        }
    }

    fun submitPassword(password: String) {
        scope.launch {
            if (password.isEmpty()) {
                val current = _auth.value as? AuthState.WaitPassword ?: return@launch
                _auth.value = current.copy(error = "Enter your two-step verification password.", busy = false)
                return@launch
            }
            val current = _auth.value as? AuthState.WaitPassword
            if (current != null) _auth.value = current.copy(error = null, busy = true)
            when (val result = client.checkAuthenticationPassword(password)) {
                is TdlResult.Success -> Unit
                is TdlResult.Failure -> {
                    val state = _auth.value as? AuthState.WaitPassword ?: AuthState.WaitPassword()
                    _auth.value = state.copy(error = friendlyTdError(result.code, result.message), busy = false)
                }
            }
        }
    }

    fun logout() {
        scope.launch {
            if (finishingLogout) return@launch
            finishingLogout = true
            when (val result = client.logOut()) {
                is TdlResult.Success -> _auth.value = AuthState.LoggingOut
                is TdlResult.Failure -> {
                    finishingLogout = false
                    Log.w(TAG, "logOut failed: ${result.code} ${result.message}")
                }
            }
        }
    }

    fun retry() {
        scope.launch {
            when (_auth.value) {
                is AuthState.Fatal -> {
                    when (val result = client.getAuthorizationState()) {
                        is TdlResult.Success -> handleAuthState(result.result)
                        is TdlResult.Failure -> _auth.value =
                            AuthState.Fatal("Couldn't start Telegram: ${friendlyTdError(result.code, result.message)}")
                    }
                }
                is AuthState.Ready -> {
                    bootstrapped = false
                    bootstrap()
                }
                else -> Unit
            }
        }
    }

    fun loadMoreChats() {
        scope.launch {
            if (chatsFullyLoaded || loadingMoreChats || !bootstrapped) return@launch
            loadingMoreChats = true
            loadChatsInternal(maxPages = 1)
            loadingMoreChats = false
            publishChats()
        }
    }

    fun openConversation(chatId: Long) {
        scope.launch {
            if (activeChatId != chatId) {
                activeChatId?.let { previous -> runCatching { client.closeChat(previous) } }
                activeChatId = chatId
                runCatching { client.openChat(chatId) }
            }
            if (chatCache[chatId] == null) {
                when (val result = client.getChat(chatId)) {
                    is TdlResult.Success -> chatCache[chatId] = ChatRec(result.result)
                    is TdlResult.Failure -> Unit
                }
            }
            val needInitial = chatId !in loadedHistories && chatId !in initialLoading
            publishConversation()
            if (needInitial) {
                loadInitialHistory(chatId)
            } else if (chatId in loadedHistories) {
                // Re-opening a chat refreshes reactions / view counters for the newest messages.
                viewNewest(chatId, messages[chatId]?.keys?.filter { it > 0 }?.sortedDescending()?.take(25).orEmpty())
            }
        }
    }

    fun closeConversation() {
        scope.launch {
            activeChatId?.let { previous -> runCatching { client.closeChat(previous) } }
            activeChatId = null
            _conversation.value = ConversationState()
        }
    }

    fun loadOlder(chatId: Long) {
        scope.launch { loadOlderInternal(chatId) }
    }

    fun retryHistory(chatId: Long) {
        scope.launch {
            if (activeChatId != chatId) return@launch
            historyErrors.remove(chatId)
            publishConversation()
            if (chatId !in loadedHistories) {
                loadInitialHistory(chatId)
            } else {
                loadOlderInternal(chatId)
            }
        }
    }

    suspend fun sendMessage(chatId: Long, text: String): String? = withContext(dispatcher) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return@withContext null
        val rec = chatCache[chatId] ?: return@withContext "Chat isn't available."
        val content = InputMessageText(
            text = FormattedText(trimmed, emptyArray()),
            linkPreviewOptions = null,
            clearDraft = true,
        )
        when (val result = client.sendMessage(chatId, null, null, null, null, content)) {
            is TdlResult.Success -> {
                val message = result.result
                messages.getOrPut(chatId) { TreeMap() }[message.id] = message
                if (activeChatId == chatId) publishConversation()
                null
            }
            is TdlResult.Failure -> friendlyTdError(result.code, result.message).also {
                Log.w(TAG, "sendMessage chat=$chatId failed: ${result.code} ${result.message}")
            }
        }
    }

    fun openProfile(chatId: Long) {
        scope.launch {
            val rec = chatCache[chatId] ?: return@launch
            ensureProfileInfo(rec)
            publishOpenProfile()
        }
    }

    fun closeProfile() {
        _profile.value = null
    }

    fun toggleMute(chatId: Long) {
        scope.launch {
            val rec = chatCache[chatId] ?: return@launch
            val old = rec.notificationSettings
            val muted = isMuted(old.useDefaultMuteFor, old.muteFor, rec.defaultDisableNotification)
            val updated = ChatNotificationSettings(
                useDefaultMuteFor = false,
                muteFor = if (muted) 0 else Int.MAX_VALUE,
                useDefaultSound = old.useDefaultSound,
                soundId = old.soundId,
                useDefaultShowPreview = old.useDefaultShowPreview,
                showPreview = old.showPreview,
                useDefaultMuteStories = old.useDefaultMuteStories,
                muteStories = old.muteStories,
                useDefaultStorySound = old.useDefaultStorySound,
                storySoundId = old.storySoundId,
                useDefaultShowStoryPoster = old.useDefaultShowStoryPoster,
                showStoryPoster = old.showStoryPoster,
                useDefaultDisablePinnedMessageNotifications = old.useDefaultDisablePinnedMessageNotifications,
                disablePinnedMessageNotifications = old.disablePinnedMessageNotifications,
                useDefaultDisableMentionNotifications = old.useDefaultDisableMentionNotifications,
                disableMentionNotifications = old.disableMentionNotifications,
            )
            when (val result = client.setChatNotificationSettings(chatId, updated)) {
                is TdlResult.Success -> Unit
                is TdlResult.Failure -> Log.w(TAG, "setChatNotificationSettings failed: ${result.code} ${result.message}")
            }
        }
    }

    fun joinChat(chatId: Long) {
        scope.launch {
            when (val result = client.joinChat(chatId)) {
                is TdlResult.Success -> Unit
                is TdlResult.Failure -> Log.w(TAG, "joinChat chat=$chatId failed: ${result.code} ${result.message}")
            }
        }
    }

    /** Creates (or loads) the private chat for [userId] and returns its chat id. */
    suspend fun openPrivateChat(userId: Long): Long? = withContext(dispatcher) {
        chatCache.values.firstOrNull { rec ->
            val type = rec.type
            type is ChatTypePrivate && type.userId == userId && isInMainList(rec)
        }?.id?.let { return@withContext it }
        when (val result = client.createPrivateChat(userId, false)) {
            is TdlResult.Success -> {
                val chat = result.result
                if (chatCache[chat.id] == null) chatCache[chat.id] = ChatRec(chat)
                publishChats()
                chat.id
            }
            is TdlResult.Failure -> {
                Log.w(TAG, "createPrivateChat user=$userId failed: ${result.code} ${result.message}")
                null
            }
        }
    }

    /** Saves first/last name and bio. Returns null on success or a user-facing error. */
    suspend fun updateProfile(firstName: String, lastName: String, bio: String?): String? =
        withContext(dispatcher) {
            val first = firstName.trim()
            if (first.isEmpty()) return@withContext "First name can't be empty."
            when (val result = client.setName(first, lastName.trim())) {
                is TdlResult.Success -> Unit
                is TdlResult.Failure -> return@withContext friendlyTdError(result.code, result.message)
            }
            if (bio != null && bio.trim() != (me.value?.bio ?: "")) {
                val trimmed = bio.trim()
                when (val result = client.setBio(trimmed)) {
                    is TdlResult.Success -> {
                        userBios[myId] = trimmed
                        publishMe()
                        publishOpenProfile()
                    }
                    is TdlResult.Failure -> return@withContext friendlyTdError(result.code, result.message)
                }
            }
            null
        }

    // ---------------------------------------------------------------------------------------------
    // Authorization
    // ---------------------------------------------------------------------------------------------

    private suspend fun handleAuthState(state: AuthorizationState) {
        when (state) {
            is AuthorizationStateWaitTdlibParameters -> {
                if (parametersRequested) return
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
                    parametersRequested = false
                    _auth.value = AuthState.Fatal(
                        "Couldn't initialize Telegram: ${friendlyTdError(result.code, result.message)}",
                    )
                }
            }

            is AuthorizationStateWaitPhoneNumber -> {
                finishingLogout = false
                _auth.value = AuthState.WaitPhone()
            }

            is AuthorizationStateWaitCode -> {
                val previous = _auth.value as? AuthState.WaitCode
                _auth.value = AuthState.WaitCode(
                    phone = pendingPhone ?: state.codeInfo.phoneNumber,
                    error = previous?.error,
                )
            }

            is AuthorizationStateWaitPassword -> {
                val previous = _auth.value as? AuthState.WaitPassword
                _auth.value = AuthState.WaitPassword(
                    hint = state.passwordHint.takeIf { it.isNotBlank() },
                    error = previous?.error,
                )
            }

            is AuthorizationStateReady -> {
                _auth.value = AuthState.Ready
                bootstrap()
            }

            is AuthorizationStateLoggingOut -> _auth.value = AuthState.LoggingOut

            is AuthorizationStateClosed, is AuthorizationStateClosing -> {
                if (finishingLogout) {
                    resetInMemoryState()
                    _auth.value = AuthState.LoggedOut
                }
            }

            is AuthorizationStateWaitEmailAddress,
            is AuthorizationStateWaitEmailCode,
            is AuthorizationStateWaitRegistration,
            is AuthorizationStateWaitOtherDeviceConfirmation,
            -> {
                _auth.value = AuthState.Fatal(
                    "This account needs an extra sign-in step that DroidOSGram doesn't support yet. " +
                        "Finish signing in from another Telegram app, then retry.",
                )
            }

            else -> _auth.value = AuthState.Fatal("Unsupported sign-in state. Please retry.")
        }
    }

    private fun resetInMemoryState() {
        chatCache.clear(); users.clear(); statusOverrides.clear(); supergroups.clear(); basicGroups.clear()
        files.clear(); requestingDownload.clear(); downloadFailures.clear(); messages.clear()
        contentOverrides.clear(); editOverrides.clear(); interactionOverrides.clear(); loadedHistories.clear(); initialLoading.clear()
        olderLoading.clear(); endReachedSet.clear(); historyErrors.clear(); customEmojiStickers.clear()
        requestedCustomEmoji.clear(); failedCustomEmoji.clear(); userBios.clear(); supergroupBios.clear()
        basicGroupBios.clear(); userFullLoaded.clear(); supergroupFullLoaded.clear(); basicGroupFullLoaded.clear()
        requestedUserFull.clear(); requestedSupergroupFull.clear(); requestedBasicGroupFull.clear()
        contactIds.clear(); contactsLoaded = false; typingByChat.clear(); typingJobs.values.forEach { it.cancel() }
        typingJobs.clear(); activeChatId = null; myId = 0L; bootstrapped = false; chatsFullyLoaded = false
        _loadingChats.value = true
        _me.value = null; _chats.value = emptyList(); _contacts.value = emptyList()
        _conversation.value = ConversationState(); _profile.value = null
    }

    // ---------------------------------------------------------------------------------------------
    // Bootstrap after authorization
    // ---------------------------------------------------------------------------------------------

    private suspend fun bootstrap() {
        if (bootstrapped) return
        val meUser = when (val result = client.getMe()) {
            is TdlResult.Success -> result.result
            is TdlResult.Failure -> {
                _auth.value = AuthState.Fatal(
                    "Couldn't load your Telegram profile: ${friendlyTdError(result.code, result.message)}",
                )
                return
            }
        }
        bootstrapped = true
        myId = meUser.id
        users[meUser.id] = meUser
        _loadingChats.value = true
        requestUserFull(meUser.id)
        publishMe()
        publishContactsIfNeeded()
        loadChatsInternal(maxPages = 3)
        publishChats()
        _loadingChats.value = false
        _auth.value = AuthState.Ready
        Log.d(TAG, "bootstrap done: chats=${chatCache.size} contacts=${contactIds.size}")
    }

    private suspend fun publishContactsIfNeeded() {
        if (contactsLoaded) return
        contactsLoaded = true
        when (val result = client.getContacts()) {
            is TdlResult.Success -> {
                contactIds.clear()
                contactIds.addAll(result.result.userIds.toList())
                for (id in contactIds) ensureUser(id)
                publishContacts()
            }
            is TdlResult.Failure -> {
                contactsLoaded = false
                Log.w(TAG, "getContacts failed: ${result.code} ${result.message}")
            }
        }
    }

    private suspend fun ensureUser(userId: Long) {
        if (users.containsKey(userId)) return
        when (val result = client.getUser(userId)) {
            is TdlResult.Success -> users[userId] = result.result
            is TdlResult.Failure -> Unit
        }
    }

    private suspend fun loadChatsInternal(maxPages: Int) {
        val main = ChatListMain()
        var page = 0
        while (page < maxPages) {
            when (val loaded = client.loadChats(main, 100)) {
                is TdlResult.Failure -> {
                    // TDLib returns 404 when the whole list is already loaded.
                    chatsFullyLoaded = true
                    break
                }
                is TdlResult.Success -> Unit
            }
            val ids = when (val result = client.getChats(main, 100)) {
                is TdlResult.Success -> result.result.chatIds.toList()
                is TdlResult.Failure -> break
            }
            if (ids.isEmpty()) {
                chatsFullyLoaded = true
                break
            }
            var fresh = 0
            for (id in ids) {
                if (chatCache[id] == null) {
                    when (val result = client.getChat(id)) {
                        is TdlResult.Success -> {
                            chatCache[id] = ChatRec(result.result)
                            fresh++
                        }
                        is TdlResult.Failure -> Unit
                    }
                }
            }
            page++
            if (fresh == 0) break
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Update handling
    // ---------------------------------------------------------------------------------------------

    private suspend fun handleUpdate(update: Update) {
        when (update) {
            is UpdateAuthorizationState -> handleAuthState(update.authorizationState)

            is UpdateConnectionState -> _connection.value = when (update.state) {
                is ConnectionStateReady -> null
                is ConnectionStateConnecting, is ConnectionStateConnectingToProxy -> "Connecting…"
                is ConnectionStateUpdating -> "Updating…"
                is ConnectionStateWaitingForNetwork -> "Waiting for network…"
                else -> null
            }

            is UpdateNewChat -> {
                chatCache[update.chat.id] = ChatRec(update.chat)
                if (bootstrapped) scheduleRepublish()
            }

            is UpdateChatTitle -> chatCache[update.chatId]?.let { it.title = update.title; scheduleRepublish() }

            is UpdateChatPhoto -> chatCache[update.chatId]?.let { it.photo = update.photo; scheduleRepublish() }

            is UpdateChatPermissions -> chatCache[update.chatId]?.let { it.permissions = update.permissions; scheduleRepublish() }

            is UpdateChatLastMessage -> chatCache[update.chatId]?.let { rec ->
                rec.lastMessage = update.lastMessage
                rec.positions = update.positions.toMutableList()
                scheduleRepublish()
            }

            is UpdateChatPosition -> chatCache[update.chatId]?.let { rec ->
                replacePosition(rec, update.position)
                scheduleRepublish()
            }

            is UpdateChatReadInbox -> chatCache[update.chatId]?.let { rec ->
                rec.unreadCount = update.unreadCount
                rec.lastReadInboxMessageId = update.lastReadInboxMessageId
                scheduleRepublish()
            }

            is UpdateChatReadOutbox -> chatCache[update.chatId]?.let { rec ->
                rec.lastReadOutboxMessageId = update.lastReadOutboxMessageId
                scheduleRepublish()
            }

            is UpdateChatDraftMessage -> chatCache[update.chatId]?.let { rec ->
                rec.draftMessage = update.draftMessage
                rec.positions = update.positions.toMutableList()
                scheduleRepublish()
            }

            is UpdateChatIsMarkedAsUnread -> chatCache[update.chatId]?.let { rec ->
                rec.isMarkedAsUnread = update.isMarkedAsUnread
                scheduleRepublish()
            }

            is UpdateChatBlockList -> chatCache[update.chatId]?.let { rec ->
                rec.blockList = update.blockList
                scheduleRepublish()
            }

            is UpdateChatNotificationSettings -> chatCache[update.chatId]?.let { rec ->
                rec.notificationSettings = update.notificationSettings
                scheduleRepublish()
            }

            is UpdateChatDefaultDisableNotification -> chatCache[update.chatId]?.let { rec ->
                rec.defaultDisableNotification = update.defaultDisableNotification
                scheduleRepublish()
            }

            is UpdateUser -> {
                users[update.user.id] = update.user
                if (update.user.id == myId) publishMe()
                if (bootstrapped) scheduleRepublish()
            }

            is UpdateUserStatus -> {
                statusOverrides[update.userId] = update.status
                if (bootstrapped) scheduleRepublish()
            }

            is UpdateUserFullInfo -> {
                val bio = update.userFullInfo.bio?.text?.trim().orEmpty()
                userBios[update.userId] = bio
                userFullLoaded.add(update.userId)
                if (update.userId == myId) publishMe()
                if (bootstrapped) scheduleRepublish()
            }

            is UpdateSupergroup -> {
                supergroups[update.supergroup.id] = update.supergroup
                if (bootstrapped) scheduleRepublish()
            }

            is UpdateSupergroupFullInfo -> {
                supergroupBios[update.supergroupId] = update.supergroupFullInfo.description.trim()
                supergroupFullLoaded.add(update.supergroupId)
                if (bootstrapped) scheduleRepublish()
            }

            is UpdateBasicGroup -> {
                basicGroups[update.basicGroup.id] = update.basicGroup
                if (bootstrapped) scheduleRepublish()
            }

            is UpdateBasicGroupFullInfo -> {
                basicGroupBios[update.basicGroupId] = update.basicGroupFullInfo.description.trim()
                basicGroupFullLoaded.add(update.basicGroupId)
                if (bootstrapped) scheduleRepublish()
            }

            is UpdateNewMessage -> {
                val message = update.message
                if (message.id > 0) {
                    messages.getOrPut(message.chatId) { TreeMap() }[message.id] = message
                }
                if (activeChatId == message.chatId) {
                    publishConversation()
                    if (message.id > 0) viewNewest(message.chatId, listOf(message.id))
                }
            }

            is UpdateMessageContent -> {
                val key = update.chatId to update.messageId
                contentOverrides[key] = update.newContent
                if (activeChatId == update.chatId) publishConversation()
            }

            is UpdateMessageEdited -> {
                editOverrides[update.chatId to update.messageId] = update.editDate
                if (activeChatId == update.chatId) publishConversation()
            }

            is UpdateMessageInteractionInfo -> {
                interactionOverrides[update.chatId to update.messageId] = update.interactionInfo
                val reactionCount = update.interactionInfo?.reactions?.reactions?.size ?: 0
                Log.d(TAG, "interaction update chat=${update.chatId} message=${update.messageId} reactions=$reactionCount")
                if (activeChatId == update.chatId) publishConversation()
            }

            is UpdateMessageSendSucceeded -> {
                val message = update.message
                val map = messages.getOrPut(message.chatId) { TreeMap() }
                map.remove(update.oldMessageId)
                contentOverrides.remove(message.chatId to update.oldMessageId)
                editOverrides.remove(message.chatId to update.oldMessageId)
                interactionOverrides.remove(message.chatId to update.oldMessageId)
                map[message.id] = message
                if (activeChatId == message.chatId) publishConversation()
            }

            is UpdateMessageSendFailed -> {
                val message = update.message
                val map = messages.getOrPut(message.chatId) { TreeMap() }
                map.remove(update.oldMessageId)
                contentOverrides.remove(message.chatId to update.oldMessageId)
                editOverrides.remove(message.chatId to update.oldMessageId)
                interactionOverrides.remove(message.chatId to update.oldMessageId)
                map[message.id] = message
                if (activeChatId == message.chatId) publishConversation()
            }

            is UpdateDeleteMessages -> {
                val map = messages[update.chatId]
                for (id in update.messageIds) {
                    map?.remove(id)
                    contentOverrides.remove(update.chatId to id)
                    editOverrides.remove(update.chatId to id)
                    interactionOverrides.remove(update.chatId to id)
                }
                if (activeChatId == update.chatId) publishConversation()
            }

            is UpdateChatAction -> handleChatAction(update)

            is UpdateFile -> {
                val file = update.file
                val wasCompleted = files[file.id]?.local?.isDownloadingCompleted == true
                files[file.id] = file
                if (file.local.isDownloadingCompleted && !wasCompleted) {
                    requestingDownload.remove(file.id)
                    downloadFailures.remove(file.id)
                    if (bootstrapped) scheduleRepublish()
                } else if (!file.local.isDownloadingCompleted && file.local.canBeDownloaded && file.local.downloadedSize == 0L) {
                    // A previous request may have been cancelled; allow a retry on next publish.
                    requestingDownload.remove(file.id)
                }
            }

            else -> Unit
        }
    }

    private fun replacePosition(rec: ChatRec, position: ChatPosition) {
        rec.positions.removeAll { sameChatList(it.list, position.list) }
        if (position.order != 0L) rec.positions.add(position)
    }

    private fun sameChatList(a: ChatList, b: ChatList): Boolean = when {
        a is ChatListMain && b is ChatListMain -> true
        a is ChatListArchive && b is ChatListArchive -> true
        a is ChatListFolder && b is ChatListFolder -> a.chatFolderId == b.chatFolderId
        else -> false
    }

    private fun handleChatAction(update: UpdateChatAction) {
        val chatId = update.chatId
        if (chatId != activeChatId) return
        val senderId = update.senderId
        if (senderId is MessageSenderUser && senderId.userId == myId) return
        typingJobs.remove(chatId)?.cancel()
        if (update.action is ChatActionTyping) {
            val name = senderDisplayName(senderId) ?: return
            typingByChat[chatId] = name
            typingJobs[chatId] = scope.launch {
                delay(6_000)
                typingByChat.remove(chatId)
                if (activeChatId == chatId) publishConversation()
            }
            publishConversation()
        } else if (update.action is ChatActionCancel) {
            typingByChat.remove(chatId)
            publishConversation()
        }
    }

    private fun scheduleRepublish() {
        if (republishJob?.isActive == true) return
        republishJob = scope.launch {
            delay(60)
            publishMe()
            publishChats()
            publishContacts()
            publishOpenProfile()
            if (activeChatId != null) publishConversation()
        }
    }

    // ---------------------------------------------------------------------------------------------
    // History
    // ---------------------------------------------------------------------------------------------

    private suspend fun loadInitialHistory(chatId: Long) {
        initialLoading.add(chatId)
        historyErrors.remove(chatId)
        if (activeChatId == chatId) publishConversation()
        when (val result = client.getChatHistory(chatId, 0L, 0, 50, false)) {
            is TdlResult.Success -> {
                val got = result.result.messages
                val map = messages.getOrPut(chatId) { TreeMap() }
                for (message in got) {
                    if (message != null && message.id > 0) map[message.id] = message
                }
                // Robustness: make sure the chat's newest message is present even if the
                // server page didn't include it.
                val last = chatCache[chatId]?.lastMessage
                if (last != null && last.id > 0 && last.chatId == chatId && last.id !in map &&
                    (map.isEmpty() || last.id > map.lastKey())
                ) {
                    map[last.id] = last
                }
                if (got.isEmpty()) endReachedSet.add(chatId) else endReachedSet.remove(chatId)
                loadedHistories.add(chatId)
                // Let Telegram know these messages were seen so unread counters, read receipts and
                // message reaction / view info are refreshed. TDLib ignores an empty id list.
                viewNewest(chatId, map.keys.filter { it > 0 }.sortedDescending().take(25))
                Log.d(TAG, "initial history chat=$chatId returned=${got.size} stored=${map.size} oldest=${map.keys.firstOrNull()} total=${result.result.totalCount} reactions=${map.values.count { it.interactionInfo?.reactions?.reactions?.isNotEmpty() == true }}")
            }
            is TdlResult.Failure -> {
                historyErrors[chatId] = friendlyTdError(result.code, result.message)
                Log.w(TAG, "initial history chat=$chatId failed: ${result.code} ${result.message}")
            }
        }
        initialLoading.remove(chatId)
        if (activeChatId == chatId) publishConversation()
    }

    private suspend fun loadOlderInternal(chatId: Long) {
        if (chatId !in loadedHistories || chatId in initialLoading || chatId in olderLoading || chatId in endReachedSet) return
        val map = messages[chatId] ?: return
        val oldest = map.keys.firstOrNull { it > 0 } ?: run {
            endReachedSet.add(chatId)
            if (activeChatId == chatId) publishConversation()
            return
        }
        olderLoading.add(chatId)
        historyErrors.remove(chatId)
        if (activeChatId == chatId) publishConversation()
        when (val result = client.getChatHistory(chatId, oldest, 0, 50, false)) {
            is TdlResult.Success -> {
                val got = result.result.messages.filterNotNull().filter { it.id > 0 && it.id < oldest }
                if (got.isEmpty()) {
                    endReachedSet.add(chatId)
                } else {
                    for (message in got) map[message.id] = message
                    viewNewest(chatId, got.map { it.id }.sortedDescending().take(25))
                }
                Log.d(TAG, "older history chat=$chatId from=$oldest returned=${result.result.messages.size} added=${got.size} oldest=${map.keys.firstOrNull()}")
            }
            is TdlResult.Failure -> {
                historyErrors[chatId] = friendlyTdError(result.code, result.message)
                Log.w(TAG, "older history chat=$chatId from=$oldest failed: ${result.code} ${result.message}")
            }
        }
        olderLoading.remove(chatId)
        if (activeChatId == chatId) publishConversation()
    }

    /**
     * Tells TDLib which server messages are currently being viewed. This drives read receipts,
     * view counters and the server-side polling of message reactions (which TDLib then delivers
     * through [UpdateMessageInteractionInfo]). TDLib caps this at its 25 most recent messages.
     */
    private fun viewNewest(chatId: Long, ids: List<Long>) {
        val viewed = ids.asSequence().filter { it > 0 }.distinct().take(25).toList()
        if (viewed.isEmpty()) return
        scope.launch {
            when (val result = client.viewMessages(chatId, viewed.toLongArray(), MessageSourceChatHistory(), true)) {
                is TdlResult.Success -> Unit
                is TdlResult.Failure -> Log.w(TAG, "viewMessages chat=$chatId failed: ${result.code} ${result.message}")
            }
        }
    }

    private fun rawMessage(chatId: Long, messageId: Long): TdMessage? = messages[chatId]?.get(messageId)

    private fun effectiveContent(message: TdMessage): MessageContent =
        contentOverrides[message.chatId to message.id] ?: message.content

    private fun effectiveEditDate(message: TdMessage): Int =
        editOverrides[message.chatId to message.id] ?: message.editDate

    private fun effectiveInteraction(message: TdMessage): MessageInteractionInfo? {
        val key = message.chatId to message.id
        return if (key in interactionOverrides) interactionOverrides[key] else message.interactionInfo
    }

    // ---------------------------------------------------------------------------------------------
    // Files and assets
    // ---------------------------------------------------------------------------------------------

    private fun latestFile(file: TdFile): TdFile = files[file.id] ?: file

    private fun completedPath(file: TdFile?): String? {
        if (file == null || file.id == 0) return null
        val latest = latestFile(file)
        return if (latest.local.isDownloadingCompleted && latest.local.path.isNotBlank()) latest.local.path else null
    }

    private fun pathFor(file: TdFile?, priority: Int = 16): String? {
        if (file == null || file.id == 0) return null
        val path = completedPath(file)
        if (path != null) return path
        requestDownload(file)
        return null
    }

    private fun requestDownload(file: TdFile, priority: Int = 16) {
        val id = file.id
        if (id == 0) return
        if (completedPath(file) != null) return
        if (!requestingDownload.add(id)) return
        scope.launch {
            when (val result = client.downloadFile(id, priority, 0L, 0L, false)) {
                is TdlResult.Success -> Unit
                is TdlResult.Failure -> {
                    requestingDownload.remove(id)
                    downloadFailures.add(id)
                    Log.w(TAG, "downloadFile $id failed: ${result.code} ${result.message}")
                }
            }
        }
    }

    private fun stickerAsset(sticker: Sticker): TdAsset {
        val emoji = sticker.emoji
        return when (sticker.format) {
            is StickerFormatTgs -> {
                val path = pathFor(sticker.sticker, 16)
                if (path != null) {
                    TdAsset(AssetKind.Lottie, path, emoji)
                } else {
                    val thumbPath = sticker.thumbnail?.file?.let { pathFor(it, 16) }
                    if (thumbPath != null) TdAsset(AssetKind.Image, thumbPath, emoji)
                    else TdAsset(AssetKind.Lottie, null, emoji)
                }
            }
            is StickerFormatWebp -> {
                val path = pathFor(sticker.sticker, 16)
                TdAsset(if (path != null) AssetKind.Image else AssetKind.Unavailable, path, emoji)
            }
            is StickerFormatWebm -> {
                // Video stickers and animated custom emoji are VP9 WebM with alpha. Download the
                // real file, showing the static thumbnail until it is ready.
                val path = pathFor(sticker.sticker, 16)
                if (path != null) {
                    TdAsset(AssetKind.Video, path, emoji)
                } else {
                    val thumbPath = sticker.thumbnail?.file?.let { pathFor(it, 16) }
                    if (thumbPath != null) TdAsset(AssetKind.Image, thumbPath, emoji)
                    else TdAsset(AssetKind.Video, null, emoji)
                }
            }
            else -> TdAsset(AssetKind.Unavailable, null, emoji)
        }
    }

    private fun requestCustomEmoji(id: Long) {
        if (id == 0L || id in customEmojiStickers || id in requestedCustomEmoji || id in failedCustomEmoji) return
        requestedCustomEmoji.add(id)
        scope.launch {
            when (val result = client.getCustomEmojiStickers(longArrayOf(id))) {
                is TdlResult.Success -> {
                    val sticker = result.result.stickers.firstOrNull()
                    if (sticker != null) {
                        customEmojiStickers[id] = sticker
                        Log.d(TAG, "custom emoji $id resolved format=${sticker.format}")
                        scheduleRepublish()
                    } else {
                        failedCustomEmoji.add(id)
                        Log.w(TAG, "custom emoji $id not returned by getCustomEmojiStickers")
                    }
                }
                is TdlResult.Failure -> {
                    failedCustomEmoji.add(id)
                    Log.w(TAG, "getCustomEmojiStickers $id failed: ${result.code} ${result.message}")
                }
            }
        }
    }

    private fun customEmojiAsset(id: Long): TdAsset {
        val sticker = customEmojiStickers[id]
        if (sticker == null) {
            requestCustomEmoji(id)
            return TdAsset(AssetKind.Unavailable, null, "")
        }
        return stickerAsset(sticker)
    }

    // ---------------------------------------------------------------------------------------------
    // Mapping: Rich text
    // ---------------------------------------------------------------------------------------------

    private fun mapFormatted(formatted: FormattedText?): RichText? {
        if (formatted == null) return null
        val text = formatted.text
        if (text.isEmpty()) return null
        val spans = ArrayList<TextSpan>()
        val emoji = HashMap<Long, TdAsset>()
        for (entity in formatted.entities) {
            val start = entity.offset.coerceIn(0, text.length)
            val end = (entity.offset + entity.length).coerceIn(start, text.length)
            if (end <= start) continue
            when (val type = entity.type) {
                is TextEntityTypeBold -> spans += TextSpan(start, end, SpanType.Bold)
                is TextEntityTypeItalic -> spans += TextSpan(start, end, SpanType.Italic)
                is TextEntityTypeUnderline -> spans += TextSpan(start, end, SpanType.Underline)
                is TextEntityTypeStrikethrough -> spans += TextSpan(start, end, SpanType.Strike)
                is TextEntityTypeSpoiler -> spans += TextSpan(start, end, SpanType.Spoiler)
                is TextEntityTypeCode -> spans += TextSpan(start, end, SpanType.Code)
                is TextEntityTypePre, is TextEntityTypePreCode -> spans += TextSpan(start, end, SpanType.Pre)
                is TextEntityTypeBlockQuote, is TextEntityTypeExpandableBlockQuote -> spans += TextSpan(start, end, SpanType.Quote)
                is TextEntityTypeTextUrl -> spans += TextSpan(start, end, SpanType.Link, url = type.url)
                is TextEntityTypeUrl -> spans += TextSpan(start, end, SpanType.Link, url = text.substring(start, end))
                is TextEntityTypeMention, is TextEntityTypeMentionName, is TextEntityTypeHashtag,
                is TextEntityTypeCashtag, is TextEntityTypeBotCommand,
                -> spans += TextSpan(start, end, SpanType.Mention)
                is TextEntityTypeCustomEmoji -> {
                    spans += TextSpan(start, end, SpanType.CustomEmoji, emojiId = type.customEmojiId)
                    emoji[type.customEmojiId] = customEmojiAsset(type.customEmojiId)
                }
                else -> Unit
            }
        }
        return RichText(text = text, spans = spans, emoji = emoji)
    }

    // ---------------------------------------------------------------------------------------------
    // Mapping: people and chats
    // ---------------------------------------------------------------------------------------------

    private fun displayName(user: TdUser?): String {
        if (user == null) return ""
        return listOf(user.firstName, user.lastName)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { user.usernames?.activeUsernames?.firstOrNull()?.let { "@$it" } ?: "Unknown" }
    }

    private fun statusOf(user: TdUser): UserStatus = statusOverrides[user.id] ?: user.status

    private fun primaryUsername(user: TdUser?): String? = user?.usernames?.activeUsernames?.firstOrNull()

    private fun senderDisplayName(sender: MessageSender): String? = when (sender) {
        is MessageSenderUser -> displayName(users[sender.userId]).takeIf { it.isNotBlank() && it != "Unknown" }
        is MessageSenderChat -> chatCache[sender.chatId]?.title?.takeIf { it.isNotBlank() }
        else -> null
    }

    private fun ChatMemberStatus.isMemberStatus(): Boolean = when (this) {
        is ChatMemberStatusCreator -> isMember
        is ChatMemberStatusAdministrator -> true
        is ChatMemberStatusMember -> true
        is ChatMemberStatusRestricted -> isMember
        else -> false
    }

    /**
     * Effective posting permission for the current user in a supergroup/channel.
     *
     * `Chat.permissions` describes what non-administrator members may do. Administrators and
     * creators can post even when that default is false, restricted members carry their own
     * [ChatPermissions], and non-members can never post. This mirrors the permission checks in
     * Telegram-iOS before it decides between composer and subscriber/join panels.
     */
    private fun canPostInSupergroup(
        supergroup: Supergroup,
        isChannel: Boolean,
        defaultPermissions: ChatPermissions,
    ): Boolean = when (val status = supergroup.status) {
        is ChatMemberStatusCreator -> status.isMember
        is ChatMemberStatusAdministrator -> if (isChannel) status.rights.canPostMessages else true
        is ChatMemberStatusRestricted -> status.permissions.canSendBasicMessages
        is ChatMemberStatusMember -> defaultPermissions.canSendBasicMessages
        else -> false
    }

    private fun canPostInBasicGroup(
        group: BasicGroup,
        defaultPermissions: ChatPermissions,
    ): Boolean = when (val status = group.status) {
        is ChatMemberStatusCreator -> status.isMember
        is ChatMemberStatusAdministrator -> true
        is ChatMemberStatusRestricted -> status.permissions.canSendBasicMessages
        is ChatMemberStatusMember -> defaultPermissions.canSendBasicMessages
        else -> false
    }

    private fun isInMainList(rec: ChatRec): Boolean = rec.positions.any { it.list is ChatListMain && it.order != 0L }

    private fun avatarPathForChat(rec: ChatRec): String? {
        val chatPhoto = rec.photo?.small
        if (chatPhoto != null && chatPhoto.id != 0) return pathFor(chatPhoto, 16)
        val type = rec.type
        if (type is ChatTypePrivate) {
            return pathFor(users[type.userId]?.profilePhoto?.small, 16)
        }
        return null
    }

    private fun bigAvatarPathForChat(rec: ChatRec): String? {
        val big = rec.photo?.big
        if (big != null && big.id != 0) {
            pathFor(big, 16)?.let { return it }
        }
        val type = rec.type
        if (type is ChatTypePrivate) {
            val user = users[type.userId]
            pathFor(user?.profilePhoto?.big, 16)?.let { return it }
            return pathFor(user?.profilePhoto?.small, 16)
        }
        return pathFor(rec.photo?.small, 16)
    }

    private fun mapChat(rec: ChatRec): ChatItem {
        val type = rec.type
        val privateType = type as? ChatTypePrivate
        val supergroupType = type as? ChatTypeSupergroup
        val isPrivate = privateType != null
        val isChannel = supergroupType?.isChannel == true
        val isSupergroup = supergroupType != null
        val isGroup = !isPrivate && !isChannel
        val isSaved = isPrivate && privateType?.userId == myId
        val user = privateType?.let { users[it.userId] }
        val supergroup = supergroupType?.let { supergroups[it.supergroupId] }
        val basicGroup = (type as? ChatTypeBasicGroup)?.let { basicGroups[it.basicGroupId] }
        val isMember = when {
            isPrivate -> true
            isSupergroup -> supergroup?.status?.isMemberStatus() ?: false
            basicGroup != null -> basicGroup.status.isMemberStatus()
            else -> true
        }
        val canPost = when {
            isPrivate -> rec.permissions.canSendBasicMessages
            isSupergroup -> supergroup?.let { canPostInSupergroup(it, isChannel, rec.permissions) } ?: false
            basicGroup != null -> canPostInBasicGroup(basicGroup, rec.permissions)
            else -> rec.permissions.canSendBasicMessages
        }
        val inputMode = computeInputMode(
            isSavedMessages = isSaved,
            isPrivate = isPrivate,
            isSupergroup = isSupergroup,
            isChannel = isChannel,
            isMember = isMember,
            canSendBasicMessages = canPost,
            isBlocked = rec.blockList is BlockListMain,
        )
        val title = when {
            isSaved -> rec.title.ifBlank { "Saved Messages" }
            rec.title.isNotBlank() -> rec.title
            user != null -> displayName(user)
            else -> "Chat"
        }
        val last = rec.lastMessage
        val preview = if (last == null) "" else previewForMessage(rec, last, isGroup)
        val lastUser = user
        val settings = rec.notificationSettings
        return ChatItem(
            id = rec.id,
            title = title,
            preview = preview,
            time = last?.date ?: 0,
            avatarPath = avatarPathForChat(rec),
            isChannel = isChannel,
            isGroup = isGroup,
            isPrivate = isPrivate,
            isSaved = isSaved,
            isBot = user?.type is UserTypeBot,
            isVerified = user?.verificationStatus?.isVerified == true || supergroup?.verificationStatus?.isVerified == true,
            isPremiumUser = lastUser?.isPremium == true,
            isOnline = lastUser != null && statusOf(lastUser) is UserStatusOnline,
            unreadCount = rec.unreadCount,
            markedAsUnread = rec.isMarkedAsUnread,
            isMuted = isMuted(settings.useDefaultMuteFor, settings.muteFor, rec.defaultDisableNotification),
            isPinned = rec.positions.any { it.list is ChatListMain && it.isPinned },
            inputMode = inputMode,
            members = supergroup?.memberCount ?: basicGroup?.memberCount ?: 0,
            username = primaryUsername(user) ?: supergroup?.usernames?.activeUsernames?.firstOrNull(),
        )
    }

    private fun publishChats() {
        val items = chatCache.values
            .filter { isInMainList(it) }
            .sortedWith(
                compareByDescending<ChatRec> { rec ->
                    rec.positions.firstOrNull { it.list is ChatListMain && it.order != 0L }?.order ?: 0L
                }.thenByDescending { it.id },
            )
            .map { mapChat(it) }
        _chats.value = items
    }

    private fun publishContacts() {
        val items = contactIds.mapNotNull { id ->
            val user = users[id] ?: return@mapNotNull null
            ContactItem(
                userId = id,
                name = displayName(user),
                username = primaryUsername(user),
                phone = user.phoneNumber.takeIf { it.isNotBlank() },
                avatarPath = pathFor(user.profilePhoto?.small, 16),
                isPremium = user.isPremium,
                isOnline = statusOf(user) is UserStatusOnline,
            )
        }.sortedBy { it.name.lowercase() }
        _contacts.value = items
    }

    private fun publishMe() {
        val user = users[myId] ?: return
        _me.value = Me(
            id = user.id,
            firstName = user.firstName,
            lastName = user.lastName,
            username = primaryUsername(user),
            phone = user.phoneNumber.takeIf { it.isNotBlank() },
            bio = userBios[user.id],
            isPremium = user.isPremium,
            avatarPath = pathFor(user.profilePhoto?.small, 16),
        )
    }

    // ---------------------------------------------------------------------------------------------
    // Mapping: conversation and messages
    // ---------------------------------------------------------------------------------------------

    private fun publishConversation() {
        val chatId = activeChatId
        if (chatId == null) {
            _conversation.value = ConversationState()
            return
        }
        val rec = chatCache[chatId]
        if (rec == null) {
            _conversation.value = ConversationState(chatId = chatId, loadingInitial = chatId in initialLoading)
            return
        }
        val mapped = messages[chatId]?.values?.mapNotNull { mapMessage(rec, it) } ?: emptyList()
        _conversation.value = ConversationState(
            chatId = chatId,
            chat = mapChat(rec),
            messages = mapped,
            loadingInitial = chatId in initialLoading,
            loadingOlder = chatId in olderLoading,
            endReached = chatId in endReachedSet,
            typing = typingByChat[chatId],
            loadError = historyErrors[chatId],
        )
    }

    private fun mapMessage(rec: ChatRec, message: TdMessage): UiMessage? {
        val content = effectiveContent(message)
        val chatId = message.chatId

        val senderId: Long
        var senderName: String
        var senderAvatar: String? = null
        when (val sender = message.senderId) {
            is MessageSenderUser -> {
                senderId = sender.userId
                senderName = displayName(users[sender.userId]).ifBlank { "Unknown" }
            }
            is MessageSenderChat -> {
                senderId = -sender.chatId
                senderName = chatCache[sender.chatId]?.title ?: "Channel"
            }
            else -> {
                senderId = 0L
                senderName = "Unknown"
            }
        }

        val privateType = rec.type as? ChatTypePrivate
        if (privateType != null) {
            senderName = displayName(users[privateType.userId]).ifBlank { rec.title }
        }
        if (message.isChannelPost) {
            senderName = message.authorSignature.ifBlank { rec.title }
            senderAvatar = avatarPathForChat(rec)
        } else if (!message.isOutgoing && privateType == null) {
            senderAvatar = when (val sender = message.senderId) {
                is MessageSenderUser -> pathFor(users[sender.userId]?.profilePhoto?.small, 16)
                is MessageSenderChat -> chatCache[sender.chatId]?.let { avatarPathForChat(it) }
                else -> null
            }
        }

        val base = UiMessage(
            id = message.id,
            chatId = chatId,
            senderId = senderId,
            senderName = senderName,
            senderAvatar = senderAvatar,
            isOutgoing = message.isOutgoing && !message.isChannelPost,
            isChannelPost = message.isChannelPost,
            date = message.date,
            edited = effectiveEditDate(message) > 0,
            reply = mapReply(rec, message),
            forwardFrom = forwardOriginName(message.forwardInfo?.origin),
            pending = message.sendingState is MessageSendingStatePending,
            failed = message.sendingState is MessageSendingStateFailed,
        )
        val interaction = effectiveInteraction(message)
        val withMeta = base.copy(
            views = if (message.isChannelPost) interaction?.viewCount?.takeIf { it > 0 } else null,
            reactions = interaction?.reactions?.reactions?.mapNotNull { reaction ->
                when (val type = reaction.type) {
                    is ReactionTypeEmoji -> ReactionUi(
                        emoji = type.emoji,
                        count = reaction.totalCount,
                        chosen = reaction.isChosen,
                    )
                    is ReactionTypeCustomEmoji -> ReactionUi(
                        emoji = "✦",
                        count = reaction.totalCount,
                        chosen = reaction.isChosen,
                        customEmoji = customEmojiAsset(type.customEmojiId),
                    )
                    is ReactionTypePaid -> ReactionUi(
                        emoji = "⭐",
                        count = reaction.totalCount,
                        chosen = reaction.isChosen,
                    )
                    else -> null
                }
            }.orEmpty(),
        )

        return when (content) {
            is MessageText -> {
                val rich = mapFormatted(content.text) ?: return null
                withMeta.copy(kind = MessageKind.Text, rich = rich)
            }
            is MessagePhoto -> {
                val photo = mapPhoto(content.photo)
                withMeta.copy(
                    kind = MessageKind.Photo,
                    rich = mapFormatted(content.caption),
                    mediaPath = photo.path,
                    mediaLoading = photo.path == null,
                    mediaWidth = photo.width,
                    mediaHeight = photo.height,
                    mediaGroupId = message.mediaAlbumId,
                )
            }
            is MessageSticker -> {
                val sticker = content.sticker
                withMeta.copy(
                    kind = MessageKind.Sticker,
                    sticker = stickerAsset(sticker),
                    stickerEmoji = sticker.emoji,
                    mediaWidth = sticker.width,
                    mediaHeight = sticker.height,
                )
            }
            is MessageVideo -> {
                val video = content.video
                val thumb = pathFor(video.thumbnail?.file, 16)
                withMeta.copy(
                    kind = MessageKind.Video,
                    rich = mapFormatted(content.caption),
                    mediaPath = thumb,
                    mediaLoading = thumb == null,
                    mediaWidth = video.width,
                    mediaHeight = video.height,
                    durationSeconds = video.duration,
                    mediaGroupId = message.mediaAlbumId,
                )
            }
            is MessageAnimation -> {
                val animation = content.animation
                val thumb = pathFor(animation.thumbnail?.file, 16)
                withMeta.copy(
                    kind = MessageKind.Animation,
                    rich = mapFormatted(content.caption),
                    mediaPath = thumb,
                    mediaLoading = thumb == null,
                    mediaWidth = animation.width,
                    mediaHeight = animation.height,
                    durationSeconds = animation.duration,
                    mediaGroupId = message.mediaAlbumId,
                )
            }
            is MessageDocument -> {
                val document = content.document
                withMeta.copy(
                    kind = MessageKind.Document,
                    rich = mapFormatted(content.caption),
                    fileName = document.fileName.ifBlank { "File" },
                    fileSizeBytes = document.document?.size ?: 0L,
                )
            }
            is MessageAudio -> {
                val audio = content.audio
                val title = listOf(audio.title, audio.performer).filter { it.isNotBlank() }.joinToString(" — ")
                withMeta.copy(
                    kind = MessageKind.Audio,
                    rich = mapFormatted(content.caption),
                    fileName = title.ifBlank { audio.fileName.ifBlank { "Audio" } },
                    fileSizeBytes = audio.audio?.size ?: 0L,
                    durationSeconds = audio.duration,
                )
            }
            is MessageVoiceNote -> {
                withMeta.copy(
                    kind = MessageKind.Voice,
                    rich = mapFormatted(content.caption),
                    durationSeconds = content.voiceNote.duration,
                )
            }
            is MessagePoll -> {
                val poll = content.poll
                withMeta.copy(
                    kind = MessageKind.Poll,
                    poll = PollUi(
                        question = flattenText(poll.question.text, 300),
                        options = poll.options.map { option ->
                            PollOptionUi(flattenText(option.text.text, 200), option.voterCount, option.votePercentage)
                        },
                        totalVoters = poll.totalVoterCount,
                        closed = poll.isClosed,
                    ),
                )
            }
            is MessageLocation -> withMeta.copy(kind = MessageKind.Location, unsupportedLabel = "Location")
            is MessageVenue -> withMeta.copy(kind = MessageKind.Location, unsupportedLabel = content.venue.title.ifBlank { "Location" })
            is MessageContact -> withMeta.copy(
                kind = MessageKind.Contact,
                unsupportedLabel = listOf(content.contact.firstName, content.contact.lastName)
                    .filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Contact" },
            )
            is MessageDice -> withMeta.copy(kind = MessageKind.Unsupported, unsupportedLabel = "🎲 ${content.emoji} ${content.value}")
            is MessageExpiredPhoto -> withMeta.copy(kind = MessageKind.Unsupported, unsupportedLabel = "Photo expired")
            is MessageExpiredVideo -> withMeta.copy(kind = MessageKind.Unsupported, unsupportedLabel = "Video expired")
            is MessageExpiredVoiceNote -> withMeta.copy(kind = MessageKind.Unsupported, unsupportedLabel = "Voice message expired")
            is MessageExpiredVideoNote -> withMeta.copy(kind = MessageKind.Unsupported, unsupportedLabel = "Video message expired")
            is MessageUnsupported -> withMeta.copy(kind = MessageKind.Unsupported, unsupportedLabel = "Unsupported message")
            else -> {
                val service = serviceText(rec, message, content)
                if (service != null) {
                    withMeta.copy(kind = MessageKind.Service, serviceText = service)
                } else {
                    val name = content::class.simpleName.orEmpty()
                    if (isServiceLike(name)) return null
                    withMeta.copy(kind = MessageKind.Unsupported, unsupportedLabel = "Unsupported message")
                }
            }
        }
    }

    private fun isServiceLike(simpleName: String): Boolean =
        simpleName.startsWith("MessageChat") ||
            simpleName.startsWith("MessageForum") ||
            simpleName.startsWith("MessagePin") ||
            simpleName.startsWith("MessageVideoChat") ||
            simpleName.startsWith("MessageSuggested") ||
            simpleName.startsWith("MessageGiveaway") ||
            simpleName.startsWith("MessagePayment") ||
            simpleName.startsWith("MessagePollOption") ||
            simpleName == "MessageContactRegistered" ||
            simpleName == "MessageScreenshotTaken" ||
            simpleName == "MessageBotWriteAccessAllowed" ||
            simpleName == "MessageChatBoost" ||
            simpleName == "MessageCustomServiceAction"

    private fun mapPhoto(photo: Photo): PhotoResult {
        val sizes = photo.sizes.filter { it.width > 0 && it.height > 0 }
        val ordered = sizes.sortedBy { it.width }
        val chosen = ordered.firstOrNull { it.width >= 720 } ?: ordered.lastOrNull()
        if (chosen == null) return PhotoResult(null, 0, 0)
        val path = pathFor(chosen.photo, 16)
        return PhotoResult(path, chosen.width, chosen.height)
    }

    private fun forwardOriginName(origin: MessageOrigin?): String? = when (origin) {
        is MessageOriginUser -> displayName(users[origin.senderUserId])
        is MessageOriginHiddenUser -> origin.senderName
        is MessageOriginChat -> listOfNotNull(chatCache[origin.senderChatId]?.title, origin.authorSignature.takeIf { it.isNotBlank() })
            .joinToString(" — ").ifBlank { null }
        is MessageOriginChannel -> chatCache[origin.chatId]?.title
        else -> null
    }

    private fun mapReply(rec: ChatRec, message: TdMessage): ReplyUi? {
        val reply = message.replyTo as? MessageReplyToMessage ?: return null
        val inSameChat = reply.chatId == message.chatId
        val target = if (inSameChat) rawMessage(reply.chatId, reply.messageId) else null
        val originName = when (val origin = reply.origin) {
            is MessageOriginUser -> displayName(users[origin.senderUserId])
            is MessageOriginHiddenUser -> origin.senderName
            is MessageOriginChat -> chatCache[origin.senderChatId]?.title ?: "Chat"
            is MessageOriginChannel -> chatCache[origin.chatId]?.title ?: "Channel"
            else -> null
        }
        val sender = originName?.takeIf { it.isNotBlank() }
            ?: target?.let { senderNameFor(rec, it) }
            ?: if (inSameChat) {
                when (val sender = message.senderId) {
                    is MessageSenderUser -> displayName(users[sender.userId])
                    else -> rec.title
                }.ifBlank { "Reply" }
            } else "Reply"
        val quoted = reply.quote?.text?.text
        val replyContent = reply.content
        val text = when {
            !quoted.isNullOrBlank() -> flattenText(quoted, 140)
            replyContent != null -> previewForContent(replyContent).ifBlank { "Message" }
            target != null -> previewForContent(effectiveContent(target)).ifBlank { "Message" }
            else -> "Message"
        }
        return ReplyUi(sender = sender, text = text)
    }

    private fun senderNameFor(rec: ChatRec, message: TdMessage): String = when (val sender = message.senderId) {
        is MessageSenderUser -> if (sender.userId == myId) "You" else displayName(users[sender.userId])
        is MessageSenderChat -> chatCache[sender.chatId]?.title ?: rec.title
        else -> rec.title
    }

    private fun serviceText(rec: ChatRec, message: TdMessage, content: MessageContent): String? = when (content) {
        is MessageChatAddMembers -> {
            val ids = content.memberUserIds.toList()
            if (ids.size == 1 && ids.first() == myId) "You joined the group"
            else ids.joinToString(", ") { id -> if (id == myId) "You" else displayName(users[id]) } + " joined the group"
        }
        is MessageChatDeleteMember -> if (content.userId == myId && rec.type !is ChatTypePrivate) "You left the group"
        else "${displayName(users[content.userId])} left the group"
        is MessageChatJoinByLink -> "Joined by invite link"
        is MessageChatJoinByRequest -> "Joined by request"
        is MessageChatChangeTitle -> "Chat title changed to \"${content.title}\""
        is MessageChatChangePhoto -> "Chat photo changed"
        is MessageChatDeletePhoto -> "Chat photo deleted"
        is MessagePinMessage -> "Message pinned"
        is MessageChatSetTheme -> "Chat theme changed"
        is MessageChatSetBackground -> "Wallpaper changed"
        is MessageChatSetMessageAutoDeleteTime -> "Auto-delete timer changed"
        is MessageChatOwnerChanged -> "Chat owner changed"
        is MessageChatOwnerLeft -> "Chat owner left"
        is MessageChatUpgradeTo, is MessageChatUpgradeFrom -> "Group upgraded to a supergroup"
        is MessageChatBoost -> "Chat boosted"
        is MessageContactRegistered -> "${senderNameFor(rec, message)} joined Telegram"
        is MessageVideoChatStarted -> "Video chat started"
        is MessageVideoChatEnded -> "Video chat ended"
        is MessageVideoChatScheduled -> "Video chat scheduled"
        is MessageScreenshotTaken -> "Screenshot taken"
        is MessageBotWriteAccessAllowed -> "Bot added to the chat"
        else -> null
    }

    private fun previewForContent(content: MessageContent): String =
        previewParts(content).let { (label, text) -> text.ifBlank { label } }

    /** Returns (fallback label, text) used for chat list previews and reply snippets. */
    private fun previewParts(content: MessageContent): Pair<String, String> = when (content) {
        is MessageText -> "" to flattenText(content.text.text)
        is MessagePhoto -> "Photo" to flattenText(content.caption.text)
        is MessageSticker -> "Sticker" to ""
        is MessageVideo -> "Video" to flattenText(content.caption.text)
        is MessageAnimation -> "Animation" to flattenText(content.caption.text)
        is MessageDocument -> "File" to flattenText(content.caption.text).ifBlank { content.document.fileName }
        is MessageAudio -> "Audio" to flattenText(content.caption.text).ifBlank { content.audio.title }
        is MessageVoiceNote -> "Voice message" to flattenText(content.caption.text)
        is MessagePoll -> "Poll" to flattenText(content.poll.question.text)
        is MessageLocation, is MessageVenue -> "Location" to ""
        is MessageContact -> "Contact" to ""
        is MessageDice -> "Dice" to ""
        is MessageExpiredPhoto -> "Photo expired" to ""
        is MessageExpiredVideo -> "Video expired" to ""
        is MessageExpiredVoiceNote -> "Voice message expired" to ""
        is MessageExpiredVideoNote -> "Video message expired" to ""
        is MessageUnsupported -> "Unsupported message" to ""
        else -> {
            val name = content::class.simpleName.orEmpty()
            if (isServiceLike(name)) "Service message" to "" else "Unsupported message" to ""
        }
    }

    private fun previewForMessage(rec: ChatRec, message: TdMessage, isGroup: Boolean): String {
        val content = effectiveContent(message)
        val service = serviceText(rec, message, content)
        if (service != null) return flattenText(service)
        val (label, text) = previewParts(content)
        val prefix = if (isGroup && !message.isChannelPost) {
            val name = when {
                message.isOutgoing -> "You"
                else -> senderNameFor(rec, message).substringBefore(" ").ifBlank { "User" }
            }
            "$name: "
        } else null
        return buildChatPreview(label, text, prefix)
    }

    // ---------------------------------------------------------------------------------------------
    // Profile
    // ---------------------------------------------------------------------------------------------

    private fun requestUserFull(userId: Long) {
        if (userId in requestedUserFull || userId in userFullLoaded) return
        requestedUserFull.add(userId)
        scope.launch {
            when (val result = client.getUserFullInfo(userId)) {
                is TdlResult.Success -> {
                    userBios[userId] = result.result.bio?.text?.trim().orEmpty()
                    userFullLoaded.add(userId)
                    if (userId == myId) publishMe()
                    publishOpenProfile()
                }
                is TdlResult.Failure -> {
                    requestedUserFull.remove(userId)
                    Log.w(TAG, "getUserFullInfo $userId failed: ${result.code} ${result.message}")
                }
            }
        }
    }

    private fun requestSupergroupFull(supergroupId: Long) {
        if (supergroupId in requestedSupergroupFull || supergroupId in supergroupFullLoaded) return
        requestedSupergroupFull.add(supergroupId)
        scope.launch {
            when (val result = client.getSupergroupFullInfo(supergroupId)) {
                is TdlResult.Success -> {
                    supergroupBios[supergroupId] = result.result.description.trim()
                    supergroupFullLoaded.add(supergroupId)
                    publishOpenProfile()
                }
                is TdlResult.Failure -> {
                    requestedSupergroupFull.remove(supergroupId)
                    Log.w(TAG, "getSupergroupFullInfo $supergroupId failed: ${result.code} ${result.message}")
                }
            }
        }
    }

    private fun requestBasicGroupFull(basicGroupId: Long) {
        if (basicGroupId in requestedBasicGroupFull || basicGroupId in basicGroupFullLoaded) return
        requestedBasicGroupFull.add(basicGroupId)
        scope.launch {
            when (val result = client.getBasicGroupFullInfo(basicGroupId)) {
                is TdlResult.Success -> {
                    basicGroupBios[basicGroupId] = result.result.description.trim()
                    basicGroupFullLoaded.add(basicGroupId)
                    publishOpenProfile()
                }
                is TdlResult.Failure -> {
                    requestedBasicGroupFull.remove(basicGroupId)
                    Log.w(TAG, "getBasicGroupFullInfo $basicGroupId failed: ${result.code} ${result.message}")
                }
            }
        }
    }

    private fun ensureProfileInfo(rec: ChatRec) {
        when (val type = rec.type) {
            is ChatTypePrivate -> requestUserFull(type.userId)
            is ChatTypeSupergroup -> requestSupergroupFull(type.supergroupId)
            is ChatTypeBasicGroup -> requestBasicGroupFull(type.basicGroupId)
            else -> Unit
        }
    }

    private fun statusText(user: TdUser): String = when (val status = statusOf(user)) {
        is UserStatusOnline -> "online"
        is UserStatusRecently -> "last seen recently"
        is UserStatusLastWeek -> "last seen within a week"
        is UserStatusLastMonth -> "last seen within a month"
        is UserStatusOffline -> "last seen ${formatChatListTime(status.wasOnline)}"
        else -> ""
    }

    private fun buildProfile(chatId: Long): PeerProfile? {
        val rec = chatCache[chatId] ?: return null
        val type = rec.type
        val title = when {
            rec.title.isNotBlank() -> rec.title
            type is ChatTypePrivate -> displayName(users[type.userId])
            else -> "Chat"
        }
        val avatar = bigAvatarPathForChat(rec)
        return when (type) {
            is ChatTypePrivate -> {
                val user = users[type.userId]
                PeerProfile(
                    chatId = chatId,
                    peerId = type.userId,
                    title = title.ifBlank { displayName(user) },
                    subtitle = user?.let { statusText(it) }.orEmpty(),
                    username = primaryUsername(user),
                    phone = user?.phoneNumber?.takeIf { it.isNotBlank() },
                    bio = userBios[type.userId]?.takeIf { it.isNotBlank() },
                    avatarPath = avatar,
                    isVerified = user?.verificationStatus?.isVerified == true,
                    isPremium = user?.isPremium == true,
                    isChannel = false,
                    isGroup = false,
                    isPrivate = true,
                    members = 0,
                    isLoading = type.userId !in userFullLoaded,
                )
            }
            is ChatTypeSupergroup -> {
                val supergroup = supergroups[type.supergroupId]
                PeerProfile(
                    chatId = chatId,
                    peerId = chatId,
                    title = title,
                    subtitle = formatMemberCount(supergroup?.memberCount ?: 0),
                    username = supergroup?.usernames?.activeUsernames?.firstOrNull(),
                    phone = null,
                    bio = supergroupBios[type.supergroupId]?.takeIf { it.isNotBlank() },
                    avatarPath = avatar,
                    isVerified = supergroup?.verificationStatus?.isVerified == true,
                    isPremium = false,
                    isChannel = type.isChannel,
                    isGroup = !type.isChannel,
                    isPrivate = false,
                    members = supergroup?.memberCount ?: 0,
                    isLoading = type.supergroupId !in supergroupFullLoaded,
                )
            }
            is ChatTypeBasicGroup -> {
                val basicGroup = basicGroups[type.basicGroupId]
                PeerProfile(
                    chatId = chatId,
                    peerId = chatId,
                    title = title,
                    subtitle = formatMemberCount(basicGroup?.memberCount ?: 0),
                    username = null,
                    phone = null,
                    bio = basicGroupBios[type.basicGroupId]?.takeIf { it.isNotBlank() },
                    avatarPath = avatar,
                    isVerified = false,
                    isPremium = false,
                    isChannel = false,
                    isGroup = true,
                    isPrivate = false,
                    members = basicGroup?.memberCount ?: 0,
                    isLoading = type.basicGroupId !in basicGroupFullLoaded,
                )
            }
            else -> PeerProfile(
                chatId = chatId,
                peerId = chatId,
                title = title,
                subtitle = "",
                username = null,
                phone = null,
                bio = null,
                avatarPath = avatar,
                isVerified = false,
                isPremium = false,
                isChannel = false,
                isGroup = false,
                isPrivate = false,
                members = 0,
                isLoading = false,
            )
        }
    }

    private fun publishOpenProfile() {
        val current = _profile.value ?: return
        val updated = buildProfile(current.chatId)
        if (updated != null) _profile.value = updated
    }

    companion object {
        private const val TAG = "DroidOSGram"
    }
}
