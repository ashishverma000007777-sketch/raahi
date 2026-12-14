package `in`.raahi.app.ui.screens.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import `in`.raahi.app.ui.components.FuturisticHudBackdrop
import `in`.raahi.app.ui.theme.RaahiBg
import `in`.raahi.app.ui.theme.RaahiBodyFont
import `in`.raahi.app.ui.theme.RaahiBorder
import `in`.raahi.app.ui.theme.RaahiBrandGradient
import `in`.raahi.app.ui.theme.RaahiDisplayFont
import `in`.raahi.app.ui.theme.RaahiElectricLime
import `in`.raahi.app.ui.theme.RaahiGlass
import `in`.raahi.app.ui.theme.RaahiGreen
import `in`.raahi.app.ui.theme.RaahiHudCyan
import `in`.raahi.app.ui.theme.RaahiIsDark
import `in`.raahi.app.ui.theme.RaahiLimeGradient
import `in`.raahi.app.ui.theme.RaahiLimeInk
import `in`.raahi.app.ui.theme.RaahiOrange
import `in`.raahi.app.ui.theme.RaahiRed
import `in`.raahi.app.ui.theme.RaahiText
import `in`.raahi.app.ui.theme.RaahiTextDim
import `in`.raahi.app.ui.theme.RaahiTextFaint
import kotlinx.coroutines.delay

/**
 * Futuristic Holographic 6-Digit OTP Verification Screen.
 */
@Composable
fun OtpScreen(
    verificationId: String,
    phone: String,
    onSignedIn: (isNewUser: Boolean) -> Unit,
    onBack: () -> Unit = {},
    viewModel: AuthViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val scrollState = rememberScrollState()
    val isDark = RaahiIsDark

    BackHandler {
        viewModel.resetToEnteringPhone()
        onBack()
    }

    var errorText by remember { mutableStateOf<String?>(null) }
    var resendSeconds by remember { mutableIntStateOf(60) }
    var resendTrigger by remember { mutableIntStateOf(0) }
    var currentVerificationId by remember { mutableStateOf(verificationId) }

    val otpState = remember {
        OtpInputState { completeCode ->
            keyboardController?.hide()
            viewModel.verifyOtp(currentVerificationId, phone, completeCode)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "cursor")
    val cursorAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(animation = tween(500), repeatMode = RepeatMode.Reverse),
        label = "cursorAlpha",
    )

    LaunchedEffect(resendTrigger) {
        resendSeconds = 60
        while (resendSeconds > 0) {
            delay(1000)
            resendSeconds--
        }
    }

    LaunchedEffect(state) {
        when (val s = state) {
            is AuthUiState.SignedIn -> {
                errorText = null
                onSignedIn(s.isNewUser)
            }
            is AuthUiState.OtpSent -> {
                errorText = null
                currentVerificationId = s.verificationId
                resendTrigger++
            }
            is AuthUiState.Error -> {
                errorText = s.message
            }
            else -> {}
        }
    }

    LaunchedEffect(Unit) {
        delay(200)
        focusRequester.requestFocus()
    }

    val isVerifying = state is AuthUiState.VerifyingOtp
    val isSendingResend = state is AuthUiState.SendingOtp
    val isCodeComplete = otpState.isComplete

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
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = RaahiGlass,
                    border = BorderStroke(1.dp, RaahiBorder),
                    modifier = Modifier
                        .size(42.dp)
                        .clickable {
                            viewModel.resetToEnteringPhone()
                            onBack()
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = RaahiText, modifier = Modifier.size(20.dp))
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(RaahiHudCyan.copy(alpha = 0.14f))
                        .border(0.75.dp, RaahiHudCyan.copy(alpha = 0.35f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "SMS VERIFICATION",
                        color = RaahiGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            Text(
                text = "Verify your\nnumber",
                style = TextStyle(
                    fontFamily = RaahiDisplayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 30.sp,
                    lineHeight = 36.sp,
                    color = RaahiText,
                ),
            )

            Spacer(Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Code sent to ",
                    color = RaahiTextDim,
                    fontSize = 14.5.sp,
                )
                Text(
                    text = formatPhoneForDisplay(phone),
                    color = RaahiText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.5.sp,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Edit",
                    color = RaahiHudCyan,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            viewModel.resetToEnteringPhone()
                            onBack()
                        }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }

            Spacer(Modifier.height(32.dp))

            // 6 Glowing OTP Cells
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (i in 0 until 6) {
                        val digit = otpState.digits.getOrNull(i).orEmpty()
                        val isFocused = (otpState.selectedIndex == i) ||
                            (i == 5 && otpState.selectedIndex == 6 && digit.isNotEmpty())
                        val isCurrentExpected = otpState.selectedIndex == i

                        val boxBorder = when {
                            errorText != null -> RaahiRed
                            isFocused -> RaahiOrange
                            digit.isNotEmpty() -> RaahiHudCyan
                            else -> RaahiBorder
                        }
                        val boxBg = when {
                            digit.isNotEmpty() -> if (isDark) Color(0xFF10223E) else Color(0xFFEAF7FC)
                            else -> RaahiGlass
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(60.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(boxBg)
                                .border(
                                    width = if (isFocused || digit.isNotEmpty()) 1.6.dp else 1.dp,
                                    color = boxBorder,
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clickable {
                                    otpState.selectCell(i)
                                    focusRequester.requestFocus()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (digit.isNotEmpty()) {
                                Text(
                                    text = digit,
                                    style = TextStyle(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 23.sp,
                                        color = RaahiText,
                                        textAlign = TextAlign.Center,
                                    ),
                                )
                            } else if (isCurrentExpected) {
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(22.dp)
                                        .background(RaahiHudCyan.copy(alpha = cursorAlpha))
                                )
                            }
                        }
                    }
                }

                BasicTextField(
                    value = otpState.textFieldValue,
                    onValueChange = { newTfv ->
                        errorText = null
                        otpState.onValueChanged(newTfv)
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (isCodeComplete && !isVerifying) {
                                keyboardController?.hide()
                                viewModel.verifyOtp(currentVerificationId, phone, otpState.code)
                            }
                        }
                    ),
                    modifier = Modifier
                        .size(1.dp)
                        .alpha(0f)
                        .focusRequester(focusRequester),
                )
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

            Spacer(Modifier.height(20.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isSendingResend) {
                    CircularProgressIndicator(modifier = Modifier.size(15.dp), color = RaahiHudCyan, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Sending code...", fontSize = 14.sp, color = RaahiTextDim)
                } else if (resendSeconds > 0) {
                    Text("Resend code in ", fontSize = 14.sp, color = RaahiTextDim)
                    Text(
                        text = "00:%02d".format(resendSeconds),
                        fontSize = 14.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = RaahiHudCyan,
                    )
                } else {
                    Text("Didn't receive it? ", fontSize = 14.sp, color = RaahiTextDim)
                    Text(
                        text = "Resend OTP",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = RaahiOrange,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                val activity = context.findActivity()
                                if (activity != null) {
                                    errorText = null
                                    otpState.clear()
                                    viewModel.resendOtp(phone, activity)
                                } else {
                                    errorText = "OTP service is currently unavailable. Please try again."
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            val btnBrush = if (isCodeComplete && !isVerifying) RaahiLimeGradient
            else SolidColor(if (isDark) Color(0xFF161B29) else Color(0xFFD6E0EE))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .then(
                        if (isCodeComplete && !isVerifying) {
                            Modifier.shadow(14.dp, RoundedCornerShape(16.dp), spotColor = RaahiElectricLime.copy(alpha = 0.45f))
                        } else Modifier
                    )
                    .clip(RoundedCornerShape(16.dp))
                    .background(btnBrush)
                    .clickable(enabled = isCodeComplete && !isVerifying) {
                        errorText = null
                        keyboardController?.hide()
                        viewModel.verifyOtp(currentVerificationId, phone, otpState.code)
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (isVerifying) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = RaahiLimeInk, strokeWidth = 2.5.dp)
                } else {
                    Text(
                        text = "Verify & Enter Cockpit",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = RaahiDisplayFont,
                        color = if (isCodeComplete) RaahiLimeInk else RaahiTextFaint,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = Icons.Outlined.VerifiedUser,
                    contentDescription = null,
                    tint = RaahiGreen,
                    modifier = Modifier.padding(top = 2.dp).size(17.dp),
                )
                Text(
                    text = "Never share this code with anyone, including Raahi staff.",
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = RaahiTextDim,
                    fontFamily = RaahiBodyFont,
                )
            }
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

private fun formatPhoneForDisplay(phone: String): String {
    val clean = phone.filter(Char::isDigit)
    val number = if (clean.startsWith("91") && clean.length == 12) clean.drop(2) else clean
    return if (number.length == 10) "+91 ${number.take(5)} ${number.drop(5)}" else phone
}
