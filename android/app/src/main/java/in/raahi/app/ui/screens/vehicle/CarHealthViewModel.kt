package `in`.raahi.app.ui.screens.vehicle

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import `in`.raahi.app.data.AuthRepository
import `in`.raahi.app.data.AutoDriveCoordinator
import `in`.raahi.app.data.OfflineDriveSyncManager
import `in`.raahi.app.data.VehicleRepository
import `in`.raahi.app.network.CarHealthDto
import `in`.raahi.app.network.VehicleDriveLogDto
import `in`.raahi.app.network.VehicleDto
import `in`.raahi.app.network.toUserFriendlyMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class CarHealthUiState {
    data object Loading : CarHealthUiState()
    /** vehicle == null means "Set up your car" hasn't been completed yet — a real, expected
     * state (backend 404), not an error. */
    data class Loaded(
        val vehicle: VehicleDto?,
        val health: CarHealthDto?,
        val drives: List<Pair<VehicleDriveLogDto, Boolean>> = emptyList(),
    ) : CarHealthUiState()
    data class Error(val message: String) : CarHealthUiState()
}

@HiltViewModel
class CarHealthViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: VehicleRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<CarHealthUiState>(CarHealthUiState.Loading)
    val state: StateFlow<CarHealthUiState> = _state.asStateFlow()

    private val _odometerUpdateError = MutableStateFlow<String?>(null)
    val odometerUpdateError: StateFlow<String?> = _odometerUpdateError.asStateFlow()

    init { load() }

    fun load() {
        _state.value = CarHealthUiState.Loading
        viewModelScope.launch {
            if (!authRepository.hasAuthToken()) {
                _state.value = CarHealthUiState.Loaded(
                    vehicle = null,
                    health = null,
                )
                return@launch
            }

            runCatching {
                runCatching { OfflineDriveSyncManager.flushPending(context, repository) }
                val vehicle = repository.myVehicle()
                if (vehicle != null) {
                    AutoDriveCoordinator.ensureServiceReminderBaselineIfUnset(context, vehicle.odometerKm)
                    AutoDriveCoordinator.checkAndNotifyServiceReminder(context, vehicle.odometerKm)
                    `in`.raahi.app.data.DigitalGloveboxStore.syncFromVehicle(context, vehicle)
                    `in`.raahi.app.widget.RaahiWidgetUpdater.refreshAll(context)
                }
                val health = if (vehicle != null) repository.carHealth() else null
                val remoteDrives = if (vehicle != null) runCatching { repository.vehicleDrives() }.getOrDefault(emptyList()) else emptyList()
                val localDrives = OfflineDriveSyncManager.getLocalDriveHistory(context)
                val mergedDrives = OfflineDriveSyncManager.toMergedDisplayList(remoteDrives, localDrives)
                CarHealthUiState.Loaded(vehicle, health, mergedDrives)
            }.onSuccess { _state.value = it }
                .onFailure { e -> _state.value = CarHealthUiState.Error(e.toUserFriendlyMessage("Vehicle details unavailable. Check your internet connection.")) }
        }
    }

    fun updateOdometer(odometerKm: Int, onSuccess: () -> Unit) {
        _odometerUpdateError.value = null
        viewModelScope.launch {
            runCatching { repository.updateOdometer(odometerKm) }
                .onSuccess {
                    AutoDriveCoordinator.setServiceReminderBaseline(context, odometerKm)
                    onSuccess()
                    load()
                }
                .onFailure { e -> _odometerUpdateError.value = e.toUserFriendlyMessage("Could not update odometer. Check your connection.") }
        }
    }

    fun clearOdometerError() { _odometerUpdateError.value = null }
}
