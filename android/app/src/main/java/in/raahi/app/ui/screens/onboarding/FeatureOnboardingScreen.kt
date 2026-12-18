@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package `in`.raahi.app.ui.screens.onboarding

import android.content.Context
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
import androidx.compose.material.icons.outlined.BluetoothConnected
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.raahi.app.ui.components.RaahiEmblem
import `in`.raahi.app.ui.theme.LocalRaahiColors
import `in`.raahi.app.ui.theme.RaahiBg
import `in`.raahi.app.ui.theme.RaahiBg2
import `in`.raahi.app.ui.theme.RaahiBodyFont
import `in`.raahi.app.ui.theme.RaahiBorderSoft
import `in`.raahi.app.ui.theme.RaahiDisplayFont
import `in`.raahi.app.ui.theme.RaahiGlass
import `in`.raahi.app.ui.theme.RaahiGreen
import `in`.raahi.app.ui.theme.RaahiOrange
import `in`.raahi.app.ui.theme.RaahiPrimary
import `in`.raahi.app.ui.theme.RaahiText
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

private data class OnboardingSlideData(
    val tag: String,
    val title: String,
    val description: String,
    val heroIcon: ImageVector,
    val bullets: List<Pair<ImageVector, String>>,
)

private val ONBOARDING_SLIDES = listOf(
    OnboardingSlideData(
        tag = "Built For 3 Roles",
        title = "Vehicle Owners, Drivers\n& Travel Agents",
        description = "Every role gets its own tailored workspace, highway trips, and real-time matching on one unified platform.",
        heroIcon = Icons.Outlined.DirectionsCar,
        bullets = listOf(
            Icons.Outlined.DirectionsCar to "Vehicle Owners track car health & post trips",
            Icons.Outlined.VerifiedUser to "Drivers match highway routes & earn reliably",
            Icons.Outlined.BusinessCenter to "Travel Agents manage fleet trips & drivers",
        ),
    ),
    OnboardingSlideData(
        tag = "Complete Vehicle Care",
        title = "Accurate Odometer &\nService History",
        description = "Set up your exact brand, model, year, fuel type, odometer reading, and replaced service parts in minutes.",
        heroIcon = Icons.Outlined.Speed,
        bullets = listOf(
            Icons.Outlined.Speed to "Verified odometer & fuel efficiency logs",
            Icons.Outlined.Build to "Tracked part replacements & service alerts",
            Icons.Outlined.GpsFixed to "On-demand highway mechanic & SOS support",
        ),
    ),
    OnboardingSlideData(
        tag = "Hands-Free Telemetry",
        title = "Automatic Bluetooth\nDrive Detection",
        description = "Pair your car Bluetooth once. Raahi detects your drives automatically, updates usage, and syncs even offline.",
        heroIcon = Icons.Outlined.BluetoothConnected,
        bullets = listOf(
            Icons.Outlined.BluetoothConnected to "Remembers your car Bluetooth automatically",
            Icons.Outlined.GpsFixed to "Signal-safe GPS trip start & end tracking",
            Icons.Outlined.DirectionsCar to "Offline drive backup with automatic sync",
        ),
    ),
)

/**
 * Clean 3-slide Automotive Feature Onboarding.
 */
@Composable
fun FeatureOnboardingScreen(
    onFinished: () -> Unit,
) {
    val context = LocalContext.current
    val pagerState = rememberPagerState(pageCount = { ONBOARDING_SLIDES.size })
    val scope = rememberCoroutineScope()

    fun finish() {
        markFeatureOnboardingDone(context)
        onFinished()
    }

    Surface(modifier = Modifier.fillMaxSize(), color = RaahiBg) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Top bar with Brand & Skip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RaahiEmblem(size = 34.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Raahi",
                        color = RaahiText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = RaahiDisplayFont,
                    )
                }

                Surface(
                    modifier = Modifier.clickable { finish() },
                    shape = RoundedCornerShape(50),
                    color = RaahiGlass,
                    border = BorderStroke(1.dp, RaahiBorderSoft),
                ) {
                    Text(
                        text = "Skip",
                        color = RaahiTextDim,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { page ->
                OnboardingSlidePage(slide = ONBOARDING_SLIDES[page])
            }

            // Bottom indicator + Next / Get Started CTA
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(ONBOARDING_SLIDES.size) { idx ->
                        val selected = idx == pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(if (selected) 28.dp else 8.dp)
                                .clip(CircleShape)
                                .background(if (selected) RaahiPrimary else RaahiBorderSoft),
                        )
                    }
                }

                val isLast = pagerState.currentPage == ONBOARDING_SLIDES.lastIndex
                Button(
                    onClick = {
                        if (isLast) {
                            finish()
                        } else {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RaahiPrimary),
                    modifier = Modifier.height(50.dp),
                ) {
                    Text(
                        text = if (isLast) "Get Started" else "Next",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = RaahiDisplayFont,
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingSlidePage(slide: OnboardingSlideData) {
    val palette = LocalRaahiColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Upper visual card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.46f),
            shape = RoundedCornerShape(24.dp),
            color = RaahiBg2,
            border = BorderStroke(1.dp, RaahiBorderSoft),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.selectionBg)
                        .border(1.dp, RaahiPrimary.copy(alpha = 0.25f), RoundedCornerShape(22.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = slide.heroIcon,
                        contentDescription = null,
                        tint = RaahiPrimary,
                        modifier = Modifier.size(40.dp),
                    )
                }
                Spacer(Modifier.height(20.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    slide.bullets.forEach { (icon, text) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(RaahiGreen.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(icon, contentDescription = null, tint = RaahiGreen, modifier = Modifier.size(15.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = text,
                                color = RaahiText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        // Lower copy block
        Column(modifier = Modifier.weight(0.38f)) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(RaahiOrange.copy(alpha = 0.12f))
                    .border(1.dp, RaahiOrange.copy(alpha = 0.28f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = slide.tag,
                    color = RaahiOrange,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = slide.title,
                color = RaahiText,
                fontSize = 27.sp,
                lineHeight = 33.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = RaahiDisplayFont,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = slide.description,
                color = RaahiTextDim,
                fontSize = 14.5.sp,
                lineHeight = 21.sp,
                fontFamily = RaahiBodyFont,
            )
        }
    }
}
