package `in`.raahi.app.ui.screens.splash

import android.app.Activity
import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import `in`.raahi.app.ui.components.RaahiRoadLogo
import `in`.raahi.app.ui.theme.RaahiBodyFont
import `in`.raahi.app.ui.theme.RaahiDisplayFont
import `in`.raahi.app.ui.theme.RaahiElectricLime
import `in`.raahi.app.ui.theme.RaahiHudCyan
import `in`.raahi.app.ui.theme.RaahiObsidian
import `in`.raahi.app.ui.theme.RaahiOrange
import kotlinx.coroutines.delay

private const val TOTAL_SPLASH_MS = 2000

/**
 * Futuristic Obsidian Cockpit Splash Screen:
 * - Rotating orbital telemetry rings around the glowing Road-R emblem
 * - Perspective cyber-highway horizon grid at bottom
 * - Neon cyan-to-orange boot telemetry bar
 */
@Composable
fun RaahiSplashScreen(onFinished: () -> Unit) {
    val context = LocalContext.current
    val reduceMotion = remember { animationsDisabled(context) }
    val progress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val finish by rememberUpdatedState(onFinished)

    val infiniteTransition = rememberInfiniteTransition(label = "splashHud")
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orbitAngle",
    )

    LaunchedEffect(Unit) {
        if (reduceMotion) {
            delay(TOTAL_SPLASH_MS.toLong())
        } else {
            progress.animateTo(1f, tween(TOTAL_SPLASH_MS, easing = LinearEasing))
        }
        finish()
    }

    SplashSystemBars()

    val p = progress.value
    val easeFast = remember(p) { FastOutSlowInEasing.transform(p.coerceIn(0f, 1f)) }
    val logoAlpha = if (reduceMotion) 1f else (easeFast / 0.35f).coerceIn(0f, 1f)
    val logoScale = if (reduceMotion) 1f else 0.88f + 0.12f * (easeFast / 0.35f).coerceIn(0f, 1f)
    val wordmarkAlpha = if (reduceMotion) 1f else FastOutSlowInEasing.transform(((p - 0.12f) / 0.35f).coerceIn(0f, 1f))
    val tagAlpha = if (reduceMotion) 1f else FastOutSlowInEasing.transform(((p - 0.25f) / 0.35f).coerceIn(0f, 1f))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RaahiObsidian),
    ) {
        // Ambient radial cyan & orange glow + perspective neon highway grid
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top ambient cyan aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x2800E5FF), Color(0x0D7C4DFF), Color.Transparent),
                    center = Offset(w * 0.50f, h * 0.38f),
                    radius = w * 0.72f,
                ),
                center = Offset(w * 0.50f, h * 0.38f),
                radius = w * 0.72f,
            )

            // Bottom perspective cyber-highway
            val horizonY = h * 0.72f
            val roadPath = Path().apply {
                moveTo(w * 0.38f, horizonY)
                lineTo(w * 0.62f, horizonY)
                lineTo(w * 1.06f, h)
                lineTo(-w * 0.06f, h)
                close()
            }
            drawPath(
                path = roadPath,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0x3300E5FF), Color(0x140D172E), Color(0xFF0A1224)),
                    startY = horizonY,
                    endY = h,
                ),
            )

            // Glowing left/right cyber road rails
            drawLine(
                color = Color(0x5500E5FF),
                start = Offset(w * 0.38f, horizonY),
                end = Offset(-w * 0.06f, h),
                strokeWidth = 2.dp.toPx(),
            )
            drawLine(
                color = Color(0x5500E5FF),
                start = Offset(w * 0.62f, horizonY),
                end = Offset(w * 1.06f, h),
                strokeWidth = 2.dp.toPx(),
            )

            // Perspective lane dashes
            val dashes = listOf(0.06f to 0.14f, 0.22f to 0.34f, 0.44f to 0.60f, 0.72f to 0.92f)
            val roadH = h - horizonY
            dashes.forEachIndexed { idx, (sY, eY) ->
                val sw = (2.5f + idx * 1.1f).dp.toPx()
                drawLine(
                    color = if (idx % 2 == 0) RaahiElectricLime else RaahiHudCyan,
                    start = Offset(w * 0.5f, horizonY + roadH * sY),
                    end = Offset(w * 0.5f, horizonY + roadH * eY),
                    strokeWidth = sw,
                    cap = StrokeCap.Round,
                )
            }
        }

        // Centered Orbital HUD + Road-R Emblem + Title
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 110.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(164.dp)
                    .graphicsLayer {
                        alpha = logoAlpha
                        scaleX = logoScale
                        scaleY = logoScale
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = center
                    val rOuter = size.minDimension * 0.47f
                    val rInner = size.minDimension * 0.38f

                    rotate(if (reduceMotion) 0f else orbitAngle, pivot = c) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(Color.Transparent, RaahiHudCyan, Color.Transparent, RaahiElectricLime, Color.Transparent)
                            ),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(c.x - rOuter, c.y - rOuter),
                            size = Size(rOuter * 2, rOuter * 2),
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                    rotate(if (reduceMotion) 0f else -orbitAngle * 1.3f, pivot = c) {
                        drawArc(
                            color = Color(0x4400E5FF),
                            startAngle = 20f,
                            sweepAngle = 110f,
                            useCenter = false,
                            topLeft = Offset(c.x - rInner, c.y - rInner),
                            size = Size(rInner * 2, rInner * 2),
                            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = Color(0x44FF6D1F),
                            startAngle = 200f,
                            sweepAngle = 100f,
                            useCenter = false,
                            topLeft = Offset(c.x - rInner, c.y - rInner),
                            size = Size(rInner * 2, rInner * 2),
                            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }

                RaahiRoadLogo(
                    size = 92.dp,
                    onDark = true,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "RAAHI",
                style = TextStyle(
                    fontFamily = RaahiDisplayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 34.sp,
                    color = Color.White,
                    letterSpacing = 7.sp,
                ),
                modifier = Modifier.graphicsLayer { alpha = wordmarkAlpha },
            )

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .graphicsLayer { alpha = tagAlpha }
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x1A00E5FF))
                    .border(0.75.dp, Color(0x5500E5FF), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 5.dp),
            ) {
                Text(
                    text = "A BRIGHTER JOURNEY AHEAD",
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = RaahiHudCyan,
                        letterSpacing = 1.6.sp,
                    ),
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Boot telemetry bar
            Box(
                modifier = Modifier
                    .width(148.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF14213D))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(RaahiHudCyan, RaahiElectricLime)),
                        size = Size(size.width * p.coerceIn(0f, 1f), size.height),
                        cornerRadius = CornerRadius(size.height, size.height),
                    )
                }
            }
        }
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
