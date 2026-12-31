package com.droidosgram.app.ui.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val zone: ZoneId get() = ZoneId.systemDefault()

private fun dateOf(timestamp: Long): LocalDate =
    Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()

fun sameCalendarDay(a: Long, b: Long): Boolean = dateOf(a) == dateOf(b)

fun formatClock(timestamp: Long): String =
    DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
        .format(Instant.ofEpochMilli(timestamp).atZone(zone))

fun formatChatListTime(timestamp: Long, now: Long = System.currentTimeMillis()): String {
    val date = dateOf(timestamp)
    val today = dateOf(now)
    val yesterday = today.minusDays(1)
    return when {
        date == today -> formatClock(timestamp)
        date == yesterday -> "Yesterday"
        date.year == today.year -> DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()).format(date)
        else -> DateTimeFormatter.ofPattern("M/d/yy", Locale.getDefault()).format(date)
    }
}

fun formatDateHeader(timestamp: Long, now: Long = System.currentTimeMillis()): String {
    val date = dateOf(timestamp)
    val today = dateOf(now)
    return when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.getDefault()).format(date)
    }
}

fun formatLastSeen(timestampMs: Long, now: Long = System.currentTimeMillis()): String {
    val diff = (now - timestampMs).coerceAtLeast(0L)
    val minutes = diff / 60_000L
    return when {
        minutes < 1 -> "last seen just now"
        minutes < 60 -> "last seen $minutes min ago"
        sameCalendarDay(timestampMs, now) -> "last seen today at ${formatClock(timestampMs)}"
        sameCalendarDay(timestampMs, now - 86_400_000L) -> "last seen yesterday at ${formatClock(timestampMs)}"
        else -> "last seen ${formatDateHeader(timestampMs, now)}"
    }
}

fun formatFileSize(bytes: Long?): String {
    if (bytes == null || bytes <= 0) return ""
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.getDefault(), "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.getDefault(), "%.1f MB", mb)
    return String.format(Locale.getDefault(), "%.2f GB", mb / 1024.0)
}
