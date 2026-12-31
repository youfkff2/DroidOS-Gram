package com.droidosgram.app.ui.chats

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.droidosgram.app.core.MessageKind
import com.droidosgram.app.core.ReactionUi
import com.droidosgram.app.core.UiMessage
import com.droidosgram.app.core.formatCompactCount
import com.droidosgram.app.core.formatDuration
import com.droidosgram.app.core.formatFileSize
import com.droidosgram.app.core.formatMessageTime
import com.droidosgram.app.ui.components.Avatar
import com.droidosgram.app.ui.components.EmojiText
import com.droidosgram.app.ui.theme.DroidTheme
import com.droidosgram.app.ui.theme.TextStyles
import java.io.File
import kotlin.math.absoluteValue

private val SenderPalette = listOf(
    Color(0xFF32ADE6),
    Color(0xFF34C759),
    Color(0xFFFF9500),
    Color(0xFFFF375F),
    Color(0xFFAF52DE),
    Color(0xFF00A67E),
    Color(0xFF5E5CE6),
    Color(0xFFFF6482),
)

private fun senderColor(senderId: Long): Color =
    SenderPalette[(senderId.absoluteValue % SenderPalette.size).toInt()]

@Composable
fun DayPill(text: String, modifier: Modifier = Modifier) {
    val colors = DroidTheme.colors
    Box(
        modifier = modifier.fillMaxWidth().padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(colors.datePill)
                .padding(horizontal = 12.dp, vertical = 5.dp),
        ) {
            EmojiText(text = text, style = TextStyles.captionMedium, color = colors.datePillText)
        }
    }
}

@Composable
fun ServiceMessageRow(text: String) {
    val colors = DroidTheme.colors
    Box(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(colors.datePill.copy(alpha = 0.55f))
                .padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            EmojiText(text = text, style = TextStyles.footnote, color = colors.datePillText)
        }
    }
}

@Composable
fun MessageRow(
    message: UiMessage,
    isGroupChat: Boolean,
    showSenderName: Boolean,
    showAvatar: Boolean,
    onOpenMedia: (String) -> Unit,
) {
    val colors = DroidTheme.colors
    if (message.isService) {
        ServiceMessageRow(message.serviceText)
        return
    }
    val outgoing = message.isOutgoing && !message.isChannelPost
    val sideAligned = outgoing
    val bubbleShape = if (message.isChannelPost) {
        RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 20.dp)
    } else if (outgoing) {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp)
    } else {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 20.dp)
    }
    val bubbleBrush = if (outgoing) {
        Brush.linearGradient(listOf(colors.bubbleOutgoingStart, colors.bubbleOutgoingEnd))
    } else {
        Brush.linearGradient(listOf(colors.bubbleIncoming, colors.bubbleIncoming))
    }
    val bodyColor = if (outgoing) colors.bubbleOutgoingText else colors.bubbleIncomingText
    val metaColor = if (outgoing) colors.bubbleOutgoingText.copy(alpha = 0.78f) else colors.textSecondary
    val linkColor = if (outgoing) Color.White else colors.accent

    val isStickerOnly = message.kind == MessageKind.Sticker && !message.hasCaptionOrText

    val showAvatarSlot = !outgoing && isGroupChat && !message.isChannelPost
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp)) {
        val maxBubbleWidth = maxWidth * if (showAvatarSlot) 0.76f else 0.84f
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (outgoing) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Bottom,
        ) {
            if (showAvatarSlot) {
                if (showAvatar) {
                    Avatar(
                        title = message.senderName,
                        path = message.senderAvatar,
                        size = 28.dp,
                        modifier = Modifier.padding(bottom = 2.dp),
                    )
                } else {
                    Spacer(Modifier.width(28.dp))
                }
                Spacer(Modifier.width(6.dp))
            }

            Column(
                modifier = Modifier.widthIn(max = maxBubbleWidth),
                horizontalAlignment = if (sideAligned) Alignment.End else Alignment.Start,
            ) {
            if (isStickerOnly) {
                StickerBubble(message, onOpenMedia)
                MessageMetaRow(message, color = metaColor, modifier = Modifier.padding(top = 2.dp, end = 4.dp))
            } else {
                Column(
                    modifier = Modifier
                        .clip(bubbleShape)
                        .background(bubbleBrush)
                        .then(
                            if (!outgoing) Modifier.border(1.dp, colors.separator, bubbleShape) else Modifier,
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    if (message.forwardFrom != null) {
                        EmojiText(
                            text = "Forwarded from ${message.forwardFrom}",
                            style = TextStyles.caption,
                            color = linkColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    if (showSenderName && !outgoing && !message.isChannelPost) {
                        EmojiText(
                            text = message.senderName,
                            style = TextStyles.subhead.copy(fontWeight = FontWeight.SemiBold),
                            color = senderColor(message.senderId),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 2.dp),
                        )
                    }
                    if (message.reply != null) {
                        ReplyStrip(message.reply.sender, message.reply.text, outgoing, linkColor)
                        Spacer(Modifier.height(6.dp))
                    }
                    MessageBody(
                        message = message,
                        bodyColor = bodyColor,
                        linkColor = linkColor,
                        onOpenMedia = onOpenMedia,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MessageMetaRow(message, color = metaColor)
                    }
                }
            }
                if (message.reactions.isNotEmpty()) {
                    ReactionsRow(message.reactions, outgoing)
                }
            }
        }
    }
}

@Composable
private fun ReplyStrip(sender: String, text: String, outgoing: Boolean, linkColor: Color) {
    val colors = DroidTheme.colors
    val barColor = if (outgoing) Color.White else colors.accent
    val titleColor = if (outgoing) Color.White else colors.accent
    val bodyColor = if (outgoing) Color.White.copy(alpha = 0.85f) else colors.textSecondary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (outgoing) Color.Black.copy(alpha = 0.14f) else colors.accent.copy(alpha = 0.08f)),
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(36.dp)
                .background(barColor),
        )
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            EmojiText(
                text = sender,
                style = TextStyles.captionMedium,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            EmojiText(
                text = text,
                style = TextStyles.caption,
                color = bodyColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MessageMetaRow(message: UiMessage, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (message.views != null && message.views > 0) {
            Icon(
                imageVector = Icons.Rounded.Visibility,
                contentDescription = "Views",
                tint = color,
                modifier = Modifier.size(12.dp),
            )
            Text(text = formatCompactCount(message.views), style = TextStyles.caption2, color = color)
        }
        if (message.edited) {
            Text(text = "edited", style = TextStyles.caption2, color = color)
        }
        Text(
            text = formatMessageTime(message.date),
            style = TextStyles.caption2,
            color = color,
        )
        when {
            message.failed -> Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = "Not sent",
                tint = DroidTheme.colors.destructive,
                modifier = Modifier.size(13.dp),
            )
            message.pending -> Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = "Sending",
                tint = color,
                modifier = Modifier.size(13.dp),
            )
            message.isOutgoing && !message.isChannelPost -> Icon(
                imageVector = Icons.Rounded.Done,
                contentDescription = "Sent",
                tint = color,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun ReactionsRow(reactions: List<ReactionUi>, outgoing: Boolean) {
    val colors = DroidTheme.colors
    Row(
        modifier = Modifier.padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        reactions.take(6).forEach { reaction ->
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (reaction.chosen) colors.accent.copy(alpha = 0.22f) else colors.card)
                    .border(1.dp, if (reaction.chosen) colors.accent.copy(alpha = 0.5f) else colors.separator, RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val custom = reaction.customEmoji
                if (custom != null) {
                    TdAssetView(
                        asset = custom,
                        modifier = Modifier.size(17.dp),
                        fallbackText = reaction.emoji,
                        fallbackFontSize = 14.sp,
                        showFallback = false,
                    )
                } else {
                    EmojiText(text = reaction.emoji, fontSize = 16.sp)
                }
                Text(text = formatCompactCount(reaction.count), style = TextStyles.caption2, color = colors.textSecondary)
            }
        }
    }
}

@Composable
private fun StickerBubble(message: UiMessage, onOpenMedia: (String) -> Unit) {
    val colors = DroidTheme.colors
    val width = message.mediaWidth.takeIf { it > 0 } ?: 512
    val height = message.mediaHeight.takeIf { it > 0 } ?: 512
    val ratio = (width.toFloat() / height.toFloat()).coerceIn(0.55f, 1.8f)
    val size = 150.dp
    Column(horizontalAlignment = Alignment.End) {
        Box(
            modifier = Modifier
                .height(size)
                .widthIn(max = 240.dp)
                .aspectRatio(ratio)
                .then(
                    if (message.sticker?.path != null) {
                        Modifier.clickable { onOpenMedia(message.sticker.path) }
                    } else Modifier,
                ),
            contentAlignment = Alignment.Center,
        ) {
            TdAssetView(
                asset = message.sticker,
                modifier = Modifier.fillMaxWidth().aspectRatio(ratio),
                fallbackText = message.stickerEmoji,
                fallbackFontSize = 72.sp,
            )
        }
        if (message.hasCaptionOrText && message.rich != null) {
            Spacer(Modifier.height(4.dp))
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.bubbleIncoming)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                RichTextView(
                    rich = message.rich,
                    style = TextStyles.body,
                    color = colors.bubbleIncomingText,
                    linkColor = colors.accent,
                )
            }
        }
    }
}

@Composable
private fun MessageBody(
    message: UiMessage,
    bodyColor: Color,
    linkColor: Color,
    onOpenMedia: (String) -> Unit,
) {
    val colors = DroidTheme.colors
    when (message.kind) {
        MessageKind.Text -> {
            val rich = message.rich
            if (rich != null) {
                RichTextView(
                    rich = rich,
                    style = TextStyles.body,
                    color = bodyColor,
                    linkColor = linkColor,
                )
            }
        }
        MessageKind.Photo -> {
            MediaThumb(
                path = message.mediaPath,
                width = message.mediaWidth,
                height = message.mediaHeight,
                loading = message.mediaLoading,
                overlay = null,
                onClick = { message.mediaPath?.let(onOpenMedia) },
            )
            CaptionAndText(message, bodyColor, linkColor, hasMedia = true)
        }
        MessageKind.Video, MessageKind.Animation -> {
            MediaThumb(
                path = message.mediaPath,
                width = message.mediaWidth,
                height = message.mediaHeight,
                loading = message.mediaLoading,
                overlay = {
                    if (message.durationSeconds > 0) {
                        Text(
                            text = formatDuration(message.durationSeconds),
                            style = TextStyles.captionMedium,
                            color = Color.White,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.Black.copy(alpha = 0.55f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                },
                playIcon = true,
                onClick = { message.mediaPath?.let(onOpenMedia) },
            )
            CaptionAndText(message, bodyColor, linkColor, hasMedia = true)
        }
        MessageKind.Document -> {
            val rich = message.rich
            if (rich != null && rich.text.isNotBlank()) {
                RichTextView(rich, TextStyles.body, bodyColor, linkColor = linkColor)
                Spacer(Modifier.height(6.dp))
            }
            FileCard(
                icon = Icons.Rounded.InsertDriveFile,
                title = message.fileName,
                subtitle = formatFileSize(message.fileSizeBytes),
                tint = colors.accent,
                bodyColor = bodyColor,
            )
        }
        MessageKind.Audio -> {
            val rich = message.rich
            if (rich != null && rich.text.isNotBlank()) {
                RichTextView(rich, TextStyles.body, bodyColor, linkColor = linkColor)
                Spacer(Modifier.height(6.dp))
            }
            FileCard(
                icon = Icons.Rounded.PlayArrow,
                title = message.fileName,
                subtitle = listOf(
                    formatDuration(message.durationSeconds).takeIf { message.durationSeconds > 0 } ?: "",
                    formatFileSize(message.fileSizeBytes),
                ).filter { it.isNotBlank() }.joinToString(" · "),
                tint = colors.accent,
                bodyColor = bodyColor,
            )
        }
        MessageKind.Voice -> {
            FileCard(
                icon = Icons.Rounded.Mic,
                title = "Voice message",
                subtitle = formatDuration(message.durationSeconds),
                tint = colors.accent,
                bodyColor = bodyColor,
            )
        }
        MessageKind.Poll -> {
            val poll = message.poll
            if (poll != null) {
                EmojiText(
                    text = poll.question,
                    style = TextStyles.headline,
                    color = bodyColor,
                )
                Spacer(Modifier.height(6.dp))
                poll.options.forEach { option ->
                    Column(modifier = Modifier.padding(vertical = 3.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            EmojiText(
                                text = option.text,
                                style = TextStyles.callout,
                                color = bodyColor,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${option.percentage}%",
                                style = TextStyles.captionMedium,
                                color = bodyColor.copy(alpha = 0.8f),
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(bodyColor.copy(alpha = 0.18f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((option.percentage.coerceIn(0, 100)) / 100f)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (message.isOutgoing) Color.White else colors.accent),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${formatCompactCount(poll.totalVoters)} votes" + if (poll.closed) " · Final results" else "",
                    style = TextStyles.caption,
                    color = bodyColor.copy(alpha = 0.78f),
                )
            }
        }
        MessageKind.Location -> FileCard(
            icon = Icons.Rounded.LocationOn,
            title = message.unsupportedLabel.ifBlank { "Location" },
            subtitle = "Location messages can't be opened yet",
            tint = colors.accent,
            bodyColor = bodyColor,
        )
        MessageKind.Contact -> FileCard(
            icon = Icons.Rounded.Person,
            title = message.unsupportedLabel.ifBlank { "Contact" },
            subtitle = "Contact card",
            tint = colors.accent,
            bodyColor = bodyColor,
        )
        MessageKind.Unsupported -> {
            EmojiText(
                text = message.unsupportedLabel.ifBlank { "Unsupported message" },
                style = TextStyles.callout,
                color = bodyColor.copy(alpha = 0.85f),
            )
        }
        MessageKind.Sticker -> Unit
        MessageKind.Service -> Unit
    }
}

@Composable
private fun CaptionAndText(message: UiMessage, bodyColor: Color, linkColor: Color, hasMedia: Boolean) {
    val rich = message.rich
    if (rich != null && rich.text.isNotBlank()) {
        if (hasMedia) Spacer(Modifier.height(6.dp))
        RichTextView(rich = rich, style = TextStyles.body, color = bodyColor, linkColor = linkColor)
    }
}

@Composable
private fun FileCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    bodyColor: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bodyColor.copy(alpha = 0.08f))
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            EmojiText(text = title, style = TextStyles.subhead, color = bodyColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) {
                EmojiText(text = subtitle, style = TextStyles.caption, color = bodyColor.copy(alpha = 0.72f), maxLines = 1)
            }
        }
    }
}

@Composable
private fun MediaThumb(
    path: String?,
    width: Int,
    height: Int,
    loading: Boolean,
    overlay: (@Composable androidx.compose.foundation.layout.BoxScope.() -> Unit)?,
    onClick: () -> Unit,
    playIcon: Boolean = false,
) {
    val colors = DroidTheme.colors
    val ratio = if (width > 0 && height > 0) {
        (width.toFloat() / height.toFloat()).coerceIn(0.62f, 1.9f)
    } else 1.35f
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(ratio)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(listOf(colors.accent.copy(alpha = 0.28f), colors.accentSecondary.copy(alpha = 0.2f))))
            .then(if (path != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        val file = remember(path) { path?.let { File(it) } }
        if (file != null && file.exists()) {
            AsyncImage(
                model = file,
                contentDescription = "Photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(ratio),
            )
        } else if (loading) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
        } else {
            Icon(
                imageVector = Icons.Rounded.InsertDriveFile,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.size(36.dp),
            )
        }
        if (playIcon) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = Color.White, modifier = Modifier.size(28.dp))
            }
        }
        overlay?.invoke(this)
    }
}
