package com.droidosgram.app.demo

import com.droidosgram.app.core.data.AuthState
import com.droidosgram.app.core.model.ChatKind
import com.droidosgram.app.core.model.DeliveryState
import com.droidosgram.app.core.model.MessageKind
import com.droidosgram.app.core.model.profileDocuments
import com.droidosgram.app.core.model.profileLinks
import com.droidosgram.app.core.model.profileMedia
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DemoChatEngineTest {

    @Test
    fun seededData_hasChatsContactsFoldersAndMessages() = runTest {
        val engine = DemoChatEngine(this)
        assertTrue(engine.chats.value.isNotEmpty())
        assertTrue(engine.contacts.value.isNotEmpty())
        assertEquals(
            listOf("all", "groups", "work", "bots", "personal", "unread"),
            engine.folders.value.map { it.id },
        )
        assertNotNull(engine.currentUser.value)
        assertEquals(AuthState.Ready, engine.authState.value)
        val chat = engine.chats.value.first { it.kind == ChatKind.Private }
        assertTrue(engine.messagesFlow(chat.id).value.isNotEmpty())
    }

    @Test
    fun sendText_marksDeliveringThenSentThenReadAndReceivesAutoReply() = runTest {
        val engine = DemoChatEngine(this)
        val chat = engine.chats.value.first { it.kind == ChatKind.Private }
        val before = engine.messagesFlow(chat.id).value.size

        assertTrue(engine.sendText(chat.id, "  Hello there  "))
        val afterSend = engine.messagesFlow(chat.id).value
        assertEquals(before + 1, afterSend.size)
        val sent = afterSend.last()
        assertEquals("Hello there", sent.text)
        assertTrue(sent.isOutgoing)
        assertEquals(DeliveryState.Sending, sent.delivery)

        advanceTimeBy(350)
        runCurrent()
        assertEquals(DeliveryState.Sent, engine.messagesFlow(chat.id).value.first { it.id == sent.id }.delivery)

        advanceUntilIdle()
        val final = engine.messagesFlow(chat.id).value
        assertEquals(DeliveryState.Read, final.first { it.id == sent.id }.delivery)
        assertEquals(before + 2, final.size)
        val reply = final.last()
        assertFalse(reply.isOutgoing)
        assertTrue(reply.text.isNotBlank())
        assertFalse(engine.typingFlow(chat.id).value)
    }

    @Test
    fun sendText_rejectsBlankAndUnknownChatAndBlockedChat() = runTest {
        val engine = DemoChatEngine(this)
        val chat = engine.chats.value.first { it.kind == ChatKind.Private }
        assertFalse(engine.sendText(chat.id, "   "))
        assertFalse(engine.sendText("missing_chat", "Hi"))
        assertTrue(engine.blockUser(chat.id, true))
        assertFalse(engine.sendText(chat.id, "Hi"))
        assertTrue(engine.blockUser(chat.id, false))
        assertTrue(engine.sendText(chat.id, "Hi again"))
    }

    @Test
    fun editDeleteAndForward_workOnSeededMessages() = runTest {
        val engine = DemoChatEngine(this)
        val chat = engine.chats.value.first { it.kind == ChatKind.Private }
        val other = engine.chats.value.first { it.kind == ChatKind.Group }
        val before = engine.messagesFlow(chat.id).value.size

        assertTrue(engine.sendText(chat.id, "Original"))
        val sent = engine.messagesFlow(chat.id).value.last()
        assertTrue(engine.editMessage(chat.id, sent.id, "Edited"))
        val edited = engine.messagesFlow(chat.id).value.first { it.id == sent.id }
        assertEquals("Edited", edited.text)
        assertTrue(edited.isEdited)

        val otherBefore = engine.messagesFlow(other.id).value.size
        assertTrue(engine.forwardMessages(chat.id, listOf(sent.id), other.id))
        val forwarded = engine.messagesFlow(other.id).value.last()
        assertEquals("Edited", forwarded.text)
        assertEquals(chat.title, forwarded.forwardedFrom)
        assertEquals(otherBefore + 1, engine.messagesFlow(other.id).value.size)

        assertTrue(engine.deleteMessage(chat.id, sent.id))
        assertEquals(before, engine.messagesFlow(chat.id).value.size)

        advanceUntilIdle()
        assertEquals(
            DeliveryState.Read,
            engine.messagesFlow(other.id).value.first { it.id == forwarded.id }.delivery,
        )
    }

    @Test
    fun sendText_withReplyCapturesReplyPreview() = runTest {
        val engine = DemoChatEngine(this)
        val chat = engine.chats.value.first { it.kind == ChatKind.Private }
        val target = engine.messagesFlow(chat.id).value.last()
        assertTrue(engine.sendText(chat.id, "Replying", target.id))
        val sent = engine.messagesFlow(chat.id).value.last()
        assertEquals(target.id, sent.replyToId)
        assertNotNull(sent.replyToPreview)
        assertEquals(target.text, sent.replyToPreview?.text)
        advanceUntilIdle()
    }

    @Test
    fun mediaPinMuteProfileAndSearch_workInDemoMode() = runTest {
        val engine = DemoChatEngine(this)
        val chat = engine.chats.value.first { it.kind == ChatKind.Private }
        assertTrue(engine.sendPhoto(chat.id, "demo://sunrise", "Sunrise"))
        assertEquals("Sunrise", engine.messagesFlow(chat.id).value.last().text)
        assertTrue(engine.sendDocument(chat.id, "content://demo/file", "notes.txt", 2048L))
        assertEquals("notes.txt", engine.messagesFlow(chat.id).value.last().media?.fileName)

        assertTrue(engine.setPinned(chat.id, true))
        assertTrue(engine.chats.value.first { it.id == chat.id }.isPinned)
        assertTrue(engine.setMuted(chat.id, true))
        assertTrue(engine.chats.value.first { it.id == chat.id }.isMuted)

        assertTrue(engine.updateProfile("Alex", "Rivera", "New bio"))
        assertEquals("Alex Rivera", engine.currentUser.value?.fullName)
        assertEquals("New bio", engine.currentUser.value?.bio)

        assertTrue(engine.searchChats(chat.title).any { it.id == chat.id })
        assertTrue(engine.searchMessages("Sunrise").any { it.chat.id == chat.id })
        advanceUntilIdle()
    }

    @Test
    fun markAsRead_clearsUnreadAndDeleteChatRemovesIt() = runTest {
        val engine = DemoChatEngine(this)
        val unread = engine.chats.value.first { it.unreadCount > 0 && it.kind != ChatKind.Saved }
        engine.markAsRead(unread.id)
        assertEquals(0, engine.chats.value.first { it.id == unread.id }.unreadCount)
        assertTrue(engine.deleteChat(unread.id))
        assertNull(engine.chats.value.firstOrNull { it.id == unread.id })
        advanceUntilIdle()
    }

    @Test
    fun seededData_hasIosStoriesCallsMusicReactionsAndServiceMessage() = runTest {
        val engine = DemoChatEngine(this)
        val stories = engine.stories.value
        assertTrue(stories.size >= 4)
        assertEquals(1, stories.count { it.isLive })
        assertTrue(stories.any { it.hasUnread } && stories.any { !it.hasUnread })
        assertTrue(stories.all { !it.caption.isNullOrBlank() })

        val calls = engine.calls.value
        assertEquals(4, calls.size)
        assertTrue(calls.any { it.isMissed })
        assertTrue(calls.any { it.isVideo })
        assertTrue(calls.all { it.title.isNotBlank() })
        assertEquals("Dance of the Knights", engine.currentUser.value?.music?.title)

        val design = engine.messagesFlow("chat_design").value
        assertTrue(design.any { it.isService })
        assertTrue(design.any { it.reactions.isNotEmpty() })
        val mia = engine.messagesFlow("chat_mia").value
        assertTrue(mia.any { it.reactions.any { reaction -> reaction.isChosen } })

        val saved = engine.messagesFlow("chat_saved").value
        val media = profileMedia(saved)
        assertTrue(media.size >= 6)
        assertTrue(media.any { it.kind == MessageKind.Video })
        assertTrue(profileDocuments(saved).any { it.media?.fileName == "trip-plan.pdf" })
        assertTrue(profileLinks(saved).any { it.host == "example.com" })
    }

    @Test
    fun logout_setsLoggedOutState() = runTest {
        val engine = DemoChatEngine(this)
        engine.logout()
        assertEquals(AuthState.LoggedOut, engine.authState.value)
        engine.reset()
        assertEquals(AuthState.Ready, engine.authState.value)
        advanceUntilIdle()
    }
}
