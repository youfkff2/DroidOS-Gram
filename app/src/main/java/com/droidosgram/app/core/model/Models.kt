package com.droidosgram.app.core.model

enum class ChatKind { Private, Group, Saved }

enum class MessageKind { Text, Photo, Video, Document, Voice }

enum class DeliveryState { Sending, Sent, Read, Failed }

enum class MediaKind { Photo, Video, Document, Voice }

data class MediaInfo(
    val kind: MediaKind,
    val uri: String? = null,
    val fileName: String? = null,
    val sizeBytes: Long? = null,
    val width: Int? = null,
    val height: Int? = null,
    val durationSeconds: Int? = null,
    val downloadProgress: Float? = null,
    val isDownloaded: Boolean = true,
    val remoteFileId: String? = null,
)

data class MessagePreview(
    val text: String,
    val timestamp: Long,
    val isOutgoing: Boolean,
    val kind: MessageKind = MessageKind.Text,
    val senderName: String? = null,
    val delivery: DeliveryState = DeliveryState.Read,
)

data class ReplyPreview(
    val senderName: String,
    val text: String,
    val kind: MessageKind = MessageKind.Text,
)

/** Emoji reaction chip shown on a message bubble, mirroring Telegram's reaction pills. */
data class MessageReaction(
    val emoji: String,
    val count: Int,
    val isChosen: Boolean = false,
)

/** Track shown in the translucent strip at the bottom of a profile header. */
data class ProfileMusic(
    val title: String,
    val artist: String,
)

/** Active story peer shown in the chat-list stories strip. */
data class Story(
    val id: String,
    val title: String,
    val colorIndex: Int = 0,
    val hasUnread: Boolean = true,
    val isLive: Boolean = false,
    /** Demo-only sample caption shown in the story viewer. */
    val caption: String? = null,
    /** Demo-only large emoji sticker shown in the story viewer. */
    val emoji: String? = null,
    val minutesAgo: Int = 0,
)

/** Recent call entry shown on the Calls tab (sample data in Demo Mode). */
data class CallEntry(
    val id: String,
    val chatId: String? = null,
    val title: String,
    val colorIndex: Int = 0,
    val isOutgoing: Boolean = false,
    val isVideo: Boolean = false,
    val isMissed: Boolean = false,
    val timestamp: Long,
    val durationSeconds: Int = 0,
)

data class Message(
    val id: String,
    val chatId: String,
    val senderId: String,
    val senderName: String,
    val senderColorIndex: Int = 0,
    val text: String = "",
    val timestamp: Long,
    val isOutgoing: Boolean = false,
    val delivery: DeliveryState = DeliveryState.Read,
    val kind: MessageKind = MessageKind.Text,
    val media: MediaInfo? = null,
    val replyToId: String? = null,
    val replyToPreview: ReplyPreview? = null,
    val forwardedFrom: String? = null,
    val isEdited: Boolean = false,
    val reactions: List<MessageReaction> = emptyList(),
    /** Centered service pill (joined, pinned, title changed) instead of a bubble. */
    val isService: Boolean = false,
)

data class Chat(
    val id: String,
    val title: String,
    val kind: ChatKind,
    val colorIndex: Int = 0,
    val username: String? = null,
    val phone: String? = null,
    val bio: String? = null,
    val memberCount: Int? = null,
    val isOnline: Boolean = false,
    val lastSeenText: String? = null,
    val isPinned: Boolean = false,
    val isMuted: Boolean = false,
    val isVerified: Boolean = false,
    val isBlocked: Boolean = false,
    val unreadCount: Int = 0,
    val folderIds: Set<String> = emptySet(),
    val peerId: Long = 0L,
    val lastMessage: MessagePreview? = null,
    val music: ProfileMusic? = null,
)

data class Contact(
    val id: String,
    val chatId: String,
    val firstName: String,
    val lastName: String = "",
    val username: String? = null,
    val phone: String? = null,
    val bio: String? = null,
    val colorIndex: Int = 0,
    val isOnline: Boolean = false,
    val lastSeenText: String? = null,
) {
    val fullName: String get() = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ")
    val initial: String get() = firstName.firstOrNull()?.uppercase() ?: "#"
}

data class ChatFolder(
    val id: String,
    val title: String,
)

data class MessageSearchResult(
    val chat: Chat,
    val message: Message,
)

data class UserProfile(
    val id: String = "me",
    val firstName: String,
    val lastName: String = "",
    val username: String? = null,
    val phone: String? = null,
    val bio: String? = null,
    val colorIndex: Int = 0,
    val music: ProfileMusic? = null,
) {
    val fullName: String get() = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ")
}

data class MessageSearchHit(
    val chatId: String,
    val message: Message,
)

data class ForwardTarget(
    val chatId: String,
    val title: String,
    val subtitle: String?,
    val colorIndex: Int,
)

fun Message.toPreview(): MessagePreview = MessagePreview(
    text = when (kind) {
        MessageKind.Text -> text
        MessageKind.Photo -> text.ifBlank { "Photo" }
        MessageKind.Video -> text.ifBlank { "Video" }
        MessageKind.Document -> text.ifBlank { media?.fileName ?: "Document" }
        MessageKind.Voice -> text.ifBlank { "Voice message" }
    },
    timestamp = timestamp,
    isOutgoing = isOutgoing,
    kind = kind,
    senderName = if (isOutgoing) null else senderName,
    delivery = delivery,
)

fun Message.toReplyPreview(): ReplyPreview = ReplyPreview(
    senderName = if (isOutgoing) "You" else senderName,
    text = when (kind) {
        MessageKind.Text -> text
        MessageKind.Photo -> text.ifBlank { "Photo" }
        MessageKind.Video -> text.ifBlank { "Video" }
        MessageKind.Document -> text.ifBlank { media?.fileName ?: "Document" }
        MessageKind.Voice -> text.ifBlank { "Voice message" }
    },
    kind = kind,
)

fun previewText(preview: MessagePreview): String = when {
    preview.text.isNotBlank() -> preview.text
    preview.kind == MessageKind.Photo -> "Photo"
    preview.kind == MessageKind.Video -> "Video"
    preview.kind == MessageKind.Document -> "Document"
    preview.kind == MessageKind.Voice -> "Voice message"
    else -> ""
}
