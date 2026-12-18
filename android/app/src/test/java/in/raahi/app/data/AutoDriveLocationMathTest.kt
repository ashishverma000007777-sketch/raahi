package `in`.raahi.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoDriveLocationMathTest {

    @Test
    fun testColdGpsZeroSpeedFallsBackToDerivedSpeedWhenMoving() {
        // Real-world Android bug: FusedLocationProvider reports hasSpeed=true, speed=0f while car moves 36m in 3s
        val speed = AutoDriveLocationMath.computeEffectiveSpeedMps(
            hasGpsSpeed = true,
            gpsSpeedMps = 0.0f,
            accuracyMeters = 12f,
            prevAccuracyMeters = 15f,
            distanceMeters = 36f,
            deltaMs = 3_000L,
        )
        assertEquals(12.0f, speed, 0.01f)

        val usable = AutoDriveLocationMath.isSampleUsableForDetection(
            hasGpsSpeed = true,
            gpsSpeedMps = 0.0f,
            accuracyMeters = 12f,
            prevAccuracyMeters = 15f,
            distanceMeters = 36f,
            deltaMs = 3_000L,
        )
        assertTrue(usable)
    }

    @Test
    fun testGenuineStationaryFixReportsZeroAndRemainsUsableToResetStreak() {
        val speed = AutoDriveLocationMath.computeEffectiveSpeedMps(
            hasGpsSpeed = true,
            gpsSpeedMps = 0.0f,
            accuracyMeters = 10f,
            prevAccuracyMeters = 10f,
            distanceMeters = 0.8f,
            deltaMs = 3_000L,
        )
        assertEquals(0.0f, speed, 0.01f)

        val usable = AutoDriveLocationMath.isSampleUsableForDetection(
            hasGpsSpeed = true,
            gpsSpeedMps = 0.0f,
            accuracyMeters = 10f,
            prevAccuracyMeters = 10f,
            distanceMeters = 0.8f,
            deltaMs = 3_000L,
        )
        assertTrue(usable)
    }

    @Test
    fun testIndoorPoorAccuracyDerivedJitterIsRejected() {
        val usable = AutoDriveLocationMath.isSampleUsableForDetection(
            hasGpsSpeed = false,
            gpsSpeedMps = 0.0f,
            accuracyMeters = 45f,
            prevAccuracyMeters = 40f,
            distanceMeters = 18f,
            deltaMs = 3_000L,
        )
        assertFalse(usable)
    }

    @Test
    fun testDopplerSpeedAcceptedUpTo65mAccuracy() {
        val speed = AutoDriveLocationMath.computeEffectiveSpeedMps(
            hasGpsSpeed = true,
            gpsSpeedMps = 8.5f,
            accuracyMeters = 58f,
            prevAccuracyMeters = 55f,
            distanceMeters = 20f,
            deltaMs = 3_000L,
        )
        assertEquals(8.5f, speed, 0.01f)

        val usable = AutoDriveLocationMath.isSampleUsableForDetection(
            hasGpsSpeed = true,
            gpsSpeedMps = 8.5f,
            accuracyMeters = 58f,
            prevAccuracyMeters = 55f,
            distanceMeters = 20f,
            deltaMs = 3_000L,
        )
        assertTrue(usable)
    }

    @Test
    fun testGpsTeleportSpikeIsRejected() {
        val speed = AutoDriveLocationMath.computeEffectiveSpeedMps(
            hasGpsSpeed = false,
            gpsSpeedMps = 0.0f,
            accuracyMeters = 10f,
            prevAccuracyMeters = 10f,
            distanceMeters = 500f,
            deltaMs = 2_000L, // 250 m/s unrealistic
        )
        assertEquals(0.0f, speed, 0.01f)
    }

    @Test
    fun testFreshnessUsesMonotonicElapsedRealtimeDespiteUtcClockSkew() {
        val nowMs = 1_700_000_000_000L
        val nowElapsedNanos = 500_000_000_000L
        // Fix arrived 4 seconds ago monotonically, even though UTC locationTimeMs is 60s skewed
        val fresh = AutoDriveLocationMath.isLocationFresh(
            locationElapsedNanos = nowElapsedNanos - 4_000_000_000L,
            currentElapsedNanos = nowElapsedNanos,
            locationTimeMs = nowMs - 60_000L,
            currentTimeMs = nowMs,
        )
        assertTrue(fresh)

        // Fix older than 30 seconds monotonically must be rejected
        val stale = AutoDriveLocationMath.isLocationFresh(
            locationElapsedNanos = nowElapsedNanos - 35_000_000_000L,
            currentElapsedNanos = nowElapsedNanos,
            locationTimeMs = nowMs - 2_000L,
            currentTimeMs = nowMs,
        )
        assertFalse(stale)
    }

    @Test
    fun test15SecondServiceConfigurationTriggersPromptWithColdGpsDerivedSpeed() {
        var currentTime = 2_000_000L
        var prompts = 0
        val sm = AutoDriveStateMachine(
            clock = { currentTime },
            speedThresholdMps = 2.78f,
            detectDurationMs = 15_000L,
            minMovingSamples = 3,
            maxSampleGapMs = 20_000L,
            onPromptUser = { prompts++ },
        )

        // 4 samples over 18 seconds where GPS hasSpeed=true, speed=0f, derived speed = 10 m/s
        repeat(4) { idx ->
            val speed = AutoDriveLocationMath.computeEffectiveSpeedMps(
                hasGpsSpeed = true,
                gpsSpeedMps = 0f,
                accuracyMeters = 15f,
                prevAccuracyMeters = 15f,
                distanceMeters = 60f,
                deltaMs = 6_000L,
            )
            sm.onSpeedUpdate(speed)
            if (idx < 3) currentTime += 6_000L
        }

        assertEquals(1, prompts)
        assertEquals(AutoDriveState.AWAITING_USER_CONFIRMATION, sm.state)
    }
}
