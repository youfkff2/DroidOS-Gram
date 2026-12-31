package com.droidosgram.app.core.model

import com.droidosgram.app.core.data.matchesFolder
import com.droidosgram.app.core.data.sortedForDisplay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {

    private fun message(
        id: String,
        chatId: String = "chat",
        text: String = "hello",
        timestamp: Long = 1_000L,
        isOutgoing: Boolean = false,
        senderName: String = "Mia",
        kind: MessageKind = MessageKind.Text,
        media: MediaInfo? = null,
    ) = Message(
        id = id,
        chatId = chatId,
        senderId = "u1",
        senderName = senderName,
        text = text,
        timestamp = timestamp,
        isOutgoing = isOutgoing,
        kind = kind,
        media = media,
    )

    @Test
    fun matchesFolder_supportsAllUnreadAndCustomFolders() {
        val chat = Chat(
            id = "1",
            title = "Mia",
            kind = ChatKind.Private,
            unreadCount = 2,
            folderIds = setOf("work"),
        )
        assertTrue(chat.matchesFolder("all"))
        assertTrue(chat.matchesFolder("unread"))
        assertTrue(chat.matchesFolder("work"))
        assertFalse(chat.matchesFolder("personal"))

        val readChat = chat.copy(unreadCount = 0)
        assertFalse(readChat.matchesFolder("unread"))
    }

    @Test
    fun sortedForDisplay_putsPinnedFirstThenNewestLastMessage() {
        val old = Chat(
            id = "1",
            title = "Old",
            kind = ChatKind.Private,
            lastMessage = MessagePreview("old", timestamp = 100L, isOutgoing = false),
        )
        val pinnedOld = Chat(
            id = "2",
            title = "Pinned",
            kind = ChatKind.Private,
            isPinned = true,
            lastMessage = MessagePreview("pinned", timestamp = 50L, isOutgoing = false),
        )
        val newest = Chat(
            id = "3",
            title = "Newest",
            kind = ChatKind.Group,
            lastMessage = MessagePreview("new", timestamp = 300L, isOutgoing = true),
        )
        val empty = Chat(id = "4", title = "Empty", kind = ChatKind.Private)

        val sorted = listOf(old, newest, empty, pinnedOld).sortedForDisplay()
        assertEquals(listOf("2", "3", "1", "4"), sorted.map { it.id })
    }

    @Test
    fun toPreview_usesOutgoingFlagSenderAndKindFallbacks() {
        val incoming = message(
            id = "m1",
            text = "",
            senderName = "Mia",
            kind = MessageKind.Photo,
        ).toPreview()
        assertEquals("Photo", incoming.text)
        assertEquals("Mia", incoming.senderName)

        val outgoing = message(
            id = "m2",
            text = "Sent",
            isOutgoing = true,
            senderName = "Me",
        ).toPreview()
        assertEquals("Sent", outgoing.text)
        assertNull(outgoing.senderName)

        val doc = message(
            id = "m3",
            text = "",
            kind = MessageKind.Document,
            media = MediaInfo(kind = MediaKind.Document, fileName = "report.pdf"),
        ).toPreview()
        assertEquals("report.pdf", doc.text)

        val voice = message(id = "m4", text = "", kind = MessageKind.Voice).toPreview()
        assertEquals("Voice message", voice.text)
    }

    @Test
    fun toReplyPreview_namesOutgoingMessagesAsYou() {
        val outgoing = message(id = "m1", text = "Hi", isOutgoing = true)
        val reply = outgoing.toReplyPreview()
        assertEquals("You", reply.senderName)
        assertEquals("Hi", reply.text)

        val incoming = message(id = "m2", text = "", senderName = "Mia", kind = MessageKind.Photo)
        assertEquals("Mia", incoming.toReplyPreview().senderName)
        assertEquals("Photo", incoming.toReplyPreview().text)
    }

    @Test
    fun previewText_prefersTextThenKindFallback() {
        assertEquals(
            "Hello",
            previewText(MessagePreview("Hello", 0L, false)),
        )
        assertEquals(
            "Photo",
            previewText(MessagePreview("", 0L, false, kind = MessageKind.Photo)),
        )
        assertEquals(
            "Document",
            previewText(MessagePreview("", 0L, false, kind = MessageKind.Document)),
        )
        assertEquals(
            "Voice message",
            previewText(MessagePreview("", 0L, false, kind = MessageKind.Voice)),
        )
        assertEquals(
            "Video",
            previewText(MessagePreview("", 0L, false, kind = MessageKind.Video)),
        )
    }

    @Test
    fun fullName_joinsNonBlankParts() {
        assertEquals("Mia Chen", Contact("1", "1", "Mia", "Chen").fullName)
        assertEquals("Mia", Contact("1", "1", "Mia", "").fullName)
        assertEquals("M", Contact("1", "1", "mia").initial)
        assertEquals("#", Contact("1", "1", "").initial)
        assertEquals("Alex Morgan", UserProfile(firstName = "Alex", lastName = "Morgan").fullName)
    }
}
