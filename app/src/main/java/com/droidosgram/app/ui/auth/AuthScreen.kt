package com.droidosgram.app.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidosgram.app.core.AuthState
import com.droidosgram.app.core.TdEngine
import com.droidosgram.app.ui.components.ErrorBanner
import com.droidosgram.app.ui.components.GlassButton
import com.droidosgram.app.ui.components.GlassTextField
import com.droidosgram.app.ui.components.PrimaryButton
import com.droidosgram.app.ui.components.liquidGlass
import com.droidosgram.app.ui.theme.DroidTheme
import com.droidosgram.app.ui.theme.TextStyles
import com.droidosgram.app.ui.theme.glassSurface
import com.droidosgram.app.ui.theme.iosBackground
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@Composable
fun AuthScreen(engine: TdEngine, state: AuthState) {
    val colors = DroidTheme.colors
    val scroll = rememberScrollState()
    val hazeState = rememberHazeState()
    val hazeInput = remember(hazeState) { HazeInput.Sources(hazeState) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        // Background layer sampled by the liquid-glass auth card.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .iosBackground()
                .hazeSource(hazeState),
        ) {
            // Soft decorative glass orbs, purely visual.
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 40.dp)
                    .offset(x = 30.dp)
                    .size(190.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(colors.accent.copy(alpha = 0.38f), colors.accent.copy(alpha = 0.0f)),
                        ),
                        RoundedCornerShape(100.dp),
                    ),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = 90.dp)
                    .offset(x = (-40).dp)
                    .size(220.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFFBF5AF2).copy(alpha = 0.28f), Color.Transparent),
                        ),
                        RoundedCornerShape(110.dp),
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(scroll)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(56.dp))

            BrandMark()

            Spacer(Modifier.height(18.dp))
            Text(
                text = "DroidOSGram",
                style = TextStyles.largeTitle.copy(fontSize = 36.sp),
                color = colors.textPrimary,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Telegram, with a liquid glass finish.",
                style = TextStyles.callout,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(38.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(
                        input = hazeInput,
                        shape = ContinuousRoundedCornerShape(30.dp),
                    )
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (state) {
                    is AuthState.WaitPhone -> PhoneForm(engine, state)
                    is AuthState.WaitCode -> CodeForm(engine, state)
                    is AuthState.WaitPassword -> PasswordForm(engine, state)
                    is AuthState.Fatal -> FatalForm(engine, state)
                    else -> LoadingForm(state)
                }
            }

            Spacer(Modifier.height(26.dp))
            Text(
                text = "Third-party Telegram client built on official TDLib.",
                style = TextStyles.caption,
                color = colors.textTertiary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun BrandMark() {
    val colors = DroidTheme.colors
    Box(
        modifier = Modifier
            .size(92.dp)
            .background(
                Brush.linearGradient(listOf(colors.accentSecondary, colors.accent)),
                RoundedCornerShape(28.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .glassSurface(shape = RoundedCornerShape(20.dp), tint = Color.White.copy(alpha = 0.22f), borderColor = Color.White.copy(alpha = 0.45f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Phone,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(32.dp),
            )
        }
    }
}

@Composable
private fun LoadingForm(state: AuthState) {
    val colors = DroidTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        if (state is AuthState.LoggedOut) {
            Text(text = "Signed out", style = TextStyles.title, color = colors.textPrimary)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "You've been signed out of DroidOSGram. Close and reopen the app to sign in with another account.",
                style = TextStyles.callout,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            return@Column
        }
        CircularProgressIndicator(color = colors.accent, strokeWidth = 3.dp, modifier = Modifier.size(30.dp))
        Spacer(Modifier.height(16.dp))
        val label = when (state) {
            is AuthState.Starting -> "Starting Telegram…"
            is AuthState.LoggingOut -> "Signing out…"
            else -> "Loading…"
        }
        Text(text = label, style = TextStyles.body, color = colors.textSecondary)
    }
}

@Composable
private fun PhoneForm(engine: TdEngine, state: AuthState.WaitPhone) {
    val colors = DroidTheme.colors
    var phone by rememberSaveable { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = "Your phone number", style = TextStyles.title, color = colors.textPrimary)
        Spacer(Modifier.height(6.dp))
        Text(
            text = "We'll send a login code to your Telegram app, not by SMS.",
            style = TextStyles.footnote,
            color = colors.textSecondary,
        )
        Spacer(Modifier.height(18.dp))
        GlassTextField(
            value = phone,
            onValueChange = { input ->
                phone = input.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }.take(22)
            },
            placeholder = "+1 555 010 1234",
            leadingIcon = Icons.Rounded.Phone,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
            onDone = { if (!state.busy) engine.submitPhone(phone) },
            modifier = Modifier.fillMaxWidth(),
        )
        if (state.error != null) {
            Spacer(Modifier.height(12.dp))
            ErrorBanner(state.error)
        }
        Spacer(Modifier.height(18.dp))
        PrimaryButton(
            text = "Continue",
            onClick = { engine.submitPhone(phone) },
            enabled = phone.isNotBlank(),
            busy = state.busy,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = "Only sign in with an account you own.",
            style = TextStyles.caption,
            color = colors.textTertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun CodeForm(engine: TdEngine, state: AuthState.WaitCode) {
    val colors = DroidTheme.colors
    var code by rememberSaveable { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = "Enter the code", style = TextStyles.title, color = colors.textPrimary)
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Sent to ${state.phone.ifBlank { "your Telegram app" }}.",
            style = TextStyles.footnote,
            color = colors.textSecondary,
        )
        Spacer(Modifier.height(18.dp))
        GlassTextField(
            value = code,
            onValueChange = { input -> code = input.filter { it.isDigit() }.take(8) },
            placeholder = "Login code",
            leadingIcon = Icons.Rounded.Lock,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
            onDone = { if (!state.busy) engine.submitCode(code) },
            modifier = Modifier.fillMaxWidth(),
        )
        if (state.error != null) {
            Spacer(Modifier.height(12.dp))
            ErrorBanner(state.error)
        }
        Spacer(Modifier.height(18.dp))
        PrimaryButton(
            text = "Continue",
            onClick = { engine.submitCode(code) },
            enabled = code.isNotBlank(),
            busy = state.busy,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = "The code also arrives in Telegram's official apps. Never share it with anyone.",
            style = TextStyles.caption,
            color = colors.textTertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PasswordForm(engine: TdEngine, state: AuthState.WaitPassword) {
    val colors = DroidTheme.colors
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = "Two-step verification", style = TextStyles.title, color = colors.textPrimary)
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (state.hint.isNullOrBlank()) "Enter your cloud password to finish signing in."
            else "Hint: ${state.hint}",
            style = TextStyles.footnote,
            color = colors.textSecondary,
        )
        Spacer(Modifier.height(18.dp))
        GlassTextField(
            value = password,
            onValueChange = { password = it },
            placeholder = "Password",
            leadingIcon = Icons.Rounded.Lock,
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            onDone = { if (!state.busy) engine.submitPassword(password) },
            trailing = {
                IconButton(onClick = { visible = !visible }) {
                    Icon(
                        imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (visible) "Hide password" else "Show password",
                        tint = colors.textSecondary,
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        if (state.error != null) {
            Spacer(Modifier.height(12.dp))
            ErrorBanner(state.error)
        }
        Spacer(Modifier.height(18.dp))
        PrimaryButton(
            text = "Continue",
            onClick = { engine.submitPassword(password) },
            enabled = password.isNotEmpty(),
            busy = state.busy,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Your password is sent only to Telegram to unlock the encrypted session.",
            style = TextStyles.caption,
            color = colors.textTertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun FatalForm(engine: TdEngine, state: AuthState.Fatal) {
    val colors = DroidTheme.colors
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = "Can't continue", style = TextStyles.title, color = colors.textPrimary)
        Spacer(Modifier.height(8.dp))
        ErrorBanner(state.message)
        Spacer(Modifier.height(18.dp))
        GlassButton(
            text = "Try again",
            icon = Icons.Rounded.Refresh,
            onClick = { engine.retry() },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
