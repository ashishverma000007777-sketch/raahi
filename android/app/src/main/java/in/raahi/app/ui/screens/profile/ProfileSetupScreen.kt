package `in`.raahi.app.ui.screens.profile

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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import `in`.raahi.app.data.CityCatalogue
import `in`.raahi.app.ui.components.FuturisticHudBackdrop
import `in`.raahi.app.ui.theme.RaahiBg
import `in`.raahi.app.ui.theme.RaahiBodyFont
import `in`.raahi.app.ui.theme.RaahiBorder
import `in`.raahi.app.ui.theme.RaahiBorderSoft
import `in`.raahi.app.ui.theme.RaahiBrandGradient
import `in`.raahi.app.ui.theme.RaahiCyanGradient
import `in`.raahi.app.ui.theme.RaahiDisplayFont
import `in`.raahi.app.ui.theme.RaahiGlass
import `in`.raahi.app.ui.theme.RaahiHudCyan
import `in`.raahi.app.ui.theme.RaahiIsDark
import `in`.raahi.app.ui.theme.RaahiOrange
import `in`.raahi.app.ui.theme.RaahiRed
import `in`.raahi.app.ui.theme.RaahiText
import `in`.raahi.app.ui.theme.RaahiTextDim
import `in`.raahi.app.ui.theme.RaahiTextFaint

private data class RoleOption(
    val key: String,
    val label: String,
    val icon: ImageVector,
)

private val ROLE_OPTIONS = listOf(
    RoleOption("CUSTOMER", "Customer", Icons.Outlined.DirectionsCar),
    RoleOption("HELPER", "Helper", Icons.Outlined.Build),
    RoleOption("VEHICLE_OWNER", "Vehicle owner", Icons.Outlined.Key),
    RoleOption("DRIVER", "Driver", Icons.Outlined.RadioButtonChecked),
    RoleOption("TRAVEL_AGENT", "Travel agent", Icons.Outlined.BusinessCenter),
)

private val FUEL_PILLS = listOf("Petrol", "CNG")

/**
 * Futuristic 2-Step Profile Setup.
 */
@Composable
fun ProfileSetupScreen(
    onDone: () -> Unit,
    isEditing: Boolean = false,
    onBack: (() -> Unit)? = null,
    viewModel: ProfileSetupViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("raahi_profile_extras", Context.MODE_PRIVATE) }
    val isDark = RaahiIsDark

    val state by viewModel.state.collectAsState()
    val prefill by viewModel.prefill.collectAsState()

    var step by remember { mutableIntStateOf(1) }
    var localError by remember { mutableStateOf<String?>(null) }

    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf(prefs.getString("email", "").orEmpty()) }
    var selectedRoles by remember {
        mutableStateOf(
            prefs.getStringSet("selected_roles", setOf("CUSTOMER", "VEHICLE_OWNER"))
                ?.toSet()
                ?.ifEmpty { setOf("VEHICLE_OWNER") }
                ?: setOf("CUSTOMER", "VEHICLE_OWNER")
        )
    }
    var agencyName by remember { mutableStateOf("") }

    var city by remember { mutableStateOf(prefs.getString("city", "Mohali, Punjab").orEmpty()) }
    var showCityMenu by remember { mutableStateOf(false) }
    var emergencyName by remember { mutableStateOf(prefs.getString("emergency_name", "").orEmpty()) }
    var emergencyPhone by remember { mutableStateOf(prefs.getString("emergency_phone", "").orEmpty()) }
    var vehicleModel by remember { mutableStateOf("") }
    var vehicleYear by remember { mutableStateOf(prefs.getString("vehicle_year", "2024").orEmpty()) }
    var vehicleReg by remember { mutableStateOf("") }
    var selectedFuel by remember { mutableStateOf(prefs.getString("vehicle_fuel", "Petrol").orEmpty()) }

    LaunchedEffect(Unit) { viewModel.loadForEdit() }
    LaunchedEffect(prefill) {
        prefill?.let { user ->
            if (!user.name.isNullOrBlank()) name = user.name
            if (!user.vehicleType.isNullOrBlank()) vehicleModel = user.vehicleType
            if (!user.vehicleReg.isNullOrBlank()) vehicleReg = user.vehicleReg
            if (!user.agencyName.isNullOrBlank()) agencyName = user.agencyName
            val r = user.role.uppercase()
            val mapped = when {
                r == "TRAVEL_AGENT" -> "TRAVEL_AGENT"
                r in listOf("HELPER", "MECHANIC") -> "HELPER"
                r in listOf("VEHICLE_OWNER", "OWNER") -> "VEHICLE_OWNER"
                r == "CUSTOMER" -> "CUSTOMER"
                else -> "DRIVER"
            }
            if (mapped !in selectedRoles) selectedRoles = selectedRoles + mapped
        }
    }

    LaunchedEffect(state) {
        if (state is ProfileSetupState.Saved) {
            prefs.edit()
                .putString("email", email.trim())
                .putStringSet("selected_roles", selectedRoles)
                .putString("city", city.trim())
                .putString("emergency_name", emergencyName.trim())
                .putString("emergency_phone", emergencyPhone.trim())
                .putString("vehicle_year", vehicleYear.trim())
                .putString("vehicle_fuel", selectedFuel)
                .apply()
            onDone()
        }
    }

    fun primaryRoleFromSelection(): String = when {
        "TRAVEL_AGENT" in selectedRoles -> "TRAVEL_AGENT"
        "VEHICLE_OWNER" in selectedRoles -> "VEHICLE_OWNER"
        "HELPER" in selectedRoles -> "DRIVER"
        "DRIVER" in selectedRoles -> "DRIVER"
        else -> "VEHICLE_OWNER"
    }

    val isSaving = state is ProfileSetupState.Saving

    Box(modifier = Modifier.fillMaxSize().background(RaahiBg)) {
        FuturisticHudBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // Top bar + glowing progress bar
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                localError = null
                                if (step == 2) step = 1 else onBack?.invoke()
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = RaahiText)
                        }
                        Column {
                            Text(
                                text = if (step == 1) {
                                    if (isEditing) "Edit profile" else "Set up your profile"
                                } else {
                                    "Vehicle & emergency"
                                },
                                color = RaahiText,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = RaahiDisplayFont,
                            )
                            Text(
                                text = if (step == 1) "01 // DRIVER IDENTITY" else "02 // TELEMETRY & SOS",
                                color = RaahiHudCyan,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 0.8.sp,
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(RaahiBorderSoft)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (step == 1) 0.5f else 1f)
                            .height(3.dp)
                            .background(RaahiCyanGradient)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 20.dp),
            ) {
                if (step == 1) {
                    // Orbital Avatar Ring
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Box(modifier = Modifier.size(98.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(90.dp)
                                    .align(Alignment.Center)
                                    .clip(CircleShape)
                                    .background(if (isDark) Color(0xFF0E1A33) else Color(0xFFE7EFFA))
                                    .border(
                                        1.5.dp,
                                        Brush.linearGradient(listOf(RaahiHudCyan, RaahiOrange)),
                                        CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PersonOutline,
                                    contentDescription = null,
                                    tint = RaahiHudCyan,
                                    modifier = Modifier.size(40.dp),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .background(RaahiBrandGradient)
                                    .border(2.dp, RaahiBg, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Outlined.PhotoCamera, contentDescription = "Add photo", tint = Color.White, modifier = Modifier.size(15.dp))
                            }
                        }
                    }

                    Spacer(Modifier.height(22.dp))

                    OutlinedTextField(
                        value = name,
                        onValueChange = { localError = null; name = it },
                        label = { Text("Full name", fontSize = 13.sp) },
                        placeholder = { Text("Harpreet Singh", color = RaahiTextFaint) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        shape = RoundedCornerShape(14.dp),
                        colors = futuristicFieldColors(active = true),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(Modifier.height(14.dp))

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email (optional)", fontSize = 13.sp) },
                        placeholder = { Text("name@example.com", color = RaahiTextFaint) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(14.dp),
                        colors = futuristicFieldColors(active = false),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(Modifier.height(22.dp))

                    Text(
                        text = "How will you use Raahi?",
                        color = RaahiText,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = RaahiDisplayFont,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Pick all that apply. Roles can be adjusted anytime.",
                        color = RaahiTextDim,
                        fontSize = 13.sp,
                        fontFamily = RaahiBodyFont,
                    )

                    Spacer(Modifier.height(14.dp))

                    val rows = ROLE_OPTIONS.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                pair.forEach { option ->
                                    val selected = option.key in selectedRoles
                                    RoleChipCard(
                                        option = option,
                                        selected = selected,
                                        onClick = {
                                            selectedRoles = if (selected) {
                                                if (selectedRoles.size > 1) selectedRoles - option.key else selectedRoles
                                            } else {
                                                selectedRoles + option.key
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }

                    if ("TRAVEL_AGENT" in selectedRoles) {
                        Spacer(Modifier.height(14.dp))
                        OutlinedTextField(
                            value = agencyName,
                            onValueChange = { agencyName = it },
                            label = { Text("Agency / Fleet name", fontSize = 13.sp) },
                            placeholder = { Text("e.g. Punjab Highway Travels", color = RaahiTextFaint) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = futuristicFieldColors(active = false),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it },
                            label = { Text("Operating City", fontSize = 13.sp) },
                            trailingIcon = {
                                IconButton(onClick = { showCityMenu = true }) {
                                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Choose city", tint = RaahiHudCyan)
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = futuristicFieldColors(active = false),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        DropdownMenu(expanded = showCityMenu, onDismissRequest = { showCityMenu = false }) {
                            CityCatalogue.CITIES.take(12).forEach { c ->
                                DropdownMenuItem(
                                    text = { Text("${c.name}, ${c.state}") },
                                    onClick = {
                                        city = "${c.name}, ${c.state}"
                                        showCityMenu = false
                                    },
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(22.dp))

                    Text("Emergency SOS contact", color = RaahiText, fontSize = 16.5.sp, fontWeight = FontWeight.Bold, fontFamily = RaahiDisplayFont)
                    Spacer(Modifier.height(2.dp))
                    Text("Notified automatically when SOS beacon is triggered.", color = RaahiTextDim, fontSize = 13.sp)

                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = emergencyName,
                        onValueChange = { emergencyName = it },
                        label = { Text("Contact name", fontSize = 13.sp) },
                        placeholder = { Text("Simran Kaur", color = RaahiTextFaint) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        shape = RoundedCornerShape(14.dp),
                        colors = futuristicFieldColors(active = false),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = emergencyPhone,
                        onValueChange = { emergencyPhone = it },
                        label = { Text("Contact number", fontSize = 13.sp) },
                        placeholder = { Text("+91 98140 22671", color = RaahiTextFaint) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(14.dp),
                        colors = futuristicFieldColors(active = false),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(Modifier.height(22.dp))

                    Text("Primary vehicle", color = RaahiText, fontSize = 16.5.sp, fontWeight = FontWeight.Bold, fontFamily = RaahiDisplayFont)

                    Spacer(Modifier.height(12.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = vehicleModel,
                            onValueChange = { vehicleModel = it },
                            label = { Text("Model", fontSize = 13.sp) },
                            placeholder = { Text("Maruti Suzuki Dzire", color = RaahiTextFaint) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = futuristicFieldColors(active = false),
                            modifier = Modifier.weight(1.5f),
                        )
                        OutlinedTextField(
                            value = vehicleYear,
                            onValueChange = { vehicleYear = it.filter(Char::isDigit).take(4) },
                            label = { Text("Year", fontSize = 13.sp) },
                            placeholder = { Text("2024", color = RaahiTextFaint) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            colors = futuristicFieldColors(active = false),
                            modifier = Modifier.weight(0.9f),
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = vehicleReg,
                            onValueChange = { vehicleReg = it.uppercase() },
                            label = { Text("Registration", fontSize = 13.sp) },
                            placeholder = { Text("PB 65 AK 4821", color = RaahiTextFaint) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = futuristicFieldColors(active = false),
                            modifier = Modifier.weight(1.25f),
                        )

                        Row(
                            modifier = Modifier.weight(1f).padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FUEL_PILLS.forEach { fuel ->
                                val active = selectedFuel.equals(fuel, ignoreCase = true)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) Color(0xFF00E5FF).copy(alpha = 0.22f) else RaahiGlass,
                                    border = BorderStroke(1.dp, if (active) RaahiHudCyan else RaahiBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .clickable { selectedFuel = fuel },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = fuel,
                                            color = if (active) RaahiHudCyan else RaahiTextDim,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val err = localError ?: (state as? ProfileSetupState.Error)?.message
                if (err != null) {
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = RaahiRed.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, RaahiRed.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = err,
                            color = RaahiRed,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }

                Spacer(Modifier.height(26.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .shadow(14.dp, RoundedCornerShape(16.dp), spotColor = RaahiOrange.copy(alpha = 0.55f))
                        .clip(RoundedCornerShape(16.dp))
                        .background(RaahiBrandGradient)
                        .clickable(enabled = !isSaving) {
                            localError = null
                            if (step == 1) {
                                if (name.isBlank()) {
                                    localError = "Please enter your full name"
                                } else {
                                    step = 2
                                }
                            } else {
                                viewModel.save(
                                    name = name,
                                    vehicleType = vehicleModel,
                                    vehicleReg = vehicleReg,
                                    role = primaryRoleFromSelection(),
                                    agencyName = agencyName,
                                )
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.5.dp)
                    } else {
                        Text(
                            text = if (step == 1) "Continue" else if (isEditing) "Save Changes" else "Initialize Cockpit",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = RaahiDisplayFont,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleChipCard(
    option: RoleOption,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = RaahiIsDark
    val bg = if (selected) {
        if (isDark) Color(0xFF142744) else Color(0xFFFFEFE5)
    } else {
        RaahiGlass
    }
    val border = if (selected) RaahiHudCyan else RaahiBorder

    Surface(
        modifier = modifier
            .height(54.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, border),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = option.icon,
                contentDescription = null,
                tint = if (selected) RaahiHudCyan else RaahiTextDim,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = option.label,
                color = RaahiText,
                fontSize = 13.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(19.dp)
                        .clip(CircleShape)
                        .background(RaahiHudCyan),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = Color(0xFF050811), modifier = Modifier.size(12.dp))
                }
            }
        }
    }
}

@Composable
private fun futuristicFieldColors(active: Boolean) = OutlinedTextFieldDefaults.colors(
    focusedTextColor = RaahiText,
    unfocusedTextColor = RaahiText,
    focusedBorderColor = RaahiHudCyan,
    unfocusedBorderColor = if (active) RaahiHudCyan.copy(alpha = 0.65f) else RaahiBorder,
    focusedLabelColor = RaahiHudCyan,
    unfocusedLabelColor = if (active) RaahiHudCyan else RaahiTextDim,
    focusedContainerColor = RaahiGlass,
    unfocusedContainerColor = RaahiGlass,
    cursorColor = RaahiHudCyan,
)
