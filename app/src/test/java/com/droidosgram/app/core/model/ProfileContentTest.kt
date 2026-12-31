package com.droidosgram.app.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileContentTest {

    private fun message(
        id: String,
        text: String = "",
        timestamp: Long = 1_000L,
        kind: MessageKind = MessageKind.Text,
        media: MediaInfo? = null,
        isService: Boolean = false,
    ) = Message(
        id = id,
        chatId = "c1",
        senderId = "u1",
        senderName = "Alex",
        text = text,
        timestamp = timestamp,
        isOutgoing = true,
        kind = kind,
        media = media,
        isService = isService,
    )

    @Test
    fun extractUrls_findsLinksTrimsPunctuationAndKeepsBalancedParens() {
        assertEquals(
            listOf(
                "https://example.com/trails",
                "https://en.wikipedia.org/wiki/Trail_(disambiguation)",
            ),
            extractUrls(
                "Trip notes: https://example.com/trails. Also see " +
                    "(https://en.wikipedia.org/wiki/Trail_(disambiguation)), thanks!",
            ),
        )
        assertTrue(extractUrls("").isEmpty())
        assertTrue(extractUrls("no links here").isEmpty())
        assertTrue(extractUrls("http:// ").isEmpty())
    }

    @Test
    fun hostOf_stripsSchemeWwwPathAndQuery() {
        assertEquals("example.com", hostOf("https://www.example.com/trails?x=1#top"))
        assertEquals("t.me", hostOf("https://t.me/droidosgram"))
        assertEquals("localhost:8080", hostOf("http://localhost:8080/path"))
        assertEquals("sub.domain.org", hostOf("https://sub.domain.org"))
        assertEquals("example.com", hostOf("example.com/plain"))
    }

    @Test
    fun formatCallDuration_matchesTelegramWording() {
        assertEquals("", formatCallDuration(0))
        assertEquals("", formatCallDuration(-5))
        assertEquals("45 sec", formatCallDuration(45))
        assertEquals("1 min", formatCallDuration(60))
        assertEquals("1 min 12 sec", formatCallDuration(72))
        assertEquals("4 min 32 sec", formatCallDuration(272))
        assertEquals("1 hr", formatCallDuration(3600))
        assertEquals("1 hr 5 min", formatCallDuration(3900))
        assertEquals("2 hr 10 min", formatCallDuration(7800))
    }

    @Test
    fun formatStoryAge_isCompact() {
        assertEquals("now", formatStoryAge(0))
        assertEquals("now", formatStoryAge(-3))
        assertEquals("12m", formatStoryAge(12))
        assertEquals("59m", formatStoryAge(59))
        assertEquals("1h", formatStoryAge(60))
        assertEquals("5h", formatStoryAge(300))
    }

    @Test
    fun profileMedia_andDocuments_filterByKindAndSortNewestFirst() {
        val messages = listOf(
            message("photoOld", timestamp = 100, kind = MessageKind.Photo, media = MediaInfo(MediaKind.Photo)),
            message("text", text = "hi", timestamp = 500),
            message("voice", timestamp = 600, kind = MessageKind.Voice, media = MediaInfo(MediaKind.Voice)),
            message("video", timestamp = 300, kind = MessageKind.Video, media = MediaInfo(MediaKind.Video)),
            message("photoNoMedia", timestamp = 700, kind = MessageKind.Photo),
            message("doc", timestamp = 400, kind = MessageKind.Document, media = MediaInfo(MediaKind.Document, fileName = "trip-plan.pdf")),
            message("photoNew", timestamp = 200, kind = MessageKind.Photo, media = MediaInfo(MediaKind.Photo)),
        )
        assertEquals(listOf("video", "photoNew", "photoOld"), profileMedia(messages).map { it.id })
        assertEquals(listOf("doc"), profileDocuments(messages).map { it.id })
    }

    @Test
    fun profileLinks_deduplicatesSkipsServiceAndSortsNewestFirst() {
        val messages = listOf(
            message("m1", text = "old https://example.com/a", timestamp = 100),
            message("m2", text = "new https://example.com/b and https://www.example.com/b", timestamp = 300),
            message("m3", text = "https://example.com/a again https://t.me/x", timestamp = 200),
            message("m4", text = "https://service.example.com", timestamp = 400, isService = true),
        )
        val links = profileLinks(messages)
        assertEquals(
            listOf("https://example.com/b", "https://www.example.com/b", "https://example.com/a", "https://t.me/x"),
            links.map { it.url },
        )
        assertEquals(listOf("example.com", "example.com", "example.com", "t.me"), links.map { it.host })
        assertFalse(links.any { it.url.contains("service") })
    }
}
