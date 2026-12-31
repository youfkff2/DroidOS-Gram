package com.droidosgram.app.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.droidosgram.app.core.PeerProfile
import com.droidosgram.app.core.TdEngine
import com.droidosgram.app.ui.components.Avatar
import com.droidosgram.app.ui.components.ChromeFade
import com.droidosgram.app.ui.components.EmojiText
import com.droidosgram.app.ui.components.GlassCircleButton
import com.droidosgram.app.ui.components.PremiumStar
import com.droidosgram.app.ui.components.PrimaryButton
import com.droidosgram.app.ui.components.RowDivider
import com.droidosgram.app.ui.components.SectionCard
import com.droidosgram.app.ui.components.SettingsRow
import com.droidosgram.app.ui.components.VerifiedBadge
import com.droidosgram.app.ui.components.chromeBlur
import com.droidosgram.app.ui.components.statusBarTopPadding
import com.droidosgram.app.ui.theme.DroidTheme
import com.droidosgram.app.ui.theme.TextStyles
import com.droidosgram.app.ui.theme.glassSurface
import com.droidosgram.app.ui.theme.iosBackground
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@Composable
fun ProfileScreen(
    chatId: Long,
    engine: TdEngine,
    onBack: () -> Unit,
    onOpenChat: (Long) -> Unit,
) {
    val colors = DroidTheme.colors
    val profileState by engine.profile.collectAsState()
    val me by engine.me.collectAsState()
    val hazeState = rememberHazeState()
    val hazeInput = remember(hazeState) { HazeInput.Sources(hazeState) }

    LaunchedEffect(chatId) {
        engine.openProfile(chatId)
    }
    DisposableEffect(chatId) {
        onDispose { engine.closeProfile() }
    }

    val profile: PeerProfile? = profileState?.takeIf { it.chatId == chatId }
    val title = if (profile?.isChannel == true) "Channel Info" else if (profile?.isGroup == true) "Group Info" else "Profile"

    Box(modifier = Modifier.fillMaxSize().iosBackground()) {
        Box(modifier = Modifier.fillMaxSize().hazeSource(hazeState)) {
            if (profile == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.accent, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = statusBarTopPadding() + 68.dp,
                            bottom = 28.dp,
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Avatar(
                        title = profile.title,
                        path = profile.avatarPath,
                        size = 108.dp,
                        isSaved = profile.isPrivate && profile.peerId == me?.id,
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EmojiText(
                            text = profile.title,
                            style = TextStyles.title,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (profile.isVerified) {
                            Spacer(Modifier.width(5.dp))
                            VerifiedBadge(size = 20.dp)
                        }
                        if (profile.isPremium) {
                            Spacer(Modifier.width(4.dp))
                            PremiumStar(size = 20.dp)
                        }
                    }
                    if (profile.subtitle.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        EmojiText(text = profile.subtitle, style = TextStyles.callout, color = colors.textSecondary)
                    }
                    if (profile.username != null) {
                        Spacer(Modifier.height(4.dp))
                        EmojiText(text = "@${profile.username}", style = TextStyles.callout, color = colors.accent)
                    }

                    if (profile.isLoading) {
                        Spacer(Modifier.height(12.dp))
                        CircularProgressIndicator(color = colors.accent, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    }

                    Spacer(Modifier.height(20.dp))

                    if (!profile.bio.isNullOrBlank()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassSurface(shape = RoundedCornerShape(22.dp))
                                .padding(16.dp),
                        ) {
                            Text(text = "About", style = TextStyles.captionMedium, color = colors.textSecondary)
                            Spacer(Modifier.height(6.dp))
                            EmojiText(text = profile.bio, style = TextStyles.body, color = colors.textPrimary)
                        }
                        Spacer(Modifier.height(12.dp))
                    }

                    SectionCard {
                        if (!profile.username.isNullOrBlank()) {
                            SettingsRow(
                                icon = Icons.Rounded.AlternateEmail,
                                title = "Username",
                                subtitle = "@${profile.username}",
                                showChevron = false,
                            )
                        }
                        if (!profile.phone.isNullOrBlank()) {
                            if (!profile.username.isNullOrBlank()) RowDivider()
                            SettingsRow(
                                icon = Icons.Rounded.Phone,
                                title = "Phone",
                                subtitle = profile.phone,
                                showChevron = false,
                            )
                        }
                        if (profile.isChannel || profile.isGroup) {
                            if (!profile.username.isNullOrBlank() || !profile.phone.isNullOrBlank()) RowDivider()
                            SettingsRow(
                                icon = Icons.Rounded.Groups,
                                title = if (profile.isChannel) "Subscribers" else "Members",
                                subtitle = profile.members.toString(),
                                showChevron = false,
                            )
                        }
                        if (profile.isPrivate) {
                            if (!profile.username.isNullOrBlank() || !profile.phone.isNullOrBlank()) RowDivider()
                            SettingsRow(
                                icon = Icons.Rounded.Info,
                                title = "Account type",
                                subtitle = if (profile.isPremium) "Telegram Premium" else "Telegram user",
                                showChevron = false,
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                    PrimaryButton(
                        text = if (profile.isPrivate) "Open Chat" else "Back to Chat",
                        icon = Icons.AutoMirrored.Rounded.Chat,
                        onClick = { onOpenChat(profile.chatId) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .chromeBlur(hazeState, ChromeFade.Bottom)
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassCircleButton(
                input = hazeInput,
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
                size = 42.dp,
            )
            Spacer(Modifier.width(10.dp))
            Text(text = title, style = TextStyles.headline, color = colors.textPrimary)
        }
    }
}
