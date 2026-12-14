package `in`.raahi.app.ui.screens.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import `in`.raahi.app.ui.components.FuturisticHudBackdrop
import `in`.raahi.app.ui.components.RaahiBrandHeader
import `in`.raahi.app.ui.theme.RaahiBg
import `in`.raahi.app.ui.theme.RaahiBodyFont
import `in`.raahi.app.ui.theme.RaahiBorder
import `in`.raahi.app.ui.theme.RaahiBrandGradient
import `in`.raahi.app.ui.theme.RaahiDisplayFont
import `in`.raahi.app.ui.theme.RaahiElectricLime
import `in`.raahi.app.ui.theme.RaahiGlass
import `in`.raahi.app.ui.theme.RaahiHudCyan
import `in`.raahi.app.ui.theme.RaahiIsDark
import `in`.raahi.app.ui.theme.RaahiLimeGradient
import `in`.raahi.app.ui.theme.RaahiLimeInk
import `in`.raahi.app.ui.theme.RaahiOrange
import `in`.raahi.app.ui.theme.RaahiRed
import `in`.raahi.app.ui.theme.RaahiText
import `in`.raahi.app.ui.theme.RaahiTextDim
import `in`.raahi.app.ui.theme.RaahiTextFaint

object PhoneInputHandler {
    fun processInput(current: TextFieldValue, newTfv: TextFieldValue): TextFieldValue {
        val rawInput = newTfv.text
        val digitsOnly = rawInput.filter(Char::isDigit)

        if (current.text.length == 10 && newTfv.text.length == 11 && rawInput.all { it.isDigit() }) {
            return current
        }
        if (rawInput.all { it.isDigit() } && rawInput.length <= 10) {
            return newTfv
        }
        var cleaned = digitsOnly
        if (cleaned.length == 12 && cleaned.startsWith("91")) {
            cleaned = cleaned.substring(2)
        } else if (cleaned.length == 11 && cleaned.startsWith("0")) {
            cleaned = cleaned.substring(1)
        }
        cleaned = cleaned.take(10)
        return TextFieldValue(text = cleaned, selection = TextRange(cleaned.length))
    }
}

/**
 * Futuristic Obsidian Glass Phone Login Screen.
 */
@Composable
fun PhoneLoginScreen(
    onOtpSent: (verificationId: String, phone: String) -> Unit,
    onSignedIn: (isNewUser: Boolean) -> Unit,
    viewModel: AuthViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scrollState = rememberScrollState()
    val isDark = RaahiIsDark

    var phoneInput by remember { mutableStateOf(TextFieldValue("")) }
    val rawPhone = phoneInput.text
    var errorText by remember { mutableStateOf<String?>(null) }
    var isFocused by remember { mutableStateOf(false) }

    LaunchedEffect(state) {
        when (val s = state) {
            is AuthUiState.OtpSent -> {
                errorText = null
                onOtpSent(s.verificationId, s.phone)
                viewModel.resetToEnteringPhone()
            }
            is AuthUiState.SignedIn -> {
                errorText = null
                onSignedIn(s.isNewUser)
            }
            is AuthUiState.Error -> {
                errorText = s.message
            }
            else -> {}
        }
    }

    val isValid = rawPhone.length == 10 && rawPhone.firstOrNull() in '6'..'9'
    val isSending = state is AuthUiState.SendingOtp

    fun submitPhone() {
        keyboardController?.hide()
        errorText = null
        val activity = context.findActivity()
        if (activity != null) {
            viewModel.sendOtp(rawPhone, activity)
        } else {
            errorText = "OTP service is currently unavailable. Please try again."
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RaahiBg)
    ) {
        FuturisticHudBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RaahiBrandHeader(
                        emblemSize = 36.dp,
                        wordmarkSize = 19.sp,
                        showWordmark = true,
                        animated = true,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (isDark) Color(0x1A00E5FF) else Color(0x18FF6D1F))
                            .border(0.75.dp, if (isDark) Color(0x4400E5FF) else Color(0x44FF6D1F), RoundedCornerShape(50))
                            .padding(horizontal = 11.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = "SECURE ACCESS",
                            color = if (isDark) RaahiHudCyan else RaahiOrange,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp,
                        )
                    }
                }

                Spacer(Modifier.height(42.dp))

                Text(
                    text = "Enter your\nmobile number",
                    style = TextStyle(
                        fontFamily = RaahiDisplayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        lineHeight = 36.sp,
                        color = RaahiText,
                    ),
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    text = "We’ll transmit a 6-digit verification code to connect your vehicle cockpit.",
                    style = TextStyle(
                        fontFamily = RaahiBodyFont,
                        fontSize = 14.5.sp,
                        color = RaahiTextDim,
                        lineHeight = 21.sp,
                    ),
                )

                Spacer(Modifier.height(34.dp))

                // Frosted Glass Country Code + Mobile Field
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = RaahiGlass,
                        border = BorderStroke(1.dp, RaahiBorder),
                        modifier = Modifier
                            .padding(top = 7.dp)
                            .height(60.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "IN",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = RaahiHudCyan,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "+91",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = RaahiText,
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = null,
                                tint = RaahiTextDim,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        val borderBrush = when {
                            errorText != null -> SolidColor(RaahiRed)
                            isFocused -> Brush.horizontalGradient(listOf(RaahiHudCyan, RaahiOrange))
                            rawPhone.isNotEmpty() -> SolidColor(RaahiHudCyan.copy(alpha = 0.7f))
                            else -> SolidColor(RaahiBorder)
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = RaahiGlass,
                            border = BorderStroke(if (isFocused || rawPhone.isNotEmpty()) 1.5.dp else 1.dp, borderBrush),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 7.dp)
                                .height(60.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BasicTextField(
                                    value = phoneInput,
                                    onValueChange = { newTfv ->
                                        errorText = null
                                        phoneInput = PhoneInputHandler.processInput(phoneInput, newTfv)
                                    },
                                    textStyle = TextStyle(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 18.sp,
                                        color = RaahiText,
                                        letterSpacing = 1.4.sp,
                                    ),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Done,
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = { if (isValid && !isSending) submitPhone() }
                                    ),
                                    singleLine = true,
                                    cursorBrush = SolidColor(RaahiHudCyan),
                                    modifier = Modifier
                                        .weight(1f)
                                        .onFocusChanged { isFocused = it.isFocused },
                                    decorationBox = { innerTextField ->
                                        if (phoneInput.text.isEmpty()) {
                                            Text(
                                                text = "98765 43210",
                                                style = TextStyle(
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 17.sp,
                                                    color = RaahiTextFaint,
                                                    letterSpacing = 1.4.sp,
                                                ),
                                            )
                                        }
                                        innerTextField()
                                    },
                                )

                                if (phoneInput.text.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color(0x26FFFFFF))
                                            .clickable {
                                                phoneInput = TextFieldValue("")
                                                errorText = null
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Clear",
                                            tint = RaahiTextDim,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = "MOBILE NUMBER",
                            color = when {
                                errorText != null -> RaahiRed
                                isFocused || rawPhone.isNotEmpty() -> RaahiHudCyan
                                else -> RaahiTextDim
                            },
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier
                                .padding(start = 14.dp)
                                .background(RaahiBg)
                                .padding(horizontal = 6.dp),
                        )
                    }
                }

                AnimatedVisibility(visible = errorText != null, enter = fadeIn(), exit = fadeOut()) {
                    errorText?.let { msg ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(RaahiRed.copy(alpha = 0.14f))
                                .border(1.dp, RaahiRed.copy(alpha = 0.40f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.ErrorOutline, contentDescription = "Error", tint = RaahiRed, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(msg, fontSize = 13.sp, color = RaahiRed, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                Spacer(Modifier.height(28.dp))

                // Glowing Electric Lime CTA
                val btnBrush = if (isValid && !isSending) RaahiLimeGradient
                else SolidColor(if (isDark) Color(0xFF161B29) else Color(0xFFD6E0EE))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .then(
                            if (isValid && !isSending) {
                                Modifier.shadow(14.dp, RoundedCornerShape(16.dp), spotColor = RaahiElectricLime.copy(alpha = 0.45f))
                            } else Modifier
                        )
                        .clip(RoundedCornerShape(16.dp))
                        .background(btnBrush)
                        .clickable(enabled = isValid && !isSending) { submitPhone() },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSending) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = RaahiLimeInk, strokeWidth = 2.5.dp)
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Send OTP",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = RaahiDisplayFont,
                                color = if (isValid) RaahiLimeInk else RaahiTextFaint,
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = if (isValid) RaahiLimeInk else RaahiTextFaint,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            Text(
                text = buildAnnotatedString {
                    append("By continuing you agree to Raahi’s ")
                    withStyle(SpanStyle(color = RaahiHudCyan, fontWeight = FontWeight.SemiBold)) {
                        append("Terms")
                    }
                    append(" & ")
                    withStyle(SpanStyle(color = RaahiHudCyan, fontWeight = FontWeight.SemiBold)) {
                        append("Privacy Policy")
                    }
                    append(".")
                },
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = RaahiTextDim,
                fontFamily = RaahiBodyFont,
                modifier = Modifier.padding(top = 24.dp),
            )
        }
    }
}

private fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}
