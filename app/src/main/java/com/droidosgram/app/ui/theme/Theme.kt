package com.droidosgram.app.ui.theme

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidosgram.app.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class DroidColors(
    val isDark: Boolean,
    val background: Color,
    val backgroundElevated: Color,
    val card: Color,
    val cardStrong: Color,
    val glassTint: Color,
    val glassBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val separator: Color,
    val accent: Color,
    val accentSecondary: Color,
    val destructive: Color,
    val online: Color,
    val bubbleIncoming: Color,
    val bubbleIncomingText: Color,
    val bubbleOutgoingStart: Color,
    val bubbleOutgoingEnd: Color,
    val bubbleOutgoingText: Color,
    val datePill: Color,
    val datePillText: Color,
    val inputBackground: Color,
    val inputText: Color,
    val inputHint: Color,
    val scrim: Color,
    val starGold: Color,
)

private val LightColors = DroidColors(
    isDark = false,
    background = Color(0xFFF2F2F7),
    backgroundElevated = Color(0xFFFFFFFF),
    card = Color(0xCCFFFFFF),
    cardStrong = Color(0xFFFFFFFF),
    glassTint = Color(0xB8FFFFFF),
    glassBorder = Color(0x99FFFFFF),
    textPrimary = Color(0xFF000000),
    textSecondary = Color(0xFF6C6C70),
    textTertiary = Color(0xFFAEAEB2),
    separator = Color(0x14000000),
    accent = Color(0xFF007AFF),
    accentSecondary = Color(0xFF5AC8FA),
    destructive = Color(0xFFFF3B30),
    online = Color(0xFF34C759),
    bubbleIncoming = Color(0xFFFFFFFF),
    bubbleIncomingText = Color(0xFF000000),
    bubbleOutgoingStart = Color(0xFF2AA2FF),
    bubbleOutgoingEnd = Color(0xFF007AFF),
    bubbleOutgoingText = Color(0xFFFFFFFF),
    datePill = Color(0x66000000),
    datePillText = Color(0xFFFFFFFF),
    inputBackground = Color(0xE6FFFFFF),
    inputText = Color(0xFF000000),
    inputHint = Color(0xFF8E8E93),
    scrim = Color(0x99000000),
    starGold = Color(0xFFFFB300),
)

private val DarkColors = DroidColors(
    isDark = true,
    background = Color(0xFF000000),
    backgroundElevated = Color(0xFF1C1C1E),
    card = Color(0xB31C1C1E),
    cardStrong = Color(0xFF1C1C1E),
    glassTint = Color(0xB3262628),
    glassBorder = Color(0x2EFFFFFF),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFF98989F),
    textTertiary = Color(0xFF636366),
    separator = Color(0x1FFFFFFF),
    accent = Color(0xFF0A84FF),
    accentSecondary = Color(0xFF64D2FF),
    destructive = Color(0xFFFF453A),
    online = Color(0xFF30D158),
    bubbleIncoming = Color(0xFF262628),
    bubbleIncomingText = Color(0xFFFFFFFF),
    bubbleOutgoingStart = Color(0xFF0A84FF),
    bubbleOutgoingEnd = Color(0xFF0060DF),
    bubbleOutgoingText = Color(0xFFFFFFFF),
    datePill = Color(0x66000000),
    datePillText = Color(0xFFFFFFFF),
    inputBackground = Color(0xFF1C1C1E),
    inputText = Color(0xFFFFFFFF),
    inputHint = Color(0xFF8E8E93),
    scrim = Color(0x99000000),
    starGold = Color(0xFFFFC107),
)

val InterFamily: FontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

val LocalDroidColors = staticCompositionLocalOf { LightColors }

object DroidTheme {
    val colors: DroidColors
        @Composable get() = LocalDroidColors.current
}

object TextStyles {
    val largeTitle = TextStyle(
        fontFamily = InterFamily, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 40.sp,
        letterSpacing = 0.2.sp,
    )
    val title = TextStyle(
        fontFamily = InterFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 25.sp,
    )
    val headline = TextStyle(
        fontFamily = InterFamily, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp,
    )
    val body = TextStyle(
        fontFamily = InterFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 21.sp,
    )
    val callout = TextStyle(
        fontFamily = InterFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 20.sp,
    )
    val subhead = TextStyle(
        fontFamily = InterFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 18.sp,
    )
    val footnote = TextStyle(
        fontFamily = InterFamily, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 17.sp,
    )
    val caption = TextStyle(
        fontFamily = InterFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 15.sp,
    )
    val captionMedium = TextStyle(
        fontFamily = InterFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 15.sp,
    )
    val caption2 = TextStyle(
        fontFamily = InterFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 13.sp,
    )
    val button = TextStyle(
        fontFamily = InterFamily, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp,
    )
}

/** Persisted appearance preference: 0 = system, 1 = light, 2 = dark. */
class AppPrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("droidosgram_prefs", Context.MODE_PRIVATE)
    private val _themeMode = MutableStateFlow(prefs.getInt(KEY_THEME, 0))
    val themeMode: StateFlow<Int> = _themeMode.asStateFlow()

    fun setThemeMode(value: Int) {
        prefs.edit().putInt(KEY_THEME, value).apply()
        _themeMode.value = value
    }

    private companion object {
        const val KEY_THEME = "theme_mode"
    }
}

@Composable
fun DroidTheme(themeMode: Int, content: @Composable () -> Unit) {
    val dark = when (themeMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val colors = if (dark) DarkColors else LightColors
    val material = if (dark) {
        darkColorScheme(
            primary = colors.accent,
            background = colors.background,
            surface = colors.backgroundElevated,
            onBackground = colors.textPrimary,
            onSurface = colors.textPrimary,
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            background = colors.background,
            surface = colors.backgroundElevated,
            onBackground = colors.textPrimary,
            onSurface = colors.textPrimary,
        )
    }
    CompositionLocalProvider(LocalDroidColors provides colors) {
        MaterialTheme(colorScheme = material, content = content)
    }
}

/** Translucent, rim-lit "liquid glass" surface used across the app. */
@Composable
fun Modifier.glassSurface(
    shape: Shape = RoundedCornerShape(24.dp),
    tint: Color? = null,
    borderColor: Color? = null,
    highlightTop: Boolean = true,
): Modifier {
    val colors = DroidTheme.colors
    val fill = tint ?: colors.glassTint
    val rim = borderColor ?: colors.glassBorder
    val brush = if (highlightTop) {
        Brush.verticalGradient(
            listOf(
                fill.copy(alpha = (fill.alpha + 0.08f).coerceAtMost(1f)),
                fill,
            ),
        )
    } else {
        Brush.verticalGradient(listOf(fill, fill))
    }
    return this
        .clip(shape)
        .background(brush, shape)
        .border(1.dp, rim, shape)
}

/** Soft iOS-style grouped screen background with subtle colored glows. */
@Composable
fun Modifier.iosBackground(): Modifier {
    val colors = DroidTheme.colors
    val glowA = if (colors.isDark) Color(0xFF0A84FF).copy(alpha = 0.16f) else Color(0xFF64D2FF).copy(alpha = 0.22f)
    val glowB = if (colors.isDark) Color(0xFF5E5CE6).copy(alpha = 0.14f) else Color(0xFFBF5AF2).copy(alpha = 0.14f)
    return this
        .background(colors.background)
        .background(
            Brush.radialGradient(
                colors = listOf(glowA, Color.Transparent),
                center = androidx.compose.ui.geometry.Offset(200f, 80f),
                radius = 700f,
            ),
        )
        .background(
            Brush.radialGradient(
                colors = listOf(glowB, Color.Transparent),
                center = androidx.compose.ui.geometry.Offset(900f, 1500f),
                radius = 900f,
            ),
        )
}
