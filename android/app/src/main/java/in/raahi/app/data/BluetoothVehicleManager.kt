package `in`.raahi.app.data

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat

data class RememberedBluetoothVehicle(
    val deviceName: String,
    val deviceAddress: String,
    val vehicleId: String? = null,
    val savedAtMs: Long = System.currentTimeMillis(),
)

data class PairedBluetoothDeviceItem(
    val name: String,
    val address: String,
    val isLikelyCarAudio: Boolean,
    val isRememberedVehicle: Boolean,
    val isConnectedNow: Boolean,
)

/**
 * Manages first-time car Bluetooth pairing/identification, remembered vehicle devices,
 * active connection detection, and Android battery optimization checks.
 */
object BluetoothVehicleManager {

    private const val PREFS = "raahi_bluetooth_vehicles"
    private const val KEY_DEVICE_NAME = "bt_vehicle_name"
    private const val KEY_DEVICE_ADDRESS = "bt_vehicle_address"
    private const val KEY_VEHICLE_ID = "bt_vehicle_id"
    private const val KEY_SAVED_AT = "bt_saved_at"
    private const val KEY_IGNORED_ADDRESSES = "bt_ignored_addresses"
    private const val KEY_CONNECTED_ADDRESS = "bt_currently_connected_address"
    private const val KEY_CONNECTED_NAME = "bt_currently_connected_name"
    const val EVENT_BLUETOOTH_VEHICLE_CHANGED = "in.raahi.app.bluetooth.VEHICLE_CHANGED"

    private val CAR_AUDIO_KEYWORDS = listOf(
        "car", "auto", "maruti", "suzuki", "smartplay", "hyundai", "creta", "verna", "i20", "venue",
        "tata", "nexon", "harrier", "safari", "punch", "altroz", "tiago", "mahindra", "xuv", "thar",
        "scorpio", "bolero", "kia", "seltos", "sonet", "carens", "honda", "city", "amaze", "elevate",
        "toyota", "innova", "fortuner", "hyryder", "glanza", "skoda", "volkswagen", "virtus", "taigun",
        "mg", "hector", "renault", "nissan", "jeep", "bmw", "mercedes", "audi", "sync", "uconnect",
        "harman", "pioneer", "kenwood", "alpine", "sony", "jbl", "handsfree", "infotainment", "mycar",
        "carbt", "car_bt", "car-audio", "caraudio", "bt_car", "btcar"
    )

    fun hasBluetoothPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun getRememberedVehicle(context: Context): RememberedBluetoothVehicle? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val address = prefs.getString(KEY_DEVICE_ADDRESS, null)?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val name = prefs.getString(KEY_DEVICE_NAME, null)?.trim()?.takeIf { it.isNotBlank() } ?: "My Car Bluetooth"
        val vehicleId = prefs.getString(KEY_VEHICLE_ID, null)
        val savedAt = prefs.getLong(KEY_SAVED_AT, 0L)
        return RememberedBluetoothVehicle(
            deviceName = name,
            deviceAddress = address,
            vehicleId = vehicleId,
            savedAtMs = savedAt,
        )
    }

    fun rememberVehicleDevice(
        context: Context,
        deviceName: String,
        deviceAddress: String,
        vehicleId: String? = null,
    ) {
        val cleanName = deviceName.trim().ifBlank { "My Car Bluetooth" }
        val cleanAddress = deviceAddress.trim().uppercase()
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val ignored = prefs.getStringSet(KEY_IGNORED_ADDRESSES, emptySet())?.toMutableSet() ?: mutableSetOf()
        ignored.remove(cleanAddress)
        prefs.edit()
            .putString(KEY_DEVICE_NAME, cleanName)
            .putString(KEY_DEVICE_ADDRESS, cleanAddress)
            .putString(KEY_VEHICLE_ID, vehicleId)
            .putLong(KEY_SAVED_AT, System.currentTimeMillis())
            .putStringSet(KEY_IGNORED_ADDRESSES, ignored)
            .apply()

        context.sendBroadcast(Intent(EVENT_BLUETOOTH_VEHICLE_CHANGED).setPackage(context.packageName))
    }

    fun forgetVehicleDevice(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove(KEY_DEVICE_NAME)
            .remove(KEY_DEVICE_ADDRESS)
            .remove(KEY_VEHICLE_ID)
            .remove(KEY_SAVED_AT)
            .apply()
        context.sendBroadcast(Intent(EVENT_BLUETOOTH_VEHICLE_CHANGED).setPackage(context.packageName))
    }

    fun ignoreDeviceAddress(context: Context, address: String) {
        val cleanAddress = address.trim().uppercase()
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val ignored = prefs.getStringSet(KEY_IGNORED_ADDRESSES, emptySet())?.toMutableSet() ?: mutableSetOf()
        ignored.add(cleanAddress)
        prefs.edit().putStringSet(KEY_IGNORED_ADDRESSES, ignored).apply()
    }

    fun isIgnoredAddress(context: Context, address: String?): Boolean {
        if (address.isNullOrBlank()) return false
        val ignored = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_IGNORED_ADDRESSES, emptySet()) ?: emptySet()
        return address.trim().uppercase() in ignored
    }

    fun isRememberedAddress(context: Context, address: String?): Boolean {
        if (address.isNullOrBlank()) return false
        val saved = getRememberedVehicle(context) ?: return false
        return saved.deviceAddress.equals(address.trim(), ignoreCase = true)
    }

    fun setCurrentlyConnectedDevice(context: Context, address: String?, name: String?) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        if (address.isNullOrBlank()) {
            prefs.remove(KEY_CONNECTED_ADDRESS).remove(KEY_CONNECTED_NAME)
        } else {
            prefs.putString(KEY_CONNECTED_ADDRESS, address.trim().uppercase())
                .putString(KEY_CONNECTED_NAME, name?.trim())
        }
        prefs.apply()
    }

    fun isLikelyCarAudio(name: String?, bluetoothClass: BluetoothClass?): Boolean {
        val cleanName = name?.trim().orEmpty().lowercase()
        if (CAR_AUDIO_KEYWORDS.any { cleanName.contains(it) }) return true
        val major = bluetoothClass?.majorDeviceClass
        return major == BluetoothClass.Device.Major.AUDIO_VIDEO
    }

    @SuppressLint("MissingPermission")
    fun isDeviceConnectedReflective(device: BluetoothDevice): Boolean {
        return runCatching {
            val method = device.javaClass.getMethod("isConnected")
            method.invoke(device) as? Boolean ?: false
        }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    fun isRememberedVehicleConnectedNow(context: Context): Boolean {
        val remembered = getRememberedVehicle(context) ?: return false
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cachedConnected = prefs.getString(KEY_CONNECTED_ADDRESS, null)
        if (cachedConnected != null && cachedConnected.equals(remembered.deviceAddress, ignoreCase = true)) {
            return true
        }
        if (!hasBluetoothPermission(context)) return false
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager ?: return false
        val adapter: BluetoothAdapter = manager.adapter ?: return false
        if (!adapter.isEnabled) return false

        val bonded = runCatching { adapter.bondedDevices }.getOrNull().orEmpty()
        val match = bonded.firstOrNull { it.address.equals(remembered.deviceAddress, ignoreCase = true) }
            ?: return false
        return isDeviceConnectedReflective(match)
    }

    @SuppressLint("MissingPermission")
    fun getPairedDevices(context: Context): List<PairedBluetoothDeviceItem> {
        if (!hasBluetoothPermission(context)) return emptyList()
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager ?: return emptyList()
        val adapter = manager.adapter ?: return emptyList()
        val rememberedAddress = getRememberedVehicle(context)?.deviceAddress
        val cachedConnected = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_CONNECTED_ADDRESS, null)

        val audioProfileConnected = runCatching {
            adapter.getProfileConnectionState(BluetoothProfile.A2DP) == BluetoothProfile.STATE_CONNECTED ||
                adapter.getProfileConnectionState(BluetoothProfile.HEADSET) == BluetoothProfile.STATE_CONNECTED
        }.getOrDefault(false)

        return runCatching {
            adapter.bondedDevices.orEmpty().map { device ->
                val name = runCatching { device.name }.getOrNull()?.takeIf { it.isNotBlank() } ?: device.address
                val addr = device.address.uppercase()
                val connected = isDeviceConnectedReflective(device) ||
                    (audioProfileConnected && cachedConnected.equals(addr, ignoreCase = true))
                PairedBluetoothDeviceItem(
                    name = name,
                    address = addr,
                    isLikelyCarAudio = isLikelyCarAudio(name, runCatching { device.bluetoothClass }.getOrNull()),
                    isRememberedVehicle = rememberedAddress.equals(addr, ignoreCase = true),
                    isConnectedNow = connected,
                )
            }.sortedWith(
                compareByDescending<PairedBluetoothDeviceItem> { it.isRememberedVehicle }
                    .thenByDescending { it.isConnectedNow }
                    .thenByDescending { it.isLikelyCarAudio }
                    .thenBy { it.name.lowercase() }
            )
        }.getOrDefault(emptyList())
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun openBluetoothSettings(context: Context) {
        val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun requestIgnoreBatteryOptimizations(context: Context) {
        val directIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val openedDirect = runCatching {
            context.startActivity(directIntent)
            true
        }.getOrDefault(false)
        if (!openedDirect) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        }
    }
}
