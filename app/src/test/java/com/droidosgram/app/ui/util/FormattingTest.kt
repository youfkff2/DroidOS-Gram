package com.droidosgram.app.ui.util

import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormattingTest {

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        LocalDateTime.of(year, month, day, hour, minute)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

    @Test
    fun formatClock_uses24HourTime() {
        val timestamp = at(2026, 12, 30, 14, 5)
        assertEquals("14:05", formatClock(timestamp))
    }

    @Test
    fun formatChatListTime_handlesTodayYesterdayThisYearAndOlder() {
        val now = at(2026, 12, 30, 12, 0)
        assertEquals("09:30", formatChatListTime(at(2026, 12, 30, 9, 30), now))
        assertEquals("Yesterday", formatChatListTime(at(2026, 12, 29, 23, 59), now))
        val earlierThisYear = formatChatListTime(at(2026, 3, 4, 8, 0), now)
        assertTrue(earlierThisYear.contains("4"))
        val lastYear = formatChatListTime(at(2025, 3, 4, 8, 0), now)
        assertTrue(lastYear.contains("25"))
    }

    @Test
    fun formatDateHeader_handlesTodayYesterdayAndOlder() {
        val now = at(2026, 12, 30, 12, 0)
        assertEquals("Today", formatDateHeader(at(2026, 12, 30, 0, 1), now))
        assertEquals("Yesterday", formatDateHeader(at(2026, 12, 29, 12, 0), now))
        assertTrue(formatDateHeader(at(2026, 12, 1, 12, 0), now).contains("2026"))
    }

    @Test
    fun formatFileSize_formatsBinaryUnits() {
        assertEquals("", formatFileSize(null))
        assertEquals("", formatFileSize(0))
        assertEquals("512 B", formatFileSize(512))
        assertEquals("1.5 KB", formatFileSize(1536))
        assertEquals("2.0 MB", formatFileSize(2L * 1024 * 1024))
        assertEquals("1.00 GB", formatFileSize(1024L * 1024 * 1024))
    }

    @Test
    fun formatLastSeen_handlesRecentAndOlderPresence() {
        val now = at(2026, 12, 30, 12, 0)
        assertEquals("last seen just now", formatLastSeen(now - 20_000, now))
        assertEquals("last seen 12 min ago", formatLastSeen(now - 12 * 60_000, now))
        assertEquals("last seen today at 09:00", formatLastSeen(at(2026, 12, 30, 9, 0), now))
        assertEquals("last seen yesterday at 22:10", formatLastSeen(at(2026, 12, 29, 22, 10), now))
        assertTrue(formatLastSeen(at(2026, 12, 20, 10, 0), now).startsWith("last seen December"))
    }

    @Test
    fun sameCalendarDay_comparesCalendarDates() {
        assertEquals(true, sameCalendarDay(at(2026, 12, 30, 0, 0), at(2026, 12, 30, 23, 59)))
        assertEquals(false, sameCalendarDay(at(2026, 12, 30, 23, 59), at(2026, 12, 31, 0, 0)))
    }
}
