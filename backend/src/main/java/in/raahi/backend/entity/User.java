package in.raahi.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "firebase_uid", nullable = false, unique = true)
    private String firebaseUid;

    @Column(unique = true)
    private String phone;

    private String email;

    @Column(name = "email_verified")
    private boolean emailVerified = false;
    private String name;

    @Column(name = "profile_photo")
    private String profilePhoto;

    @Column(name = "vehicle_type")
    private String vehicleType;

    @Column(name = "vehicle_reg")
    private String vehicleReg;

    @Enumerated(EnumType.STRING)
    private Role role = Role.DRIVER;

    @Column(name = "rating_avg")
    private Double ratingAvg = 0.0;

    @Column(name = "total_helps")
    private Integer totalHelps = 0;

    @Column(name = "wallet_balance")
    private Double walletBalance = 0.0;

    private String language = "hi";

    @Column(name = "is_verified")
    private boolean isVerified = false;

    @Enumerated(EnumType.STRING)
    private Status status = Status.ACTIVE;

    @Column(name = "fcm_token")
    private String fcmToken;

    @Column(name = "last_lat")
    private Double lastLat;

    @Column(name = "last_lng")
    private Double lastLng;

    @Column(name = "last_location_at")
    private Instant lastLocationAt;

    @Column(name = "created_at")
    private Instant createdAt = Instant.now();

    @Column(name = "last_seen_at")
    private Instant lastSeenAt = Instant.now();

    @Column(name = "blocked_until")
    private Instant blockedUntil;

    @Column(name = "block_reason")
    private String blockReason;

    @Column(name = "cancellation_violations")
    private int cancellationViolations = 0;

    @Column(name = "last_violation_at")
    private Instant lastViolationAt;

    @Column(name = "agency_name")
    private String agencyName;

    @Column(name = "agency_gst")
    private String agencyGst;

    @Column(name = "marketplace_online")
    private boolean marketplaceOnline = false;

    @Column(name = "preferred_pickup_city")
    private String preferredPickupCity;

    @Column(name = "bound_device_id", length = 128)
    private String boundDeviceId;

    public enum Role { DRIVER, MECHANIC, HELPER, ADMIN, TRAVEL_AGENT, VEHICLE_OWNER, OWNER }
    public enum Status { ACTIVE, SUSPENDED }

    // getters/setters
    public UUID getId() { return id; }
    public void setId(UUID v) { this.id = v; }
    public String getFirebaseUid() { return firebaseUid; }
    public void setFirebaseUid(String v) { this.firebaseUid = v; }
    public String getPhone() { return phone; }
    public void setPhone(String v) { this.phone = v; }
    public String getEmail() { return email; }
    public void setEmail(String v) { this.email = v; }
    public boolean isEmailVerified() { return emailVerified; }
    public void setEmailVerified(boolean v) { this.emailVerified = v; }
    public String getName() { return name; }
    public void setName(String v) { this.name = v; }
    public Role getRole() { return role; }
    public void setRole(Role v) { this.role = v; }
    public Status getStatus() { return status; }
    public void setStatus(Status v) { this.status = v; }
    public String getFcmToken() { return fcmToken; }
    public void setFcmToken(String v) { this.fcmToken = v; }
    public Instant getLastSeenAt() { return lastSeenAt; }
    public void setLastSeenAt(Instant v) { this.lastSeenAt = v; }
    public Double getRatingAvg() { return ratingAvg; }
    public Integer getTotalHelps() { return totalHelps; }
    public Double getWalletBalance() { return walletBalance; }
    public String getVehicleType() { return vehicleType; }
    public void setVehicleType(String v) { this.vehicleType = v; }
    public String getVehicleReg() { return vehicleReg; }
    public void setVehicleReg(String v) { this.vehicleReg = v; }
    public boolean isVerified() { return isVerified; }
    public String getProfilePhoto() { return profilePhoto; }
    public void setProfilePhoto(String v) { this.profilePhoto = v; }
    public String getLanguage() { return language; }
    public void setLanguage(String v) { this.language = v; }
    public Double getLastLat() { return lastLat; }
    public void setLastLat(Double v) { this.lastLat = v; }
    public Double getLastLng() { return lastLng; }
    public void setLastLng(Double v) { this.lastLng = v; }
    public Instant getLastLocationAt() { return lastLocationAt; }
    public void setLastLocationAt(Instant v) { this.lastLocationAt = v; }

    public Instant getBlockedUntil() { return blockedUntil; }
    public void setBlockedUntil(Instant v) { this.blockedUntil = v; }
    public String getBlockReason() { return blockReason; }
    public void setBlockReason(String v) { this.blockReason = v; }
    public int getCancellationViolations() { return cancellationViolations; }
    public void setCancellationViolations(int v) { this.cancellationViolations = v; }
    public Instant getLastViolationAt() { return lastViolationAt; }
    public void setLastViolationAt(Instant v) { this.lastViolationAt = v; }
    public boolean isTemporarilyBlocked() { return blockedUntil != null && blockedUntil.isAfter(Instant.now()); }
    public void setRatingAvg(Double v) { this.ratingAvg = v; }
    public void setTotalHelps(Integer v) { this.totalHelps = v; }
    public void setVerified(boolean v) { this.isVerified = v; }
    public String getAgencyName() { return agencyName; }
    public void setAgencyName(String v) { this.agencyName = v; }
    public String getAgencyGst() { return agencyGst; }
    public void setAgencyGst(String v) { this.agencyGst = v; }
    public boolean isMarketplaceOnline() { return marketplaceOnline; }
    public void setMarketplaceOnline(boolean marketplaceOnline) { this.marketplaceOnline = marketplaceOnline; }
    public String getPreferredPickupCity() { return preferredPickupCity; }
    public void setPreferredPickupCity(String preferredPickupCity) { this.preferredPickupCity = preferredPickupCity; }
    public String getBoundDeviceId() { return boundDeviceId; }
    public void setBoundDeviceId(String boundDeviceId) { this.boundDeviceId = boundDeviceId; }
}
