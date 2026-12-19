package `in`.raahi.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import `in`.raahi.app.MainActivity
import `in`.raahi.app.R
import `in`.raahi.app.data.AutoDriveCoordinator
import `in`.raahi.app.data.DigitalGloveboxStore
import `in`.raahi.app.network.VehicleDto
import org.json.JSONArray
import java.util.Locale

data class RaahiWidgetSnapshot(
    val vehicleTitle: String,
    val odometerText: String,
    val fuelLabel: String,
    val fuelPriceText: String,
    val fuelStateText: String,
    val serviceLeftText: String,
    val serviceDueSoon: Boolean,
    val docsBadgeText: String,
    val docsNeedAttention: Boolean,
)

object RaahiWidgetUpdater {
    private val gson = Gson()

    fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext) ?: return
        val snapshot = loadSnapshot(appContext)

        val carIds = manager.getAppWidgetIds(ComponentName(appContext, RaahiCarPulseWidgetProvider::class.java))
        for (id in carIds) {
            manager.updateAppWidget(id, buildCarPulseViews(appContext, snapshot))
        }

        val qaIds = manager.getAppWidgetIds(ComponentName(appContext, RaahiQuickActionsWidgetProvider::class.java))
        for (id in qaIds) {
            manager.updateAppWidget(id, buildQuickActionsViews(appContext))
        }

        val fsIds = manager.getAppWidgetIds(ComponentName(appContext, RaahiFuelServiceWidgetProvider::class.java))
        for (id in fsIds) {
            manager.updateAppWidget(id, buildFuelServiceViews(appContext, snapshot))
        }
    }

    internal fun routePendingIntent(context: Context, requestCode: Int, route: String): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra("route", route)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    internal fun loadSnapshot(context: Context): RaahiWidgetSnapshot {
        val vehiclePrefs = context.getSharedPreferences("raahi_vehicles_store", Context.MODE_PRIVATE)
        val rawVehicles = vehiclePrefs.getString("saved_vehicles", null)
        val activeId = vehiclePrefs.getString("active_vehicle_id", null)
        val vehicle = runCatching {
            if (rawVehicles.isNullOrBlank()) null
            else {
                val type = object : TypeToken<List<VehicleDto>>() {}.type
                val list = gson.fromJson<List<VehicleDto>>(rawVehicles, type).orEmpty()
                list.firstOrNull { it.id == activeId } ?: list.firstOrNull()
            }
        }.getOrNull()

        val title = if (vehicle != null) {
            "RAAHI · ${vehicle.brand} ${vehicle.model}".trim()
        } else {
            "RAAHI · Add Vehicle"
        }
        val odoText = vehicle?.odometerKm?.takeIf { it >= 0 }?.let {
            String.format(Locale.getDefault(), "%,d km", it)
        } ?: "-- km"

        val fuelType = vehicle?.fuelType?.uppercase(Locale.ENGLISH) ?: "PETROL"
        val (fuelLabel, fuelPrice, fuelState) = loadCachedFuelRate(context, fuelType)

        val drivePrefs = context.getSharedPreferences(AutoDriveCoordinator.PREFS, Context.MODE_PRIVATE)
        val baselineKm = drivePrefs.getInt(AutoDriveCoordinator.KEY_SERVICE_BASELINE_KM, -1)
        val currentOdo = vehicle?.odometerKm ?: -1
        val (serviceText, dueSoon) = if (baselineKm >= 0 && currentOdo >= 0) {
            val remaining = (baselineKm + AutoDriveCoordinator.SERVICE_REMINDER_INTERVAL_KM) - currentOdo
            if (remaining <= 0) "Due now!" to true
            else String.format(Locale.getDefault(), "%,d km", remaining) to (remaining <= 1000)
        } else {
            "9,000 km" to false
        }

        val docSummary = DigitalGloveboxStore.summaryCounts(context)
        val docsBadge = if (docSummary.attentionCount > 0) {
            "${docSummary.attentionCount} due"
        } else {
            "${docSummary.savedCount}/${docSummary.totalCount} Docs"
        }

        return RaahiWidgetSnapshot(
            vehicleTitle = title,
            odometerText = odoText,
            fuelLabel = fuelLabel,
            fuelPriceText = fuelPrice,
            fuelStateText = fuelState,
            serviceLeftText = serviceText,
            serviceDueSoon = dueSoon,
            docsBadgeText = docsBadge,
            docsNeedAttention = docSummary.attentionCount > 0,
        )
    }

    private fun loadCachedFuelRate(context: Context, fuelType: String): Triple<String, String, String> {
        val raw = context.getSharedPreferences("raahi_live_fuel_cache", Context.MODE_PRIVATE)
            .getString("rates_json", null)
        if (!raw.isNullOrBlank()) {
            val parsed = runCatching {
                val arr = JSONArray(raw)
                if (arr.length() == 0) return@runCatching null
                // Prefer Delhi as national benchmark when user state isn't stored in prefs
                var chosen = arr.getJSONObject(0)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    if (obj.optString("state").equals("Delhi", ignoreCase = true)) {
                        chosen = obj
                        break
                    }
                }
                val state = chosen.optString("state", "India")
                val (label, value) = when {
                    fuelType.contains("DIESEL") -> "DIESEL" to chosen.optDouble("diesel", Double.NaN)
                    fuelType.contains("CNG") && chosen.has("cng") && !chosen.isNull("cng") ->
                        "CNG" to chosen.optDouble("cng", Double.NaN)
                    else -> "PETROL" to chosen.optDouble("petrol", Double.NaN)
                }
                if (value.isNaN()) null
                else Triple(label, String.format(Locale.US, "₹%.2f", value), "$state · Today")
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return Triple(if (fuelType.contains("DIESEL")) "DIESEL" else "PETROL", "--", "Tap for rates")
    }

    internal fun buildCarPulseViews(context: Context, snap: RaahiWidgetSnapshot): RemoteViews {
        return RemoteViews(context.packageName, R.layout.widget_car_pulse).apply {
            setTextViewText(R.id.widget_vehicle_title, snap.vehicleTitle)
            setTextViewText(R.id.widget_docs_badge, snap.docsBadgeText)
            setTextColor(R.id.widget_docs_badge, if (snap.docsNeedAttention) Color.parseColor("#FFFBBF24") else Color.parseColor("#FFCBD5E1"))
            setTextViewText(R.id.widget_odometer, snap.odometerText)
            setTextViewText(R.id.widget_fuel_label, snap.fuelLabel)
            setTextViewText(R.id.widget_fuel_price, snap.fuelPriceText)
            setTextViewText(R.id.widget_service_left, snap.serviceLeftText)
            setTextColor(R.id.widget_service_left, if (snap.serviceDueSoon) Color.parseColor("#FFF87171") else Color.parseColor("#FF34D399"))

            setOnClickPendingIntent(R.id.widget_root, routePendingIntent(context, 9101, "car_report_card"))
            setOnClickPendingIntent(R.id.widget_btn_sos, routePendingIntent(context, 9102, "sos"))
            setOnClickPendingIntent(R.id.widget_btn_ai, routePendingIntent(context, 9103, "ai_mechanic"))
            setOnClickPendingIntent(R.id.widget_btn_docs, routePendingIntent(context, 9104, "glovebox"))
        }
    }

    internal fun buildQuickActionsViews(context: Context): RemoteViews {
        return RemoteViews(context.packageName, R.layout.widget_quick_actions).apply {
            setOnClickPendingIntent(R.id.qa_btn_sos, routePendingIntent(context, 9201, "sos"))
            setOnClickPendingIntent(R.id.qa_btn_ai, routePendingIntent(context, 9202, "ai_mechanic"))
            setOnClickPendingIntent(R.id.qa_btn_help, routePendingIntent(context, 9203, "request_help"))
            setOnClickPendingIntent(R.id.qa_btn_docs, routePendingIntent(context, 9204, "glovebox"))
        }
    }

    internal fun buildFuelServiceViews(context: Context, snap: RaahiWidgetSnapshot): RemoteViews {
        return RemoteViews(context.packageName, R.layout.widget_fuel_service).apply {
            setTextViewText(R.id.fs_fuel_title, "RAAHI · ${snap.fuelLabel}")
            setTextViewText(R.id.fs_fuel_price, snap.fuelPriceText)
            setTextViewText(R.id.fs_fuel_state, snap.fuelStateText)
            setTextViewText(R.id.fs_odometer, "Odo: ${snap.odometerText}")
            setTextViewText(R.id.fs_service_left, "Service: ${snap.serviceLeftText}")
            setTextColor(R.id.fs_service_left, if (snap.serviceDueSoon) Color.parseColor("#FFF87171") else Color.parseColor("#FF34D399"))
            setOnClickPendingIntent(R.id.fs_root, routePendingIntent(context, 9301, "fuel_rates"))
        }
    }
}

class RaahiCarPulseWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val snap = RaahiWidgetUpdater.loadSnapshot(context)
        val views = RaahiWidgetUpdater.buildCarPulseViews(context, snap)
        for (id in appWidgetIds) manager.updateAppWidget(id, views)
    }
}

class RaahiQuickActionsWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val views = RaahiWidgetUpdater.buildQuickActionsViews(context)
        for (id in appWidgetIds) manager.updateAppWidget(id, views)
    }
}

class RaahiFuelServiceWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val snap = RaahiWidgetUpdater.loadSnapshot(context)
        val views = RaahiWidgetUpdater.buildFuelServiceViews(context, snap)
        for (id in appWidgetIds) manager.updateAppWidget(id, views)
    }
}
