package com.droidosgram.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ThemeMode(val title: String) {
    System("System"),
    Light("Light"),
    Dark("Dark"),
}

@Immutable
data class IosDimensions(
    val screenHorizontal: Int = 16,
    val cardCorner: Int = 12,
    val rowMinHeight: Int = 56,
    val navBarHeight: Int = 44,
    val tabBarHeight: Int = 49,
    val bubbleCorner: Int = 18,
    val bubbleTailCorner: Int = 6,
)

val LocalIosColors = staticCompositionLocalOf { LightIosColors }
val LocalIosDimensions = staticCompositionLocalOf { IosDimensions() }

object IosTheme {
    val colors: IosColors
        @Composable get() = LocalIosColors.current
    val dimensions: IosDimensions
        @Composable get() = LocalIosDimensions.current
}

private val IosShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DroidOsGramTheme(
    themeMode: ThemeMode = ThemeMode.System,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    val colors = if (dark) DarkIosColors else LightIosColors
    val materialColors = if (dark) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = Color.White,
            background = colors.background,
            onBackground = colors.label,
            surface = colors.card,
            onSurface = colors.label,
            surfaceVariant = colors.fill,
            onSurfaceVariant = colors.secondaryLabel,
            error = colors.destructive,
            onError = Color.White,
            outline = colors.separator,
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = Color.White,
            background = colors.background,
            onBackground = colors.label,
            surface = colors.card,
            onSurface = colors.label,
            surfaceVariant = colors.fill,
            onSurfaceVariant = colors.secondaryLabel,
            error = colors.destructive,
            onError = Color.White,
            outline = colors.separator,
        )
    }

    CompositionLocalProvider(
        LocalIosColors provides colors,
        LocalIosDimensions provides IosDimensions(),
    ) {
        MaterialTheme(
            colorScheme = materialColors,
            typography = IosTypography,
            shapes = IosShapes,
            content = content,
        )
    }
}
