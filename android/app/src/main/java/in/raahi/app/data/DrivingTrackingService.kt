package `in`.raahi.app.data

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import androidx.core.app.NotificationCompat
import `in`.raahi.app.R
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class DrivingTrackingService : Service() {
    @Inject lateinit var vehicleRepository: VehicleRepository
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    companion object {
        const val ACTION_START = "in.raahi.app.driving.START"
        const val ACTION_CONFIRM = "in.raahi.app.driving.CONFIRM"
        const val ACTION_DECLINE = "in.raahi.app.driving.DECLINE"
        const val ACTION_STOP = "in.raahi.app.driving.STOP"
        const val ACTION_AUTO_COMPLETE_15MIN = "in.raahi.app.driving.AUTO_COMPLETE_15MIN"
        const val ACTION_DISMISS_PROMPT = "in.raahi.app.driving.DISMISS_PROMPT"
        const val ACTION_VEHICLE_TRANSITION_ENTER = "in.raahi.app.driving.VEHICLE_ENTER"
        const val ACTION_VEHICLE_TRANSITION_EXIT = "in.raahi.app.driving.VEHICLE_EXIT"
        const val ACTION_BLUETOOTH_CONNECTED = "in.raahi.app.driving.BT_CONNECTED"
        const val ACTION_BLUETOOTH_DISCONNECTED = "in.raahi.app.driving.BT_DISCONNECTED"
        const val EVENT_DRIVING_DETECTED = "in.raahi.app.driving.DETECTED"
        const val EVENT_DISTANCE_UPDATED = "in.raahi.app.driving.DISTANCE_UPDATED"
        const val EVENT_STATUS_CHANGED = "in.raahi.app.driving.STATUS_CHANGED"

        private const val CHANNEL_ID = AutoDriveCoordinator.TRACKING_CHANNEL_ID
        private const val ALERT_CHANNEL_ID = AutoDriveCoordinator.ALERT_CHANNEL_ID
        private const val ODOMETER_SYNC_CHANNEL_ID = AutoDriveCoordinator.ODOMETER_SYNC_CHANNEL_ID
        private const val NOTIFICATION_ID = 7401
        private const val ALERT_NOTIFICATION_ID = AutoDriveCoordinator.ALERT_NOTIFICATION_ID
        private const val SUMMARY_NOTIFICATION_ID = 7403
        private const val PREFS = AutoDriveCoordinator.PREFS
        private const val SPEED_THRESHOLD_MPS = 2.78f // >= 10 km/h (2.78 m/s)
        private const val DETECT_DURATION_MS = 15_000L // continuous for >= 15s
        private const val MIN_MOVING_SAMPLES = 3
        private const val MAX_SAMPLE_GAP_MS = 20_000L
        private const val MIN_DISPLACEMENT_METERS = 25f // 10 km/h * 15s = ~41.7m; >25m blocks indoor jitter
        private const val DETECTION_EXPIRY_MS = AutoDriveCoordinator.DETECTION_EXPIRY_MS
        private const val DECLINE_COOLDOWN_MS = 10 * 60 * 1000L // 10 minutes
        private const val STOP_COOLDOWN_MS = 60_000L
        private const val SYNC_INTERVAL_MS = 10 * 60 * 1000L
        private const val STOP_AUTO_COMPLETE_THRESHOLD_MS = 15 * 60 * 1000L // 15 continuous minutes

        @Volatile
        var isConfirmedDriving: Boolean = false
            internal set

        @Volatile
        var currentDriveState: AutoDriveState = AutoDriveState.MONITORING
            internal set

        /** Dispatch a service command safely from UI/receivers, escalating to foreground service when needed. */
        fun sendCommand(
            context: Context,
            action: String,
            detectionId: String? = null,
            extraDeviceName: String? = null,
            extraDeviceAddress: String? = null,
        ): Boolean {
            val intent = Intent(context, DrivingTrackingService::class.java).apply {
                this.action = action
                if (!detectionId.isNullOrBlank()) {
                    putExtra("detection_id", detectionId)
                }
                if (!extraDeviceName.isNullOrBlank()) {
                    putExtra("device_name", extraDeviceName)
                }
                if (!extraDeviceAddress.isNullOrBlank()) {
                    putExtra("device_address", extraDeviceAddress)
                }
            }
            val started = runCatching {
                ContextCompat.startForegroundService(context, intent)
                true
            }
            if (started.isSuccess) return true
            return runCatching {
                context.startService(intent)
                true
            }.getOrDefault(false)
        }

        /** Live trip distance in km for the active confirmed drive session. */
        fun getActiveTripKm(context: Context): Double {
            val prefs = context.getSharedPreferences(PREFS, MODE_PRIVATE)
            if (!prefs.getBoolean("is_driving_confirmed", false) && !isConfirmedDriving) return 0.0
            val total = prefs.getLong("confirmed_distance_m", 0L)
            val start = prefs.getLong("trip_start_distance_m", 0L)
            return (total - start).coerceAtLeast(0L) / 1000.0
        }

        /** Non-null detectionId when the service is waiting for a fresh (<2 min) user driving confirmation. */
        fun getPendingDetectionId(context: Context): String? {
            val prefs = context.getSharedPreferences(PREFS, MODE_PRIVATE)
            val stateName = prefs.getString("drive_state", null)
            if (stateName != AutoDriveState.AWAITING_USER_CONFIRMATION.name) return null

            val detectionId = prefs.getString("pending_detection_id", null)
            val detectedAt = prefs.getLong("pending_detection_at", 0L)
            val isFresh = !detectionId.isNullOrBlank() &&
                detectedAt > 0L &&
                (System.currentTimeMillis() - detectedAt) < DETECTION_EXPIRY_MS

            if (!isFresh) {
                prefs.edit()
                    .putString("drive_state", AutoDriveState.MONITORING.name)
                    .remove("pending_detection_id")
                    .remove("pending_detection_at")
                    .apply()
                return null
            }
            return detectionId
        }
    }

    private val fused by lazy { LocationServices.getFusedLocationProviderClient(this) }
    private var callback: LocationCallback? = null
    private var lastFix: Location? = null
    private var movingOriginFix: Location? = null
    private var movingOriginAt: Long = 0L
    private var distanceSinceLastFix = 0f
    private var lastSyncAt = 0L
    private var lastNotifUpdateAt = 0L
    private var lastNotifDistanceM = -1L
    private var syncInProgress = false
    private var vehicleLockInProgress = false
    private var trackingPaused = false
    private var lowSpeedSince = 0L
    private var maxTripSpeedMps = 0f
    private var highAccuracyModeActive: Boolean? = null
    private var isForegroundStarted = false
    private var alertSoundJob: Job? = null
    private var alertMediaPlayer: MediaPlayer? = null
    private var alertRingtone: Ringtone? = null
    private var alertVibrator: Vibrator? = null
    private var periodicCheckJob: Job? = null

    internal val stateMachine = AutoDriveStateMachine(
        clock = { System.currentTimeMillis() },
        speedThresholdMps = SPEED_THRESHOLD_MPS,
        detectDurationMs = DETECT_DURATION_MS,
        declineCooldownMs = DECLINE_COOLDOWN_MS,
        stopCooldownMs = STOP_COOLDOWN_MS,
        stopAutoCompletionThresholdMs = STOP_AUTO_COMPLETE_THRESHOLD_MS,
        minMovingSamples = MIN_MOVING_SAMPLES,
        maxSampleGapMs = MAX_SAMPLE_GAP_MS,
        confirmationTimeoutMs = DETECTION_EXPIRY_MS,
        onStateChanged = { oldState, newState ->
            handleStateTransition(oldState, newState)
        },
        onPromptUser = { detectionId ->
            postDrivingAlert(detectionId)
            sendBroadcast(
                Intent(EVENT_DRIVING_DETECTED)
                    .setPackage(packageName)
                    .putExtra("detection_id", detectionId)
            )
        },
        onPromptExpired = {
            stopAlertSound()
            getSystemService(NotificationManager::class.java).cancel(ALERT_NOTIFICATION_ID)
        },
        onAutoStartTrip = { sessionId, source ->
            handleAutoStartedTrip(sessionId, source)
        },
        onTripCompleted = { sessionId, durationMs, reason ->
            Log.i("RaahiDriving", "Trip completed for session $sessionId ($reason, duration: ${durationMs / 1000}s)")
            recordCompletedTripAndSync(sessionId)
            postTripSummaryNotification()
        },
        onSchedule15MinTimer = { sessionId, delayMs ->
            schedule15MinAlarm(sessionId, delayMs)
        },
        onCancel15MinTimer = { sessionId ->
            cancel15MinAlarm(sessionId)
        }
    )

    override fun onCreate() {
        super.onCreate()
        AutoDriveCoordinator.ensureNotificationChannels(this)
        AutoDriveCoordinator.scheduleWatchdog(this)
        OfflineDriveSyncManager.registerNetworkAutoSync(this, vehicleRepository)
        restorePersistentState()
        val btConnected = BluetoothVehicleManager.isRememberedVehicleConnectedNow(this)
        stateMachine.onBluetoothConnectionChanged(btConnected)
        startPeriodicCheckLoop()
        serviceScope.launch {
            runCatching { OfflineDriveSyncManager.flushPending(this@DrivingTrackingService, vehicleRepository) }
        }
    }

    private fun restorePersistentState() {
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val persistedStateName = prefs.getString("drive_state", null)
        val persistedState = AutoDriveState.fromString(persistedStateName)
        val sessionId = prefs.getString("current_session_id", null)
        val detectionId = prefs.getString("pending_detection_id", null)
        val detectionTime = prefs.getLong("pending_detection_at", 0L)
        val tripStart = prefs.getLong("trip_started_at", 0L)
        val stationaryTime = prefs.getLong("stationary_since", 0L)
        val declineTime = prefs.getLong("declined_at", 0L)
        val stopTime = prefs.getLong("stopped_at", 0L)
        val standstillReq = prefs.getBoolean("stop_standstill_required", false)
        val hasPerm = hasLocationPermission()

        stateMachine.restore(
            persistedState = persistedState,
            sessionId = sessionId,
            detectionId = detectionId,
            tripStart = tripStart,
            stationaryTime = stationaryTime,
            declineTime = declineTime,
            stopTime = stopTime,
            standstillReq = standstillReq,
            hasPermission = hasPerm,
            detectionTime = detectionTime,
        )

        if (stateMachine.state != AutoDriveState.AWAITING_USER_CONFIRMATION && persistedState == AutoDriveState.AWAITING_USER_CONFIRMATION) {
            prefs.edit()
                .putString("drive_state", stateMachine.state.name)
                .remove("pending_detection_id")
                .remove("pending_detection_at")
                .apply()
            getSystemService(NotificationManager::class.java).cancel(ALERT_NOTIFICATION_ID)
        }

        currentDriveState = stateMachine.state
        isConfirmedDriving = stateMachine.state == AutoDriveState.ACTIVE_DRIVE ||
            stateMachine.state == AutoDriveState.STOPPED_PENDING_COMPLETION
    }

    private fun startPeriodicCheckLoop() {
        periodicCheckJob?.cancel()
        periodicCheckJob = serviceScope.launch(Dispatchers.Main.immediate) {
            while (true) {
                delay(15_000L)
                checkStationaryTimeoutInScope()
            }
        }
    }

    private fun checkStationaryTimeoutInScope() {
        val st = stateMachine.state
        if (st != AutoDriveState.AWAITING_USER_CONFIRMATION &&
            st != AutoDriveState.ACTIVE_DRIVE &&
            st != AutoDriveState.STOPPED_PENDING_COMPLETION
        ) {
            return
        }
        if (st == AutoDriveState.AWAITING_USER_CONFIRMATION) {
            if (stateMachine.checkConfirmationTimeout()) {
                Log.i("RaahiDriving", "Expired unanswered driving confirmation prompt")
            }
        }
        stateMachine.checkTripCompletionTimeouts()
    }

    private fun handleStateTransition(oldState: AutoDriveState, newState: AutoDriveState) {
        if (oldState == AutoDriveState.AWAITING_USER_CONFIRMATION && newState != AutoDriveState.AWAITING_USER_CONFIRMATION) {
            stopAlertSound()
            getSystemService(NotificationManager::class.java).cancel(ALERT_NOTIFICATION_ID)
        }
        currentDriveState = newState
        val isConfirmed = newState == AutoDriveState.ACTIVE_DRIVE || newState == AutoDriveState.STOPPED_PENDING_COMPLETION
        isConfirmedDriving = isConfirmed

        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE).edit()
            .putString("drive_state", newState.name)
            .putBoolean("is_driving_confirmed", isConfirmed)
            .putBoolean("is_service_running", newState != AutoDriveState.PERMISSION_REQUIRED)
            .putLong("declined_at", stateMachine.declinedAt)
            .putLong("stopped_at", stateMachine.stoppedAt)
            .putBoolean("stop_standstill_required", stateMachine.stopStandstillRequired)
            .putLong("stationary_since", stateMachine.stationarySince)

        if (stateMachine.currentSessionId != null) {
            prefs.putString("current_session_id", stateMachine.currentSessionId)
        } else {
            prefs.remove("current_session_id")
        }

        if (stateMachine.currentDetectionId != null && newState == AutoDriveState.AWAITING_USER_CONFIRMATION) {
            prefs.putString("pending_detection_id", stateMachine.currentDetectionId)
            prefs.putLong(
                "pending_detection_at",
                stateMachine.promptDispatchedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
            )
        } else {
            prefs.remove("pending_detection_id")
            prefs.remove("pending_detection_at")
        }

        prefs.apply()

        if (callback != null) {
            val wantHighAccuracy = isConfirmed || stateMachine.isCarBluetoothConnected || newState == AutoDriveState.AWAITING_USER_CONFIRMATION
            if (highAccuracyModeActive != wantHighAccuracy) {
                beginLocationUpdates()
            }
        }

        updateForegroundNotification()
        sendBroadcast(Intent(EVENT_STATUS_CHANGED).setPackage(packageName))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopAlertSound()
                getSystemService(NotificationManager::class.java).cancel(ALERT_NOTIFICATION_ID)
                val currentSpeed = lastFix?.let { if (it.hasSpeed()) it.speed else 0f } ?: 0f
                stateMachine.stopDrive(currentSpeed)

                // Clear GPS accumulation for next trip
                distanceSinceLastFix = 0f
                lastFix = null
                movingOriginFix = null
                movingOriginAt = 0L
                trackingPaused = false
                lowSpeedSince = 0L

                // Service remains running to continue auto detection for subsequent drives!
                ensureForegroundOrUpdate()
                sendBroadcast(Intent(EVENT_STATUS_CHANGED).setPackage(packageName))
                return START_STICKY
            }

            ACTION_DECLINE -> {
                stopAlertSound()
                getSystemService(NotificationManager::class.java).cancel(ALERT_NOTIFICATION_ID)
                val detectionId = intent.getStringExtra("detection_id")
                stateMachine.declineDrive(detectionId)

                distanceSinceLastFix = 0f
                lastFix = null
                movingOriginFix = null
                movingOriginAt = 0L
                trackingPaused = false
                lowSpeedSince = 0L

                ensureForegroundOrUpdate()
                sendBroadcast(Intent(EVENT_STATUS_CHANGED).setPackage(packageName))
                return START_STICKY
            }

            ACTION_CONFIRM -> {
                stopAlertSound()
                getSystemService(NotificationManager::class.java).cancel(ALERT_NOTIFICATION_ID)
                if (!hasLocationPermission()) {
                    stateMachine.onPermissionStatusChanged(false)
                    getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                        .putBoolean("is_service_running", false)
                        .putBoolean("is_driving_confirmed", false)
                        .putString("drive_state", AutoDriveState.PERMISSION_REQUIRED.name)
                        .apply()
                    sendBroadcast(Intent(EVENT_STATUS_CHANGED).setPackage(packageName))
                    stopSelf()
                    return START_NOT_STICKY
                }

                stateMachine.onPermissionStatusChanged(true)
                val tripPrefs = getSharedPreferences(PREFS, MODE_PRIVATE)
                tripPrefs.edit()
                    .putBoolean("is_service_running", true)
                    .apply()
                startForegroundCompat()
                beginLocationUpdates()

                val detectionId = intent.getStringExtra("detection_id")
                val sessionId = stateMachine.confirmDrive(detectionId)

                if (sessionId != null) {
                    val baseDistanceM = tripPrefs.getLong("confirmed_distance_m", 0L)
                    tripPrefs.edit()
                        .remove("trip_vehicle_id")
                        .putLong("trip_started_at", stateMachine.tripStartedAt)
                        .putLong("trip_start_distance_m", baseDistanceM)
                        .putLong("odometer_synced_distance_m", baseDistanceM)
                        .putBoolean("trip_summary_pending", true)
                        .apply()

                    distanceSinceLastFix = 0f
                    lastFix = null
                    trackingPaused = false
                    lowSpeedSince = 0L

                    lockVehicleForSession(sessionId, stateMachine.tripStartedAt)
                }

                updateForegroundNotification()
                sendBroadcast(Intent(EVENT_STATUS_CHANGED).setPackage(packageName))
                return START_STICKY
            }

            ACTION_AUTO_COMPLETE_15MIN -> {
                ensureForegroundOrUpdate(preferConnectedDevice = true)
                val sessionId = intent.getStringExtra("session_id")
                Log.i("RaahiDriving", "ACTION_AUTO_COMPLETE_15MIN received for session: $sessionId")
                if (!sessionId.isNullOrBlank()) {
                    stateMachine.on15MinTimeout(sessionId)
                }
                return START_STICKY
            }

            ACTION_VEHICLE_TRANSITION_ENTER -> {
                if (!hasLocationPermission()) {
                    AutoDriveCoordinator.dispatchBackgroundTransitionPrompt(this)
                    stopSelf()
                    return START_NOT_STICKY
                }
                stateMachine.onPermissionStatusChanged(true)
                getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putBoolean("is_service_running", true)
                    .apply()
                startForegroundCompat()
                if (callback == null) {
                    beginLocationUpdates()
                }
                probeImmediateLocationForMotion()
                sendBroadcast(Intent(EVENT_STATUS_CHANGED).setPackage(packageName))
                return START_STICKY
            }

            ACTION_VEHICLE_TRANSITION_EXIT -> {
                if (isConfirmedDriving) {
                    stateMachine.onSpeedUpdate(0f)
                }
                ensureForegroundOrUpdate()
                return START_STICKY
            }

            ACTION_BLUETOOTH_CONNECTED -> {
                val deviceName = intent.getStringExtra("device_name")
                Log.i("RaahiDriving", "Service handling ACTION_BLUETOOTH_CONNECTED: $deviceName")
                if (!hasLocationPermission()) {
                    stateMachine.onPermissionStatusChanged(false)
                    stopSelf()
                    return START_NOT_STICKY
                }
                stateMachine.onPermissionStatusChanged(true)
                getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putBoolean("is_service_running", true)
                    .apply()
                if (!startForegroundCompat(preferConnectedDevice = true)) {
                    AutoDriveCoordinator.dispatchBackgroundTransitionPrompt(this)
                    stopSelf()
                    return START_NOT_STICKY
                }
                stateMachine.onBluetoothConnectionChanged(true)
                beginLocationUpdates()
                probeImmediateLocationForMotion()
                updateForegroundNotification()
                sendBroadcast(Intent(EVENT_STATUS_CHANGED).setPackage(packageName))
                return START_STICKY
            }

            ACTION_BLUETOOTH_DISCONNECTED -> {
                val deviceName = intent.getStringExtra("device_name")
                Log.i("RaahiDriving", "Service handling ACTION_BLUETOOTH_DISCONNECTED: $deviceName")
                ensureForegroundOrUpdate(preferConnectedDevice = true)
                stateMachine.onBluetoothConnectionChanged(false)
                if (!isConfirmedDriving && hasLocationPermission()) {
                    beginLocationUpdates()
                }
                updateForegroundNotification()
                sendBroadcast(Intent(EVENT_STATUS_CHANGED).setPackage(packageName))
                return START_STICKY
            }

            ACTION_START -> {
                if (!hasLocationPermission()) {
                    stateMachine.onPermissionStatusChanged(false)
                    getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                        .putBoolean("is_service_running", false)
                        .putBoolean("is_driving_confirmed", false)
                        .putString("drive_state", AutoDriveState.PERMISSION_REQUIRED.name)
                        .apply()
                    sendBroadcast(Intent(EVENT_STATUS_CHANGED).setPackage(packageName))
                    stopSelf()
                    return START_NOT_STICKY
                }

                stateMachine.onPermissionStatusChanged(true)
                AutoDriveCoordinator.registerActivityTransitions(this)
                AutoDriveCoordinator.scheduleWatchdog(this)
                getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putBoolean("is_service_running", true)
                    .apply()
                serviceScope.launch {
                    runCatching { OfflineDriveSyncManager.flushPending(this@DrivingTrackingService, vehicleRepository) }
                }
                sendBroadcast(Intent(EVENT_STATUS_CHANGED).setPackage(packageName))
                startForegroundCompat()
                if (callback == null) {
                    beginLocationUpdates()
                }
                return START_STICKY
            }

            else -> {
                // Sticky service restart or empty start: resume monitoring cleanly if permitted
                if (hasLocationPermission()) {
                    stateMachine.onPermissionStatusChanged(true)
                    getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                        .putBoolean("is_service_running", true)
                        .apply()
                    startForegroundCompat()
                    if (callback == null) {
                        beginLocationUpdates()
                    }
                    sendBroadcast(Intent(EVENT_STATUS_CHANGED).setPackage(packageName))
                    return START_STICKY
                }
                return START_NOT_STICKY
            }
        }
    }

    private fun ensureForegroundOrUpdate(preferConnectedDevice: Boolean = false) {
        if (!isForegroundStarted) {
            if (hasLocationPermission() || preferConnectedDevice) {
                startForegroundCompat(preferConnectedDevice = preferConnectedDevice)
            }
        } else {
            updateForegroundNotification()
        }
    }

    private fun startForegroundCompat(preferConnectedDevice: Boolean = false): Boolean {
        val notification = buildForegroundNotification()
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val canLoc = hasLocationPermission() &&
                    (AutoDriveCoordinator.hasBackgroundLocationPermission(this) || !preferConnectedDevice)
                val canBt = BluetoothVehicleManager.hasBluetoothPermission(this)
                val fgsType = when {
                    canLoc && canBt -> ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION or ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
                    preferConnectedDevice && canBt -> ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
                    canLoc -> ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                    canBt -> ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
                    else -> ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                }
                startForeground(NOTIFICATION_ID, notification, fgsType)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            isForegroundStarted = true
            true
        } catch (e: Exception) {
            Log.w("RaahiDriving", "Foreground service start blocked by OS: ${e.message}")
            isForegroundStarted = false
            false
        }
    }

    private fun updateForegroundNotification() {
        try {
            val notification = buildForegroundNotification()
            val manager = getSystemService(NotificationManager::class.java)
            manager.notify(NOTIFICATION_ID, notification)
        } catch (e: Exception) {
            Log.w("RaahiDriving", "Could not update foreground notification", e)
        }
    }

    private fun buildForegroundNotification(): Notification {
        val isDriving = isConfirmedDriving
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)

        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val contentPendingIntent = launchIntent?.let {
            PendingIntent.getActivity(
                this,
                7400,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
            )
        }

        builder.setSmallIcon(R.drawable.ic_notification)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentPendingIntent)

        if (isDriving) {
            val stopIntent = Intent(this, DrivingTrackingService::class.java).setAction(ACTION_STOP)
            val stopPendingIntent = AutoDriveCoordinator.serviceCommandPendingIntent(this, 7404, stopIntent)

            val activeKmText = String.format(java.util.Locale.US, "%.1f", getActiveTripKm(this))
            builder.setContentTitle("Raahi trip in progress • $activeKmText km")
                .setContentText("Recording trip distance • Odometer sync active")
                .addAction(
                    0,
                    "Stop Drive",
                    stopPendingIntent
                )
        } else {
            builder.setContentTitle("Raahi auto drive detection")
                .setContentText("Monitoring for your next drive")
        }

        return builder.build()
    }

    private fun hasLocationPermission(): Boolean =
        AutoDriveCoordinator.hasLocationPermission(this)

    @Suppress("MissingPermission")
    private fun beginLocationUpdates() {
        if (!hasLocationPermission()) {
            Log.w("RaahiDriving", "Location permission missing; stopping GPS updates safely")
            stopLocationUpdates()
            stateMachine.onPermissionStatusChanged(false)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }

        stopLocationUpdates()
        val useHighAccuracy = isConfirmedDriving ||
            stateMachine.isCarBluetoothConnected ||
            stateMachine.state == AutoDriveState.AWAITING_USER_CONFIRMATION
        highAccuracyModeActive = useHighAccuracy

        val request = if (useHighAccuracy) {
            LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3000L)
                .setMinUpdateIntervalMillis(2000L)
                .setMinUpdateDistanceMeters(0f)
                .build()
        } else {
            // Battery-conscious balanced power monitoring when idle & car Bluetooth is disconnected
            LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, 20_000L)
                .setMinUpdateIntervalMillis(12_000L)
                .setMinUpdateDistanceMeters(15f)
                .build()
        }

        callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.locations.forEach(::processLocation)
            }
        }

        try {
            fused.requestLocationUpdates(request, callback!!, mainLooper)
                .addOnFailureListener { error ->
                    Log.e("RaahiDriving", "Location updates failed", error)
                    stopLocationUpdates()
                    if (error is SecurityException || !hasLocationPermission()) {
                        stateMachine.onPermissionStatusChanged(false)
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                }
        } catch (error: SecurityException) {
            Log.e("RaahiDriving", "Location permission revoked during GPS startup", error)
            stopLocationUpdates()
            stateMachine.onPermissionStatusChanged(false)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    @Suppress("MissingPermission")
    private fun probeImmediateLocationForMotion() {
        if (!hasLocationPermission()) return
        runCatching {
            fused.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener { location ->
                    if (location != null) {
                        processLocation(location)
                    }
                }
        }
    }

    private fun processLocation(location: Location) {
        if (!location.hasAccuracy() || location.accuracy > AutoDriveLocationMath.MAX_DOPPLER_ACCURACY_METERS) return
        val now = System.currentTimeMillis()
        val nowElapsedNanos = SystemClock.elapsedRealtimeNanos()
        if (!AutoDriveLocationMath.isLocationFresh(
                locationElapsedNanos = location.elapsedRealtimeNanos,
                currentElapsedNanos = nowElapsedNanos,
                locationTimeMs = location.time,
                currentTimeMs = now,
            )
        ) return
        if (location.hasSpeed() && location.speed > AutoDriveLocationMath.DEFAULT_MAX_REALISTIC_SPEED_MPS) return

        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val previous = lastFix
        lastFix = location

        val deltaMs = if (previous != null) {
            val elapsedDeltaMs = if (location.elapsedRealtimeNanos > 0L && previous.elapsedRealtimeNanos > 0L) {
                (location.elapsedRealtimeNanos - previous.elapsedRealtimeNanos) / 1_000_000L
            } else {
                location.time - previous.time
            }
            elapsedDeltaMs
        } else 0L
        val distanceMeters = previous?.distanceTo(location) ?: 0f
        val gpsSpeed = if (location.hasSpeed()) location.speed else 0f

        val speedMps = AutoDriveLocationMath.computeEffectiveSpeedMps(
            hasGpsSpeed = location.hasSpeed(),
            gpsSpeedMps = gpsSpeed,
            accuracyMeters = location.accuracy,
            prevAccuracyMeters = previous?.accuracy,
            distanceMeters = distanceMeters,
            deltaMs = deltaMs,
        )

        if (isConfirmedDriving) {
            if (speedMps > maxTripSpeedMps) {
                maxTripSpeedMps = speedMps
            }
            stateMachine.onSpeedUpdate(speedMps)
        } else {
            val usableForDetection = AutoDriveLocationMath.isSampleUsableForDetection(
                hasGpsSpeed = location.hasSpeed(),
                gpsSpeedMps = gpsSpeed,
                accuracyMeters = location.accuracy,
                prevAccuracyMeters = previous?.accuracy,
                distanceMeters = distanceMeters,
                deltaMs = deltaMs,
            )

            if (usableForDetection) {
                if (speedMps >= SPEED_THRESHOLD_MPS) {
                    val origin = movingOriginFix
                    val shouldResetOrigin = origin == null ||
                        stateMachine.movingSince == 0L ||
                        (now - movingOriginAt) > DETECT_DURATION_MS + MAX_SAMPLE_GAP_MS
                    if (shouldResetOrigin) {
                        movingOriginFix = location
                        movingOriginAt = now
                        stateMachine.onSpeedUpdate(speedMps)
                    } else if ((now - movingOriginAt) >= DETECT_DURATION_MS &&
                        origin!!.distanceTo(location) < MIN_DISPLACEMENT_METERS
                    ) {
                        // Stationary GPS jitter inside a small radius over detection window: reset streak
                        movingOriginFix = null
                        movingOriginAt = 0L
                        stateMachine.onSpeedUpdate(0f)
                    } else {
                        stateMachine.onSpeedUpdate(speedMps)
                    }
                } else {
                    movingOriginFix = null
                    movingOriginAt = 0L
                    stateMachine.onSpeedUpdate(speedMps)
                }
            }
        }

        // If not in an active drive state, don't accumulate trip distance
        if (!isConfirmedDriving) return

        // Pause accumulation only when truly stationary (<0.8 m/s) for 3+ min, not slow crawling traffic
        if (speedMps >= 1.2f) {
            lowSpeedSince = 0L
            trackingPaused = false
        } else if (speedMps < 0.8f) {
            if (lowSpeedSince == 0L) lowSpeedSince = now
            if (now - lowSpeedSince >= 3 * 60 * 1000L) {
                trackingPaused = true
            }
        }

        if (trackingPaused) return

        // Accumulate GPS distance (resilient to brief tunnel GPS loss & Battery Saver 30-60s intervals)
        if (previous != null && location.time > previous.time) {
            val fixDeltaMs = location.time - previous.time
            val deltaMeters = previous.distanceTo(location)
            val segmentSpeed = if (fixDeltaMs > 0L) deltaMeters / (fixDeltaMs / 1000f) else 0f
            val maxJumpMeters = ((fixDeltaMs / 1000f) * 50f).coerceAtLeast(200f)
            if (fixDeltaMs <= 120_000L && deltaMeters in 1f..maxJumpMeters && segmentSpeed <= 55f) {
                distanceSinceLastFix += deltaMeters
                val wholeMeters = distanceSinceLastFix.toInt()
                if (wholeMeters >= 50) {
                    val total = prefs.getLong("confirmed_distance_m", 0L) + wholeMeters
                    prefs.edit().putLong("confirmed_distance_m", total).apply()
                    distanceSinceLastFix -= wholeMeters
                    // Throttle foreground notification rebuilds (max once per 100m or 5s) instead of every 50m.
                    if (lastNotifDistanceM < 0L || (total - lastNotifDistanceM) >= 100L || (now - lastNotifUpdateAt) >= 5_000L) {
                        lastNotifDistanceM = total
                        lastNotifUpdateAt = now
                        updateForegroundNotification()
                    }
                    sendBroadcast(
                        Intent(EVENT_DISTANCE_UPDATED)
                            .setPackage(packageName)
                            .putExtra("distance_meters", total)
                    )
                    maybeSyncOdometer(total)
                }
            }
        }
    }

    private fun handleAutoStartedTrip(sessionId: String, source: String) {
        val tripPrefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val baseDistanceM = tripPrefs.getLong("confirmed_distance_m", 0L)
        tripPrefs.edit()
            .remove("trip_vehicle_id")
            .putLong("trip_started_at", stateMachine.tripStartedAt)
            .putLong("trip_start_distance_m", baseDistanceM)
            .putLong("odometer_synced_distance_m", baseDistanceM)
            .putString("trip_detection_source", source)
            .putBoolean("trip_summary_pending", true)
            .apply()

        distanceSinceLastFix = 0f
        maxTripSpeedMps = 0f
        trackingPaused = false
        lowSpeedSince = 0L

        lockVehicleForSession(sessionId, stateMachine.tripStartedAt)
        updateForegroundNotification()
        sendBroadcast(Intent(EVENT_STATUS_CHANGED).setPackage(packageName))
    }

    private fun recordCompletedTripAndSync(sessionId: String) {
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val startedAt = prefs.getLong("trip_started_at", 0L)
        val endedAt = System.currentTimeMillis()
        val startDistM = prefs.getLong("trip_start_distance_m", 0L)
        val totalDistM = prefs.getLong("confirmed_distance_m", 0L)
        val distanceKm = (totalDistM - startDistM).coerceAtLeast(0L) / 1000.0
        val startOdo = prefs.getInt("trip_start_odometer_km", -1).takeIf { it >= 0 }
        val detectionSource = prefs.getString("trip_detection_source", null)
            ?: stateMachine.activeDetectionSource
        val btName = BluetoothVehicleManager.getRememberedVehicle(this)?.deviceName

        val record = OfflineDriveSyncManager.buildDriveRecord(
            sessionId = sessionId,
            detectionSource = detectionSource,
            bluetoothDeviceName = if (detectionSource == "BLUETOOTH_GPS") btName else null,
            startedAtMs = startedAt,
            endedAtMs = endedAt,
            distanceKm = distanceKm,
            startOdometerKm = startOdo,
            maxSpeedMps = maxTripSpeedMps,
        )
        maxTripSpeedMps = 0f

        val enqueued = OfflineDriveSyncManager.enqueueCompletedDrive(this, record, vehicleRepository)
        record.endOdometerKm?.let { endOdo ->
            AutoDriveCoordinator.checkAndNotifyServiceReminder(this, endOdo)
        }
        if (enqueued) {
            serviceScope.launch {
                runCatching { OfflineDriveSyncManager.flushPending(this@DrivingTrackingService, vehicleRepository) }
            }
        }
    }

    private fun postTripSummaryNotification() {
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val startedAt = prefs.getLong("trip_started_at", 0L)
        if (startedAt <= 0L) return
        if (!prefs.getBoolean("trip_summary_pending", false)) return

        val tripStartDistance = prefs.getLong("trip_start_distance_m", 0L)
        val distanceKm = (
            prefs.getLong("confirmed_distance_m", 0L) - tripStartDistance
        ).coerceAtLeast(0L) / 1000.0
        if (distanceKm < 0.05) {
            prefs.edit()
                .putLong("trip_started_at", 0L)
                .putBoolean("trip_summary_pending", false)
                .apply()
            return
        }

        val elapsedMinutes = (System.currentTimeMillis() - startedAt).coerceAtLeast(0L) / 60_000L
        val duration = if (elapsedMinutes >= 60L) {
            "${elapsedMinutes / 60}h ${elapsedMinutes % 60}m"
        } else {
            "$elapsedMinutes min"
        }
        val latestOdo = prefs.getInt("odometer_last_confirmed_reading_km", -1)
            .takeIf { it >= 0 }
            ?: vehicleRepository.getActiveOrFirstCachedVehicle()?.odometerKm
        val odoText = latestOdo?.let { " · Odometer: %,d km".format(it) } ?: " · Odometer synced"
        val kmText = String.format(java.util.Locale.getDefault(), "%.2f km", distanceKm)

        val manager = getSystemService(NotificationManager::class.java)
        val notification = NotificationCompat.Builder(this, ODOMETER_SYNC_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Drive Completed · $kmText")
            .setContentText("Session total: $kmText in $duration$odoText")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Total distance in this session: $kmText\nDuration: $duration$odoText"
                )
            )
            .setSound(`in`.raahi.app.push.RaahiNotificationSounds.odometerSyncUri(this))
            .setAutoCancel(true)
            .build()

        manager.notify(SUMMARY_NOTIFICATION_ID, notification)
        prefs.edit()
            .putLong("trip_started_at", 0L)
            .putBoolean("trip_summary_pending", false)
            .apply()
    }

    private fun maybeSyncOdometer(totalDistanceMeters: Long) {
        val now = System.currentTimeMillis()
        if (syncInProgress || now - lastSyncAt < SYNC_INTERVAL_MS) return

        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val syncedMeters = prefs.getLong("odometer_synced_distance_m", 0L)
        val unsyncedMeters = totalDistanceMeters - syncedMeters
        if (unsyncedMeters < 1000L) return

        syncInProgress = true
        serviceScope.launch {
            try {
                val vehicle = vehicleRepository.myVehicle() ?: return@launch
                val lockedVehicleId = prefs.getString("trip_vehicle_id", null)
                if (lockedVehicleId.isNullOrBlank()) {
                    Log.d("RaahiDriving", "Odometer sync deferred: waiting for current trip vehicle lock")
                    return@launch
                }
                if (vehicle.id != lockedVehicleId) {
                    Log.w("RaahiDriving", "Vehicle lock mismatch; refusing odometer update")
                    return@launch
                }

                val incrementKm = (unsyncedMeters / 1000L).toInt()
                if (incrementKm <= 0) return@launch

                val latestSynced = prefs.getLong("odometer_synced_distance_m", 0L)
                if (latestSynced != syncedMeters) return@launch

                val targetKm = vehicle.odometerKm + incrementKm
                lastSyncAt = System.currentTimeMillis()
                vehicleRepository.updateOdometer(targetKm)
                vehicleRepository.updateCachedActiveOdometerLocally(targetKm)

                prefs.edit()
                    .putLong("odometer_synced_distance_m", syncedMeters + incrementKm.toLong() * 1000L)
                    .putInt("odometer_last_confirmed_reading_km", targetKm)
                    .apply()

                Log.i("RaahiDriving", "Odometer silently synced: +$incrementKm km (now $targetKm km)")
                AutoDriveCoordinator.checkAndNotifyServiceReminder(this@DrivingTrackingService, targetKm)
            } catch (e: Exception) {
                Log.w("RaahiDriving", "Odometer sync failed; pending distance retained", e)
            } finally {
                syncInProgress = false
            }
        }
    }

    private fun lockVehicleForSession(sessionId: String, tripStartedAt: Long) {
        if (vehicleLockInProgress) return
        vehicleLockInProgress = true
        val tripPrefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        serviceScope.launch {
            try {
                repeat(3) { attempt ->
                    if (stateMachine.currentSessionId != sessionId || tripPrefs.getLong("trip_started_at", 0L) != tripStartedAt) {
                        return@launch
                    }
                    try {
                        val vehicle = runCatching { vehicleRepository.myVehicle() }.getOrNull()
                            ?: vehicleRepository.getActiveOrFirstCachedVehicle()
                        if (vehicle == null) {
                            Log.w("RaahiDriving", "No vehicle configured; distance tracking only")
                            return@launch
                        }
                        if (stateMachine.currentSessionId != sessionId || tripPrefs.getLong("trip_started_at", 0L) != tripStartedAt) {
                            return@launch
                        }
                        tripPrefs.edit()
                            .putString("trip_vehicle_id", vehicle.id)
                            .putInt("trip_start_odometer_km", vehicle.odometerKm)
                            .apply()
                        Log.i("RaahiDriving", "Trip vehicle locked: ${vehicle.id}")
                        return@launch
                    } catch (e: Exception) {
                        Log.w("RaahiDriving", "Vehicle lock attempt ${attempt + 1}/3 failed", e)
                        if (attempt < 2) delay(1500L * (attempt + 1))
                    }
                }
            } finally {
                vehicleLockInProgress = false
            }
        }
    }

    private fun schedule15MinAlarm(sessionId: String, delayMs: Long) {
        try {
            val alarmManager = getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(this, AutoDriveAlarmReceiver::class.java).apply {
                action = ACTION_AUTO_COMPLETE_15MIN
                putExtra("session_id", sessionId)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                this,
                7415,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
            )
            val triggerAt = System.currentTimeMillis() + delayMs
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
            Log.i("RaahiDriving", "Scheduled 15-min auto-complete alarm for session $sessionId in ${delayMs / 1000}s")
        } catch (e: Exception) {
            Log.w("RaahiDriving", "Failed to schedule 15-min alarm", e)
        }
    }

    private fun cancel15MinAlarm(sessionId: String?) {
        try {
            val alarmManager = getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(this, AutoDriveAlarmReceiver::class.java).apply {
                action = ACTION_AUTO_COMPLETE_15MIN
            }
            val pendingIntent = PendingIntent.getBroadcast(
                this,
                7415,
                intent,
                PendingIntent.FLAG_NO_CREATE or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
                Log.i("RaahiDriving", "Cancelled 15-min auto-complete alarm for session $sessionId")
            }
        } catch (e: Exception) {
            Log.w("RaahiDriving", "Failed to cancel 15-min alarm", e)
        }
    }

    private fun startAlertSound() {
        stopAlertSound()
        startAlertVibration()

        // 1. Custom Odometer/Drive Detection chime (distinct from Roadside Help & Intercity)
        val customPlayer = `in`.raahi.app.push.RaahiNotificationSounds.createLoopingPlayer(
            context = this,
            rawRes = `in`.raahi.app.push.RaahiNotificationSounds.rawResForOdometerSync(),
            alarmUsage = true,
        )
        if (customPlayer != null) {
            alertMediaPlayer = customPlayer
            return
        }

        val alertUri = RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        // 1. Continuous looping MediaPlayer (reliable across all API levels)
        if (alertUri != null) {
            val mpStarted = runCatching {
                val player = MediaPlayer().apply {
                    setDataSource(this@DrivingTrackingService, alertUri)
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    isLooping = true
                    prepare()
                    start()
                }
                alertMediaPlayer = player
                true
            }.getOrDefault(false)
            if (mpStarted) return
        }

        // 2. Fallback to RingtoneManager with continuous keep-alive loop
        if (alertUri != null) {
            val ringtoneStarted = runCatching {
                val r = RingtoneManager.getRingtone(this, alertUri) ?: return@runCatching false
                r.audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    r.isLooping = true
                }
                r.play()
                alertRingtone = r
                alertSoundJob = serviceScope.launch {
                    while (stateMachine.state == AutoDriveState.AWAITING_USER_CONFIRMATION) {
                        delay(1000L)
                        if (stateMachine.state != AutoDriveState.AWAITING_USER_CONFIRMATION) break
                        runCatching { if (!r.isPlaying) r.play() }
                    }
                }
                true
            }.getOrDefault(false)
            if (ringtoneStarted) return
        }

        // 3. Final fallback: continuous ToneGenerator alarm loop
        alertSoundJob = serviceScope.launch {
            val toneGenerator = runCatching {
                ToneGenerator(AudioManager.STREAM_ALARM, 90)
            }.getOrNull()
            try {
                while (stateMachine.state == AutoDriveState.AWAITING_USER_CONFIRMATION) {
                    toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 450)
                    delay(650L)
                }
            } finally {
                toneGenerator?.release()
            }
        }
    }

    private fun startAlertVibration() {
        runCatching {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            alertVibrator = vib
            val pattern = longArrayOf(0, 700, 300, 700, 300)
            val effect = VibrationEffect.createWaveform(pattern, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_ALARM)
                    .build()
                vib?.vibrate(effect, attrs)
            } else {
                @Suppress("DEPRECATION")
                vib?.vibrate(
                    effect,
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }
        }.onFailure { e ->
            Log.w("RaahiDriving", "Could not start continuous vibration: ${e.message}")
        }
    }

    private fun stopAlertSound() {
        alertSoundJob?.cancel()
        alertSoundJob = null
        runCatching {
            alertMediaPlayer?.let { player ->
                if (player.isPlaying) player.stop()
                player.release()
            }
        }
        alertMediaPlayer = null
        runCatching {
            alertRingtone?.let { r ->
                if (r.isPlaying) r.stop()
            }
        }
        alertRingtone = null
        runCatching { alertVibrator?.cancel() }
        alertVibrator = null
    }

    private fun postDrivingAlert(detectionId: String) {
        AutoDriveCoordinator.postDrivingAlertNotification(this, detectionId)
        startAlertSound()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        if (!hasLocationPermission()) return
        AutoDriveCoordinator.registerActivityTransitions(this)
        if (AutoDriveCoordinator.hasBackgroundLocationPermission(this)) {
            runCatching {
                val alarmManager = getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return@runCatching
                val restartIntent = Intent(applicationContext, DrivingTrackingService::class.java).apply {
                    action = ACTION_START
                }
                val pi = AutoDriveCoordinator.serviceCommandPendingIntent(applicationContext, 7421, restartIntent)
                val triggerAt = SystemClock.elapsedRealtime() + 2_000L
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
                } else {
                    alarmManager.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
                }
            }
        }
    }

    private fun stopLocationUpdates() {
        callback?.let { fused.removeLocationUpdates(it) }
        callback = null
    }

    override fun onDestroy() {
        stopAlertSound()
        periodicCheckJob?.cancel()
        stopLocationUpdates()
        serviceScope.cancel()
        val keepConfirmedFlag = stateMachine.state == AutoDriveState.ACTIVE_DRIVE ||
            stateMachine.state == AutoDriveState.STOPPED_PENDING_COMPLETION
        if (hasLocationPermission() && AutoDriveCoordinator.hasBackgroundLocationPermission(this)) {
            AutoDriveCoordinator.scheduleWatchdog(this)
        }
        isForegroundStarted = false
        isConfirmedDriving = false
        currentDriveState = AutoDriveState.MONITORING
        val editor = getSharedPreferences(PREFS, MODE_PRIVATE).edit()
            .putBoolean("is_service_running", false)
        if (!keepConfirmedFlag) {
            editor.putBoolean("is_driving_confirmed", false)
        }
        editor.apply()
        sendBroadcast(Intent(EVENT_STATUS_CHANGED).setPackage(packageName))
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
