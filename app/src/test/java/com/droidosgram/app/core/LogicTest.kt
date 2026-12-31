package com.droidosgram.app.core

import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LogicTest {

    private val utc: ZoneId = ZoneId.of("UTC")

    private fun epoch(y: Int, m: Int, d: Int, h: Int = 0, min: Int = 0): Int =
        LocalDateTime.of(y, m, d, h, min).atZone(utc).toEpochSecond().toInt()

    // ---------------------------------------------------------------------------------------------
    // Port of Telegram-iOS ChatInterfaceStateInputPanels selection
    // ---------------------------------------------------------------------------------------------

    @Test
    fun `channel non-member always gets Join even without posting permission`() {
        val mode = computeInputMode(
            isSavedMessages = false, isPrivate = false, isSupergroup = true, isChannel = true,
            isMember = false, canSendBasicMessages = false, isBlocked = false,
        )
        assertEquals(ChatInputMode.Join, mode)
    }

    @Test
    fun `channel non-member with stale permissions never gets a composer`() {
        val mode = computeInputMode(
            isSavedMessages = false, isPrivate = false, isSupergroup = true, isChannel = true,
            isMember = false, canSendBasicMessages = true, isBlocked = false,
        )
        assertEquals(ChatInputMode.Join, mode)
    }

    @Test
    fun `regular channel member without post permission gets channel mute bar`() {
        val mode = computeInputMode(
            isSavedMessages = false, isPrivate = false, isSupergroup = true, isChannel = true,
            isMember = true, canSendBasicMessages = false, isBlocked = false,
        )
        assertEquals(ChatInputMode.ChannelBar, mode)
    }

    @Test
    fun `channel admin who can post gets the composer`() {
        val mode = computeInputMode(
            isSavedMessages = false, isPrivate = false, isSupergroup = true, isChannel = true,
            isMember = true, canSendBasicMessages = true, isBlocked = false,
        )
        assertEquals(ChatInputMode.Composer, mode)
    }

    @Test
    fun `supergroup non-member gets Join`() {
        val mode = computeInputMode(
            isSavedMessages = false, isPrivate = false, isSupergroup = true, isChannel = false,
            isMember = false, canSendBasicMessages = false, isBlocked = false,
        )
        assertEquals(ChatInputMode.Join, mode)
    }

    @Test
    fun `restricted supergroup member cannot post`() {
        val mode = computeInputMode(
            isSavedMessages = false, isPrivate = false, isSupergroup = true, isChannel = false,
            isMember = true, canSendBasicMessages = false, isBlocked = false,
        )
        assertEquals(ChatInputMode.Restricted, mode)
    }

    @Test
    fun `supergroup member with permission gets composer`() {
        val mode = computeInputMode(
            isSavedMessages = false, isPrivate = false, isSupergroup = true, isChannel = false,
            isMember = true, canSendBasicMessages = true, isBlocked = false,
        )
        assertEquals(ChatInputMode.Composer, mode)
    }

    @Test
    fun `basic group without permission is restricted`() {
        val mode = computeInputMode(
            isSavedMessages = false, isPrivate = false, isSupergroup = false, isChannel = false,
            isMember = true, canSendBasicMessages = false, isBlocked = false,
        )
        assertEquals(ChatInputMode.Restricted, mode)
    }

    @Test
    fun `private chat with blocked user shows blocked bar`() {
        val mode = computeInputMode(
            isSavedMessages = false, isPrivate = true, isSupergroup = false, isChannel = false,
            isMember = true, canSendBasicMessages = true, isBlocked = true,
        )
        assertEquals(ChatInputMode.Blocked, mode)
    }

    @Test
    fun `regular private chat and saved messages get composer`() {
        assertEquals(
            ChatInputMode.Composer,
            computeInputMode(false, true, false, false, true, true, false),
        )
        assertEquals(
            ChatInputMode.Composer,
            computeInputMode(isSavedMessages = true, isPrivate = true, isSupergroup = false, isChannel = false, isMember = true, canSendBasicMessages = true, isBlocked = false),
        )
    }

    // ---------------------------------------------------------------------------------------------
    // Mute & phone helpers
    // ---------------------------------------------------------------------------------------------

    @Test
    fun `mute state prefers chat override unless useDefaultMuteFor is set`() {
        assertTrue(isMuted(useDefaultMuteFor = false, muteFor = 60, defaultDisableNotification = false))
        assertFalse(isMuted(useDefaultMuteFor = false, muteFor = 0, defaultDisableNotification = true))
        assertTrue(isMuted(useDefaultMuteFor = true, muteFor = 0, defaultDisableNotification = true))
        assertFalse(isMuted(useDefaultMuteFor = true, muteFor = 60, defaultDisableNotification = false))
    }

    @Test
    fun `phone normalization strips formatting and requires country code digits`() {
        assertEquals("+15550101234", normalizePhone(" +1 (555) 010-1234 "))
        assertEquals("", normalizePhone("+"))
        assertTrue(isValidPhone("+1 555 010 1234"))
        assertFalse(isValidPhone("+123"))
        assertFalse(isValidPhone("  "))
    }

    // ---------------------------------------------------------------------------------------------
    // Time formatting
    // ---------------------------------------------------------------------------------------------

    @Test
    fun `chat list time covers today yesterday week month and older years`() {
        val now = epoch(2026, 3, 15, 12, 0)
        assertEquals("14:30", formatChatListTime(epoch(2026, 3, 15, 14, 30), now.toLong(), utc))
        assertEquals("Yesterday", formatChatListTime(epoch(2026, 3, 14, 23, 0), now.toLong(), utc))
        assertEquals("Thu", formatChatListTime(epoch(2026, 3, 12, 9, 0), now.toLong(), utc))
        assertEquals("Jan 10", formatChatListTime(epoch(2026, 1, 10, 9, 0), now.toLong(), utc))
        assertEquals("12/30/25", formatChatListTime(epoch(2025, 12, 30, 9, 0), now.toLong(), utc))
        assertEquals("", formatChatListTime(0, now.toLong(), utc))
    }

    @Test
    fun `day headers use Today Yesterday and locale-stable dates`() {
        val now = epoch(2026, 3, 15, 12, 0)
        assertEquals("Today", formatDayHeader(epoch(2026, 3, 15, 1, 0), now.toLong(), utc))
        assertEquals("Yesterday", formatDayHeader(epoch(2026, 3, 14, 23, 59), now.toLong(), utc))
        assertEquals("Mar 10", formatDayHeader(epoch(2026, 3, 10, 8, 0), now.toLong(), utc))
        assertEquals("Dec 30, 2025", formatDayHeader(epoch(2025, 12, 30, 8, 0), now.toLong(), utc))
    }

    @Test
    fun `message time is blank for zero and formatted otherwise`() {
        assertEquals("", formatMessageTime(0, utc))
        assertEquals("08:05", formatMessageTime(epoch(2026, 3, 15, 8, 5), utc))
    }

    // ---------------------------------------------------------------------------------------------
    // Counts and sizes
    // ---------------------------------------------------------------------------------------------

    @Test
    fun `compact counts scale with K M B`() {
        assertEquals("0", formatCompactCount(0))
        assertEquals("999", formatCompactCount(999))
        assertEquals("1K", formatCompactCount(1_000))
        assertEquals("1.5K", formatCompactCount(1_500))
        assertEquals("12.3K", formatCompactCount(12_345))
        assertEquals("1.2M", formatCompactCount(1_250_000))
        assertEquals("1B", formatCompactCount(1_000_000_000))
    }

    @Test
    fun `member count handles singular plural and zero`() {
        assertEquals("", formatMemberCount(0))
        assertEquals("1 member", formatMemberCount(1))
        assertEquals("12,345 members", formatMemberCount(12_345))
    }

    @Test
    fun `duration formats minutes and hours`() {
        assertEquals("0:00", formatDuration(0))
        assertEquals("1:05", formatDuration(65))
        assertEquals("59:59", formatDuration(3599))
        assertEquals("1:01:01", formatDuration(3661))
        assertEquals("0:00", formatDuration(-5))
    }

    @Test
    fun `file size formats bytes to terabytes`() {
        assertEquals("", formatFileSize(0))
        assertEquals("512 B", formatFileSize(512))
        assertEquals("1.5 KB", formatFileSize(1536))
        assertEquals("1.0 MB", formatFileSize(1_048_576))
        assertEquals("100 KB", formatFileSize(102_400))
        assertEquals("2.0 GB", formatFileSize(2L * 1024 * 1024 * 1024))
    }

    // ---------------------------------------------------------------------------------------------
    // Previews
    // ---------------------------------------------------------------------------------------------

    @Test
    fun `media with blank caption shows fallback exactly once`() {
        assertEquals("Photo", buildChatPreview("Photo", "", null))
        assertEquals("Sticker", buildChatPreview("Sticker", "   ", null))
    }

    @Test
    fun `caption replaces fallback and groups get a sender prefix`() {
        assertEquals("Look at this", buildChatPreview("Photo", "Look at this", null))
        assertEquals("Ann: hello world", buildChatPreview("", "  hello\nworld  ", "Ann: "))
        assertEquals("You: Photo", buildChatPreview("Photo", "", "You: "))
    }

    @Test
    fun `flattenText collapses whitespace and truncates with ellipsis`() {
        assertEquals("a b c", flattenText("a \n\t b   c"))
        val truncated = flattenText("word ".repeat(40), maxLength = 20)
        assertEquals(20, truncated.length)
        assertTrue(truncated.endsWith("…"))
    }

    // ---------------------------------------------------------------------------------------------
    // Error messages
    // ---------------------------------------------------------------------------------------------

    @Test
    fun `friendly errors translate common telegram errors and flood waits`() {
        assertTrue(friendlyTdError(429, "FLOOD_WAIT_42").contains("42 seconds"))
        assertEquals("Wrong code. Please check and try again.", friendlyTdError(400, "PHONE_CODE_INVALID"))
        assertEquals("Enter the code from the Telegram message.", friendlyTdError(400, "PHONE_CODE_EMPTY: x"))
        assertEquals("That phone number doesn't look right.", friendlyTdError(400, "PHONE_NUMBER_INVALID"))
        assertEquals("Wrong password. Please try again.", friendlyTdError(400, "PASSWORD_HASH_INVALID"))
        assertEquals("You can't send messages in this chat.", friendlyTdError(403, "CHAT_WRITE_FORBIDDEN"))
    }

    @Test
    fun `unknown errors with underscores fall back to a numeric message`() {
        assertEquals("Request failed (500)", friendlyTdError(500, "SOME_INTERNAL_ERROR"))
        assertEquals("Something went wrong", friendlyTdError(400, "Something went wrong: more details"))
    }

    @Test
    fun `typing label uses the sender name`() {
        assertEquals("Ann is typing…", typingLabel("Ann"))
    }
}
