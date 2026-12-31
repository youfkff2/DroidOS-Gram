package com.droidosgram.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.droidosgram.app.ui.theme.DroidTheme
import com.droidosgram.app.ui.theme.TextStyles
import com.droidosgram.app.ui.theme.glassSurface
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape
import java.io.File
import kotlin.math.absoluteValue

private val AvatarPalettes = listOf(
    listOf(Color(0xFF5AC8FA), Color(0xFF007AFF)),
    listOf(Color(0xFFFF9F0A), Color(0xFFFF3B30)),
    listOf(Color(0xFF30D158), Color(0xFF00A67E)),
    listOf(Color(0xFFBF5AF2), Color(0xFF5E5CE6)),
    listOf(Color(0xFFFF375F), Color(0xFFFF2D55)),
    listOf(Color(0xFF64D2FF), Color(0xFF32ADE6)),
    listOf(Color(0xFFFFD60A), Color(0xFFFF9500)),
)

fun initialsOf(title: String): String {
    val words = title.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    if (words.isEmpty()) return "?"
    val first = words.first().firstOrNull()?.uppercaseChar() ?: '?'
    val second = words.getOrNull(1)?.firstOrNull()?.uppercaseChar()
    return if (second != null && words.first().length > 0 && !words.first().startsWith("@")) "$first$second" else "$first"
}

@Composable
fun Avatar(
    title: String,
    path: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    isSaved: Boolean = false,
    isOnline: Boolean = false,
    showOnlineDot: Boolean = false,
) {
    val colors = DroidTheme.colors
    val palette = remember(title) {
        AvatarPalettes[(title.hashCode().absoluteValue) % AvatarPalettes.size]
    }
    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(Brush.linearGradient(palette)),
            contentAlignment = Alignment.Center,
        ) {
            if (isSaved) {
                Icon(
                    imageVector = Icons.Rounded.Bookmark,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.46f),
                )
            } else {
                EmojiText(
                    text = initialsOf(title),
                    style = androidx.compose.ui.text.TextStyle(
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (size.value * 0.36f).sp,
                    ),
                    maxLines = 1,
                )
            }
            if (!path.isNullOrBlank()) {
                val file = File(path)
                if (file.exists()) {
                    AsyncImage(
                        model = file,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        if (showOnlineDot && isOnline) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(size * 0.28f)
                    .clip(CircleShape)
                    .background(colors.background)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(colors.online),
            )
        }
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    busy: Boolean = false,
    icon: ImageVector? = null,
) {
    val colors = DroidTheme.colors
    val shape = RoundedCornerShape(18.dp)
    val active = enabled && !busy
    Box(
        modifier = modifier
            .height(54.dp)
            .clip(shape)
            .background(
                if (active) {
                    Brush.verticalGradient(listOf(colors.accent, colors.accent.copy(alpha = 0.85f)))
                } else {
                    Brush.verticalGradient(listOf(colors.textTertiary.copy(alpha = 0.45f), colors.textTertiary.copy(alpha = 0.4f)))
                },
            )
            .clickable(enabled = active, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (busy) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                }
                EmojiText(text = text, style = TextStyles.button, color = Color.White)
            }
        }
    }
}

@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tint: Color? = null,
    enabled: Boolean = true,
    hazeInput: HazeInput? = null,
) {
    val colors = DroidTheme.colors
    val shape = ContinuousRoundedCornerShape(18.dp)
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .height(50.dp)
            .then(
                if (hazeInput != null) {
                    Modifier.liquidGlass(
                        input = hazeInput,
                        shape = shape,
                        interactionSource = if (enabled) interaction else null,
                    )
                } else {
                    Modifier.glassSurface(shape = shape)
                },
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        val color = tint ?: colors.accent
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        EmojiText(text = text, style = TextStyles.headline, color = color)
    }
}

@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    singleLine: Boolean = true,
    leadingIcon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    onDone: (() -> Unit)? = null,
    minHeight: Dp = 54.dp,
    hazeInput: HazeInput? = null,
) {
    val colors = DroidTheme.colors
    val shape = ContinuousRoundedCornerShape(18.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        singleLine = singleLine,
        textStyle = TextStyles.body.copy(color = colors.inputText),
        cursorBrush = SolidColor(colors.accent),
        keyboardOptions = keyboardOptions,
        keyboardActions = if (onDone != null) {
            KeyboardActions(onDone = { onDone() }, onSearch = { onDone() }, onGo = { onDone() }, onSend = { onDone() })
        } else keyboardActions,
        visualTransformation = visualTransformation,
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(minHeight)
                    .then(
                        if (hazeInput != null) {
                            Modifier.liquidGlass(input = hazeInput, shape = shape)
                        } else {
                            Modifier.glassSurface(shape = shape)
                        },
                    )
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leadingIcon != null) {
                    Icon(leadingIcon, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        EmojiText(text = placeholder, style = TextStyles.body, color = colors.inputHint, maxLines = 1)
                    }
                    inner()
                }
                if (trailing != null) {
                    Spacer(Modifier.width(8.dp))
                    trailing()
                }
            }
        },
    )
}

@Composable
fun VerifiedBadge(modifier: Modifier = Modifier, size: Dp = 16.dp) {
    Icon(
        imageVector = Icons.Rounded.Verified,
        contentDescription = "Verified",
        tint = DroidTheme.colors.accent,
        modifier = modifier.size(size),
    )
}

@Composable
fun PremiumStar(modifier: Modifier = Modifier, size: Dp = 16.dp) {
    Icon(
        imageVector = Icons.Rounded.Star,
        contentDescription = "Telegram Premium",
        tint = DroidTheme.colors.starGold,
        modifier = modifier.size(size),
    )
}

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .glassSurface(shape = RoundedCornerShape(22.dp)),
    ) { content() }
}

@Composable
fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    tint: Color? = null,
    trailingText: String? = null,
    destructive: Boolean = false,
    onClick: (() -> Unit)? = null,
    showChevron: Boolean = true,
) {
    val colors = DroidTheme.colors
    val color = when {
        destructive -> colors.destructive
        tint != null -> tint
        else -> colors.accent
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(color.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            EmojiText(
                text = title,
                style = TextStyles.body,
                color = if (destructive) colors.destructive else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                EmojiText(
                    text = subtitle,
                    style = TextStyles.footnote,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailingText != null) {
            EmojiText(text = trailingText, style = TextStyles.callout, color = colors.textSecondary)
            Spacer(Modifier.width(6.dp))
        }
        if (onClick != null && showChevron) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
fun RowDivider(inset: Dp = 60.dp) {
    Box(
        modifier = Modifier
            .padding(start = inset)
            .fillMaxWidth()
            .height(1.dp)
            .background(DroidTheme.colors.separator),
    )
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    val colors = DroidTheme.colors
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(colors.accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.height(16.dp))
        EmojiText(text = title, style = TextStyles.headline, color = colors.textPrimary, textAlign = TextAlign.Center)
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            EmojiText(text = subtitle, style = TextStyles.callout, color = colors.textSecondary, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun ErrorBanner(text: String, modifier: Modifier = Modifier) {
    val colors = DroidTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.destructive.copy(alpha = 0.14f))
            .border(1.dp, colors.destructive.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 11.dp),
    ) {
        EmojiText(text = text, style = TextStyles.footnote, color = colors.destructive)
    }
}

@Composable
fun LoadingScreen(label: String = "Connecting to Telegram…") {
    val colors = DroidTheme.colors
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator(color = colors.accent, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
        Spacer(Modifier.height(14.dp))
        EmojiText(text = label, style = TextStyles.callout, color = colors.textSecondary)
    }
}
