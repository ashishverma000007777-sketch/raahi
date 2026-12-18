package `in`.raahi.app.ui.screens.jobs

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TwoWheeler
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.MapsInitializer
import com.google.android.gms.maps.model.LatLng as GoogleLatLng
import `in`.raahi.app.data.VehicleCategory
import `in`.raahi.app.ui.components.FuturisticHudBackdrop
import `in`.raahi.app.ui.components.rememberLocationPermissionState
import `in`.raahi.app.ui.theme.RaahiBg
import `in`.raahi.app.ui.theme.RaahiBg2
import `in`.raahi.app.ui.theme.RaahiBlue
import `in`.raahi.app.ui.theme.RaahiBodyFont
import `in`.raahi.app.ui.theme.RaahiBorder
import `in`.raahi.app.ui.theme.RaahiBorderSoft
import `in`.raahi.app.ui.theme.RaahiBrandGradient
import `in`.raahi.app.ui.theme.RaahiCyanGradient
import `in`.raahi.app.ui.theme.RaahiDisplayFont
import `in`.raahi.app.ui.theme.RaahiElectricLime
import `in`.raahi.app.ui.theme.RaahiGlass
import `in`.raahi.app.ui.theme.RaahiGlassBorderBrush
import `in`.raahi.app.ui.theme.RaahiGreen
import `in`.raahi.app.ui.theme.RaahiHudCyan
import `in`.raahi.app.ui.theme.RaahiIsDark
import `in`.raahi.app.ui.theme.RaahiLightOrange
import `in`.raahi.app.ui.theme.RaahiLimeDark
import `in`.raahi.app.ui.theme.RaahiLimeGradient
import `in`.raahi.app.ui.theme.RaahiLimeInk
import `in`.raahi.app.ui.theme.RaahiNavy
import `in`.raahi.app.ui.theme.RaahiNavyMedium
import `in`.raahi.app.ui.theme.RaahiOrange
import `in`.raahi.app.ui.theme.RaahiPrimary
import `in`.raahi.app.ui.theme.RaahiRed
import `in`.raahi.app.ui.theme.RaahiSoftBlueBg
import `in`.raahi.app.ui.theme.RaahiText
import `in`.raahi.app.ui.theme.RaahiTextDim
import `in`.raahi.app.ui.theme.RaahiTextFaint

/**
 * 3-step Roadside Assistance Request Flow + Map Pin Location Confirmation
 * matching Pages 14–22 of RAAHI.pdf.
 */
@Composable
fun RequestHelpScreen(
    onBack: () -> Unit,
    onCreated: (jobId: String) -> Unit,
    initialProblem: String? = null,
    viewModel: RequestHelpViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val permission = rememberLocationPermissionState()

    val validInitial = initialProblem?.takeIf { id -> PROBLEM_TYPES.any { it.id == id } }
    var step by remember { mutableIntStateOf(if (validInitial != null) 2 else 1) } // 1, 2, 3, or 4 (Map Confirm)

    // Step 2 sub-selections per category (Pages 15–20)
    var breakdownIssues by remember { mutableStateOf(setOf("Engine won’t start")) }
    var breakdownNote by remember { mutableStateOf("") }

    var tyreIssues by remember { mutableStateOf(setOf("Puncture")) }
    var hasUsableSpare by remember { mutableStateOf(true) }
    var whichTyre by remember { mutableStateOf("Rear R") }

    var batteryIssues by remember { mutableStateOf(setOf("Jump-start")) }
    var batteryAge by remember { mutableStateOf("2–4 yrs") }

    var fuelType by remember { mutableStateOf("Petrol") }
    var fuelQty by remember { mutableStateOf("5 litres") }

    var towType by remember { mutableStateOf("Flatbed tow (recommended)") }
    var towDropLocation by remember { mutableStateOf("") }

    var otherIssue by remember { mutableStateOf("Clutch or gearbox") }
    var otherNote by remember { mutableStateOf("") }

    // Step 3/4 location landmark & custom offer
    var landmark by remember { mutableStateOf("") }
    var showEditPrice by remember { mutableStateOf(false) }

    LaunchedEffect(validInitial) {
        if (validInitial != null && state.selectedProblem == null) {
            viewModel.selectProblem(validInitial)
        }
    }

    LaunchedEffect(permission.isGranted) {
        if (permission.isGranted && state.location is LocationFixState.Idle) {
            viewModel.fetchLocation()
        }
    }

    LaunchedEffect(state.submit) {
        val submit = state.submit
        if (submit is SubmitState.Success) onCreated(submit.jobId)
    }

    fun handleBack() {
        when (step) {
            4 -> step = 3
            3 -> step = 2
            2 -> step = 1
            else -> onBack()
        }
    }

    BackHandler(onBack = ::handleBack)

    val selectedProblemObj = PROBLEM_TYPES.firstOrNull { it.id == state.selectedProblem } ?: PROBLEM_TYPES[1]
    val isBike = state.vehicleCategory == VehicleCategory.BIKE

    fun buildSummaryLine(): String {
        val vehTag = if (isBike) "Bike" else state.vehicleCategory.label
        return when (selectedProblemObj.id) {
            "breakdown" -> "$vehTag · ${breakdownIssues.joinToString(", ").ifBlank { "Vehicle breakdown" }}"
            "puncture" -> {
                val pos = if (isBike) (if (whichTyre.startsWith("Front", true)) "front tyre" else "rear tyre") else whichTyre.lowercase()
                "$vehTag Tyre · ${tyreIssues.firstOrNull() ?: "Puncture"}, $pos"
            }
            "battery" -> "$vehTag Battery · ${batteryIssues.firstOrNull() ?: "Jump-start"} ($batteryAge)"
            "fuel" -> "$vehTag Fuel · $fuelType ($fuelQty)"
            "towing" -> "$vehTag Towing · $towType"
            else -> "$vehTag · $otherIssue"
        }
    }

    fun buildCompiledNote(): String {
        val parts = mutableListOf<String>()
        parts += if (isBike) "[BIKE / 2-WHEELER]" else "[${state.vehicleCategory.id}]"
        when (selectedProblemObj.id) {
            "breakdown" -> {
                if (breakdownIssues.isNotEmpty()) parts += breakdownIssues.joinToString(", ")
                if (breakdownNote.isNotBlank()) parts += breakdownNote.trim()
            }
            "puncture" -> {
                parts += tyreIssues.joinToString(", ").ifBlank { "Puncture" }
                if (isBike) {
                    val bikeTyrePos = if (whichTyre.startsWith("Front", true)) "Front Tyre" else "Rear Tyre"
                    parts += "Tyre: $bikeTyrePos"
                    parts += if (hasUsableSpare) "Tubeless tyre" else "Tube tyre"
                } else {
                    parts += "Tyre: $whichTyre"
                    parts += if (hasUsableSpare) "Spare tyre available in boot" else "No usable spare tyre"
                }
            }
            "battery" -> {
                parts += batteryIssues.joinToString(", ").ifBlank { "Jump-start" }
                parts += "Battery age: $batteryAge"
            }
            "fuel" -> {
                parts += "$fuelType · $fuelQty"
            }
            "towing" -> {
                parts += towType
                if (towDropLocation.isNotBlank()) parts += "Drop: ${towDropLocation.trim()}"
            }
            else -> {
                parts += otherIssue
                if (otherNote.isNotBlank()) parts += otherNote.trim()
            }
        }
        if (landmark.isNotBlank()) parts += "Landmark: ${landmark.trim()}"
        return parts.joinToString(" · ")
    }

    if (step == 4) {
        ConfirmLocationMapStep(
            locationState = state.location,
            cityLabel = state.cityLabel,
            landmark = landmark,
            onLandmarkChange = { landmark = it },
            hasPermission = permission.isGranted,
            onRequestPermission = permission.request,
            onRetryLocation = viewModel::fetchLocation,
            onBack = { step = 3 },
            onConfirmLocation = { lat, lng, searchNote ->
                if (lat != null && lng != null) {
                    viewModel.updateManualCoordinates(lat, lng, searchNote)
                }
                viewModel.submit(buildCompiledNote())
            },
            isSubmitting = state.submit is SubmitState.Submitting,
            submitError = (state.submit as? SubmitState.Error)?.message,
        )
        return
    }

    val headerTitle = when (step) {
        1 -> "Select assistance"
        2 -> when (selectedProblemObj.id) {
            "breakdown" -> "Breakdown assistance"
            "puncture" -> "Tyre assistance"
            "battery" -> "Battery assistance"
            "fuel" -> "Fuel assistance"
            "towing" -> "Towing assistance"
            else -> "Other mechanical"
        }
        else -> "Review request"
    }

    val headerSubtitle = when (step) {
        1 -> "Step 1 of 3 · What happened?"
        2 -> "Step 2 of 3 · Tell us more"
        else -> "Step 3 of 3 · Confirm details"
    }

    val progressFraction = when (step) {
        1 -> 0.33f
        2 -> 0.66f
        else -> 1f
    }

    Box(modifier = Modifier.fillMaxSize().background(RaahiBg)) {
        FuturisticHudBackdrop()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // Top bar + glowing cyan-to-orange progress bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Transparent)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = ::handleBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = RaahiText,
                        )
                    }
                    Column(modifier = Modifier.padding(start = 4.dp)) {
                        Text(
                            text = headerTitle,
                            color = RaahiText,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = RaahiDisplayFont,
                        )
                        Text(
                            text = headerSubtitle.uppercase(),
                            color = if (RaahiIsDark) RaahiElectricLime else RaahiLimeDark,
                            fontSize = 10.5.sp,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 0.8.sp,
                        )
                    }
                }
                // Horizontal Segmented Pill Capsules: 01 ISSUE -> 02 SPECS -> 03 LAUNCH
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val steps = listOf(1 to "01 ISSUE", 2 to "02 SPECS", 3 to "03 LAUNCH")
                    steps.forEach { (idx, label) ->
                        val active = step == idx
                        val passed = step > idx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(enabled = idx < step) { step = idx },
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                active -> if (RaahiIsDark) RaahiElectricLime else Color(0xFF0A0D16)
                                passed -> RaahiElectricLime.copy(alpha = 0.20f)
                                else -> RaahiGlass
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    active -> if (RaahiIsDark) RaahiElectricLime else Color(0xFF0A0D16)
                                    passed -> RaahiElectricLime.copy(alpha = 0.55f)
                                    else -> RaahiBorderSoft
                                },
                            ),
                        ) {
                            Text(
                                text = label,
                                color = when {
                                    active -> Color.White
                                    passed -> if (RaahiIsDark) RaahiPrimary else Color(0xFF2563EB)
                                    else -> RaahiTextFaint
                                },
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.padding(vertical = 7.dp),
                            )
                        }
                    }
                }
            }

            // Step Body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                when (step) {
                    1 -> {
                        val activeId = state.selectedProblem ?: "puncture"
                        LaunchedEffect(Unit) {
                            if (state.selectedProblem == null) viewModel.selectProblem("puncture")
                        }
                        Text(
                            text = "VEHICLE TYPE",
                            color = RaahiTextFaint,
                            fontSize = 10.5.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                VehicleCategory.BIKE to "Bike / Scooter",
                                VehicleCategory.CAR to "Car / SUV",
                                VehicleCategory.VAN to "Van",
                            ).forEach { (cat, label) ->
                                NavyOptionPill(
                                    label = label,
                                    selected = state.vehicleCategory == cat,
                                    onClick = {
                                        viewModel.setVehicleCategory(cat)
                                        if (cat == VehicleCategory.BIKE) {
                                            if (towType == "Flatbed tow (recommended)") towType = "Bike pickup van / carrier"
                                            if (fuelQty == "5 litres" || fuelQty == "15 litres") fuelQty = "2 litres"
                                            fuelType = "Petrol"
                                            if (breakdownIssues == setOf("Engine won’t start")) breakdownIssues = setOf("Bike won’t start")
                                        } else {
                                            if (towType == "Bike pickup van / carrier") towType = "Flatbed tow (recommended)"
                                            if (fuelQty == "1 litre" || fuelQty == "2 litres") fuelQty = "5 litres"
                                            if (breakdownIssues == setOf("Bike won’t start")) breakdownIssues = setOf("Engine won’t start")
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            PROBLEM_TYPES.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    pair.forEach { p ->
                                        val selected = activeId == p.id
                                        BentoProblemCard(
                                            icon = iconForProblem(p.id),
                                            title = p.label,
                                            subtitle = p.subtitle,
                                            eta = p.estimatedRange,
                                            selected = selected,
                                            onClick = { viewModel.selectProblem(p.id) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    2 -> {
                        Text(
                            text = "What’s the problem?",
                            color = RaahiText,
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = RaahiDisplayFont,
                        )
                        Spacer(Modifier.height(12.dp))

                        when (selectedProblemObj.id) {
                            "breakdown" -> {
                                val options = if (isBike) {
                                    listOf(
                                        "Bike won’t start",
                                        "Chain snapped or jammed",
                                        "Clutch / accelerator cable",
                                        "Overheating or warning light",
                                    )
                                } else {
                                    listOf(
                                        "Engine won’t start",
                                        "Overheating / smoke",
                                        "Warning light on dashboard",
                                        "Strange noise or vibration",
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    options.forEach { opt ->
                                        val checked = opt in breakdownIssues
                                        AssistanceCheckCard(
                                            label = opt,
                                            checked = checked,
                                            onClick = {
                                                breakdownIssues = if (checked) {
                                                    if (breakdownIssues.size > 1) breakdownIssues - opt else breakdownIssues
                                                } else {
                                                    breakdownIssues + opt
                                                }
                                            },
                                        )
                                    }
                                }
                                Spacer(Modifier.height(16.dp))
                                VehicleSummaryCard(
                                    title = state.vehicleTitle ?: "Your vehicle",
                                    subtitle = state.vehicleSubtitle ?: "Default vehicle from profile",
                                    onChange = { step = 1 },
                                )
                                Spacer(Modifier.height(18.dp))
                                Text(
                                    text = "Add a note or photo",
                                    color = RaahiText,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = RaahiDisplayFont,
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    OutlinedTextField(
                                        value = breakdownNote,
                                        onValueChange = { breakdownNote = it },
                                        placeholder = {
                                            Text(
                                                "Cranks but won’t start, check-engine light came on...",
                                                color = RaahiTextFaint,
                                                fontSize = 13.5.sp,
                                            )
                                        },
                                        minLines = 2,
                                        maxLines = 3,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = requestOutlinedColors(),
                                        modifier = Modifier.weight(1f),
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = RaahiBg2,
                                        border = BorderStroke(1.dp, RaahiBorder),
                                        modifier = Modifier.size(width = 76.dp, height = 74.dp),
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.PhotoCamera,
                                                contentDescription = "Photo",
                                                tint = RaahiNavyMedium,
                                                modifier = Modifier.size(22.dp),
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text("Photo", fontSize = 12.sp, color = RaahiTextDim)
                                        }
                                    }
                                }
                            }

                            "puncture" -> {
                                val options = if (isBike) {
                                    listOf("Tubeless puncture", "Tube puncture / burst", "Valve or air leak", "Tyre / wheel check")
                                } else {
                                    listOf("Puncture", "Flat tyre", "Tyre burst", "Wheel change only")
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    options.forEach { opt ->
                                        val checked = opt in tyreIssues
                                        AssistanceCheckCard(
                                            label = opt,
                                            checked = checked,
                                            onClick = { tyreIssues = setOf(opt) },
                                        )
                                    }
                                }
                                Spacer(Modifier.height(18.dp))
                                Text(
                                    text = if (isBike) "What type of tyre is it?" else "Do you have a usable spare?",
                                    color = RaahiText,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = RaahiDisplayFont,
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    NavyOptionPill(
                                        label = if (isBike) "Tubeless tyre" else "Yes, spare is fine",
                                        selected = hasUsableSpare,
                                        onClick = { hasUsableSpare = true },
                                        modifier = Modifier.weight(1.3f),
                                    )
                                    NavyOptionPill(
                                        label = if (isBike) "Tube tyre" else "No spare",
                                        selected = !hasUsableSpare,
                                        onClick = { hasUsableSpare = false },
                                        modifier = Modifier.weight(0.9f),
                                    )
                                }
                                Spacer(Modifier.height(18.dp))
                                Text(
                                    text = "SELECT TYRE POSITION",
                                    color = RaahiTextFaint,
                                    fontSize = 10.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                )
                                Spacer(Modifier.height(10.dp))
                                if (isBike) {
                                    InteractiveBikeTyreSelector(
                                        selectedPos = if (whichTyre.startsWith("Front", true)) "Front Tyre" else "Rear Tyre",
                                        onSelect = { whichTyre = it },
                                    )
                                } else {
                                    InteractiveTyreAxleSelector(
                                        selectedPos = whichTyre,
                                        onSelect = { whichTyre = it },
                                    )
                                }
                                Spacer(Modifier.height(16.dp))
                                VehicleSummaryCard(
                                    title = state.vehicleTitle ?: "Your vehicle",
                                    subtitle = state.vehicleSubtitle ?: "Default vehicle from profile",
                                    onChange = { step = 1 },
                                )
                            }

                            "battery" -> {
                                val options = if (isBike) {
                                    listOf("Jump-start / push-start", "Self-starter / relay issue", "Battery replacement")
                                } else {
                                    listOf("Jump-start", "Battery replacement", "Loose or corroded terminal")
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    options.forEach { opt ->
                                        val checked = opt in batteryIssues
                                        AssistanceCheckCard(
                                            label = opt,
                                            checked = checked,
                                            onClick = { batteryIssues = setOf(opt) },
                                        )
                                    }
                                }
                                Spacer(Modifier.height(16.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (RaahiIsDark) Color(0xFF14243B) else RaahiSoftBlueBg,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Bolt,
                                            contentDescription = null,
                                            tint = RaahiBlue,
                                            modifier = Modifier.padding(top = 2.dp).size(19.dp),
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = "Most jump-starts take 10–15 minutes. A replacement battery is quoted by the helper before fitting.",
                                            color = if (RaahiIsDark) Color(0xFFBFDBFE) else RaahiNavy,
                                            fontSize = 13.5.sp,
                                            lineHeight = 19.sp,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(18.dp))
                                Text(
                                    text = "Battery age",
                                    color = RaahiText,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = RaahiDisplayFont,
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    listOf("Under 2 yrs", "2–4 yrs", "4+ yrs").forEach { age ->
                                        NavyOptionPill(
                                            label = age,
                                            selected = batteryAge == age,
                                            onClick = { batteryAge = age },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(16.dp))
                                VehicleSummaryCard(
                                    title = state.vehicleTitle ?: "Your vehicle",
                                    subtitle = state.vehicleSubtitle ?: "Default vehicle from profile",
                                    onChange = { step = 1 },
                                )
                            }

                            "fuel" -> {
                                val options = if (isBike) {
                                    listOf("Petrol")
                                } else {
                                    listOf("Petrol", "Diesel", "CNG (tow to nearest station)")
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    options.forEach { opt ->
                                        AssistanceCheckCard(
                                            label = opt,
                                            checked = fuelType == opt,
                                            onClick = { fuelType = opt },
                                        )
                                    }
                                }
                                Spacer(Modifier.height(18.dp))
                                Text(
                                    text = "Quantity",
                                    color = RaahiText,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = RaahiDisplayFont,
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    val qtyList = if (isBike) listOf("1 litre", "2 litres", "5 litres") else listOf("5 litres", "10 litres", "15 litres")
                                    qtyList.forEach { qty ->
                                        NavyOptionPill(
                                            label = qty,
                                            selected = fuelQty == qty,
                                            onClick = { fuelQty = qty },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(16.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (RaahiIsDark) Color(0xFF332612) else Color(0xFFFFF8E6),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Info,
                                            contentDescription = null,
                                            tint = Color(0xFFA86A00),
                                            modifier = Modifier.padding(top = 2.dp).size(18.dp),
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = "Fuel is charged at the local pump price. Your helper shares the bill on arrival.",
                                            color = if (RaahiIsDark) Color(0xFFFDE68A) else Color(0xFF8A5700),
                                            fontSize = 13.5.sp,
                                            lineHeight = 19.sp,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(16.dp))
                                VehicleSummaryCard(
                                    title = state.vehicleTitle ?: "Your vehicle",
                                    subtitle = state.vehicleSubtitle ?: "Default vehicle from profile",
                                    onChange = { step = 1 },
                                )
                            }

                            "towing" -> {
                                val options = if (isBike) {
                                    listOf(
                                        "Bike pickup van / carrier",
                                        "Push / tow to nearest bike garage",
                                        "Accident recovery",
                                    )
                                } else {
                                    listOf(
                                        "Flatbed tow (recommended)",
                                        "Wheel-lift tow",
                                        "Car tow-cable / strap tow",
                                        "Accident recovery",
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    options.forEach { opt ->
                                        AssistanceCheckCard(
                                            label = opt,
                                            checked = towType == opt,
                                            onClick = { towType = opt },
                                        )
                                    }
                                }
                                Spacer(Modifier.height(18.dp))
                                Text(
                                    text = "Drop location",
                                    color = RaahiText,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = RaahiDisplayFont,
                                )
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = towDropLocation,
                                    onValueChange = { towDropLocation = it },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Flag,
                                            contentDescription = null,
                                            tint = RaahiTextDim,
                                        )
                                    },
                                    placeholder = {
                                        Text("Authorized service centre or garage", color = RaahiTextFaint)
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = requestOutlinedColors(),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Spacer(Modifier.height(16.dp))
                                VehicleSummaryCard(
                                    title = state.vehicleTitle ?: "Your vehicle",
                                    subtitle = state.vehicleSubtitle ?: "Default vehicle from profile",
                                    onChange = { step = 1 },
                                )
                            }

                            else -> {
                                val options = listOf("Clutch or gearbox", "Brakes", "Keys locked inside")
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    options.forEach { opt ->
                                        AssistanceCheckCard(
                                            label = opt,
                                            checked = otherIssue == opt,
                                            onClick = { otherIssue = opt },
                                        )
                                    }
                                }
                                Spacer(Modifier.height(18.dp))
                                Text(
                                    text = "Describe the problem",
                                    color = RaahiText,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = RaahiDisplayFont,
                                )
                                Spacer(Modifier.height(10.dp))
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = otherNote,
                                        onValueChange = { if (it.length <= 300) otherNote = it },
                                        placeholder = {
                                            Text(
                                                "Describe what happened (e.g. clutch pedal went soft)...",
                                                color = RaahiTextFaint,
                                            )
                                        },
                                        minLines = 3,
                                        maxLines = 4,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = requestOutlinedColors(focusedBorder = RaahiOrange),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Text(
                                        text = "${otherNote.length}/300",
                                        color = RaahiTextFaint,
                                        fontSize = 11.5.sp,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(end = 12.dp, bottom = 10.dp),
                                    )
                                }
                                Spacer(Modifier.height(16.dp))
                                VehicleSummaryCard(
                                    title = state.vehicleTitle ?: "Your vehicle",
                                    subtitle = state.vehicleSubtitle ?: "Default vehicle from profile",
                                    onChange = { step = 1 },
                                )
                            }
                        }
                    }

                    3 -> {
                        // Step 3: Boarding-Pass Dispatch Ticket
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = RaahiGlass,
                            border = BorderStroke(1.dp, if (RaahiIsDark) Color(0x444F8BFF) else RaahiBorder),
                            shadowElevation = if (RaahiIsDark) 10.dp else 2.dp,
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (RaahiIsDark) Color(0xFF141B2D) else Color(0xFF0A0D16))
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    ) {
                                        Box(Modifier.size(8.dp).clip(CircleShape).background(RaahiElectricLime))
                                        Text(
                                            text = "DISPATCH PASS // READY",
                                            color = RaahiElectricLime,
                                            fontSize = 10.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.sp,
                                        )
                                    }
                                    Text(
                                        text = selectedProblemObj.id.uppercase(),
                                        color = RaahiHudCyan,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                                ReviewRowItem(
                                    icon = iconForProblem(selectedProblemObj.id),
                                    iconTint = if (RaahiIsDark) RaahiElectricLime else RaahiLimeDark,
                                    label = "Assistance",
                                    value = buildSummaryLine(),
                                    onEdit = { step = 1 },
                                )
                                HorizontalDivider(
                                    color = RaahiBorderSoft,
                                    modifier = Modifier.padding(vertical = 12.dp),
                                )
                                ReviewRowItem(
                                    icon = Icons.Outlined.DirectionsCar,
                                    iconTint = RaahiNavyMedium,
                                    label = "Vehicle",
                                    value = state.vehicleTitle ?: "Personal vehicle",
                                )
                                HorizontalDivider(
                                    color = RaahiBorderSoft,
                                    modifier = Modifier.padding(vertical = 12.dp),
                                )
                                val locText = when (val loc = state.location) {
                                    is LocationFixState.Ready -> {
                                        val lm = landmark.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
                                        "${state.cityLabel}$lm (${"%.4f".format(loc.location.lat)}, ${"%.4f".format(loc.location.lng)})"
                                    }
                                    LocationFixState.Fetching -> "Getting GPS location..."
                                    LocationFixState.Unavailable -> "Location unavailable — tap edit to adjust pin"
                                    LocationFixState.Idle -> if (permission.isGranted) "Locating..." else "Location permission needed"
                                }
                                ReviewRowItem(
                                    icon = Icons.Outlined.LocationOn,
                                    iconTint = RaahiNavyMedium,
                                    label = "Location",
                                    value = locText,
                                    onEdit = { step = 4 },
                                )
                                HorizontalDivider(
                                    color = RaahiBorderSoft,
                                    modifier = Modifier.padding(vertical = 12.dp),
                                )
                                ReviewRowItem(
                                    icon = Icons.Outlined.ChatBubbleOutline,
                                    iconTint = RaahiHudCyan,
                                    label = "Note",
                                    value = buildCompiledNote().ifBlank { "No extra notes" },
                                )
                            }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        // Estimated charge card
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showEditPrice = !showEditPrice },
                            shape = RoundedCornerShape(18.dp),
                            color = if (RaahiIsDark) Color(0xFF132038) else Color(0xFFF1F5FA),
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Estimated charge",
                                        color = RaahiTextDim,
                                        fontSize = 13.5.sp,
                                    )
                                    Text(
                                        text = if (showEditPrice) "Done" else "Adjust offer",
                                        color = RaahiOrange,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                val displayEstimate = if (state.price.isNotBlank() && showEditPrice) {
                                    "₹${state.price}"
                                } else {
                                    selectedProblemObj.estimatedRange
                                }
                                Text(
                                    text = displayEstimate,
                                    color = RaahiText,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = RaahiDisplayFont,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Final amount is confirmed by your helper before work starts.",
                                    color = RaahiTextDim,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                )
                                if (showEditPrice) {
                                    Spacer(Modifier.height(10.dp))
                                    OutlinedTextField(
                                        value = state.price,
                                        onValueChange = viewModel::setPrice,
                                        label = { Text("Your cash offer (₹)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = requestOutlinedColors(),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = null,
                                tint = RaahiGreen,
                                modifier = Modifier.padding(top = 2.dp).size(18.dp),
                            )
                            Text(
                                text = "Every helper is ID-verified. Your number stays private.",
                                color = RaahiTextDim,
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp,
                            )
                        }

                        if (state.submit is SubmitState.Error) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = (state.submit as SubmitState.Error).message,
                                color = RaahiRed,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            // Bottom Sticky Glowing CTA
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = RaahiBg2,
                border = BorderStroke(1.dp, RaahiBorderSoft),
                shadowElevation = 8.dp,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    val isSubmitting = state.submit is SubmitState.Submitting
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .shadow(12.dp, RoundedCornerShape(16.dp), spotColor = RaahiElectricLime.copy(alpha = 0.45f))
                            .clip(RoundedCornerShape(16.dp))
                            .background(RaahiLimeGradient)
                            .clickable(enabled = !isSubmitting) {
                                when (step) {
                                    1 -> {
                                        if (state.selectedProblem == null) viewModel.selectProblem("puncture")
                                        step = 2
                                    }
                                    2 -> {
                                        viewModel.setDescription(buildCompiledNote())
                                        step = 3
                                    }
                                    3 -> {
                                        step = 4
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = RaahiLimeInk, strokeWidth = 2.5.dp)
                        } else {
                            Text(
                                text = if (step == 3) "Lock GPS & Find Helpers" else "Continue →",
                                color = RaahiLimeInk,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = RaahiDisplayFont,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Page 22: Fullscreen Map Pin Location Confirmation before dispatching helper search.
 */
@Composable
private fun ConfirmLocationMapStep(
    locationState: LocationFixState,
    cityLabel: String,
    landmark: String,
    onLandmarkChange: (String) -> Unit,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onRetryLocation: () -> Unit,
    onBack: () -> Unit,
    onConfirmLocation: (lat: Double?, lng: Double?, label: String?) -> Unit,
    isSubmitting: Boolean,
    submitError: String?,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentFix = (locationState as? LocationFixState.Ready)?.location

    var searchQuery by remember { mutableStateOf("") }
    var mapRef by remember { mutableStateOf<GoogleMap?>(null) }
    var pinnedLat by remember(currentFix) { mutableStateOf(currentFix?.lat ?: 30.7333) }
    var pinnedLng by remember(currentFix) { mutableStateOf(currentFix?.lng ?: 76.7794) }

    LaunchedEffect(hasPermission, locationState) {
        if (!hasPermission) {
            onRequestPermission()
        } else if (locationState is LocationFixState.Idle) {
            onRetryLocation()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Real Google MapView
        val mapView = remember {
            runCatching { MapsInitializer.initialize(context) }
            MapView(context).apply { onCreate(Bundle()) }
        }

        DisposableEffect(lifecycleOwner, mapView) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> mapView.onStart()
                    Lifecycle.Event.ON_RESUME -> mapView.onResume()
                    Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                    Lifecycle.Event.ON_STOP -> mapView.onStop()
                    Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                    else -> {}
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
            update = { mv ->
                mv.getMapAsync { gMap ->
                    if (mapRef == null) {
                        mapRef = gMap
                        val target = GoogleLatLng(pinnedLat, pinnedLng)
                        gMap.moveCamera(CameraUpdateFactory.newLatLngZoom(target, 15.5f))
                        gMap.setOnCameraIdleListener {
                            val center = gMap.cameraPosition.target
                            pinnedLat = center.latitude
                            pinnedLng = center.longitude
                        }
                    }
                }
            },
        )

        // Top Floating Search Bar
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = RaahiBg2,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, RaahiBorderSoft),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = RaahiText,
                    )
                }
                androidx.compose.foundation.text.BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(
                        color = RaahiText,
                        fontSize = 15.sp,
                        fontFamily = RaahiBodyFont,
                    ),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search a landmark or area",
                                color = RaahiTextDim,
                                fontSize = 15.sp,
                            )
                        }
                        inner()
                    },
                )
                IconButton(onClick = onRetryLocation) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Search",
                        tint = RaahiTextDim,
                    )
                }
            }
        }

        // Center Tooltip + Orange Pin
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 110.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = RaahiNavy,
                shadowElevation = 4.dp,
            ) {
                Text(
                    text = "Move the map to adjust the pin",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(RaahiOrange.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = "Selected pin",
                    tint = RaahiOrange,
                    modifier = Modifier.size(38.dp),
                )
            }
        }

        // Bottom Sheet + Recenter FAB
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
        ) {
            // Recenter button above sheet
            Surface(
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(end = 16.dp, bottom = 12.dp)
                    .size(48.dp)
                    .clickable {
                        onRetryLocation()
                        currentFix?.let {
                            mapRef?.animateCamera(
                                CameraUpdateFactory.newLatLngZoom(GoogleLatLng(it.lat, it.lng), 16f)
                            )
                        }
                    },
                shape = CircleShape,
                color = RaahiBg2,
                shadowElevation = 5.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.GpsFixed,
                        contentDescription = "Recenter GPS",
                        tint = RaahiText,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = RaahiBg2,
                shadowElevation = 12.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 22.dp, vertical = 14.dp),
                ) {
                    // Sheet drag handle
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(38.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(RaahiBorder)
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Confirm your location",
                        color = RaahiText,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = RaahiDisplayFont,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = RaahiOrange,
                            modifier = Modifier.padding(top = 2.dp).size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = searchQuery.ifBlank { cityLabel },
                                color = RaahiText,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${"%.5f".format(pinnedLat)}, ${"%.5f".format(pinnedLng)} · GPS locked",
                                color = RaahiTextDim,
                                fontSize = 12.5.sp,
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    OutlinedTextField(
                        value = landmark,
                        onValueChange = onLandmarkChange,
                        label = { Text("Landmark (optional)", fontSize = 13.sp) },
                        placeholder = { Text("e.g. Opposite HP petrol pump", color = RaahiTextFaint) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = requestOutlinedColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (submitError != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = submitError,
                            color = RaahiRed,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    Button(
                        onClick = {
                            onConfirmLocation(
                                pinnedLat,
                                pinnedLng,
                                searchQuery.trim().ifBlank { null },
                            )
                        },
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RaahiElectricLime,
                            contentColor = RaahiLimeInk,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = RaahiLimeInk,
                                strokeWidth = 2.5.dp,
                            )
                        } else {
                            Text(
                                text = "Dispatch Nearby Helper",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = RaahiDisplayFont,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BentoProblemCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    eta: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = RaahiIsDark
    val activeAccent = if (isDark) RaahiElectricLime else RaahiLimeDark
    val bg = when {
        selected && isDark -> Color(0xFF162544)
        selected -> Color(0xFFE8F0FE)
        else -> RaahiGlass
    }
    Surface(
        modifier = modifier
            .height(148.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = bg,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) activeAccent else RaahiBorder),
        shadowElevation = if (selected) 8.dp else 2.dp,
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
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (selected) activeAccent else RaahiHudCyan.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) RaahiLimeInk else RaahiHudCyan,
                        modifier = Modifier.size(20.dp),
                    )
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(activeAccent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = RaahiLimeInk, modifier = Modifier.size(13.dp))
                    }
                }
            }
            Column {
                Text(
                    text = eta,
                    color = if (selected) activeAccent else RaahiTextFaint,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = title,
                    color = RaahiText,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = RaahiDisplayFont,
                    maxLines = 1,
                )
                Text(
                    text = subtitle,
                    color = RaahiTextDim,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 14.sp,
                )
            }
        }
    }
}

@Composable
private fun InteractiveBikeTyreSelector(
    selectedPos: String,
    onSelect: (String) -> Unit,
) {
    val isDark = RaahiIsDark
    val activeAccent = if (isDark) RaahiElectricLime else RaahiLimeDark
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = RaahiGlass,
        border = BorderStroke(1.dp, RaahiBorder),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Box(Modifier.weight(1f).height(1.dp).background(RaahiBorder))
                Row(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(activeAccent.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Outlined.TwoWheeler, contentDescription = null, tint = activeAccent, modifier = Modifier.size(15.dp))
                    Text("2-WHEELER AXLE", color = activeAccent, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }
                Box(Modifier.weight(1f).height(1.dp).background(RaahiBorder))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NavyOptionPill("Front Tyre", selectedPos == "Front Tyre", { onSelect("Front Tyre") }, Modifier.weight(1f))
                NavyOptionPill("Rear Tyre", selectedPos == "Rear Tyre", { onSelect("Rear Tyre") }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun InteractiveTyreAxleSelector(
    selectedPos: String,
    onSelect: (String) -> Unit,
) {
    val isDark = RaahiIsDark
    val activeAccent = if (isDark) RaahiElectricLime else RaahiLimeDark
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = RaahiGlass,
        border = BorderStroke(1.dp, RaahiBorder),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NavyOptionPill("Front L", selectedPos == "Front L", { onSelect("Front L") }, Modifier.weight(1f))
                NavyOptionPill("Front R", selectedPos == "Front R", { onSelect("Front R") }, Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Box(Modifier.weight(1f).height(1.dp).background(RaahiBorder))
                Row(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(activeAccent.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Outlined.DirectionsCar, contentDescription = null, tint = activeAccent, modifier = Modifier.size(15.dp))
                    Text("CHASSIS TOP VIEW", color = activeAccent, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }
                Box(Modifier.weight(1f).height(1.dp).background(RaahiBorder))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NavyOptionPill("Rear L", selectedPos == "Rear L", { onSelect("Rear L") }, Modifier.weight(1f))
                NavyOptionPill("Rear R", selectedPos == "Rear R", { onSelect("Rear R") }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AssistanceRadioCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val isDark = RaahiIsDark
    val bg = if (selected) (if (isDark) Color(0xFF142744) else RaahiLightOrange) else RaahiGlass
    val borderBrush = if (selected) Brush.horizontalGradient(listOf(RaahiHudCyan, RaahiOrange))
    else if (isDark) RaahiGlassBorderBrush else SolidColor(RaahiBorderSoft)
    val iconBoxBg = if (selected) Color(0x2600E5FF) else (if (isDark) Color(0xFF14213D) else RaahiSoftBlueBg)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = bg,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderBrush),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBoxBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) RaahiHudCyan else RaahiTextDim,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = RaahiText,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = RaahiDisplayFont,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = RaahiTextDim,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(10.dp))
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(RaahiHudCyan),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF050811))
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, RaahiBorder, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun AssistanceCheckCard(
    label: String,
    checked: Boolean,
    onClick: () -> Unit,
) {
    val isDark = RaahiIsDark
    val lime = if (isDark) RaahiElectricLime else RaahiLimeDark
    val bg = if (checked) (if (isDark) Color(0xFF162544) else Color(0xFFE8F0FE)) else RaahiGlass
    val border = if (checked) lime else RaahiBorderSoft

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(if (checked) 1.5.dp else 1.dp, border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                color = RaahiText,
                fontSize = 15.sp,
                fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(12.dp))
            if (checked) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(lime),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = RaahiLimeInk, modifier = Modifier.size(14.dp))
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.5.dp, RaahiBorder, RoundedCornerShape(6.dp))
                )
            }
        }
    }
}

@Composable
private fun NavyOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = RaahiIsDark
    val lime = if (isDark) RaahiElectricLime else RaahiLimeDark
    Surface(
        modifier = modifier
            .height(44.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) lime.copy(alpha = 0.22f) else RaahiGlass,
        border = BorderStroke(1.dp, if (selected) lime else RaahiBorder),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
            Text(
                text = label,
                color = if (selected) lime else RaahiTextDim,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun VehicleSummaryCard(
    title: String,
    subtitle: String,
    onChange: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = RaahiBg2,
        border = BorderStroke(1.dp, RaahiBorderSoft),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.DirectionsCar,
                contentDescription = null,
                tint = RaahiNavyMedium,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = RaahiText,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = subtitle,
                    color = RaahiTextDim,
                    fontSize = 12.5.sp,
                )
            }
            Text(
                text = "Change",
                color = RaahiOrange,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onChange)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun ReviewRowItem(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    onEdit: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.padding(top = 4.dp).size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = RaahiTextDim,
                fontSize = 12.5.sp,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                color = RaahiText,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 20.sp,
            )
        }
        if (onEdit != null) {
            IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Edit $label",
                    tint = RaahiOrange,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun requestOutlinedColors(focusedBorder: Color = RaahiOrange) = OutlinedTextFieldDefaults.colors(
    focusedTextColor = RaahiText,
    unfocusedTextColor = RaahiText,
    focusedBorderColor = focusedBorder,
    unfocusedBorderColor = RaahiBorder,
    focusedLabelColor = RaahiOrange,
    unfocusedLabelColor = RaahiTextDim,
    focusedContainerColor = RaahiBg2,
    unfocusedContainerColor = RaahiBg2,
    cursorColor = RaahiOrange,
)

private fun iconForProblem(id: String): ImageVector = when (id) {
    "breakdown" -> Icons.Outlined.DirectionsCar
    "puncture" -> Icons.Outlined.DonutLarge
    "battery" -> Icons.Outlined.BatteryChargingFull
    "fuel" -> Icons.Outlined.LocalGasStation
    "towing" -> Icons.Outlined.LocalShipping
    else -> Icons.Outlined.Settings
}
