package in.raahi.backend.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Recorded automatic (Bluetooth + GPS) or manual vehicle drive usage session.
 * Deduplicated per (user_id, client_trip_id) so offline sync retries never double-count.
 */
@Entity
@Table(name = "vehicle_drive_logs")
public class VehicleDriveLog {

    public enum DetectionSource { BLUETOOTH_GPS, GPS_ONLY, MANUAL }

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vehicle_id")
    private Vehicle vehicle;

    @Column(name = "client_trip_id", nullable = false, length = 80)
    private String clientTripId;

    @Enumerated(EnumType.STRING)
    @Column(name = "detection_source", nullable = false, length = 30)
    private DetectionSource detectionSource = DetectionSource.GPS_ONLY;

    @Column(name = "bluetooth_device_name", length = 120)
    private String bluetoothDeviceName;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "ended_at", nullable = false)
    private Instant endedAt;

    @Column(name = "distance_km", nullable = false, precision = 8, scale = 2)
    private BigDecimal distanceKm = BigDecimal.ZERO;

    @Column(name = "start_odometer_km")
    private Integer startOdometerKm;

    @Column(name = "end_odometer_km")
    private Integer endOdometerKm;

    @Column(name = "max_speed_kmh", precision = 6, scale = 2)
    private BigDecimal maxSpeedKmh;

    @Column(name = "avg_speed_kmh", precision = 6, scale = 2)
    private BigDecimal avgSpeedKmh;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public UUID getId() { return id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public Vehicle getVehicle() { return vehicle; }
    public void setVehicle(Vehicle vehicle) { this.vehicle = vehicle; }
    public String getClientTripId() { return clientTripId; }
    public void setClientTripId(String clientTripId) { this.clientTripId = clientTripId; }
    public DetectionSource getDetectionSource() { return detectionSource; }
    public void setDetectionSource(DetectionSource detectionSource) { this.detectionSource = detectionSource; }
    public String getBluetoothDeviceName() { return bluetoothDeviceName; }
    public void setBluetoothDeviceName(String bluetoothDeviceName) { this.bluetoothDeviceName = bluetoothDeviceName; }
    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }
    public Instant getEndedAt() { return endedAt; }
    public void setEndedAt(Instant endedAt) { this.endedAt = endedAt; }
    public BigDecimal getDistanceKm() { return distanceKm; }
    public void setDistanceKm(BigDecimal distanceKm) { this.distanceKm = distanceKm; }
    public Integer getStartOdometerKm() { return startOdometerKm; }
    public void setStartOdometerKm(Integer startOdometerKm) { this.startOdometerKm = startOdometerKm; }
    public Integer getEndOdometerKm() { return endOdometerKm; }
    public void setEndOdometerKm(Integer endOdometerKm) { this.endOdometerKm = endOdometerKm; }
    public BigDecimal getMaxSpeedKmh() { return maxSpeedKmh; }
    public void setMaxSpeedKmh(BigDecimal maxSpeedKmh) { this.maxSpeedKmh = maxSpeedKmh; }
    public BigDecimal getAvgSpeedKmh() { return avgSpeedKmh; }
    public void setAvgSpeedKmh(BigDecimal avgSpeedKmh) { this.avgSpeedKmh = avgSpeedKmh; }
    public Instant getCreatedAt() { return createdAt; }
}
