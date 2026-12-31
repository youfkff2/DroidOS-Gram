package com.droidosgram.app.ui.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidosgram.app.R
import com.droidosgram.app.ui.components.IosButton
import com.droidosgram.app.ui.components.IosButtonStyle
import com.droidosgram.app.ui.components.IosSheet
import com.droidosgram.app.ui.components.IosTextField
import com.droidosgram.app.ui.components.SheetHeader
import com.droidosgram.app.ui.theme.IosTheme

/**
 * Original DroidOS-Gram mark: a white chat bubble with three dots on an iOS-style
 * blue squircle. Drawn from our own vector so no third-party artwork is used.
 */
@Composable
fun AppMark(
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = size * 0.16f,
                shape = RoundedCornerShape(size * 0.235f),
                ambientColor = Color(0x660A6CFF),
                spotColor = Color(0x660A6CFF),
            )
            .clip(RoundedCornerShape(size * 0.235f))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF33A4FF), Color(0xFF0A7AFF), Color(0xFF3B5BFF)),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_splash_mark),
            contentDescription = "DroidOS-Gram",
            modifier = Modifier.fillMaxSize().padding(size * 0.05f),
        )
    }
}

@Composable
fun WelcomeScreen(
    missingConfig: Boolean,
    demoAvailable: Boolean,
    debugBuild: Boolean,
    onSignIn: () -> Unit,
    onTryDemo: () -> Unit,
    onDismissMissingConfig: () -> Unit,
    onSaveCredentials: (String, String) -> String?,
    onShowBanner: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IosTheme.colors
    // Official Telegram onboarding: plain canvas, centred logo + wordmark,
    // solid blue primary action anchored near the bottom.
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            val compact = maxHeight < 680.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.weight(if (compact) 0.5f else 0.72f))
                AppMark(size = if (compact) 84.dp else 96.dp)
                Spacer(Modifier.height(if (compact) 16.dp else 22.dp))
                Text(
                    text = "DroidOS-Gram",
                    color = colors.label,
                    fontSize = if (compact) 30.sp else 33.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Telegram for Android, crafted with the clarity and quiet Liquid Glass of iPhone.",
                    color = colors.secondaryLabel,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
                Spacer(Modifier.weight(1f))
                IosButton(
                    text = "Sign in with Telegram",
                    onClick = onSignIn,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (demoAvailable) {
                    Spacer(Modifier.height(10.dp))
                    IosButton(
                        text = "Try Demo Mode",
                        style = IosButtonStyle.Tinted,
                        onClick = onTryDemo,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Debug builds only · sample data, never connected to Telegram",
                        color = colors.secondaryLabel,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Independent client. Not affiliated with Telegram or Apple.",
                    color = colors.tertiaryLabel,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    if (missingConfig) {
        CredentialsSheet(
            demoAvailable = demoAvailable,
            debugBuild = debugBuild,
            onDismiss = onDismissMissingConfig,
            onTryDemo = onTryDemo,
            onSaveCredentials = onSaveCredentials,
            onShowBanner = onShowBanner,
        )
    }
}

@Composable
private fun CredentialsSheet(
    demoAvailable: Boolean,
    debugBuild: Boolean,
    onDismiss: () -> Unit,
    onTryDemo: () -> Unit,
    onSaveCredentials: (String, String) -> String?,
    onShowBanner: (String, Boolean) -> Unit,
) {
    val colors = IosTheme.colors
    var apiId by remember { mutableStateOf("") }
    var apiHash by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { error = null }

    IosSheet(onDismiss = onDismiss) {
        SheetHeader(
            title = "Telegram API Credentials",
            subtitle = if (debugBuild) "Debug setup" else "Not configured in this build",
            onClose = onDismiss,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
        ) {
            if (debugBuild) {
                Text(
                    text = "Real mode talks directly to Telegram using the official TDLib. Create an application at my.telegram.org to get an API ID and API hash, then enter them below.",
                    color = colors.secondaryLabel,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "API ID",
                    color = colors.secondaryLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
                )
                IosTextField(
                    value = apiId,
                    onValueChange = { value -> apiId = value.filter { it.isDigit() }.take(12) },
                    placeholder = "12345678",
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "API Hash",
                    color = colors.secondaryLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
                )
                IosTextField(
                    value = apiHash,
                    onValueChange = { apiHash = it.trim().take(80) },
                    placeholder = "32-character hexadecimal hash",
                    imeAction = ImeAction.Done,
                    onImeAction = {
                        if (!submitting) {
                            val result = onSaveCredentials(apiId, apiHash)
                            if (result != null) error = result else submitting = true
                        }
                    },
                )
                if (error != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = error.orEmpty(),
                        color = colors.destructive,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
                Spacer(Modifier.height(20.dp))
                IosButton(
                    text = "Continue",
                    loading = submitting,
                    onClick = {
                        val result = onSaveCredentials(apiId, apiHash)
                        if (result != null) {
                            error = result
                        } else {
                            error = null
                            submitting = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "In debug builds these credentials are kept only in this app's private storage on this device. Never commit real credentials to the repository.",
                    color = colors.tertiaryLabel,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
                if (demoAvailable) {
                    Spacer(Modifier.height(18.dp))
                    IosButton(
                        text = "Try Demo Mode instead",
                        style = IosButtonStyle.Tinted,
                        onClick = {
                            submitting = false
                            onTryDemo()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                Text(
                    text = "This build does not include Telegram API credentials, so real mode is unavailable. Build the app with the TELEGRAM_API_ID and TELEGRAM_API_HASH Gradle properties (or environment variables) to sign in with a real account.",
                    color = colors.secondaryLabel,
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                )
                Spacer(Modifier.height(20.dp))
                IosButton(
                    text = "Back",
                    style = IosButtonStyle.Secondary,
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Demo Mode is never included in release builds.",
                    color = colors.tertiaryLabel,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
