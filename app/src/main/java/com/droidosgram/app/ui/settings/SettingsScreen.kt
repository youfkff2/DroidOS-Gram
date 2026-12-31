package com.droidosgram.app.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidosgram.app.BuildConfig
import com.droidosgram.app.core.Me
import com.droidosgram.app.core.TdEngine
import com.droidosgram.app.ui.components.Avatar
import com.droidosgram.app.ui.components.ChromeFade
import com.droidosgram.app.ui.components.EmojiText
import com.droidosgram.app.ui.components.ErrorBanner
import com.droidosgram.app.ui.components.GlassCircleButton
import com.droidosgram.app.ui.components.GlassTextField
import com.droidosgram.app.ui.components.LargeTitleHeader
import com.droidosgram.app.ui.components.LargeTitleOnlyHeaderHeight
import com.droidosgram.app.ui.components.PremiumStar
import com.droidosgram.app.ui.components.PrimaryButton
import com.droidosgram.app.ui.components.RowDivider
import com.droidosgram.app.ui.components.SectionCard
import com.droidosgram.app.ui.components.SettingsRow
import com.droidosgram.app.ui.components.chromeBlur
import com.droidosgram.app.ui.components.statusBarTopPadding
import com.droidosgram.app.ui.theme.AppPrefs
import com.droidosgram.app.ui.theme.DroidTheme
import com.droidosgram.app.ui.theme.TextStyles
import com.droidosgram.app.ui.theme.glassSurface
import com.droidosgram.app.ui.theme.iosBackground
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch

private enum class SettingsPage { Main, EditProfile, About }

@Composable
fun SettingsScreen(
    engine: TdEngine,
    me: Me?,
    prefs: AppPrefs,
    hazeState: HazeState,
    onOpenChat: (Long) -> Unit,
    onDetailChanged: (Boolean) -> Unit = {},
) {
    var page by rememberSaveable { mutableStateOf(SettingsPage.Main) }
    BackHandler(enabled = page != SettingsPage.Main) { page = SettingsPage.Main }
    LaunchedEffect(page) { onDetailChanged(page != SettingsPage.Main) }
    DisposableEffect(Unit) {
        onDispose { onDetailChanged(false) }
    }

    Box(modifier = Modifier.fillMaxSize().iosBackground()) {
        when (page) {
            SettingsPage.Main -> SettingsMain(
                engine = engine,
                me = me,
                prefs = prefs,
                hazeState = hazeState,
                onEditProfile = { page = SettingsPage.EditProfile },
                onAbout = { page = SettingsPage.About },
                onOpenChat = onOpenChat,
            )
            SettingsPage.EditProfile -> EditProfilePage(
                engine = engine,
                me = me,
                hazeState = hazeState,
                onBack = { page = SettingsPage.Main },
            )
            SettingsPage.About -> AboutPage(
                hazeState = hazeState,
                onBack = { page = SettingsPage.Main },
            )
        }
    }
}

@Composable
private fun SettingsMain(
    engine: TdEngine,
    me: Me?,
    prefs: AppPrefs,
    hazeState: HazeState,
    onEditProfile: () -> Unit,
    onAbout: () -> Unit,
    onOpenChat: (Long) -> Unit,
) {
    val colors = DroidTheme.colors
    val themeMode by prefs.themeMode.collectAsState()
    var confirmLogout by remember { mutableStateOf(false) }
    var savedBusy by remember { mutableStateOf(false) }
    var savedError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val collapsed by remember {
        derivedStateOf { scrollState.value > 8 }
    }
    val topPadding = statusBarTopPadding() + LargeTitleOnlyHeaderHeight + 8.dp

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .hazeSource(hazeState)
            .verticalScroll(scrollState)
            .padding(start = 16.dp, end = 16.dp, top = topPadding),
    ) {
        // Profile card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(shape = RoundedCornerShape(24.dp))
                .clickable(onClick = onEditProfile)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(title = me?.displayName ?: "Account", path = me?.avatarPath, size = 62.dp)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EmojiText(
                        text = me?.displayName ?: "Account",
                        style = TextStyles.title,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (me?.isPremium == true) {
                        Spacer(Modifier.width(5.dp))
                        PremiumStar(size = 19.dp)
                    }
                }
                Spacer(Modifier.height(3.dp))
                EmojiText(
                    text = listOfNotNull(
                        me?.phone,
                        me?.username?.let { "@$it" },
                    ).joinToString(" · ").ifBlank { "Tap to edit your profile" },
                    style = TextStyles.footnote,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.textTertiary)
        }

        Spacer(Modifier.height(18.dp))
        SectionLabel("Account")
        SectionCard {
            SettingsRow(
                icon = Icons.Rounded.Edit,
                title = "Edit Profile",
                subtitle = "Name, bio and username info",
                onClick = onEditProfile,
            )
            RowDivider()
            SettingsRow(
                icon = Icons.Rounded.Bookmark,
                title = "Saved Messages",
                subtitle = "Your private cloud notes",
                tint = colors.accent,
                onClick = {
                    if (savedBusy) return@SettingsRow
                    val existing = engine.chats.value.firstOrNull { it.isSaved && it.id > 0 }
                    if (existing != null) {
                        onOpenChat(existing.id)
                    } else {
                        val myId = me?.id
                        if (myId != null) {
                            savedBusy = true
                            savedError = null
                            scope.launch {
                                val chatId = engine.openPrivateChat(myId)
                                savedBusy = false
                                if (chatId != null) onOpenChat(chatId) else savedError = "Couldn't open Saved Messages."
                            }
                        }
                    }
                },
            )
        }
        if (savedError != null) {
            Spacer(Modifier.height(8.dp))
            ErrorBanner(savedError ?: "")
        }

        Spacer(Modifier.height(18.dp))
        SectionLabel("Appearance")
        SectionCard {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemeChip(
                        label = "System",
                        icon = Icons.Rounded.BrightnessAuto,
                        selected = themeMode == 0,
                        onClick = { prefs.setThemeMode(0) },
                        modifier = Modifier.weight(1f),
                    )
                    ThemeChip(
                        label = "Light",
                        icon = Icons.Rounded.LightMode,
                        selected = themeMode == 1,
                        onClick = { prefs.setThemeMode(1) },
                        modifier = Modifier.weight(1f),
                    )
                    ThemeChip(
                        label = "Dark",
                        icon = Icons.Rounded.DarkMode,
                        selected = themeMode == 2,
                        onClick = { prefs.setThemeMode(2) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        SectionLabel("About")
        SectionCard {
            SettingsRow(
                icon = Icons.Rounded.Info,
                title = "About DroidOSGram",
                subtitle = "Version ${BuildConfig.VERSION_NAME}",
                onClick = onAbout,
            )
            RowDivider()
            SettingsRow(
                icon = Icons.AutoMirrored.Rounded.Logout,
                title = "Log Out",
                tint = colors.destructive,
                destructive = true,
                showChevron = false,
                onClick = { confirmLogout = true },
            )
        }
        Spacer(Modifier.height(30.dp))
        Text(
            text = "DroidOSGram · TDLib ${BuildConfig.APP_VERSION_NAME}\nThird-party Telegram client powered by TDLib.",
            style = TextStyles.caption,
            color = colors.textTertiary,
        )
        Spacer(Modifier.height(120.dp))
    }

        LargeTitleHeader(
            hazeState = hazeState,
            title = "Settings",
            collapsed = collapsed,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            containerColor = colors.cardStrong,
            title = { Text("Log out of DroidOSGram?", style = TextStyles.headline, color = colors.textPrimary) },
            text = {
                Text(
                    "You'll need your phone number and login code to sign in again. Your chats stay in Telegram.",
                    style = TextStyles.callout,
                    color = colors.textSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmLogout = false
                    engine.logout()
                }) {
                    Text("Log Out", color = colors.destructive, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmLogout = false }) {
                    Text("Cancel", color = colors.accent)
                }
            },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = TextStyles.captionMedium,
        color = DroidTheme.colors.textSecondary,
        modifier = Modifier.padding(start = 8.dp, bottom = 6.dp),
    )
}

@Composable
private fun ThemeChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DroidTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .background(
                if (selected) colors.accent.copy(alpha = 0.16f) else colors.textPrimary.copy(alpha = 0.04f),
                shape,
            )
            .border(1.dp, if (selected) colors.accent else colors.separator, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) colors.accent else colors.textSecondary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = TextStyles.subhead,
            color = if (selected) colors.accent else colors.textPrimary,
        )
    }
}

@Composable
private fun EditProfilePage(
    engine: TdEngine,
    me: Me?,
    hazeState: HazeState,
    onBack: () -> Unit,
) {
    val colors = DroidTheme.colors
    val hazeInput = remember(hazeState) { HazeInput.Sources(hazeState) }
    val scope = rememberCoroutineScope()
    var first by rememberSaveable(me?.id) { mutableStateOf(me?.firstName.orEmpty()) }
    var last by rememberSaveable(me?.id) { mutableStateOf(me?.lastName.orEmpty()) }
    var bio by rememberSaveable(me?.id) { mutableStateOf(me?.bio.orEmpty()) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val canSave = first.isNotBlank() && !saving
    val topPadding = statusBarTopPadding() + 66.dp

    fun save() {
        if (!canSave) return
        saving = true
        error = null
        scope.launch {
            val result = engine.updateProfile(first, last, bio)
            saving = false
            if (result == null) onBack() else error = result
        }
    }

    Box(modifier = Modifier.fillMaxSize().imePadding()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = topPadding, bottom = 28.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Avatar(title = listOf(first, last).joinToString(" ").ifBlank { "Me" }, path = me?.avatarPath, size = 88.dp)
            }
            Spacer(Modifier.height(22.dp))
            Text(text = "First name", style = TextStyles.captionMedium, color = colors.textSecondary, modifier = Modifier.padding(start = 6.dp, bottom = 6.dp))
            GlassTextField(
                value = first,
                onValueChange = { first = it.take(64) },
                placeholder = "First name",
                modifier = Modifier.fillMaxWidth(),
                hazeInput = hazeInput,
            )
            Spacer(Modifier.height(14.dp))
            Text(text = "Last name", style = TextStyles.captionMedium, color = colors.textSecondary, modifier = Modifier.padding(start = 6.dp, bottom = 6.dp))
            GlassTextField(
                value = last,
                onValueChange = { last = it.take(64) },
                placeholder = "Last name (optional)",
                modifier = Modifier.fillMaxWidth(),
                hazeInput = hazeInput,
            )
            Spacer(Modifier.height(14.dp))
            Text(text = "Bio", style = TextStyles.captionMedium, color = colors.textSecondary, modifier = Modifier.padding(start = 6.dp, bottom = 6.dp))
            BasicTextField(
                value = bio,
                onValueChange = { bio = it.take(255) },
                textStyle = TextStyles.body.copy(color = colors.inputText),
                cursorBrush = SolidColor(colors.accent),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp)
                            .glassSurface(shape = RoundedCornerShape(18.dp))
                            .padding(14.dp),
                    ) {
                        if (bio.isEmpty()) {
                            Text("A few words about you (optional)", style = TextStyles.body, color = colors.inputHint)
                        }
                        inner()
                    }
                },
            )
            Text(
                text = "${bio.length}/255",
                style = TextStyles.caption,
                color = colors.textTertiary,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, end = 6.dp),
            )
            if (error != null) {
                Spacer(Modifier.height(8.dp))
                ErrorBanner(error ?: "")
            }
            Spacer(Modifier.height(18.dp))
            PrimaryButton(
                text = "Save Changes",
                onClick = { save() },
                enabled = canSave,
                busy = saving,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .chromeBlur(hazeState, ChromeFade.Bottom)
                .statusBarsPadding()
                .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassCircleButton(
                input = hazeInput,
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
                size = 42.dp,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Edit Profile",
                style = TextStyles.headline,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            TextButton(enabled = canSave, onClick = { save() }) {
                if (saving) {
                    CircularProgressIndicator(color = colors.accent, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                } else {
                    Text("Save", color = if (canSave) colors.accent else colors.textTertiary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun AboutPage(hazeState: HazeState, onBack: () -> Unit) {
    val colors = DroidTheme.colors
    val uriHandler = LocalUriHandler.current
    val hazeInput = remember(hazeState) { HazeInput.Sources(hazeState) }
    val topPadding = statusBarTopPadding() + 66.dp
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
                .verticalScroll(rememberScrollState())
                .padding(top = topPadding, bottom = 28.dp),
        ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(20.dp))
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .background(
                        Brush.linearGradient(listOf(colors.accentSecondary, colors.accent)),
                        RoundedCornerShape(26.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "D", style = TextStyles.largeTitle.copy(fontSize = 44.sp), color = Color.White)
            }
            Spacer(Modifier.height(14.dp))
            Text(text = "DroidOSGram", style = TextStyles.title, color = colors.textPrimary)
            Spacer(Modifier.height(4.dp))
            Text(text = "Version ${BuildConfig.VERSION_NAME}", style = TextStyles.footnote, color = colors.textSecondary)
            Spacer(Modifier.height(24.dp))
            SectionCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "A third-party Telegram client for Android built on Telegram's official TDLib. " +
                            "Authorization, networking, chat data, updates and file downloads are all handled by TDLib. " +
                            "The interface follows the open-source Telegram-iOS client, styled with a liquid-glass look " +
                            "and the Inter typeface.",
                        style = TextStyles.callout,
                        color = colors.textPrimary,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Telegram, TDLib and Telegram-iOS are projects of Telegram FZ-LLC. " +
                            "DroidOSGram is a third-party client built on the official TDLib API.",
                        style = TextStyles.footnote,
                        color = colors.textSecondary,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            SectionCard {
                SettingsRow(
                    icon = Icons.Rounded.Info,
                    title = "Source code",
                    subtitle = "github.com/youfkff2/DroidOS-Gram",
                    onClick = { uriHandler.openUri("https://github.com/youfkff2/DroidOS-Gram") },
                )
            }
            Spacer(Modifier.height(28.dp))
        }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .chromeBlur(hazeState, ChromeFade.Bottom)
                .statusBarsPadding()
                .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassCircleButton(
                input = hazeInput,
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
                size = 42.dp,
            )
            Spacer(Modifier.width(8.dp))
            Text(text = "About", style = TextStyles.headline, color = colors.textPrimary)
        }
    }
}
