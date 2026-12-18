package `in`.raahi.app.ui.screens.vehicle

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import `in`.raahi.app.data.VehicleBrand
import `in`.raahi.app.data.VehicleCatalogue
import `in`.raahi.app.data.VehicleCategory
import `in`.raahi.app.data.VehicleModel
import `in`.raahi.app.ui.components.LicensePlateStyle
import `in`.raahi.app.ui.components.VehicleNumberPlate
import `in`.raahi.app.ui.theme.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private data class FuelOption(
    val id: String,
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
)

private val PRIMARY_FUEL_OPTIONS = listOf(
    FuelOption("PETROL", "Petrol", "Standard unleaded or E20 petrol engine", Icons.Outlined.LocalGasStation),
    FuelOption("DIESEL", "Diesel", "High-torque diesel powertrain", Icons.Outlined.LocalShipping),
    FuelOption("CNG", "CNG", "Factory-fitted or retrofitted compressed gas", Icons.Outlined.PropaneTank),
    FuelOption("ELECTRIC", "Electric", "Zero-emission battery electric vehicle", Icons.Outlined.ElectricBolt),
    FuelOption("HYBRID", "Hybrid", "Petrol-electric self-charging or plug-in", Icons.Outlined.BatteryChargingFull),
)

@Composable
fun VehicleSetupScreen(
    onDone: () -> Unit,
    onBack: (() -> Unit)? = null,
    isEditing: Boolean = false,
    isOnboarding: Boolean = false,
    vehicleId: String? = null,
    viewModel: VehicleSetupViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val prefill by viewModel.prefill.collectAsState()

    var form by remember { mutableStateOf(VehicleWizardForm()) }
    var prefillApplied by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    var showBrandPicker by remember { mutableStateOf(false) }
    var showModelPicker by remember { mutableStateOf(false) }
    var showVariantPicker by remember { mutableStateOf(false) }
    var showOlderYearPicker by remember { mutableStateOf(false) }

    var activeDatePickerTarget by remember { mutableStateOf<DatePickerTarget?>(null) }

    LaunchedEffect(Unit) {
        if (isEditing) viewModel.loadForEdit(vehicleId)
    }
    LaunchedEffect(prefill) {
        if (!prefillApplied) {
            prefill?.let { v ->
                form = VehicleWizardForm.fromVehicleDto(v)
                prefillApplied = true
            }
        }
    }
    LaunchedEffect(state) {
        if (state is VehicleSetupState.Saved) onDone()
    }

    fun goBack() {
        validationError = null
        viewModel.resetError()
        val prevNum = form.currentStep.stepNumber - 1
        if (prevNum >= 1) {
            form = form.copy(currentStep = VehicleWizardStep.fromStepNumber(prevNum))
        } else {
            onBack?.invoke()
        }
    }

    fun goNext() {
        validationError = null
        viewModel.resetError()
        val err = form.validateStep(form.currentStep)
        if (err != null) {
            validationError = err
            return
        }
        val nextNum = form.currentStep.stepNumber + 1
        if (nextNum <= VehicleWizardStep.TOTAL_STEPS) {
            form = form.copy(currentStep = VehicleWizardStep.fromStepNumber(nextNum))
        } else {
            viewModel.save(form.toUpsertRequest(), vehicleId = vehicleId)
        }
    }

    BackHandler(enabled = form.currentStep.stepNumber > 1 || onBack != null) {
        goBack()
    }

    val animatedProgress by animateFloatAsState(
        targetValue = form.currentStep.stepNumber.toFloat() / VehicleWizardStep.TOTAL_STEPS.toFloat(),
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "wizardProgress"
    )

    Surface(modifier = Modifier.fillMaxSize(), color = RaahiBg) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Header + Progress Indicator
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (form.currentStep.stepNumber > 1 || onBack != null) {
                            IconButton(
                                onClick = { goBack() },
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(RaahiGlass)
                                    .border(1.dp, RaahiBorderSoft, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = RaahiText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                        }
                        Column {
                            Text(
                                text = when {
                                    isEditing -> "EDIT VEHICLE"
                                    isOnboarding -> "VEHICLE ONBOARDING"
                                    else -> "VEHICLE SETUP"
                                },
                                color = RaahiOrange,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "Step ${form.currentStep.stepNumber} of ${VehicleWizardStep.TOTAL_STEPS}",
                                color = RaahiText,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = RaahiDisplayFont
                            )
                        }
                    }

                    if (!isEditing && form.currentStep == VehicleWizardStep.COMPANY) {
                        TextButton(onClick = onDone) {
                            Text(
                                text = if (isOnboarding) "Skip for now" else "Skip",
                                color = RaahiTextDim,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    } else if (form.currentStep == VehicleWizardStep.SERVICE) {
                        TextButton(
                            onClick = {
                                validationError = null
                                form = form.copy(currentStep = VehicleWizardStep.REVIEW)
                            }
                        ) {
                            Text("Skip step", color = RaahiOrange, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Segmented Progress Bar + Smooth Track
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    for (stepIndex in 1..VehicleWizardStep.TOTAL_STEPS) {
                        val reached = stepIndex <= form.currentStep.stepNumber
                        val isCurrent = stepIndex == form.currentStep.stepNumber
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    when {
                                        isCurrent -> RaahiPrimary
                                        reached -> RaahiOrange
                                        else -> RaahiBorderSoft
                                    }
                                )
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .clip(RoundedCornerShape(50)),
                    color = RaahiPrimary,
                    trackColor = Color.Transparent,
                )
            }

            // Step Title Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
            ) {
                Text(
                    text = form.currentStep.title,
                    color = RaahiText,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = RaahiDisplayFont
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = form.currentStep.subtitle,
                    color = RaahiTextDim,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }

            // Separate Screen Body per Step
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = form.currentStep,
                    transitionSpec = {
                        val forward = targetState.stepNumber >= initialState.stepNumber
                        val slideIn = slideInHorizontally(
                            animationSpec = tween(220, easing = FastOutSlowInEasing)
                        ) { width -> if (forward) width / 4 else -width / 4 } + fadeIn(tween(180))
                        val slideOut = slideOutHorizontally(
                            animationSpec = tween(180, easing = FastOutSlowInEasing)
                        ) { width -> if (forward) -width / 4 else width / 4 } + fadeOut(tween(140))
                        slideIn togetherWith slideOut
                    },
                    label = "wizardStepContent"
                ) { step ->
                    when (step) {
                        VehicleWizardStep.COMPANY -> StepCompanySelection(
                            form = form,
                            onSelectCategory = { cat ->
                                form = form.copy(selectedCategoryFilter = cat)
                            },
                            onSelectBrand = { selectedBrand ->
                                validationError = null
                                form = form.selectBrand(selectedBrand)
                            },
                            onOpenAllCompanies = { showBrandPicker = true }
                        )
                        VehicleWizardStep.MODEL -> StepModelSelection(
                            form = form,
                            onSelectModel = { selectedModel ->
                                validationError = null
                                form = form.selectModel(selectedModel)
                            },
                            onSelectVariant = { selectedVariant ->
                                form = form.copy(variant = selectedVariant)
                            },
                            onOpenModelDropdown = { showModelPicker = true },
                            onOpenVariantDropdown = { showVariantPicker = true }
                        )
                        VehicleWizardStep.YEAR -> StepYearSelection(
                            selectedYear = form.modelYear,
                            onSelectYear = { yr ->
                                validationError = null
                                form = form.copy(modelYear = yr)
                            },
                            onOpenOlderYears = { showOlderYearPicker = true }
                        )
                        VehicleWizardStep.FUEL -> StepFuelSelection(
                            selectedFuel = form.fuelType,
                            recommendedFuel = VehicleCatalogue.findModel(form.brand, form.model)?.defaultFuelType,
                            onSelectFuel = { fuel ->
                                validationError = null
                                form = form.copy(fuelType = fuel)
                            }
                        )
                        VehicleWizardStep.ODOMETER -> StepOdometerAndNumber(
                            form = form,
                            onOdometerChange = { digits ->
                                validationError = null
                                form = form.copy(odometerKm = digits)
                            },
                            onRegNumberChange = { reg ->
                                validationError = null
                                form = form.copy(registrationNumber = reg)
                            }
                        )
                        VehicleWizardStep.SERVICE -> StepServiceAndChecklist(
                            form = form,
                            onPickServiceDate = { activeDatePickerTarget = DatePickerTarget.LAST_SERVICE },
                            onQuickServiceDate = { dateStr ->
                                validationError = null
                                form = form.copy(lastServiceDate = dateStr)
                            },
                            onServiceOdometerChange = { digits ->
                                validationError = null
                                form = form.copy(lastServiceOdometerKm = digits)
                            },
                            onTogglePart = { part ->
                                validationError = null
                                form = form.toggleServicePart(part)
                            }
                        )
                        VehicleWizardStep.REVIEW -> StepReviewAndConfirm(
                            form = form,
                            onJumpToStep = { target ->
                                validationError = null
                                form = form.copy(currentStep = target)
                            },
                            onPickInsurance = { activeDatePickerTarget = DatePickerTarget.INSURANCE },
                            onPickPuc = { activeDatePickerTarget = DatePickerTarget.PUC },
                            onClearInsurance = { form = form.copy(insuranceExpiry = "") },
                            onClearPuc = { form = form.copy(pucExpiry = "") }
                        )
                    }
                }
            }

            // Bottom Navigation & Validation Footer
            Surface(
                color = RaahiBg2,
                border = BorderStroke(1.dp, RaahiBorderSoft),
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    val errorText = validationError ?: (state as? VehicleSetupState.Error)?.message
                    if (errorText != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(RaahiRed.copy(alpha = 0.12f))
                                .border(1.dp, RaahiRed.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = RaahiRed, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(errorText, color = RaahiRed, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (form.currentStep.stepNumber > 1) {
                            OutlinedButton(
                                onClick = { goBack() },
                                enabled = state !is VehicleSetupState.Saving,
                                modifier = Modifier
                                    .weight(0.36f)
                                    .height(52.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, RaahiBorder),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = RaahiGlass,
                                    contentColor = RaahiText
                                )
                            ) {
                                Text("Back", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            }
                        }

                        val isLast = form.currentStep == VehicleWizardStep.REVIEW
                        Button(
                            onClick = { goNext() },
                            enabled = state !is VehicleSetupState.Saving,
                            modifier = Modifier
                                .weight(if (form.currentStep.stepNumber > 1) 0.64f else 1f)
                                .height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RaahiPrimary)
                        ) {
                            if (state is VehicleSetupState.Saving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = if (isLast) {
                                        when {
                                            isEditing -> "Save Changes"
                                            isOnboarding -> "Confirm & Continue"
                                            else -> "Confirm & Save"
                                        }
                                    } else {
                                        "Next"
                                    },
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                if (!isLast) {
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog Pickers (Dropdown overlays)
    if (showBrandPicker) {
        val brandsForFilter = form.selectedCategoryFilter?.let { VehicleCatalogue.brandsFor(it) }
            ?: VehicleCatalogue.ALL_BRANDS
        VehiclePickerDialog(
            title = "Select Vehicle Company",
            items = brandsForFilter.map { it.name },
            selectedItem = form.brand,
            onSelect = { selected ->
                validationError = null
                form = form.selectBrand(selected)
            },
            onDismiss = { showBrandPicker = false }
        )
    }

    if (showModelPicker) {
        val models = availableModelsForForm(form)
        VehiclePickerDialog(
            title = "${form.brand} Models",
            items = models.map { it.name },
            selectedItem = form.model,
            onSelect = { selected ->
                validationError = null
                form = form.selectModel(selected)
            },
            onDismiss = { showModelPicker = false }
        )
    }

    if (showVariantPicker) {
        val variants = VehicleCatalogue.findVariants(form.brand, form.model)
        VehiclePickerDialog(
            title = "Select ${form.model} Variant",
            items = variants,
            selectedItem = form.variant,
            onSelect = { selected -> form = form.copy(variant = selected) },
            onDismiss = { showVariantPicker = false }
        )
    }

    if (showOlderYearPicker) {
        val olderYears = (2010 downTo 1990).map { it.toString() }
        VehiclePickerDialog(
            title = "Select Manufacturing Year",
            items = olderYears,
            selectedItem = form.modelYear?.toString().orEmpty(),
            onSelect = { yrStr ->
                yrStr.toIntOrNull()?.let { yr ->
                    validationError = null
                    form = form.copy(modelYear = yr)
                }
            },
            onDismiss = { showOlderYearPicker = false }
        )
    }

    activeDatePickerTarget?.let { target ->
        WizardDatePickerDialog(
            title = target.title,
            onDateSelected = { isoDate ->
                when (target) {
                    DatePickerTarget.LAST_SERVICE -> form = form.copy(lastServiceDate = isoDate)
                    DatePickerTarget.INSURANCE -> form = form.copy(insuranceExpiry = isoDate)
                    DatePickerTarget.PUC -> form = form.copy(pucExpiry = isoDate)
                }
                activeDatePickerTarget = null
            },
            onDismiss = { activeDatePickerTarget = null }
        )
    }
}

private enum class DatePickerTarget(val title: String) {
    LAST_SERVICE("Last Service Date"),
    INSURANCE("Insurance Expiry Date"),
    PUC("PUC Expiry Date"),
}

private fun availableModelsForForm(form: VehicleWizardForm): List<VehicleModel> {
    val filter = form.selectedCategoryFilter
    val allBrandModels = VehicleCatalogue.findModels(form.brand)
    return if (filter != null) {
        val filtered = allBrandModels.filter { it.category == filter }
        filtered.ifEmpty { allBrandModels }
    } else {
        allBrandModels
    }
}

@Composable
private fun StepCompanySelection(
    form: VehicleWizardForm,
    onSelectCategory: (VehicleCategory?) -> Unit,
    onSelectBrand: (String) -> Unit,
    onOpenAllCompanies: () -> Unit,
) {
    val brands: List<VehicleBrand> = remember(form.selectedCategoryFilter) {
        val raw = form.selectedCategoryFilter?.let { VehicleCatalogue.brandsFor(it) }
            ?: VehicleCatalogue.ALL_BRANDS
        raw.sortedWith(compareByDescending<VehicleBrand> { it.popular }.thenBy { it.name })
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CategoryFilterChip(
                    label = "All",
                    selected = form.selectedCategoryFilter == null,
                    onClick = { onSelectCategory(null) }
                )
                VehicleCategory.entries.forEach { cat ->
                    CategoryFilterChip(
                        label = cat.label,
                        selected = form.selectedCategoryFilter == cat,
                        onClick = { onSelectCategory(cat) }
                    )
                }
            }
        }

        item {
            WizardDropdownField(
                label = "Search all companies",
                value = form.brand,
                placeholder = "Tap to search & choose company",
                icon = Icons.Outlined.DirectionsCar,
                onClick = onOpenAllCompanies
            )
        }

        item {
            Text(
                text = "POPULAR & SUPPORTED COMPANIES",
                color = RaahiTextFaint,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
        }

        val rows = brands.chunked(2)
        items(rows.size) { rowIndex ->
            val pair = rows[rowIndex]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { brand ->
                    val selected = brand.name.equals(form.brand, ignoreCase = true)
                    SelectableOptionCard(
                        title = brand.name,
                        subtitle = "${brand.models.size} models",
                        selected = selected,
                        onClick = { onSelectBrand(brand.name) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun StepModelSelection(
    form: VehicleWizardForm,
    onSelectModel: (String) -> Unit,
    onSelectVariant: (String) -> Unit,
    onOpenModelDropdown: () -> Unit,
    onOpenVariantDropdown: () -> Unit,
) {
    val models = remember(form.brand, form.selectedCategoryFilter) {
        availableModelsForForm(form)
    }
    val variants = remember(form.brand, form.model) {
        if (form.model.isNotBlank()) VehicleCatalogue.findVariants(form.brand, form.model) else emptyList()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = RaahiSelectionBg,
                border = BorderStroke(1.dp, RaahiOrange.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.DirectionsCar, contentDescription = null, tint = RaahiOrange, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Showing ${models.size} verified models for ${form.brand}",
                        color = RaahiText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        item {
            WizardDropdownField(
                label = "${form.brand} Model",
                value = form.model,
                placeholder = "Search ${form.brand} model...",
                icon = Icons.Outlined.DirectionsCar,
                onClick = onOpenModelDropdown
            )
        }

        if (form.model.isNotBlank() && variants.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WizardDropdownField(
                        label = "Variant (Optional)",
                        value = form.variant,
                        placeholder = "Select ${form.model} variant",
                        icon = Icons.Outlined.Badge,
                        onClick = onOpenVariantDropdown
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        variants.forEach { vName ->
                            val active = vName.equals(form.variant, ignoreCase = true)
                            CategoryFilterChip(
                                label = vName,
                                selected = active,
                                onClick = { onSelectVariant(if (active) "" else vName) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "SELECT ${form.brand.uppercase()} MODEL",
                color = RaahiTextFaint,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
        }

        val rows = models.chunked(2)
        items(rows.size) { rowIndex ->
            val pair = rows[rowIndex]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { modelObj ->
                    val selected = modelObj.name.equals(form.model, ignoreCase = true)
                    SelectableOptionCard(
                        title = modelObj.name,
                        subtitle = "${modelObj.category.label} · ${modelObj.defaultFuelType.lowercase().replaceFirstChar { it.uppercase() }}",
                        selected = selected,
                        onClick = { onSelectModel(modelObj.name) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun StepYearSelection(
    selectedYear: Int?,
    onSelectYear: (Int) -> Unit,
    onOpenOlderYears: () -> Unit,
) {
    val currentYear = remember { LocalDate.now().year.coerceAtLeast(2026) }
    val recentYears = remember(currentYear) { (currentYear downTo 2011).toList() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        WizardDropdownField(
            label = "Older Year (1990 – 2010)",
            value = if (selectedYear != null && selectedYear <= 2010) selectedYear.toString() else "",
            placeholder = "Select earlier year from dropdown",
            icon = Icons.Outlined.CalendarToday,
            onClick = onOpenOlderYears
        )

        Text(
            text = "RECENT YEARS",
            color = RaahiTextFaint,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        )

        val rows = recentYears.chunked(4)
        rows.forEach { rowYears ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowYears.forEach { yr ->
                    val active = yr == selectedYear
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clickable { onSelectYear(yr) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) RaahiPrimary else RaahiGlass,
                        border = BorderStroke(1.dp, if (active) RaahiPrimary else RaahiBorderSoft)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = yr.toString(),
                                color = if (active) Color.White else RaahiText,
                                fontSize = 15.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                fontFamily = RaahiDisplayFont
                            )
                        }
                    }
                }
                repeat(4 - rowYears.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun StepFuelSelection(
    selectedFuel: String,
    recommendedFuel: String?,
    onSelectFuel: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PRIMARY_FUEL_OPTIONS.forEach { option ->
            val selected = selectedFuel.equals(option.id, ignoreCase = true)
            val isRecommended = recommendedFuel.equals(option.id, ignoreCase = true)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectFuel(option.id) },
                shape = RoundedCornerShape(16.dp),
                color = if (selected) RaahiSelectionBg else RaahiGlass,
                border = BorderStroke(1.dp, if (selected) RaahiPrimary else RaahiBorderSoft)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) RaahiPrimary.copy(alpha = 0.16f) else RaahiGlassStrong),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = option.icon,
                            contentDescription = null,
                            tint = if (selected) RaahiPrimary else RaahiTextDim,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = option.label,
                                color = RaahiText,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = RaahiDisplayFont
                            )
                            if (isRecommended) {
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = RaahiOrange.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "Default",
                                        color = RaahiOrange,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = option.subtitle,
                            color = RaahiTextDim,
                            fontSize = 12.sp
                        )
                    }
                    SelectionCheckCircle(selected = selected)
                }
            }
        }
    }
}

@Composable
private fun StepOdometerAndNumber(
    form: VehicleWizardForm,
    onOdometerChange: (String) -> Unit,
    onRegNumberChange: (String) -> Unit,
) {
    val quickPresets = listOf(5_000, 15_000, 30_000, 50_000, 80_000)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Current Odometer Reading (km) *",
                color = RaahiTextDim,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            WizardTextField(
                value = form.odometerKm,
                onValueChange = { onOdometerChange(it.filter { c -> c.isDigit() }.take(7)) },
                placeholder = "e.g. 24500",
                icon = Icons.Outlined.Speed,
                keyboardType = KeyboardType.Number,
                suffix = "km"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickPresets.forEach { preset ->
                    val label = "${preset / 1000}k km"
                    CategoryFilterChip(
                        label = label,
                        selected = form.odometerKm == preset.toString(),
                        onClick = { onOdometerChange(preset.toString()) }
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Vehicle Registration Number *",
                color = RaahiTextDim,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            WizardTextField(
                value = form.registrationNumber,
                onValueChange = { onRegNumberChange(it.uppercase().filter { c -> c.isLetterOrDigit() || c == '-' || c == ' ' }.take(15)) },
                placeholder = "e.g. DL01AB1234",
                icon = Icons.Outlined.Badge,
                keyboardType = KeyboardType.Ascii
            )
            if (form.registrationNumber.isNotBlank()) {
                Box(modifier = Modifier.padding(top = 4.dp)) {
                    VehicleNumberPlate(
                        registrationNumber = form.registrationNumber,
                        style = LicensePlateStyle.Standard,
                        modifier = Modifier.widthIn(min = 180.dp, max = 230.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StepServiceAndChecklist(
    form: VehicleWizardForm,
    onPickServiceDate: () -> Unit,
    onQuickServiceDate: (String) -> Unit,
    onServiceOdometerChange: (String) -> Unit,
    onTogglePart: (String) -> Unit,
) {
    val currentOdo = form.odometerKm.toIntOrNull()
    val today = remember { LocalDate.now() }
    val datePresets = remember(today) {
        listOf(
            "1 mo ago" to today.minusMonths(1).toString(),
            "3 mo ago" to today.minusMonths(3).toString(),
            "6 mo ago" to today.minusMonths(6).toString(),
            "1 yr ago" to today.minusYears(1).toString(),
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Last Service Date",
                    color = RaahiTextDim,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                WizardDropdownField(
                    label = "",
                    value = form.lastServiceDate,
                    placeholder = "Tap to choose date",
                    icon = Icons.Outlined.CalendarToday,
                    onClick = onPickServiceDate
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    datePresets.forEach { (label, iso) ->
                        CategoryFilterChip(
                            label = label,
                            selected = form.lastServiceDate == iso,
                            onClick = { onQuickServiceDate(iso) }
                        )
                    }
                    if (form.lastServiceDate.isNotBlank()) {
                        CategoryFilterChip(
                            label = "Clear",
                            selected = false,
                            onClick = { onQuickServiceDate("") }
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Odometer at Last Service (km)",
                    color = RaahiTextDim,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                WizardTextField(
                    value = form.lastServiceOdometerKm,
                    onValueChange = { onServiceOdometerChange(it.filter { c -> c.isDigit() }.take(7)) },
                    placeholder = "e.g. 20000",
                    icon = Icons.Outlined.Speed,
                    keyboardType = KeyboardType.Number,
                    suffix = "km"
                )
                if (currentOdo != null && currentOdo >= 1000) {
                    val offsets = listOf(1000, 2500, 5000, 10000).filter { currentOdo - it >= 0 }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        offsets.forEach { delta ->
                            val target = currentOdo - delta
                            CategoryFilterChip(
                                label = "%,d km (-%,d)".format(target, delta),
                                selected = form.lastServiceOdometerKm == target.toString(),
                                onClick = { onServiceOdometerChange(target.toString()) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "REPLACED / REPAIRED PARTS CHECKLIST",
                    color = RaahiTextFaint,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = "Tap any parts serviced or replaced during your last visit",
                    color = RaahiTextDim,
                    fontSize = 12.sp
                )
            }
        }

        val partRows = VehicleCatalogue.SERVICE_CHECKLIST_PARTS.chunked(2)
        items(partRows.size) { idx ->
            val pair = partRows[idx]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { part ->
                    val checked = part in form.selectedServiceParts
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onTogglePart(part) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (checked) RaahiSelectionBg else RaahiGlass,
                        border = BorderStroke(1.dp, if (checked) RaahiPrimary else RaahiBorderSoft)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (checked) RaahiPrimary else Color.Transparent)
                                    .border(1.5.dp, if (checked) RaahiPrimary else RaahiBorder, RoundedCornerShape(6.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (checked) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                }
                            }
                            Spacer(Modifier.width(9.dp))
                            Text(
                                text = part,
                                color = if (checked) RaahiText else RaahiTextDim,
                                fontSize = 12.5.sp,
                                fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StepReviewAndConfirm(
    form: VehicleWizardForm,
    onJumpToStep: (VehicleWizardStep) -> Unit,
    onPickInsurance: () -> Unit,
    onPickPuc: () -> Unit,
    onClearInsurance: () -> Unit,
    onClearPuc: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ReviewSummaryCard(
            title = "Vehicle Identity",
            onEdit = { onJumpToStep(VehicleWizardStep.COMPANY) }
        ) {
            ReviewRow("Company", form.brand)
            ReviewRow("Model", listOfNotNull(form.model, form.variant.takeIf { it.isNotBlank() }).joinToString(" · "))
            ReviewRow("Year", form.modelYear?.toString() ?: "-")
            ReviewRow("Fuel Type", form.fuelType.lowercase().replaceFirstChar { it.uppercase() })
        }

        ReviewSummaryCard(
            title = "Usage & Registration",
            onEdit = { onJumpToStep(VehicleWizardStep.ODOMETER) }
        ) {
            ReviewRow("Registration No.", form.registrationNumber.uppercase())
            ReviewRow("Current Odometer", "${form.odometerKm.toIntOrNull()?.let { "%,d".format(it) } ?: form.odometerKm} km")
        }

        ReviewSummaryCard(
            title = "Service History",
            onEdit = { onJumpToStep(VehicleWizardStep.SERVICE) }
        ) {
            ReviewRow("Last Service Date", form.lastServiceDate.ifBlank { "Not specified" })
            ReviewRow(
                "Service Odometer",
                form.lastServiceOdometerKm.toIntOrNull()?.let { "%,d km".format(it) } ?: "Not specified"
            )
            if (form.selectedServiceParts.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text("Replaced / Repaired Parts", color = RaahiTextDim, fontSize = 11.5.sp)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = form.selectedServiceParts.joinToString(" · "),
                    color = RaahiText,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 18.sp
                )
            } else {
                ReviewRow("Replaced Parts", "None selected")
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = RaahiGlass,
            border = BorderStroke(1.dp, RaahiBorderSoft)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "OPTIONAL RENEWAL REMINDERS",
                    color = RaahiTextFaint,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OptionalDateChip(
                        label = "Insurance",
                        value = form.insuranceExpiry,
                        onPick = onPickInsurance,
                        onClear = onClearInsurance,
                        modifier = Modifier.weight(1f)
                    )
                    OptionalDateChip(
                        label = "PUC",
                        value = form.pucExpiry,
                        onPick = onPickPuc,
                        onClear = onClearPuc,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (selected) RaahiPrimary else RaahiGlass,
        border = BorderStroke(1.dp, if (selected) RaahiPrimary else RaahiBorderSoft)
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else RaahiTextDim,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun SelectableOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) RaahiSelectionBg else RaahiGlass,
        border = BorderStroke(1.dp, if (selected) RaahiPrimary else RaahiBorderSoft)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = RaahiText,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = RaahiTextDim,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Spacer(Modifier.width(6.dp))
                SelectionCheckCircle(selected = true)
            }
        }
    }
}

@Composable
private fun SelectionCheckCircle(selected: Boolean) {
    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(if (selected) RaahiPrimary else Color.Transparent)
            .border(1.5.dp, if (selected) RaahiPrimary else RaahiBorder, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
        }
    }
}

@Composable
private fun WizardDropdownField(
    label: String,
    value: String,
    placeholder: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Column {
        if (label.isNotBlank()) {
            Text(
                text = label,
                color = RaahiTextDim,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(RaahiGlass)
                .border(
                    1.dp,
                    if (value.isNotBlank()) RaahiPrimary.copy(alpha = 0.6f) else RaahiBorderSoft,
                    RoundedCornerShape(14.dp)
                )
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (value.isNotBlank()) RaahiOrange else RaahiTextFaint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = value.ifBlank { placeholder },
                color = if (value.isNotBlank()) RaahiText else RaahiTextFaint,
                fontSize = 14.sp,
                fontWeight = if (value.isNotBlank()) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = RaahiTextFaint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun WizardTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: ImageVector,
    keyboardType: KeyboardType,
    suffix: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(placeholder, color = RaahiTextFaint, fontSize = 14.sp) },
        leadingIcon = { Icon(icon, contentDescription = null, tint = RaahiTextFaint, modifier = Modifier.size(18.dp)) },
        trailingIcon = if (suffix != null) {
            { Text(suffix, color = RaahiTextDim, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(end = 12.dp)) }
        } else null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = RaahiText,
            unfocusedTextColor = RaahiText,
            focusedContainerColor = RaahiGlass,
            unfocusedContainerColor = RaahiGlass,
            focusedBorderColor = RaahiPrimary,
            unfocusedBorderColor = RaahiBorderSoft,
            cursorColor = RaahiPrimary,
        )
    )
}

@Composable
private fun ReviewSummaryCard(
    title: String,
    onEdit: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = RaahiGlass,
        border = BorderStroke(1.dp, RaahiBorderSoft)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = RaahiText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = RaahiDisplayFont
                )
                Text(
                    text = "Edit",
                    color = RaahiOrange,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onEdit)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            HorizontalDivider(color = RaahiBorderSoft)
            content()
        }
    }
}

@Composable
private fun ReviewRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = RaahiTextDim, fontSize = 12.5.sp)
        Text(value, color = RaahiText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun OptionalDateChip(
    label: String,
    value: String,
    onPick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.clickable(onClick = onPick),
        shape = RoundedCornerShape(12.dp),
        color = RaahiGlassStrong,
        border = BorderStroke(1.dp, if (value.isNotBlank()) RaahiOrange.copy(alpha = 0.5f) else RaahiBorderSoft)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, color = RaahiTextFaint, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = value.ifBlank { "Add date" },
                    color = if (value.isNotBlank()) RaahiText else RaahiTextDim,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (value.isNotBlank()) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Clear",
                    tint = RaahiTextDim,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable(onClick = onClear)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WizardDatePickerDialog(
    title: String,
    onDateSelected: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val datePickerState = rememberDatePickerState()
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (millis != null) {
                        val date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        onDateSelected(date.toString())
                    }
                    onDismiss()
                }
            ) {
                Text("Select", color = RaahiPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = RaahiTextDim)
            }
        }
    ) {
        Column {
            Text(
                text = title,
                color = RaahiText,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 24.dp, top = 16.dp)
            )
            DatePicker(state = datePickerState)
        }
    }
}
