package com.droidosgram.app.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidosgram.app.core.data.RepositoryMode
import com.droidosgram.app.core.data.TelegramRepository
import com.droidosgram.app.core.model.UserProfile
import com.droidosgram.app.ui.components.Avatar
import com.droidosgram.app.ui.components.EmptyState
import com.droidosgram.app.ui.components.GroupedCard
import com.droidosgram.app.ui.components.IosDivider
import com.droidosgram.app.ui.components.IosSpinner
import com.droidosgram.app.ui.components.IosTextField
import com.droidosgram.app.ui.components.IosTopBar
import com.droidosgram.app.ui.components.iosPressable
import com.droidosgram.app.ui.theme.IosTheme
import kotlinx.coroutines.launch

@Composable
fun EditProfileScreen(
    user: UserProfile?,
    repo: TelegramRepository,
    onBack: () -> Unit,
    onShowBanner: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IosTheme.colors
    val groupedBackground = if (colors.isDark) colors.background else colors.fill
    val scope = rememberCoroutineScope()
    BackHandler(onBack = onBack)

    if (user == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(groupedBackground),
        ) {
            IosTopBar(title = "Edit Profile", onBack = onBack)
            EmptyState(
                icon = Icons.Rounded.Person,
                title = "Profile Unavailable",
                message = "Your profile details haven't loaded yet. Go back and try again in a moment.",
                modifier = Modifier.padding(top = 60.dp),
            )
        }
        return
    }

    var firstName by rememberSaveable(user.id) { mutableStateOf(user.firstName) }
    var lastName by rememberSaveable(user.id) { mutableStateOf(user.lastName) }
    var bio by rememberSaveable(user.id) { mutableStateOf(user.bio.orEmpty()) }
    var saving by rememberSaveable { mutableStateOf(false) }

    val canSave = firstName.isNotBlank() && !saving
    val dirty = firstName.trim() != user.firstName ||
        lastName.trim() != user.lastName ||
        bio.trim() != user.bio.orEmpty()

    fun save() {
        if (!canSave) return
        saving = true
        scope.launch {
            val ok = repo.updateProfile(firstName, lastName, bio)
            saving = false
            if (ok) {
                onShowBanner("Profile updated", false)
                onBack()
            } else {
                onShowBanner("Couldn't update your profile", true)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(groupedBackground)
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
    ) {
        IosTopBar(
            title = "Edit Profile",
            onBack = onBack,
            trailing = {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .iosPressable(
                            enabled = canSave,
                            haptic = com.droidosgram.app.ui.components.HapticStyle.Light,
                            pressScale = 0.94f,
                            highlightColor = colors.fill,
                            onClick = { save() },
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (saving) {
                        IosSpinner(size = 18.dp)
                    } else {
                        Text(
                            text = "Save",
                            color = colors.accent.copy(alpha = if (canSave) 1f else 0.4f),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(18.dp))
            Avatar(
                title = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ").ifBlank { user.fullName },
                colorIndex = user.colorIndex,
                size = 88.dp,
                ringColor = colors.avatarRing,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (dirty) "Unsaved changes" else "Your profile",
                color = if (dirty) colors.warning else colors.tertiaryLabel,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(18.dp))

            GroupedCard {
                Column(modifier = Modifier.padding(14.dp)) {
                    FieldLabel("First Name")
                    IosTextField(
                        value = firstName,
                        onValueChange = { firstName = it.replace("\n", "").take(64) },
                        placeholder = "First name",
                        imeAction = ImeAction.Next,
                    )
                    Spacer(Modifier.height(14.dp))
                    FieldLabel("Last Name")
                    IosTextField(
                        value = lastName,
                        onValueChange = { lastName = it.replace("\n", "").take(64) },
                        placeholder = "Last name (optional)",
                        imeAction = ImeAction.Next,
                    )
                    Spacer(Modifier.height(14.dp))
                    FieldLabel("Bio")
                    IosTextField(
                        value = bio,
                        onValueChange = { if (it.length <= 140) bio = it },
                        placeholder = "A few words about you (optional)",
                        singleLine = false,
                        maxLines = 4,
                        minHeight = 96.dp,
                        imeAction = ImeAction.Default,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${bio.length}/140",
                        color = colors.tertiaryLabel,
                        fontSize = 11.5.sp,
                        modifier = Modifier.align(Alignment.End).padding(top = 4.dp, end = 2.dp),
                    )
                }
                if (!user.username.isNullOrBlank() || !user.phone.isNullOrBlank()) {
                    IosDivider(inset = 14.dp)
                    Column(modifier = Modifier.padding(14.dp)) {
                        if (!user.username.isNullOrBlank()) {
                            InfoField(label = "Username", value = "@${user.username}")
                        }
                        if (!user.username.isNullOrBlank() && !user.phone.isNullOrBlank()) {
                            Spacer(Modifier.height(12.dp))
                        }
                        if (!user.phone.isNullOrBlank()) {
                            InfoField(label = "Phone", value = user.phone.orEmpty())
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Username and phone number can't be changed here yet.",
                            color = colors.tertiaryLabel,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = if (repo.mode == RepositoryMode.Demo) {
                    "Demo Mode: changes only affect this sample profile for the current session."
                } else {
                    "Changes are saved to your Telegram account."
                },
                color = colors.tertiaryLabel,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        color = IosTheme.colors.secondaryLabel,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
    )
}

@Composable
private fun InfoField(label: String, value: String) {
    val colors = IosTheme.colors
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            color = colors.secondaryLabel,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            color = colors.label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}
