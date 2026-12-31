package com.droidosgram.app.ui.chats

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidosgram.app.core.model.Story
import com.droidosgram.app.core.model.formatStoryAge
import com.droidosgram.app.ui.components.Avatar
import com.droidosgram.app.ui.components.HapticStyle
import com.droidosgram.app.ui.components.iosPressable
import com.droidosgram.app.ui.components.rememberIosHaptics
import com.droidosgram.app.ui.theme.IosTheme
import kotlinx.coroutines.launch

private val STORY_DURATION_MS = 5000

/** Two-stop sample gradients for Demo Mode story slides. */
@Composable
private fun storyGradient(story: Story): List<Color> {
    val colors = IosTheme.colors
    val palette = colors.avatarColors[story.colorIndex.mod(colors.avatarColors.size)]
    val start = lerp(palette[0], Color(0xFF1B1F4B), 0.18f)
    val mid = lerp(palette[1], Color(0xFF3B2E8C), 0.30f)
    val end = lerp(palette[0], Color(0xFF111528), 0.55f)
    return listOf(start, mid, end)
}

/**
 * Full-screen story viewer matching the iPhone Telegram story chrome: segmented
 * progress bars, avatar + name + age, LIVE pill, large caption, and a glass reply bar.
 * Tap the right two thirds to advance, the left third to go back, or X to close.
 */
@Composable
fun StoryViewer(
    stories: List<Story>,
    initialIndex: Int,
    onClose: () -> Unit,
    onReply: (Story) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (stories.isEmpty()) return
    var index by remember { mutableIntStateOf(initialIndex.coerceIn(0, stories.lastIndex)) }
    val story = stories[index.coerceIn(0, stories.lastIndex)]
    val progress = remember { Animatable(0f) }

    fun advance() {
        if (index >= stories.lastIndex) onClose() else index += 1
    }

    fun retreat() {
        if (index <= 0) onClose() else index -= 1
    }

    BackHandler(onBack = onClose)

    LaunchedEffect(index) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(STORY_DURATION_MS, easing = LinearEasing))
        advance()
    }

    val gradient = storyGradient(story)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(gradient))
            .pointerInput(index) {
                detectTapGestures { offset ->
                    if (offset.x < size.width / 3f) retreat() else advance()
                }
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp),
        ) {
            // Segmented progress bars.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                stories.forEachIndexed { i, _ ->
                    val fraction = when {
                        i < index -> 1f
                        i == index -> progress.value
                        else -> 0f
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(Color.White.copy(alpha = 0.30f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction)
                                .height(2.5.dp)
                                .background(Color.White),
                        )
                    }
                    if (i != stories.lastIndex) Spacer(Modifier.width(4.dp))
                }
            }

            // Story header: avatar, name, age, LIVE badge and close button.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Avatar(
                    title = story.title,
                    colorIndex = story.colorIndex,
                    size = 36.dp,
                    showOnlineDot = false,
                    ringColor = Color.Transparent,
                )
                Spacer(Modifier.width(9.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = story.title,
                            color = Color.White,
                            fontSize = 14.5.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (story.isLive) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "LIVE",
                                color = Color.White,
                                fontSize = 9.sp,
                                lineHeight = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.4.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(percent = 50))
                                    .background(Color(0xFFFF2D55))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = buildString {
                            append(formatStoryAge(story.minutesAgo))
                            append(" · Demo story")
                        },
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                        .iosPressable(
                            haptic = HapticStyle.Light,
                            pressScale = 0.9f,
                            highlightColor = Color.White.copy(alpha = 0.2f),
                            onClick = onClose,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close story",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            // Sample slide content.
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(118.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = story.emoji ?: "✦",
                        fontSize = 58.sp,
                        lineHeight = 64.sp,
                    )
                }
                if (!story.caption.isNullOrBlank()) {
                    Spacer(Modifier.height(22.dp))
                    Text(
                        text = story.caption,
                        color = Color.White,
                        fontSize = 22.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        style = androidx.compose.ui.text.TextStyle(
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.35f),
                                offset = Offset(0f, 2f),
                                blurRadius = 10f,
                            ),
                        ),
                    )
                }
            }

            // Glass reply bar and quick reaction.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val replyShape = RoundedCornerShape(percent = 50)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(replyShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(1.dp, Color.White.copy(alpha = 0.30f), replyShape)
                        .iosPressable(
                            haptic = HapticStyle.Light,
                            pressScale = 0.97f,
                            highlightColor = Color.White.copy(alpha = 0.2f),
                            onClick = { onReply(story) },
                        )
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Reply to ${story.title}…",
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                        .iosPressable(
                            haptic = HapticStyle.Light,
                            pressScale = 0.9f,
                            highlightColor = Color.White.copy(alpha = 0.2f),
                            onClick = { onReply(story) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = "React to story",
                        tint = Color.White,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
        }
    }
}
