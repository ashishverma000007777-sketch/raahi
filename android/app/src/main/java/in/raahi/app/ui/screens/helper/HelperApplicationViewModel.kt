package `in`.raahi.app.ui.screens.helper

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import `in`.raahi.app.data.AuthRepository
import `in`.raahi.app.data.HelperApplicationForm
import `in`.raahi.app.data.HelperRepository
import `in`.raahi.app.data.VehicleCatalogue
import `in`.raahi.app.data.VehicleRepository
import `in`.raahi.app.network.HelperStatusDto
import `in`.raahi.app.network.VehicleDto
import `in`.raahi.app.network.toUserFriendlyMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class WizardStep(val title: String, val shortLabel: String) {
    BASICS("Experience & coverage", "Profile"),
    SERVICES("Help & vehicles", "Services"),
    EQUIPMENT("Tools & gear check", "Toolkit"),
    VEHICLE("Service vehicle", "Vehicle"),
    KYC("Identity verification", "KYC"),
    PAYOUT("Payout setup", "Payout"),
    REVIEW("Review & submit", "Review"),
}

data class ServiceGearGroup(
    val serviceId: String,
    val title: String,
    val question: String,
    val options: List<String>,
)

object HelperOnboardingCatalog {
    val VEHICLE_CLASSES = listOf(
        Triple("BIKE", "Bikes & Scooters", "Two-wheeler roadside, puncture & pickup"),
        Triple("CAR", "Cars & SUVs", "Hatchbacks, sedans & highway SUVs"),
        Triple("VAN", "Vans & Commercial", "Multi-utility vans & light commercial"),
    )

    val GEAR_BY_SERVICE: List<ServiceGearGroup> = listOf(
        ServiceGearGroup(
            serviceId = "PUNCTURE",
            title = "Tyre Change & Puncture",
            question = "Do you carry a jack, toolkit or puncture kit?",
            options = listOf(
                "Car Jack (Hydraulic / Scissor)",
                "Wheel Spanner & Toolkit",
                "Tubeless Puncture Kit",
                "Portable Air Inflator / Pump",
                "Bike Tyre Levers & Patch Kit",
            ),
        ),
        ServiceGearGroup(
            serviceId = "BATTERY",
            title = "Battery & Jump-Start",
            question = "Do you have jumper cables or a jump-starter?",
            options = listOf(
                "Heavy-Duty Jumper Cables",
                "Portable Lithium Jump Starter",
                "Terminal Wrench & Wire Brush",
                "Digital Voltage Tester",
            ),
        ),
        ServiceGearGroup(
            serviceId = "TOWING",
            title = "Towing & Recovery",
            question = "Which towing cables or recovery gear do you have?",
            options = listOf(
                "Heavy-Duty Towing Cable / Rope",
                "Tow Hook & D-Shackle Kit",
                "Bike Ramp & Tie-Down Straps",
                "Flatbed / Wheel-Lift Tow Setup",
            ),
        ),
        ServiceGearGroup(
            serviceId = "FUEL",
            title = "Emergency Fuel Delivery",
            question = "Do you have safe fuel-carrying equipment?",
            options = listOf(
                "Spill-Proof Safety Fuel Can (5L/10L)",
                "Fuel Funnel & Siphon Pipe",
            ),
        ),
        ServiceGearGroup(
            serviceId = "BREAKDOWN",
            title = "Breakdown & Engine Help",
            question = "Which diagnostic or repair tools do you carry?",
            options = listOf(
                "Mechanic Socket & Spanner Toolkit",
                "OBD-II Car Fault Scanner",
                "Bike Spark Plug & Chain Kit",
                "Reflective Vest & Warning Triangle",
            ),
        ),
        ServiceGearGroup(
            serviceId = "OTHER",
            title = "Lockout, Brakes & Clutch",
            question = "Confirm your roadside emergency gear:",
            options = listOf(
                "Car Lockout Wedge & Reach Kit",
                "Clutch & Brake Cable Kit",
                "LED Work Light & Safety Cones",
            ),
        ),
    )

    fun gearGroupsFor(selectedServices: Set<String>): List<ServiceGearGroup> =
        GEAR_BY_SERVICE.filter { it.serviceId in selectedServices }
}

sealed class DocCheckStatus {
    data object Idle : DocCheckStatus()
    data object Verifying : DocCheckStatus()
    data class Verified(val note: String) : DocCheckStatus()
    data class Rejected(val reason: String) : DocCheckStatus()
}

data class HelperApplicationUiState(
    val loading: Boolean = true,
    val status: HelperStatusDto? = null,
    val applying: Boolean = false,
    val step: WizardStep = WizardStep.BASICS,
    val form: HelperApplicationForm = HelperApplicationForm(),
    val lockedName: String? = null,
    val lockedPhone: String? = null,
    val lockedEmail: String? = null,
    val lockedCity: String? = null,
    val savedVehicles: List<VehicleDto> = emptyList(),
    val selectedSavedVehicleId: String? = null,
    val usingCustomVehicle: Boolean = false,
    val aadhaarFrontStatus: DocCheckStatus = DocCheckStatus.Idle,
    val aadhaarBackStatus: DocCheckStatus = DocCheckStatus.Idle,
    val selfieStatus: DocCheckStatus = DocCheckStatus.Idle,
    val submitting: Boolean = false,
    val error: String? = null,
) {
    val isAnyDocumentVerifying: Boolean
        get() = aadhaarFrontStatus is DocCheckStatus.Verifying ||
            aadhaarBackStatus is DocCheckStatus.Verifying ||
            selfieStatus is DocCheckStatus.Verifying
}

@HiltViewModel
class HelperApplicationViewModel @Inject constructor(
    private val helperRepository: HelperRepository,
    private val authRepository: AuthRepository,
    private val vehicleRepository: VehicleRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _state = MutableStateFlow(HelperApplicationUiState())
    val state: StateFlow<HelperApplicationUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        if (!authRepository.hasAuthToken()) return
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                val st = helperRepository.status()
                val user = runCatching { authRepository.currentUser() }.getOrNull()
                val vehicles = runCatching { vehicleRepository.allVehicles() }.getOrDefault(emptyList())
                val activeVehicle = vehicleRepository.getActiveOrFirstCachedVehicle() ?: vehicles.firstOrNull()

                val profilePrefs = context.getSharedPreferences("raahi_profile_extras", Context.MODE_PRIVATE)
                val savedCity = profilePrefs.getString("city", null)?.trim()?.takeIf { it.isNotBlank() }
                val savedEmail = user?.email?.takeIf { it.isNotBlank() }
                    ?: profilePrefs.getString("email", null)?.trim()?.takeIf { it.isNotBlank() }

                val lockedName = user?.name?.trim()?.takeIf { it.isNotBlank() } ?: st.name?.trim()?.takeIf { it.isNotBlank() }
                val lockedPhone = user?.phone?.trim()?.takeIf { it.isNotBlank() } ?: st.phone?.trim()?.takeIf { it.isNotBlank() }

                _state.update { cur ->
                    var nextForm = cur.form
                    if (nextForm.email.isBlank() && savedEmail != null) {
                        nextForm = nextForm.copy(email = savedEmail)
                    }
                    if (nextForm.serviceArea.isBlank() && savedCity != null) {
                        nextForm = nextForm.copy(serviceArea = savedCity.take(120))
                    }
                    var selectedVehId = cur.selectedSavedVehicleId
                    var useCustom = cur.usingCustomVehicle
                    if (!useCustom && activeVehicle != null && nextForm.vehicleBrand.isBlank()) {
                        selectedVehId = activeVehicle.id
                        nextForm = applyVehicleDtoToForm(nextForm, activeVehicle)
                    } else if (vehicles.isEmpty()) {
                        useCustom = true
                    }
                    cur.copy(
                        loading = false,
                        status = st,
                        applying = st.applicationStatus == "NONE",
                        form = nextForm,
                        lockedName = lockedName,
                        lockedPhone = lockedPhone,
                        lockedEmail = savedEmail,
                        lockedCity = savedCity,
                        savedVehicles = vehicles,
                        selectedSavedVehicleId = selectedVehId,
                        usingCustomVehicle = useCustom,
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = e.toUserFriendlyMessage()) }
            }
        }
    }

    private fun applyVehicleDtoToForm(form: HelperApplicationForm, v: VehicleDto): HelperApplicationForm {
        val cat = VehicleCatalogue.inferCategory(v.brand, v.model)
        return form.copy(
            vehicleType = cat.id,
            vehicleBrand = v.brand,
            vehicleModel = v.model,
            vehicleVariant = v.variant.orEmpty(),
            vehicleReg = v.registrationNumber.trim().replace(" ", "").uppercase(),
        )
    }

    fun selectSavedVehicle(vehicle: VehicleDto) {
        _state.update {
            it.copy(
                usingCustomVehicle = false,
                selectedSavedVehicleId = vehicle.id,
                form = applyVehicleDtoToForm(it.form, vehicle),
                error = null,
            )
        }
    }

    fun switchToCustomVehicle() {
        _state.update {
            it.copy(
                usingCustomVehicle = true,
                selectedSavedVehicleId = null,
                form = it.form.copy(
                    vehicleType = "",
                    vehicleBrand = "",
                    vehicleModel = "",
                    vehicleVariant = "",
                    vehicleReg = "",
                ),
                error = null,
            )
        }
    }

    fun restoreSavedVehicle() {
        val first = _state.value.savedVehicles.firstOrNull() ?: return
        selectSavedVehicle(first)
    }

    fun startApplication() = _state.update { it.copy(applying = true, step = WizardStep.BASICS, error = null) }

    fun update(block: (HelperApplicationForm) -> HelperApplicationForm) =
        _state.update { it.copy(form = block(it.form), error = null) }

    fun attachSelfieDirectly(uri: android.net.Uri) {
        _state.update { cur ->
            cur.copy(
                form = cur.form.copy(selfie = uri, selfieToken = null),
                selfieStatus = DocCheckStatus.Verified("Live camera selfie ready"),
                error = null,
            )
        }
    }

    fun verifyAndAttachDocument(docType: String, uri: android.net.Uri) {
        if (!authRepository.hasAuthToken()) return
        if (_state.value.isAnyDocumentVerifying) return
        _state.update { cur ->
            when (docType) {
                "AADHAAR_FRONT" -> cur.copy(aadhaarFrontStatus = DocCheckStatus.Verifying, error = null)
                "AADHAAR_BACK" -> cur.copy(aadhaarBackStatus = DocCheckStatus.Verifying, error = null)
                else -> cur.copy(selfieStatus = DocCheckStatus.Verifying, error = null)
            }
        }
        viewModelScope.launch {
            runCatching { helperRepository.verifyDocumentPreview(docType, uri) }
                .onSuccess { preview ->
                    if (preview.valid) {
                        val note = preview.message?.takeIf { it.isNotBlank() } ?: "Verified by AI"
                        _state.update { cur ->
                            when (docType) {
                                "AADHAAR_FRONT" -> cur.copy(
                                    form = cur.form.copy(aadhaarFront = uri, aadhaarFrontToken = preview.previewToken),
                                    aadhaarFrontStatus = DocCheckStatus.Verified(note),
                                    error = null,
                                )
                                "AADHAAR_BACK" -> cur.copy(
                                    form = cur.form.copy(aadhaarBack = uri, aadhaarBackToken = preview.previewToken),
                                    aadhaarBackStatus = DocCheckStatus.Verified(note),
                                    error = null,
                                )
                                else -> cur.copy(
                                    form = cur.form.copy(selfie = uri, selfieToken = preview.previewToken),
                                    selfieStatus = DocCheckStatus.Verified(note),
                                    error = null,
                                )
                            }
                        }
                    } else {
                        val err = preview.message?.takeIf { it.isNotBlank() }
                            ?: "Uploaded image failed AI verification. Please upload a valid document."
                        rejectDocumentSlot(docType, err)
                    }
                }
                .onFailure { e ->
                    val err = e.toUserFriendlyMessage("Could not verify document with AI. Please try again.")
                    rejectDocumentSlot(docType, err)
                }
        }
    }

    private fun rejectDocumentSlot(docType: String, err: String) {
        _state.update { cur ->
            when (docType) {
                "AADHAAR_FRONT" -> cur.copy(
                    form = cur.form.copy(aadhaarFront = null, aadhaarFrontToken = null),
                    aadhaarFrontStatus = DocCheckStatus.Rejected(err),
                    error = err,
                )
                "AADHAAR_BACK" -> cur.copy(
                    form = cur.form.copy(aadhaarBack = null, aadhaarBackToken = null),
                    aadhaarBackStatus = DocCheckStatus.Rejected(err),
                    error = err,
                )
                else -> cur.copy(
                    form = cur.form.copy(selfie = null, selfieToken = null),
                    selfieStatus = DocCheckStatus.Rejected(err),
                    error = err,
                )
            }
        }
    }

    fun next() {
        val s = _state.value
        val problem = validate(s.step, s.form, s)
        if (problem != null) {
            _state.update { it.copy(error = problem) }
            return
        }
        val idx = WizardStep.entries.indexOf(s.step)
        if (idx < WizardStep.entries.lastIndex) {
            _state.update { it.copy(step = WizardStep.entries[idx + 1], error = null) }
        }
    }

    /** Returns true when the wizard consumed the back press (moved a step back). */
    fun back(): Boolean {
        val s = _state.value
        if (!s.applying) return false
        val idx = WizardStep.entries.indexOf(s.step)
        return if (idx > 0) {
            _state.update { it.copy(step = WizardStep.entries[idx - 1], error = null) }
            true
        } else {
            false
        }
    }

    fun jumpToStep(target: WizardStep) {
        val s = _state.value
        if (target.ordinal <= s.step.ordinal) {
            _state.update { it.copy(step = target, error = null) }
        }
    }

    fun submit() {
        if (!authRepository.hasAuthToken()) return
        if (_state.value.submitting) return
        val s = _state.value
        WizardStep.entries.dropLast(1).forEach { step ->
            validate(step, s.form, s)?.let { msg ->
                _state.update { it.copy(step = step, error = msg) }
                return
            }
        }
        _state.update { it.copy(submitting = true, error = null) }
        viewModelScope.launch {
            try {
                helperRepository.apply(s.form)
                _state.update { it.copy(submitting = false, applying = false) }
                refresh()
            } catch (e: Exception) {
                _state.update { it.copy(submitting = false, error = e.toUserFriendlyMessage()) }
            }
        }
    }

    // Client-side checks mirror the server rules (the server stays authoritative).
    private fun validate(step: WizardStep, f: HelperApplicationForm, s: HelperApplicationUiState = _state.value): String? = when (step) {
        WizardStep.BASICS -> when {
            (f.experienceYears.toIntOrNull() ?: -1) !in 0..60 -> "Select your years of experience"
            f.serviceArea.isBlank() -> "Choose at least one coverage area"
            else -> null
        }
        WizardStep.SERVICES -> when {
            f.supportedVehicleClasses.isEmpty() -> "Select at least one vehicle type you can assist (Bike, Car, or Van)"
            f.services.isEmpty() -> "Select at least one roadside service you can provide"
            else -> null
        }
        WizardStep.EQUIPMENT -> {
            val missingGroup = HelperOnboardingCatalog.gearGroupsFor(f.services).firstOrNull { group ->
                group.options.none { it in f.equipment }
            }
            if (missingGroup != null) {
                "Please confirm your equipment for ${missingGroup.title}"
            } else {
                null
            }
        }
        WizardStep.VEHICLE -> when {
            f.vehicleType.isBlank() -> "Select your service vehicle type"
            f.vehicleBrand.isBlank() || f.vehicleModel.isBlank() -> "Select the vehicle brand and model"
            !Regex("^[A-Za-z]{2}[0-9]{1,2}[A-Za-z]{0,3}[0-9]{4}$").matches(f.vehicleReg.trim().replace(" ", "")) ->
                "Enter a valid registration number (e.g. PB65AB1234)"
            (f.radiusKm.toIntOrNull() ?: 0) !in 1..100 -> "Select your service radius (1–100 km)"
            else -> null
        }
        WizardStep.KYC -> when {
            s.aadhaarFrontStatus is DocCheckStatus.Verifying ||
                s.aadhaarBackStatus is DocCheckStatus.Verifying ||
                s.selfieStatus is DocCheckStatus.Verifying -> "Please wait while AI verifies your documents"
            f.aadhaarFront == null || s.aadhaarFrontStatus !is DocCheckStatus.Verified ->
                (s.aadhaarFrontStatus as? DocCheckStatus.Rejected)?.reason ?: "Upload & verify the front photo of your Aadhaar"
            f.aadhaarBack == null || s.aadhaarBackStatus !is DocCheckStatus.Verified ->
                (s.aadhaarBackStatus as? DocCheckStatus.Rejected)?.reason ?: "Upload & verify the back photo of your Aadhaar"
            f.selfie == null || s.selfieStatus !is DocCheckStatus.Verified ->
                (s.selfieStatus as? DocCheckStatus.Rejected)?.reason ?: "Upload & verify a clear selfie"
            else -> null
        }
        WizardStep.PAYOUT -> {
            val hasUpi = f.payoutUpi.isNotBlank()
            val hasBank = f.payoutBankAcct.isNotBlank()
            when {
                !hasUpi && !hasBank -> "Add a UPI ID or bank account for settlements"
                hasUpi && !Regex("^[A-Za-z0-9._-]{2,}@[A-Za-z]{2,}$").matches(f.payoutUpi.trim()) ->
                    "Enter a valid UPI ID (e.g. name@okicici)"
                hasBank && !Regex("^[0-9]{9,18}$").matches(f.payoutBankAcct.trim()) ->
                    "Enter a valid bank account number"
                hasBank && !Regex("^[A-Za-z]{4}0[A-Za-z0-9]{6}$").matches(f.payoutIfsc.trim()) ->
                    "Enter a valid 11-character IFSC code"
                hasBank && f.payoutHolder.isBlank() -> "Enter the account holder name"
                else -> null
            }
        }
        WizardStep.REVIEW -> null
    }
}
