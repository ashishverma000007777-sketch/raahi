package `in`.raahi.app.data

import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log

/**
 * Listens for Bluetooth Classic ACL & Audio/Handsfree profile connection events.
 * - Remembered vehicle Bluetooth connected -> wakes DrivingTrackingService to combine BT + GPS + Speed.
 * - Remembered vehicle Bluetooth disconnected -> signals DrivingTrackingService for clean end-of-trip grace check.
 * - Unknown car-like Bluetooth connected for the first time -> offers quick identification prompt.
 */
class BluetoothVehicleReceiver : BroadcastReceiver() {

    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }

        val isConnectedEvent = when (action) {
            BluetoothDevice.ACTION_ACL_CONNECTED -> true
            BluetoothDevice.ACTION_ACL_DISCONNECTED -> false
            BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED,
            BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED -> {
                val state = intent.getIntExtra(BluetoothProfile.EXTRA_STATE, -1)
                when (state) {
                    BluetoothProfile.STATE_CONNECTED -> true
                    BluetoothProfile.STATE_DISCONNECTED -> false
                    else -> return
                }
            }
            else -> return
        }

        if (device == null) return
        val address = device.address ?: return
        val deviceName = if (BluetoothVehicleManager.hasBluetoothPermission(context)) {
            runCatching { device.name }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Bluetooth Audio"
        } else {
            "Bluetooth Audio"
        }

        if (isConnectedEvent) {
            BluetoothVehicleManager.setCurrentlyConnectedDevice(context, address, deviceName)
            if (BluetoothVehicleManager.isRememberedAddress(context, address)) {
                Log.i("RaahiDriving", "Remembered vehicle Bluetooth connected: $deviceName ($address)")
                val started = DrivingTrackingService.sendCommand(
                    context = context,
                    action = DrivingTrackingService.ACTION_BLUETOOTH_CONNECTED,
                    extraDeviceName = deviceName,
                    extraDeviceAddress = address,
                )
                if (!started) {
                    AutoDriveCoordinator.dispatchBackgroundTransitionPrompt(context)
                }
            } else {
                // First-time unknown car-like audio device identification
                val alreadyHasCar = BluetoothVehicleManager.getRememberedVehicle(context) != null
                val likelyCar = BluetoothVehicleManager.hasBluetoothPermission(context) &&
                    BluetoothVehicleManager.isLikelyCarAudio(
                        deviceName,
                        runCatching { device.bluetoothClass }.getOrNull()
                    )
                if (!alreadyHasCar && likelyCar && !BluetoothVehicleManager.isIgnoredAddress(context, address)) {
                    Log.i("RaahiDriving", "New car-like Bluetooth detected ($deviceName); posting identification prompt")
                    AutoDriveCoordinator.postBluetoothIdentificationPrompt(
                        context = context,
                        deviceName = deviceName,
                        deviceAddress = address,
                    )
                }
            }
        } else {
            if (BluetoothVehicleManager.isRememberedAddress(context, address)) {
                BluetoothVehicleManager.setCurrentlyConnectedDevice(context, null, null)
                Log.i("RaahiDriving", "Remembered vehicle Bluetooth disconnected: $deviceName ($address)")
                DrivingTrackingService.sendCommand(
                    context = context,
                    action = DrivingTrackingService.ACTION_BLUETOOTH_DISCONNECTED,
                    extraDeviceName = deviceName,
                    extraDeviceAddress = address,
                )
            }
        }
    }
}
