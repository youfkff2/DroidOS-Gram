package com.droidosgram.app.ui.components

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.droidosgram.app.ui.theme.IosTheme

/**
 * Telegram-iOS 2026 Liquid Glass surface with a real backdrop blur.
 *
 * On Android 12+ (API 31) the content behind the surface is sampled from a
 * recorded [GraphicsLayer] of the screen, blurred with [BlurEffect]
 * (`RenderEffect.createBlurEffect` under the hood) and clipped to [shape];
 * the frosted tint, specular sheen and rim from [glassSurface] are drawn on
 * top. On older Android versions the backdrop pass is skipped and the caller's
 * translucent tint alone provides the fallback (pass a more opaque [tint] when
 * no blur will be rendered).
 *
 * The caller is responsible for recording the background content into
 * [backdrop] (see `Modifier.drawWithContent { backdrop.record { ... } }`) and
 * for drawing this surface above that content.
 */
@Composable
fun LiquidGlassBox(
    shape: Shape,
    backdrop: GraphicsLayer?,
    modifier: Modifier = Modifier,
    elevation: Dp = 0.dp,
    tint: Color = IosTheme.colors.glass,
    tintBottom: Color = tint,
    borderTop: Color = IosTheme.colors.glassBorder,
    borderBottom: Color = IosTheme.colors.glassBorderSoft,
    blurRadius: Dp = 22.dp,
    glare: Float = 1f,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val colors = IosTheme.colors
    val density = LocalDensity.current
    val radiusPx = with(density) { blurRadius.toPx() }
    var offsetInRoot by remember { mutableStateOf(Offset.Zero) }
    val canBlur = backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Box(
        modifier = modifier
            .onGloballyPositioned { coordinates ->
                offsetInRoot = coordinates.positionInRoot()
            }
            .then(
                if (elevation > 0.dp) {
                    Modifier.shadow(
                        elevation = elevation,
                        shape = shape,
                        clip = false,
                        ambientColor = colors.glassShadow,
                        spotColor = colors.glassShadow,
                    )
                } else {
                    Modifier
                },
            )
            .clip(shape),
    ) {
        if (canBlur) {
            // Blurred copy of whatever sits behind the surface. The recorded
            // layer is in root coordinates, so shift it by the surface's
            // position before drawing; the parent clip cuts it to the shape.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        renderEffect = BlurEffect(radiusPx, radiusPx, TileMode.Clamp)
                        clip = true
                    }
                    .drawBehind {
                        translate(left = -offsetInRoot.x, top = -offsetInRoot.y) {
                            drawLayer(backdrop)
                        }
                    },
            )
        }
        // Frosted tint, top sheen and rim drawn above the blurred backdrop.
        Box(
            modifier = Modifier
                .matchParentSize()
                .glassSurface(
                    shape = shape,
                    tint = tint,
                    tintBottom = tintBottom,
                    borderTop = borderTop,
                    borderBottom = borderBottom,
                    glare = glare,
                ),
        )
        content()
    }
}

/** True when [LiquidGlassBox] will render a real backdrop blur on this device. */
fun liquidGlassBlurSupported(backdrop: GraphicsLayer?): Boolean =
    backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
