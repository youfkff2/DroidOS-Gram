package com.droidosgram.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.droidosgram.app.ui.theme.DroidTheme
import com.droidosgram.app.ui.theme.TextStyles
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.blur.materials.CupertinoMaterials
import dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.GlassTransformTarget
import dev.chrisbanes.haze.glass.hazeGlass

/** Content height (below the status bar) of [LargeTitleHeader] when it includes a search row. */
val LargeTitleSearchHeaderHeight: Dp = 116.dp

/** Content height (below the status bar) of [LargeTitleHeader] without a bottom row. */
val LargeTitleOnlyHeaderHeight: Dp = 62.dp

@Composable
fun statusBarTopPadding(): Dp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

/**
 * Remembers a Liquid Glass style for a rounded shape, calibrated to the app's own light/dark
 * palette instead of relying on the system appearance.
 */
@Composable
fun rememberLiquidGlassStyle(
    shape: CornerBasedShape,
    interactive: Boolean = false,
    tintColor: Color? = null,
    fillColor: Color? = null,
): GlassStyle {
    val colors = DroidTheme.colors
    return remember(colors, shape, interactive, tintColor, fillColor) {
        val baseBackground = fillColor ?: colors.backgroundElevated.copy(alpha = if (colors.isDark) 0.78f else 0.72f)
        val baseTint = tintColor ?: if (colors.isDark) Color(0xFF333336).copy(alpha = 0.32f) else Color.White.copy(alpha = 0.32f)
        GlassStyle.regular.then {
            when (shape) {
                is ContinuousRoundedCornerShape -> shape(shape)
                is RoundedCornerShape -> shape(shape)
                else -> Unit
            }
            backgroundColor(baseBackground)
            tint(baseTint)
            if (colors.isDark) {
                specularIntensity(0.4f)
                edgeShadow(Color.Black.copy(alpha = 0.32f))
                ambientResponse(0.08f)
                contrast(-0.31f)
                whitePoint(-0.23f)
                chromaMultiplier(1.25f)
                edgeOutline(Color.Black.copy(alpha = 0.6f), 0.7.dp, 0.1f)
                rimHighlight(0.3f, 1.dp, 0f)
            } else {
                specularIntensity(0.5f)
                edgeShadow(Color.Black.copy(alpha = 0.14f))
                ambientResponse(0.15f)
                contrast(0f)
                whitePoint(0.55f)
                chromaMultiplier(1.5f)
                edgeOutline(Color.Black.copy(alpha = 0.5f), 0.7.dp, 0.42f)
                rimHighlight(0.75f, 1.dp, 0f)
            }
            if (interactive) {
                pressed {
                    lightingIntensity(0.95f)
                    scale(0.97f)
                }
            }
        }
    }
}

/** Real Haze Liquid Glass surface: refraction, depth blur, specular rim and tint. */
@Composable
fun Modifier.liquidGlass(
    input: HazeInput,
    shape: CornerBasedShape,
    interactionSource: MutableInteractionSource? = null,
    tint: Color? = null,
    backgroundColor: Color? = null,
): Modifier {
    val style = rememberLiquidGlassStyle(
        shape = shape,
        interactive = interactionSource != null,
        tintColor = tint,
        fillColor = backgroundColor,
    )
    return this
        .hazeGlass(
            input = input,
            style = style,
            interactionSource = interactionSource,
            interactionTransformTarget = if (interactionSource != null) {
                GlassTransformTarget.MaterialAndContent
            } else {
                GlassTransformTarget.MaterialOnly
            },
        )
        .clip(shape)
}

/** Circular glass button, matching Telegram-iOS 26 toolbar controls. */
@Composable
fun GlassCircleButton(
    input: HazeInput,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    tint: Color? = null,
    enabled: Boolean = true,
) {
    val colors = DroidTheme.colors
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(size)
            .liquidGlass(
                input = input,
                shape = CircleShape,
                interactionSource = if (enabled) interaction else null,
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint ?: colors.accent,
            modifier = Modifier.size(size * 0.46f),
        )
    }
}

/** Capsule glass button used for inline actions inside glass panels. */
@Composable
fun GlassPillButton(
    text: String,
    onClick: () -> Unit,
    input: HazeInput,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    busy: Boolean = false,
    tint: Color? = null,
) {
    val colors = DroidTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val active = enabled && !busy
    val shape = ContinuousRoundedCornerShape(21.dp)
    Box(
        modifier = modifier
            .height(42.dp)
            .liquidGlass(
                input = input,
                shape = shape,
                interactionSource = if (active) interaction else null,
                tint = tint?.copy(alpha = 0.16f),
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = active,
                onClick = onClick,
            )
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (busy) {
            CircularProgressIndicator(
                color = colors.accent,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp),
            )
        } else {
            Text(
                text = text,
                style = TextStyles.headline,
                color = if (enabled) (tint ?: colors.accent) else colors.textTertiary,
                maxLines = 1,
            )
        }
    }
}

enum class ChromeFade { Bottom, Top, None }

/** Frosted, progressively faded chrome blur used behind navigation headers and toolbars. */
@Composable
fun rememberChromeBlurStyle(fade: ChromeFade = ChromeFade.Bottom): HazeBlurStyle {
    val colors = DroidTheme.colors
    val base = CupertinoMaterials.ultraThin(containerColor = colors.background)
    return remember(base, fade) {
        base.then {
            blurRadius(28.dp)
            noiseFactor(0.02f)
            when (fade) {
                ChromeFade.Bottom -> mask(
                    Brush.verticalGradient(
                        0f to Color.Black,
                        0.7f to Color.Black,
                        1f to Color.Transparent,
                    ),
                )
                ChromeFade.Top -> mask(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.3f to Color.Black,
                        1f to Color.Black,
                    ),
                )
                ChromeFade.None -> Unit
            }
        }
    }
}

@Composable
fun Modifier.chromeBlur(
    hazeState: HazeState,
    fade: ChromeFade = ChromeFade.Bottom,
): Modifier = this.hazeBlur(
    input = HazeInput.Sources(hazeState),
    style = rememberChromeBlurStyle(fade),
)

/**
 * iOS-style large title header that collapses into a compact centered title over a progressive
 * frosted chrome. Content scrolls beneath it and is captured by the screen's Haze source.
 */
@Composable
fun LargeTitleHeader(
    hazeState: HazeState,
    title: String,
    collapsed: Boolean,
    modifier: Modifier = Modifier,
    largeTitleTrailing: @Composable RowScope.() -> Unit = {},
    compactTitleTrailing: @Composable RowScope.() -> Unit = {},
    trailing: @Composable () -> Unit = {},
    bottomContent: (@Composable () -> Unit)? = null,
) {
    val colors = DroidTheme.colors
    val collapse by animateFloatAsState(
        targetValue = if (collapsed) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "large-title-collapse",
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .chromeBlur(hazeState, ChromeFade.Bottom)
            .statusBarsPadding()
            .padding(top = 8.dp, bottom = 6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 20.dp),
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .graphicsLayer {
                        alpha = (1f - collapse).coerceIn(0f, 1f)
                        translationY = -collapse * 12.dp.toPx()
                    },
                verticalAlignment = Alignment.CenterVertically,
                content = {
                    Text(text = title, style = TextStyles.largeTitle, color = colors.textPrimary)
                    largeTitleTrailing()
                },
            )
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .graphicsLayer {
                        alpha = collapse.coerceIn(0f, 1f)
                        translationY = (1f - collapse) * 10.dp.toPx()
                    },
                verticalAlignment = Alignment.CenterVertically,
                content = {
                    Text(text = title, style = TextStyles.headline, color = colors.textPrimary)
                    compactTitleTrailing()
                },
            )
            Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                trailing()
            }
        }
        if (bottomContent != null) {
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                bottomContent()
            }
        }
    }
}
