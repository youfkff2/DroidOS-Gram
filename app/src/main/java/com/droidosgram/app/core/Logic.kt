package com.droidosgram.app.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Pure, platform-independent helpers. Everything here is covered by JVM unit tests and is
 * intentionally free of TDLib and Android dependencies.
 */

enum class ChatInputMode {
    /** A regular text composer is shown. */
    Composer,

    /** The user is not a member yet: show a Join bar (channels and public groups). */
    Join,

    /** Broadcast channel where the user is a member but can't post: show Mute/Unmute bar. */
    ChannelBar,

    /** Group where posting is not allowed for the current user. */
    Restricted,

    /** Private chat with a blocked user. */
    Blocked,
}

/**
 * Port of Telegram-iOS `ChatInterfaceStateInputPanels` selection for the bottom panel.
 *
 * Broadcast channels never show a composer unless the current user can post there as an
 * administrator (TDLib exposes that as `chat.permissions.canSendBasicMessages` together with
 * membership). Regular members see the channel subscriber panel, non-members see Join.
 */
fun computeInputMode(
    isSavedMessages: Boolean,
    isPrivate: Boolean,
    isSupergroup: Boolean,
    isChannel: Boolean,
    isMember: Boolean,
    canSendBasicMessages: Boolean,
    isBlocked: Boolean,
): ChatInputMode {
    if (isSavedMessages) return ChatInputMode.Composer
    if (isPrivate) return if (isBlocked) ChatInputMode.Blocked else ChatInputMode.Composer
    if (isSupergroup && isChannel) {
        return when {
            !isMember -> ChatInputMode.Join
            !canSendBasicMessages -> ChatInputMode.ChannelBar
            else -> ChatInputMode.Composer
        }
    }
    if (isSupergroup) {
        return when {
            !isMember -> ChatInputMode.Join
            !canSendBasicMessages -> ChatInputMode.Restricted
            else -> ChatInputMode.Composer
        }
    }
    return if (canSendBasicMessages) ChatInputMode.Composer else ChatInputMode.Restricted
}

fun isMuted(useDefaultMuteFor: Boolean, muteFor: Int, defaultDisableNotification: Boolean): Boolean =
    if (useDefaultMuteFor) defaultDisableNotification else muteFor > 0

fun normalizePhone(raw: String): String {
    val trimmed = raw.trim()
    val digits = trimmed.filter { it.isDigit() }
    if (digits.isEmpty()) return ""
    return "+$digits"
}

fun isValidPhone(raw: String): Boolean = normalizePhone(raw).count { it.isDigit() } >= 5

private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
private val WEEKDAY_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)
private val MONTH_DAY_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
private val MONTH_DAY_YEAR_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH)
private val SHORT_DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("MM/dd/yy", Locale.ENGLISH)

private fun zoned(epochSeconds: Int, zone: ZoneId) =
    Instant.ofEpochSecond(epochSeconds.toLong()).atZone(zone)

fun dayKey(epochSeconds: Int, zone: ZoneId = ZoneId.systemDefault()): LocalDate =
    zoned(epochSeconds, zone).toLocalDate()

fun formatMessageTime(epochSeconds: Int, zone: ZoneId = ZoneId.systemDefault()): String =
    if (epochSeconds <= 0) "" else zoned(epochSeconds, zone).format(TIME_FORMAT)

fun formatChatListTime(
    epochSeconds: Int,
    nowSeconds: Long = System.currentTimeMillis() / 1000,
    zone: ZoneId = ZoneId.systemDefault(),
): String {
    if (epochSeconds <= 0) return ""
    val date = dayKey(epochSeconds, zone)
    val today = dayKey(nowSeconds.toInt(), zone)
    return when {
        date == today -> zoned(epochSeconds, zone).format(TIME_FORMAT)
        date == today.minusDays(1) -> "Yesterday"
        date.isAfter(today.minusDays(7)) -> zoned(epochSeconds, zone).format(WEEKDAY_FORMAT)
        date.year == today.year -> zoned(epochSeconds, zone).format(MONTH_DAY_FORMAT)
        else -> zoned(epochSeconds, zone).format(SHORT_DATE_FORMAT)
    }
}

fun formatDayHeader(
    epochSeconds: Int,
    nowSeconds: Long = System.currentTimeMillis() / 1000,
    zone: ZoneId = ZoneId.systemDefault(),
): String {
    val date = dayKey(epochSeconds, zone)
    val today = dayKey(nowSeconds.toInt(), zone)
    return when {
        date == today -> "Today"
        date == today.minusDays(1) -> "Yesterday"
        date.year == today.year -> zoned(epochSeconds, zone).format(MONTH_DAY_FORMAT)
        else -> zoned(epochSeconds, zone).format(MONTH_DAY_YEAR_FORMAT)
    }
}

fun formatCompactCount(value: Int): String {
    if (value < 1_000) return value.toString()
    val units = listOf("K", "M", "B")
    var scaled = value.toDouble()
    var unit = -1
    while (scaled >= 1_000 && unit < units.lastIndex) {
        scaled /= 1_000
        unit++
    }
    val rounded = (Math.floor(scaled * 10) / 10)
    val text = if (rounded == Math.floor(rounded)) rounded.toInt().toString() else String.format(Locale.US, "%.1f", rounded)
    return text + units[unit]
}

fun formatMemberCount(count: Int): String =
    if (count <= 0) "" else String.format(Locale.US, "%,d %s", count, if (count == 1) "member" else "members")

fun formatDuration(totalSeconds: Int): String {
    val s = totalSeconds.coerceAtLeast(0)
    val hours = s / 3600
    val minutes = (s % 3600) / 60
    val seconds = s % 60
    return if (hours > 0) String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    else String.format(Locale.US, "%d:%02d", minutes, seconds)
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return ""
    if (bytes < 1024) return "$bytes B"
    val units = listOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var index = -1
    while (value >= 1024 && index < units.lastIndex) {
        value /= 1024
        index++
    }
    return if (value >= 100) String.format(Locale.US, "%.0f %s", value, units[index])
    else String.format(Locale.US, "%.1f %s", value, units[index])
}

/** Collapses all whitespace/newlines into single spaces and truncates with an ellipsis. */
fun flattenText(text: String, maxLength: Int = 160): String {
    val collapsed = text.replace(Regex("\\s+"), " ").trim()
    if (collapsed.length <= maxLength) return collapsed
    return collapsed.take((maxLength - 1).coerceAtLeast(1)).trimEnd() + "…"
}

/**
 * Chat-list preview line. [text] is the message/caption text (may be blank for media),
 * [kindLabel] is the fallback ("Photo", "Sticker", ...), and [senderPrefix] is set for group chats.
 * A media message with blank caption therefore renders as exactly "Photo", never "Photo  Photo".
 */
fun buildChatPreview(kindLabel: String, text: String, senderPrefix: String?, maxLength: Int = 160): String {
    val body = text.ifBlank { kindLabel }
    return flattenText(senderPrefix.orEmpty() + body, maxLength)
}

fun friendlyTdError(code: Int, message: String): String {
    val waitMatch = Regex("FLOOD_WAIT_(\\d+)").find(message)
    if (waitMatch != null) {
        return "Too many attempts. Try again in ${waitMatch.groupValues[1]} seconds."
    }
    val known = listOf(
        "PHONE_NUMBER_INVALID" to "That phone number doesn't look right.",
        "PHONE_CODE_INVALID" to "Wrong code. Please check and try again.",
        "PHONE_CODE_EXPIRED" to "The code has expired. Request a new one.",
        "PHONE_CODE_EMPTY" to "Enter the code from the Telegram message.",
        "PASSWORD_HASH_INVALID" to "Wrong password. Please try again.",
        "PHONE_NUMBER_BANNED" to "This phone number is banned from Telegram.",
        "PHONE_NUMBER_FLOOD" to "Too many attempts with this number.",
        "API_ID_INVALID" to "Invalid Telegram API credentials.",
        "API_ID_PUBLISHED_FLOOD" to "These API credentials are blocked by Telegram.",
        "AUTH_KEY_UNREGISTERED" to "Session expired. Please sign in again.",
        "USER_DEACTIVATED" to "This Telegram account is deactivated.",
        "CHAT_WRITE_FORBIDDEN" to "You can't send messages in this chat.",
        "CHAT_NOT_MODIFIED" to "Nothing changed.",
        "MESSAGE_EMPTY" to "Message is empty.",
    )
    known.firstOrNull { message.contains(it.first) }?.let { return it.second }
    val cleaned = message.substringBefore(':').trim()
    return if (cleaned.isNotEmpty() && cleaned.none { it == '_' } ) cleaned else "Request failed ($code)"
}

fun typingLabel(name: String): String = "$name is typing…"
