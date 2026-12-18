package `in`.raahi.app.data

/**
 * Pure, deterministic GPS speed & freshness calculations for automatic driving detection.
 * Kept framework-free so edge cases (cold GPS zero-speed, clock skew, indoor jitter) can be
 * thoroughly verified in JVM unit tests.
 */
object AutoDriveLocationMath {

    const val DEFAULT_MAX_FIX_AGE_MS = 30_000L
    const val DEFAULT_MAX_REALISTIC_SPEED_MPS = 55f
    const val MAX_DOPPLER_ACCURACY_METERS = 65f
    const val MAX_DERIVED_ACCURACY_METERS = 35f
    const val MIN_DERIVED_DISTANCE_METERS = 5f
    const val MIN_DERIVED_DELTA_MS = 1_000L
    const val MAX_DERIVED_DELTA_MS = 25_000L
    const val MIN_RELIABLE_DOPPLER_MPS = 0.3f

    /**
     * Checks fix freshness preferring monotonic [locationElapsedNanos] to avoid rejecting valid
     * GPS fixes due to UTC wall-clock drift or leap-second skew.
     */
    fun isLocationFresh(
        locationElapsedNanos: Long,
        currentElapsedNanos: Long,
        locationTimeMs: Long,
        currentTimeMs: Long,
        maxAgeMs: Long = DEFAULT_MAX_FIX_AGE_MS,
    ): Boolean {
        if (locationElapsedNanos > 0L && currentElapsedNanos >= locationElapsedNanos) {
            val ageMs = (currentElapsedNanos - locationElapsedNanos) / 1_000_000L
            return ageMs in 0L..maxAgeMs
        }
        val wallAgeMs = currentTimeMs - locationTimeMs
        return wallAgeMs in -5_000L..maxAgeMs
    }

    /**
     * Computes effective vehicle speed in m/s.
     *
     * On many Android devices, FusedLocationProvider emits fixes with `hasSpeed() == true` and
     * `speed == 0.0f` during cold GPS lock or provider handoff even while the vehicle is moving.
     * When Doppler speed is absent or near-zero (`<= 0.3 m/s`), falls back to displacement-derived
     * speed if both consecutive fixes have tight accuracy (`<= 35m`) and realistic movement (`>= 5m`).
     */
    fun computeEffectiveSpeedMps(
        hasGpsSpeed: Boolean,
        gpsSpeedMps: Float,
        accuracyMeters: Float,
        prevAccuracyMeters: Float?,
        distanceMeters: Float,
        deltaMs: Long,
        maxRealisticSpeedMps: Float = DEFAULT_MAX_REALISTIC_SPEED_MPS,
    ): Float {
        val canDerive = prevAccuracyMeters != null &&
            accuracyMeters <= MAX_DERIVED_ACCURACY_METERS &&
            prevAccuracyMeters <= MAX_DERIVED_ACCURACY_METERS &&
            deltaMs in MIN_DERIVED_DELTA_MS..MAX_DERIVED_DELTA_MS &&
            distanceMeters >= MIN_DERIVED_DISTANCE_METERS

        val derivedSpeed = if (canDerive) {
            val rawDerived = distanceMeters / (deltaMs / 1000f)
            if (rawDerived <= maxRealisticSpeedMps) rawDerived else 0f
        } else {
            0f
        }

        if (hasGpsSpeed && gpsSpeedMps > MIN_RELIABLE_DOPPLER_MPS && gpsSpeedMps <= maxRealisticSpeedMps) {
            return gpsSpeedMps
        }
        if (derivedSpeed > 0f) {
            return derivedSpeed
        }
        return if (hasGpsSpeed && gpsSpeedMps in 0f..maxRealisticSpeedMps) gpsSpeedMps else 0f
    }

    /**
     * Determines whether a location sample is reliable enough to feed into [AutoDriveStateMachine]
     * during pre-confirmation monitoring.
     */
    fun isSampleUsableForDetection(
        hasGpsSpeed: Boolean,
        gpsSpeedMps: Float,
        accuracyMeters: Float,
        prevAccuracyMeters: Float?,
        distanceMeters: Float,
        deltaMs: Long,
    ): Boolean {
        val reliableDopplerMoving = hasGpsSpeed &&
            gpsSpeedMps > MIN_RELIABLE_DOPPLER_MPS &&
            accuracyMeters <= MAX_DOPPLER_ACCURACY_METERS

        val reliableDerivedMovement = prevAccuracyMeters != null &&
            accuracyMeters <= MAX_DERIVED_ACCURACY_METERS &&
            prevAccuracyMeters <= MAX_DERIVED_ACCURACY_METERS &&
            deltaMs in MIN_DERIVED_DELTA_MS..MAX_DERIVED_DELTA_MS &&
            distanceMeters >= MIN_DERIVED_DISTANCE_METERS

        val reliableStationaryFix = hasGpsSpeed &&
            gpsSpeedMps <= MIN_RELIABLE_DOPPLER_MPS &&
            accuracyMeters <= 45f

        return reliableDopplerMoving || reliableDerivedMovement || reliableStationaryFix
    }
}
