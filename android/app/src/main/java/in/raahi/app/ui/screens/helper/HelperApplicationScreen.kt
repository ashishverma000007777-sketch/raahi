package `in`.raahi.app.ui.screens.helper

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.compose.ui.platform.LocalContext
import java.io.File
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import `in`.raahi.app.data.HelperApplicationForm
import `in`.raahi.app.data.VehicleCatalogue
import `in`.raahi.app.data.VehicleCategory
import `in`.raahi.app.ui.components.GlassCard
import `in`.raahi.app.ui.components.RaahiChip
import `in`.raahi.app.ui.components.RaahiOutlineButton
import `in`.raahi.app.ui.components.RaahiPrimaryButton
import `in`.raahi.app.ui.components.RaahiScreenHeader
import `in`.raahi.app.ui.components.RaahiStatusPill
import `in`.raahi.app.ui.components.RaahiTextField
import `in`.raahi.app.ui.screens.jobs.PROBLEM_TYPES
import `in`.raahi.app.ui.screens.vehicle.VehiclePickerDialog
import `in`.raahi.app.ui.theme.LocalRaahiColors
import `in`.raahi.app.ui.theme.RaahiAmber
import `in`.raahi.app.ui.theme.RaahiBg
import `in`.raahi.app.ui.theme.RaahiBg2
import `in`.raahi.app.ui.theme.RaahiBorder
import `in`.raahi.app.ui.theme.RaahiBorderSoft
import `in`.raahi.app.ui.theme.RaahiDisplayFont
import `in`.raahi.app.ui.theme.RaahiGlass
import `in`.raahi.app.ui.theme.RaahiGreen
import `in`.raahi.app.ui.theme.RaahiOrange
import `in`.raahi.app.ui.theme.RaahiPrimary
import `in`.raahi.app.ui.theme.RaahiRed
import `in`.raahi.app.ui.theme.RaahiText
import `in`.raahi.app.ui.theme.RaahiTextDim
import `in`.raahi.app.ui.theme.RaahiTextFaint

private val VEHICLE_TYPES = listOf(
    "Bike" to "BIKE",
    "Car" to "CAR",
    "Van" to "VAN",
    "Tow truck" to "TOW_TRUCK",
)

private val EXPERIENCE_OPTIONS = listOf(
    "Under 1 yr" to "0",
    "1–2 years" to "2",
    "3–5 years" to "4",
    "5–10 years" to "7",
    "10+ years" to "10",
)

private val RADIUS_OPTIONS = listOf("5", "10", "15", "25", "50")

private val UPI_SUFFIXES = listOf("@okicici", "@okaxis", "@ybl", "@paytm", "@oksbi")

/** Earn with Raahi: shows application status, or the professional option-driven onboarding wizard. */
@Composable
fun HelperApplicationScreen(
    onBack: () -> Unit,
    onOpenDashboard: () -> Unit,
    viewModel: HelperApplicationViewModel = hiltViewModel(),
) {
    val s by viewModel.state.collectAsState()
    BackHandler(enabled = true) {
        if (!viewModel.back()) onBack()
    }

    Surface(Modifier.fillMaxSize(), color = RaahiBg) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            RaahiScreenHeader(
                title = if (s.applying) "Earn with Raahi" else "Partner Status",
                subtitle = if (s.applying) {
                    "Step ${s.step.ordinal + 1} of ${WizardStep.entries.size} · ${s.step.title}"
                } else {
                    "Roadside Helper Onboarding"
                },
                onBack = { if (!viewModel.back()) onBack() },
            )
            when {
                s.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = RaahiPrimary)
                }
                s.applying -> Wizard(s, viewModel)
                s.status != null -> StatusView(s, viewModel, onOpenDashboard)
                else -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(s.error ?: "Something went wrong", color = RaahiTextDim, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(14.dp))
                        RaahiOutlineButton("Try again", onClick = viewModel::refresh)
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ status states

@Composable
private fun StatusView(s: HelperApplicationUiState, vm: HelperApplicationViewModel, onOpenDashboard: () -> Unit) {
    val st = s.status!!
    val (tint, title, body) = when (st.applicationStatus) {
        "PENDING" -> Triple(RaahiAmber, "Application under review", "We are verifying your documents and tool checklist. We'll notify you right away once approved.")
        "APPROVED" -> Triple(RaahiGreen, "You're an approved Raahi Helper", "Go online from your Helper Dashboard to start receiving nearby bike & car requests.")
        "REJECTED" -> Triple(RaahiRed, "Application needs updates", st.rejectionReason?.let { "Reason: $it" } ?: "Please review your details and submit again.")
        "SUSPENDED" -> Triple(RaahiRed, "Helper account suspended", st.suspensionReason?.let { "Reason: $it. Contact Raahi support to review your account." } ?: "Contact Raahi support to review your account.")
        else -> Triple(RaahiTextDim, "No application yet", "")
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 18.dp)) {
        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                HelperStatusIllustration(st.applicationStatus)
                Spacer(Modifier.height(14.dp))
                RaahiStatusPill(st.applicationStatus, tint)
                Spacer(Modifier.height(12.dp))
                Text(title, color = RaahiText, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = RaahiDisplayFont, textAlign = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                Text(body, color = RaahiTextDim, fontSize = 13.5.sp, textAlign = TextAlign.Center, lineHeight = 19.sp)
            }
        }
        if (st.applicationStatus == "APPROVED" && st.commissionDue) {
            Spacer(Modifier.height(12.dp))
            Text("Commission due: ₹${"%.2f".format(-st.commissionBalance)}. Settle it to accept new jobs.", color = RaahiRed, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
        }
        Spacer(Modifier.height(20.dp))
        when (st.applicationStatus) {
            "APPROVED" -> RaahiPrimaryButton("Open Helper Dashboard", onClick = onOpenDashboard)
            "REJECTED" -> RaahiPrimaryButton("Update & Re-apply", onClick = vm::startApplication)
            "PENDING" -> RaahiOutlineButton("Refresh status", onClick = vm::refresh)
            else -> {}
        }
        s.error?.let { Spacer(Modifier.height(10.dp)); Text(it, color = RaahiRed, fontSize = 13.sp) }
    }
}

// ------------------------------------------------------------------ wizard shell

@Composable
private fun Wizard(s: HelperApplicationUiState, vm: HelperApplicationViewModel) {
    val steps = WizardStep.entries
    val progress = (s.step.ordinal + 1).toFloat() / steps.size.toFloat()

    Column(Modifier.fillMaxSize()) {
        // Segmented Progress + Step Pills
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                steps.forEach { step ->
                    val reached = step.ordinal <= s.step.ordinal
                    val active = step == s.step
                    Box(
                        Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    active -> RaahiPrimary
                                    reached -> RaahiOrange
                                    else -> RaahiBorderSoft
                                }
                            )
                            .clickable(enabled = step.ordinal < s.step.ordinal) { vm.jumpToStep(step) }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(2.dp).clip(CircleShape),
                color = RaahiPrimary,
                trackColor = Color.Transparent,
            )
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            when (s.step) {
                WizardStep.BASICS -> BasicsStep(s, vm)
                WizardStep.SERVICES -> ServicesStep(s.form, vm)
                WizardStep.EQUIPMENT -> EquipmentConfirmationStep(s.form, vm)
                WizardStep.VEHICLE -> VehicleStep(s, vm)
                WizardStep.KYC -> KycStep(s, vm)
                WizardStep.PAYOUT -> PayoutStep(s.form, vm)
                WizardStep.REVIEW -> ReviewStep(s, vm)
            }
            s.error?.let { err ->
                Spacer(Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RaahiRed.copy(alpha = 0.13f),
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
            Spacer(Modifier.height(12.dp))
        }

        Surface(
            color = RaahiBg,
            border = BorderStroke(1.dp, RaahiBorderSoft),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                if (s.step == WizardStep.REVIEW) {
                    RaahiPrimaryButton("Submit Partner Application", onClick = vm::submit, loading = s.submitting)
                } else {
                    RaahiPrimaryButton(
                        text = if (s.isAnyDocumentVerifying) "Verifying photo with AI..." else "Continue",
                        onClick = vm::next,
                        enabled = !s.isAnyDocumentVerifying,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String? = null) {
    Text(title, color = RaahiText, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, fontFamily = RaahiDisplayFont)
    if (subtitle != null) {
        Spacer(Modifier.height(3.dp))
        Text(subtitle, color = RaahiTextDim, fontSize = 12.5.sp, lineHeight = 17.sp)
    }
    Spacer(Modifier.height(10.dp))
}

// ------------------------------------------------------------------ Step 1: Basics (Locked Profile + Tap Experience & Coverage)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BasicsStep(s: HelperApplicationUiState, vm: HelperApplicationViewModel) {
    val f = s.form
    HelperStepIllustrationBanner(
        step = WizardStep.BASICS,
        badge = "Step 1 · Partner Profile",
        title = "Earn on Every Highway Rescue",
        subtitle = "Your profile details are already synced & locked. Just pick your experience and coverage zone.",
    )

    Spacer(Modifier.height(16.dp))

    // Locked Details Card (never re-asked)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = RaahiGreen.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, RaahiGreen.copy(alpha = 0.30f)),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = RaahiGreen, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Profile Details Locked", color = RaahiGreen, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
                RaahiStatusPill("SYNCED", RaahiGreen)
            }
            HorizontalDivider(color = RaahiGreen.copy(alpha = 0.18f))
            s.lockedName?.let {
                LockedDetailRow(Icons.Outlined.PersonOutline, "Name", it)
            }
            s.lockedPhone?.let {
                LockedDetailRow(Icons.Outlined.Phone, "Verified Phone", it)
            }
            s.lockedCity?.let {
                LockedDetailRow(Icons.Outlined.LocationOn, "Operating City", it)
            }
            s.lockedEmail?.let {
                LockedDetailRow(Icons.Outlined.Badge, "Email", it)
            }
        }
    }

    Spacer(Modifier.height(18.dp))

    SectionHeader(
        title = "Roadside Experience",
        subtitle = "Tap your experience level — no typing needed.",
    )

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        EXPERIENCE_OPTIONS.forEach { (label, yearsVal) ->
            RaahiChip(label = label, active = f.experienceYears == yearsVal) {
                vm.update { it.copy(experienceYears = yearsVal) }
            }
        }
    }

    Spacer(Modifier.height(20.dp))

    SectionHeader(
        title = "Active Coverage Zones",
        subtitle = "Select all zones where you can respond to bike & car breakdown requests.",
    )

    val currentAreas = remember(f.serviceArea) {
        f.serviceArea.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    }

    val suggestedAreas = remember(s.lockedCity) {
        buildList<String> {
            s.lockedCity?.let { city ->
                val clean = city.substringBefore(",").trim()
                if (clean.isNotBlank()) add(clean)
            }
            listOf("Chandigarh", "Mohali", "Panchkula", "Zirakpur", "Kharar", "Dera Bassi", "NH Highway Corridor").forEach {
                if (none { existing -> existing.equals(it, ignoreCase = true) }) add(it)
            }
        }
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        suggestedAreas.forEach { area ->
            val selected = currentAreas.any { it.equals(area, ignoreCase = true) }
            RaahiChip(label = area, active = selected) {
                val updated = if (selected) {
                    currentAreas.filterNot { it.equals(area, ignoreCase = true) }
                } else {
                    currentAreas + area
                }
                val joined = updated.joinToString(", ").take(120)
                vm.update { it.copy(serviceArea = joined) }
            }
        }
    }

    if (currentAreas.isNotEmpty()) {
        Spacer(Modifier.height(10.dp))
        Text(
            text = "✓ Active zones: ${currentAreas.joinToString(", ")}",
            color = RaahiGreen,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun LockedDetailRow(icon: ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Icon(icon, contentDescription = null, tint = RaahiTextDim, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, color = RaahiTextDim, fontSize = 12.sp, modifier = Modifier.width(96.dp))
        Text(value, color = RaahiText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ------------------------------------------------------------------ Step 2: Vehicle Classes & Services

@Composable
private fun ServicesStep(f: HelperApplicationForm, vm: HelperApplicationViewModel) {
    HelperStepIllustrationBanner(
        step = WizardStep.SERVICES,
        badge = "Step 2 · Capabilities",
        title = "What Help Can You Provide?",
        subtitle = "Tap all vehicle types and roadside services you handle. No typing required.",
    )

    Spacer(Modifier.height(16.dp))

    SectionHeader(
        title = "Vehicles You Can Assist",
        subtitle = "Choose one or multiple — bike riders & car owners match with you accordingly.",
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HelperOnboardingCatalog.VEHICLE_CLASSES.forEach { (id, label, desc) ->
            val selected = id in f.supportedVehicleClasses
            val icon = when (id) {
                "BIKE" -> Icons.Outlined.TwoWheeler
                "VAN" -> Icons.Outlined.LocalShipping
                else -> Icons.Outlined.DirectionsCar
            }
            SelectableFeatureCard(
                icon = icon,
                title = label,
                subtitle = desc,
                trailingBadge = if (selected) "Selected" else null,
                selected = selected,
                onClick = {
                    val next = if (selected) f.supportedVehicleClasses - id else f.supportedVehicleClasses + id
                    vm.update { it.copy(supportedVehicleClasses = next) }
                },
            )
        }
    }

    Spacer(Modifier.height(20.dp))

    SectionHeader(
        title = "Roadside Services You Offer",
        subtitle = "Select multiple services. Next step confirms your matching tools & cables.",
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PROBLEM_TYPES.forEach { p ->
            val id = p.id.uppercase()
            val selected = id in f.services
            SelectableFeatureCard(
                icon = iconForService(p.id),
                title = p.label,
                subtitle = p.subtitle,
                trailingBadge = p.estimatedRange,
                selected = selected,
                onClick = {
                    val next = if (selected) f.services - id else f.services + id
                    vm.update { it.copy(services = next) }
                },
            )
        }
    }
}

// ------------------------------------------------------------------ Step 3: Contextual Equipment Confirmation

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EquipmentConfirmationStep(f: HelperApplicationForm, vm: HelperApplicationViewModel) {
    HelperStepIllustrationBanner(
        step = WizardStep.EQUIPMENT,
        badge = "Step 3 · Equipment Check",
        title = "Confirm Your Tools & Gear",
        subtitle = "Based on your selected services, confirm the exact tools, cables or kits you carry.",
    )

    Spacer(Modifier.height(16.dp))

    val groups = remember(f.services) { HelperOnboardingCatalog.gearGroupsFor(f.services) }
    val palette = LocalRaahiColors.current

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        groups.forEach { group ->
            val confirmedTools = group.options.filter { it in f.equipment }
            val isConfirmed = confirmedTools.isNotEmpty()

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = if (isConfirmed) palette.selectionBg else RaahiGlass,
                border = BorderStroke(1.dp, if (isConfirmed) RaahiPrimary.copy(alpha = 0.55f) else RaahiBorder),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = iconForService(group.serviceId.lowercase()),
                                contentDescription = null,
                                tint = if (isConfirmed) RaahiPrimary else RaahiOrange,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = group.title,
                                color = RaahiText,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = RaahiDisplayFont,
                            )
                        }
                        RaahiStatusPill(
                            label = if (isConfirmed) "${confirmedTools.size} CONFIRMED" else "SELECT GEAR",
                            tint = if (isConfirmed) RaahiGreen else RaahiAmber,
                        )
                    }

                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = group.question,
                        color = RaahiTextDim,
                        fontSize = 12.5.sp,
                    )
                    Spacer(Modifier.height(10.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        group.options.forEach { tool ->
                            val selected = tool in f.equipment
                            RaahiChip(label = tool, active = selected) {
                                val updated = if (selected) f.equipment - tool else f.equipment + tool
                                vm.update { it.copy(equipment = updated) }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ Step 4: Vehicle (Locked from Garage if Saved) + Radius

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VehicleStep(s: HelperApplicationUiState, vm: HelperApplicationViewModel) {
    val f = s.form
    var picker by remember { mutableStateOf<String?>(null) }
    val currentCategory = VehicleCategory.fromId(f.vehicleType)
    val palette = LocalRaahiColors.current

    HelperStepIllustrationBanner(
        step = WizardStep.VEHICLE,
        badge = "Step 4 · Dispatch Vehicle",
        title = "Service Vehicle & Range",
        subtitle = if (s.savedVehicles.isNotEmpty() && !s.usingCustomVehicle) {
            "Your saved Garage vehicle is locked in automatically. Just confirm your working radius."
        } else {
            "Pick the bike, car, van or tow truck you'll use to reach stranded riders."
        },
    )

    Spacer(Modifier.height(16.dp))

    if (s.savedVehicles.isNotEmpty() && !s.usingCustomVehicle) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = RaahiGreen.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, RaahiGreen.copy(alpha = 0.35f)),
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = RaahiGreen, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Linked From My Garage", color = RaahiGreen, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                    RaahiStatusPill("LOCKED", RaahiGreen)
                }

                if (s.savedVehicles.size > 1) {
                    Text("Select one of your saved vehicles:", color = RaahiTextDim, fontSize = 12.sp)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        s.savedVehicles.forEach { v ->
                            val isSelected = v.id == s.selectedSavedVehicleId
                            RaahiChip(label = "${v.brand} ${v.model}", active = isSelected) {
                                vm.selectSavedVehicle(v)
                            }
                        }
                    }
                }

                val vehicleLine = listOf(f.vehicleBrand, f.vehicleModel, f.vehicleVariant)
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                LockedDetailRow(
                    icon = if (f.vehicleType == "BIKE") Icons.Outlined.TwoWheeler else Icons.Outlined.DirectionsCar,
                    label = "Vehicle",
                    value = vehicleLine.ifBlank { "Saved Vehicle" },
                )
                LockedDetailRow(Icons.Outlined.Badge, "Category", VehicleCategory.fromId(f.vehicleType).label)
                LockedDetailRow(Icons.Outlined.DirectionsCar, "Reg. No", f.vehicleReg.ifBlank { "—" })
            }
        }

        Spacer(Modifier.height(6.dp))
        TextButton(onClick = vm::switchToCustomVehicle) {
            Text(
                "Need to use a different recovery vehicle / tow truck?",
                color = RaahiOrange,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    } else {
        if (s.savedVehicles.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = vm::restoreSavedVehicle) {
                    Text("Use my saved Garage vehicle instead", color = RaahiGreen, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        SectionHeader("Vehicle Type", "Choose what you drive to assist customers.")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            VEHICLE_TYPES.forEach { (label, id) ->
                RaahiChip(label = label, active = f.vehicleType == id) {
                    if (f.vehicleType != id) {
                        vm.update {
                            it.copy(
                                vehicleType = id,
                                vehicleBrand = "",
                                vehicleModel = "",
                                vehicleVariant = "",
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Text("Brand", color = RaahiTextDim, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        PickerField(f.vehicleBrand, "Select brand") { picker = "brand" }

        Spacer(Modifier.height(10.dp))
        Text("Model", color = RaahiTextDim, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        PickerField(f.vehicleModel, "Select model", enabled = f.vehicleBrand.isNotBlank()) { picker = "model" }

        Spacer(Modifier.height(10.dp))
        Text("Variant (optional)", color = RaahiTextDim, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        PickerField(f.vehicleVariant, "Select variant", enabled = f.vehicleModel.isNotBlank()) { picker = "variant" }

        Spacer(Modifier.height(10.dp))
        Text("Registration Number", color = RaahiTextDim, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        RaahiTextField(
            value = f.vehicleReg,
            onValueChange = { v -> vm.update { it.copy(vehicleReg = v.uppercase().filter { c -> c.isLetterOrDigit() }.take(12)) } },
            placeholder = "e.g. PB65AB1234",
        )
    }

    Spacer(Modifier.height(16.dp))

    SectionHeader(
        title = "Service Radius",
        subtitle = "Maximum distance you're willing to travel for a job.",
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RADIUS_OPTIONS.forEach { km ->
            val selected = f.radiusKm == km
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clickable { vm.update { it.copy(radiusKm = km) } },
                shape = RoundedCornerShape(12.dp),
                color = if (selected) palette.selectionBg else RaahiGlass,
                border = BorderStroke(1.dp, if (selected) RaahiPrimary else RaahiBorder),
            ) {
                Text(
                    text = "$km km",
                    color = if (selected) RaahiPrimary else RaahiText,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 11.dp),
                )
            }
        }
    }

    when (picker) {
        "brand" -> VehiclePickerDialog(
            title = "Select ${currentCategory.label} Brand",
            items = VehicleCatalogue.brandsFor(currentCategory).map { it.name },
            selectedItem = f.vehicleBrand,
            onSelect = { b -> vm.update { it.copy(vehicleBrand = b, vehicleModel = "", vehicleVariant = "") }; picker = "model" },
            onDismiss = { picker = null },
        )
        "model" -> VehiclePickerDialog(
            title = "Select ${f.vehicleBrand} Model",
            items = VehicleCatalogue.modelsFor(currentCategory, f.vehicleBrand).map { it.name },
            selectedItem = f.vehicleModel,
            onSelect = { m -> vm.update { it.copy(vehicleModel = m, vehicleVariant = "") }; picker = null },
            onDismiss = { picker = null },
        )
        "variant" -> VehiclePickerDialog(
            title = "Select ${f.vehicleModel} Variant",
            items = VehicleCatalogue.variantsFor(currentCategory, f.vehicleBrand, f.vehicleModel),
            selectedItem = f.vehicleVariant,
            onSelect = { v -> vm.update { it.copy(vehicleVariant = v) }; picker = null },
            onDismiss = { picker = null },
        )
    }
}

@Composable
private fun PickerField(value: String, placeholder: String, enabled: Boolean = true, onClick: () -> Unit) {
    GlassCard(Modifier.fillMaxWidth().clickable(enabled = enabled) { onClick() }) {
        Text(
            text = value.ifBlank { placeholder },
            color = if (value.isBlank()) RaahiTextFaint else RaahiText,
            fontSize = 14.sp,
            modifier = Modifier.padding(16.dp),
        )
    }
}

// ------------------------------------------------------------------ Step 5: KYC Verification

@Composable
private fun KycStep(s: HelperApplicationUiState, vm: HelperApplicationViewModel) {
    HelperStepIllustrationBanner(
        step = WizardStep.KYC,
        badge = "Step 5 · AI KYC Verification",
        title = "Verify Your Aadhaar & Selfie",
        subtitle = "AI checks that your upload is a real Aadhaar card matching your Raahi profile name (${s.lockedName ?: "profile"}).",
    )

    if (s.isAnyDocumentVerifying) {
        Spacer(Modifier.height(12.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = RaahiAmber.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, RaahiAmber.copy(alpha = 0.38f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = RaahiAmber, strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "AI check in progress — other uploads are locked until this finishes.",
                    color = RaahiAmber,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }

    Spacer(Modifier.height(16.dp))

    UploadCard(
        icon = Icons.Outlined.Badge,
        title = "Aadhaar Card — Front Side",
        subtitle = "Clear photo showing name, photo & 12-digit number",
        uri = s.form.aadhaarFront,
        checkStatus = s.aadhaarFrontStatus,
        allLocked = s.isAnyDocumentVerifying,
        onPicked = { uri -> vm.verifyAndAttachDocument("AADHAAR_FRONT", uri) },
    )
    Spacer(Modifier.height(10.dp))
    UploadCard(
        icon = Icons.Outlined.Badge,
        title = "Aadhaar Card — Back Side",
        subtitle = "Clear photo showing address & QR code",
        uri = s.form.aadhaarBack,
        checkStatus = s.aadhaarBackStatus,
        allLocked = s.isAnyDocumentVerifying,
        onPicked = { uri -> vm.verifyAndAttachDocument("AADHAAR_BACK", uri) },
    )
    Spacer(Modifier.height(10.dp))
    UploadCard(
        icon = Icons.Outlined.Face,
        title = "Live Selfie",
        subtitle = "Opens camera directly — capture a live selfie",
        uri = s.form.selfie,
        checkStatus = s.selfieStatus,
        allLocked = s.isAnyDocumentVerifying,
        cameraOnly = true,
        onPicked = { uri -> vm.attachSelfieDirectly(uri) },
    )
}

@Composable
private fun UploadCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    uri: Uri?,
    checkStatus: DocCheckStatus,
    allLocked: Boolean,
    cameraOnly: Boolean = false,
    onPicked: (Uri) -> Unit,
) {
    val context = LocalContext.current
    var showSourceDialog by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { picked ->
        if (picked != null) onPicked(picked)
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { captured ->
        val target = pendingCameraUri
        pendingCameraUri = null
        if (captured && target != null) {
            onPicked(target)
        }
    }

    fun launchCamera() {
        runCatching {
            val dir = File(context.cacheDir, "kyc_camera").apply { mkdirs() }
            val photoFile = File.createTempFile("kyc_${System.currentTimeMillis()}_", ".jpg", dir)
            val fileUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photoFile)
            pendingCameraUri = fileUri
            cameraLauncher.launch(fileUri)
        }
    }

    if (showSourceDialog) {
        AlertDialog(
            onDismissRequest = { showSourceDialog = false },
            containerColor = RaahiBg2,
            title = {
                Text(
                    text = title,
                    color = RaahiText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = RaahiDisplayFont,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Choose how you want to upload this photo:",
                        color = RaahiTextDim,
                        fontSize = 13.sp,
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showSourceDialog = false
                                launchCamera()
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = LocalRaahiColors.current.selectionBg,
                        border = BorderStroke(1.dp, RaahiPrimary.copy(alpha = 0.45f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.PhotoCamera, contentDescription = null, tint = RaahiPrimary, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Take Photo with Camera", color = RaahiText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Recommended for clear Aadhaar & live selfie", color = RaahiTextDim, fontSize = 11.5.sp)
                            }
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showSourceDialog = false
                                galleryLauncher.launch("image/*")
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = RaahiGlass,
                        border = BorderStroke(1.dp, RaahiBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, tint = RaahiOrange, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Choose from Gallery", color = RaahiText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Pick an existing image from your device", color = RaahiTextDim, fontSize = 11.5.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showSourceDialog = false }) {
                    Text("Cancel", color = RaahiTextDim)
                }
            },
        )
    }

    val verifying = checkStatus is DocCheckStatus.Verifying
    val lockedByOther = allLocked && !verifying
    val verified = checkStatus is DocCheckStatus.Verified && uri != null
    val rejected = checkStatus is DocCheckStatus.Rejected
    val borderColor = when {
        verified -> RaahiGreen.copy(alpha = 0.55f)
        rejected -> RaahiRed.copy(alpha = 0.55f)
        verifying -> RaahiAmber.copy(alpha = 0.55f)
        lockedByOther -> RaahiBorderSoft
        else -> RaahiBorder
    }
    val bgColor = when {
        verified -> RaahiGreen.copy(alpha = 0.08f)
        rejected -> RaahiRed.copy(alpha = 0.08f)
        else -> RaahiGlass
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !allLocked) {
                if (cameraOnly) launchCamera() else showSourceDialog = true
            },
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (verified) RaahiGreen.copy(alpha = 0.16f) else RaahiBg2),
                contentAlignment = Alignment.Center,
            ) {
                if (verifying) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = RaahiAmber, strokeWidth = 2.dp)
                } else {
                    Icon(
                        imageVector = if (verified) Icons.Outlined.CheckCircle else icon,
                        contentDescription = null,
                        tint = when {
                            verified -> RaahiGreen
                            rejected -> RaahiRed
                            else -> RaahiPrimary
                        },
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = RaahiText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(2.dp))
                val subText = when {
                    verifying -> "AI is verifying document & name..."
                    lockedByOther -> "Locked while another photo is verifying..."
                    checkStatus is DocCheckStatus.Verified -> checkStatus.note
                    checkStatus is DocCheckStatus.Rejected -> checkStatus.reason
                    else -> subtitle
                }
                val subColor = when {
                    verifying -> RaahiAmber
                    lockedByOther -> RaahiTextFaint
                    checkStatus is DocCheckStatus.Verified -> RaahiGreen
                    checkStatus is DocCheckStatus.Rejected -> RaahiRed
                    else -> RaahiTextDim
                }
                Text(
                    text = subText,
                    color = subColor,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                )
            }
            Spacer(Modifier.width(8.dp))
            RaahiStatusPill(
                label = when {
                    verifying -> "AI CHECK"
                    lockedByOther -> "LOCKED"
                    verified -> if (cameraOnly) "CAPTURED" else "AI VERIFIED"
                    rejected -> "RETRY"
                    else -> if (cameraOnly) "CAMERA" else "UPLOAD"
                },
                tint = when {
                    verifying -> RaahiAmber
                    lockedByOther -> RaahiTextFaint
                    verified -> RaahiGreen
                    rejected -> RaahiRed
                    else -> RaahiOrange
                },
            )
        }
    }
}

// ------------------------------------------------------------------ Step 6: Payout Setup

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PayoutStep(f: HelperApplicationForm, vm: HelperApplicationViewModel) {
    var showBankFields by remember { mutableStateOf(f.payoutBankAcct.isNotBlank()) }

    HelperStepIllustrationBanner(
        step = WizardStep.PAYOUT,
        badge = "Step 6 · Settlements",
        title = "Instant Payout Details",
        subtitle = "Customers pay you directly. Add your UPI ID (recommended) or bank account for settlements.",
    )

    Spacer(Modifier.height(16.dp))

    SectionHeader("UPI ID (Fastest)", "Enter your handle prefix and tap a bank suffix below.")
    RaahiTextField(
        value = f.payoutUpi,
        onValueChange = { v -> vm.update { it.copy(payoutUpi = v.trim().take(80)) } },
        placeholder = "e.g. harpreet@okicici",
    )

    Spacer(Modifier.height(10.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        UPI_SUFFIXES.forEach { suffix ->
            val prefix = f.payoutUpi.substringBefore("@").trim()
            val active = f.payoutUpi.endsWith(suffix, ignoreCase = true)
            RaahiChip(label = suffix, active = active) {
                if (prefix.isNotBlank()) {
                    vm.update { it.copy(payoutUpi = "$prefix$suffix".take(80)) }
                }
            }
        }
    }

    Spacer(Modifier.height(18.dp))

    Surface(
        modifier = Modifier.fillMaxWidth().clickable { showBankFields = !showBankFields },
        shape = RoundedCornerShape(14.dp),
        color = RaahiGlass,
        border = BorderStroke(1.dp, RaahiBorderSoft),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.AccountBalance, contentDescription = null, tint = RaahiTextDim, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                text = if (showBankFields) "Hide Bank Account Details" else "Or Add Bank Account Instead (Optional)",
                color = RaahiText,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
        }
    }

    if (showBankFields) {
        Spacer(Modifier.height(12.dp))
        RaahiTextField(f.payoutHolder, { v -> vm.update { it.copy(payoutHolder = v.take(100)) } }, "Account holder name")
        Spacer(Modifier.height(8.dp))
        RaahiTextField(f.payoutBankAcct, { v -> vm.update { it.copy(payoutBankAcct = v.filter(Char::isDigit).take(18)) } }, "Account number", keyboardType = KeyboardType.Number)
        Spacer(Modifier.height(8.dp))
        RaahiTextField(f.payoutIfsc, { v -> vm.update { it.copy(payoutIfsc = v.uppercase().filter { c -> c.isLetterOrDigit() }.take(11)) } }, "IFSC code (e.g. SBIN0001234)")
    }
}

// ------------------------------------------------------------------ Step 7: Review & Submit

@Composable
private fun ReviewStep(s: HelperApplicationUiState, vm: HelperApplicationViewModel) {
    val f = s.form
    HelperStepIllustrationBanner(
        step = WizardStep.REVIEW,
        badge = "Step 7 · Final Review",
        title = "Ready to Join Raahi Partners",
        subtitle = "Verify everything looks right. Tap any step bar above to edit before submitting.",
    )

    Spacer(Modifier.height(16.dp))

    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            s.lockedName?.let { ReviewRow("Name", it) }
            s.lockedPhone?.let { ReviewRow("Phone", it) }
            ReviewRow("Experience", if (f.experienceYears == "0") "Under 1 year" else "${f.experienceYears} years")
            ReviewRow("Coverage", f.serviceArea)
            ReviewRow(
                "Assists",
                f.supportedVehicleClasses.sorted().joinToString {
                    when (it) {
                        "BIKE" -> "Bikes"
                        "CAR" -> "Cars"
                        else -> "Vans"
                    }
                },
            )
            ReviewRow("Services", PROBLEM_TYPES.filter { it.id.uppercase() in f.services }.joinToString { it.label })
            ReviewRow("Confirmed Gear", f.equipment.joinToString().ifBlank { "—" })
            ReviewRow("Documents", "Aadhaar front, back & selfie ready")
            ReviewRow(
                "Vehicle",
                listOf(f.vehicleBrand, f.vehicleModel, f.vehicleVariant).filter { it.isNotBlank() }.joinToString(" ") +
                    " · ${f.vehicleReg}",
            )
            ReviewRow("Radius", "${f.radiusKm} km")
            ReviewRow("Payout", if (f.payoutUpi.isNotBlank()) f.payoutUpi else "Bank ••••${f.payoutBankAcct.takeLast(4)}")
        }
    }

    Spacer(Modifier.height(10.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        TextButton(onClick = { vm.jumpToStep(WizardStep.SERVICES) }) {
            Text("Edit Services", color = RaahiOrange, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
        }
        TextButton(onClick = { vm.jumpToStep(WizardStep.EQUIPMENT) }) {
            Text("Edit Tools", color = RaahiOrange, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
        }
        TextButton(onClick = { vm.jumpToStep(WizardStep.VEHICLE) }) {
            Text("Edit Vehicle", color = RaahiOrange, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ReviewRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(label, color = RaahiTextDim, fontSize = 12.sp, modifier = Modifier.width(104.dp))
        Text(value, color = RaahiText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
    }
}

// ------------------------------------------------------------------ Shared Card Components

@Composable
private fun SelectableFeatureCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingBadge: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalRaahiColors.current
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) palette.selectionBg else RaahiGlass,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) RaahiPrimary else RaahiBorderSoft),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (selected) RaahiPrimary.copy(alpha = 0.14f) else RaahiBg2),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = if (selected) RaahiPrimary else RaahiTextDim, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = RaahiText, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, color = RaahiTextDim, fontSize = 12.sp, lineHeight = 16.sp)
                if (!trailingBadge.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(trailingBadge, color = if (selected) RaahiPrimary else RaahiOrange, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (selected) RaahiPrimary else Color.Transparent)
                    .border(1.5.dp, if (selected) RaahiPrimary else RaahiBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                }
            }
        }
    }
}

private fun iconForService(id: String): ImageVector = when (id.lowercase()) {
    "puncture" -> Icons.Outlined.DonutLarge
    "battery" -> Icons.Outlined.BatteryChargingFull
    "fuel" -> Icons.Outlined.LocalGasStation
    "towing" -> Icons.Outlined.LocalShipping
    "breakdown" -> Icons.Outlined.Build
    else -> Icons.Outlined.Settings
}
