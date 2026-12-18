package `in`.raahi.app.ui.screens.jobs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import `in`.raahi.app.data.AuthRepository
import `in`.raahi.app.data.JobsRepository
import `in`.raahi.app.data.LatLng
import `in`.raahi.app.data.LocationProvider
import `in`.raahi.app.data.VehicleCatalogue
import `in`.raahi.app.data.VehicleCategory
import `in`.raahi.app.data.VehicleRepository
import `in`.raahi.app.network.toUserFriendlyMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class LocationFixState {
    data object Idle : LocationFixState()
    data object Fetching : LocationFixState()
    data class Ready(val location: LatLng) : LocationFixState()
    data object Unavailable : LocationFixState()
}

sealed class SubmitState {
    data object Idle : SubmitState()
    data object Submitting : SubmitState()
    data class Success(val jobId: String) : SubmitState()
    data class Error(val message: String) : SubmitState()
}

data class RequestHelpFormState(
    val selectedProblem: String? = null,
    val vehicleCategory: VehicleCategory = VehicleCategory.CAR,
    val description: String = "",
    val price: String = "325",
    val location: LocationFixState = LocationFixState.Idle,
    val submit: SubmitState = SubmitState.Idle,
    val vehicleTitle: String? = null,
    val vehicleSubtitle: String? = null,
    val cityLabel: String = "Current GPS location",
)

@HiltViewModel
class RequestHelpViewModel @Inject constructor(
    private val jobsRepository: JobsRepository,
    private val authRepository: AuthRepository,
    private val locationProvider: LocationProvider,
    private val vehicleRepository: VehicleRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(
        RequestHelpFormState(cityLabel = locationProvider.selectedCityName)
    )
    val state: StateFlow<RequestHelpFormState> = _state.asStateFlow()

    init {
        loadVehicleSummary()
    }

    private fun loadVehicleSummary() {
        if (!authRepository.hasAuthToken()) return
        viewModelScope.launch {
            val vehicle = vehicleRepository.getActiveOrFirstCachedVehicle()
                ?: runCatching { vehicleRepository.myVehicle() }.getOrNull()
            if (vehicle != null) {
                val category = VehicleCatalogue.inferCategory(vehicle.brand, vehicle.model)
                val title = "${vehicle.brand} ${vehicle.model} · ${vehicle.registrationNumber}"
                val sub = "${category.label} · ${vehicle.fuelType.lowercase().replaceFirstChar { it.uppercase() }} · ${vehicle.modelYear}"
                _state.update { it.copy(vehicleTitle = title, vehicleSubtitle = sub, vehicleCategory = category) }
                return@launch
            }
            val user = runCatching { authRepository.currentUser() }.getOrNull()
            if (user != null && !user.vehicleType.isNullOrBlank()) {
                val reg = user.vehicleReg?.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
                val inferred = if (user.vehicleType.contains("bike", true) || user.vehicleType.contains("scooter", true)) {
                    VehicleCategory.BIKE
                } else {
                    VehicleCategory.CAR
                }
                _state.update { it.copy(vehicleTitle = "${user.vehicleType}$reg", vehicleSubtitle = "Saved vehicle", vehicleCategory = inferred) }
            }
        }
    }

    fun setVehicleCategory(category: VehicleCategory) {
        _state.update { it.copy(vehicleCategory = category) }
    }

    fun selectProblem(id: String) {
        val suggested = PROBLEM_TYPES.firstOrNull { it.id == id }?.suggestedReward ?: 300
        _state.update {
            it.copy(
                selectedProblem = id,
                price = suggested.toString(),
                submit = SubmitState.Idle,
            )
        }
    }

    fun setDescription(text: String) {
        _state.update { it.copy(description = text) }
    }

    fun setPrice(text: String) {
        _state.update { it.copy(price = text.filter { c -> c.isDigit() }) }
    }

    fun updateManualCoordinates(lat: Double, lng: Double, label: String? = null) {
        _state.update {
            it.copy(
                location = LocationFixState.Ready(LatLng(lat, lng)),
                cityLabel = label?.takeIf { s -> s.isNotBlank() } ?: it.cityLabel,
            )
        }
    }

    fun fetchLocation() {
        _state.update { it.copy(location = LocationFixState.Fetching) }
        viewModelScope.launch {
            val fix = runCatching { locationProvider.getCurrentLocation() }.getOrNull()
            _state.update {
                it.copy(location = if (fix != null) LocationFixState.Ready(fix) else LocationFixState.Unavailable)
            }
        }
    }

    fun submit(compiledDescription: String? = null) {
        if (!authRepository.hasAuthToken()) return
        val s = _state.value
        val problem = s.selectedProblem
        val loc = (s.location as? LocationFixState.Ready)?.location
        val price = s.price.toDoubleOrNull()
            ?: PROBLEM_TYPES.firstOrNull { it.id == problem }?.suggestedReward?.toDouble()
            ?: 300.0
        val finalDesc = (compiledDescription ?: s.description).trim().ifBlank { null }

        val error = when {
            problem == null -> "Pick what happened first"
            price < 20 -> "Enter at least ₹20"
            loc == null -> "Location not available — enable GPS and retry"
            else -> null
        }
        if (error != null) {
            _state.update { it.copy(submit = SubmitState.Error(error)) }
            return
        }

        _state.update { it.copy(submit = SubmitState.Submitting) }
        viewModelScope.launch {
            runCatching {
                jobsRepository.createJob(
                    problemType = problem!!,
                    problemDesc = finalDesc,
                    lat = loc!!.lat,
                    lng = loc.lng,
                    rewardAmount = price,
                )
            }.onSuccess { job ->
                _state.update { it.copy(submit = SubmitState.Success(job.id)) }
            }.onFailure { e ->
                _state.update {
                    it.copy(submit = SubmitState.Error(e.toUserFriendlyMessage("Could not create request. Try again.")))
                }
            }
        }
    }
}
