package `in`.raahi.app.ui.screens.onboarding

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AltRoute
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import `in`.raahi.app.ui.components.FuturisticHudBackdrop
import `in`.raahi.app.ui.theme.RaahiBg
import `in`.raahi.app.ui.theme.RaahiBg2
import `in`.raahi.app.ui.theme.RaahiBodyFont
import `in`.raahi.app.ui.theme.RaahiBrandGradient
import `in`.raahi.app.ui.theme.RaahiDisplayFont
import `in`.raahi.app.ui.theme.RaahiElectricLime
import `in`.raahi.app.ui.theme.RaahiGlass
import `in`.raahi.app.ui.theme.RaahiGlassBorderBrush
import `in`.raahi.app.ui.theme.RaahiGreen
import `in`.raahi.app.ui.theme.RaahiHudCyan
import `in`.raahi.app.ui.theme.RaahiLimeGradient
import `in`.raahi.app.ui.theme.RaahiLimeInk
import `in`.raahi.app.ui.theme.RaahiOrange
import `in`.raahi.app.ui.theme.RaahiText
import `in`.raahi.app.ui.theme.RaahiTextDim

/**
 * Futuristic 2-screen Permission Flow (GPS Telemetry + Live Alerts).
 */
@Composable
fun PermissionOnboardingScreen(
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasLocation by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    var hasNotification by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    var step by remember { mutableIntStateOf(if (hasLocation) 1 else 0) }

    fun completeOnboarding() {
        context.getSharedPreferences("raahi_onboarding", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("permissions_onboarded", true)
            .apply()
        onDone()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasLocation = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                hasNotification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                } else {
                    true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
        hasLocation = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        step = 1
    }

    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasNotification = granted
        completeOnboarding()
    }

    Box(modifier = Modifier.fillMaxSize().background(RaahiBg)) {
        FuturisticHudBackdrop()

        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(0.50f).fillMaxWidth()) {
                if (step == 0) {
                    HudLocationRadarIllustration()
                } else {
                    HudNotificationsIllustration()
                }
            }

            Surface(
                modifier = Modifier
                    .weight(0.50f)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                color = RaahiBg2,
                border = BorderStroke(1.dp, RaahiGlassBorderBrush),
                shadowElevation = 14.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (step == 0) {
                        Column {
                            Text(
                                text = "GPS TELEMETRY",
                                color = RaahiHudCyan,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Allow location access",
                                color = RaahiText,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = RaahiDisplayFont,
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Raahi locks onto your GPS coordinates to dispatch nearest helpers and share live tracking during an active job.",
                                color = RaahiTextDim,
                                fontSize = 14.5.sp,
                                lineHeight = 21.sp,
                                fontFamily = RaahiBodyFont,
                            )
                            Spacer(Modifier.height(20.dp))
                            PermissionBulletRow(icon = Icons.Outlined.GpsFixed, text = "Pinpoint pickup, even on highways")
                            Spacer(Modifier.height(12.dp))
                            PermissionBulletRow(icon = Icons.Outlined.VerifiedUser, text = "Encrypted & shared only during active jobs")
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .shadow(12.dp, RoundedCornerShape(16.dp), spotColor = RaahiElectricLime.copy(alpha = 0.45f))
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(RaahiLimeGradient)
                                    .clickable {
                                        if (hasLocation) {
                                            step = 1
                                        } else {
                                            locationLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                                )
                                            )
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Allow while using the app",
                                    color = RaahiLimeInk,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = RaahiDisplayFont,
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Not now",
                                color = RaahiHudCyan,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { step = 1 }
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                            )
                        }
                    } else {
                        Column {
                            Text(
                                text = "LIVE DISPATCH ALERTS",
                                color = RaahiHudCyan,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Stay updated on every job",
                                color = RaahiText,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = RaahiDisplayFont,
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Get real-time alerts when a helper locks onto your request, arrives nearby, or responds to your intercity trip.",
                                color = RaahiTextDim,
                                fontSize = 14.5.sp,
                                lineHeight = 21.sp,
                                fontFamily = RaahiBodyFont,
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .shadow(12.dp, RoundedCornerShape(16.dp), spotColor = RaahiElectricLime.copy(alpha = 0.45f))
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(RaahiLimeGradient)
                                    .clickable {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotification) {
                                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            completeOnboarding()
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Turn on notifications",
                                    color = RaahiLimeInk,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = RaahiDisplayFont,
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Maybe later",
                                color = RaahiHudCyan,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { completeOnboarding() }
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionBulletRow(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = RaahiHudCyan, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(text = text, color = RaahiText, fontSize = 14.5.sp, fontFamily = RaahiBodyFont)
    }
}

@Composable
private fun HudLocationRadarIllustration() {
    val infiniteTransition = rememberInfiniteTransition(label = "permRadar")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Restart),
        label = "permPulse",
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width * 0.5f, size.height * 0.55f)
            drawCircle(
                color = Color(0xFF00E5FF).copy(alpha = (0.30f * (1.3f - pulse)).coerceIn(0f, 0.30f)),
                radius = 105.dp.toPx() * pulse,
                center = c,
            )
            drawCircle(Color(0x2200E5FF), radius = 78.dp.toPx(), center = c, style = Stroke(1.5.dp.toPx()))
            drawCircle(Color(0x3300E5FF), radius = 44.dp.toPx(), center = c)
        }
        Icon(
            imageVector = Icons.Filled.LocationOn,
            contentDescription = null,
            tint = RaahiHudCyan,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 18.dp)
                .size(48.dp),
        )
    }
}

@Composable
private fun HudNotificationsIllustration() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        HudNotificationCard(
            icon = Icons.Outlined.Build,
            tint = RaahiOrange,
            title = "Gurpreet accepted your request",
            subtitle = "Arriving in 6 min · Tyre puncture",
            time = "NOW",
        )
        Spacer(Modifier.height(12.dp))
        HudNotificationCard(
            icon = Icons.Outlined.AltRoute,
            tint = RaahiHudCyan,
            title = "New interest on your trip",
            subtitle = "Rajinder wants to drive Chandigarh → Delhi",
            time = "2M",
        )
        Spacer(Modifier.height(12.dp))
        HudNotificationCard(
            icon = Icons.Outlined.AccountBalanceWallet,
            tint = RaahiGreen,
            title = "₹480 credited",
            subtitle = "Job #RA-20481 completed",
            time = "1H",
        )
    }
}

@Composable
private fun HudNotificationCard(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    time: String,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = RaahiGlass,
        border = BorderStroke(1.dp, RaahiGlassBorderBrush),
        shadowElevation = 6.dp,
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.16f))
                    .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(title, color = RaahiText, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Text(time, color = RaahiHudCyan, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(3.dp))
                Text(subtitle, color = RaahiTextDim, fontSize = 12.5.sp)
            }
        }
    }
}
