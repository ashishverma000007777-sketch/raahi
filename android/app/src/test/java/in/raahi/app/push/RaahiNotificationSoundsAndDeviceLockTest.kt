package `in`.raahi.app.push

import `in`.raahi.app.data.AutoDriveCoordinator
import `in`.raahi.app.data.DeviceIdentityProvider
import `in`.raahi.app.data.IncomingJobAlertManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class RaahiNotificationSoundsAndDeviceLockTest {

    @Test
    fun `notification tones and channels are distinct across odometer, roadside, and intercity`() {
        val odoRes = RaahiNotificationSounds.rawResForOdometerSync()
        val roadRes = RaahiNotificationSounds.rawResForRoadsideHelp()
        val cityRes = RaahiNotificationSounds.rawResForIntercityRide()

        assertNotEquals(odoRes, roadRes)
        assertNotEquals(odoRes, cityRes)
        assertNotEquals(roadRes, cityRes)

        val channels = setOf(
            AutoDriveCoordinator.ALERT_CHANNEL_ID,
            AutoDriveCoordinator.ODOMETER_SYNC_CHANNEL_ID,
            IncomingJobAlertManager.CHANNEL_ID,
            CHANNEL_INTERCITY_ALERTS,
            CHANNEL_ROADSIDE_UPDATES,
        )
        assertEquals(5, channels.size)
    }

    @Test
    fun `device phone normalization extracts last 10 digits consistently`() {
        assertEquals("9876543210", DeviceIdentityProvider.normalizeLast10("+91 98765-43210"))
        assertEquals("9876543210", DeviceIdentityProvider.normalizeLast10("9876543210"))
    }
}
