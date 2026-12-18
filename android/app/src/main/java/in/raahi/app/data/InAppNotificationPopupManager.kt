package `in`.raahi.app.data

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import dagger.hilt.android.qualifiers.ApplicationContext
import `in`.raahi.app.push.NotificationPopupActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

enum class NotificationPopupCategory {
    INTERCITY_TRIP,
    JOB_UPDATE,
    SOS_ALERT,
    GENERAL,
}

data class RaahiNotificationPopupData(
    val id: String = UUID.randomUUID().toString(),
    val category: NotificationPopupCategory = NotificationPopupCategory.GENERAL,
    val title: String,
    val body: String,
    val route: String? = null,
    val actionLabel: String = "View Details",
    val trayNotificationId: Int? = null,
    val receivedAtMs: Long = System.currentTimeMillis(),
)

/**
 * Coordinates immediate full-size notification popups upon receipt (FCM or WebSocket),
 * ensuring popups appear right away instead of waiting for a notification tray click.
 */
@Singleton
class InAppNotificationPopupManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val _activePopup = MutableStateFlow<RaahiNotificationPopupData?>(null)
    val activePopup: StateFlow<RaahiNotificationPopupData?> = _activePopup.asStateFlow()

    private val suppressionCache = AlertSuppressionCache(maxSize = 150, ttlMs = 5 * 60 * 1000L)

    @Volatile
    var isAppInForeground: Boolean = false

    fun showOnReceipt(data: RaahiNotificationPopupData, launchPopupActivityIfBackground: Boolean = true) {
        if (suppressionCache.isDismissed(data.id)) return
        _activePopup.value = data

        // Play the category-specific chime when surfaced directly in-app without a tray notification
        if (data.trayNotificationId == null) {
            when (data.category) {
                NotificationPopupCategory.INTERCITY_TRIP ->
                    `in`.raahi.app.push.RaahiNotificationSounds.playOnce(
                        context,
                        `in`.raahi.app.push.RaahiNotificationSounds.rawResForIntercityRide()
                    )
                NotificationPopupCategory.JOB_UPDATE, NotificationPopupCategory.SOS_ALERT ->
                    `in`.raahi.app.push.RaahiNotificationSounds.playOnce(
                        context,
                        `in`.raahi.app.push.RaahiNotificationSounds.rawResForRoadsideHelp()
                    )
                NotificationPopupCategory.GENERAL -> Unit
            }
        }

        if (launchPopupActivityIfBackground && !isAppInForeground && canLaunchFromBackground()) {
            runCatching {
                val popupIntent = Intent(context, NotificationPopupActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(NotificationPopupActivity.EXTRA_POPUP_ID, data.id)
                    putExtra(NotificationPopupActivity.EXTRA_TITLE, data.title)
                    putExtra(NotificationPopupActivity.EXTRA_BODY, data.body)
                    putExtra(NotificationPopupActivity.EXTRA_CATEGORY, data.category.name)
                    putExtra(NotificationPopupActivity.EXTRA_ACTION_LABEL, data.actionLabel)
                    if (!data.route.isNullOrBlank()) {
                        putExtra(NotificationPopupActivity.EXTRA_ROUTE, data.route)
                    }
                }
                context.startActivity(popupIntent)
            }
        }
    }

    private fun canLaunchFromBackground(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return true
        return Settings.canDrawOverlays(context)
    }

    fun dismissCurrent() {
        _activePopup.value?.let { current ->
            suppressionCache.markDismissed(current.id)
            current.trayNotificationId?.let { tid ->
                runCatching {
                    (context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)?.cancel(tid)
                }
            }
        }
        _activePopup.value = null
    }
}
