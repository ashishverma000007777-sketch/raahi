package `in`.raahi.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import `in`.raahi.app.data.OfflineDriveSyncManager
import `in`.raahi.app.data.VehicleRepository
import `in`.raahi.app.push.RaahiNotifications
import javax.inject.Inject

@HiltAndroidApp
class RaahiApp : Application() {
    @Inject lateinit var vehicleRepository: VehicleRepository

    override fun onCreate() {
        super.onCreate()
        // Must exist before the first FCM message arrives — notification channels are
        // mandatory on API 26+, which is this app's exact minSdk, so there's no legacy
        // pre-channel code path to fall back to.
        runCatching { RaahiNotifications.createChannel(this) }
        runCatching { `in`.raahi.app.data.AutoDriveCoordinator.ensureMonitoringActive(this, fromForeground = false) }
        runCatching { OfflineDriveSyncManager.registerNetworkAutoSync(this, vehicleRepository) }
        runCatching { `in`.raahi.app.ui.theme.ThemeManager.init(this) }
    }
}
