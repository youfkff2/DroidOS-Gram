package com.droidosgram.app.core.data

import com.droidosgram.app.core.model.CallEntry
import com.droidosgram.app.core.model.Chat
import com.droidosgram.app.core.model.ChatFolder
import com.droidosgram.app.core.model.Contact
import com.droidosgram.app.core.model.Message
import com.droidosgram.app.core.model.MessageSearchResult
import com.droidosgram.app.core.model.Story
import com.droidosgram.app.core.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

enum class RepositoryMode { Demo, Real }

enum class ConnectionState { Connected, Connecting, WaitingForNetwork, Offline }

sealed interface AuthState {
    data object Initializing : AuthState
    data class WaitPhone(val error: String? = null) : AuthState
    data class WaitCode(val phone: String, val error: String? = null) : AuthState
    data class WaitPassword(val hint: String? = null, val error: String? = null) : AuthState
    data object Ready : AuthState
    data object LoggingOut : AuthState
    data object LoggedOut : AuthState
    data class Fatal(val message: String) : AuthState
}

interface TelegramRepository {
    val mode: RepositoryMode

    val authState: StateFlow<AuthState>
    val currentUser: StateFlow<UserProfile?>
    val chats: StateFlow<List<Chat>>
    val contacts: StateFlow<List<Contact>>
    val folders: StateFlow<List<ChatFolder>>
    val connection: StateFlow<ConnectionState>
    /** Active story peers for the chat-list stories strip. Empty when there are none. */
    val stories: StateFlow<List<Story>>
    /** Recent calls for the Calls tab. Empty in real mode until VoIP is wired. */
    val calls: StateFlow<List<CallEntry>>

    fun messages(chatId: String): StateFlow<List<Message>>
    fun typing(chatId: String): StateFlow<Boolean>
    fun setActiveChat(chatId: String?)

    suspend fun sendText(chatId: String, text: String, replyToId: String? = null): Boolean
    suspend fun editMessage(chatId: String, messageId: String, text: String): Boolean
    suspend fun deleteMessage(chatId: String, messageId: String, forEveryone: Boolean): Boolean
    suspend fun forwardMessage(fromChatId: String, messageId: String, toChatId: String): Boolean
    suspend fun forwardMessages(fromChatId: String, messageIds: List<String>, toChatId: String): Boolean
    suspend fun sendPhoto(chatId: String, uri: String, caption: String? = null): Boolean
    suspend fun sendDocument(chatId: String, uri: String, fileName: String? = null, sizeBytes: Long? = null): Boolean

    suspend fun setPinned(chatId: String, pinned: Boolean): Boolean
    suspend fun setMuted(chatId: String, muted: Boolean): Boolean
    suspend fun deleteChat(chatId: String): Boolean
    suspend fun markAsRead(chatId: String)
    suspend fun blockUser(chatId: String, blocked: Boolean): Boolean
    suspend fun updateProfile(firstName: String, lastName: String, bio: String): Boolean
    suspend fun createPrivateChat(contactChatId: String): String?

    suspend fun searchChats(query: String): List<Chat>
    suspend fun searchMessages(query: String): List<MessageSearchResult>

    suspend fun submitPhoneNumber(phoneNumber: String)
    suspend fun submitCode(code: String)
    suspend fun submitPassword(password: String)
    suspend fun resetDemoData(): Boolean
    suspend fun logout(allDevices: Boolean = false)

    fun close()
}

fun Chat.matchesFolder(folderId: String): Boolean = when (folderId) {
    "all" -> true
    "unread" -> unreadCount > 0
    else -> folderIds.contains(folderId)
}

fun List<Chat>.sortedForDisplay(): List<Chat> =
    sortedWith(compareByDescending<Chat> { it.isPinned }.thenByDescending { it.lastMessage?.timestamp ?: 0L })

class MessagesFlowProvider(
    private val fallback: StateFlow<List<Message>>,
) {
    private val cache = mutableMapOf<String, StateFlow<List<Message>>>()

    fun get(chatId: String, factory: (String) -> StateFlow<List<Message>>): StateFlow<List<Message>> =
        cache.getOrPut(chatId) { factory(chatId) }
}

typealias TypingFlow = Flow<Boolean>
