package `in`.raahi.app.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * Re-arms automatic driving detection (ActivityTransition + foreground service when permitted)
 * after device reboot or app update without requiring the user to manually open Raahi.
 */
class BootAndPackageReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (
            action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == "android.intent.action.QUICKBOOT_POWERON"
        ) {
            Log.i("RaahiDriving", "BootAndPackageReceiver triggered ($action); re-arming auto drive detection")
            AutoDriveCoordinator.ensureMonitoringActive(context, fromForeground = false)
        }
    }
}
