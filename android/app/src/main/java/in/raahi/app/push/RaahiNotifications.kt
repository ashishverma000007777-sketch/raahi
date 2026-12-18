package `in`.raahi.app.push

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import androidx.core.app.NotificationCompat
import `in`.raahi.app.MainActivity
import `in`.raahi.app.R
import `in`.raahi.app.data.NotificationPopupCategory
import `in`.raahi.app.data.RaahiNotificationPopupData

private const val CHANNEL_ID = "raahi_default_v2"
private const val CHANNEL_NAME = "Raahi Updates"

const val CHANNEL_ROADSIDE_UPDATES = "raahi_roadside_updates_v2"
const val CHANNEL_ROADSIDE_UPDATES_NAME = "Roadside Help Updates"

const val CHANNEL_INTERCITY_ALERTS = "intercity_ride_alerts_v2"
const val CHANNEL_INTERCITY_NAME = "Intercity Ride Alerts"

object RaahiNotifications {

    /** Called once from RaahiApp.onCreate — channels must exist before the first
     * notification is posted, and creating one that already exists is a safe no-op. */
    fun createChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val channel = NotificationChannel(
            CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "General Raahi account and safety updates"
        }
        manager.createNotificationChannel(channel)

        val roadsideChannel = NotificationChannel(
            CHANNEL_ROADSIDE_UPDATES, CHANNEL_ROADSIDE_UPDATES_NAME, NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts and live status updates for roadside assistance & SOS"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 350, 150, 350)
            setSound(RaahiNotificationSounds.roadsideHelpUri(context), audioAttrs)
            setShowBadge(true)
        }
        manager.createNotificationChannel(roadsideChannel)

        val intercityChannel = NotificationChannel(
            CHANNEL_INTERCITY_ALERTS, CHANNEL_INTERCITY_NAME, NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts for new intercity trips and driver bookings"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 180, 100, 180)
            setSound(RaahiNotificationSounds.intercityRideUri(context), audioAttrs)
            setShowBadge(true)
        }
        manager.createNotificationChannel(intercityChannel)
    }

    /** Posts a real notification via NotificationManager — this is what was missing before:
     * onMessageReceived only logged the payload, so a message arriving while the app was in
     * the foreground (where the OS does NOT auto-display notification-payload messages,
     * unlike when backgrounded) was silently dropped from the user's point of view. */
    fun show(context: Context, title: String, body: String, data: Map<String, String>): Int {
        val notifId = data["notificationId"]?.hashCode() ?: System.currentTimeMillis().toInt()
        val tapIntent = Intent(context, NotificationPopupActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(NotificationPopupActivity.EXTRA_POPUP_ID, data["notificationId"] ?: notifId.toString())
            putExtra(NotificationPopupActivity.EXTRA_TITLE, title)
            putExtra(NotificationPopupActivity.EXTRA_BODY, body)
            putExtra(
                NotificationPopupActivity.EXTRA_CATEGORY,
                resolveCategory(data["type"]).name
            )
            val route = resolveRoute(data)
            if (!route.isNullOrBlank()) {
                putExtra(NotificationPopupActivity.EXTRA_ROUTE, route)
            }
            data.forEach { (key, value) -> putExtra(key, value) }
        }
        val pendingIntent = PendingIntent.getActivity(
            context, notifId, tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val category = resolveCategory(data["type"])
        val targetChannel = when (category) {
            NotificationPopupCategory.INTERCITY_TRIP -> CHANNEL_INTERCITY_ALERTS
            NotificationPopupCategory.JOB_UPDATE, NotificationPopupCategory.SOS_ALERT -> CHANNEL_ROADSIDE_UPDATES
            NotificationPopupCategory.GENERAL -> CHANNEL_ID
        }
        val channelSound = when (category) {
            NotificationPopupCategory.INTERCITY_TRIP -> RaahiNotificationSounds.intercityRideUri(context)
            NotificationPopupCategory.JOB_UPDATE, NotificationPopupCategory.SOS_ALERT -> RaahiNotificationSounds.roadsideHelpUri(context)
            NotificationPopupCategory.GENERAL -> null
        }

        val builder = NotificationCompat.Builder(context, targetChannel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setFullScreenIntent(pendingIntent, true)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_MAX)
        if (channelSound != null) {
            builder.setSound(channelSound)
        }
        val notification = builder.build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notifId, notification)
        return notifId
    }

    /**
     * Posts a dedicated intercity ride alert with deduplication by tripId and
     * full-size popup intent routing directly to the trip detail screen.
     */
    fun showIntercityAlert(context: Context, title: String, body: String, tripId: String, data: Map<String, String>): Int {
        val notificationId = if (tripId.isNotBlank()) tripId.hashCode() else System.currentTimeMillis().toInt()
        val route = if (tripId.isNotBlank()) "intercity_detail/$tripId" else "intercity_marketplace"
        val tapIntent = Intent(context, NotificationPopupActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(NotificationPopupActivity.EXTRA_POPUP_ID, "intercity:$tripId")
            putExtra(NotificationPopupActivity.EXTRA_TITLE, title)
            putExtra(NotificationPopupActivity.EXTRA_BODY, body)
            putExtra(NotificationPopupActivity.EXTRA_CATEGORY, NotificationPopupCategory.INTERCITY_TRIP.name)
            putExtra(NotificationPopupActivity.EXTRA_ROUTE, route)
            putExtra(NotificationPopupActivity.EXTRA_ACTION_LABEL, "View Trip")
            putExtra("tripId", tripId)
            data.forEach { (key, value) -> putExtra(key, value) }
        }
        val pendingIntent = PendingIntent.getActivity(
            context, notificationId, tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_INTERCITY_ALERTS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setSound(RaahiNotificationSounds.intercityRideUri(context))
            .setContentIntent(pendingIntent)
            .setFullScreenIntent(pendingIntent, true)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notificationId, notification)
        return notificationId
    }

    fun toPopupData(title: String, body: String, data: Map<String, String>, trayNotificationId: Int? = null): RaahiNotificationPopupData {
        val type = data["type"]
        val category = resolveCategory(type)
        val route = resolveRoute(data)
        val actionLabel = when (category) {
            NotificationPopupCategory.INTERCITY_TRIP -> "View Trip"
            NotificationPopupCategory.JOB_UPDATE -> "Open Job"
            NotificationPopupCategory.SOS_ALERT -> "Open SOS"
            NotificationPopupCategory.GENERAL -> "View Updates"
        }
        val id = data["notificationId"]
            ?: data["tripId"]?.let { "intercity:$it" }
            ?: data["jobId"]?.let { "job:$it:${type.orEmpty()}" }
            ?: "${title.hashCode()}_${body.hashCode()}"
        return RaahiNotificationPopupData(
            id = id,
            category = category,
            title = title,
            body = body,
            route = route,
            actionLabel = actionLabel,
            trayNotificationId = trayNotificationId,
        )
    }

    private fun resolveCategory(type: String?): NotificationPopupCategory = when {
        type == "intercity_new_trip" || type?.startsWith("intercity") == true -> NotificationPopupCategory.INTERCITY_TRIP
        type == "job_status_change" || type == "job_accepted" -> NotificationPopupCategory.JOB_UPDATE
        type?.contains("sos", ignoreCase = true) == true -> NotificationPopupCategory.SOS_ALERT
        else -> NotificationPopupCategory.GENERAL
    }

    private fun resolveRoute(data: Map<String, String>): String? {
        val tripId = data["tripId"]
        val jobId = data["jobId"]
        val explicitRoute = data["route"]
        return when {
            !explicitRoute.isNullOrBlank() -> explicitRoute
            !tripId.isNullOrBlank() -> "intercity_detail/$tripId"
            !jobId.isNullOrBlank() -> "job_status/$jobId"
            data["type"]?.contains("sos", ignoreCase = true) == true -> "sos"
            else -> "notifications"
        }
    }
}
