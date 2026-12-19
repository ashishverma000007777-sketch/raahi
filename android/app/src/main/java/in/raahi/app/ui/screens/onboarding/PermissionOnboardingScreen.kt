package `in`.raahi.app.ui.screens.onboarding

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BluetoothConnected
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import `in`.raahi.app.data.AutoDriveCoordinator
import `in`.raahi.app.data.BluetoothVehicleManager
import `in`.raahi.app.ui.theme.LocalRaahiColors
import `in`.raahi.app.ui.theme.RaahiBg
import `in`.raahi.app.ui.theme.RaahiBg2
import `in`.raahi.app.ui.theme.RaahiBodyFont
import `in`.raahi.app.ui.theme.RaahiBorderSoft
import `in`.raahi.app.ui.theme.RaahiDisplayFont
import `in`.raahi.app.ui.theme.RaahiGreen
import `in`.raahi.app.ui.theme.RaahiOrange
import `in`.raahi.app.ui.theme.RaahiPrimary
import `in`.raahi.app.ui.theme.RaahiText
import `in`.raahi.app.ui.theme.RaahiTextDim

private const val TOTAL_STEPS = 5

/**
 * Permission Onboarding:
 * 0 = Foreground Location & Activity Recognition
 * 1 = All-the-time (Background) Location (Android 10+)
 * 2 = Bluetooth Auto-Drive (Android 12+)
 * 3 = Live Notifications (Android 13+)
 * 4 = Unrestricted Battery (keeps auto odometer sync alive overnight & after reboot)
 */
@Composable
fun PermissionOnboardingScreen(
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    fun checkLocationGranted(): Boolean = AutoDriveCoordinator.hasLocationPermission(context)

    fun checkBackgroundLocationGranted(): Boolean = AutoDriveCoordinator.hasBackgroundLocationPermission(context)

    fun checkBluetoothGranted(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    fun checkNotificationGranted(): Boolean = AutoDriveCoordinator.hasNotificationPermission(context)

    fun checkBatteryUnrestricted(): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    var hasLocation by remember { mutableStateOf(checkLocationGranted()) }
    var hasBgLocation by remember { mutableStateOf(checkBackgroundLocationGranted()) }
    var hasBluetooth by remember { mutableStateOf(checkBluetoothGranted()) }
    var hasNotification by remember { mutableStateOf(checkNotificationGranted()) }
    var hasBatteryUnrestricted by remember { mutableStateOf(checkBatteryUnrestricted()) }

    fun nextNeededStep(after: Int): Int? = when {
        after < 0 && !hasLocation -> 0
        after < 1 && hasLocation && !hasBgLocation && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> 1
        after < 2 && !hasBluetooth -> 2
        after < 3 && !hasNotification -> 3
        after < 4 && !hasBatteryUnrestricted -> 4
        else -> null
    }

    var step by remember { mutableIntStateOf(nextNeededStep(-1) ?: 4) }
    var bgPermRequestStartedAt by remember { mutableStateOf(0L) }
    var waitingForBatteryReturn by remember { mutableStateOf(false) }

    fun completeOnboarding() {
        context.getSharedPreferences("raahi_onboarding", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("permissions_onboarded", true)
            .apply()
        AutoDriveCoordinator.ensureMonitoringActive(context, fromForeground = true)
        onDone()
    }

    fun advanceFrom(current: Int) {
        val next = nextNeededStep(current)
        if (next == null) completeOnboarding() else step = next
    }

    LaunchedEffect(Unit) {
        if (hasLocation && hasBgLocation && hasBluetooth && hasNotification && hasBatteryUnrestricted) {
            completeOnboarding()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasLocation = checkLocationGranted()
                hasBgLocation = checkBackgroundLocationGranted()
                hasBluetooth = checkBluetoothGranted()
                hasNotification = checkNotificationGranted()
                hasBatteryUnrestricted = checkBatteryUnrestricted()
                if (step == 1 && hasBgLocation) {
                    advanceFrom(1)
                } else if (waitingForBatteryReturn) {
                    waitingForBatteryReturn = false
                    completeOnboarding()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
        hasLocation = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        advanceFrom(0)
    }

    val backgroundLocationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val startedAt = bgPermRequestStartedAt
        bgPermRequestStartedAt = 0L
        hasBgLocation = granted || checkBackgroundLocationGranted()
        if (!hasBgLocation && startedAt > 0L && (System.currentTimeMillis() - startedAt) < 350L) {
            val appSettings = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null),
            )
            runCatching { context.startActivity(appSettings) }
        } else {
            advanceFrom(1)
        }
    }

    val bluetoothLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasBluetooth = granted
        advanceFrom(2)
    }

    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasNotification = granted
        advanceFrom(3)
    }

    val stepNumber = step + 1
    val palette = LocalRaahiColors.current

    Surface(modifier = Modifier.fillMaxSize(), color = RaahiBg) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = "PERMISSIONS · STEP $stepNumber OF $TOTAL_STEPS",
                    color = RaahiOrange,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                )
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { stepNumber / TOTAL_STEPS.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(50)),
                    color = RaahiPrimary,
                    trackColor = RaahiBorderSoft,
                )
            }

            // Center visual card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = RaahiBg2,
                border = BorderStroke(1.dp, RaahiBorderSoft),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                ) {
                    val (icon, title, subtitle, bullets) = when (step) {
                        0 -> Quadruple(
                            Icons.Outlined.GpsFixed,
                            "Location & Drive Access",
                            "Used to connect nearby highway helpers, measure trip distances accurately, and power automatic drive tracking.",
                            listOf(
                                Icons.Outlined.GpsFixed to "Exact pickup coordinates during roadside help",
                                Icons.Outlined.DirectionsCar to "Signal-safe GPS trip distance logging",
                                Icons.Outlined.VerifiedUser to "Shared only when you request help or start a trip",
                            ),
                        )
                        1 -> Quadruple(
                            Icons.Outlined.LocationOn,
                            "Allow Location All the Time",
                            "On the next screen, select \"Allow all the time\" so Raahi keeps syncing your odometer even if you don't open the app or restart your phone.",
                            listOf(
                                Icons.Outlined.Speed to "Automatic odometer sync without opening Raahi",
                                Icons.Outlined.DirectionsCar to "Works seamlessly after phone restart or charging",
                                Icons.Outlined.Shield to "Location stays private on your device",
                            ),
                        )
                        2 -> Quadruple(
                            Icons.Outlined.BluetoothConnected,
                            "Car Bluetooth Detection",
                            "Let Raahi recognize your paired car audio or hands-free unit so drives start and log to your odometer automatically.",
                            listOf(
                                Icons.Outlined.BluetoothConnected to "Identifies your remembered car Bluetooth",
                                Icons.Outlined.DirectionsCar to "Avoids duplicate or false walking trips",
                                Icons.Outlined.Shield to "No audio recording — connection state only",
                            ),
                        )
                        3 -> Quadruple(
                            Icons.Outlined.NotificationsActive,
                            "Live Job & Trip Alerts",
                            "Receive instant alerts when a helper accepts your request, a drive session completes, or your car is due for service.",
                            listOf(
                                Icons.Outlined.NotificationsActive to "One summary alert per drive session",
                                Icons.Outlined.DirectionsCar to "Service reminder after every 9,000 km",
                                Icons.Outlined.VerifiedUser to "Full-screen alerts only for urgent jobs",
                            ),
                        )
                        else -> Quadruple(
                            Icons.Outlined.BatteryChargingFull,
                            "Keep Odometer Sync Alive",
                            "Allow Raahi to run without battery restrictions so Android doesn't pause automatic odometer sync overnight while charging.",
                            listOf(
                                Icons.Outlined.Speed to "Syncs reliably even if unopened for weeks",
                                Icons.Outlined.BatteryChargingFull to "Low-power monitoring when your car is parked",
                                Icons.Outlined.Shield to "Prevents overnight battery killers from stopping Raahi",
                            ),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(palette.selectionBg)
                            .border(1.dp, RaahiPrimary.copy(alpha = 0.25f), RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(icon, contentDescription = null, tint = RaahiPrimary, modifier = Modifier.size(30.dp))
                    }

                    Spacer(Modifier.height(20.dp))

                    Text(
                        text = title,
                        color = RaahiText,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = RaahiDisplayFont,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = subtitle,
                        color = RaahiTextDim,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontFamily = RaahiBodyFont,
                    )

                    Spacer(Modifier.height(20.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        bullets.forEach { (bIcon, bText) ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(RaahiGreen.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(bIcon, contentDescription = null, tint = RaahiGreen, modifier = Modifier.size(15.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(text = bText, color = RaahiText, fontSize = 13.5.sp, fontFamily = RaahiBodyFont)
                            }
                        }
                    }
                }
            }

            // Bottom Actions
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Button(
                    onClick = {
                        when (step) {
                            0 -> {
                                if (hasLocation) {
                                    advanceFrom(0)
                                } else {
                                    val perms = buildList {
                                        add(Manifest.permission.ACCESS_FINE_LOCATION)
                                        add(Manifest.permission.ACCESS_COARSE_LOCATION)
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                            add(Manifest.permission.ACTIVITY_RECOGNITION)
                                        }
                                    }.toTypedArray()
                                    locationLauncher.launch(perms)
                                }
                            }
                            1 -> {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !hasBgLocation) {
                                    bgPermRequestStartedAt = System.currentTimeMillis()
                                    backgroundLocationLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                                } else {
                                    advanceFrom(1)
                                }
                            }
                            2 -> {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !hasBluetooth) {
                                    bluetoothLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                                } else {
                                    advanceFrom(2)
                                }
                            }
                            3 -> {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotification) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    advanceFrom(3)
                                }
                            }
                            else -> {
                                if (!hasBatteryUnrestricted) {
                                    waitingForBatteryReturn = true
                                    BluetoothVehicleManager.requestIgnoreBatteryOptimizations(context)
                                } else {
                                    completeOnboarding()
                                }
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RaahiPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Text(
                        text = when (step) {
                            0 -> "Allow Location Access"
                            1 -> "Allow All the Time"
                            2 -> "Allow Bluetooth Access"
                            3 -> "Enable Notifications"
                            else -> "Allow Unrestricted Battery"
                        },
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = RaahiDisplayFont,
                    )
                }

                Spacer(Modifier.height(6.dp))

                TextButton(
                    onClick = {
                        if (step < TOTAL_STEPS - 1) advanceFrom(step) else completeOnboarding()
                    },
                ) {
                    Text(
                        text = "Maybe later",
                        color = RaahiTextDim,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
)
