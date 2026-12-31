package com.droidosgram.app.core.model

/** Link extracted from message text for the profile's Links tab. */
data class ProfileLink(
    val url: String,
    val host: String,
    val messageId: String,
)

/** Photos and videos attached to messages, newest first. */
fun profileMedia(messages: List<Message>): List<Message> =
    messages
        .filter { (it.kind == MessageKind.Photo || it.kind == MessageKind.Video) && it.media != null }
        .sortedByDescending { it.timestamp }

/** Documents attached to messages, newest first. */
fun profileDocuments(messages: List<Message>): List<Message> =
    messages
        .filter { it.kind == MessageKind.Document && it.media != null }
        .sortedByDescending { it.timestamp }

/** Links found in message text, newest first, de-duplicated by URL. */
fun profileLinks(messages: List<Message>): List<ProfileLink> {
    val seen = mutableSetOf<String>()
    val result = mutableListOf<ProfileLink>()
    for (message in messages.sortedByDescending { it.timestamp }) {
        if (message.isService) continue
        for (url in extractUrls(message.text)) {
            if (seen.add(url)) {
                result.add(ProfileLink(url = url, host = hostOf(url), messageId = message.id))
            }
        }
    }
    return result
}

private val URL_REGEX = Regex("""https?://[^\s<>"']+""")
private val TRAILING_PUNCTUATION = charArrayOf('.', ',', ';', ':', '!', '?', ')', ']', '}')

/** Finds HTTP(S) links in plain text and trims trailing sentence punctuation. */
fun extractUrls(text: String): List<String> {
    if (text.isBlank()) return emptyList()
    return URL_REGEX.findAll(text).mapNotNull { match ->
        var url = match.value
        while (url.isNotEmpty() && url.last() in TRAILING_PUNCTUATION) {
            // Keep a closing parenthesis when it balances one inside the URL.
            if (url.last() == ')' && url.count { it == '(' } >= url.count { it == ')' }) break
            url = url.dropLast(1)
        }
        url.takeIf { it.length > "https://".length }
    }.toList()
}

/** Hostname of a URL without scheme or leading `www.`. */
fun hostOf(url: String): String {
    val withoutScheme = url.substringAfter("://", url)
    val host = withoutScheme.substringBefore('/').substringBefore('?').substringBefore('#')
    return host.removePrefix("www.")
}

/** Formats a call duration like Telegram's call list: "45 sec", "4 min 32 sec", "1 hr 5 min". */
fun formatCallDuration(totalSeconds: Int): String {
    if (totalSeconds <= 0) return ""
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return when {
        hours > 0 -> if (minutes > 0) "$hours hr $minutes min" else "$hours hr"
        minutes > 0 -> if (seconds > 0) "$minutes min $seconds sec" else "$minutes min"
        else -> "$seconds sec"
    }
}

/** Compact story timestamp ("now", "12m", "3h"). */
fun formatStoryAge(minutesAgo: Int): String = when {
    minutesAgo <= 0 -> "now"
    minutesAgo < 60 -> "${minutesAgo}m"
    else -> "${minutesAgo / 60}h"
}
