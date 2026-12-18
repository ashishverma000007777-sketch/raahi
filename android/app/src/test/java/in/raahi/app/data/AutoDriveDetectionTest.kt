package `in`.raahi.app.data

import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Comprehensive unit test suite for Auto Drive Detection state machine and lifecycle.
 * Tests cover:
 * 1. Initial monitoring state and permission gating.
 * 2. Continuous movement detection prompting user.
 * 3. Idempotent movement detection while awaiting confirmation.
 * 4. User acceptance activating exactly one unique driving session.
 * 5. User decline dismissing prompt without starting a trip or corrupting state.
 * 6. Manual stop completing the session without disabling auto monitoring.
 * 7. Standstill requirement preventing prompt-stop loops when stopped while moving.
 * 8. 15-minute continuous stationary rule completing the trip and scheduling alarm.
 * 9. Resumed movement cancelling the pending 15-minute auto-complete timer.
 * 10. Session ID isolation preventing old timer actions from completing newer trips.
 */
class AutoDriveDetectionTest {

    private var currentTime = 1_000_000L
    private var promptCount = 0
    private var lastDetectionId: String? = null
    private var completedTripReason: String? = null
    private var completedTripSessionId: String? = null
    private var scheduledTimerSession: String? = null
    private var cancelledTimerSession: String? = null

    private lateinit var stateMachine: AutoDriveStateMachine

    @Before
    fun setup() {
        currentTime = 1_000_000L
        promptCount = 0
        lastDetectionId = null
        completedTripReason = null
        completedTripSessionId = null
        scheduledTimerSession = null
        cancelledTimerSession = null

        stateMachine = AutoDriveStateMachine(
            speedThresholdMps = 2.8f,
            detectDurationMs = 8000L,
            declineCooldownMs = 10 * 60_000L,
            stopCooldownMs = 60_000L,
            stopAutoCompletionThresholdMs = 15 * 60_000L,
            clock = { currentTime },
            onPromptUser = { id ->
                promptCount++
                lastDetectionId = id
            },
            onTripCompleted = { sId, _, reason ->
                completedTripSessionId = sId
                completedTripReason = reason
            },
            onSchedule15MinTimer = { sId, _ -> scheduledTimerSession = sId },
            onCancel15MinTimer = { sId -> cancelledTimerSession = sId },
        )
    }

    @Test
    fun testInitialStateIsMonitoringWhenPermissionGranted() {
        assertEquals(AutoDriveState.MONITORING, stateMachine.state)
        assertNull(stateMachine.currentSessionId)
        assertFalse(stateMachine.isConfirmedDriving)
    }

    @Test
    fun testPermissionRequiredGating() {
        stateMachine.onPermissionChanged(false)
        assertEquals(AutoDriveState.PERMISSION_REQUIRED, stateMachine.state)

        // Movement detected while permission revoked should be rejected
        stateMachine.onSpeedUpdate(5.0f)
        currentTime += 10000L
        stateMachine.onSpeedUpdate(5.0f)
        assertEquals(0, promptCount)
        assertEquals(AutoDriveState.PERMISSION_REQUIRED, stateMachine.state)

        // Permission restored
        stateMachine.onPermissionChanged(true)
        assertEquals(AutoDriveState.MONITORING, stateMachine.state)
    }

    @Test
    fun testPromptTriggeredOnContinuousMovement() {
        // First speed fix starts movement timer
        stateMachine.onSpeedUpdate(4.0f)
        assertEquals(0, promptCount)
        assertEquals(AutoDriveState.MONITORING, stateMachine.state)

        // 8 seconds of continuous motion threshold reached
        currentTime += 8500L
        stateMachine.onSpeedUpdate(4.5f)

        assertEquals("Prompt must fire after continuous movement", 1, promptCount)
        assertNotNull(lastDetectionId)
        assertEquals(AutoDriveState.AWAITING_USER_CONFIRMATION, stateMachine.state)
    }

    @Test
    fun testIdempotentPromptingWhileAwaitingConfirmation() {
        stateMachine.onSpeedUpdate(4.0f)
        currentTime += 8500L
        stateMachine.onSpeedUpdate(4.5f)
        val initialDetectionId = lastDetectionId

        // Subsequent movement events while awaiting confirmation must not create new prompts
        currentTime += 5000L
        stateMachine.onSpeedUpdate(6.0f)
        assertEquals("Duplicate movement events must not re-prompt", 1, promptCount)
        assertEquals(initialDetectionId, stateMachine.currentDetectionId)
        assertEquals(AutoDriveState.AWAITING_USER_CONFIRMATION, stateMachine.state)
    }

    @Test
    fun testUserAcceptStartsExactlyOneSession() {
        stateMachine.onSpeedUpdate(4.0f)
        currentTime += 8500L
        stateMachine.onSpeedUpdate(4.5f)
        val detectionId = lastDetectionId

        val sessionId = stateMachine.confirmDrive(detectionId)
        assertNotNull("Session ID must be created on confirmation", sessionId)
        assertEquals(AutoDriveState.ACTIVE_DRIVE, stateMachine.state)
        assertTrue(stateMachine.isConfirmedDriving)
        assertEquals(sessionId, stateMachine.currentSessionId)
        assertNull("Pending detection ID must be cleared after confirmation", stateMachine.currentDetectionId)

        // Idempotent confirm must return existing session and not duplicate
        val duplicateSessionId = stateMachine.confirmDrive(detectionId)
        assertEquals(sessionId, duplicateSessionId)
    }

    @Test
    fun testUserDeclineDismissesPromptWithoutTrip() {
        stateMachine.onSpeedUpdate(4.0f)
        currentTime += 8500L
        stateMachine.onSpeedUpdate(4.5f)
        val detectionId = lastDetectionId

        val declined = stateMachine.declineDrive(detectionId)
        assertTrue(declined)
        assertEquals(AutoDriveState.MONITORING, stateMachine.state)
        assertFalse(stateMachine.isConfirmedDriving)
        assertNull(stateMachine.currentSessionId)
        assertNull(stateMachine.currentDetectionId)
    }

    @Test
    fun testManualStopEndsDriveAndPreservesMonitoring() {
        stateMachine.onSpeedUpdate(4.0f)
        currentTime += 8500L
        stateMachine.onSpeedUpdate(4.5f)
        val sessionId = stateMachine.confirmDrive(lastDetectionId)

        // Vehicle was in motion (5.0 m/s) when stop was pressed
        val stopped = stateMachine.stopDrive(currentSpeedMps = 5.0f)
        assertTrue(stopped)
        assertEquals("MANUAL_STOP", completedTripReason)
        assertEquals(sessionId, completedTripSessionId)
        assertEquals(AutoDriveState.MONITORING, stateMachine.state)
        assertFalse("Driving confirmed flag must be cleared", stateMachine.isConfirmedDriving)
        assertNull("Active session ID must be reset", stateMachine.currentSessionId)

        // Standstill requirement must prevent prompt while still in same movement
        currentTime += 70_000L // Past stop cooldown
        stateMachine.onSpeedUpdate(4.0f)
        currentTime += 9000L
        stateMachine.onSpeedUpdate(4.0f)
        assertEquals("Must not prompt while vehicle continues same motion after stop", 1, promptCount)

        // Vehicle stops (drops below threshold)
        stateMachine.onSpeedUpdate(0.5f)

        // Now subsequent drive begins
        stateMachine.onSpeedUpdate(3.5f)
        currentTime += 9000L
        stateMachine.onSpeedUpdate(4.0f)
        assertEquals("Subsequent independent drive must prompt user", 2, promptCount)
        assertEquals(AutoDriveState.AWAITING_USER_CONFIRMATION, stateMachine.state)
    }

    @Test
    fun testFifteenMinuteContinuousStationaryRule() {
        stateMachine.onSpeedUpdate(4.0f)
        currentTime += 8500L
        stateMachine.onSpeedUpdate(4.5f)
        val sessionId = stateMachine.confirmDrive(lastDetectionId)

        // Vehicle comes to a stop (speed < 0.8 m/s)
        stateMachine.onSpeedUpdate(0.2f)
        assertEquals(AutoDriveState.STOPPED_PENDING_COMPLETION, stateMachine.state)
        assertEquals(sessionId, scheduledTimerSession)

        // 5 minutes later: still stopped (< 15 min threshold)
        currentTime += 5 * 60_000L
        stateMachine.onSpeedUpdate(0.1f)
        assertEquals(AutoDriveState.STOPPED_PENDING_COMPLETION, stateMachine.state)
        assertNull("Trip must not complete at 5 minutes", completedTripReason)

        // 15 continuous minutes standstill reached
        currentTime += 10 * 60_000L + 1000L
        stateMachine.onSpeedUpdate(0.0f)

        assertEquals("15_MIN_IDLE", completedTripReason)
        assertEquals(sessionId, completedTripSessionId)
        assertEquals(AutoDriveState.MONITORING, stateMachine.state)
        assertFalse(stateMachine.isConfirmedDriving)
        assertNull(stateMachine.currentSessionId)
    }

    @Test
    fun testMovementResumesBeforeFifteenMinutesCancelsStopTimer() {
        stateMachine.onSpeedUpdate(4.0f)
        currentTime += 8500L
        stateMachine.onSpeedUpdate(4.5f)
        val sessionId = stateMachine.confirmDrive(lastDetectionId)

        // Vehicle stops
        stateMachine.onSpeedUpdate(0.0f)
        assertEquals(AutoDriveState.STOPPED_PENDING_COMPLETION, stateMachine.state)

        // Movement resumes after 6 minutes (speed >= 2.2 m/s)
        currentTime += 6 * 60_000L
        stateMachine.onSpeedUpdate(5.0f)
        assertEquals(AutoDriveState.ACTIVE_DRIVE, stateMachine.state)
        assertEquals(sessionId, cancelledTimerSession)

        // Alarm firing after 15 minutes from original stop must be rejected
        currentTime += 10 * 60_000L
        val timedOut = stateMachine.on15MinTimeout(sessionId!!)
        assertFalse("Cancelled timer must not complete the trip", timedOut)
        assertEquals(AutoDriveState.ACTIVE_DRIVE, stateMachine.state)
    }

    @Test
    fun testOldTimerCannotCompleteNewerTrip() {
        stateMachine.onSpeedUpdate(4.0f)
        currentTime += 8500L
        stateMachine.onSpeedUpdate(4.5f)
        val session1 = stateMachine.confirmDrive(lastDetectionId)

        // Trip 1 stopped manually
        stateMachine.stopDrive(currentSpeedMps = 0.0f)

        // Cooldown passed
        currentTime += 70_000L

        // Trip 2 begins later
        stateMachine.onSpeedUpdate(4.0f)
        currentTime += 8500L
        stateMachine.onSpeedUpdate(5.0f)
        val session2 = stateMachine.confirmDrive(lastDetectionId)
        assertNotEquals(session1, session2)

        // Old alarm from Trip 1 arrives targeting session1
        val timeoutTrip1 = stateMachine.on15MinTimeout(session1!!)
        assertFalse("Alarm targeting old session must not affect active session", timeoutTrip1)
        assertEquals(AutoDriveState.ACTIVE_DRIVE, stateMachine.state)
        assertEquals(session2, stateMachine.currentSessionId)
    }

    @Test
    fun testStaleConfirmationNotRestoredOnAppRestart() {
        var expiredCount = 0
        val sm = AutoDriveStateMachine(
            clock = { currentTime },
            confirmationTimeoutMs = 120_000L,
            onPromptExpired = { expiredCount++ },
        )

        // Legacy or expired detection (>2 min old) must NOT resurrect the popup on app open
        sm.restore(
            persistedState = AutoDriveState.AWAITING_USER_CONFIRMATION,
            sessionId = null,
            detectionId = "old-det-1",
            tripStart = 0L,
            stationaryTime = 0L,
            declineTime = 0L,
            stopTime = 0L,
            standstillReq = false,
            hasPermission = true,
            detectionTime = currentTime - 180_000L,
        )
        assertEquals(AutoDriveState.MONITORING, sm.state)
        assertNull(sm.currentDetectionId)

        // Missing detectionTime (legacy SharedPreferences) must also reset cleanly
        sm.restore(
            persistedState = AutoDriveState.AWAITING_USER_CONFIRMATION,
            sessionId = null,
            detectionId = "old-det-2",
            tripStart = 0L,
            stationaryTime = 0L,
            declineTime = 0L,
            stopTime = 0L,
            standstillReq = false,
            hasPermission = true,
            detectionTime = 0L,
        )
        assertEquals(AutoDriveState.MONITORING, sm.state)
        assertNull(sm.currentDetectionId)
        assertEquals(0, expiredCount)
    }

    @Test
    fun testIsolatedGpsSpikesWithGapDoNotTriggerDrivingPrompt() {
        var prompts = 0
        val sm = AutoDriveStateMachine(
            clock = { currentTime },
            speedThresholdMps = 2.78f,
            detectDurationMs = 20_000L,
            minMovingSamples = 4,
            maxSampleGapMs = 12_000L,
            onPromptUser = { prompts++ },
        )

        // Single noisy fix at t=0, then 25s gap, then single noisy fix -> must NOT trigger
        sm.onSpeedUpdate(4.0f)
        currentTime += 25_000L
        sm.onSpeedUpdate(4.0f)
        assertEquals(0, prompts)
        assertEquals(AutoDriveState.MONITORING, sm.state)

        // Continuous real driving (>= 4 fixes over > 20s with <= 12s gaps at >= 10 km/h) -> MUST trigger
        repeat(4) {
            currentTime += 7_000L
            sm.onSpeedUpdate(3.5f)
        }
        assertEquals(1, prompts)
        assertEquals(AutoDriveState.AWAITING_USER_CONFIRMATION, sm.state)
    }

    @Test
    fun testUnansweredPromptExpiresAfterTimeout() {
        var expired = 0
        val sm = AutoDriveStateMachine(
            clock = { currentTime },
            speedThresholdMps = 2.78f,
            detectDurationMs = 10_000L,
            minMovingSamples = 2,
            confirmationTimeoutMs = 120_000L,
            onPromptExpired = { expired++ },
        )
        sm.onSpeedUpdate(5.0f)
        currentTime += 11_000L
        sm.onSpeedUpdate(5.0f)
        assertEquals(AutoDriveState.AWAITING_USER_CONFIRMATION, sm.state)

        currentTime += 121_000L
        assertTrue(sm.checkConfirmationTimeout())
        assertEquals(1, expired)
        assertEquals(AutoDriveState.MONITORING, sm.state)
        assertNull(sm.currentDetectionId)
    }

    @Test
    fun testBluetoothPlusGpsSpeedAutoStartsTripWithoutPrompt() {
        var autoStartedSession: String? = null
        var autoStartedSource: String? = null
        val sm = AutoDriveStateMachine(
            clock = { currentTime },
            speedThresholdMps = 2.78f,
            detectDurationMs = 15_000L,
            bluetoothDetectDurationMs = 8_000L,
            minMovingSamples = 2,
            onPromptUser = { promptCount++ },
            onAutoStartTrip = { sid, src ->
                autoStartedSession = sid
                autoStartedSource = src
            },
        )

        // Car Bluetooth connects while parked (0 speed) -> must NOT start yet
        sm.onBluetoothConnectionChanged(true)
        sm.onSpeedUpdate(0.0f)
        assertEquals(AutoDriveState.MONITORING, sm.state)
        assertNull(autoStartedSession)

        // Vehicle starts driving > 10 km/h for >= 8s -> auto-starts immediately without prompt!
        sm.onSpeedUpdate(4.2f)
        currentTime += 9_000L
        sm.onSpeedUpdate(6.5f)

        assertEquals(0, promptCount)
        assertNotNull(autoStartedSession)
        assertEquals("BLUETOOTH_GPS", autoStartedSource)
        assertEquals(AutoDriveState.ACTIVE_DRIVE, sm.state)
        assertTrue(sm.isConfirmedDriving)
    }

    @Test
    fun testTrafficSignalsNeverTerminateTripWhileCarBluetoothConnected() {
        var completedReason: String? = null
        val sm = AutoDriveStateMachine(
            clock = { currentTime },
            speedThresholdMps = 2.78f,
            bluetoothDetectDurationMs = 5_000L,
            bluetoothDisconnectGraceMs = 90_000L,
            stopAutoCompletionThresholdMs = 15 * 60_000L,
            minMovingSamples = 2,
            onTripCompleted = { _, _, reason -> completedReason = reason },
        )

        sm.onBluetoothConnectionChanged(true)
        sm.onSpeedUpdate(5.0f)
        currentTime += 6_000L
        sm.onSpeedUpdate(5.5f)
        assertEquals(AutoDriveState.ACTIVE_DRIVE, sm.state)

        // Stopped at long traffic signal for 4 minutes while car BT stays connected
        sm.onSpeedUpdate(0.0f)
        currentTime += 4 * 60_000L
        sm.onSpeedUpdate(0.0f)
        assertFalse(sm.checkTripCompletionTimeouts())
        assertNull(completedReason)
        assertTrue(sm.isConfirmedDriving)

        // Even after 18 minutes in extreme jam with BT still connected, trip must remain alive
        currentTime += 14 * 60_000L
        sm.onSpeedUpdate(0.0f)
        assertFalse(sm.checkTripCompletionTimeouts())
        assertNull(completedReason)
        assertTrue(sm.isConfirmedDriving)

        // Traffic moves again -> seamlessly back to ACTIVE_DRIVE
        sm.onSpeedUpdate(4.5f)
        assertEquals(AutoDriveState.ACTIVE_DRIVE, sm.state)

        // User parks and turns off car (BT disconnects) and stays stationary for 95s -> trip completes cleanly
        sm.onSpeedUpdate(0.0f)
        sm.onBluetoothConnectionChanged(false)
        currentTime += 95_000L
        assertTrue(sm.checkTripCompletionTimeouts())
        assertEquals("BLUETOOTH_DISCONNECTED", completedReason)
        assertEquals(AutoDriveState.MONITORING, sm.state)
    }

    @Test
    fun testTemporaryGpsLossDoesNotDropActiveDrive() {
        var completedReason: String? = null
        val sm = AutoDriveStateMachine(
            clock = { currentTime },
            speedThresholdMps = 2.78f,
            bluetoothDetectDurationMs = 5_000L,
            bluetoothDisconnectGraceMs = 90_000L,
            stopAutoCompletionThresholdMs = 15 * 60_000L,
            minMovingSamples = 2,
            onTripCompleted = { _, _, reason -> completedReason = reason },
        )

        sm.onBluetoothConnectionChanged(true)
        sm.onSpeedUpdate(6.0f)
        currentTime += 6_000L
        sm.onSpeedUpdate(7.0f)
        assertEquals(AutoDriveState.ACTIVE_DRIVE, sm.state)

        // 90s tunnel GPS blackout (no speed callbacks at all)
        currentTime += 90_000L
        assertFalse(sm.checkTripCompletionTimeouts())
        assertNull(completedReason)
        assertEquals(AutoDriveState.ACTIVE_DRIVE, sm.state)

        // GPS signal returns at highway speed
        sm.onSpeedUpdate(12.0f)
        assertEquals(AutoDriveState.ACTIVE_DRIVE, sm.state)
        assertTrue(sm.isConfirmedDriving)
    }
}
