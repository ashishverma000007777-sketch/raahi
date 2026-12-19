package `in`.raahi.app.ui.screens.vehicle

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import `in`.raahi.app.data.AutoDriveCoordinator
import `in`.raahi.app.data.VehicleRepository
import `in`.raahi.app.data.AuthRepository
import `in`.raahi.app.network.UpsertVehicleRequest
import `in`.raahi.app.network.VehicleDto
import `in`.raahi.app.network.toUserFriendlyMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class VehicleSetupState {
    data object Editing : VehicleSetupState()
    data object Saving : VehicleSetupState()
    data object Saved : VehicleSetupState()
    data class Error(val message: String) : VehicleSetupState()
}

@HiltViewModel
class VehicleSetupViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: VehicleRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<VehicleSetupState>(VehicleSetupState.Editing)
    val state: StateFlow<VehicleSetupState> = _state.asStateFlow()

    // Populated when this screen is opened to edit an existing vehicle, so the form starts
    // with real values instead of blank fields (same reasoning as ProfileSetupViewModel's
    // prefill — a blank optional field submitted as-is would overwrite real data with null).
    private val _prefill = MutableStateFlow<VehicleDto?>(null)
    val prefill: StateFlow<VehicleDto?> = _prefill.asStateFlow()

    fun loadForEdit(vehicleId: String? = null) {
        if (!authRepository.hasAuthToken()) return
        viewModelScope.launch {
            if (vehicleId != null) {
                val v = repository.getVehicleById(vehicleId) ?: runCatching { repository.myVehicle() }.getOrNull()
                _prefill.value = v
            } else {
                runCatching { repository.myVehicle() }.onSuccess { _prefill.value = it }
            }
        }
    }

    fun save(req: UpsertVehicleRequest, vehicleId: String? = null) {
        if (!authRepository.hasAuthToken()) return
        _state.value = VehicleSetupState.Saving
        viewModelScope.launch {
            runCatching {
                val saved = repository.saveVehicle(req, vehicleId)
                runCatching {
                    authRepository.updateProfile(
                        name = null,
                        vehicleType = "${req.brand} ${req.model}".trim().take(50),
                        vehicleReg = req.registrationNumber.trim().uppercase(),
                    )
                }
                saved
            }
                .onSuccess { saved ->
                    val previousOdo = _prefill.value?.odometerKm
                    if (previousOdo == null || previousOdo != req.odometerKm) {
                        AutoDriveCoordinator.setServiceReminderBaseline(context, req.odometerKm)
                    } else {
                        AutoDriveCoordinator.ensureServiceReminderBaselineIfUnset(context, saved.odometerKm)
                    }
                    _state.value = VehicleSetupState.Saved
                }
                .onFailure { e -> _state.value = VehicleSetupState.Error(e.toUserFriendlyMessage("Could not save your vehicle.")) }
        }
    }

    fun resetError() {
        if (_state.value is VehicleSetupState.Error) _state.value = VehicleSetupState.Editing
    }
}
