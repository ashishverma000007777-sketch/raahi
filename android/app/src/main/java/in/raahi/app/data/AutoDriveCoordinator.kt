package `in`.raahi.app.data

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.ActivityRecognition
import com.google.android.gms.location.ActivityTransition
import com.google.android.gms.location.ActivityTransitionRequest
import com.google.android.gms.location.DetectedActivity
import `in`.raahi.app.MainActivity
import `in`.raahi.app.R
import java.util.UUID

/**
 * Coordinates automatic driving detection across foreground service, Play Services
 * ActivityTransition (IN_VEHICLE) wakeups, notification channels, and background fallback alerts.
 */
object AutoDriveCoordinator {

    private const val TAG = "RaahiDriving"
    const val PREFS = "raahi_driving_tracking"
    const val TRACKING_CHANNEL_ID = "raahi_driving_tracking_silent_v3"
    const val ALERT_CHANNEL_ID = "raahi_driving_alerts_v4"
    const val ODOMETER_SYNC_CHANNEL_ID = "raahi_odometer_sync_v1"
    const val ALERT_NOTIFICATION_ID = 7402
    const val BT_PROMPT_NOTIFICATION_ID = 7408
    const val SERVICE_REMINDER_NOTIFICATION_ID = 7413
    const val SERVICE_REMINDER_INTERVAL_KM = 9000
    private const val WATCHDOG_REQUEST_CODE = 7430
    private const val WATCHDOG_INTERVAL_MS = 15 * 60 * 1000L
    const val ACTION_ACTIVITY_TRANSITION = "in.raahi.app.driving.ACTIVITY_TRANSITION"
    const val ACTION_WATCHDOG_CHECK = "in.raahi.app.driving.WATCHDOG_CHECK"
    const val ACTION_REMEMBER_BLUETOOTH = "in.raahi.app.bluetooth.REMEMBER"
    const val ACTION_IGNORE_BLUETOOTH = "in.raahi.app.bluetooth.IGNORE"
    const val KEY_SERVICE_BASELINE_KM = "service_reminder_baseline_km"
    const val KEY_SERVICE_NOTIFIED_BASELINE_KM = "service_reminder_notified_baseline_km"
    const val DETECTION_EXPIRY_MS = 2 * 60 * 1000L
    private const val DECLINE_COOLDOWN_MS = 10 * 60 * 1000L
    private const val STOP_COOLDOWN_MS = 60_000L

    fun hasLocationPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    fun hasBackgroundLocationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return hasLocationPermission(context)
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED
    }

    fun hasActivityRecognitionPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return true
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }

    fun canUseFullScreenIntent(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
        val manager = context.getSystemService(NotificationManager::class.java) ?: return true
        return manager.canUseFullScreenIntent()
    }

    fun ensureNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        manager.createNotificationChannel(
            NotificationChannel(
                TRACKING_CHANNEL_ID,
                "Raahi background tracking",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Silent notification while auto drive detection is active"
                setSound(null, null)
                enableVibration(false)
            }
        )

        val odometerAudioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val odometerUri = `in`.raahi.app.push.RaahiNotificationSounds.odometerSyncUri(context)

        manager.createNotificationChannel(
            NotificationChannel(
                ALERT_CHANNEL_ID,
                "Raahi driving alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Heads-up and full-screen alerts when driving motion is detected"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 450, 250, 450)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setShowBadge(true)
                setSound(odometerUri, odometerAudioAttrs)
            }
        )

        manager.createNotificationChannel(
            NotificationChannel(
                ODOMETER_SYNC_CHANNEL_ID,
                "Odometer sync & trip updates",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Chime when automatic drive trips start, complete, or sync odometer"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 180, 90, 180)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setShowBadge(true)
                setSound(odometerUri, odometerAudioAttrs)
            }
        )
    }

    /**
     * Ensures background monitoring (ActivityTransition wakeups + DrivingTrackingService)
     * is active whenever permissions allow. Safe to call from Application, Activity, or Receivers.
     */
    fun ensureMonitoringActive(context: Context, fromForeground: Boolean): Boolean {
        val appContext = context.applicationContext
        ensureNotificationChannels(appContext)
        registerActivityTransitions(appContext)

        if (!hasLocationPermission(appContext)) return false
        scheduleWatchdog(appContext)
        if (!fromForeground && !hasBackgroundLocationPermission(appContext)) {
            // Android 12+/14+ blocks starting a location FGS from background without background location.
            // ActivityTransitionReceiver will still wake and post the prompt notification if needed.
            return false
        }

        return DrivingTrackingService.sendCommand(
            context = appContext,
            action = DrivingTrackingService.ACTION_START,
        )
    }

    /** Schedules an allow-while-idle heartbeat so monitoring & offline sync recover after Doze/charging/kills. */
    fun scheduleWatchdog(context: Context) {
        val appContext = context.applicationContext
        if (!hasLocationPermission(appContext)) return
        runCatching {
            val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager ?: return
            val intent = Intent(appContext, AutoDriveAlarmReceiver::class.java).apply {
                action = ACTION_WATCHDOG_CHECK
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
            val pi = PendingIntent.getBroadcast(appContext, WATCHDOG_REQUEST_CODE, intent, flags)
            val triggerAt = android.os.SystemClock.elapsedRealtime() + WATCHDOG_INTERVAL_MS
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(android.app.AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
            } else {
                alarmManager.set(android.app.AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
            }
        }.onFailure { e ->
            Log.w(TAG, "Failed to schedule watchdog alarm: ${e.message}")
        }
    }

    fun shouldSendServiceReminder(
        baselineKm: Int,
        currentOdometerKm: Int,
        lastNotifiedBaselineKm: Int,
        intervalKm: Int = SERVICE_REMINDER_INTERVAL_KM,
    ): Boolean = baselineKm >= 0 &&
        currentOdometerKm >= baselineKm + intervalKm &&
        lastNotifiedBaselineKm != baselineKm

    /** Resets the 9,000 km service reminder baseline whenever the user sets or edits the odometer. */
    fun setServiceReminderBaseline(context: Context, odometerKm: Int) {
        if (odometerKm < 0) return
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(KEY_SERVICE_BASELINE_KM, odometerKm)
            .remove(KEY_SERVICE_NOTIFIED_BASELINE_KM)
            .putInt("odometer_last_confirmed_reading_km", odometerKm)
            .apply()
        runCatching { `in`.raahi.app.widget.RaahiWidgetUpdater.refreshAll(context) }
    }

    fun ensureServiceReminderBaselineIfUnset(context: Context, odometerKm: Int) {
        if (odometerKm < 0) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getInt(KEY_SERVICE_BASELINE_KM, -1) < 0) {
            prefs.edit().putInt(KEY_SERVICE_BASELINE_KM, odometerKm).apply()
        }
    }

    fun checkAndNotifyServiceReminder(context: Context, currentOdometerKm: Int) {
        if (currentOdometerKm < 0) return
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val baselineKm = prefs.getInt(KEY_SERVICE_BASELINE_KM, -1)
        if (baselineKm < 0) {
            prefs.edit().putInt(KEY_SERVICE_BASELINE_KM, currentOdometerKm).apply()
            return
        }
        val lastNotified = prefs.getInt(KEY_SERVICE_NOTIFIED_BASELINE_KM, -1)
        if (!shouldSendServiceReminder(baselineKm, currentOdometerKm, lastNotified)) return

        ensureNotificationChannels(appContext)
        val drivenKm = currentOdometerKm - baselineKm
        val launchIntent = Intent(appContext, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val contentPi = PendingIntent.getActivity(
            appContext,
            SERVICE_REMINDER_NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(appContext, ODOMETER_SYNC_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Service Due · %,d km".format(currentOdometerKm))
            .setContentText("Your vehicle has run %,d km since %,d km. Time to get it serviced!".format(drivenKm, baselineKm))
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Your vehicle has run %,d km since you set the odometer at %,d km. Please schedule a service soon.".format(drivenKm, baselineKm)
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(`in`.raahi.app.push.RaahiNotificationSounds.odometerSyncUri(appContext))
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        runCatching {
            appContext.getSystemService(NotificationManager::class.java)
                ?.notify(SERVICE_REMINDER_NOTIFICATION_ID, notification)
            prefs.edit().putInt(KEY_SERVICE_NOTIFIED_BASELINE_KM, baselineKm).apply()
            Log.i(TAG, "Service reminder sent at $currentOdometerKm km (baseline=$baselineKm km)")
        }.onFailure { e ->
            Log.w(TAG, "Failed to post service reminder notification: ${e.message}")
        }
    }

    @SuppressLint("MissingPermission")
    fun registerActivityTransitions(context: Context) {
        val appContext = context.applicationContext
        if (!hasActivityRecognitionPermission(appContext)) return

        val transitions = listOf(
            ActivityTransition.Builder()
                .setActivityType(DetectedActivity.IN_VEHICLE)
                .setActivityTransition(ActivityTransition.ACTIVITY_TRANSITION_ENTER)
                .build(),
            ActivityTransition.Builder()
                .setActivityType(DetectedActivity.IN_VEHICLE)
                .setActivityTransition(ActivityTransition.ACTIVITY_TRANSITION_EXIT)
                .build(),
        )
        val request = ActivityTransitionRequest(transitions)
        val intent = Intent(appContext, ActivityTransitionReceiver::class.java).apply {
            action = ACTION_ACTIVITY_TRANSITION
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0)
        val pendingIntent = PendingIntent.getBroadcast(appContext, 7420, intent, flags)

        runCatching {
            ActivityRecognition.getClient(appContext)
                .requestActivityTransitionUpdates(request, pendingIntent)
                .addOnSuccessListener {
                    Log.d(TAG, "Registered IN_VEHICLE ActivityTransition updates")
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "Failed to register ActivityTransition updates: ${e.message}")
                }
        }.onFailure { e ->
            Log.w(TAG, "ActivityTransition registration error: ${e.message}")
        }
    }

    fun serviceCommandPendingIntent(
        context: Context,
        requestCode: Int,
        intent: Intent,
    ): PendingIntent {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(context, requestCode, intent, flags)
        } else {
            PendingIntent.getService(context, requestCode, intent, flags)
        }
    }

    fun postDrivingAlertNotification(context: Context, detectionId: String) {
        ensureNotificationChannels(context)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("show_driving_confirmation", true)
            putExtra("detection_id", detectionId)
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            ALERT_NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        )

        val yesPendingIntent = if (hasLocationPermission(context)) {
            val yesIntent = Intent(context, DrivingTrackingService::class.java).apply {
                action = DrivingTrackingService.ACTION_CONFIRM
                putExtra("detection_id", detectionId)
            }
            serviceCommandPendingIntent(context, 7405, yesIntent)
        } else {
            contentPendingIntent
        }

        val noIntent = Intent(context, AutoDriveAlarmReceiver::class.java).apply {
            action = DrivingTrackingService.ACTION_DISMISS_PROMPT
            putExtra("detection_id", detectionId)
        }
        val noPendingIntent = PendingIntent.getBroadcast(
            context,
            7406,
            noIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        )

        val notification = NotificationCompat.Builder(context, ALERT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Are you driving your car?")
            .setContentText("Raahi detected vehicle movement. Tap Yes to track KMs.")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setTimeoutAfter(DETECTION_EXPIRY_MS)
            .setContentIntent(contentPendingIntent)
            .setFullScreenIntent(contentPendingIntent, true)
            .addAction(0, "Yes, I'm driving", yesPendingIntent)
            .addAction(0, "No, not now", noPendingIntent)
            .build()

        runCatching {
            context.getSystemService(NotificationManager::class.java)
                ?.notify(ALERT_NOTIFICATION_ID, notification)
        }.onFailure { e ->
            Log.e(TAG, "Failed to post driving alert notification: ${e.message}")
        }
    }

    fun dismissBackgroundPrompt(context: Context, detectionId: String?) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val currentId = prefs.getString("pending_detection_id", null)
        if (detectionId != null && currentId != null && detectionId != currentId) return

        prefs.edit()
            .putString("drive_state", AutoDriveState.MONITORING.name)
            .remove("pending_detection_id")
            .remove("pending_detection_at")
            .putLong("declined_at", System.currentTimeMillis())
            .apply()

        context.getSystemService(NotificationManager::class.java)?.cancel(ALERT_NOTIFICATION_ID)
        context.sendBroadcast(
            Intent(DrivingTrackingService.EVENT_STATUS_CHANGED).setPackage(context.packageName)
        )

        if (prefs.getBoolean("is_service_running", false)) {
            runCatching {
                context.startService(
                    Intent(context, DrivingTrackingService::class.java).apply {
                        action = DrivingTrackingService.ACTION_DECLINE
                        if (!detectionId.isNullOrBlank()) putExtra("detection_id", detectionId)
                    }
                )
            }
        }
    }

    /**
     * Fallback used when Play Services reports IN_VEHICLE ENTER in the background while
     * ForegroundService start is blocked by OS (e.g., user only granted "While using the app").
     * Posts the confirmation popup notification directly; tapping "Yes" has notification FGS exemption.
     */
    fun dispatchBackgroundTransitionPrompt(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val stateName = prefs.getString("drive_state", null)
        val isConfirmed = prefs.getBoolean("is_driving_confirmed", false) ||
            stateName == AutoDriveState.ACTIVE_DRIVE.name ||
            stateName == AutoDriveState.STOPPED_PENDING_COMPLETION.name
        if (isConfirmed) return

        val now = System.currentTimeMillis()
        val declinedAt = prefs.getLong("declined_at", 0L)
        if (declinedAt > 0L && (now - declinedAt) < DECLINE_COOLDOWN_MS) return

        val stoppedAt = prefs.getLong("stopped_at", 0L)
        if (stoppedAt > 0L && (now - stoppedAt) < STOP_COOLDOWN_MS) return

        val existingDetectionId = DrivingTrackingService.getPendingDetectionId(context)
        if (existingDetectionId != null) return

        val detectionId = UUID.randomUUID().toString()
        prefs.edit()
            .putString("drive_state", AutoDriveState.AWAITING_USER_CONFIRMATION.name)
            .putString("pending_detection_id", detectionId)
            .putLong("pending_detection_at", now)
            .apply()

        postDrivingAlertNotification(context, detectionId)
        context.sendBroadcast(
            Intent(DrivingTrackingService.EVENT_DRIVING_DETECTED)
                .setPackage(packageNameOrDefault(context))
                .putExtra("detection_id", detectionId)
        )
    }

    private fun packageNameOrDefault(context: Context): String = context.packageName

    fun postBluetoothIdentificationPrompt(
        context: Context,
        deviceName: String,
        deviceAddress: String,
    ) {
        ensureNotificationChannels(context)
        val yesIntent = Intent(context, AutoDriveAlarmReceiver::class.java).apply {
            action = ACTION_REMEMBER_BLUETOOTH
            putExtra("device_name", deviceName)
            putExtra("device_address", deviceAddress)
        }
        val yesPi = PendingIntent.getBroadcast(
            context,
            7408,
            yesIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val noIntent = Intent(context, AutoDriveAlarmReceiver::class.java).apply {
            action = ACTION_IGNORE_BLUETOOTH
            putExtra("device_address", deviceAddress)
        }
        val noPi = PendingIntent.getBroadcast(
            context,
            7409,
            noIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("show_bluetooth_pairing", true)
            putExtra("device_name", deviceName)
            putExtra("device_address", deviceAddress)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val contentPi = PendingIntent.getActivity(
            context,
            7410,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, ALERT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Car Bluetooth Connected: $deviceName")
            .setContentText("Remember this device for automatic trip & odometer tracking?")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .addAction(0, "Remember Car", yesPi)
            .addAction(0, "Not a car", noPi)
            .build()

        runCatching {
            context.getSystemService(NotificationManager::class.java)
                ?.notify(BT_PROMPT_NOTIFICATION_ID, notification)
        }
    }

    fun postAutoTripStartedNotification(context: Context, deviceName: String?) {
        ensureNotificationChannels(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val contentPi = PendingIntent.getActivity(
            context,
            7411,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val title = if (!deviceName.isNullOrBlank()) "Drive Started · $deviceName" else "Automatic Drive Started"
        val notification = NotificationCompat.Builder(context, ODOMETER_SYNC_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText("Recording trip distance & syncing odometer automatically.")
            .setSound(`in`.raahi.app.push.RaahiNotificationSounds.odometerSyncUri(context))
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        runCatching {
            context.getSystemService(NotificationManager::class.java)?.notify(7412, notification)
        }
    }
}
