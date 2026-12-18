package `in`.raahi.app.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.location.ActivityTransition
import com.google.android.gms.location.ActivityTransitionResult
import com.google.android.gms.location.DetectedActivity

/**
 * Receives Google Play Services ActivityTransition updates (IN_VEHICLE ENTER/EXIT)
 * so Raahi wakes up automatically when the user enters a vehicle even if the app was closed.
 */
class ActivityTransitionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null || !ActivityTransitionResult.hasResult(intent)) return
        val result = ActivityTransitionResult.extractResult(intent) ?: return

        for (event in result.transitionEvents) {
            if (event.activityType != DetectedActivity.IN_VEHICLE) continue
            when (event.transitionType) {
                ActivityTransition.ACTIVITY_TRANSITION_ENTER -> {
                    Log.i("RaahiDriving", "ActivityTransition: IN_VEHICLE ENTER detected")
                    val serviceStarted = if (AutoDriveCoordinator.hasLocationPermission(context)) {
                        DrivingTrackingService.sendCommand(
                            context = context,
                            action = DrivingTrackingService.ACTION_VEHICLE_TRANSITION_ENTER,
                        )
                    } else {
                        false
                    }
                    if (!serviceStarted) {
                        AutoDriveCoordinator.dispatchBackgroundTransitionPrompt(context)
                    }
                }
                ActivityTransition.ACTIVITY_TRANSITION_EXIT -> {
                    Log.i("RaahiDriving", "ActivityTransition: IN_VEHICLE EXIT detected")
                    if (DrivingTrackingService.isConfirmedDriving) {
                        DrivingTrackingService.sendCommand(
                            context = context,
                            action = DrivingTrackingService.ACTION_VEHICLE_TRANSITION_EXIT,
                        )
                    }
                }
            }
        }
    }
}
