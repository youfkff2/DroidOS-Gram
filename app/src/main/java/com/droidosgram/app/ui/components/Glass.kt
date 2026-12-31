package com.droidosgram.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.droidosgram.app.ui.theme.IosTheme

/**
 * Telegram-iOS 2026 "Liquid Glass" toolkit, drawn entirely in Compose.
 *
 * The official iOS 26+ Telegram look is understated: a frosted translucent tint,
 * a soft specular sheen at the top edge, a crisp bright rim and a gentle drop
 * shadow. Everything is rendered with gradients and alpha so the same code path
 * works on every Android version we support (API 26+), including devices that
 * do not have a hardware blur effect. On newer Android releases the same
 * translucent fills pick up colour from whatever is behind them.
 */

@Composable
internal fun Modifier.glassShadow(shape: Shape, elevation: Dp): Modifier {
    val colors = IosTheme.colors
    return this.shadow(
        elevation = elevation,
        shape = shape,
        clip = false,
        ambientColor = colors.glassShadow,
        spotColor = colors.glassShadow,
    )
}

/**
 * Frosted glass surface: translucent tint + soft top sheen + bright rim.
 * Clip the content with the same shape (or use inside an already clipped
 * container) for crisp corners.
 */
fun Modifier.glassSurface(
    shape: Shape,
    tint: Color,
    borderTop: Color = Color.White.copy(alpha = 0.65f),
    borderBottom: Color = Color.White.copy(alpha = 0.12f),
    glare: Float = 1f,
    rimWidth: Dp = 0.75.dp,
    topSheen: Float = 1f,
    tintBottom: Color = tint,
): Modifier = drawWithCache {
    val path = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
    val w = size.width.coerceAtLeast(1f)
    val h = size.height.coerceAtLeast(1f)

    val body = Brush.verticalGradient(
        colors = listOf(
            tint.copy(alpha = (tint.alpha + 0.04f).coerceAtMost(1f)),
            tintBottom,
        ),
        startY = 0f,
        endY = h,
    )
    val topSheenBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0f to Color.White.copy(alpha = 0.11f * glare * topSheen),
            0.42f to Color.White.copy(alpha = 0.025f * glare * topSheen),
            1f to Color.Transparent,
        ),
        startY = 0f,
        endY = h * 0.55f,
    )
    val cornerGlare = Brush.linearGradient(
        colorStops = arrayOf(
            0f to Color.White.copy(alpha = 0.13f * glare),
            0.45f to Color.White.copy(alpha = 0.025f * glare),
            1f to Color.Transparent,
        ),
        start = Offset(0f, 0f),
        end = Offset(w * 0.72f, h * 0.85f),
    )
    val rimBrush = Brush.verticalGradient(
        colors = listOf(borderTop, borderBottom),
        startY = 0f,
        endY = h,
    )
    val strokePx = rimWidth.toPx() * 2f

    onDrawWithContent {
        drawPath(path, body)
        clipPath(path) {
            drawRect(brush = cornerGlare, size = Size(w, h))
            drawRect(brush = topSheenBrush, size = Size(w, h))
            drawPath(path, brush = rimBrush, style = Stroke(strokePx))
        }
        drawContent()
    }
}

/**
 * Coloured glossy surface: gradient fill + light specular sheen + rim light.
 * Used for blue primary buttons and other filled accent controls.
 */
fun Modifier.glossySurface(
    shape: Shape,
    top: Color,
    bottom: Color,
    glare: Float = 1f,
    rimTop: Color = Color.White.copy(alpha = 0.38f),
    rimBottom: Color = Color.White.copy(alpha = 0.06f),
    rimWidth: Dp = 1.dp,
): Modifier = drawWithCache {
    val path = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
    val w = size.width.coerceAtLeast(1f)
    val h = size.height.coerceAtLeast(1f)

    val fill = Brush.verticalGradient(colors = listOf(top, bottom), startY = 0f, endY = h)
    val glint = Brush.linearGradient(
        colors = listOf(Color.White.copy(alpha = 0.18f * glare), Color.Transparent),
        start = Offset(0f, 0f),
        end = Offset(w * 0.65f, h * 0.6f),
    )
    val sheen = Brush.verticalGradient(
        colorStops = arrayOf(
            0f to Color.White.copy(alpha = 0.22f * glare),
            0.45f to Color.White.copy(alpha = 0.04f * glare),
            1f to Color.Transparent,
        ),
        startY = 0f,
        endY = h * 0.6f,
    )
    val rim = Brush.verticalGradient(
        colors = listOf(rimTop, rimBottom),
        startY = 0f,
        endY = h,
    )
    val strokePx = rimWidth.toPx() * 2f

    onDrawWithContent {
        drawPath(path, fill)
        clipPath(path) {
            drawRect(brush = glint, size = Size(w, h))
            drawRect(brush = sheen, size = Size(w, h))
            drawPath(path, brush = rim, style = Stroke(strokePx))
        }
        drawContent()
    }
}

/**
 * Adds only a soft highlight and rim over existing content (avatars, media).
 * The caller should clip to [shape] first.
 */
fun Modifier.glareOverlay(
    shape: Shape,
    intensity: Float = 1f,
    rim: Color = Color.White.copy(alpha = 0.24f * intensity),
): Modifier = drawWithCache {
    val path = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
    val w = size.width.coerceAtLeast(1f)
    val h = size.height.coerceAtLeast(1f)

    val glint = Brush.linearGradient(
        colorStops = arrayOf(
            0f to Color.White.copy(alpha = 0.20f * intensity),
            0.42f to Color.White.copy(alpha = 0.04f * intensity),
            1f to Color.Transparent,
        ),
        start = Offset(0f, 0f),
        end = Offset(w * 0.85f, h * 0.8f),
    )
    val rimBrush = Brush.verticalGradient(
        colors = listOf(rim, Color.White.copy(alpha = rim.alpha * 0.12f)),
        startY = 0f,
        endY = h,
    )

    onDrawWithContent {
        drawContent()
        clipPath(path) {
            drawRect(brush = glint, size = Size(w, h))
            drawPath(path, brush = rimBrush, style = Stroke(1.2f))
        }
    }
}

/**
 * Subtle frosted bar used by the remaining secondary screens. Keeps the plain
 * Telegram canvas readable while separating fixed headers.
 */
@Composable
fun Modifier.frostedBar(
    bottomHairline: Boolean = true,
    topHairline: Boolean = false,
    tint: Color = IosTheme.colors.chrome,
): Modifier {
    val colors = IosTheme.colors
    return drawWithCache {
        val w = size.width.coerceAtLeast(1f)
        val h = size.height.coerceAtLeast(1f)
        val fill = Brush.verticalGradient(
            colors = listOf(tint, tint),
            startY = 0f,
            endY = h,
        )
        val sheen = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (colors.isDark) 0.04f else 0.14f),
                Color.Transparent,
            ),
            startY = 0f,
            endY = h * 0.6f,
        )
        val topEdge = Color.White.copy(alpha = if (colors.isDark) 0.10f else 0.35f)
        val bottomEdge = colors.separator
        val hairline = 1f.coerceAtLeast(0.5.dp.toPx())
        onDrawWithContent {
            drawRect(brush = fill)
            drawRect(brush = sheen)
            if (topHairline) {
                drawRect(color = topEdge, topLeft = Offset(0f, 0f), size = Size(w, hairline))
            }
            if (bottomHairline) {
                drawRect(color = bottomEdge, topLeft = Offset(0f, h - hairline), size = Size(w, hairline))
            }
            drawContent()
        }
    }
}
