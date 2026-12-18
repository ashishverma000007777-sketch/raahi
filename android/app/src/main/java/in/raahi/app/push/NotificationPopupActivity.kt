package `in`.raahi.app.push

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dagger.hilt.android.AndroidEntryPoint
import `in`.raahi.app.MainActivity
import `in`.raahi.app.data.InAppNotificationPopupManager
import `in`.raahi.app.data.NotificationPopupCategory
import `in`.raahi.app.data.RaahiNotificationPopupData
import `in`.raahi.app.ui.components.RaahiNotificationFullScreenPopup
import `in`.raahi.app.ui.theme.RaahiTheme
import java.util.UUID
import javax.inject.Inject

/**
 * Dedicated full-size popup Activity launched when a notification arrives while the app
 * is backgrounded or on the lock screen, so the popup appears immediately without waiting
 * for a tray tap.
 */
@AndroidEntryPoint
class NotificationPopupActivity : ComponentActivity() {

    @Inject lateinit var popupManager: InAppNotificationPopupManager

    companion object {
        const val EXTRA_POPUP_ID = "popup_id"
        const val EXTRA_TITLE = "popup_title"
        const val EXTRA_BODY = "popup_body"
        const val EXTRA_CATEGORY = "popup_category"
        const val EXTRA_ROUTE = "popup_route"
        const val EXTRA_ACTION_LABEL = "popup_action_label"
    }

    private var currentPopup by mutableStateOf<RaahiNotificationPopupData?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        currentPopup = extractPopup(intent)
        if (currentPopup == null) {
            finish()
            return
        }

        setContent {
            RaahiTheme {
                currentPopup?.let { data ->
                    RaahiNotificationFullScreenPopup(
                        popup = data,
                        onPrimaryAction = {
                            popupManager.dismissCurrent()
                            val mainIntent = Intent(this, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                                if (!data.route.isNullOrBlank()) {
                                    putExtra("route", data.route)
                                }
                            }
                            startActivity(mainIntent)
                            finish()
                        },
                        onDismiss = {
                            popupManager.dismissCurrent()
                            finish()
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val next = extractPopup(intent)
        if (next != null) {
            currentPopup = next
        }
    }

    private fun extractPopup(intent: Intent?): RaahiNotificationPopupData? {
        if (intent == null) return null
        val title = intent.getStringExtra(EXTRA_TITLE)?.takeIf { it.isNotBlank() } ?: return null
        val body = intent.getStringExtra(EXTRA_BODY).orEmpty()
        val id = intent.getStringExtra(EXTRA_POPUP_ID) ?: UUID.randomUUID().toString()
        val cat = runCatching {
            NotificationPopupCategory.valueOf(intent.getStringExtra(EXTRA_CATEGORY).orEmpty())
        }.getOrDefault(NotificationPopupCategory.GENERAL)
        val route = intent.getStringExtra(EXTRA_ROUTE)
        val actionLabel = intent.getStringExtra(EXTRA_ACTION_LABEL)?.takeIf { it.isNotBlank() } ?: "View Details"
        return RaahiNotificationPopupData(
            id = id,
            category = cat,
            title = title,
            body = body,
            route = route,
            actionLabel = actionLabel,
        )
    }
}
