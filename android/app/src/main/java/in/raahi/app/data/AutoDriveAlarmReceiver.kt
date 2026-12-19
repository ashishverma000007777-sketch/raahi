package `in`.raahi.app.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat

/**
 * Wakeup receiver invoked by AlarmManager when the 15-minute continuous standstill rule expires.
 * Forwards the event to [DrivingTrackingService] with the active session ID.
 */
class AutoDriveAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            AutoDriveCoordinator.ACTION_WATCHDOG_CHECK -> {
                Log.d("RaahiDriving", "AutoDriveAlarmReceiver watchdog check; ensuring monitor & sync active")
                AutoDriveCoordinator.ensureMonitoringActive(context, fromForeground = false)
                return
            }
            DrivingTrackingService.ACTION_DISMISS_PROMPT -> {
                val detectionId = intent.getStringExtra("detection_id")
                Log.i("RaahiDriving", "AutoDriveAlarmReceiver dismissing driving prompt: $detectionId")
                AutoDriveCoordinator.dismissBackgroundPrompt(context, detectionId)
                return
            }
            AutoDriveCoordinator.ACTION_REMEMBER_BLUETOOTH -> {
                val name = intent.getStringExtra("device_name") ?: "My Car Bluetooth"
                val address = intent.getStringExtra("device_address") ?: return
                BluetoothVehicleManager.rememberVehicleDevice(context, name, address)
                context.getSystemService(android.app.NotificationManager::class.java)
                    ?.cancel(AutoDriveCoordinator.BT_PROMPT_NOTIFICATION_ID)
                DrivingTrackingService.sendCommand(
                    context = context,
                    action = DrivingTrackingService.ACTION_BLUETOOTH_CONNECTED,
                    extraDeviceName = name,
                    extraDeviceAddress = address,
                )
                return
            }
            AutoDriveCoordinator.ACTION_IGNORE_BLUETOOTH -> {
                val address = intent.getStringExtra("device_address")
                if (!address.isNullOrBlank()) {
                    BluetoothVehicleManager.ignoreDeviceAddress(context, address)
                }
                context.getSystemService(android.app.NotificationManager::class.java)
                    ?.cancel(AutoDriveCoordinator.BT_PROMPT_NOTIFICATION_ID)
                return
            }
        }

        val sessionId = intent?.getStringExtra("session_id")
        Log.i("RaahiDriving", "AutoDriveAlarmReceiver triggered for session: $sessionId")
        if (sessionId.isNullOrBlank()) return

        val serviceIntent = Intent(context, DrivingTrackingService::class.java).apply {
            action = DrivingTrackingService.ACTION_AUTO_COMPLETE_15MIN
            putExtra("session_id", sessionId)
        }
        try {
            ContextCompat.startForegroundService(context, serviceIntent)
        } catch (e: Exception) {
            Log.e("RaahiDriving", "Failed to start service from 15-min alarm receiver", e)
        }
    }
}
