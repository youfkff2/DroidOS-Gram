package com.droidosgram.app.ui.chat

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Forward
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.droidosgram.app.core.model.Chat
import com.droidosgram.app.core.model.ChatKind
import com.droidosgram.app.core.model.MediaInfo
import com.droidosgram.app.core.model.MediaKind
import com.droidosgram.app.core.model.Message
import com.droidosgram.app.core.model.MessageKind
import com.droidosgram.app.core.model.MessageReaction
import com.droidosgram.app.core.model.ReplyPreview
import com.droidosgram.app.core.model.toReplyPreview
import com.droidosgram.app.ui.components.Avatar
import com.droidosgram.app.ui.components.DeliveryTicks
import com.droidosgram.app.ui.components.HapticStyle
import com.droidosgram.app.ui.components.glassSurface
import com.droidosgram.app.ui.components.glossySurface
import com.droidosgram.app.ui.components.iosPressable
import com.droidosgram.app.ui.components.rememberIosHaptics
import com.droidosgram.app.ui.theme.IosTheme
import com.droidosgram.app.ui.util.formatClock
import com.droidosgram.app.ui.util.formatDateHeader
import com.droidosgram.app.ui.util.formatFileSize
import com.droidosgram.app.ui.util.sameCalendarDay
import androidx.compose.ui.unit.Dp

sealed interface ConversationItem {
    val key: String

    data class DateHeader(val label: String, val stableKey: String) : ConversationItem {
        override val key: String = "date_$stableKey"
    }

    data class Bubble(
        val message: Message,
        val isFirstInGroup: Boolean,
        val isLastInGroup: Boolean,
    ) : ConversationItem {
        override val key: String = "msg_${message.id}"
    }
}

fun buildConversationItems(messages: List<Message>): List<ConversationItem> {
    val result = mutableListOf<ConversationItem>()
    val sorted = messages.sortedBy { it.timestamp }
    var previous: Message? = null
    var lastBubbleIndex = -1
    for (message in sorted) {
        val newDay = previous == null || !sameCalendarDay(previous.timestamp, message.timestamp)
        if (newDay) {
            result.add(
                ConversationItem.DateHeader(
                    label = formatDateHeader(message.timestamp),
                    stableKey = message.timestamp.toString(),
                ),
            )
        }
        // Service notices (joined, pinned, title changed) sit centred on their own.
        if (message.isService) {
            result.add(
                ConversationItem.Bubble(
                    message = message,
                    isFirstInGroup = true,
                    isLastInGroup = true,
                ),
            )
            lastBubbleIndex = -1
            previous = message
            continue
        }
        val gap = if (previous != null) message.timestamp - previous.timestamp else Long.MAX_VALUE
        val continues = previous != null &&
            !previous.isService &&
            !newDay &&
            previous.senderId == message.senderId &&
            previous.isOutgoing == message.isOutgoing &&
            gap in 0..GROUP_WINDOW_MS
        if (continues && lastBubbleIndex >= 0) {
            val previousBubble = result[lastBubbleIndex] as ConversationItem.Bubble
            result[lastBubbleIndex] = previousBubble.copy(isLastInGroup = false)
        }
        result.add(
            ConversationItem.Bubble(
                message = message,
                isFirstInGroup = !continues,
                isLastInGroup = true,
            ),
        )
        lastBubbleIndex = result.lastIndex
        previous = message
    }
    return result
}

/** Centred glass pill used for service messages (joined, pinned, title changed). */
@Composable
fun ConversationServicePill(message: Message) {
    val colors = IosTheme.colors
    val shape = RoundedCornerShape(percent = 50)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(shape)
                .glassSurface(
                    shape = shape,
                    tint = colors.glass,
                    borderTop = colors.glassBorder,
                    borderBottom = colors.glassBorderSoft,
                    glare = 0.5f,
                )
                .padding(horizontal = 12.dp, vertical = 5.dp),
        ) {
            Text(
                text = message.text,
                color = colors.label.copy(alpha = 0.82f),
                fontSize = 12.5.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

private const val GROUP_WINDOW_MS = 5 * 60 * 1000L

@Composable
fun ConversationDateHeader(label: String) {
    val colors = IosTheme.colors
    val shape = RoundedCornerShape(percent = 50)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(shape)
                .glassSurface(
                    shape = shape,
                    tint = colors.glass,
                    borderTop = colors.glassBorder,
                    borderBottom = colors.glassBorderSoft,
                    glare = 0.5f,
                )
                .padding(horizontal = 12.dp, vertical = 5.dp),
        ) {
            Text(
                text = label,
                color = colors.label.copy(alpha = 0.9f),
                fontSize = 12.5.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/**
 * Telegram-iOS style bubble tail: a small curved point that extends beyond the
 * bottom corner of the last bubble in a group. Drawn behind the bubble so the
 * seam is invisible; the caller must not clip the bubble's outer bounds.
 */
private fun Modifier.bubbleTail(outgoing: Boolean, color: Color): Modifier = drawBehind {
    val w = size.width
    val h = size.height
    val path = Path().apply {
        if (outgoing) {
            moveTo(w, h - 15.dp.toPx())
            quadraticTo(w + 5.dp.toPx(), h - 5.dp.toPx(), w + 7.dp.toPx(), h + 2.dp.toPx())
            quadraticTo(w + 1.dp.toPx(), h + 0.5.dp.toPx(), w - 6.dp.toPx(), h)
            lineTo(w, h)
            close()
        } else {
            moveTo(0f, h - 15.dp.toPx())
            quadraticTo(-5.dp.toPx(), h - 5.dp.toPx(), -7.dp.toPx(), h + 2.dp.toPx())
            quadraticTo(-1.dp.toPx(), h + 0.5.dp.toPx(), 6.dp.toPx(), h)
            lineTo(0f, h)
            close()
        }
    }
    drawPath(path, color)
}

@Composable
fun ConversationMessageItem(
    item: ConversationItem.Bubble,
    chat: Chat,
    onLongPress: (Message) -> Unit,
    onVoiceAction: (String) -> Unit = {},
) {
    val colors = IosTheme.colors
    val haptics = rememberIosHaptics()
    val message = item.message
    if (message.isService) {
        ConversationServicePill(message)
        return
    }
    val outgoing = message.isOutgoing
    val isGroupChat = chat.kind == ChatKind.Group

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = 10.dp,
                end = 10.dp,
                top = if (item.isFirstInGroup) 6.dp else 1.5.dp,
                bottom = if (item.isLastInGroup) 4.dp else 1.5.dp,
            ),
        horizontalArrangement = if (outgoing) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!outgoing && isGroupChat) {
            if (item.isLastInGroup) {
                Avatar(
                    title = message.senderName,
                    colorIndex = message.senderColorIndex,
                    size = 28.dp,
                    ringColor = Color.Transparent,
                )
            } else {
                Spacer(Modifier.width(28.dp))
            }
            Spacer(Modifier.width(6.dp))
        }

        val shape = RoundedCornerShape(
            topStart = 18.dp,
            topEnd = 18.dp,
            bottomStart = if (!outgoing && item.isLastInGroup) 6.dp else 18.dp,
            bottomEnd = if (outgoing && item.isLastInGroup) 6.dp else 18.dp,
        )
        val primaryText = if (outgoing) colors.bubbleOutText else colors.bubbleInText
        val secondaryText = if (outgoing) colors.bubbleOutMuted else colors.bubbleInSecondary
        val tailColor = if (outgoing) colors.bubbleOutBottom else colors.bubbleInBottom

        Column(
            modifier = Modifier.widthIn(max = 292.dp),
            horizontalAlignment = if (outgoing) Alignment.End else Alignment.Start,
        ) {
            Column(
                modifier = Modifier
                    .then(
                        if (item.isLastInGroup) {
                            Modifier.bubbleTail(outgoing = outgoing, color = tailColor)
                        } else {
                            Modifier
                        },
                    )
                    .shadow(
                        elevation = 3.dp,
                        shape = shape,
                        clip = false,
                        ambientColor = colors.glassShadow,
                        spotColor = colors.glassShadow,
                    )
                    .clip(shape)
                    .then(
                        if (outgoing) {
                            Modifier.glossySurface(
                                shape = shape,
                                top = colors.bubbleOutTop,
                                bottom = colors.bubbleOutBottom,
                                glare = 0.45f,
                                rimTop = colors.bubbleOutBorder,
                                rimBottom = colors.bubbleOutBorder.copy(alpha = colors.bubbleOutBorder.alpha * 0.3f),
                            )
                        } else {
                            Modifier.glassSurface(
                                shape = shape,
                                tint = colors.bubbleInTop,
                                tintBottom = colors.bubbleInBottom,
                                borderTop = colors.bubbleInBorder,
                                borderBottom = colors.bubbleInBorder.copy(alpha = colors.bubbleInBorder.alpha * 0.4f),
                                glare = if (colors.isDark) 0.35f else 0.25f,
                            )
                        },
                    )
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                        onLongClick = {
                            haptics.perform(HapticStyle.Medium)
                            onLongPress(message)
                        },
                    ),
            ) {
                // Media is rendered first, edge-to-edge for photos and inset for files.
                val media = message.media
                if ((message.kind == MessageKind.Photo || message.kind == MessageKind.Video) && media != null) {
                    Box(modifier = Modifier.padding(start = 4.dp, top = 4.dp, end = 4.dp)) {
                        if (message.kind == MessageKind.Video) {
                            VideoContent(
                                media = media,
                                outgoing = outgoing,
                                modifier = Modifier.width(252.dp),
                            )
                        } else {
                            PhotoContent(
                                media = media,
                                outgoing = outgoing,
                                modifier = Modifier.width(252.dp),
                            )
                        }
                    }
                    if (message.text.isBlank() && message.replyToPreview == null) {
                        Spacer(Modifier.height(2.dp))
                    }
                } else if (message.kind == MessageKind.Document && media != null) {
                    Box(modifier = Modifier.padding(start = 6.dp, top = 6.dp, end = 6.dp)) {
                        DocumentContent(media = media, outgoing = outgoing, modifier = Modifier.width(236.dp))
                    }
                } else if (message.kind == MessageKind.Voice && media != null) {
                    VoiceContent(
                        media = media,
                        outgoing = outgoing,
                        onPlay = { onVoiceAction("Voice message playback isn't available in this alpha build yet.") },
                        onTranslate = { onVoiceAction("Voice transcription isn't available in this alpha build yet.") },
                        modifier = Modifier.width(240.dp),
                    )
                }

                val hasHeaderContent = message.replyToPreview != null ||
                    message.forwardedFrom != null ||
                    (isGroupChat && !outgoing && item.isFirstInGroup && !message.senderName.isBlank())
                val hasText = message.text.isNotBlank()
                if (hasHeaderContent || hasText) {
                    Column(
                        modifier = Modifier
                            .padding(
                                start = 11.dp,
                                end = 11.dp,
                                top = if (media != null) 4.dp else 7.dp,
                            ),
                    ) {
                        if (isGroupChat && !outgoing && item.isFirstInGroup && message.senderName.isNotBlank()) {
                            val senderPalette = colors.senderNameColors
                            Text(
                                text = message.senderName,
                                color = senderPalette[message.senderColorIndex.mod(senderPalette.size)],
                                fontSize = 13.sp,
                                lineHeight = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(1.dp))
                        }
                        if (message.forwardedFrom != null) {
                            Row(
                                modifier = Modifier.padding(bottom = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Forward,
                                    contentDescription = null,
                                    tint = secondaryText,
                                    modifier = Modifier.size(13.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Forwarded from ${message.forwardedFrom}",
                                    color = secondaryText,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (message.replyToPreview != null) {
                            ReplyQuote(
                                reply = message.replyToPreview,
                                outgoing = outgoing,
                            )
                            Spacer(Modifier.height(5.dp))
                        }
                        if (hasText) {
                            Text(
                                text = message.text,
                                color = primaryText,
                                fontSize = 16.5.sp,
                                lineHeight = 21.5.sp,
                                fontWeight = FontWeight.Normal,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(
                            start = 12.dp,
                            end = 10.dp,
                            top = if (message.text.isNotBlank()) 0.dp else 2.dp,
                            bottom = 6.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (message.isEdited) {
                        Text(
                            text = "edited",
                            color = secondaryText,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            modifier = Modifier.padding(end = 4.dp),
                        )
                    }
                    Text(
                        text = formatClock(message.timestamp),
                        color = secondaryText,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                    )
                    if (outgoing) {
                        Spacer(Modifier.width(3.dp))
                        DeliveryTicks(
                            delivery = message.delivery,
                            tint = secondaryText,
                            readTint = if (colors.isDark) Color.White else colors.success,
                            size = 14.dp,
                        )
                    }
                }
                if (message.reactions.isNotEmpty()) {
                    ReactionRow(reactions = message.reactions, outgoing = outgoing)
                }
            }
        }
    }
}

/** Emoji reaction pills inside the bubble, like Telegram's glass reaction chips. */
@Composable
private fun ReactionRow(
    reactions: List<MessageReaction>,
    outgoing: Boolean,
) {
    val colors = IosTheme.colors
    Row(
        modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 1.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        reactions.take(4).forEach { reaction ->
            val shape = RoundedCornerShape(percent = 50)
            val background = when {
                reaction.isChosen && outgoing && !colors.isDark -> Color.White.copy(alpha = 0.72f)
                reaction.isChosen -> if (colors.isDark) Color.White.copy(alpha = 0.24f) else colors.accent.copy(alpha = 0.16f)
                outgoing -> if (colors.isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.55f)
                else -> if (colors.isDark) Color.White.copy(alpha = 0.12f) else colors.accent.copy(alpha = 0.10f)
            }
            val foreground = when {
                outgoing -> if (colors.isDark) Color.White else colors.accent
                else -> if (colors.isDark && reaction.isChosen) colors.accent else colors.accent
            }
            Row(
                modifier = Modifier
                    .clip(shape)
                    .background(background)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = reaction.emoji,
                    fontSize = 13.sp,
                    lineHeight = 15.sp,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (reaction.count > 999) "999+" else reaction.count.toString(),
                    color = foreground,
                    fontSize = 12.5.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun ReplyQuote(
    reply: ReplyPreview,
    outgoing: Boolean,
) {
    val colors = IosTheme.colors
    val accent = if (outgoing && colors.isDark) Color.White else colors.accent
    val secondary = if (outgoing) colors.bubbleOutMuted else colors.bubbleInSecondary
    val quoteBackground = when {
        !outgoing -> colors.accent.copy(alpha = 0.10f)
        colors.isDark -> Color.White.copy(alpha = 0.16f)
        else -> Color.Black.copy(alpha = 0.05f)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(quoteBackground)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(30.dp)
                .clip(CircleShape)
                .background(accent),
        )
        Spacer(Modifier.width(7.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = reply.senderName,
                color = accent,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (reply.kind != MessageKind.Text) {
                    Icon(
                        imageVector = when (reply.kind) {
                            MessageKind.Photo -> Icons.Rounded.Photo
                            MessageKind.Video -> Icons.Rounded.VideoLibrary
                            MessageKind.Document -> Icons.Rounded.Description
                            else -> Icons.Rounded.Photo
                        },
                        contentDescription = null,
                        tint = secondary,
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                }
                Text(
                    text = reply.text,
                    color = secondary,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PhotoContent(
    media: MediaInfo,
    outgoing: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = IosTheme.colors
    val uri = media.uri
    val shape = RoundedCornerShape(15.dp)
    Box(
        modifier = modifier
            .aspectRatio(4f / 3f)
            .clip(shape)
            .background(if (outgoing) Color.White.copy(alpha = 0.15f) else colors.fillStrong),
    ) {
        if (uri == null) {
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Photo,
                    contentDescription = "Photo",
                    tint = colors.secondaryLabel,
                    modifier = Modifier.size(34.dp),
                )
            }
        } else if (uri.startsWith("demo://")) {
            DemoPhotoArtwork(uri = uri, modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f))
        } else {
            val context = LocalContext.current
            AsyncImage(
                model = ImageRequest.Builder(context).data(uri).crossfade(true).build(),
                contentDescription = media.fileName ?: "Photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f),
            )
        }
    }
}

@Composable
private fun DocumentContent(
    media: MediaInfo,
    outgoing: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = IosTheme.colors
    val primary = if (outgoing) colors.bubbleOutText else colors.bubbleInText
    val secondary = if (outgoing) colors.bubbleOutMuted else colors.bubbleInSecondary
    val docBackground = when {
        !outgoing -> colors.fill
        colors.isDark -> Color.White.copy(alpha = 0.15f)
        else -> Color.Black.copy(alpha = 0.06f)
    }
    val iconBackground = if (outgoing && colors.isDark) Color.White.copy(alpha = 0.22f) else colors.accent
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(docBackground)
            .padding(9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(iconBackground),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Description,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = media.fileName ?: "Document",
                color = primary,
                fontSize = 14.5.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val size = formatFileSize(media.sizeBytes)
            if (size.isNotBlank()) {
                Spacer(Modifier.height(1.dp))
                Text(
                    text = size,
                    color = secondary,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                )
            }
        }
    }
}

/**
 * Voice message bubble: accent play button, waveform bars, duration and a
 * translate shortcut, mirroring Telegram's compact voice bubble. Playback and
 * transcription are not wired in this alpha, so both controls explain that
 * through the conversation banner instead of pretending to work.
 */
@Composable
private fun VoiceContent(
    media: MediaInfo,
    outgoing: Boolean,
    onPlay: () -> Unit,
    onTranslate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IosTheme.colors
    val secondary = if (outgoing) colors.bubbleOutMuted else colors.bubbleInSecondary
    val wave = if (outgoing && colors.isDark) Color(0xFFB7DBFF) else colors.accent
    val playBackground = if (outgoing && colors.isDark) Color.White.copy(alpha = 0.94f) else colors.accent
    val playTint = if (outgoing && colors.isDark) colors.bubbleOutBottom else Color.White
    val translateBackground = when {
        outgoing && colors.isDark -> Color.White.copy(alpha = 0.16f)
        outgoing -> colors.accent.copy(alpha = 0.12f)
        else -> colors.accent.copy(alpha = 0.12f)
    }
    val duration = media.durationSeconds ?: 0
    Row(
        modifier = modifier.padding(start = 8.dp, top = 6.dp, end = 8.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(playBackground)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onPlay,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Play voice message",
                tint = playTint,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(9.dp))
        Column(modifier = Modifier.weight(1f)) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp),
            ) {
                val pattern = floatArrayOf(
                    0.34f, 0.56f, 0.82f, 0.46f, 0.94f, 0.62f, 0.30f, 0.72f, 1.00f,
                    0.52f, 0.40f, 0.86f, 0.66f, 0.26f, 0.90f, 0.58f, 0.76f, 1.00f,
                    0.42f, 0.64f, 0.32f, 0.80f, 0.50f, 0.96f, 0.46f, 0.68f, 0.36f,
                )
                val step = size.width / pattern.size
                val barWidth = (step * 0.55f).coerceAtLeast(2.dp.toPx())
                val playedBars = pattern.size / 3
                pattern.forEachIndexed { index, amplitude ->
                    val barHeight = (size.height * amplitude).coerceAtLeast(3.dp.toPx())
                    drawRoundRect(
                        color = if (index < playedBars) wave else wave.copy(alpha = 0.42f),
                        topLeft = Offset(
                            x = index * step + (step - barWidth) / 2f,
                            y = (size.height - barHeight) / 2f,
                        ),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                    )
                }
            }
            if (duration > 0) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "%d:%02d".format(duration / 60, duration % 60),
                    color = secondary,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(translateBackground)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onTranslate,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Translate,
                contentDescription = "Translate voice message",
                tint = wave,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

/**
 * Video bubble media: cover art with a centred glass play button and a duration
 * badge in the corner, matching Telegram's compact video bubbles.
 */
@Composable
private fun VideoContent(
    media: MediaInfo,
    outgoing: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = IosTheme.colors
    val uri = media.uri
    val shape = RoundedCornerShape(15.dp)
    Box(
        modifier = modifier
            .aspectRatio(4f / 3f)
            .clip(shape)
            .background(if (outgoing) Color.White.copy(alpha = 0.15f) else colors.fillStrong),
    ) {
        if (uri == null) {
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f))
        } else if (uri.startsWith("demo://")) {
            DemoPhotoArtwork(uri = uri, modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f), cornerRadius = 0.dp)
        } else {
            val context = LocalContext.current
            AsyncImage(
                model = ImageRequest.Builder(context).data(uri).crossfade(true).build(),
                contentDescription = media.fileName ?: "Video",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f),
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(46.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.36f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Play video",
                tint = Color.White,
                modifier = Modifier.size(28.dp),
            )
        }
        val duration = media.durationSeconds
        if (duration != null && duration > 0) {
            val label = "%d:%02d".format(duration / 60, duration % 60)
            Text(
                text = label,
                color = Color.White,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(7.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(Color.Black.copy(alpha = 0.42f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}

private data class DemoArtPalette(
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val blobWarm: Color,
    val blobCool: Color,
    val card1: Color,
    val card2: Color,
    val dotA: Color,
    val dotB: Color,
    val card3: Color,
    val chip1: Color,
    val chip2: Color,
)

private val DemoArtPalettes = listOf(
    DemoArtPalette(
        bgTop = Color(0xFFFFE7D4), bgMid = Color(0xFFE3E4FF), bgBottom = Color(0xFFB8D0FF),
        blobWarm = Color(0xFFFFC18B), blobCool = Color(0xFF7FB3FF),
        card1 = Color(0xFF0A84FF), card2 = Color(0xFFFFB38A), dotA = Color(0xFFFF7A59), dotB = Color(0xFFFFE0C2),
        card3 = Color(0xFF63D7B5), chip1 = Color(0xFF3A5BFF), chip2 = Color(0xFFFFD75E),
    ),
    DemoArtPalette(
        bgTop = Color(0xFFD7F3EA), bgMid = Color(0xFFCDE7F7), bgBottom = Color(0xFFA6C8F0),
        blobWarm = Color(0xFFFFD9A0), blobCool = Color(0xFF7EE0C6),
        card1 = Color(0xFF12B886), card2 = Color(0xFFFFD166), dotA = Color(0xFFFB8500), dotB = Color(0xFFFFF0C9),
        card3 = Color(0xFF7C9CFF), chip1 = Color(0xFF0E9F6E), chip2 = Color(0xFFFF9F9F),
    ),
    DemoArtPalette(
        bgTop = Color(0xFFFFE1EA), bgMid = Color(0xFFEBDCFB), bgBottom = Color(0xFFC6B8F5),
        blobWarm = Color(0xFFFFB4C8), blobCool = Color(0xFFB79CFF),
        card1 = Color(0xFFEC4899), card2 = Color(0xFF60A5FA), dotA = Color(0xFF2563EB), dotB = Color(0xFFDBEAFE),
        card3 = Color(0xFFFFB454), chip1 = Color(0xFF9333EA), chip2 = Color(0xFF34D399),
    ),
    DemoArtPalette(
        bgTop = Color(0xFFFFF3CC), bgMid = Color(0xFFFCE0C6), bgBottom = Color(0xFFF6C5B6),
        blobWarm = Color(0xFFFFD27A), blobCool = Color(0xFFF49C8E),
        card1 = Color(0xFFF97316), card2 = Color(0xFF0EA5E9), dotA = Color(0xFF0C4A6E), dotB = Color(0xFFE0F2FE),
        card3 = Color(0xFF8B5CF6), chip1 = Color(0xFFE11D48), chip2 = Color(0xFFFDE047),
    ),
    DemoArtPalette(
        bgTop = Color(0xFFDCEBFF), bgMid = Color(0xFFD6E1FB), bgBottom = Color(0xFFC4D3F5),
        blobWarm = Color(0xFFFFD6A5), blobCool = Color(0xFF8FB8FF),
        card1 = Color(0xFF6366F1), card2 = Color(0xFFF472B6), dotA = Color(0xFFBE185D), dotB = Color(0xFFFCE7F3),
        card3 = Color(0xFF22C55E), chip1 = Color(0xFF0F766E), chip2 = Color(0xFFFFC857),
    ),
    DemoArtPalette(
        bgTop = Color(0xFFE5F4D8), bgMid = Color(0xFFD5ECD9), bgBottom = Color(0xFFB6DDD0),
        blobWarm = Color(0xFFFFD98E), blobCool = Color(0xFF7CC9A7),
        card1 = Color(0xFF16A34A), card2 = Color(0xFFFB923C), dotA = Color(0xFFC2410C), dotB = Color(0xFFFFEDD5),
        card3 = Color(0xFF38BDF8), chip1 = Color(0xFF7C3AED), chip2 = Color(0xFFFDE68A),
    ),
)

@Composable
internal fun DemoPhotoArtwork(
    uri: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 15.dp,
) {
    val trail = uri.contains("trail", ignoreCase = true) || uri.contains("video", ignoreCase = true)
    val artIndex = Regex("""[?&]i=(\d+)""").find(uri)?.groupValues?.get(1)?.toIntOrNull() ?: 0
    // Each `?i=N` picks a different color story so demo media grids don't look cloned.
    val palette = DemoArtPalettes[Math.floorMod(artIndex, DemoArtPalettes.size)]
    val mirrored = (artIndex / DemoArtPalettes.size) % 2 == 1
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(0xFFDBEAFE))
            .then(if (mirrored) Modifier.graphicsLayer { scaleX = -1f } else Modifier)
            .drawBehind {
        val w = size.width
        val h = size.height
        if (trail) {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF7DB9F5), Color(0xFFCBE7FF), Color(0xFFFFEFD2))))
            drawCircle(Color(0xFFFFD36E), radius = w * 0.115f, center = Offset(w * 0.73f, h * 0.26f))
            drawCircle(Color(0xFFFFE7A8).copy(alpha = 0.55f), radius = w * 0.18f, center = Offset(w * 0.73f, h * 0.26f))

            val back = Path().apply {
                moveTo(0f, h * 0.74f)
                lineTo(w * 0.20f, h * 0.46f)
                lineTo(w * 0.34f, h * 0.62f)
                lineTo(w * 0.58f, h * 0.32f)
                lineTo(w * 0.82f, h * 0.60f)
                lineTo(w, h * 0.50f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(back, Color(0xFF6F8FCB))

            // Snow caps on the two main peaks.
            val capOne = Path().apply {
                moveTo(w * 0.58f, h * 0.32f)
                lineTo(w * 0.66f, h * 0.415f)
                lineTo(w * 0.60f, h * 0.40f)
                lineTo(w * 0.56f, h * 0.435f)
                lineTo(w * 0.515f, h * 0.405f)
                close()
            }
            drawPath(capOne, Color(0xFFF7FBFF))
            val capTwo = Path().apply {
                moveTo(w * 0.20f, h * 0.46f)
                lineTo(w * 0.26f, h * 0.53f)
                lineTo(w * 0.21f, h * 0.515f)
                lineTo(w * 0.175f, h * 0.54f)
                lineTo(w * 0.145f, h * 0.51f)
                close()
            }
            drawPath(capTwo, Color(0xFFEAF3FF))

            val front = Path().apply {
                moveTo(0f, h * 0.86f)
                lineTo(w * 0.18f, h * 0.68f)
                lineTo(w * 0.36f, h * 0.80f)
                lineTo(w * 0.56f, h * 0.61f)
                lineTo(w * 0.80f, h * 0.82f)
                lineTo(w, h * 0.72f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(front, Color(0xFF2F5D8C))

            val foreground = Path().apply {
                moveTo(0f, h * 0.94f)
                lineTo(w * 0.26f, h * 0.83f)
                lineTo(w * 0.50f, h * 0.92f)
                lineTo(w * 0.78f, h * 0.84f)
                lineTo(w, h * 0.90f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(foreground, Color(0xFF1D3E63))

            val trailPath = Path().apply {
                moveTo(w * 0.16f, h)
                cubicTo(w * 0.34f, h * 0.90f, w * 0.22f, h * 0.82f, w * 0.48f, h * 0.78f)
                cubicTo(w * 0.66f, h * 0.75f, w * 0.60f, h * 0.68f, w * 0.72f, h * 0.62f)
            }
            drawPath(
                path = trailPath,
                color = Color(0xFFF8E7C2).copy(alpha = 0.88f),
                style = Stroke(
                    width = 5.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 13f), 0f),
                ),
            )

            // Tiny pines along the lower ridge.
            val pineColor = Color(0xFF143253)
            listOf(0.08f, 0.13f, 0.88f, 0.93f).forEachIndexed { index, x ->
                val baseY = h * (0.875f + if (index % 2 == 0) 0f else 0.02f)
                val treeH = h * 0.075f
                val treeW = w * 0.028f
                val pine = Path().apply {
                    moveTo(w * x, baseY - treeH)
                    lineTo(w * x + treeW, baseY)
                    lineTo(w * x - treeW, baseY)
                    close()
                }
                drawPath(pine, pineColor)
            }
        } else {
            drawRect(Brush.verticalGradient(listOf(palette.bgTop, palette.bgMid, palette.bgBottom)))
            drawCircle(palette.blobWarm.copy(alpha = 0.85f), radius = w * 0.30f, center = Offset(w * 0.86f, h * 0.16f))
            drawCircle(palette.blobCool.copy(alpha = 0.5f), radius = w * 0.36f, center = Offset(w * 0.06f, h * 0.92f))

            val radius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
            val smallRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())

            // Swatch card 1 — blue.
            drawRoundRect(
                color = Color.White.copy(alpha = 0.9f),
                topLeft = Offset(w * 0.07f, h * 0.28f),
                size = Size(w * 0.35f, h * 0.46f),
                cornerRadius = radius,
            )
            drawRoundRect(
                color = palette.card1,
                topLeft = Offset(w * 0.11f, h * 0.33f),
                size = Size(w * 0.27f, h * 0.19f),
                cornerRadius = smallRadius,
            )
            drawRoundRect(
                color = Color(0xFFB7C6DD),
                topLeft = Offset(w * 0.11f, h * 0.58f),
                size = Size(w * 0.20f, 5.dp.toPx()),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            )
            drawRoundRect(
                color = Color(0xFFD7E0EE),
                topLeft = Offset(w * 0.11f, h * 0.65f),
                size = Size(w * 0.15f, 5.dp.toPx()),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            )

            // Swatch card 2 — warm accent.
            drawRoundRect(
                color = Color.White.copy(alpha = 0.9f),
                topLeft = Offset(w * 0.36f, h * 0.18f),
                size = Size(w * 0.34f, h * 0.48f),
                cornerRadius = radius,
            )
            drawRoundRect(
                color = palette.card2,
                topLeft = Offset(w * 0.40f, h * 0.23f),
                size = Size(w * 0.26f, h * 0.21f),
                cornerRadius = smallRadius,
            )
            drawCircle(palette.dotA, radius = w * 0.045f, center = Offset(w * 0.46f, h * 0.34f))
            drawCircle(palette.dotB, radius = w * 0.035f, center = Offset(w * 0.54f, h * 0.31f))
            drawRoundRect(
                color = Color(0xFFB7C6DD),
                topLeft = Offset(w * 0.40f, h * 0.52f),
                size = Size(w * 0.19f, 5.dp.toPx()),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            )
            drawRoundRect(
                color = Color(0xFFD7E0EE),
                topLeft = Offset(w * 0.40f, h * 0.59f),
                size = Size(w * 0.13f, 5.dp.toPx()),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            )

            // Swatch card 3 — mint.
            drawRoundRect(
                color = Color.White.copy(alpha = 0.9f),
                topLeft = Offset(w * 0.66f, h * 0.40f),
                size = Size(w * 0.28f, h * 0.42f),
                cornerRadius = radius,
            )
            drawRoundRect(
                color = palette.card3,
                topLeft = Offset(w * 0.70f, h * 0.45f),
                size = Size(w * 0.20f, h * 0.16f),
                cornerRadius = smallRadius,
            )
            drawRoundRect(
                color = Color(0xFFB7C6DD),
                topLeft = Offset(w * 0.70f, h * 0.67f),
                size = Size(w * 0.15f, 5.dp.toPx()),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            )

            // A subtle floating color chip.
            drawRoundRect(
                color = palette.chip1.copy(alpha = 0.9f),
                topLeft = Offset(w * 0.10f, h * 0.78f),
                size = Size(w * 0.22f, h * 0.07f),
                cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx()),
            )
            drawRoundRect(
                color = palette.chip2,
                topLeft = Offset(w * 0.62f, h * 0.22f),
                size = Size(w * 0.14f, h * 0.055f),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
            )
        }
    },
    )
}

@Composable
fun ConversationTypingIndicator(chat: Chat) {
    val colors = IosTheme.colors
    val transition = rememberInfiniteTransition(label = "typingIndicator")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        if (chat.kind == ChatKind.Group) {
            Avatar(
                title = chat.title,
                colorIndex = chat.colorIndex,
                size = 28.dp,
                isGroup = true,
                ringColor = Color.Transparent,
            )
            Spacer(Modifier.width(6.dp))
        }
        val typingShape = RoundedCornerShape(
            topStart = 18.dp,
            topEnd = 18.dp,
            bottomStart = 6.dp,
            bottomEnd = 18.dp,
        )
        Box(
            modifier = Modifier
                .shadow(3.dp, typingShape, ambientColor = colors.glassShadow, spotColor = colors.glassShadow)
                .clip(typingShape)
                .glassSurface(
                    shape = typingShape,
                    tint = colors.bubbleInTop,
                    tintBottom = colors.bubbleInBottom,
                    borderTop = colors.bubbleInBorder,
                    borderBottom = colors.bubbleInBorder.copy(alpha = colors.bubbleInBorder.alpha * 0.4f),
                    glare = if (colors.isDark) 0.35f else 0.25f,
                )
                .padding(horizontal = 14.dp, vertical = 13.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(3) { index ->
                    val alpha by transition.animateFloat(
                        initialValue = 0.28f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 560, delayMillis = index * 170),
                            repeatMode = RepeatMode.Reverse,
                        ),
                        label = "typingDot$index",
                    )
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .graphicsLayer { this.alpha = alpha }
                            .clip(CircleShape)
                            .background(colors.secondaryLabel),
                    )
                }
            }
        }
    }
}
