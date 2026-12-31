package com.droidosgram.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidosgram.app.ui.theme.IosTheme

/**
 * Shared building blocks for the Telegram-iOS 2026 Liquid Glass visual language:
 * floating frosted pills and circles on a plain canvas, plus compact centred
 * navigation bars. Everything uses translucent fills and gradients so older
 * Android versions (API 26+) render identically to newer ones.
 */

@Composable
fun Modifier.tgGlass(
    shape: Shape,
    strong: Boolean = false,
    elevated: Boolean = true,
    elevation: Dp = if (IosTheme.colors.isDark) 6.dp else 5.dp,
): Modifier {
    val colors = IosTheme.colors
    var modifier = this
    if (elevated) {
        modifier = modifier.shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = colors.glassShadow,
            spotColor = colors.glassShadow,
        )
    }
    return modifier
        .clip(shape)
        .glassSurface(
            shape = shape,
            tint = if (strong) colors.glassStrong else colors.glass,
            borderTop = colors.glassBorder,
            borderBottom = colors.glassBorderSoft,
            glare = 0.7f,
        )
}

/** Text pill like iOS Telegram's "Edit" / "Sort" / "Cancel" top-bar controls. */
@Composable
fun GlassPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    contentColor: Color = IosTheme.colors.label,
    fontSize: TextUnit = 15.sp,
    fontWeight: FontWeight = FontWeight.SemiBold,
    height: Dp = 40.dp,
    horizontalPadding: Dp = 14.dp,
) {
    val shape = RoundedCornerShape(percent = 50)
    val colors = IosTheme.colors
    Row(
        modifier = modifier
            .height(height)
            .tgGlass(shape = shape, strong = true)
            .iosPressable(
                haptic = HapticStyle.Light,
                pressScale = 0.94f,
                highlightColor = colors.fillStrong.copy(alpha = 0.35f),
                onClick = onClick,
            )
            .padding(horizontal = horizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = text,
            color = contentColor,
            fontSize = fontSize,
            fontWeight = fontWeight,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Circular frosted glass button used across top bars and the composer. */
@Composable
fun GlassCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    strong: Boolean = true,
    elevation: Dp = if (IosTheme.colors.isDark) 6.dp else 5.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = IosTheme.colors
    Box(
        modifier = modifier
            .size(size)
            .tgGlass(shape = CircleShape, strong = strong, elevation = elevation)
            .iosPressable(
                haptic = HapticStyle.Light,
                pressScale = 0.92f,
                highlightColor = colors.fillStrong.copy(alpha = 0.30f),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    iconSize: Dp = 21.dp,
    tint: Color = IosTheme.colors.label,
) {
    GlassCircleButton(onClick = onClick, modifier = modifier, size = size) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Compact plain-canvas top bar: optional glass control on the left, a centred
 * title, and an optional glass control on the right.
 */
@Composable
fun TelegramTopBar(
    modifier: Modifier = Modifier,
    left: (@Composable () -> Unit)? = null,
    right: (@Composable () -> Unit)? = null,
    height: Dp = 52.dp,
    horizontalPadding: Dp = 16.dp,
    center: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(height)
            .padding(horizontal = horizontalPadding),
    ) {
        if (left != null) {
            Box(modifier = Modifier.align(Alignment.CenterStart)) { left() }
        }
        Box(modifier = Modifier.align(Alignment.Center)) { center() }
        if (right != null) {
            Box(modifier = Modifier.align(Alignment.CenterEnd)) { right() }
        }
    }
}

/** Full-width frosted search pill with centred magnifier and label. */
@Composable
fun GlassSearchPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 42.dp,
) {
    val colors = IosTheme.colors
    val shape = RoundedCornerShape(percent = 50)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .tgGlass(shape = shape, strong = false)
            .iosPressable(
                haptic = HapticStyle.Light,
                pressScale = 0.985f,
                highlightColor = colors.fillStrong.copy(alpha = 0.25f),
                onClick = onClick,
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = colors.secondaryLabel,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            color = colors.secondaryLabel,
            fontSize = 16.sp,
            fontWeight = FontWeight.Normal,
            maxLines = 1,
        )
    }
}

/** Inset hairline separator used between flat list rows. */
@Composable
fun HairlineDivider(
    modifier: Modifier = Modifier,
    startIndent: Dp = 0.dp,
    endIndent: Dp = 0.dp,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = startIndent, end = endIndent)
            .height(0.5.dp)
            .background(IosTheme.colors.separator),
    )
}

/** Small circular red counter used for tab bar and back-button badges. */
@Composable
fun RedCounterBadge(
    count: Int,
    modifier: Modifier = Modifier,
    ringColor: Color? = null,
) {
    if (count <= 0) return
    Box(
        modifier = modifier
            .height(18.dp)
            .widthIn(18.dp)
            .clip(CircleShape)
            .background(IosTheme.colors.destructive)
            .then(
                if (ringColor != null) {
                    Modifier.border(1.5.dp, ringColor, CircleShape)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (count > 99) "99+" else count.toString(),
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}
