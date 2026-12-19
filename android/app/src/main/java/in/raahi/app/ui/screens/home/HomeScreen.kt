package `in`.raahi.app.ui.screens.home

import android.Manifest
import android.content.pm.PackageManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.SmartToy

import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Place
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import `in`.raahi.app.R
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import `in`.raahi.app.network.AiStatusDto
import `in`.raahi.app.network.CarHealthDto
import `in`.raahi.app.network.JobDto
import `in`.raahi.app.network.HelperStatusDto
import `in`.raahi.app.network.UserDto
import `in`.raahi.app.network.VehicleDto
import `in`.raahi.app.network.IntercityTripDto
import `in`.raahi.app.data.CityCatalogue
import `in`.raahi.app.data.LocationResolver
import `in`.raahi.app.ui.components.*
import `in`.raahi.app.ui.theme.*

@Composable
fun HomeScreen(
    onRequestHelp: () -> Unit,
    onRequestHelpCategory: (String) -> Unit = { onRequestHelp() },
    onOpenAssistance: () -> Unit = onRequestHelp,
    onNearbyMechanics: () -> Unit,
    onMyJobs: () -> Unit,
    onSos: () -> Unit,
    onOpenActiveJob: (JobDto) -> Unit,
    onHelperDashboard: () -> Unit,
    onBecomeHelper: () -> Unit,
    onAiMechanic: () -> Unit,
    onCarHealth: () -> Unit,
    onSetupVehicle: () -> Unit,
    onOpenDaily: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenWallet: () -> Unit = {},
    onAddFuel: () -> Unit,
    onNavigateTab: (RaahiTab) -> Unit,
    onPlanTrip: () -> Unit = {},
    onOpenActiveTrip: (String) -> Unit = {},
    onTripHistory: () -> Unit = {},
    onSearchIntercityTrips: (String, String) -> Unit = { _, _ -> },
    onCreateIntercityTrip: () -> Unit = {},
    onAgentIntercityDashboard: () -> Unit = {},
    onDriverIntercityTrips: () -> Unit = {},
    onOpenActiveIntercityTrip: (String) -> Unit = {},
    onOpenIntercityMarketplace: () -> Unit = {},
    onFuelRates: () -> Unit = { onOpenDaily("fuel") },
    onShop: () -> Unit = { onOpenDaily("shop") },
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val metrics by viewModel.metrics.collectAsState()
    val helperStatus by viewModel.helperStatus.collectAsState()
    val helperBusy by viewModel.helperBusy.collectAsState()
    val helperError by viewModel.helperError.collectAsState()
    val selectedCity by viewModel.selectedCity.collectAsState()
    val incomingRequest by viewModel.incomingRequest.collectAsState()

    val context = LocalContext.current
    var hasLocationPerm by remember { mutableStateOf(hasLocationPermission(context)) }
    var hasBgLocationPerm by remember {
        mutableStateOf(`in`.raahi.app.data.AutoDriveCoordinator.hasBackgroundLocationPermission(context))
    }
    var hasActivityRecPerm by remember {
        mutableStateOf(`in`.raahi.app.data.AutoDriveCoordinator.hasActivityRecognitionPermission(context))
    }
    var hasNotificationPerm by remember {
        mutableStateOf(`in`.raahi.app.data.AutoDriveCoordinator.hasNotificationPermission(context))
    }
    var canFullScreenAlert by remember {
        mutableStateOf(`in`.raahi.app.data.AutoDriveCoordinator.canUseFullScreenIntent(context))
    }
    var isDrivingConfirmed by remember {
        mutableStateOf(
            `in`.raahi.app.data.DrivingTrackingService.isConfirmedDriving ||
                context.getSharedPreferences("raahi_driving_tracking", Context.MODE_PRIVATE)
                    .getBoolean("is_driving_confirmed", false)
        )
    }
    var trackedTripKm by remember {
        mutableStateOf(`in`.raahi.app.data.DrivingTrackingService.getActiveTripKm(context))
    }
    var rememberedBluetoothName by remember {
        mutableStateOf(`in`.raahi.app.data.BluetoothVehicleManager.getRememberedVehicle(context)?.deviceName)
    }
    var isCarBtConnected by remember {
        mutableStateOf(`in`.raahi.app.data.BluetoothVehicleManager.isRememberedVehicleConnectedNow(context))
    }
    var pendingOfflineTrips by remember {
        mutableStateOf(`in`.raahi.app.data.OfflineDriveSyncManager.getPendingDrives(context).size)
    }
    var showBluetoothLinkDialog by remember { mutableStateOf(false) }

    fun syncDrivingTrackingState() {
        hasLocationPerm = hasLocationPermission(context)
        hasBgLocationPerm = `in`.raahi.app.data.AutoDriveCoordinator.hasBackgroundLocationPermission(context)
        hasActivityRecPerm = `in`.raahi.app.data.AutoDriveCoordinator.hasActivityRecognitionPermission(context)
        hasNotificationPerm = `in`.raahi.app.data.AutoDriveCoordinator.hasNotificationPermission(context)
        canFullScreenAlert = `in`.raahi.app.data.AutoDriveCoordinator.canUseFullScreenIntent(context)
        val prefs = context.getSharedPreferences("raahi_driving_tracking", Context.MODE_PRIVATE)
        isDrivingConfirmed = hasLocationPerm && (
            `in`.raahi.app.data.DrivingTrackingService.isConfirmedDriving ||
                prefs.getBoolean("is_driving_confirmed", false)
            )
        trackedTripKm = if (isDrivingConfirmed) {
            `in`.raahi.app.data.DrivingTrackingService.getActiveTripKm(context)
        } else {
            0.0
        }
        rememberedBluetoothName = `in`.raahi.app.data.BluetoothVehicleManager.getRememberedVehicle(context)?.deviceName
        isCarBtConnected = `in`.raahi.app.data.BluetoothVehicleManager.isRememberedVehicleConnectedNow(context)
        pendingOfflineTrips = `in`.raahi.app.data.OfflineDriveSyncManager.getPendingDrives(context).size
    }

    val locationPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPerm = granted
        syncDrivingTrackingState()
        if (granted) {
            `in`.raahi.app.data.AutoDriveCoordinator.ensureMonitoringActive(context, fromForeground = true)
        }
    }

    var bgPermRequestStartedAt by remember { mutableStateOf(0L) }

    val singlePermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        val startedAt = bgPermRequestStartedAt
        bgPermRequestStartedAt = 0L
        if (!granted && startedAt > 0L && (System.currentTimeMillis() - startedAt) < 350L) {
            val appSettings = Intent(
                android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                android.net.Uri.fromParts("package", context.packageName, null)
            )
            runCatching { context.startActivity(appSettings) }
        }
        syncDrivingTrackingState()
        `in`.raahi.app.data.AutoDriveCoordinator.ensureMonitoringActive(context, fromForeground = true)
    }

    val requestLocationPerms: () -> Unit = {
        val perms = buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                add(Manifest.permission.ACTIVITY_RECOGNITION)
            }
        }.toTypedArray()
        locationPermissionLauncher.launch(perms)
    }

    val fixAutoDetectGap: (AutoDetectPermissionGap) -> Unit = { gap ->
        when (gap) {
            AutoDetectPermissionGap.NOTIFICATION -> {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    singlePermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            AutoDetectPermissionGap.ACTIVITY_RECOGNITION -> {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    singlePermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                }
            }
            AutoDetectPermissionGap.BACKGROUND_LOCATION -> {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    bgPermRequestStartedAt = System.currentTimeMillis()
                    singlePermissionLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                }
            }
            AutoDetectPermissionGap.FULL_SCREEN_ALERT -> {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    val intent = Intent(
                        android.provider.Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                        android.net.Uri.fromParts("package", context.packageName, null)
                    )
                    runCatching { context.startActivity(intent) }
                }
            }
        }
    }

    val autoDetectGap = when {
        !hasLocationPerm -> null
        !hasNotificationPerm -> AutoDetectPermissionGap.NOTIFICATION
        !hasActivityRecPerm -> AutoDetectPermissionGap.ACTIVITY_RECOGNITION
        !hasBgLocationPerm -> AutoDetectPermissionGap.BACKGROUND_LOCATION
        !canFullScreenAlert -> AutoDetectPermissionGap.FULL_SCREEN_ALERT
        else -> null
    }

    LaunchedEffect(Unit) {
        syncDrivingTrackingState()
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                when (intent?.action) {
                    `in`.raahi.app.data.DrivingTrackingService.EVENT_DRIVING_DETECTED,
                    `in`.raahi.app.data.DrivingTrackingService.EVENT_STATUS_CHANGED,
                    `in`.raahi.app.data.DrivingTrackingService.EVENT_DISTANCE_UPDATED,
                    `in`.raahi.app.data.BluetoothVehicleManager.EVENT_BLUETOOTH_VEHICLE_CHANGED -> {
                        syncDrivingTrackingState()
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(`in`.raahi.app.data.DrivingTrackingService.EVENT_DRIVING_DETECTED)
            addAction(`in`.raahi.app.data.DrivingTrackingService.EVENT_STATUS_CHANGED)
            addAction(`in`.raahi.app.data.DrivingTrackingService.EVENT_DISTANCE_UPDATED)
            addAction(`in`.raahi.app.data.BluetoothVehicleManager.EVENT_BLUETOOTH_VEHICLE_CHANGED)
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                syncDrivingTrackingState()
                viewModel.load()
                viewModel.refreshMetrics(hasLocationPermission(context))
                viewModel.refreshHelperStatus()
                if (hasLocationPermission(context)) {
                    `in`.raahi.app.data.AutoDriveCoordinator.ensureMonitoringActive(
                        context = context,
                        fromForeground = true,
                    )
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    `in`.raahi.app.ui.components.RequestNotificationPermissionOnce()


    Surface(modifier = Modifier.fillMaxSize(), color = RaahiBg) {
        Box(modifier = Modifier.fillMaxSize()) {
            FuturisticHudBackdrop()
            Box(modifier = Modifier.fillMaxSize()) {
                when (val s = state) {
                    is HomeUiState.Loading -> LoadingState()
                    is HomeUiState.Error -> HomeContent(
                        user = null, activeJob = null, activeTrip = null, vehicle = null, carHealth = null,
                        offlineError = s.message, onRetry = viewModel::load,
                        selectedCity = selectedCity, onSelectCity = viewModel::selectCity, onUseCurrentLocation = viewModel::useCurrentLocation,
                        onRequestHelp = onRequestHelp, onRequestHelpCategory = onRequestHelpCategory, onOpenAssistance = onOpenAssistance,
                        onNearbyMechanics = onNearbyMechanics, onMyJobs = onMyJobs,
                        onSos = onSos, onOpenActiveJob = onOpenActiveJob, onHelperDashboard = onHelperDashboard,
                        onBecomeHelper = onBecomeHelper, onAiMechanic = onAiMechanic, onCarHealth = onCarHealth,
                        onSetupVehicle = onSetupVehicle, onOpenDaily = onOpenDaily,
                        onPlanTrip = onPlanTrip, onOpenActiveTrip = onOpenActiveTrip, onTripHistory = onTripHistory,
                        metrics = metrics, onOpenNotifications = onOpenNotifications, onOpenWallet = onOpenWallet, onAddFuel = onAddFuel,
                        onFuelRates = onFuelRates, onShop = onShop,
                        helperStatus = helperStatus, helperBusy = helperBusy, helperError = helperError,
                        onToggleHelperOnline = { online -> viewModel.setHelperOnline(online, hasLocationPermission(context)) },
                        onRefreshHelperStatus = viewModel::refreshHelperStatus,
                        onProfile = { onNavigateTab(RaahiTab.PROFILE) },
                        hasLocationPermission = hasLocationPerm,
                        isDrivingConfirmed = isDrivingConfirmed,
                        trackedTripKm = trackedTripKm,
                        onStartDrive = {
                            `in`.raahi.app.data.DrivingTrackingService.sendCommand(
                                context = context,
                                action = `in`.raahi.app.data.DrivingTrackingService.ACTION_CONFIRM,
                            )
                            isDrivingConfirmed = true
                        },
                        onStopDrive = {
                            `in`.raahi.app.data.DrivingTrackingService.sendCommand(
                                context = context,
                                action = `in`.raahi.app.data.DrivingTrackingService.ACTION_STOP,
                            )
                            isDrivingConfirmed = false
                            trackedTripKm = 0.0
                        },
                        onRequestLocationPermission = requestLocationPerms,
                        autoDetectGap = autoDetectGap,
                        onFixAutoDetectGap = fixAutoDetectGap,
                        rememberedBluetoothName = rememberedBluetoothName,
                        isCarBluetoothConnected = isCarBtConnected,
                        pendingOfflineTrips = pendingOfflineTrips,
                        onManageBluetooth = { showBluetoothLinkDialog = true },
                    )
                    is HomeUiState.Loaded -> HomeContent(
                        user = s.user, activeJob = s.activeJob, activeTrip = s.activeTrip,
                        activeIntercityTrip = s.activeIntercityTrip,
                        vehicle = s.vehicle, carHealth = s.carHealth,
                        offlineError = s.offlineError, onRetry = viewModel::load,
                        selectedCity = selectedCity, onSelectCity = viewModel::selectCity, onUseCurrentLocation = viewModel::useCurrentLocation,
                        onSearchIntercityTrips = onSearchIntercityTrips,
                        onCreateIntercityTrip = onCreateIntercityTrip,
                        onAgentIntercityDashboard = onAgentIntercityDashboard,
                        onDriverIntercityTrips = onDriverIntercityTrips,
                        onOpenActiveIntercityTrip = onOpenActiveIntercityTrip,
                        onOpenIntercityMarketplace = onOpenIntercityMarketplace,
                        onRequestHelp = onRequestHelp, onRequestHelpCategory = onRequestHelpCategory, onOpenAssistance = onOpenAssistance,
                        onNearbyMechanics = onNearbyMechanics, onMyJobs = onMyJobs,
                        onSos = onSos, onOpenActiveJob = onOpenActiveJob, onHelperDashboard = onHelperDashboard,
                        onBecomeHelper = onBecomeHelper, onAiMechanic = onAiMechanic, onCarHealth = onCarHealth,
                        onSetupVehicle = onSetupVehicle, onOpenDaily = onOpenDaily,
                        onPlanTrip = onPlanTrip, onOpenActiveTrip = onOpenActiveTrip, onTripHistory = onTripHistory,
                        metrics = metrics, onOpenNotifications = onOpenNotifications, onOpenWallet = onOpenWallet, onAddFuel = onAddFuel,
                        onFuelRates = onFuelRates, onShop = onShop,
                        helperStatus = helperStatus, helperBusy = helperBusy, helperError = helperError,
                        onToggleHelperOnline = { online -> viewModel.setHelperOnline(online, hasLocationPermission(context)) },
                        onRefreshHelperStatus = viewModel::refreshHelperStatus,
                        onProfile = { onNavigateTab(RaahiTab.PROFILE) },
                        hasLocationPermission = hasLocationPerm,
                        isDrivingConfirmed = isDrivingConfirmed,
                        trackedTripKm = trackedTripKm,
                        onStartDrive = {
                            `in`.raahi.app.data.DrivingTrackingService.sendCommand(
                                context = context,
                                action = `in`.raahi.app.data.DrivingTrackingService.ACTION_CONFIRM,
                            )
                            isDrivingConfirmed = true
                        },
                        onStopDrive = {
                            `in`.raahi.app.data.DrivingTrackingService.sendCommand(
                                context = context,
                                action = `in`.raahi.app.data.DrivingTrackingService.ACTION_STOP,
                            )
                            isDrivingConfirmed = false
                            trackedTripKm = 0.0
                        },
                        onRequestLocationPermission = requestLocationPerms,
                        autoDetectGap = autoDetectGap,
                        onFixAutoDetectGap = fixAutoDetectGap,
                        rememberedBluetoothName = rememberedBluetoothName,
                        isCarBluetoothConnected = isCarBtConnected,
                        pendingOfflineTrips = pendingOfflineTrips,
                        onManageBluetooth = { showBluetoothLinkDialog = true },
                    )
                }
            }
            RaahiBottomNavBar(
                current = RaahiTab.HOME,
                onSelect = onNavigateTab,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }

    if (showBluetoothLinkDialog) {
        BluetoothVehicleLinkDialog(
            onDismiss = { showBluetoothLinkDialog = false },
            onRememberDevice = { name, address ->
                viewModel.saveBluetoothVehicle(name, address)
                syncDrivingTrackingState()
            },
            onForgetDevice = {
                viewModel.saveBluetoothVehicle(null, null)
                syncDrivingTrackingState()
            }
        )
    }
}

@Composable
private fun LoadingState() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = RaahiPrimaryButton)
    }
}


@Composable
private fun RoadsideServicesSection(
    onRequestHelp: () -> Unit,
    onFindMechanic: () -> Unit,
    onMyJobs: () -> Unit,
    onSos: () -> Unit,
    onFuelRates: () -> Unit,
    onShop: () -> Unit,
) {
    val isDark = RaahiIsDark
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Section Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Roadside & Assistance",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = RaahiText,
                fontFamily = RaahiDisplayFont,
            )
            Text(
                text = "24/7 Active",
                fontSize = 11.5.sp,
                color = RaahiSuccess,
                fontWeight = FontWeight.Bold,
            )
        }

        // Two Dominant Primary Action Cards (Side-by-Side matching Mockup Screen 6)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card 1: Request Help
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onRequestHelp),
                shape = RoundedCornerShape(18.dp),
                color = if (isDark) Color(0xFF26191B) else Color(0xFFFFF9F8),
                border = BorderStroke(1.dp, if (isDark) Color(0xFF4A2528) else Color(0xFFFFD5CC)),
                shadowElevation = 3.5.dp,
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isDark) Color(0xFF3D1E22) else Color(0xFFFFECE8)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SupportAgent,
                            contentDescription = null,
                            tint = Color(0xFFE11D48),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Request Help",
                        color = RaahiText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = RaahiDisplayFont
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Roadside dispatch",
                        color = if (isDark) Color(0xFFFDA4AF) else Color(0xFFBE123C),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }

            // Card 2: Find Mechanic
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onFindMechanic),
                shape = RoundedCornerShape(18.dp),
                color = if (isDark) Color(0xFF162332) else Color(0xFFF0F9FF),
                border = BorderStroke(1.dp, if (isDark) Color(0xFF213B59) else Color(0xFFBAE6FD)),
                shadowElevation = 3.5.dp,
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isDark) Color(0xFF1D3752) else Color(0xFFE0F2FE)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = RaahiIcons.Wrench,
                            contentDescription = null,
                            tint = Color(0xFF0284C7),
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Find Mechanic",
                        color = RaahiText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = RaahiDisplayFont
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Garages near you",
                        color = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0369A1),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }

        // Secondary 4-Action Utility Row with Elevated Cards & Tinted Micro-surfaces
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = if (isDark) Color(0xFF1E2226) else Color(0xFFFFFFFF),
            border = BorderStroke(1.dp, if (isDark) Color(0xFF2E353D) else Color(0xFFE2E8F0)),
            shadowElevation = 3.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp, horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuickUtilityItem(
                    title = "SOS",
                    icon = Icons.Outlined.Warning,
                    tint = Color(0xFFDC2626),
                    bg = if (isDark) Color(0xFF381A1C) else Color(0xFFFEE2E2),
                    onClick = onSos
                )
                QuickUtilityItem(
                    title = "My Jobs",
                    icon = Icons.Outlined.History,
                    tint = Color(0xFF2563EB),
                    bg = if (isDark) Color(0xFF14273E) else Color(0xFFEFF6FF),
                    onClick = onMyJobs
                )
                QuickUtilityItem(
                    title = "Fuel Rates",
                    icon = Icons.Outlined.LocalGasStation,
                    tint = Color(0xFFD97706),
                    bg = if (isDark) Color(0xFF352611) else Color(0xFFFFFBEB),
                    onClick = onFuelRates
                )
                QuickUtilityItem(
                    title = "Shop",
                    icon = Icons.Outlined.ShoppingBag,
                    tint = Color(0xFF7C3AED),
                    bg = if (isDark) Color(0xFF291C3F) else Color(0xFFF5F3FF),
                    onClick = onShop
                )
            }
        }
    }
}

@Composable
private fun RowScope.QuickUtilityItem(
    title: String,
    icon: ImageVector,
    tint: Color,
    bg: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(bg, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = title,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = when (title) {
                "SOS" -> Color(0xFFDC2626)
                "My Jobs" -> Color(0xFF1D4ED8)
                "Fuel Rates" -> Color(0xFFB45309)
                "Shop" -> Color(0xFF6D28D9)
                else -> RaahiText
            },
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HomeContent(
    user: UserDto?, activeJob: JobDto?, activeTrip: `in`.raahi.app.network.TripDto? = null,
    activeIntercityTrip: `in`.raahi.app.network.IntercityTripDto? = null,
    vehicle: VehicleDto?, carHealth: CarHealthDto?,
    offlineError: String? = null, onRetry: () -> Unit = {},
    selectedCity: String = "Chandigarh",
    onSelectCity: (String, Double, Double) -> Unit = { _, _, _ -> },
    onUseCurrentLocation: (Boolean, (Boolean, String?) -> Unit) -> Unit = { _, _ -> },
    onSearchIntercityTrips: (String, String) -> Unit = { _, _ -> },
    onCreateIntercityTrip: () -> Unit = {},
    onAgentIntercityDashboard: () -> Unit = {},
    onDriverIntercityTrips: () -> Unit = {},
    onOpenActiveIntercityTrip: (String) -> Unit = {},
    onOpenIntercityMarketplace: () -> Unit = {},
    onRequestHelp: () -> Unit,
    onRequestHelpCategory: (String) -> Unit = { onRequestHelp() },
    onOpenAssistance: () -> Unit = onRequestHelp,
    onNearbyMechanics: () -> Unit,
    onMyJobs: () -> Unit,
    onSos: () -> Unit,
    onOpenActiveJob: (JobDto) -> Unit, onHelperDashboard: () -> Unit, onBecomeHelper: () -> Unit,
    onAiMechanic: () -> Unit, onCarHealth: () -> Unit, onSetupVehicle: () -> Unit,
    onOpenDaily: (String) -> Unit, onProfile: () -> Unit,
    onPlanTrip: () -> Unit = {}, onOpenActiveTrip: (String) -> Unit = {}, onTripHistory: () -> Unit = {},
    metrics: HomeMetrics = HomeMetrics(), onOpenNotifications: () -> Unit = {}, onOpenWallet: () -> Unit = {}, onAddFuel: () -> Unit = {},
    onFuelRates: () -> Unit = { onOpenDaily("fuel") },
    onShop: () -> Unit = { onOpenDaily("shop") },
    helperStatus: HelperStatusDto? = null, helperBusy: Boolean = false, helperError: String? = null,
    onToggleHelperOnline: (Boolean) -> Unit = {}, onRefreshHelperStatus: () -> Unit = {},
    hasLocationPermission: Boolean = true,
    isDrivingConfirmed: Boolean = false,
    trackedTripKm: Double = 0.0,
    onStartDrive: () -> Unit = {},
    onStopDrive: () -> Unit = {},
    onRequestLocationPermission: () -> Unit = {},
    autoDetectGap: AutoDetectPermissionGap? = null,
    onFixAutoDetectGap: (AutoDetectPermissionGap) -> Unit = {},
    rememberedBluetoothName: String? = null,
    isCarBluetoothConnected: Boolean = false,
    pendingOfflineTrips: Int = 0,
    onManageBluetooth: () -> Unit = {},
) {
    val scrollState = rememberScrollState()
    val scrolled by remember { derivedStateOf { scrollState.value > 20 } }
    var showLocationDialog by remember { mutableStateOf(false) }

    if (showLocationDialog) {
        LocationSelectionDialog(
            currentCity = selectedCity,
            onDismiss = { showLocationDialog = false },
            onSelectCity = onSelectCity,
            onUseCurrentLocation = onUseCurrentLocation,
        )
    }

    Column(Modifier.fillMaxSize()) {
        // Minimalist Asymmetric Cockpit Command Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            HeaderRow(
                user = user,
                selectedCity = selectedCity,
                onLocationClick = { showLocationDialog = true },
                onProfile = onProfile,
                unread = unreadCount(metrics.summary),
                onBell = onOpenNotifications,
                onWallet = onOpenWallet,
            )
        }

        // Scrollable Decluttered Midnight Cockpit
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(bottom = 16.dp)
        ) {
            Spacer(Modifier.height(6.dp))

            HomeGreetingLocationHeader(
                user = user,
                mechanics = metrics.mechanics,
                onHelpersClick = onNearbyMechanics,
            )

            Spacer(Modifier.height(14.dp))

            val liveTickerItems = tickerItems(vehicle, carHealth, metrics)
            if (liveTickerItems.isNotEmpty()) {
                Ticker(
                    items = liveTickerItems,
                    modifier = Modifier.padding(horizontal = 16.dp),
                    onClick = onFuelRates,
                )
                Spacer(Modifier.height(14.dp))
            }

            if (offlineError != null) {
                OfflineStatusBanner(
                    message = offlineError,
                    onRetry = onRetry,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                Spacer(Modifier.height(12.dp))
            }

            if (activeJob != null) {
                ActiveJobBanner(activeJob, onClick = { onOpenActiveJob(activeJob) })
                Spacer(Modifier.height(12.dp))
            }

            if (activeIntercityTrip != null) {
                ActiveIntercityTripBanner(
                    trip = activeIntercityTrip,
                    onClick = { onOpenActiveIntercityTrip(activeIntercityTrip.id) },
                )
                Spacer(Modifier.height(12.dp))
            }

            // 1. Clean Garage Card (Zero overlapping badges)
            VehicleHeroCard(vehicle, carHealth, onSetupVehicle, onCarHealth)

            Spacer(Modifier.height(16.dp))

            // 2. Clear Primary Action + 2 Secondary Decks
            BentoDispatchGrid(
                mechanics = metrics.mechanics,
                onOpenAssistance = onOpenAssistance,
                onOpenIntercityMarketplace = onOpenIntercityMarketplace,
                onAiMechanic = onAiMechanic,
            )

            Spacer(Modifier.height(18.dp))

            // 3. Clean 4-Tile Quick Services
            BentoQuickServicesStrip(
                onOpenAssistance = onOpenAssistance,
                onSelectCategory = onRequestHelpCategory,
                onNearbyMechanics = onNearbyMechanics,
                onCarHealth = onCarHealth,
                onAddFuel = onAddFuel,
                onMyJobs = onMyJobs,
            )

            Spacer(Modifier.height(16.dp))

            // 4. Trip Planner & Emergency SOS
            BentoPlannerAndSosRow(
                activeTrip = activeTrip,
                onPlanTrip = onPlanTrip,
                onOpenActiveTrip = onOpenActiveTrip,
                onSos = onSos,
            )

            Spacer(Modifier.height(18.dp))

            // 5. Weekly Activity Snapshot
            Box(Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = "This Week",
                    color = RaahiTextDim,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(8.dp))
            WeekStrip(metrics = metrics, onAddFuel = onAddFuel, modifier = Modifier.padding(horizontal = 16.dp))

            Spacer(Modifier.height(14.dp))

            DriveTrackingCard(
                hasLocationPermission = hasLocationPermission,
                isDrivingConfirmed = isDrivingConfirmed,
                trackedTripKm = trackedTripKm,
                onStartDrive = onStartDrive,
                onStopDrive = onStopDrive,
                onRequestLocationPermission = onRequestLocationPermission,
                autoDetectGap = autoDetectGap,
                onFixAutoDetectGap = onFixAutoDetectGap,
                rememberedBluetoothName = rememberedBluetoothName,
                isCarBluetoothConnected = isCarBluetoothConnected,
                pendingOfflineTrips = pendingOfflineTrips,
                onManageBluetooth = onManageBluetooth,
            )

            Spacer(Modifier.height(14.dp))

            RoleBasedMarketplaceDashboard(
                user = user,
                vehicle = vehicle,
                helperStatus = helperStatus,
                activeIntercityTrip = activeIntercityTrip,
                onCreateTrip = onCreateIntercityTrip,
                onAgentDashboard = onAgentIntercityDashboard,
                onDriverTrips = onDriverIntercityTrips,
                onOpenMarketplace = onOpenIntercityMarketplace,
                onOpenActiveTrip = onOpenActiveIntercityTrip,
                onTripHistory = onTripHistory,
                onBecomeHelper = onBecomeHelper,
            )

            if (user?.role == "HELPER" || user?.role == "MECHANIC") {
                Spacer(Modifier.height(14.dp))
                HelperApplicationStatusCard(
                    status = helperStatus, busy = helperBusy, error = helperError,
                    onToggle = onToggleHelperOnline, onRetry = onRefreshHelperStatus,
                    onOpenDashboard = onHelperDashboard, onApplyOrReview = onBecomeHelper,
                )
            }

            Spacer(Modifier.height(18.dp))
            Box(Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = "More Tools",
                    color = RaahiTextDim,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(8.dp))
            DailyRow(onOpenDaily)

            RaahiBottomDockSpacer()
        }
    }
}

@Composable
private fun HomeGreetingLocationHeader(
    user: UserDto?,
    mechanics: NearbyMechanics,
    onHelpersClick: () -> Unit,
) {
    val isDark = RaahiIsDark
    val firstName = user?.name?.trim()?.takeIf { it.isNotBlank() }?.split("\\s+".toRegex())?.firstOrNull()?.takeIf { it.isNotBlank() }
    val emeraldAccent = if (isDark) Color(0xFF10B981) else Color(0xFF059669)
    val radarText = when (mechanics) {
        is NearbyMechanics.Found -> {
            val count = if (mechanics.available > 0) mechanics.available else mechanics.total
            if (count > 0) "$count helpers live" else "Radar ready"
        }
        NearbyMechanics.Loading -> "Scanning..."
        NearbyMechanics.NoPermission -> "Enable GPS"
        else -> "24/7 Active"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (firstName != null) "Hey, $firstName" else "Welcome back",
                color = RaahiText,
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = RaahiDisplayFont,
                lineHeight = 29.sp,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Your roadside & trip cockpit",
                color = RaahiTextDim,
                fontSize = 13.sp,
            )
        }

        Spacer(Modifier.width(8.dp))

        Surface(
            modifier = Modifier.clickable(onClick = onHelpersClick),
            shape = RoundedCornerShape(50),
            color = if (isDark) Color(0xFF0E2922) else Color(0xFFECFDF5),
            border = BorderStroke(1.dp, emeraldAccent.copy(alpha = 0.45f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(emeraldAccent),
                )
                Text(
                    text = radarText,
                    color = emeraldAccent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun BentoDispatchGrid(
    mechanics: NearbyMechanics,
    onOpenAssistance: () -> Unit,
    onOpenIntercityMarketplace: () -> Unit,
    onAiMechanic: () -> Unit,
) {
    val isDark = RaahiIsDark
    val skyAccent = if (isDark) RaahiHudCyan else Color(0xFF0284C7)
    val etaBadge = when (mechanics) {
        is NearbyMechanics.Found -> if (mechanics.available > 0) "~15 MIN ETA" else "24/7 ACTIVE"
        else -> "INSTANT"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // FULL-WIDTH PRIMARY HERO: Clean Crimson-Amber Roadside Help Card matching logo palette
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(12.dp, RoundedCornerShape(22.dp), spotColor = Color(0xFFE11D48).copy(alpha = 0.35f))
                .clickable(onClick = onOpenAssistance),
            shape = RoundedCornerShape(22.dp),
            color = Color.Transparent,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFFE11D48), Color(0xFFFF5258), Color(0xFFFF8A2B))
                        )
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0x29FFFFFF)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Build,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0x26FFFFFF),
                            ) {
                                Text(
                                    text = etaBadge,
                                    color = Color.White,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(
                                    text = "Get Help",
                                    color = Color(0xFF0F172A),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = Color(0xFF0F172A),
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Need Roadside Assistance?",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = RaahiDisplayFont,
                        )
                        Text(
                            text = "Flat tyre, dead battery, fuel delivery or flatbed towing",
                            color = Color(0xE6FFFFFF),
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                        )
                    }
                }
            }
        }

        // BALANCED 2-COLUMN SECONDARY ROW: Highway Rides & AI Mechanic
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(onClick = onOpenIntercityMarketplace),
                shape = RoundedCornerShape(18.dp),
                color = RaahiGlass,
                border = BorderStroke(1.dp, RaahiBorder),
                shadowElevation = if (isDark) 4.dp else 1.5.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(skyAccent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DirectionsCar,
                                contentDescription = null,
                                tint = skyAccent,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = RaahiTextFaint,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Highway Rides",
                            color = RaahiText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = RaahiDisplayFont,
                        )
                        Text(
                            text = "Intercity & drivers",
                            color = RaahiTextDim,
                            fontSize = 12.sp,
                            maxLines = 1,
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(onClick = onAiMechanic),
                shape = RoundedCornerShape(18.dp),
                color = RaahiGlass,
                border = BorderStroke(1.dp, RaahiBorder),
                shadowElevation = if (isDark) 4.dp else 1.5.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(RaahiHudViolet.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = RaahiHudViolet,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = RaahiHudViolet.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = "AI",
                                color = RaahiHudViolet,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "AI Mechanic",
                            color = RaahiText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = RaahiDisplayFont,
                        )
                        Text(
                            text = "Instant fault scan",
                            color = RaahiTextDim,
                            fontSize = 12.sp,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

private data class BentoQuickPod(
    val label: String,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit,
)

@Composable
private fun BentoQuickServicesStrip(
    onOpenAssistance: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onNearbyMechanics: () -> Unit,
    onCarHealth: () -> Unit,
    onAddFuel: () -> Unit,
    onMyJobs: () -> Unit,
) {
    val isDark = RaahiIsDark
    val primaryAccent = if (isDark) RaahiPrimary else Color(0xFFE11D48)
    val skyAccent = if (isDark) RaahiHudCyan else Color(0xFF0284C7)
    val amberAccent = if (isDark) RaahiAmber else Color(0xFFD97706)
    val violetAccent = if (isDark) RaahiHudViolet else Color(0xFF7C3AED)
    val items = listOf(
        BentoQuickPod("Flat Tyre", Icons.Outlined.DonutLarge, primaryAccent) { onSelectCategory("puncture") },
        BentoQuickPod("Jumpstart", Icons.Outlined.BatteryChargingFull, amberAccent) { onSelectCategory("battery") },
        BentoQuickPod("Fuel Drop", Icons.Outlined.LocalGasStation, skyAccent) { onSelectCategory("fuel") },
        BentoQuickPod("Towing", Icons.Outlined.LocalShipping, violetAccent) { onSelectCategory("towing") },
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Quick Help",
                color = RaahiTextDim,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "All services →",
                color = primaryAccent,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable(onClick = onOpenAssistance),
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items.forEach { pod ->
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = pod.onClick),
                    shape = RoundedCornerShape(16.dp),
                    color = RaahiGlass,
                    border = BorderStroke(1.dp, RaahiBorder),
                    shadowElevation = if (isDark) 3.dp else 1.dp,
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(pod.accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(pod.icon, contentDescription = pod.label, tint = pod.accent, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = pod.label,
                            color = RaahiText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BentoPlannerAndSosRow(
    activeTrip: `in`.raahi.app.network.TripDto?,
    onPlanTrip: () -> Unit,
    onOpenActiveTrip: (String) -> Unit,
    onSos: () -> Unit,
) {
    val isDark = RaahiIsDark
    val skyAccent = if (isDark) RaahiHudCyan else Color(0xFF0284C7)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            modifier = Modifier
                .weight(1.65f)
                .fillMaxHeight()
                .clickable {
                    if (activeTrip != null) onOpenActiveTrip(activeTrip.id) else onPlanTrip()
                },
            shape = RoundedCornerShape(18.dp),
            color = RaahiGlass,
            border = BorderStroke(1.dp, RaahiBorder),
            shadowElevation = if (isDark) 4.dp else 1.5.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(skyAccent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (activeTrip != null) Icons.Filled.Navigation else Icons.Outlined.Map,
                        contentDescription = null,
                        tint = skyAccent,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (activeTrip != null) "Resume Drive" else "Trip Planner",
                        color = RaahiText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = RaahiDisplayFont,
                    )
                    Text(
                        text = if (activeTrip != null) "Open live route" else "Stops, tolls & fuel",
                        color = RaahiTextDim,
                        fontSize = 12.sp,
                        maxLines = 1,
                    )
                }
            }
        }

        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clickable(onClick = onSos),
            shape = RoundedCornerShape(18.dp),
            color = if (isDark) Color(0xFF280C15) else Color(0xFFFFE4EA),
            border = BorderStroke(1.dp, RaahiSosDanger.copy(alpha = 0.55f)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(RaahiSosDanger),
                    )
                    Text(
                        text = "SOS",
                        color = if (isDark) Color.White else RaahiSosDanger,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = RaahiDisplayFont,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Emergency",
                    color = RaahiSosDanger,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun HeaderRow(
    user: UserDto?,
    selectedCity: String,
    onLocationClick: () -> Unit,
    onProfile: () -> Unit,
    unread: Int,
    onBell: () -> Unit,
    onWallet: () -> Unit,
) {
    val isDark = LocalRaahiColors.current.isDark
    val primaryAccent = if (isDark) RaahiPrimary else Color(0xFFE11D48)
    val initials = user?.name?.trim()
        ?.split("\\s+".toRegex())
        ?.filter { it.isNotBlank() }
        ?.take(2)
        ?.joinToString("") { it.first().uppercaseChar().toString() }
        ?.ifBlank { "R" } ?: "R"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            RaahiRoadLogo(size = 26.dp)
            Surface(
                modifier = Modifier.clickable(onClick = onLocationClick),
                shape = RoundedCornerShape(50),
                color = RaahiGlass,
                border = BorderStroke(1.dp, RaahiBorder),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                ) {
                    Icon(
                        Icons.Filled.Place,
                        contentDescription = null,
                        tint = primaryAccent,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = selectedCity,
                        color = RaahiText,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Change city",
                        tint = RaahiTextDim,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BellWithBadge(unread = unread, onClick = onBell)

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color(0xFF162544) else Color(0xFF0F172A))
                    .border(1.5.dp, RaahiBrandGradient, CircleShape)
                    .clickable(onClick = onProfile),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = initials,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    fontFamily = RaahiDisplayFont,
                )
            }
        }
    }
}

@Composable
private fun BellWithBadge(unread: Int, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .size(36.dp)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = RaahiGlass,
        border = BorderStroke(1.dp, RaahiBorder),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                Icons.Outlined.Notifications,
                contentDescription = "Notifications",
                tint = RaahiText,
                modifier = Modifier.size(18.dp),
            )
            if (unread > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-7).dp, y = 7.dp)
                        .size(7.dp)
                        .background(RaahiOrange, CircleShape)
                )
            }
        }
    }
}

/**
 * Dynamic Drive Tracking Card:
 * - When permission missing: "Drive Tracking Paused", "Location access needed to detect drives automatically.", [Enable] button
 * - When driving confirmed: "Drive in Progress", "Recording trip distance · Odometer sync active", [Stop Drive] button
 * - When monitoring active: "Auto Drive Detection", "Monitoring for your next drive", compact [Monitoring] status indicator
 */
private enum class AutoDetectPermissionGap(val hint: String, val cta: String) {
    NOTIFICATION("Turn on notifications so drive popups appear", "Allow"),
    ACTIVITY_RECOGNITION("Allow motion detection for instant car wakeups", "Allow"),
    BACKGROUND_LOCATION("Set location to 'All the time' for closed-app auto-detect", "Settings"),
    FULL_SCREEN_ALERT("Allow full-screen popup for lock-screen drive alerts", "Enable"),
}

@Composable
private fun DriveTrackingCard(
    hasLocationPermission: Boolean,
    isDrivingConfirmed: Boolean,
    trackedTripKm: Double,
    onStartDrive: () -> Unit,
    onStopDrive: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    autoDetectGap: AutoDetectPermissionGap? = null,
    onFixAutoDetectGap: (AutoDetectPermissionGap) -> Unit = {},
    rememberedBluetoothName: String? = null,
    isCarBluetoothConnected: Boolean = false,
    pendingOfflineTrips: Int = 0,
    onManageBluetooth: () -> Unit = {},
) {
    val isDark = RaahiIsDark
    val cyanAccent = if (isDark) Color(0xFF10B981) else Color(0xFF059669)
    val (cardBg, cardBorder, spotTint) = when {
        !hasLocationPermission -> Triple(
            if (isDark) Color(0xFF281F0E) else Color(0xFFFFFBEB),
            if (isDark) Color(0xFF4A371F) else Color(0xFFFDE68A),
            Color(0x18D97706)
        )
        isDrivingConfirmed -> Triple(
            if (isDark) Color(0xFF0E2922) else Color(0xFFECFDF5),
            if (isDark) Color(0xFF1D4F42) else Color(0xFFA7F3D0),
            Color(0x2010B981)
        )
        else -> Triple(
            RaahiGlass,
            RaahiBorder,
            Color(0x1410B981)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .shadow(elevation = if (isDark) 3.dp else 1.5.dp, shape = RaahiCardShape, spotColor = spotTint)
            .background(cardBg, RaahiCardShape)
            .border(1.dp, cardBorder, RaahiCardShape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val (iconVector, iconTint, iconBg, title, subtitle) = when {
                !hasLocationPermission -> Quint(
                    Icons.Outlined.LocationOff,
                    RaahiAmber,
                    if (isDark) Color(0xFF3B2A16) else Color(0xFFFEF3C7),
                    "Ride KM Tracking Paused",
                    "Allow location to detect drives & count kms."
                )
                isDrivingConfirmed -> Quint(
                    Icons.Filled.Navigation,
                    cyanAccent,
                    if (isDark) Color(0xFF183654) else Color(0xFFDBEAFE),
                    "Ride KM Tracking On",
                    "${String.format(java.util.Locale.US, "%.1f", trackedTripKm)} km this ride · Odometer sync active"
                )
                else -> Quint(
                    Icons.Outlined.DirectionsCar,
                    cyanAccent,
                    cyanAccent.copy(alpha = 0.14f),
                    "Ride KM Monitor",
                    if (autoDetectGap == null) {
                        "Background auto-detect active · >10 km/h"
                    } else {
                        "Auto-detects >10 km/h · Tap Start anytime"
                    }
                )
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(iconBg, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconVector,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = RaahiText,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = RaahiDisplayFont
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = RaahiTextDim,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
            Spacer(Modifier.width(10.dp))

            when {
                !hasLocationPermission -> {
                    Button(
                        onClick = onRequestLocationPermission,
                        colors = ButtonDefaults.buttonColors(containerColor = RaahiWarning),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text("Enable", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                isDrivingConfirmed -> {
                    Button(
                        onClick = onStopDrive,
                        colors = ButtonDefaults.buttonColors(containerColor = RaahiError),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text("Stop Drive", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                else -> {
                    Button(
                        onClick = onStartDrive,
                        colors = ButtonDefaults.buttonColors(containerColor = RaahiBlue),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(
                            text = "Start",
                            color = raahiOnColor(RaahiBlue),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (autoDetectGap != null && hasLocationPermission && !isDrivingConfirmed) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isDark) Color(0xFF231B12) else Color(0xFFFFFBEB))
                    .border(
                        width = 1.dp,
                        color = if (isDark) Color(0xFF4A371F) else Color(0xFFFDE68A),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onFixAutoDetectGap(autoDetectGap) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = null,
                    tint = RaahiAmber,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = autoDetectGap.hint,
                    color = RaahiText,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = autoDetectGap.cta,
                    color = RaahiAmber,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Car Bluetooth Vehicle Link + Offline Sync Row
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(RaahiGlassStrong)
                .border(1.dp, RaahiBorderSoft, RoundedCornerShape(12.dp))
                .clickable(onClick = onManageBluetooth)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isCarBluetoothConnected -> RaahiGreen
                                !rememberedBluetoothName.isNullOrBlank() -> RaahiOrange
                                else -> RaahiTextFaint
                            }
                        )
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = when {
                        isCarBluetoothConnected && !rememberedBluetoothName.isNullOrBlank() ->
                            "Car BT Connected · $rememberedBluetoothName"
                        !rememberedBluetoothName.isNullOrBlank() ->
                            "Car BT Linked · $rememberedBluetoothName"
                        else -> "Link Car Bluetooth for hands-free auto trips"
                    },
                    color = RaahiTextDim,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (pendingOfflineTrips > 0) "$pendingOfflineTrips pending" else if (rememberedBluetoothName != null) "Manage" else "Pair",
                color = RaahiOrange,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private data class Quint<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)

/**
 * Compact, refined greeting header matching premium mobility product standards:
 * Minimal vertical space, calm hierarchy, and clear typography.
 */
@Composable
private fun AutomotiveHeroSection(user: UserDto?) {
    val firstName = user?.name?.trim()?.takeIf { it.isNotBlank() }?.split("\\s+".toRegex())?.firstOrNull()?.takeIf { it.isNotBlank() }
    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    val greeting = when (hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..20 -> "Good evening"
        else -> "Good evening"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 2.dp)
    ) {
        Text(
            text = if (firstName != null) "$greeting, $firstName" else greeting,
            color = RaahiText,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = RaahiDisplayFont,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "Safe journeys make happier stories.",
            color = RaahiTextDim,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

/**
 * Primary 2 cards matching Screen 6: Request Help & Find Mechanic
 */
@Composable
private fun PrimaryActionCards(
    onRequestHelp: () -> Unit,
    onRequestHelpCategory: (String) -> Unit = { onRequestHelp() },
    onOpenAssistance: () -> Unit = onRequestHelp,
    onNearbyMechanics: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Request Help card
        GlassCard(
            modifier = Modifier.weight(1f),
            shape = RaahiCardShape,
            onClick = onRequestHelp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val isDark = RaahiIsDark
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .background(if (isDark) Color(0xFF222629) else Color(0xFFEDF0F2), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SupportAgent,
                        contentDescription = null,
                        tint = RaahiText,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Request Help",
                    color = RaahiText,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = RaahiDisplayFont
                )
                Text(
                    text = "Get roadside assistance",
                    color = RaahiTextDim,
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }
        }

        // Find Mechanic card
        GlassCard(
            modifier = Modifier.weight(1f),
            shape = RaahiCardShape,
            onClick = onNearbyMechanics
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val isDark = RaahiIsDark
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .background(if (isDark) Color(0xFF14273E) else Color(0xFFF0F9FF), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = RaahiIcons.Wrench,
                        contentDescription = null,
                        tint = RaahiCyan,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Find Mechanic",
                    color = RaahiText,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = RaahiDisplayFont
                )
                Text(
                    text = "Near you",
                    color = RaahiTextDim,
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Secondary 3 actions matching Screen 6: My Jobs, Car Health, SOS Emergency
 */
@Composable
private fun SecondaryActionsRow(
    onMyJobs: () -> Unit,
    onCarHealth: () -> Unit,
    onSos: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SecondaryActionTile(
            title = "My Jobs",
            icon = Icons.Outlined.History,
            iconTint = RaahiAmber,
            modifier = Modifier.weight(1f),
            onClick = onMyJobs
        )
        SecondaryActionTile(
            title = "Car Health",
            icon = Icons.Outlined.DirectionsCar,
            iconTint = RaahiGreen,
            modifier = Modifier.weight(1f),
            onClick = onCarHealth
        )
        SecondaryActionTile(
            title = "SOS Emergency",
            icon = Icons.Outlined.Warning,
            iconTint = RaahiRed,
            isSos = true,
            modifier = Modifier.weight(1f),
            onClick = onSos
        )
    }
}

@Composable
private fun SecondaryActionTile(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    modifier: Modifier = Modifier,
    isSos: Boolean = false,
    onClick: () -> Unit,
) {
    val isDark = RaahiIsDark
    val bg = if (isSos) (if (isDark) Color(0xFF2E1719) else Color(0xFFFFF0ED)) else RaahiGlass
    val border = if (isSos) (if (isDark) Color(0xFF5A2429) else Color(0xFFFFCDD2)) else RaahiBorderSoft
    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        background = bg,
        borderColor = border,
        onClick = onClick
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = title,
                color = if (isSos) RaahiRed else RaahiText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                fontFamily = RaahiDisplayFont
            )
        }
    }
}

/**
 * AI Mechanic Card matching Screen 6
 */
@Composable
private fun AiMechanicCard(onClick: () -> Unit) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RaahiCardShape,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(Brush.linearGradient(listOf(Color(0xFFFF4D5A), Color(0xFFFF8A2B))), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "AI Mechanic",
                    color = RaahiText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = RaahiDisplayFont
                )
                Text(
                    text = "Ask anything about your car",
                    color = RaahiTextDim,
                    fontSize = 11.5.sp
                )
            }
            Icon(
                imageVector = RaahiIcons.ArrowRight,
                contentDescription = null,
                tint = RaahiTextDim,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun HelperApplicationStatusCard(
    status: HelperStatusDto?, busy: Boolean, error: String?,
    onToggle: (Boolean) -> Unit, onRetry: () -> Unit,
    onOpenDashboard: () -> Unit, onApplyOrReview: () -> Unit,
) {
    GlassCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text("Raahi Helper", color = RaahiText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            when {
                status == null -> {
                    Text(error ?: "Loading application status…", color = RaahiTextDim, fontSize = 12.5.sp)
                    TextButton(onClick = onRetry) { Text("Retry", color = RaahiText) }
                }
                status.applicationStatus == "APPROVED" -> {
                    Text(if (status.online) "You're online and can receive nearby requests."
                        else "You're offline. Go online to receive nearby requests.",
                        color = RaahiTextDim, fontSize = 12.5.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (status.online) "Online" else "Offline",
                            color = if (status.online) RaahiGreen else RaahiTextDim,
                            fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        if (busy) CircularProgressIndicator(color = RaahiPrimaryButton,
                            modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        else Switch(checked = status.online, onCheckedChange = onToggle,
                            enabled = status.accountActive && status.blockedUntil == null,
                            colors = SwitchDefaults.colors(checkedTrackColor = RaahiPrimaryButton,
                                checkedThumbColor = Color.White))
                    }
                    TextButton(onClick = onOpenDashboard) { Text("Open Helper Dashboard", color = RaahiText) }
                }
                else -> {
                    val info = when (status.applicationStatus) {
                        "PENDING" -> Triple("Application under review", "Your documents are waiting for approval.", "View status")
                        "REJECTED" -> Triple("Application not approved", status.rejectionReason ?: "Review your application.", "Review application")
                        "SUSPENDED" -> Triple("Helper account suspended", status.suspensionReason ?: "Contact support to review your account.", "View details")
                        else -> Triple("Become a Raahi helper", "Apply to receive nearby roadside requests.", "Apply now")
                    }
                    Text(info.first, color = RaahiText, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(info.second, color = RaahiTextDim, fontSize = 12.5.sp)
                    TextButton(onClick = onApplyOrReview) { Text(info.third, color = RaahiText) }
                }
            }
            if (!error.isNullOrBlank() && status != null) {
                Text(error, color = RaahiRed, fontSize = 12.sp)
                TextButton(onClick = onRetry) { Text("Retry", color = RaahiText) }
            }
        }
    }
}

@Composable
private fun BecomeHelperCard(onClick: () -> Unit) {
    val isDark = RaahiIsDark
    val cyanAccent = if (isDark) RaahiHudCyan else Color(0xFFE11D48)
    RowCard(modifier = Modifier.padding(horizontal = 16.dp), onClick = onClick) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(cyanAccent.copy(alpha = 0.14f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.History, contentDescription = null, tint = cyanAccent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Earn with Raahi", color = cyanAccent, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
            Text("Become a helper and earn cash helping stranded drivers nearby", color = RaahiTextDim, fontSize = 11.sp)
        }
        Text("Apply →", color = cyanAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@Composable
private fun HelperDashboardCard(onClick: () -> Unit) {
    val primaryAccent = if (RaahiIsDark) RaahiPrimary else Color(0xFFE11D48)
    RowCard(modifier = Modifier.padding(horizontal = 16.dp), onClick = onClick) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(primaryAccent.copy(alpha = 0.14f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.SupportAgent, contentDescription = null, tint = primaryAccent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Helper Dashboard", color = RaahiText, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
            Text("Go online, see nearby requests and your earnings", color = RaahiTextDim, fontSize = 11.sp)
        }
        Text("Open →", color = primaryAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@Composable
private fun ActiveJobBanner(job: JobDto, onClick: () -> Unit) {
    val isDark = RaahiIsDark
    val accent = if (isDark) RaahiAmber else Color(0xFFD97706)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) Color(0xFF241B0D) else Color(0xFFFFFBEB),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        shadowElevation = 3.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(accent.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.SupportAgent, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(if (job.viewerRole == "HELPER") "You have an active job" else "You have an active request", color = accent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(job.problemType, color = RaahiText, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            Text("View →", color = accent, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
        }
    }
}

@Composable
private fun ActiveIntercityTripBanner(
    trip: `in`.raahi.app.network.IntercityTripDto,
    onClick: () -> Unit,
) {
    val isDark = RaahiIsDark
    val accent = if (isDark) RaahiPrimary else Color(0xFFE11D48)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) Color(0xFF121F38) else Color(0xFFEFF6FF),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        shadowElevation = 3.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(accent.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.DirectionsCar, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ACTIVE INTERCITY TRIP", color = accent, fontWeight = FontWeight.Bold, fontSize = 10.5.sp, letterSpacing = 0.5.sp)
                    Surface(
                        color = accent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(trip.status.replace("_", " "), color = accent, fontWeight = FontWeight.Bold, fontSize = 9.5.sp, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text("${trip.pickupCity} → ${trip.destCity} (₹${trip.fare.toInt()})", color = RaahiText, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                Text("Tap for live route & OTP verification", color = RaahiTextDim, fontSize = 11.5.sp)
            }
            Text("Track →", color = accent, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
        }
    }
}

@Composable
private fun RoleBasedMarketplaceDashboard(
    user: UserDto?,
    vehicle: VehicleDto?,
    helperStatus: HelperStatusDto?,
    activeIntercityTrip: IntercityTripDto?,
    onCreateTrip: () -> Unit,
    onAgentDashboard: () -> Unit,
    onDriverTrips: () -> Unit,
    onOpenMarketplace: () -> Unit,
    onOpenActiveTrip: (String) -> Unit,
    onTripHistory: () -> Unit,
    onBecomeHelper: () -> Unit = {},
) {
    if (user == null) {
        return
    }
    val role = user.role.uppercase()
    val isTravelAgent = role == "TRAVEL_AGENT"
    val isOwner = role in listOf("VEHICLE_OWNER", "OWNER")

    when {
        isTravelAgent -> TravelAgentDashboardCard(
            helperStatus = helperStatus,
            activeIntercityTrip = activeIntercityTrip,
            onCreateTrip = onCreateTrip,
            onAgentDashboard = onAgentDashboard,
            onOpenMarketplace = onOpenMarketplace,
            onOpenActiveTrip = onOpenActiveTrip,
            onTripHistory = onTripHistory,
        )
        isOwner -> OwnerDashboardCard(
            activeIntercityTrip = activeIntercityTrip,
            onCreateTrip = onCreateTrip,
            onMyTrips = onAgentDashboard,
            onOpenActiveTrip = onOpenActiveTrip,
            onTripHistory = onTripHistory,
            onBecomeHelper = onBecomeHelper,
        )
        else -> DriverDashboardCard(
            activeIntercityTrip = activeIntercityTrip,
            onDriverTrips = onDriverTrips,
            onOpenMarketplace = onOpenMarketplace,
            onOpenActiveTrip = onOpenActiveTrip,
            onTripHistory = onTripHistory,
        )
    }
}

@Composable
private fun OwnerDashboardCard(
    activeIntercityTrip: IntercityTripDto?,
    onCreateTrip: () -> Unit,
    onMyTrips: () -> Unit,
    onOpenActiveTrip: (String) -> Unit,
    onTripHistory: () -> Unit,
    onBecomeHelper: () -> Unit = {},
) {
    val isDark = RaahiIsDark
    val primaryAccent = if (isDark) RaahiPrimary else Color(0xFFE11D48)
    val cyanAccent = if (isDark) RaahiHudCyan else Color(0xFFE11D48)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        color = RaahiGlass,
        border = BorderStroke(1.dp, RaahiBorder),
        shadowElevation = if (isDark) 4.dp else 1.5.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Intercity · Vehicle Owner",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = RaahiText,
                    fontFamily = RaahiDisplayFont
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = cyanAccent.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = "0% Fee",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = cyanAccent,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = "Post your personal vehicle trip and choose from verified highway drivers.",
                fontSize = 12.5.sp,
                color = RaahiTextDim,
                lineHeight = 17.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onCreateTrip,
                    modifier = Modifier.weight(1.2f).height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryAccent,
                        contentColor = raahiOnColor(primaryAccent)
                    )
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Post Trip", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onMyTrips,
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RaahiBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = RaahiGlassStrong,
                        contentColor = RaahiText
                    )
                ) {
                    Text("My Trips", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
            if (activeIntercityTrip != null) {
                Text(
                    text = "Active: ${activeIntercityTrip.pickupCity} → ${activeIntercityTrip.destCity} · Track →",
                    color = cyanAccent,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onOpenActiveTrip(activeIntercityTrip.id) }
                )
            }
            HorizontalDivider(color = RaahiBorderSoft)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onBecomeHelper)
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Earn with Raahi · Become a Helper Partner",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = RaahiOrange,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = RaahiOrange,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun TravelAgentDashboardCard(
    helperStatus: HelperStatusDto?,
    activeIntercityTrip: IntercityTripDto?,
    onCreateTrip: () -> Unit,
    onAgentDashboard: () -> Unit,
    onOpenMarketplace: () -> Unit,
    onOpenActiveTrip: (String) -> Unit,
    onTripHistory: () -> Unit,
) {
    val isDark = RaahiIsDark
    val primaryAccent = if (isDark) RaahiPrimary else Color(0xFFE11D48)
    val cyanAccent = if (isDark) RaahiHudCyan else Color(0xFFE11D48)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        color = RaahiGlass,
        border = BorderStroke(1.dp, RaahiBorder),
        shadowElevation = if (isDark) 4.dp else 1.5.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Agency Fleet Hub",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = RaahiText,
                    fontFamily = RaahiDisplayFont
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = primaryAccent.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = "Travel Agent",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryAccent,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = "Publish intercity routes, assign drivers, and track commission settlements.",
                fontSize = 12.5.sp,
                color = RaahiTextDim,
                lineHeight = 17.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onCreateTrip,
                    modifier = Modifier.weight(1.1f).height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryAccent,
                        contentColor = raahiOnColor(primaryAccent)
                    )
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Create Trip", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onAgentDashboard,
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RaahiBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = RaahiGlassStrong,
                        contentColor = RaahiText
                    )
                ) {
                    Text("Agency Hub", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Marketplace →",
                    color = cyanAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable(onClick = onOpenMarketplace)
                )
                Text(
                    text = "History →",
                    color = RaahiTextDim,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable(onClick = onTripHistory)
                )
            }
        }
    }
}

@Composable
private fun DriverDashboardCard(
    activeIntercityTrip: IntercityTripDto?,
    onDriverTrips: () -> Unit,
    onOpenMarketplace: () -> Unit,
    onOpenActiveTrip: (String) -> Unit,
    onTripHistory: () -> Unit,
) {
    val isDark = RaahiIsDark
    val primaryAccent = if (isDark) RaahiPrimary else Color(0xFFE11D48)
    val cyanAccent = if (isDark) RaahiHudCyan else Color(0xFFE11D48)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        color = RaahiGlass,
        border = BorderStroke(1.dp, RaahiBorder),
        shadowElevation = if (isDark) 4.dp else 1.5.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Intercity Driver Hub",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = RaahiText,
                    fontFamily = RaahiDisplayFont
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = cyanAccent.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = "Routes Open",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = cyanAccent,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = "Browse paid highway corridors, manage your interests and assigned trips.",
                fontSize = 12.5.sp,
                color = RaahiTextDim,
                lineHeight = 17.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenMarketplace,
                    modifier = Modifier.weight(1.15f).height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryAccent,
                        contentColor = raahiOnColor(primaryAccent)
                    )
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Find Trips", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onDriverTrips,
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RaahiBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = RaahiGlassStrong,
                        contentColor = RaahiText
                    )
                ) {
                    Text("My Rides", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
            if (activeIntercityTrip != null) {
                Text(
                    text = "Assigned: ${activeIntercityTrip.pickupCity} → ${activeIntercityTrip.destCity} · Start →",
                    color = cyanAccent,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onOpenActiveTrip(activeIntercityTrip.id) }
                )
            } else {
                Text(
                    text = "View Completed Rides →",
                    color = RaahiTextDim,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable(onClick = onTripHistory)
                )
            }
        }
    }
}

@Composable
private fun HomeVehicleFeatureChip(text: String) {
    val isDark = RaahiIsDark
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (isDark) Color(0xFF1E2225) else Color(0xFFF4F6F8),
        border = BorderStroke(0.5.dp, if (isDark) Color(0xFF2E3338) else Color(0xFFE2E6EA))
    ) {
        Text(
            text = "✓ $text",
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            color = RaahiTextDim,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun VehicleHeroCard(
    vehicle: VehicleDto?,
    carHealth: CarHealthDto?,
    onSetupVehicle: () -> Unit,
    onCarHealth: () -> Unit
) {
    val isDark = RaahiIsDark
    val primaryAccent = if (isDark) RaahiPrimary else Color(0xFFE11D48)
    val cyanAccent = if (isDark) RaahiHudCyan else Color(0xFFE11D48)

    if (vehicle == null) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clickable(onClick = onSetupVehicle),
            shape = RoundedCornerShape(22.dp),
            color = RaahiGlass,
            border = BorderStroke(1.dp, RaahiBorder),
            shadowElevation = if (isDark) 6.dp else 2.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MY GARAGE",
                        color = cyanAccent,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Add Your Vehicle",
                        color = RaahiText,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = RaahiDisplayFont,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Track car health, odometer & service reminders.",
                        color = RaahiTextDim,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = primaryAccent,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Add,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "Add Vehicle",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(width = 108.dp, height = 84.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(RaahiGlassStrong),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_hyundai_creta_front),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(92.dp),
                    )
                }
            }
        }
        return
    }

    // REGISTERED VEHICLE: Clean stage — ScoreRing sits beside the car, NEVER overlapping it
    val (serviceText, serviceTone) = serviceStat(carHealth)
    val healthColor = when (serviceTone) {
        ServiceTone.NO_DATA -> cyanAccent
        ServiceTone.OK -> cyanAccent
        ServiceTone.DUE_SOON -> RaahiAmber
        ServiceTone.OVERDUE -> RaahiRed
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(22.dp),
        color = RaahiGlass,
        border = BorderStroke(1.dp, RaahiBorder),
        shadowElevation = if (isDark) 6.dp else 2.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${vehicle.brand} ${vehicle.model}".trim(),
                        color = RaahiText,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = RaahiDisplayFont,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                    if (!vehicle.variant.isNullOrBlank()) {
                        Text(
                            text = vehicle.variant,
                            color = RaahiTextDim,
                            fontSize = 12.sp,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                VehicleNumberPlate(
                    registrationNumber = vehicle.registrationNumber,
                    style = LicensePlateStyle.Compact,
                )
            }

            Spacer(Modifier.height(12.dp))

            // Dedicated Stage: Car Image on Left, Health Score on Right (Zero overlap)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(RaahiGlassStrong)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(82.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    VehicleIllustration(
                        size = VehicleIllustrationSize.Compact,
                        vehicleBrand = vehicle.brand,
                        vehicleModel = vehicle.model,
                        contentDescription = "${vehicle.brand} ${vehicle.model}",
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(RaahiGlass)
                        .border(1.dp, RaahiBorderSoft, RoundedCornerShape(12.dp))
                        .clickable(onClick = onCarHealth)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ScoreRing(
                        score = carHealth?.score ?: 90,
                        ringSize = 46.dp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Car Health",
                        color = RaahiTextDim,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = RaahiGlassStrong,
                    ) {
                        Text(
                            text = if (vehicle.odometerKm > 0) "%,d km".format(vehicle.odometerKm) else "0 km",
                            color = RaahiText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = RaahiGlassStrong,
                    ) {
                        Text(
                            text = vehicle.fuelType.uppercase(),
                            color = RaahiTextDim,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier.clickable(onClick = onCarHealth),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(healthColor),
                    )
                    Text(
                        text = serviceText,
                        color = healthColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Row(
                    modifier = Modifier.clickable(onClick = onSetupVehicle),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Manage Garage",
                        color = primaryAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = primaryAccent,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun WeekStrip(metrics: HomeMetrics, onAddFuel: () -> Unit, modifier: Modifier = Modifier) {
    val isDark = RaahiIsDark
    val skyAccent = if (isDark) RaahiHudCyan else Color(0xFF0284C7)
    val emeraldAccent = if (isDark) Color(0xFF10B981) else Color(0xFF059669)
    val km = weeklyKmStat(metrics.summary)
    val helps = helpsGivenStat(metrics.summary)
    val fuel = fuelSpendStat(metrics.fuel)
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        WeekStat(Icons.Outlined.DirectionsCar, km.value, km.label, skyAccent, Modifier.weight(1f))
        WeekStat(Icons.Outlined.SupportAgent, helps.value, helps.label, emeraldAccent, Modifier.weight(1f))
        WeekStat(Icons.Outlined.WaterDrop, fuel.value, fuel.label, RaahiPlasmaCoral, Modifier.weight(1f), onClick = onAddFuel)
    }
}

@Composable
private fun WeekStat(
    icon: ImageVector,
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier,
    onClick: (() -> Unit)? = null,
) {
    val isDark = RaahiIsDark
    Surface(
        modifier = modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(16.dp),
        color = RaahiGlass,
        border = BorderStroke(1.dp, RaahiBorder),
        shadowElevation = if (isDark) 3.dp else 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                }
                Text(
                    label,
                    color = RaahiTextDim,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                value,
                color = RaahiText,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = RaahiDisplayFont,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PlanTripCard(
    activeTrip: `in`.raahi.app.network.TripDto?,
    onPlanTrip: () -> Unit,
    onOpenActiveTrip: (String) -> Unit,
) {
    val isDark = RaahiIsDark
    if (activeTrip != null) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clickable { onOpenActiveTrip(activeTrip.id) },
            shape = RoundedCornerShape(18.dp),
            color = if (isDark) Color(0xFF13243A) else Color(0xFFF0F9FF),
            border = BorderStroke(1.dp, if (isDark) Color(0xFF5C2334) else Color(0xFFFDA4AF)),
            shadowElevation = 3.5.dp,
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isDark) Color(0xFF3D1724) else Color(0xFFFFE4E6)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Navigation, contentDescription = null, tint = Color(0xFFE11D48), modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("ACTIVE HIGHWAY TRIP", color = Color(0xFFE11D48), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                        Spacer(Modifier.width(8.dp))
                        Box(Modifier.size(6.dp).clip(CircleShape).background(RaahiHudCyan))
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(activeTrip.title, color = RaahiText, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = RaahiDisplayFont)
                    Text("${activeTrip.distanceKm} km · In progress", color = RaahiTextDim, fontSize = 12.sp)
                }
                Text("Resume →", color = Color(0xFFE11D48), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    } else {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clickable(onClick = onPlanTrip),
            shape = RoundedCornerShape(18.dp),
            color = if (isDark) Color(0xFF24201A) else Color(0xFFFFFDF9),
            border = BorderStroke(1.dp, if (isDark) Color(0xFF45331E) else Color(0xFFFFD180)),
            shadowElevation = 3.5.dp,
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isDark) Color(0xFF382514) else Color(0xFFFFF3E0)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Place, contentDescription = null, tint = Color(0xFFEF6C00), modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Plan a Highway Trip", color = RaahiText, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = RaahiDisplayFont)
                    Spacer(Modifier.height(2.dp))
                    Text("Fuel stops, pit stops & weather warnings", color = RaahiTextDim, fontSize = 12.sp)
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = RaahiPrimaryButton,
                    shadowElevation = 2.dp
                ) {
                    Text(
                        "Plan →",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyRow(onOpenDaily: (String) -> Unit) {
    val isDark = RaahiIsDark
    val primaryAccent = if (isDark) RaahiPrimary else Color(0xFFE11D48)
    val skyAccent = if (isDark) RaahiHudCyan else Color(0xFF0284C7)
    val emeraldAccent = if (isDark) Color(0xFF10B981) else Color(0xFF059669)
    val tealAccent = if (isDark) Color(0xFF2DD4BF) else Color(0xFF0D9488)
    val violetAccent = if (isDark) RaahiHudViolet else Color(0xFF7C3AED)
    val amberAccent = if (isDark) RaahiAmber else Color(0xFFD97706)
    val items = listOf(
        BentoQuickPod("Car Health", Icons.Outlined.Favorite, emeraldAccent) { onOpenDaily("report") },
        BentoQuickPod("Glovebox", Icons.Outlined.Description, skyAccent) { onOpenDaily("glovebox") },
        BentoQuickPod("Paisa Bachao", Icons.Outlined.AccountBalanceWallet, amberAccent) { onOpenDaily("paisa") },
        BentoQuickPod("Fuel Rates", Icons.Outlined.LocalGasStation, RaahiPlasmaCoral) { onOpenDaily("fuel") },
        BentoQuickPod("Trip Logs", Icons.Outlined.History, skyAccent) { onOpenDaily("trips") },
        BentoQuickPod("Alerts", Icons.Outlined.Warning, RaahiRed) { onOpenDaily("alerts") },
        BentoQuickPod("Places", Icons.Outlined.Map, tealAccent) { onOpenDaily("places") },
        BentoQuickPod("Tips", Icons.Outlined.AutoAwesome, violetAccent) { onOpenDaily("tips") },
        BentoQuickPod("Shop", Icons.Outlined.ShoppingBag, primaryAccent) { onOpenDaily("shop") },
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(horizontal = 16.dp)) {
        items(items) { pod ->
            Surface(
                modifier = Modifier
                    .width(96.dp)
                    .clickable(onClick = pod.onClick),
                shape = RoundedCornerShape(16.dp),
                color = RaahiGlass,
                border = BorderStroke(1.dp, RaahiBorder),
                shadowElevation = if (isDark) 3.dp else 1.dp,
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(pod.accent.copy(alpha = 0.14f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(pod.icon, contentDescription = pod.label, tint = pod.accent, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.height(7.dp))
                    Text(
                        pod.label,
                        color = RaahiText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}


private fun hasLocationPermission(context: android.content.Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

data class CityLocation(val name: String, val state: String, val lat: Double, val lng: Double)

val POPULAR_CITIES = listOf(
    CityLocation("Chandigarh", "Chandigarh", 30.7333, 76.7794),
    CityLocation("Mohali", "Punjab", 30.7046, 76.7179),
    CityLocation("Panchkula", "Haryana", 30.6942, 76.8606),
    CityLocation("Zirakpur", "Punjab", 30.6425, 76.8173),
    CityLocation("Delhi NCR", "Delhi", 28.6139, 77.2090),
    CityLocation("Gurgaon", "Haryana", 28.4595, 77.0266),
    CityLocation("Noida", "Uttar Pradesh", 28.5355, 77.3910),
    CityLocation("Ludhiana", "Punjab", 30.9010, 75.8573),
    CityLocation("Amritsar", "Punjab", 31.6340, 74.8723),
    CityLocation("Shimla", "Himachal Pradesh", 31.1048, 77.1734),
    CityLocation("Manali", "Himachal Pradesh", 32.2432, 77.1892),
    CityLocation("Jaipur", "Rajasthan", 26.9124, 75.7873),
    CityLocation("Mumbai", "Maharashtra", 19.0760, 72.8777),
    CityLocation("Bengaluru", "Karnataka", 12.9716, 77.5946),
    CityLocation("Pune", "Maharashtra", 18.5204, 73.8567),
)

@Composable
fun LocationSelectionDialog(
    currentCity: String,
    onDismiss: () -> Unit,
    onSelectCity: (String, Double, Double) -> Unit,
    onUseCurrentLocation: (Boolean, (Boolean, String?) -> Unit) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var isDetectingGps by remember { mutableStateOf(false) }
    var isResolvingCustomLocation by remember { mutableStateOf(false) }
    var gpsError by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val isDark = RaahiIsDark

    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                      permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            isDetectingGps = true
            gpsError = null
            onUseCurrentLocation(true) { success, name ->
                isDetectingGps = false
                if (success) {
                    onDismiss()
                } else {
                    gpsError = name ?: "Could not detect location"
                }
            }
        } else {
            gpsError = "Location permission denied"
        }
    }

    val filteredCities = remember(searchQuery) {
        if (searchQuery.isBlank()) {
            CityCatalogue.popularCities()
        } else {
            CityCatalogue.filter(searchQuery)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        dismissButton = {},
        containerColor = RaahiBg,
        shape = RoundedCornerShape(24.dp),
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Select Location",
                        fontFamily = RaahiDisplayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = RaahiText
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = RaahiTextDim)
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Use current location button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(1.dp, RoundedCornerShape(14.dp), spotColor = Color(0x10000000))
                        .background(RaahiGlass, RoundedCornerShape(14.dp))
                        .border(1.dp, if (isDark) Color(0xFF2E3338) else Color(0xFFE3E7E9), RoundedCornerShape(14.dp))
                        .clickable {
                            val hasPermission = hasLocationPermission(context)
                            if (hasPermission) {
                                isDetectingGps = true
                                gpsError = null
                                onUseCurrentLocation(true) { success, name ->
                                    isDetectingGps = false
                                    if (success) onDismiss() else gpsError = name ?: "Could not detect location"
                                }
                            } else {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(if (isDark) Color(0xFF222629) else Color(0xFFEDF0F2), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isDetectingGps) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = RaahiPrimaryButton, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Navigation, contentDescription = null, tint = RaahiText, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Use current location", color = RaahiText, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = if (isDetectingGps) "Acquiring GPS fix..." else (gpsError ?: "GPS auto-detect for road help & mechanics"),
                            color = if (gpsError != null) RaahiRed else RaahiTextDim,
                            fontSize = 11.sp
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Search field
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search city (e.g. Abohar, Chandigarh, Jaipur)", fontSize = 12.5.sp, color = RaahiTextFaint) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = RaahiGlass,
                        unfocusedContainerColor = RaahiGlass,
                        focusedBorderColor = RaahiOrange,
                        unfocusedBorderColor = RaahiBorder,
                        focusedTextColor = RaahiText,
                        unfocusedTextColor = RaahiText
                    )
                )

                Spacer(Modifier.height(12.dp))

                // City List
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    filteredCities.forEach { city ->
                        val isSelected = currentCity.equals(city.name, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) RaahiOrange.copy(alpha = 0.10f) else Color.Transparent)
                                .clickable {
                                    onSelectCity(city.name, city.lat, city.lng)
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Place,
                                contentDescription = null,
                                tint = if (isSelected) RaahiOrange else RaahiTextFaint,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(city.name, color = if (isSelected) RaahiOrange else RaahiText, fontSize = 13.5.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium)
                                Text("${city.region} • ${city.state}", color = RaahiTextDim, fontSize = 10.5.sp)
                            }
                            if (isSelected) {
                                Text("Selected", color = RaahiOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (filteredCities.isEmpty() && searchQuery.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(RaahiOrange.copy(alpha = 0.08f))
                                .clickable(enabled = !isResolvingCustomLocation) {
                                    coroutineScope.launch {
                                        isResolvingCustomLocation = true
                                        val resolved = LocationResolver.resolveCoordinates(context, searchQuery)
                                        isResolvingCustomLocation = false
                                        val lat = resolved?.first ?: 30.1453
                                        val lng = resolved?.second ?: 74.1993
                                        onSelectCity(searchQuery.trim(), lat, lng)
                                        onDismiss()
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isResolvingCustomLocation) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = RaahiOrange, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Filled.Place, contentDescription = null, tint = RaahiOrange, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Use \"$searchQuery\"", color = RaahiOrange, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                Text("Resolve coordinates for village / town", color = RaahiTextDim, fontSize = 10.5.sp)
                            }
                        }
                    }
                }
            }
        }
    )
}
