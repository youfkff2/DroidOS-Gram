package com.droidosgram.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.droidosgram.app.ui.theme.IosColors
import com.droidosgram.app.ui.theme.IosTheme
import kotlin.math.max

/**
 * Telegram-iOS style conversation wallpaper: a soft vertical gradient with a
 * gentle glow and a low-contrast doodle pattern. The pattern is generated
 * procedurally (no bitmap assets), so it stays crisp at any resolution.
 */
private fun DrawScope.drawChatWallpaper(colors: IosColors) {
    val w = size.width
    val h = size.height
    val dark = colors.isDark

    drawRect(
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0f to colors.wallpaperBaseTop,
                0.48f to colors.wallpaperBaseMid,
                1f to colors.wallpaperBaseBottom,
            ),
        ),
    )

    fun glow(color: Color, cx: Float, cy: Float, radius: Float, alpha: Float) {
        val center = Offset(w * cx, h * cy)
        val r = max(w, h) * radius
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0f to color.copy(alpha = alpha),
                    0.55f to color.copy(alpha = alpha * 0.35f),
                    1f to Color.Transparent,
                ),
                center = center,
                radius = r,
            ),
            radius = r,
            center = center,
        )
    }

    glow(colors.wallpaperGlowC, 0.15f, 0.22f, 0.72f, if (dark) 0.30f else 0.38f)
    glow(colors.wallpaperGlowA, 0.92f, 0.62f, 0.68f, if (dark) 0.28f else 0.30f)
    glow(colors.wallpaperGlowB, 0.20f, 0.95f, 0.62f, if (dark) 0.22f else 0.26f)

    // Doodle pattern: chat bubbles, sparkles, rings and paper planes.
    val ink = colors.wallpaperPattern
    val cell = w / 5.2f
    val stroke = Stroke(width = 1.25.dp.toPx())
    val rows = (h / cell).toInt() + 3
    for (row in -1..rows) {
        for (col in -1..5) {
            val shift = if (row % 2 == 0) 0f else cell * 0.5f
            val cx = col * cell + shift + cell * 0.25f
            val cy = row * cell + cell * 0.45f
            val kind = ((row * 7 + col * 3) % 4 + 4) % 4
            val s = cell * 0.25f
            when (kind) {
                0 -> { // speech bubble outline
                    drawRoundRect(
                        color = ink,
                        topLeft = Offset(cx - s, cy - s * 0.78f),
                        size = Size(s * 2f, s * 1.56f),
                        cornerRadius = CornerRadius(s * 0.62f, s * 0.62f),
                        style = stroke,
                    )
                    drawLine(
                        color = ink,
                        start = Offset(cx - s * 0.45f, cy + s * 0.74f),
                        end = Offset(cx - s * 0.72f, cy + s * 1.12f),
                        strokeWidth = stroke.width,
                    )
                }
                1 -> { // four point sparkle
                    val p = Path().apply {
                        moveTo(cx, cy - s)
                        quadraticTo(cx + s * 0.18f, cy - s * 0.18f, cx + s, cy)
                        quadraticTo(cx + s * 0.18f, cy + s * 0.18f, cx, cy + s)
                        quadraticTo(cx - s * 0.18f, cy + s * 0.18f, cx - s, cy)
                        quadraticTo(cx - s * 0.18f, cy - s * 0.18f, cx, cy - s)
                        close()
                    }
                    drawPath(p, color = ink, style = stroke)
                }
                2 -> { // concentric rings
                    drawCircle(color = ink, radius = s * 0.9f, center = Offset(cx, cy), style = stroke)
                    drawCircle(color = ink, radius = s * 0.34f, center = Offset(cx, cy))
                }
                else -> { // paper plane
                    val p = Path().apply {
                        moveTo(cx - s, cy - s * 0.55f)
                        lineTo(cx + s, cy)
                        lineTo(cx - s, cy + s * 0.55f)
                        lineTo(cx - s * 0.5f, cy)
                        close()
                    }
                    drawPath(p, color = ink, style = stroke)
                    drawLine(
                        color = ink,
                        start = Offset(cx - s * 0.5f, cy),
                        end = Offset(cx + s * 0.45f, cy - s * 0.02f),
                        strokeWidth = stroke.width,
                    )
                }
            }
        }
    }

    // Soft vignette toward the bottom so the composer and bubbles stay legible.
    drawRect(
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0f to Color.Transparent,
                0.72f to Color.Transparent,
                1f to Color.Black.copy(alpha = if (dark) 0.32f else 0.08f),
            ),
        ),
    )
}

/**
 * Calm ambient gradient used on the boot, welcome and authentication screens.
 * Blue-tinted in light mode, deep navy in dark mode, without noisy orbs.
 */
private fun DrawScope.drawAmbientBackground(colors: IosColors) {
    val w = size.width
    val h = size.height
    val dark = colors.isDark
    val top = if (dark) Color(0xFF0A1F33) else Color(0xFFEAF4FF)
    val mid = if (dark) Color(0xFF0C2A40) else Color(0xFFF5FAFF)
    val bottom = if (dark) Color(0xFF040B14) else Color(0xFFFFFFFF)

    drawRect(
        brush = Brush.verticalGradient(
            colorStops = arrayOf(0f to top, 0.5f to mid, 1f to bottom),
        ),
    )
    fun glow(color: Color, cx: Float, cy: Float, radius: Float, alpha: Float) {
        val center = Offset(w * cx, h * cy)
        val r = max(w, h) * radius
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0f to color.copy(alpha = alpha),
                    0.55f to color.copy(alpha = alpha * 0.3f),
                    1f to Color.Transparent,
                ),
                center = center,
                radius = r,
            ),
            radius = r,
            center = center,
        )
    }
    glow(Color(0xFF34A3FF), 0.12f, 0.14f, 0.7f, if (dark) 0.32f else 0.22f)
    glow(Color(0xFF32ADE6), 0.95f, 0.34f, 0.62f, if (dark) 0.22f else 0.16f)
    glow(Color(0xFF5AC8FA), 0.5f, 0.95f, 0.66f, if (dark) 0.14f else 0.12f)
}

/**
 * Conversation wallpaper behind chat bubbles and the composer.
 */
@Composable
fun ChatWallpaper(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = IosTheme.colors
    Box(
        modifier = modifier.drawBehind { drawChatWallpaper(colors) },
        content = content,
    )
}

/**
 * Ambient gradient used on the welcome, boot and authentication screens.
 */
@Composable
fun AmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = IosTheme.colors
    Box(
        modifier = modifier.drawBehind { drawAmbientBackground(colors) },
        content = content,
    )
}

/**
 * Plain canvas for list and settings screens. The official Telegram-iOS design
 * keeps list screens on a clean solid background (white in light mode, black in
 * dark mode) and reserves translucency for the floating glass controls.
 */
@Composable
fun Modifier.glassBackdrop(@Suppress("UNUSED_PARAMETER") glow: Float = 1f): Modifier {
    val background = IosTheme.colors.background
    return this.drawBehind { drawRect(color = background) }
}
