package `in`.raahi.app.data

import `in`.raahi.app.network.VehicleDriveLogDto
import `in`.raahi.app.push.RaahiNotifications
import org.junit.Assert.*
import org.junit.Test

class OfflineDriveSyncAndNotificationTest {

    @Test
    fun `buildDriveRecord computes accurate rounded distance and end odometer`() {
        val rec = OfflineDriveSyncManager.buildDriveRecord(
            sessionId = "sess-42",
            detectionSource = "BLUETOOTH_GPS",
            bluetoothDeviceName = "Hyundai Creta",
            startedAtMs = 1_700_000_000_000L,
            endedAtMs = 1_700_001_800_000L, // 30 minutes
            distanceKm = 24.346,
            startOdometerKm = 15200,
            maxSpeedMps = 22.0f,
        )

        assertEquals("sess-42", rec.clientTripId)
        assertEquals("BLUETOOTH_GPS", rec.detectionSource)
        assertEquals("Hyundai Creta", rec.bluetoothDeviceName)
        assertEquals(24.35, rec.distanceKm, 0.001)
        assertEquals(15224, rec.endOdometerKm)
        assertEquals(false, rec.synced)
    }

    @Test
    fun `toMergedDisplayList deduplicates synced remote drives against local offline queue`() {
        val local = listOf(
            PendingDriveRecord(
                clientTripId = "trip-1",
                detectionSource = "BLUETOOTH_GPS",
                bluetoothDeviceName = "Swift BT",
                startedAtIso = "2026-12-17T10:00:00Z",
                endedAtIso = "2026-12-17T10:30:00Z",
                distanceKm = 12.5,
                startOdometerKm = 10000,
                endOdometerKm = 10013,
                synced = false,
            ),
            PendingDriveRecord(
                clientTripId = "trip-2",
                detectionSource = "GPS_ONLY",
                bluetoothDeviceName = null,
                startedAtIso = "2026-12-17T12:00:00Z",
                endedAtIso = "2026-12-17T12:20:00Z",
                distanceKm = 6.2,
                startOdometerKm = 10013,
                endOdometerKm = 10019,
                synced = false,
            )
        )
        val remote = listOf(
            VehicleDriveLogDto(
                id = "server-uuid-1",
                clientTripId = "trip-1",
                detectionSource = "BLUETOOTH_GPS",
                bluetoothDeviceName = "Swift BT",
                startedAt = "2026-12-17T10:00:00Z",
                endedAt = "2026-12-17T10:30:00Z",
                distanceKm = 12.5,
                startOdometerKm = 10000,
                endOdometerKm = 10013,
            )
        )

        val merged = OfflineDriveSyncManager.toMergedDisplayList(remote, local)
        assertEquals(2, merged.size)
        assertEquals("trip-2", merged[0].first.clientTripId)
        assertFalse(merged[0].second)
        assertEquals("trip-1", merged[1].first.clientTripId)
        assertTrue(merged[1].second)
    }

    @Test
    fun `notification receipt maps to structured full-size popup without requiring tap`() {
        val intercity = RaahiNotifications.toPopupData(
            title = "New Intercity Trip",
            body = "Delhi to Jaipur posted",
            data = mapOf("type" to "intercity_new_trip", "tripId" to "trip-99")
        )
        assertEquals(NotificationPopupCategory.INTERCITY_TRIP, intercity.category)
        assertEquals("intercity_detail/trip-99", intercity.route)
        assertEquals("View Trip", intercity.actionLabel)

        val sos = RaahiNotifications.toPopupData(
            title = "SOS Nearby",
            body = "Motorist needs help",
            data = mapOf("type" to "sos_alert", "notificationId" to "notif-1")
        )
        assertEquals(NotificationPopupCategory.SOS_ALERT, sos.category)
        assertEquals("sos", sos.route)
        assertEquals("notif-1", sos.id)
    }

    @Test
    fun `service reminder fires once after 9000 km driven from set odometer`() {
        assertFalse(AutoDriveCoordinator.shouldSendServiceReminder(baselineKm = -1, currentOdometerKm = 20000, lastNotifiedBaselineKm = -1))
        assertFalse(AutoDriveCoordinator.shouldSendServiceReminder(baselineKm = 10000, currentOdometerKm = 18999, lastNotifiedBaselineKm = -1))
        assertTrue(AutoDriveCoordinator.shouldSendServiceReminder(baselineKm = 10000, currentOdometerKm = 19000, lastNotifiedBaselineKm = -1))
        assertTrue(AutoDriveCoordinator.shouldSendServiceReminder(baselineKm = 10000, currentOdometerKm = 19500, lastNotifiedBaselineKm = -1))
        assertFalse(AutoDriveCoordinator.shouldSendServiceReminder(baselineKm = 10000, currentOdometerKm = 20000, lastNotifiedBaselineKm = 10000))
        // After resetting baseline to a new odometer reading (e.g. edited or post-service), remind again after +9000 km
        assertTrue(AutoDriveCoordinator.shouldSendServiceReminder(baselineKm = 20000, currentOdometerKm = 29000, lastNotifiedBaselineKm = 10000))
    }
}
