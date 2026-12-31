package com.droidosgram.app.ui.components

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppleEmojiTest {

    private fun keyOf(text: String): String? = AppleEmoji.canonicalKey(text, 0, text.length)

    @Test
    fun `canonical key strips variation selectors and joins sequences`() {
        assertEquals("1F62D", keyOf("\uD83D\uDE2D"))
        assertEquals("2764", keyOf("\u2764\uFE0F"))
        assertEquals("1F44D-1F3FD", keyOf("\uD83D\uDC4D\uD83C\uDFFD"))
        assertEquals("1F1FA-1F1E6", keyOf("\uD83C\uDDFA\uD83C\uDDE6"))
        assertEquals("1F468-200D-1F469-200D-1F467", keyOf("\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67"))
        assertEquals("0023-20E3", keyOf("#\uFE0F\u20E3"))
    }

    @Test
    fun `non-emoji characters are not mapped`() {
        assertEquals("0041", keyOf("A"))
        assertEquals(null, keyOf(""))
    }

    @Test
    fun `bundled emoji map covers common single, skin tone, flag and ZWJ sequences`() {
        val file = listOf(
            File("src/main/assets/apple_emoji/emoji_map.txt"),
            File("app/src/main/assets/apple_emoji/emoji_map.txt"),
        ).firstOrNull { it.exists() }
        assertTrue("emoji_map.txt not found", file != null)
        val keys = file!!.readLines().mapNotNull { line -> line.substringBefore(' ').ifEmpty { null } }.toSet()
        assertTrue(keys.size > 3000)
        for (key in listOf(
            "1F602", "1F62D", "2764", "1F44D-1F3FD", "1F1FA-1F1E6",
            "1F468-200D-1F469-200D-1F467", "1F3F3-200D-1F308", "0031-20E3",
        )) {
            assertTrue("Missing emoji key $key", key in keys)
        }
    }
}
