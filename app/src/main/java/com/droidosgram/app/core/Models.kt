package com.droidosgram.app.core

/** UI-facing models. TDLib DTOs never leave [TdEngine]. */

sealed interface AuthState {
    data object Starting : AuthState
    data class WaitPhone(val error: String? = null, val busy: Boolean = false) : AuthState
    data class WaitCode(val phone: String, val error: String? = null, val busy: Boolean = false) : AuthState
    data class WaitPassword(val hint: String? = null, val error: String? = null, val busy: Boolean = false) : AuthState
    data object Ready : AuthState
    data object LoggingOut : AuthState
    data object LoggedOut : AuthState
    data class Fatal(val message: String) : AuthState
}

data class Me(
    val id: Long,
    val firstName: String,
    val lastName: String,
    val username: String?,
    val phone: String?,
    val bio: String?,
    val isPremium: Boolean,
    val avatarPath: String?,
) {
    val displayName: String
        get() = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Account" }
}

enum class SpanType {
    Bold, Italic, Underline, Strike, Code, Pre, Spoiler, Quote, Link, Mention, CustomEmoji,
}

data class TextSpan(
    val start: Int,
    val end: Int,
    val type: SpanType,
    val url: String? = null,
    val emojiId: Long = 0L,
)

enum class AssetKind { Lottie, Image, Video, Unavailable }

/** A sticker/custom-emoji asset: animated TGS (Lottie), static image, or alpha WebM video. */
data class TdAsset(
    val kind: AssetKind,
    val path: String? = null,
    val emoji: String = "",
)

data class RichText(
    val text: String,
    val spans: List<TextSpan> = emptyList(),
    val emoji: Map<Long, TdAsset> = emptyMap(),
)

enum class MessageKind {
    Text, Photo, Sticker, Video, Animation, Document, Audio, Voice, Poll, Location, Contact, Service, Unsupported,
}

data class ReactionUi(
    val emoji: String,
    val count: Int,
    val chosen: Boolean = false,
    val customEmoji: TdAsset? = null,
)

data class ReplyUi(val sender: String, val text: String)

data class PollOptionUi(val text: String, val votes: Int, val percentage: Int)

data class PollUi(
    val question: String,
    val options: List<PollOptionUi>,
    val totalVoters: Int,
    val closed: Boolean,
)

data class UiMessage(
    val id: Long,
    val chatId: Long,
    val senderId: Long,
    val senderName: String,
    val senderAvatar: String? = null,
    val isOutgoing: Boolean = false,
    val isChannelPost: Boolean = false,
    val date: Int,
    val edited: Boolean = false,
    val kind: MessageKind = MessageKind.Text,
    val rich: RichText? = null,
    val mediaPath: String? = null,
    val mediaLoading: Boolean = false,
    val mediaWidth: Int = 0,
    val mediaHeight: Int = 0,
    val sticker: TdAsset? = null,
    val stickerEmoji: String = "",
    val durationSeconds: Int = 0,
    val fileName: String = "",
    val fileSizeBytes: Long = 0L,
    val poll: PollUi? = null,
    val serviceText: String = "",
    val unsupportedLabel: String = "",
    val reply: ReplyUi? = null,
    val forwardFrom: String? = null,
    val views: Int? = null,
    val reactions: List<ReactionUi> = emptyList(),
    val mediaGroupId: Long = 0L,
    val pending: Boolean = false,
    val failed: Boolean = false,
) {
    val isService: Boolean get() = kind == MessageKind.Service
    val hasCaptionOrText: Boolean get() = !rich?.text.isNullOrBlank()
}

data class ChatItem(
    val id: Long,
    val title: String,
    val preview: String,
    val time: Int,
    val avatarPath: String?,
    val isChannel: Boolean,
    val isGroup: Boolean,
    val isPrivate: Boolean,
    val isSaved: Boolean,
    val isBot: Boolean,
    val isVerified: Boolean,
    val isPremiumUser: Boolean,
    val isOnline: Boolean,
    val unreadCount: Int,
    val markedAsUnread: Boolean,
    val isMuted: Boolean,
    val isPinned: Boolean,
    val inputMode: ChatInputMode,
    val members: Int,
    val username: String?,
) {
    val hasUnread: Boolean get() = unreadCount > 0 || markedAsUnread
}

data class ConversationState(
    val chatId: Long? = null,
    val chat: ChatItem? = null,
    val messages: List<UiMessage> = emptyList(),
    val loadingInitial: Boolean = false,
    val loadingOlder: Boolean = false,
    val endReached: Boolean = false,
    val typing: String? = null,
    val loadError: String? = null,
)

data class ContactItem(
    val userId: Long,
    val name: String,
    val username: String?,
    val phone: String?,
    val avatarPath: String?,
    val isPremium: Boolean,
    val isOnline: Boolean,
)

data class PeerProfile(
    val chatId: Long,
    val peerId: Long,
    val title: String,
    val subtitle: String,
    val username: String?,
    val phone: String?,
    val bio: String?,
    val avatarPath: String?,
    val isVerified: Boolean,
    val isPremium: Boolean,
    val isChannel: Boolean,
    val isGroup: Boolean,
    val isPrivate: Boolean,
    val members: Int,
    val isLoading: Boolean = false,
)
