package com.droidosgram.app.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidosgram.app.core.data.AuthState
import com.droidosgram.app.ui.components.GlassCircleButton
import com.droidosgram.app.ui.components.HapticStyle
import com.droidosgram.app.ui.components.IosButton
import com.droidosgram.app.ui.components.IosButtonStyle
import com.droidosgram.app.ui.components.IosSpinner
import com.droidosgram.app.ui.components.IosTextField
import com.droidosgram.app.ui.components.iosPressable
import com.droidosgram.app.ui.onboarding.AppMark
import com.droidosgram.app.ui.theme.IosTheme

@Composable
fun AuthScreen(
    authState: AuthState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSubmitPhone: (String) -> Unit,
    onSubmitCode: (String) -> Unit,
    onSubmitPassword: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IosTheme.colors
    BackHandler(onBack = onBack)

    // Official Telegram sign-in: plain canvas, floating glass back control,
    // centered mark, bold heading and filled inputs.
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Box(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
            GlassCircleButton(
                onClick = onBack,
                size = 42.dp,
                strong = true,
                elevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 14.dp, top = 6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Back",
                    tint = colors.label,
                    modifier = Modifier.size(26.dp),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(58.dp))
                AppMark(size = 68.dp)
                Spacer(Modifier.height(26.dp))

                when (authState) {
                    AuthState.Initializing -> StatusMessage(
                        title = "Connecting to Telegram",
                        message = "Starting the official TDLib engine on this device…",
                        loading = true,
                    )

                    AuthState.LoggingOut -> StatusMessage(
                        title = "Signing out",
                        message = "Closing your Telegram session securely…",
                        loading = true,
                    )

                    AuthState.LoggedOut -> StatusMessage(
                        title = "Signed out",
                        message = "You have been signed out of Telegram.",
                        loading = false,
                    )

                    is AuthState.Fatal -> FatalContent(
                        message = authState.message,
                        onRetry = onRetry,
                        onBack = onBack,
                    )

                    is AuthState.WaitPhone -> PhoneContent(
                        error = authState.error,
                        onSubmit = onSubmitPhone,
                    )

                    is AuthState.WaitCode -> CodeContent(
                        phone = authState.phone,
                        error = authState.error,
                        onSubmit = onSubmitCode,
                    )

                    is AuthState.WaitPassword -> PasswordContent(
                        hint = authState.hint,
                        error = authState.error,
                        onSubmit = onSubmitPassword,
                    )

                    AuthState.Ready -> Unit
                }
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun AuthHeading(
    title: String,
    message: String,
) {
    val colors = IosTheme.colors
    Text(
        text = title,
        color = colors.label,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = message,
        color = colors.secondaryLabel,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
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
private fun AuthForm(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 480.dp),
    ) {
        content()
    }
}

@Composable
private fun ErrorBox(message: String) {
    val colors = IosTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.destructive.copy(alpha = 0.12f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = colors.destructive,
            modifier = Modifier.size(19.dp).padding(top = 1.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = message,
            color = colors.destructive,
            fontSize = 13.5.sp,
            lineHeight = 18.sp,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun PhoneContent(
    error: String?,
    onSubmit: (String) -> Unit,
) {
    val colors = IosTheme.colors
    var phone by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }
    LaunchedEffect(error) {
        if (error == null) submitting = false
    }

    AuthHeading(
        title = "Your Phone Number",
        message = "Enter your phone number in international format. Telegram will send you a login code.",
    )
    Spacer(Modifier.height(24.dp))
    AuthForm {
        FieldLabel("Phone Number")
        IosTextField(
            value = phone,
            onValueChange = { value ->
                phone = value.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' || it == '(' || it == ')' }.take(24)
                localError = null
            },
            placeholder = "+1 555 555 0132",
            keyboardType = KeyboardType.Phone,
            imeAction = ImeAction.Done,
            onImeAction = {
                val digits = phone.count { it.isDigit() }
                if (digits < 5) {
                    localError = "Enter a valid phone number with country code."
                } else if (!submitting) {
                    submitting = true
                    onSubmit(phone.trim())
                }
            },
            leadingIcon = Icons.Rounded.Lock,
        )
        val shownError = localError ?: error
        if (shownError != null) {
            Spacer(Modifier.height(12.dp))
            ErrorBox(shownError)
        }
        Spacer(Modifier.height(16.dp))
        IosButton(
            text = "Continue",
            loading = submitting,
            onClick = {
                val digits = phone.count { it.isDigit() }
                if (digits < 5) {
                    localError = "Enter a valid phone number with country code."
                } else {
                    submitting = true
                    onSubmit(phone.trim())
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
    Spacer(Modifier.height(16.dp))
    Text(
        text = "Your phone number is sent directly to Telegram. DroidOS-Gram never stores it on a server.",
        color = colors.tertiaryLabel,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 12.dp),
    )
}

@Composable
private fun CodeContent(
    phone: String,
    error: String?,
    onSubmit: (String) -> Unit,
) {
    val colors = IosTheme.colors
    var code by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }
    LaunchedEffect(error, phone) {
        if (error != null) {
            code = ""
            submitting = false
        }
    }

    AuthHeading(
        title = "Enter Code",
        message = "We sent a login code to $phone. Enter it below to continue.",
    )
    Spacer(Modifier.height(24.dp))
    AuthForm {
        FieldLabel("Login Code")
        IosTextField(
            value = code,
            onValueChange = { value ->
                code = value.filter { it.isDigit() }.take(7)
                localError = null
            },
            placeholder = "12345",
            keyboardType = KeyboardType.NumberPassword,
            imeAction = ImeAction.Done,
            onImeAction = {
                if (code.length < 5) {
                    localError = "Telegram login codes have 5 to 7 digits."
                } else if (!submitting) {
                    submitting = true
                    onSubmit(code)
                }
            },
            leadingIcon = Icons.Rounded.Lock,
        )
        val shownError = localError ?: error
        if (shownError != null) {
            Spacer(Modifier.height(12.dp))
            ErrorBox(shownError)
        }
        Spacer(Modifier.height(16.dp))
        IosButton(
            text = "Continue",
            loading = submitting,
            onClick = {
                if (code.length < 5) {
                    localError = "Telegram login codes have 5 to 7 digits."
                } else {
                    submitting = true
                    onSubmit(code)
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
    Spacer(Modifier.height(16.dp))
    Text(
        text = "Codes are issued by Telegram and never stored by DroidOS-Gram.",
        color = colors.tertiaryLabel,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun PasswordContent(
    hint: String?,
    error: String?,
    onSubmit: (String) -> Unit,
) {
    val colors = IosTheme.colors
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }
    LaunchedEffect(error) {
        if (error != null) {
            password = ""
            submitting = false
        }
    }

    AuthHeading(
        title = "Two-Step Verification",
        message = "Your account is protected with an additional password. Enter it to finish signing in.",
    )
    if (hint != null) {
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(colors.accentSoft)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Hint: $hint",
                color = colors.accent,
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
            )
        }
    }
    Spacer(Modifier.height(24.dp))
    AuthForm {
        FieldLabel("Password")
        IosTextField(
            value = password,
            onValueChange = { password = it.take(120); if (error == null) submitting = false },
            placeholder = "Your password",
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            leadingIcon = Icons.Rounded.Lock,
            onImeAction = {
                if (password.isNotEmpty() && !submitting) {
                    submitting = true
                    onSubmit(password)
                }
            },
            trailing = {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .iosPressable(haptic = HapticStyle.Light, pressScale = 0.9f, onClick = { visible = !visible }),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (visible) "Hide password" else "Show password",
                        tint = colors.secondaryLabel,
                        modifier = Modifier.size(20.dp),
                    )
                }
            },
        )
        if (error != null) {
            Spacer(Modifier.height(12.dp))
            ErrorBox(error)
        }
        Spacer(Modifier.height(16.dp))
        IosButton(
            text = "Continue",
            loading = submitting,
            enabled = password.isNotEmpty(),
            onClick = {
                submitting = true
                onSubmit(password)
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun StatusMessage(
    title: String,
    message: String,
    loading: Boolean,
) {
    Spacer(Modifier.height(20.dp))
    if (loading) {
        IosSpinner(size = 34.dp)
        Spacer(Modifier.height(22.dp))
    }
    AuthHeading(title = title, message = message)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun FatalContent(
    message: String,
    onRetry: () -> Unit,
    onBack: () -> Unit,
) {
    AuthHeading(title = "Couldn't Sign In", message = "Telegram couldn't complete the request.")
    Spacer(Modifier.height(24.dp))
    AuthForm {
        ErrorBox(message)
        Spacer(Modifier.height(16.dp))
        IosButton(
            text = "Try Again",
            icon = Icons.Rounded.Refresh,
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        IosButton(
            text = "Back to Welcome",
            style = IosButtonStyle.Secondary,
            onClick = onBack,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
