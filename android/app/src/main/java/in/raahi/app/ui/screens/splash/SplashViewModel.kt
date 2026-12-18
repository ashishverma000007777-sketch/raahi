package `in`.raahi.app.ui.screens.splash

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import `in`.raahi.app.data.AutoDriveCoordinator
import `in`.raahi.app.data.BluetoothVehicleManager
import `in`.raahi.app.data.OfflineDriveSyncManager
import `in`.raahi.app.data.TokenManager
import `in`.raahi.app.data.VehicleRepository
import `in`.raahi.app.push.RaahiNotifications
import `in`.raahi.app.ui.theme.ThemeManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

data class SplashUiState(
    val progress: Float = 0.08f,
    val statusText: String = "Starting Raahi...",
    val isComplete: Boolean = false,
)

@HiltViewModel
class SplashViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val tokenManager: TokenManager,
    private val vehicleRepository: VehicleRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SplashUiState())
    val uiState: StateFlow<SplashUiState> = _uiState.asStateFlow()

    @Volatile
    private var started = false

    fun runBootstrap() {
        if (started) return
        started = true

        viewModelScope.launch {
            // 1. Core local platform setup (theme, notification channels)
            _uiState.value = SplashUiState(progress = 0.25f, statusText = "Preparing services...")
            withContext(Dispatchers.IO) {
                runCatching { ThemeManager.init(context) }
                runCatching { RaahiNotifications.createChannel(context) }
                runCatching { AutoDriveCoordinator.ensureNotificationChannels(context) }
            }

            // 2. Secure session lookup
            _uiState.value = SplashUiState(progress = 0.50f, statusText = "Checking session...")
            val token = withContext(Dispatchers.IO) { tokenManager.getToken() }
            val authenticated = !token.isNullOrBlank()

            // 3. Authenticated user preload (bounded by short timeout so offline start is instant)
            if (authenticated) {
                _uiState.value = SplashUiState(progress = 0.72f, statusText = "Loading your garage...")
                withContext(Dispatchers.IO) {
                    withTimeoutOrNull(1400L) {
                        val vehiclesJob = async { runCatching { vehicleRepository.allVehicles() } }
                        val syncJob = async { runCatching { OfflineDriveSyncManager.flushPending(context, vehicleRepository) } }
                        val btJob = async { runCatching { BluetoothVehicleManager.isRememberedVehicleConnectedNow(context) } }
                        vehiclesJob.await()
                        syncJob.await()
                        btJob.await()
                    }
                }
            }

            // 4. Arm auto-drive & Bluetooth monitoring
            _uiState.value = SplashUiState(progress = 0.92f, statusText = "Configuring drive monitor...")
            withContext(Dispatchers.Default) {
                runCatching { AutoDriveCoordinator.ensureMonitoringActive(context, fromForeground = true) }
            }

            _uiState.value = SplashUiState(progress = 1.0f, statusText = "Ready", isComplete = true)
        }
    }
}
