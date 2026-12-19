package `in`.raahi.app.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import `in`.raahi.app.network.RecordVehicleDriveRequest
import `in`.raahi.app.network.VehicleDriveLogDto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.util.concurrent.atomic.AtomicBoolean

data class PendingDriveRecord(
    val clientTripId: String,
    val detectionSource: String,
    val bluetoothDeviceName: String?,
    val startedAtIso: String,
    val endedAtIso: String,
    val distanceKm: Double,
    val startOdometerKm: Int?,
    val endOdometerKm: Int?,
    val maxSpeedKmh: Double? = null,
    val avgSpeedKmh: Double? = null,
    val synced: Boolean = false,
)

/**
 * Offline-first queue and deduplication store for automatically recorded drives.
 * - Prevents duplicate trip entries via clientTripId (pending + synced ring buffer).
 * - Immediately reflects driven distance locally in vehicle usage history and cached odometer.
 * - Automatically flushes pending records to backend as soon as internet returns.
 */
object OfflineDriveSyncManager {

    private const val TAG = "RaahiDriveSync"
    private const val PREFS = "raahi_offline_drive_queue"
    private const val KEY_PENDING = "pending_drives_json"
    private const val KEY_HISTORY = "local_drives_history_json"
    private const val KEY_SYNCED_IDS = "synced_client_trip_ids_json"
    private const val MAX_HISTORY = 50
    private const val MAX_SYNCED_IDS = 200

    private val gson = Gson()
    private val syncMutex = Mutex()
    private val networkCallbackRegistered = AtomicBoolean(false)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun enqueueCompletedDrive(
        context: Context,
        record: PendingDriveRecord,
        vehicleRepository: VehicleRepository? = null,
    ): Boolean {
        if (record.clientTripId.isBlank() || record.distanceKm < 0.05) {
            return false
        }
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        // Duplicate avoidance check against both synced IDs and pending queue
        val syncedIds = loadStringList(prefs.getString(KEY_SYNCED_IDS, null))
        if (record.clientTripId in syncedIds) {
            Log.d(TAG, "Skipping duplicate trip ${record.clientTripId}: already synced")
            return false
        }

        val pending = loadPendingList(prefs.getString(KEY_PENDING, null)).toMutableList()
        if (pending.any { it.clientTripId == record.clientTripId }) {
            Log.d(TAG, "Skipping duplicate trip ${record.clientTripId}: already queued")
            return false
        }

        pending.add(record)

        // Also update local drive history immediately so UI works offline
        val history = loadPendingList(prefs.getString(KEY_HISTORY, null)).toMutableList()
        if (history.none { it.clientTripId == record.clientTripId }) {
            history.add(0, record.copy(synced = false))
            if (history.size > MAX_HISTORY) {
                history.subList(MAX_HISTORY, history.size).clear()
            }
        }

        prefs.edit()
            .putString(KEY_PENDING, gson.toJson(pending))
            .putString(KEY_HISTORY, gson.toJson(history))
            .apply()

        record.endOdometerKm?.let { targetOdo ->
            vehicleRepository?.updateCachedActiveOdometerLocally(targetOdo)
        }

        Log.i(TAG, "Queued drive ${record.clientTripId} (${record.distanceKm} km, source=${record.detectionSource})")
        return true
    }

    fun getPendingDrives(context: Context): List<PendingDriveRecord> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_PENDING, null)
        return loadPendingList(raw)
    }

    fun getLocalDriveHistory(context: Context): List<PendingDriveRecord> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_HISTORY, null)
        return loadPendingList(raw)
    }

    fun isNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun registerNetworkAutoSync(context: Context, vehicleRepository: VehicleRepository) {
        if (!networkCallbackRegistered.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        runCatching {
            cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    scope.launch {
                        flushPending(appContext, vehicleRepository)
                    }
                }
            })
        }.onFailure { e ->
            networkCallbackRegistered.set(false)
            Log.w(TAG, "Could not register network callback: ${e.message}")
        }
    }

    suspend fun flushPending(
        context: Context,
        vehicleRepository: VehicleRepository,
    ): Int = syncMutex.withLock {
        if (!isNetworkAvailable(context)) return@withLock 0
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val pending = loadPendingList(prefs.getString(KEY_PENDING, null))
        if (pending.isEmpty()) return@withLock 0

        val remaining = mutableListOf<PendingDriveRecord>()
        val syncedIds = loadStringList(prefs.getString(KEY_SYNCED_IDS, null)).toMutableList()
        val history = loadPendingList(prefs.getString(KEY_HISTORY, null)).toMutableList()
        var syncedCount = 0

        for (item in pending) {
            val result = runCatching {
                vehicleRepository.recordVehicleDrive(
                    RecordVehicleDriveRequest(
                        clientTripId = item.clientTripId,
                        detectionSource = item.detectionSource,
                        bluetoothDeviceName = item.bluetoothDeviceName,
                        startedAt = item.startedAtIso,
                        endedAt = item.endedAtIso,
                        distanceKm = item.distanceKm,
                        startOdometerKm = item.startOdometerKm,
                        endOdometerKm = item.endOdometerKm,
                        maxSpeedKmh = item.maxSpeedKmh,
                        avgSpeedKmh = item.avgSpeedKmh,
                    )
                )
            }
            if (result.isSuccess) {
                syncedCount++
                if (item.clientTripId !in syncedIds) {
                    syncedIds.add(item.clientTripId)
                }
                val hIdx = history.indexOfFirst { it.clientTripId == item.clientTripId }
                if (hIdx >= 0) {
                    history[hIdx] = history[hIdx].copy(synced = true)
                }
                result.getOrNull()?.currentVehicleOdometerKm?.let { serverOdo ->
                    vehicleRepository.updateCachedActiveOdometerLocally(serverOdo)
                    AutoDriveCoordinator.checkAndNotifyServiceReminder(context, serverOdo)
                }
            } else {
                Log.w(TAG, "Deferred sync for ${item.clientTripId}: ${result.exceptionOrNull()?.message}")
                remaining.add(item)
            }
        }

        if (syncedIds.size > MAX_SYNCED_IDS) {
            syncedIds.subList(0, syncedIds.size - MAX_SYNCED_IDS).clear()
        }

        prefs.edit()
            .putString(KEY_PENDING, gson.toJson(remaining))
            .putString(KEY_HISTORY, gson.toJson(history))
            .putString(KEY_SYNCED_IDS, gson.toJson(syncedIds))
            .apply()

        syncedCount
    }

    fun buildDriveRecord(
        sessionId: String,
        detectionSource: String,
        bluetoothDeviceName: String?,
        startedAtMs: Long,
        endedAtMs: Long,
        distanceKm: Double,
        startOdometerKm: Int?,
        maxSpeedMps: Float,
    ): PendingDriveRecord {
        val safeStart = if (startedAtMs > 0L) startedAtMs else endedAtMs
        val durationSec = ((endedAtMs - safeStart).coerceAtLeast(1000L)) / 1000.0
        val avgSpeedKmh = if (distanceKm > 0.0) ((distanceKm / (durationSec / 3600.0))).coerceIn(0.0, 220.0) else 0.0
        val roundedKm = kotlin.math.round(distanceKm * 100.0) / 100.0
        val endOdo = startOdometerKm?.let { it + kotlin.math.round(roundedKm).toInt() }
        return PendingDriveRecord(
            clientTripId = sessionId,
            detectionSource = detectionSource,
            bluetoothDeviceName = bluetoothDeviceName,
            startedAtIso = Instant.ofEpochMilli(safeStart).toString(),
            endedAtIso = Instant.ofEpochMilli(endedAtMs).toString(),
            distanceKm = roundedKm,
            startOdometerKm = startOdometerKm,
            endOdometerKm = endOdo,
            maxSpeedKmh = kotlin.math.round((maxSpeedMps * 3.6f) * 10.0) / 10.0,
            avgSpeedKmh = kotlin.math.round(avgSpeedKmh * 10.0) / 10.0,
            synced = false,
        )
    }

    fun toMergedDisplayList(
        remoteDrives: List<VehicleDriveLogDto>,
        localHistory: List<PendingDriveRecord>,
    ): List<Pair<VehicleDriveLogDto, Boolean>> {
        val remoteIds = remoteDrives.map { it.clientTripId }.toSet()
        val pendingOnly = localHistory
            .filter { it.clientTripId !in remoteIds }
            .map { local ->
                VehicleDriveLogDto(
                    clientTripId = local.clientTripId,
                    detectionSource = local.detectionSource,
                    bluetoothDeviceName = local.bluetoothDeviceName,
                    startedAt = local.startedAtIso,
                    endedAt = local.endedAtIso,
                    distanceKm = local.distanceKm,
                    startOdometerKm = local.startOdometerKm,
                    endOdometerKm = local.endOdometerKm,
                    maxSpeedKmh = local.maxSpeedKmh,
                    avgSpeedKmh = local.avgSpeedKmh,
                    deduplicated = false,
                ) to local.synced
            }
        val syncedRemote = remoteDrives.map { it to true }
        return (pendingOnly + syncedRemote).sortedByDescending { it.first.startedAt }
    }

    private fun loadPendingList(raw: String?): List<PendingDriveRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val type = object : TypeToken<List<PendingDriveRecord>>() {}.type
            gson.fromJson<List<PendingDriveRecord>>(raw, type) ?: emptyList()
        }.getOrDefault(emptyList())
    }

    private fun loadStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val type = object : TypeToken<List<String>>() {}.type
            gson.fromJson<List<String>>(raw, type) ?: emptyList()
        }.getOrDefault(emptyList())
    }
}
