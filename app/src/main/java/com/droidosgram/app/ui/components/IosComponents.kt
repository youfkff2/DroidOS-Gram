package com.droidosgram.app.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.droidosgram.app.ui.theme.IosTheme
import kotlin.math.roundToInt

val LocalHapticsEnabled = staticCompositionLocalOf { true }

enum class HapticStyle { None, Tap, Light, Medium, Selection, Success }

class IosHaptics internal constructor(
    private val view: View,
    private val enabled: Boolean,
) {
    fun perform(style: HapticStyle) {
        if (!enabled || style == HapticStyle.None) return
        val constant = when (style) {
            HapticStyle.Tap -> HapticFeedbackConstants.VIRTUAL_KEY
            HapticStyle.Light -> HapticFeedbackConstants.KEYBOARD_TAP
            HapticStyle.Medium -> HapticFeedbackConstants.LONG_PRESS
            HapticStyle.Selection -> HapticFeedbackConstants.CLOCK_TICK
            HapticStyle.Success -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.LONG_PRESS
            }
            HapticStyle.None -> return
        }
        view.performHapticFeedback(constant)
    }
}

@Composable
fun rememberIosHaptics(): IosHaptics {
    val view = LocalView.current
    val enabled = LocalHapticsEnabled.current
    return remember(view, enabled) { IosHaptics(view, enabled) }
}

@Composable
fun Modifier.iosPressable(
    enabled: Boolean = true,
    haptic: HapticStyle = HapticStyle.Tap,
    pressScale: Float = 0.97f,
    highlightColor: Color = Color.Transparent,
    onClick: () -> Unit,
): Modifier {
    val haptics = rememberIosHaptics()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressScale else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 760f),
        label = "pressScale",
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .background(if (pressed && enabled) highlightColor else Color.Transparent)
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = Role.Button,
        ) {
            haptics.perform(haptic)
            onClick()
        }
}

@Composable
fun Avatar(
    title: String,
    colorIndex: Int,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    isGroup: Boolean = false,
    isSaved: Boolean = false,
    isOnline: Boolean = false,
    showOnlineDot: Boolean = false,
    ringColor: Color = IosTheme.colors.background,
) {
    val colors = IosTheme.colors
    val palette = colors.avatarColors[colorIndex.mod(colors.avatarColors.size)]
    val initials = remember(title) {
        title.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.take(2)
            .map { it.first().uppercase() }.joinToString("").ifEmpty { "#" }
    }
    val dotSize = (size.value * 0.29f).coerceIn(10f, 16f).dp
    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(palette[0], palette[1]))),
            contentAlignment = Alignment.Center,
        ) {
            when {
                isSaved -> Icon(
                    imageVector = Icons.Rounded.Bookmark,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.46f),
                )
                isGroup -> Icon(
                    imageVector = Icons.Rounded.Group,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.5f),
                )
                else -> Text(
                    text = initials,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = when {
                        size >= 64.dp -> 25.sp
                        size >= 48.dp -> 19.sp
                        size >= 36.dp -> 14.sp
                        else -> 11.sp
                    },
                    letterSpacing = 0.2.sp,
                    maxLines = 1,
                )
            }
        }
        if (showOnlineDot && isOnline) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(ringColor)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(colors.online),
            )
        }
    }
}

@Composable
fun UnreadBadge(
    count: Int,
    muted: Boolean = false,
    modifier: Modifier = Modifier,
) {
    if (count <= 0) return
    val colors = IosTheme.colors
    // Official iOS Telegram unread counter: flat blue (or grey when muted) circle.
    val badgeColor = if (muted) colors.badgeMuted else colors.accent
    Box(
        modifier = modifier
            .heightIn(min = 22.dp)
            .widthIn(min = 22.dp)
            .clip(CircleShape)
            .background(badgeColor)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (count > 99) "99+" else count.toString(),
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 16.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun IosSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = IosTheme.colors
    val haptics = rememberIosHaptics()
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 680f),
        label = "switchThumb",
    )
    val track by animateColorAsState(
        targetValue = if (checked) colors.success else colors.fillStrong,
        animationSpec = tween(180),
        label = "switchTrack",
    )
    Box(
        modifier = modifier
            .size(width = 51.dp, height = 31.dp)
            .clip(CircleShape)
            .background(track, CircleShape)
            .graphicsLayer { alpha = if (enabled) 1f else 0.55f }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                role = Role.Switch,
            ) {
                haptics.perform(HapticStyle.Selection)
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(27.dp)
                .shadow(2.dp, CircleShape, ambientColor = Color(0x40000000), spotColor = Color(0x40000000))
                .clip(CircleShape)
                .background(Color.White, CircleShape),
        )
    }
}

enum class IosButtonStyle { Primary, Secondary, Destructive, Tinted }

@Composable
fun IosButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: IosButtonStyle = IosButtonStyle.Primary,
    icon: ImageVector? = null,
    loading: Boolean = false,
) {
    val colors = IosTheme.colors
    // Official Telegram-iOS buttons: solid accent pill/rounded rect for primary
    // actions, quiet filled grey for secondary, tinted accent for tertiary.
    val shape = RoundedCornerShape(14.dp)
    val contentColor = when (style) {
        IosButtonStyle.Primary, IosButtonStyle.Destructive -> Color.White
        IosButtonStyle.Secondary, IosButtonStyle.Tinted -> colors.accent
    }
    val highlight = when (style) {
        IosButtonStyle.Secondary, IosButtonStyle.Tinted -> colors.accent.copy(alpha = 0.10f)
        else -> Color.Black.copy(alpha = 0.10f)
    }
    val fill = when (style) {
        IosButtonStyle.Primary -> colors.accent
        IosButtonStyle.Destructive -> colors.destructive
        IosButtonStyle.Secondary -> colors.fill
        IosButtonStyle.Tinted -> colors.accent.copy(alpha = if (colors.isDark) 0.22f else 0.12f)
    }
    Row(
        modifier = modifier
            .heightIn(min = 50.dp)
            .clip(shape)
            .background(fill, shape)
            .iosPressable(
                enabled = enabled && !loading,
                haptic = HapticStyle.Light,
                pressScale = 0.98f,
                highlightColor = highlight,
                onClick = onClick,
            )
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            IosSpinner(size = 20.dp, color = contentColor)
            Spacer(Modifier.width(10.dp))
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            color = contentColor.copy(alpha = if (enabled) 1f else 0.5f),
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun IosTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 5,
    minHeight: Dp = 50.dp,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Done,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.Sentences,
    onImeAction: (() -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    leadingIcon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    textSize: Int = 16,
    onFocusChanged: ((Boolean) -> Unit)? = null,
    shape: Shape = RoundedCornerShape(12.dp),
    glassTint: Color? = null,
) {
    val colors = IosTheme.colors
    val focusManager = LocalFocusManager.current
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = singleLine,
        maxLines = maxLines,
        textStyle = IosThemeTypographyField(colors.label, textSize),
        cursorBrush = SolidColor(colors.accent),
        visualTransformation = visualTransformation,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = imeAction,
            capitalization = capitalization,
        ),
        keyboardActions = KeyboardActions(
            onDone = {
                focusManager.clearFocus()
                onImeAction?.invoke()
            },
            onSend = {
                onImeAction?.invoke()
            },
            onGo = {
                focusManager.clearFocus()
                onImeAction?.invoke()
            },
            onSearch = {
                focusManager.clearFocus()
                onImeAction?.invoke()
            },
        ),
        modifier = modifier.then(
            if (onFocusChanged != null) {
                Modifier.onFocusChanged { onFocusChanged(it.isFocused) }
            } else {
                Modifier
            },
        ),
        decorationBox = { innerTextField ->
            // Glass fields (search pills) opt in via glassTint; regular form
            // fields use the native iOS filled-group look.
            val fieldModifier = if (glassTint != null) {
                Modifier.glassSurface(
                    shape = shape,
                    tint = glassTint,
                    borderTop = colors.glassBorder,
                    borderBottom = colors.glassBorderSoft,
                    glare = 0.6f,
                )
            } else {
                Modifier.background(colors.inputBackground, shape)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = minHeight)
                    .clip(shape)
                    .then(fieldModifier)
                    .padding(horizontal = 14.dp, vertical = if (singleLine) 0.dp else 12.dp),
                verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = colors.secondaryLabel,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = colors.tertiaryLabel,
                            fontSize = textSize.sp,
                            lineHeight = (textSize + 6).sp,
                            maxLines = if (singleLine) 1 else 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    innerTextField()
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
private fun IosThemeTypographyField(color: Color, size: Int) = androidx.compose.ui.text.TextStyle(
    color = color,
    fontSize = size.sp,
    lineHeight = (size + 6).sp,
    fontFamily = com.droidosgram.app.ui.theme.Inter,
    fontWeight = FontWeight.Normal,
)

@Composable
fun IosSpinner(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    color: Color = IosTheme.colors.accent,
) {
    androidx.compose.material3.CircularProgressIndicator(
        modifier = modifier.size(size),
        color = color,
        strokeWidth = 2.5.dp,
        trackColor = color.copy(alpha = 0.18f),
    )
}

@Composable
fun IosDivider(
    modifier: Modifier = Modifier,
    inset: Dp = 0.dp,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = inset)
            .height(0.5.dp)
            .background(IosTheme.colors.separator),
    )
}

@Composable
fun IosTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    subtitle: String? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val colors = IosTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(52.dp),
    ) {
        if (onBack != null) {
            GlassCircleButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 14.dp),
                size = 40.dp,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.label,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                color = colors.label,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = colors.secondaryLabel,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = trailing,
        )
    }
}

@Composable
fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text.uppercase(),
        color = IosTheme.colors.secondaryLabel,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.7.sp,
        modifier = modifier.padding(start = 20.dp, end = 16.dp, top = 22.dp, bottom = 7.dp),
    )
}

@Composable
fun GroupedCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = IosTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.card, shape),
        content = content,
    )
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
) {
    val colors = IosTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 36.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(colors.fill),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.secondaryLabel,
                modifier = Modifier.size(32.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            color = colors.label,
            fontSize = 19.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = message,
            color = colors.secondaryLabel,
            fontSize = 15.sp,
            lineHeight = 21.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun IosSheet(
    onDismiss: () -> Unit,
    showHandle: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = IosTheme.colors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        ),
    ) {
        var visible by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { visible = true }
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(120)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = if (colors.isDark) 0.55f else 0.38f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss,
                        ),
                )
            }
            AnimatedVisibility(
                visible = visible,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = spring(dampingRatio = 0.92f, stiffness = 620f),
                ),
                exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(140)),
            ) {
                val sheetShape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(sheetShape)
                        .glassSurface(
                            shape = sheetShape,
                            tint = colors.sheet.copy(alpha = 0.97f),
                            borderTop = colors.glassBorder,
                            borderBottom = Color.Transparent,
                            glare = 0.8f,
                        )
                        .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
                ) {
                    if (showHandle) {
                        Box(
                            modifier = Modifier
                                .padding(top = 9.dp, bottom = 6.dp)
                                .size(width = 38.dp, height = 5.dp)
                                .clip(CircleShape)
                                .background(colors.fillStrong.copy(alpha = 0.75f))
                                .align(Alignment.CenterHorizontally),
                        )
                    }
                    content()
                }
            }
        }
    }
}

data class SheetAction(
    val label: String,
    val icon: ImageVector? = null,
    val destructive: Boolean = false,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

@Composable
fun ActionSheet(
    onDismiss: () -> Unit,
    title: String? = null,
    message: String? = null,
    actions: List<SheetAction>,
) {
    val colors = IosTheme.colors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        var visible by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { visible = true }
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(visible = visible, enter = fadeIn(tween(160)), exit = fadeOut(tween(100))) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = if (colors.isDark) 0.55f else 0.38f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss,
                        ),
                )
            }
            AnimatedVisibility(
                visible = visible,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = spring(dampingRatio = 0.92f, stiffness = 620f),
                ),
                exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(120)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                ) {
                    val groupShape = RoundedCornerShape(22.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(20.dp, groupShape, ambientColor = colors.glassShadow, spotColor = colors.glassShadow)
                            .clip(groupShape)
                            .glassSurface(
                                shape = groupShape,
                                tint = colors.sheet.copy(alpha = 0.95f),
                                borderTop = colors.glassBorder,
                                borderBottom = colors.glassBorderSoft,
                                glare = 0.75f,
                            ),
                    ) {
                        if (title != null || message != null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                if (title != null) {
                                    Text(
                                        text = title,
                                        color = colors.secondaryLabel,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (message != null) {
                                    if (title != null) Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = message,
                                        color = colors.secondaryLabel,
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                            IosDivider()
                        }
                        actions.forEachIndexed { index, action ->
                            if (index > 0) IosDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 58.dp)
                                    .iosPressable(
                                        enabled = action.enabled,
                                        haptic = HapticStyle.Tap,
                                        pressScale = 1f,
                                        highlightColor = colors.fill,
                                        onClick = {
                                            onDismiss()
                                            action.onClick()
                                        },
                                    )
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val tint = when {
                                    action.destructive -> colors.destructive
                                    action.icon != null -> colors.accent
                                    else -> colors.accent
                                }
                                if (action.icon != null) {
                                    Icon(
                                        imageVector = action.icon,
                                        contentDescription = null,
                                        tint = tint.copy(alpha = if (action.enabled) 1f else 0.4f),
                                        modifier = Modifier.size(21.dp),
                                    )
                                    Spacer(Modifier.width(9.dp))
                                }
                                Text(
                                    text = action.label,
                                    color = (if (action.destructive) colors.destructive else colors.accent)
                                        .copy(alpha = if (action.enabled) 1f else 0.4f),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    val cancelShape = RoundedCornerShape(22.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .shadow(14.dp, cancelShape, ambientColor = colors.glassShadow, spotColor = colors.glassShadow)
                            .clip(cancelShape)
                            .glassSurface(
                                shape = cancelShape,
                                tint = colors.sheet.copy(alpha = 0.95f),
                                borderTop = colors.glassBorder,
                                borderBottom = colors.glassBorderSoft,
                                glare = 0.75f,
                            )
                            .iosPressable(
                                pressScale = 1f,
                                highlightColor = colors.fill,
                                onClick = onDismiss,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Cancel",
                            color = colors.accent,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BannerHost(
    banner: com.droidosgram.app.UiBanner?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IosTheme.colors
    AnimatedVisibility(
        visible = banner != null,
        modifier = modifier,
        enter = slideInVertically(spring(dampingRatio = 0.82f, stiffness = 500f)) { -it } + fadeIn(tween(140)),
        exit = slideOutVertically(tween(180)) { -it } + fadeOut(tween(140)),
    ) {
        val current = banner ?: return@AnimatedVisibility
        val bgTop = if (colors.isDark) Color(0xE630394A) else Color(0xE62B3446)
        val bgBottom = if (colors.isDark) Color(0xE61A1F2B) else Color(0xE6121826)
        Row(
            modifier = Modifier
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .widthIn(max = 460.dp)
                .shadow(14.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.4f), spotColor = Color.Black.copy(alpha = 0.4f))
                .clip(CircleShape)
                .glossySurface(
                    shape = CircleShape,
                    top = bgTop,
                    bottom = bgBottom,
                    glare = 0.7f,
                    rimTop = Color.White.copy(alpha = 0.30f),
                    rimBottom = Color.White.copy(alpha = 0.06f),
                )
                .iosPressable(haptic = HapticStyle.None, pressScale = 0.99f, onClick = onDismiss)
                .padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (current.isError) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = Color(0xFFFF6961),
                    modifier = Modifier.size(19.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = current.message,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 19.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun CheckRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
) {
    val colors = IosTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .iosPressable(pressScale = 1f, highlightColor = colors.fill, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(12.dp))
        }
        Text(
            text = label,
            color = colors.label,
            fontSize = 17.sp,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected",
                tint = colors.accent,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
fun SheetHeader(
    title: String,
    onClose: (() -> Unit)? = null,
    subtitle: String? = null,
) {
    val colors = IosTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 10.dp),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 52.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                color = colors.label,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = colors.secondaryLabel,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
        if (onClose != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp)
                    .size(34.dp)
                    .clip(CircleShape)
                    .glassSurface(
                        shape = CircleShape,
                        tint = colors.glassSoft,
                        borderTop = colors.glassBorder,
                        borderBottom = colors.glassBorderSoft,
                        glare = 0.7f,
                    )
                    .iosPressable(pressScale = 0.9f, highlightColor = colors.fillStrong.copy(alpha = 0.5f), onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = colors.secondaryLabel,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}


