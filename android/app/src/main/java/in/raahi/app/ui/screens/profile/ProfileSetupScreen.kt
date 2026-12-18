package `in`.raahi.app.ui.screens.profile

import android.content.Context
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import `in`.raahi.app.data.CityCatalogue
import `in`.raahi.app.ui.theme.LocalRaahiColors
import `in`.raahi.app.ui.theme.RaahiBg
import `in`.raahi.app.ui.theme.RaahiBodyFont
import `in`.raahi.app.ui.theme.RaahiBorder
import `in`.raahi.app.ui.theme.RaahiBorderSoft
import `in`.raahi.app.ui.theme.RaahiDisplayFont
import `in`.raahi.app.ui.theme.RaahiGlass
import `in`.raahi.app.ui.theme.RaahiOrange
import `in`.raahi.app.ui.theme.RaahiPrimary
import `in`.raahi.app.ui.theme.RaahiRed
import `in`.raahi.app.ui.theme.RaahiText
import `in`.raahi.app.ui.theme.RaahiTextDim
import `in`.raahi.app.ui.theme.RaahiTextFaint

private data class RoleOption(
    val key: String,
    val label: String,
    val description: String,
    val icon: ImageVector,
)

private val ROLE_OPTIONS = listOf(
    RoleOption(
        key = "VEHICLE_OWNER",
        label = "Vehicle Owner",
        description = "Manage your car, track service & post highway trips",
        icon = Icons.Outlined.DirectionsCar,
    ),
    RoleOption(
        key = "DRIVER",
        label = "Driver",
        description = "Find highway trips, auto-log drives & earn on routes",
        icon = Icons.Outlined.VerifiedUser,
    ),
    RoleOption(
        key = "TRAVEL_AGENT",
        label = "Travel Agent",
        description = "Publish commercial fleet rides & assign verified drivers",
        icon = Icons.Outlined.BusinessCenter,
    ),
)

private fun normalizeRoleKey(raw: String?): String {
    return when (raw?.trim()?.uppercase()) {
        "VEHICLE_OWNER", "OWNER", "CUSTOMER" -> "VEHICLE_OWNER"
        "TRAVEL_AGENT" -> "TRAVEL_AGENT"
        "DRIVER", "HELPER", "MECHANIC" -> "DRIVER"
        else -> "VEHICLE_OWNER"
    }
}

/**
 * Clean 2-step Profile & Role Setup (3 roles: Vehicle Owner, Driver, Travel Agent).
 * Vehicle details are collected in the dedicated 7-step Vehicle Onboarding wizard right after.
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

    val state by viewModel.state.collectAsState()
    val prefill by viewModel.prefill.collectAsState()

    var step by remember { mutableIntStateOf(1) }
    var localError by remember { mutableStateOf<String?>(null) }

    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf(prefs.getString("email", "").orEmpty()) }
    var selectedRole by remember {
        mutableStateOf(
            normalizeRoleKey(prefs.getString("primary_role", "VEHICLE_OWNER"))
        )
    }
    var agencyName by remember { mutableStateOf("") }

    var city by remember { mutableStateOf(prefs.getString("city", "Mohali, Punjab").orEmpty()) }
    var showCityMenu by remember { mutableStateOf(false) }
    var emergencyName by remember { mutableStateOf(prefs.getString("emergency_name", "").orEmpty()) }
    var emergencyPhone by remember { mutableStateOf(prefs.getString("emergency_phone", "").orEmpty()) }

    LaunchedEffect(Unit) { viewModel.loadForEdit() }
    LaunchedEffect(prefill) {
        prefill?.let { user ->
            if (!user.name.isNullOrBlank()) name = user.name
            if (!user.agencyName.isNullOrBlank()) agencyName = user.agencyName
            selectedRole = normalizeRoleKey(user.role)
        }
    }

    LaunchedEffect(state) {
        if (state is ProfileSetupState.Saved) {
            prefs.edit()
                .putString("email", email.trim())
                .putString("primary_role", selectedRole)
                .putString("city", city.trim())
                .putString("emergency_name", emergencyName.trim())
                .putString("emergency_phone", emergencyPhone.trim())
                .apply()
            onDone()
        }
    }

    BackHandler(enabled = step == 2 || onBack != null) {
        localError = null
        if (step == 2) step = 1 else onBack?.invoke()
    }

    val isSaving = state is ProfileSetupState.Saving

    Surface(modifier = Modifier.fillMaxSize(), color = RaahiBg) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // Header & Step Indicator
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (step == 2 || onBack != null) {
                        IconButton(
                            onClick = {
                                localError = null
                                if (step == 2) step = 1 else onBack?.invoke()
                            },
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(RaahiGlass)
                                .border(1.dp, RaahiBorderSoft, CircleShape),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = RaahiText,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                    }
                    Column {
                        Text(
                            text = if (isEditing) "EDIT PROFILE" else "ACCOUNT SETUP",
                            color = RaahiOrange,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                        )
                        Text(
                            text = "Step $step of 2 · " + if (step == 1) "Profile & Role" else "City & Safety",
                            color = RaahiText,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = RaahiDisplayFont,
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                LinearProgressIndicator(
                    progress = { if (step == 1) 0.5f else 1f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(50)),
                    color = RaahiPrimary,
                    trackColor = RaahiBorderSoft,
                )
            }

            // Scrollable Step Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                if (step == 1) {
                    Text(
                        text = if (isEditing) "Update your details" else "Tell us about yourself",
                        color = RaahiText,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = RaahiDisplayFont,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Choose how you use Raahi so your dashboard and trips match your workflow.",
                        color = RaahiTextDim,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        fontFamily = RaahiBodyFont,
                    )

                    Spacer(Modifier.height(18.dp))

                    OutlinedTextField(
                        value = name,
                        onValueChange = { localError = null; name = it },
                        label = { Text("Full Name *") },
                        placeholder = { Text("e.g. Harpreet Singh", color = RaahiTextFaint) },
                        leadingIcon = { Icon(Icons.Outlined.PersonOutline, contentDescription = null, tint = RaahiTextDim) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        shape = RoundedCornerShape(14.dp),
                        colors = profileFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email (optional)") },
                        placeholder = { Text("name@example.com", color = RaahiTextFaint) },
                        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null, tint = RaahiTextDim) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(14.dp),
                        colors = profileFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(Modifier.height(22.dp))

                    Text(
                        text = "Select Your Role *",
                        color = RaahiText,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = RaahiDisplayFont,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Pick your primary role on Raahi.",
                        color = RaahiTextDim,
                        fontSize = 12.5.sp,
                        fontFamily = RaahiBodyFont,
                    )

                    Spacer(Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ROLE_OPTIONS.forEach { option ->
                            val selected = selectedRole == option.key
                            RoleSelectionCard(
                                option = option,
                                selected = selected,
                                onClick = {
                                    localError = null
                                    selectedRole = option.key
                                },
                            )
                        }
                    }

                    if (selectedRole == "TRAVEL_AGENT") {
                        Spacer(Modifier.height(14.dp))
                        OutlinedTextField(
                            value = agencyName,
                            onValueChange = { localError = null; agencyName = it },
                            label = { Text("Travel Agency / Fleet Name *") },
                            placeholder = { Text("e.g. Punjab Highway Travels", color = RaahiTextFaint) },
                            leadingIcon = { Icon(Icons.Outlined.BusinessCenter, contentDescription = null, tint = RaahiTextDim) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            shape = RoundedCornerShape(14.dp),
                            colors = profileFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else {
                    Text(
                        text = "Operating City & Safety",
                        color = RaahiText,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = RaahiDisplayFont,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Used for local fuel rates, highway alerts, and emergency SOS alerts.",
                        color = RaahiTextDim,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        fontFamily = RaahiBodyFont,
                    )

                    Spacer(Modifier.height(18.dp))

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = city,
                            onValueChange = { localError = null; city = it },
                            label = { Text("Operating City *") },
                            leadingIcon = { Icon(Icons.Outlined.LocationCity, contentDescription = null, tint = RaahiTextDim) },
                            trailingIcon = {
                                IconButton(onClick = { showCityMenu = true }) {
                                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Choose city", tint = RaahiTextDim)
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = profileFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        DropdownMenu(expanded = showCityMenu, onDismissRequest = { showCityMenu = false }) {
                            CityCatalogue.CITIES.take(15).forEach { c ->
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

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Shield, contentDescription = null, tint = RaahiOrange, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Emergency SOS Contact (optional)",
                            color = RaahiText,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = RaahiDisplayFont,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Automatically saved to your SOS contact list for one-tap emergency alerts.",
                        color = RaahiTextDim,
                        fontSize = 12.5.sp,
                    )

                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = emergencyName,
                        onValueChange = { emergencyName = it },
                        label = { Text("Contact Name") },
                        placeholder = { Text("e.g. Simran Kaur", color = RaahiTextFaint) },
                        leadingIcon = { Icon(Icons.Outlined.PersonOutline, contentDescription = null, tint = RaahiTextDim) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        shape = RoundedCornerShape(14.dp),
                        colors = profileFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = emergencyPhone,
                        onValueChange = { emergencyPhone = it },
                        label = { Text("Contact Phone Number") },
                        placeholder = { Text("e.g. +91 98140 22671", color = RaahiTextFaint) },
                        leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null, tint = RaahiTextDim) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(14.dp),
                        colors = profileFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (!isEditing) {
                        Spacer(Modifier.height(22.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = LocalRaahiColors.current.selectionBg,
                            border = BorderStroke(1.dp, RaahiPrimary.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DirectionsCar,
                                    contentDescription = null,
                                    tint = RaahiPrimary,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Next: 7-Step Vehicle Onboarding",
                                        color = RaahiText,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "Company, model, year, fuel type, odometer reading & last service history.",
                                        color = RaahiTextDim,
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp,
                                    )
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
            }

            // Bottom Navigation Bar (Back / Next)
            Surface(
                color = RaahiBg,
                border = BorderStroke(1.dp, RaahiBorderSoft),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (step == 2) {
                        OutlinedButton(
                            onClick = { localError = null; step = 1 },
                            enabled = !isSaving,
                            modifier = Modifier
                                .weight(0.36f)
                                .height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, RaahiBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = RaahiGlass,
                                contentColor = RaahiText,
                            ),
                        ) {
                            Text("Back", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                    }

                    Button(
                        onClick = {
                            localError = null
                            if (step == 1) {
                                when {
                                    name.isBlank() -> localError = "Please enter your full name."
                                    selectedRole == "TRAVEL_AGENT" && agencyName.isBlank() ->
                                        localError = "Please enter your travel agency or fleet name."
                                    else -> step = 2
                                }
                            } else {
                                if (city.isBlank()) {
                                    localError = "Please enter or choose your operating city."
                                } else {
                                    viewModel.save(
                                        name = name,
                                        role = selectedRole,
                                        agencyName = if (selectedRole == "TRAVEL_AGENT") agencyName else null,
                                        emergencyName = emergencyName,
                                        emergencyPhone = emergencyPhone,
                                    )
                                }
                            }
                        },
                        enabled = !isSaving,
                        modifier = Modifier
                            .weight(if (step == 2) 0.64f else 1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RaahiPrimary),
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text(
                                text = when {
                                    step == 1 -> "Next"
                                    isEditing -> "Save Changes"
                                    else -> "Continue to Vehicle Setup"
                                },
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                            )
                            if (step == 1 || !isEditing) {
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp),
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
private fun RoleSelectionCard(
    option: RoleOption,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalRaahiColors.current
    val bg = if (selected) palette.selectionBg else RaahiGlass
    val border = if (selected) RaahiPrimary else RaahiBorderSoft

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, border),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (selected) RaahiPrimary.copy(alpha = 0.14f) else RaahiBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = option.icon,
                    contentDescription = null,
                    tint = if (selected) RaahiPrimary else RaahiTextDim,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = option.label,
                    color = RaahiText,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = option.description,
                    color = RaahiTextDim,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                )
            }
            Spacer(Modifier.width(8.dp))
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(RaahiPrimary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                }
            }
        }
    }
}

@Composable
private fun profileFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = RaahiText,
    unfocusedTextColor = RaahiText,
    focusedBorderColor = RaahiPrimary,
    unfocusedBorderColor = RaahiBorder,
    focusedLabelColor = RaahiPrimary,
    unfocusedLabelColor = RaahiTextDim,
    focusedContainerColor = RaahiGlass,
    unfocusedContainerColor = RaahiGlass,
    cursorColor = RaahiPrimary,
)
