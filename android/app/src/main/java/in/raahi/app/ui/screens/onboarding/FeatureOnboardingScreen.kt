@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package `in`.raahi.app.ui.screens.onboarding

import android.content.Context
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.raahi.app.ui.components.FuturisticHudBackdrop
import `in`.raahi.app.ui.theme.RaahiBg
import `in`.raahi.app.ui.theme.RaahiBodyFont
import `in`.raahi.app.ui.theme.RaahiBrandGradient
import `in`.raahi.app.ui.theme.RaahiDisplayFont
import `in`.raahi.app.ui.theme.RaahiElectricLime
import `in`.raahi.app.ui.theme.RaahiGlassBorderBrush
import `in`.raahi.app.ui.theme.RaahiGreen
import `in`.raahi.app.ui.theme.RaahiHudCyan
import `in`.raahi.app.ui.theme.RaahiHudViolet
import `in`.raahi.app.ui.theme.RaahiLimeGradient
import `in`.raahi.app.ui.theme.RaahiLimeInk
import `in`.raahi.app.ui.theme.RaahiObsidian
import `in`.raahi.app.ui.theme.RaahiOrange
import `in`.raahi.app.ui.theme.RaahiTextDim
import kotlinx.coroutines.launch

private const val ONBOARDING_PREFS = "raahi_onboarding"
private const val KEY_FEATURE_ONBOARDING_DONE = "feature_onboarding_done"

fun isFeatureOnboardingDone(context: Context): Boolean =
    context.getSharedPreferences(ONBOARDING_PREFS, Context.MODE_PRIVATE)
        .getBoolean(KEY_FEATURE_ONBOARDING_DONE, false)

private fun markFeatureOnboardingDone(context: Context) {
    context.getSharedPreferences(ONBOARDING_PREFS, Context.MODE_PRIVATE)
        .edit()
        .putBoolean(KEY_FEATURE_ONBOARDING_DONE, true)
        .apply()
}

private data class HudOnboardingSlide(
    val tag: String,
    val title: String,
    val description: String,
)

private val HUD_SLIDES = listOf(
    HudOnboardingSlide(
        tag = "01 // LIVE RADAR DISPATCH",
        title = "Instant Roadside\nTelemetry",
        description = "Request a verified mechanic, tyre, battery, fuel or towing helper and track them live on GPS radar until arrival.",
    ),
    HudOnboardingSlide(
        tag = "02 // INTERCITY NETWORK",
        title = "Smart Intercity\nMobility",
        description = "Vehicle owners and travel agents post live highway trips. Drivers match routes and connect in a single tap.",
    ),
    HudOnboardingSlide(
        tag = "03 // NEURAL DIAGNOSTICS",
        title = "AI Mechanic &\nRoute Intelligence",
        description = "Diagnose dashboard faults in seconds with Raahi AI or plan multi-stop highway trips with live fuel budgets.",
    ),
)

/**
 * Futuristic 3-slide HUD Onboarding Carousel.
 */
@Composable
fun FeatureOnboardingScreen(
    onFinished: () -> Unit,
) {
    val context = LocalContext.current
    val pagerState = rememberPagerState(pageCount = { HUD_SLIDES.size })
    val scope = rememberCoroutineScope()

    fun finish() {
        markFeatureOnboardingDone(context)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RaahiObsidian)
    ) {
        FuturisticHudBackdrop()

        Column(modifier = Modifier.fillMaxSize()) {
            // Top 54% Interactive-style Animated HUD Stage
            Box(
                modifier = Modifier
                    .weight(0.54f)
                    .fillMaxWidth()
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    when (page) {
                        0 -> RadarSweepHudStage()
                        1 -> IntercityTelemetryStage()
                        else -> NeuralAiPlannerStage()
                    }
                }

                // Skip glass pill
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 14.dp, end = 20.dp)
                        .clickable { finish() },
                    shape = RoundedCornerShape(50),
                    color = Color(0xCC0D172E),
                    border = BorderStroke(1.dp, Color(0x4400E5FF)),
                ) {
                    Text(
                        text = "Skip",
                        color = RaahiHudCyan,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                    )
                }
            }

            // Bottom 46% Frosted Obsidian Glass Deck
            Surface(
                modifier = Modifier
                    .weight(0.46f)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                color = Color(0xF20A1120),
                border = BorderStroke(1.dp, RaahiGlassBorderBrush),
                shadowElevation = 16.dp,
            ) {
                val current = HUD_SLIDES[pagerState.currentPage]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 26.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0x1A00E5FF))
                                .border(0.75.dp, Color(0x4400E5FF), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = current.tag,
                                color = RaahiHudCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.sp,
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = current.title,
                            color = Color.White,
                            fontSize = 28.sp,
                            lineHeight = 34.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = RaahiDisplayFont,
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = current.description,
                            color = Color(0xFF96AACB),
                            fontSize = 14.5.sp,
                            lineHeight = 22.sp,
                            fontFamily = RaahiBodyFont,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            repeat(HUD_SLIDES.size) { idx ->
                                val selected = idx == pagerState.currentPage
                                Box(
                                    modifier = Modifier
                                        .height(8.dp)
                                        .width(if (selected) 30.dp else 8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) RaahiBrandGradient
                                            else Brush.horizontalGradient(listOf(Color(0xFF1F3254), Color(0xFF1F3254)))
                                        )
                                )
                            }
                        }

                        val isLast = pagerState.currentPage == HUD_SLIDES.lastIndex
                        Box(
                            modifier = Modifier
                                .height(52.dp)
                                .shadow(12.dp, RoundedCornerShape(16.dp), spotColor = RaahiElectricLime.copy(alpha = 0.45f))
                                .clip(RoundedCornerShape(16.dp))
                                .background(RaahiLimeGradient)
                                .clickable {
                                    if (isLast) {
                                        finish()
                                    } else {
                                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                    }
                                }
                                .padding(horizontal = 24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (isLast) "Launch Raahi" else "Next",
                                    color = RaahiLimeInk,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = RaahiDisplayFont,
                                )
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = RaahiLimeInk,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RadarSweepHudStage() {
    val infiniteTransition = rememberInfiniteTransition(label = "radarStage")
    val sweep by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "sweep",
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width * 0.50f, size.height * 0.48f)
            listOf(145.dp, 102.dp, 60.dp).forEach { rad ->
                drawCircle(
                    color = Color(0x2800E5FF),
                    radius = rad.toPx(),
                    center = c,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
            rotate(sweep, pivot = c) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to Color.Transparent,
                        0.72f to Color.Transparent,
                        0.96f to Color(0x5500E5FF),
                        1.0f to Color(0xAA00E5FF),
                        center = c,
                    ),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = true,
                    topLeft = Offset(c.x - 145.dp.toPx(), c.y - 145.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(290.dp.toPx(), 290.dp.toPx()),
                )
            }

            // Route line & blips
            val blip = Offset(c.x - 76.dp.toPx(), c.y - 64.dp.toPx())
            drawLine(
                color = RaahiHudCyan,
                start = blip,
                end = c,
                strokeWidth = 2.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
            )
            drawCircle(RaahiOrange, radius = 9.dp.toPx(), center = blip)
            drawCircle(Color(0x4400E5FF), radius = 18.dp.toPx(), center = c)
            drawCircle(RaahiHudCyan, radius = 7.dp.toPx(), center = c)
        }

        // Floating glass telemetry card
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp, vertical = 22.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xCC0D172E),
            border = BorderStroke(1.dp, RaahiGlassBorderBrush),
            shadowElevation = 10.dp,
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0x26FF6D1F))
                        .border(1.dp, Color(0x66FF6D1F), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Build, contentDescription = null, tint = RaahiOrange, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Gurpreet locked on", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text("Tyre & Battery Unit · 4.8 ★", color = Color(0xFF8FA3C4), fontSize = 12.5.sp)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x2200E5FF))
                        .border(1.dp, Color(0x5500E5FF), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "06 MIN",
                        color = RaahiHudCyan,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun IntercityTelemetryStage() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 24.dp, vertical = 42.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xCC0D172E),
            border = BorderStroke(1.dp, RaahiGlassBorderBrush),
            shadowElevation = 10.dp,
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("LIVE CORRIDOR · 06:30 AM", color = RaahiHudCyan, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    Text("₹1,100", color = RaahiOrange, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Chandigarh", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, fontFamily = RaahiDisplayFont)
                    Text("Delhi", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, fontFamily = RaahiDisplayFont)
                }
                Spacer(Modifier.height(12.dp))
                Canvas(modifier = Modifier.fillMaxWidth().height(12.dp)) {
                    val y = size.height / 2f
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(RaahiHudCyan, RaahiOrange)),
                        start = Offset(12f, y),
                        end = Offset(size.width - 12f, y),
                        strokeWidth = 2.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
                    )
                    drawCircle(RaahiHudCyan, 5.dp.toPx(), Offset(12f, y))
                    drawCircle(RaahiOrange, 5.dp.toPx(), Offset(size.width - 12f, y))
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.DirectionsCar, contentDescription = null, tint = RaahiHudCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Innova Crysta · 4 seats open", color = Color(0xFF96AACB), fontSize = 13.sp)
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(0.92f),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xAA0D172E),
            border = BorderStroke(1.dp, Color(0x33FFFFFF)),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Mohali ➔ Amritsar", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                    Text("Verified Owner · Round Trip", color = Color(0xFF8FA3C4), fontSize = 12.sp)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(RaahiHudCyan.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text("ACTIVE", color = RaahiGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}

@Composable
private fun NeuralAiPlannerStage() {
    val infiniteTransition = rememberInfiniteTransition(label = "aiCore")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Reverse),
        label = "aiPulse",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 24.dp, vertical = 34.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.size(110.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0x4400E5FF), Color(0x227C4DFF), Color.Transparent)),
                    radius = size.minDimension * 0.48f * pulse,
                )
                drawCircle(
                    color = Color(0x6600E5FF),
                    radius = size.minDimension * 0.36f,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(RaahiHudCyan, RaahiHudViolet))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
            }
        }

        Spacer(Modifier.height(18.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xCC0D172E),
            border = BorderStroke(1.dp, RaahiGlassBorderBrush),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("AI DIAGNOSTIC", color = RaahiHudCyan, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("“Engine light blinking & rough idle?”", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x2600E5FF))
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = "Scan ignition coils & spark plugs first · 92% match",
                        color = RaahiHudCyan,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}
