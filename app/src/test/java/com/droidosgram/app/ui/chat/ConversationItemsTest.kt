package com.droidosgram.app.ui.chat

import com.droidosgram.app.core.model.Message
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversationItemsTest {

    private fun at(hour: Int, minute: Int, dayOffset: Long = 0): Long =
        LocalDate.now().plusDays(dayOffset)
            .atTime(hour, minute)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

    private fun msg(
        id: String,
        timestamp: Long,
        outgoing: Boolean = false,
        sender: String = "u1",
        isService: Boolean = false,
    ) = Message(
        id = id,
        chatId = "c1",
        senderId = sender,
        senderName = "User",
        text = "Message $id",
        timestamp = timestamp,
        isOutgoing = outgoing,
        isService = isService,
    )

    @Test
    fun emptyList_producesNoItems() {
        assertTrue(buildConversationItems(emptyList()).isEmpty())
    }

    @Test
    fun buildConversationItems_sortsByTimestampAndAddsDateHeaders() {
        val items = buildConversationItems(
            listOf(
                msg("m2", at(9, 5, dayOffset = -1)),
                msg("m1", at(9, 0)),
            ),
        )
        assertEquals(4, items.size)
        val firstHeader = items[0] as ConversationItem.DateHeader
        assertEquals("Yesterday", firstHeader.label)
        val firstBubble = items[1] as ConversationItem.Bubble
        assertEquals("m2", firstBubble.message.id)
        assertTrue(firstBubble.isFirstInGroup)
        assertTrue(firstBubble.isLastInGroup)
        val secondHeader = items[2] as ConversationItem.DateHeader
        assertEquals("Today", secondHeader.label)
        val secondBubble = items[3] as ConversationItem.Bubble
        assertEquals("m1", secondBubble.message.id)
        assertTrue(secondBubble.isFirstInGroup)
        assertTrue(secondBubble.isLastInGroup)
    }

    @Test
    fun consecutiveMessagesFromSameSenderWithinWindowAreGrouped() {
        val items = buildConversationItems(
            listOf(
                msg("m1", at(10, 0)),
                msg("m2", at(10, 2)),
                msg("m3", at(10, 4)),
            ),
        )
        val bubbles = items.filterIsInstance<ConversationItem.Bubble>()
        assertEquals(3, bubbles.size)
        assertTrue(bubbles[0].isFirstInGroup)
        assertFalse(bubbles[0].isLastInGroup)
        assertFalse(bubbles[1].isFirstInGroup)
        assertFalse(bubbles[1].isLastInGroup)
        assertFalse(bubbles[2].isFirstInGroup)
        assertTrue(bubbles[2].isLastInGroup)
    }

    @Test
    fun differentSendersOrLargeGapsStartNewGroups() {
        val items = buildConversationItems(
            listOf(
                msg("m1", at(10, 0), sender = "u1"),
                msg("m2", at(10, 1), sender = "u2"),
                msg("m3", at(10, 2), sender = "u2"),
                msg("m4", at(10, 20), sender = "u2"),
                msg("m5", at(10, 21), outgoing = true, sender = "me"),
            ),
        )
        val bubbles = items.filterIsInstance<ConversationItem.Bubble>()
        assertEquals(5, bubbles.size)
        assertTrue(bubbles[0].isFirstInGroup && bubbles[0].isLastInGroup)
        assertTrue(bubbles[1].isFirstInGroup && !bubbles[1].isLastInGroup)
        assertTrue(!bubbles[2].isFirstInGroup && bubbles[2].isLastInGroup)
        assertTrue(bubbles[3].isFirstInGroup && bubbles[3].isLastInGroup)
        assertTrue(bubbles[4].isFirstInGroup && bubbles[4].isLastInGroup)
    }

    @Test
    fun serviceMessagesSitAloneAndBreakGrouping() {
        val items = buildConversationItems(
            listOf(
                msg("m1", at(10, 0)),
                msg("m2", at(10, 1), isService = true),
                msg("m3", at(10, 2)),
            ),
        )
        val bubbles = items.filterIsInstance<ConversationItem.Bubble>()
        assertEquals(3, bubbles.size)
        assertTrue(bubbles[0].isFirstInGroup && bubbles[0].isLastInGroup)
        assertTrue(bubbles[1].isFirstInGroup && bubbles[1].isLastInGroup)
        assertTrue(bubbles[1].message.isService)
        assertTrue(bubbles[2].isFirstInGroup && bubbles[2].isLastInGroup)
    }
}
