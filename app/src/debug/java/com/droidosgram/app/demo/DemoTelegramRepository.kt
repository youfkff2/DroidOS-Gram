package com.droidosgram.app.demo

import com.droidosgram.app.core.data.RepositoryMode
import com.droidosgram.app.core.data.TelegramRepository
import com.droidosgram.app.core.model.Chat
import com.droidosgram.app.core.model.Contact
import com.droidosgram.app.core.model.Message
import com.droidosgram.app.core.model.MessageSearchResult
import com.droidosgram.app.core.model.UserProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.StateFlow

class DemoTelegramRepository(parentScope: CoroutineScope) : TelegramRepository {

    private val scope = CoroutineScope(parentScope.coroutineContext + SupervisorJob(parentScope.coroutineContext[kotlinx.coroutines.Job]) + Dispatchers.Main.immediate)
    private val engine = DemoChatEngine(scope)

    override val mode: RepositoryMode = RepositoryMode.Demo

    override val authState: StateFlow<com.droidosgram.app.core.data.AuthState> = engine.authState
    override val currentUser: StateFlow<UserProfile?> = engine.currentUser
    override val chats: StateFlow<List<Chat>> = engine.chats
    override val contacts: StateFlow<List<Contact>> = engine.contacts
    override val folders = engine.folders
    override val connection = engine.connection
    override val stories: StateFlow<List<com.droidosgram.app.core.model.Story>> = engine.stories
    override val calls: StateFlow<List<com.droidosgram.app.core.model.CallEntry>> = engine.calls

    override fun messages(chatId: String): StateFlow<List<Message>> = engine.messagesFlow(chatId)

    override fun typing(chatId: String): StateFlow<Boolean> = engine.typingFlow(chatId)

    override fun setActiveChat(chatId: String?) = engine.setActiveChat(chatId)

    override suspend fun sendText(chatId: String, text: String, replyToId: String?): Boolean =
        engine.sendText(chatId, text, replyToId)

    override suspend fun editMessage(chatId: String, messageId: String, text: String): Boolean =
        engine.editMessage(chatId, messageId, text)

    override suspend fun deleteMessage(chatId: String, messageId: String, forEveryone: Boolean): Boolean =
        engine.deleteMessage(chatId, messageId)

    override suspend fun forwardMessage(fromChatId: String, messageId: String, toChatId: String): Boolean =
        engine.forwardMessages(fromChatId, listOf(messageId), toChatId)

    override suspend fun forwardMessages(fromChatId: String, messageIds: List<String>, toChatId: String): Boolean =
        engine.forwardMessages(fromChatId, messageIds, toChatId)

    override suspend fun sendPhoto(chatId: String, uri: String, caption: String?): Boolean =
        engine.sendPhoto(chatId, uri, caption)

    override suspend fun sendDocument(chatId: String, uri: String, fileName: String?, sizeBytes: Long?): Boolean =
        engine.sendDocument(chatId, uri, fileName, sizeBytes)

    override suspend fun setPinned(chatId: String, pinned: Boolean): Boolean = engine.setPinned(chatId, pinned)

    override suspend fun setMuted(chatId: String, muted: Boolean): Boolean = engine.setMuted(chatId, muted)

    override suspend fun deleteChat(chatId: String): Boolean = engine.deleteChat(chatId)

    override suspend fun markAsRead(chatId: String) = engine.markAsRead(chatId)

    override suspend fun blockUser(chatId: String, blocked: Boolean): Boolean = engine.blockUser(chatId, blocked)

    override suspend fun updateProfile(firstName: String, lastName: String, bio: String): Boolean =
        engine.updateProfile(firstName, lastName, bio)

    override suspend fun createPrivateChat(contactChatId: String): String? =
        engine.chats.value.firstOrNull { it.id == contactChatId && it.kind != com.droidosgram.app.core.model.ChatKind.Saved }?.id

    override suspend fun searchChats(query: String): List<Chat> = engine.searchChats(query)

    override suspend fun searchMessages(query: String): List<MessageSearchResult> = engine.searchMessages(query)

    override suspend fun submitPhoneNumber(phoneNumber: String) = Unit

    override suspend fun submitCode(code: String) = Unit

    override suspend fun submitPassword(password: String) = Unit

    override suspend fun resetDemoData(): Boolean {
        engine.reset()
        return true
    }

    override suspend fun logout(allDevices: Boolean) {
        engine.logout()
    }

    override fun close() {
        engine.close()
        scope.cancel()
    }
}
