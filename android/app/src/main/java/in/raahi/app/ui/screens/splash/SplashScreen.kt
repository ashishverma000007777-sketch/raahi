package `in`.raahi.app.ui.screens.splash

import android.app.Activity
import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import `in`.raahi.app.R
import `in`.raahi.app.ui.theme.RaahiBodyFont
import `in`.raahi.app.ui.theme.RaahiCoral
import `in`.raahi.app.ui.theme.RaahiDisplayFont
import `in`.raahi.app.ui.theme.RaahiObsidian
import `in`.raahi.app.ui.theme.RaahiOrange

/**
 * Brand launch screen backed by real startup initialization in [SplashViewModel].
 * - Smooth progress animation reflecting actual bootstrap state
 * - Automatically navigates once real loading completes (zero fake delays)
 */
@Composable
fun RaahiSplashScreen(
    onFinished: () -> Unit,
    viewModel: SplashViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val reduceMotion = remember { animationsDisabled(context) }
    val finish by rememberUpdatedState(onFinished)
    val uiState by viewModel.uiState.collectAsState()

    val logoAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val logoScale = remember { Animatable(if (reduceMotion) 1f else 0.94f) }
    val executiveEase = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }

    val smoothProgress by animateFloatAsState(
        targetValue = uiState.progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 240, easing = FastOutSlowInEasing),
        label = "splashLoadingBar"
    )

    var finishDispatched by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            logoAlpha.animateTo(1f, tween(280, easing = executiveEase))
            logoScale.animateTo(1f, tween(320, easing = executiveEase))
        }
        viewModel.runBootstrap()
    }

    LaunchedEffect(uiState.isComplete, smoothProgress) {
        if (!finishDispatched && uiState.isComplete && (reduceMotion || smoothProgress >= 0.98f)) {
            finishDispatched = true
            finish()
        }
    }

    SplashSystemBars()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RaahiObsidian),
    ) {
        // Restrained radial ambient depth behind emblem
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.45f)
            val radius = size.width * 0.62f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x14FF4D5A), Color.Transparent),
                    center = center,
                    radius = radius,
                ),
                center = center,
                radius = radius,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_splash_logo),
                contentDescription = "Raahi",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(86.dp)
                    .graphicsLayer {
                        alpha = logoAlpha.value
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                    },
            )

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Raahi",
                style = TextStyle(
                    fontFamily = RaahiDisplayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 36.sp,
                    color = Color(0xFFFAF7F8),
                    letterSpacing = 0.8.sp,
                ),
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Smooth Loading Bar
            Box(
                modifier = Modifier
                    .width(196.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF231B2A))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val drawnWidth = size.width * smoothProgress.coerceIn(0f, 1f)
                    if (drawnWidth > 0f) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(listOf(RaahiCoral, RaahiOrange)),
                            topLeft = Offset.Zero,
                            size = Size(drawnWidth, size.height),
                            cornerRadius = CornerRadius(size.height, size.height),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = uiState.statusText,
                style = TextStyle(
                    fontFamily = RaahiBodyFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = Color(0xFFA89CA4),
                    letterSpacing = 0.3.sp,
                ),
            )
        }

        Text(
            text = "SMART MOBILITY  ·  ROADSIDE CARE",
            style = TextStyle(
                fontFamily = RaahiBodyFont,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                color = Color(0xFF8F858D),
                letterSpacing = 1.6.sp,
            ),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 30.dp),
        )
    }
}

@Composable
private fun SplashSystemBars() {
    val view = LocalView.current
    if (view.isInEditMode) return
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val insets = WindowCompat.getInsetsController(window, view)
        insets.isAppearanceLightStatusBars = false
        insets.isAppearanceLightNavigationBars = false
    }
}

private fun animationsDisabled(context: Context): Boolean {
    return runCatching {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }.getOrDefault(false)
}
