package com.droidosgram.app.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidosgram.app.BuildConfig
import com.droidosgram.app.core.model.UserProfile
import com.droidosgram.app.ui.components.ActionSheet
import com.droidosgram.app.ui.components.Avatar
import com.droidosgram.app.ui.components.CheckRow
import com.droidosgram.app.ui.components.GroupedCard
import com.droidosgram.app.ui.components.IosButton
import com.droidosgram.app.ui.components.IosButtonStyle
import com.droidosgram.app.ui.components.IosDivider
import com.droidosgram.app.ui.components.IosSheet
import com.droidosgram.app.ui.components.IosSwitch
import com.droidosgram.app.ui.components.SectionHeader
import com.droidosgram.app.ui.components.SheetAction
import com.droidosgram.app.ui.components.SheetHeader
import com.droidosgram.app.ui.components.iosPressable
import com.droidosgram.app.ui.onboarding.AppMark
import com.droidosgram.app.ui.theme.IosTheme
import com.droidosgram.app.ui.theme.ThemeMode

@Composable
fun SettingsScreen(
    user: UserProfile?,
    themeMode: ThemeMode,
    hapticsEnabled: Boolean,
    demoMode: Boolean,
    bottomPadding: Dp,
    onOpenProfile: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    onResetDemo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IosTheme.colors
    val listState = rememberLazyListState()
    var showThemeSheet by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showLicenses by remember { mutableStateOf(false) }

    val collapsed by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 1 ||
                (listState.firstVisibleItemIndex == 1 && listState.firstVisibleItemScrollOffset > 28)
        }
    }

    // Official iOS Settings uses a grouped canvas: light grey in light mode,
    // pure black in dark mode, with solid cards and flat icon tiles.
    val groupedBackground = if (colors.isDark) colors.background else colors.fill
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(groupedBackground),
    ) {
        SettingsTopBar(collapsed = collapsed)

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding + 16.dp),
        ) {
            item(key = "settings-title") {
                Text(
                    text = "Settings",
                    color = colors.label,
                    fontSize = 34.sp,
                    lineHeight = 41.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 10.dp),
                )
            }

            if (demoMode) {
                item(key = "settings-demo-strip") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.accent.copy(alpha = if (colors.isDark) 0.18f else 0.10f))
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Science,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Demo Mode",
                                color = colors.label,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Sample data only. Not connected to Telegram.",
                                color = colors.secondaryLabel,
                                fontSize = 12.5.sp,
                                lineHeight = 16.sp,
                            )
                        }
                    }
                }
            }

            item(key = "profile-card") {
                ProfileCard(
                    user = user,
                    demoMode = demoMode,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    onClick = onOpenProfile,
                )
            }

            item(key = "appearance-header") { SectionHeader("Appearance") }
            item(key = "appearance-card") {
                GroupedCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SettingRow(
                        icon = Icons.Rounded.Palette,
                        iconBackground = Color(0xFF007AFF),
                        title = "Appearance",
                        value = themeMode.title,
                        onClick = { showThemeSheet = true },
                    )
                    IosDivider(inset = 54.dp)
                    SettingRow(
                        icon = Icons.Rounded.TouchApp,
                        iconBackground = Color(0xFFFF2D55),
                        title = "Haptic Feedback",
                        trailing = {
                            IosSwitch(
                                checked = hapticsEnabled,
                                onCheckedChange = onHapticsChange,
                            )
                        },
                    )
                }
            }

            if (demoMode) {
                item(key = "demo-header") { SectionHeader("Demo Mode") }
                item(key = "demo-card") {
                    GroupedCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                        SettingRow(
                            icon = Icons.Rounded.RestartAlt,
                            iconBackground = Color(0xFFFF9500),
                            title = "Reset Demo Data",
                            onClick = { showResetConfirm = true },
                        )
                        IosDivider(inset = 54.dp)
                        SettingRow(
                            icon = Icons.AutoMirrored.Rounded.Logout,
                            iconBackground = Color(0xFFFF3B30),
                            title = "Exit Demo Mode",
                            destructive = true,
                            onClick = { showSignOutConfirm = true },
                        )
                    }
                }
            } else {
                item(key = "account-header") { SectionHeader("Account") }
                item(key = "account-card") {
                    GroupedCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                        SettingRow(
                            icon = Icons.AutoMirrored.Rounded.Logout,
                            iconBackground = Color(0xFFFF3B30),
                            title = "Sign Out",
                            destructive = true,
                            onClick = { showSignOutConfirm = true },
                        )
                    }
                }
            }

            item(key = "about-header") { SectionHeader("About") }
            item(key = "about-card") {
                GroupedCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SettingRow(
                        icon = Icons.Rounded.Info,
                        iconBackground = Color(0xFF5856D6),
                        title = "About DroidOS-Gram",
                        onClick = { showAbout = true },
                    )
                    IosDivider(inset = 54.dp)
                    SettingRow(
                        icon = Icons.Rounded.Description,
                        iconBackground = Color(0xFF8E8E93),
                        title = "Open Source Licenses",
                        onClick = { showLicenses = true },
                    )
                    IosDivider(inset = 54.dp)
                    SettingRow(
                        icon = Icons.Rounded.Code,
                        iconBackground = Color(0xFF34C759),
                        title = "Version",
                        value = BuildConfig.APP_VERSION_NAME,
                    )
                }
            }

            item(key = "settings-footer") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "DroidOS-Gram",
                        color = colors.secondaryLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Independent client · Not affiliated with Telegram or Apple\nBuilt with official TDLib and Jetpack Compose",
                        color = colors.tertiaryLabel,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }

    if (showThemeSheet) {
        ThemePickerSheet(
            current = themeMode,
            onSelect = {
                onThemeChange(it)
                showThemeSheet = false
            },
            onDismiss = { showThemeSheet = false },
        )
    }

    if (showSignOutConfirm) {
        ActionSheet(
            onDismiss = { showSignOutConfirm = false },
            title = if (demoMode) "Exit Demo Mode?" else "Sign Out?",
            message = if (demoMode) {
                "You'll return to the welcome screen. Sample data stays on this device until you reset it."
            } else {
                "You'll be signed out of Telegram on this device. Your cloud chats stay safely in your account."
            },
            actions = listOf(
                SheetAction(
                    label = if (demoMode) "Exit Demo Mode" else "Sign Out",
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    destructive = true,
                    onClick = onSignOut,
                ),
            ),
        )
    }

    if (showResetConfirm) {
        ActionSheet(
            onDismiss = { showResetConfirm = false },
            title = "Reset Demo Data?",
            message = "All sample chats, sent messages and edits will be restored to their original state.",
            actions = listOf(
                SheetAction(
                    label = "Reset Demo Data",
                    icon = Icons.Rounded.RestartAlt,
                    destructive = true,
                    onClick = onResetDemo,
                ),
            ),
        )
    }

    if (showAbout) {
        AboutSheet(onDismiss = { showAbout = false })
    }

    if (showLicenses) {
        LicensesSheet(onDismiss = { showLicenses = false })
    }
}

@Composable
private fun SettingsTopBar(collapsed: Boolean) {
    val colors = IosTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(44.dp),
    ) {
        AnimatedVisibility(
            visible = collapsed,
            modifier = Modifier.align(Alignment.Center),
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(110)),
        ) {
            Text(
                text = "Settings",
                color = colors.label,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun ProfileCard(
    user: UserProfile?,
    demoMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IosTheme.colors
    val name = user?.fullName?.takeIf { it.isNotBlank() } ?: "Your Profile"
    val username = user?.username
    val phone = user?.phone
    val bio = user?.bio
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.card)
            .iosPressable(pressScale = 0.99f, highlightColor = colors.fill, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(
            title = name,
            colorIndex = user?.colorIndex ?: 0,
            size = 64.dp,
            ringColor = colors.avatarRing,
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                color = colors.label,
                fontSize = 21.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle = buildString {
                if (!username.isNullOrBlank()) append("@$username") else if (!phone.isNullOrBlank()) append(phone)
                if (demoMode) {
                    if (isNotEmpty()) append(" · ")
                    append("Demo profile")
                }
            }
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = colors.secondaryLabel,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!bio.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = bio.orEmpty(),
                    color = colors.secondaryLabel,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = "Edit profile",
            tint = colors.tertiaryLabel,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
fun SettingRow(
    icon: ImageVector,
    iconBackground: Color,
    title: String,
    modifier: Modifier = Modifier,
    value: String? = null,
    destructive: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = IosTheme.colors
    val base = modifier
        .fillMaxWidth()
        .heightIn(min = 52.dp)
    val interactive = if (onClick != null) {
        base.iosPressable(
            enabled = true,
            pressScale = 1f,
            highlightColor = colors.fill,
            onClick = onClick,
        )
    } else {
        base
    }
    Row(
        modifier = interactive.padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val iconShape = RoundedCornerShape(8.dp)
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(iconShape)
                .background(iconBackground),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            color = if (destructive) colors.destructive else colors.label,
            fontSize = 17.sp,
            fontWeight = FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (value != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = value,
                color = colors.secondaryLabel,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        } else if (onClick != null) {
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.tertiaryLabel,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun ThemePickerSheet(
    current: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = IosTheme.colors
    IosSheet(onDismiss = onDismiss) {
        SheetHeader(
            title = "Appearance",
            subtitle = "Choose how DroidOS-Gram looks on this device",
            onClose = onDismiss,
        )
        Column(modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 18.dp)) {
            GroupedCard {
                ThemeMode.entries.forEachIndexed { index, mode ->
                    if (index > 0) IosDivider(inset = 54.dp)
                    val icon = when (mode) {
                        ThemeMode.System -> Icons.Rounded.BrightnessAuto
                        ThemeMode.Light -> Icons.Rounded.LightMode
                        ThemeMode.Dark -> Icons.Rounded.DarkMode
                    }
                    val tint = when (mode) {
                        ThemeMode.System -> Color(0xFF5856D6)
                        ThemeMode.Light -> Color(0xFFFF9500)
                        ThemeMode.Dark -> Color(0xFF1C1C1E)
                    }
                    CheckRow(
                        label = mode.title,
                        selected = mode == current,
                        onClick = { onSelect(mode) },
                        leading = {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(tint),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (mode == ThemeMode.Dark && colors.isDark) Color.White else Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "System follows your device's light or dark appearance automatically.",
                color = colors.tertiaryLabel,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun AboutSheet(onDismiss: () -> Unit) {
    val colors = IosTheme.colors
    IosSheet(onDismiss = onDismiss) {
        SheetHeader(title = "About DroidOS-Gram", onClose = onDismiss)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppMark(size = 72.dp)
            Spacer(Modifier.height(14.dp))
            Text(
                text = "DroidOS-Gram",
                color = colors.label,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Version ${BuildConfig.APP_VERSION_NAME}",
                color = colors.secondaryLabel,
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "An independent, iOS-inspired Telegram client for Android. Built from scratch with Jetpack Compose and Telegram's official TDLib engine.",
                color = colors.secondaryLabel,
                fontSize = 14.5.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(18.dp))
            GroupedCard {
                AboutInfoRow("Telegram engine", "TDLib 1.8.72")
                IosDivider(inset = 16.dp)
                AboutInfoRow("Interface", "Jetpack Compose")
                IosDivider(inset = 16.dp)
                AboutInfoRow("Release stage", "Alpha")
                IosDivider(inset = 16.dp)
                AboutInfoRow("Version", BuildConfig.APP_VERSION_NAME)
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.fill)
                    .padding(14.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = colors.secondaryLabel,
                    modifier = Modifier.size(19.dp).padding(top = 1.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "DroidOS-Gram is not affiliated with, endorsed by, or connected to Telegram Messenger LLP or Apple Inc. Telegram is a trademark of its respective owner. Demo Mode is available only in debug builds and never substitutes for real Telegram data.",
                    color = colors.secondaryLabel,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(18.dp))
            IosButton(
                text = "Done",
                style = IosButtonStyle.Secondary,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AboutInfoRow(label: String, value: String) {
    val colors = IosTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = colors.label,
            fontSize = 15.sp,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            color = colors.secondaryLabel,
            fontSize = 15.sp,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun LicensesSheet(onDismiss: () -> Unit) {
    val colors = IosTheme.colors
    IosSheet(onDismiss = onDismiss) {
        SheetHeader(title = "Open Source Licenses", onClose = onDismiss)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
        ) {
            GroupedCard {
                LicenseBlock(
                    title = "TDLib 1.8.72",
                    subtitle = "Telegram Database Library",
                    body = "The official Telegram client library used for real-mode authentication, chats and messages. Apache License 2.0.",
                )
                IosDivider(inset = 16.dp)
                LicenseBlock(
                    title = "tdl-coroutines 20.0.0",
                    subtitle = "Kotlin coroutines wrapper for TDLib · Georgii Ippolitov",
                    body = "Bridges TDLib's JSON interface with Kotlin coroutines and flows. Apache License 2.0.",
                )
                IosDivider(inset = 16.dp)
                LicenseBlock(
                    title = "Inter",
                    subtitle = "Typeface · Rasmus Andersson",
                    body = "Interface typeface used throughout the app. SIL Open Font License 1.1; the license text is bundled with the app assets.",
                )
                IosDivider(inset = 16.dp)
                LicenseBlock(
                    title = "AndroidX & Jetpack Compose",
                    subtitle = "Google · Android Open Source Project",
                    body = "UI toolkit, lifecycle, navigation, DataStore and Material icons. Apache License 2.0.",
                )
                IosDivider(inset = 16.dp)
                LicenseBlock(
                    title = "Kotlin & Kotlin Coroutines",
                    subtitle = "JetBrains",
                    body = "Programming language and asynchronous runtime. Apache License 2.0.",
                )
                IosDivider(inset = 16.dp)
                LicenseBlock(
                    title = "Coil",
                    subtitle = "Coil Contributors",
                    body = "Image loading for Compose. Apache License 2.0.",
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Block,
                    contentDescription = null,
                    tint = colors.tertiaryLabel,
                    modifier = Modifier.size(16.dp).padding(top = 1.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "DroidOS-Gram contains no code or visual assets copied from Telegram's official apps or third-party forks. The interface and artwork are original.",
                    color = colors.tertiaryLabel,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(16.dp))
            IosButton(
                text = "Done",
                style = IosButtonStyle.Secondary,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun LicenseBlock(
    title: String,
    subtitle: String,
    body: String,
) {
    val colors = IosTheme.colors
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(
            text = title,
            color = colors.label,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(1.dp))
        Text(
            text = subtitle,
            color = colors.secondaryLabel,
            fontSize = 12.5.sp,
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = body,
            color = colors.secondaryLabel,
            fontSize = 13.5.sp,
            lineHeight = 18.sp,
        )
    }
}
