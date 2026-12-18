package in.raahi.backend.controller;

import in.raahi.backend.dto.ApiResponse;
import in.raahi.backend.dto.VehicleDtos.*;
import in.raahi.backend.entity.User;
import in.raahi.backend.entity.Vehicle;
import in.raahi.backend.entity.VehicleDriveLog;
import in.raahi.backend.entity.VehicleOdometerLog;
import in.raahi.backend.entity.VehicleServiceRecord;
import in.raahi.backend.exception.ApiException;
import in.raahi.backend.repository.UserRepository;
import in.raahi.backend.repository.VehicleDriveLogRepository;
import in.raahi.backend.repository.VehicleOdometerLogRepository;
import in.raahi.backend.repository.VehicleRepository;
import in.raahi.backend.repository.VehicleServiceRecordRepository;
import in.raahi.backend.security.AuthenticatedUser;
import in.raahi.backend.stats.OdometerRules;
import in.raahi.backend.service.CarHealthService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * A user's own vehicle + service history + computed Car Health. Every read/write here is
 * scoped to `principal.userId()` — the authenticated JWT identity, never a client-supplied
 * id — exactly like MechanicController.updateLocation and every other owner-scoped endpoint
 * in this codebase. There is no way to read or modify another user's vehicle through this
 * controller.
 */
@RestController
@RequestMapping("/api/v1/vehicles")
public class VehicleController {

    private final VehicleRepository vehicleRepository;
    private final VehicleServiceRecordRepository serviceRecordRepository;
    private final VehicleOdometerLogRepository odometerLogRepository;
    private final VehicleDriveLogRepository driveLogRepository;
    private final UserRepository userRepository;
    private final CarHealthService carHealthService;
    private final in.raahi.backend.security.RateLimiter rateLimiter;

    @Autowired
    public VehicleController(VehicleRepository vehicleRepository,
                              VehicleServiceRecordRepository serviceRecordRepository,
                              VehicleOdometerLogRepository odometerLogRepository,
                              VehicleDriveLogRepository driveLogRepository,
                              UserRepository userRepository,
                              CarHealthService carHealthService,
                              in.raahi.backend.security.RateLimiter rateLimiter) {
        this.vehicleRepository = vehicleRepository;
        this.serviceRecordRepository = serviceRecordRepository;
        this.odometerLogRepository = odometerLogRepository;
        this.driveLogRepository = driveLogRepository;
        this.userRepository = userRepository;
        this.carHealthService = carHealthService;
        this.rateLimiter = rateLimiter;
    }

    public VehicleController(VehicleRepository vehicleRepository,
                              VehicleServiceRecordRepository serviceRecordRepository,
                              VehicleOdometerLogRepository odometerLogRepository,
                              UserRepository userRepository,
                              CarHealthService carHealthService,
                              in.raahi.backend.security.RateLimiter rateLimiter) {
        this(vehicleRepository, serviceRecordRepository, odometerLogRepository, null, userRepository, carHealthService, rateLimiter);
    }

    @GetMapping("/me")
    public ApiResponse<VehicleDto> getMine(@AuthenticationPrincipal AuthenticatedUser principal) {
        Vehicle v = requireVehicle(principal);
        return ApiResponse.ok(toDto(v));
    }

    /** Create-or-update. Used by both the "Set up your car" onboarding step and later edits
     * from Profile — same endpoint, same validation, no separate "create" vs "update" split. */
    @PutMapping("/me")
    @Transactional
    public ApiResponse<VehicleDto> upsert(@AuthenticationPrincipal AuthenticatedUser principal,
                                           @Valid @RequestBody UpsertVehicleRequest req) {
        if (!rateLimiter.allow("vehicle:upsert:" + principal.userId(), 20, java.time.Duration.ofHours(1))) {
            throw new ApiException(org.springframework.http.HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED", "Vehicle updates too frequent. Please wait.");
        }

        User user = userRepository.findById(principal.userId())
                .orElseThrow(() -> ApiException.notFound("USER_NOT_FOUND", "User not found"));

        Vehicle.FuelType fuelType = parseFuelType(req.fuelType);

        Vehicle v = vehicleRepository.findByUserId(user.getId()).orElseGet(() -> {
            Vehicle nv = new Vehicle();
            nv.setUser(user);
            return nv;
        });

        // A brand-new vehicle ALWAYS gets its initial odometer reading logged (even 0 km), and an
        // edit can never move the odometer backwards — the same rule PUT /me/odometer enforces.
        boolean isNew = v.getId() == null;
        if (!isNew && OdometerRules.isDecrease(v.getOdometerKm(), req.odometerKm)) {
            throw ApiException.badRequest(
                    "ODOMETER_DECREASED",
                    "New odometer (" + req.odometerKm + " km) is lower than the current reading (" + v.getOdometerKm() + " km)"
            );
        }
        boolean odometerChanged = isNew || v.getOdometerKm() == null || !v.getOdometerKm().equals(req.odometerKm);

        v.setBrand(req.brand.trim());
        v.setModel(req.model.trim());
        v.setVariant(blankToNull(req.variant));
        v.setModelYear(req.modelYear);
        v.setFuelType(fuelType);
        v.setRegistrationNumber(req.registrationNumber.trim().toUpperCase());
        v.setOdometerKm(req.odometerKm);
        v.setLastServiceDate(parseDate(req.lastServiceDate, "lastServiceDate"));
        v.setLastServiceOdometerKm(req.lastServiceOdometerKm);
        v.setInsuranceExpiry(parseDate(req.insuranceExpiry, "insuranceExpiry"));
        v.setPucExpiry(parseDate(req.pucExpiry, "pucExpiry"));
        v.setTyreReplacedDate(parseDate(req.tyreReplacedDate, "tyreReplacedDate"));
        v.setTyreReplacedOdometerKm(req.tyreReplacedOdometerKm);
        v.setBatteryReplacedDate(parseDate(req.batteryReplacedDate, "batteryReplacedDate"));
        v.setBatteryReplacedOdometerKm(req.batteryReplacedOdometerKm);
        v.setLastServiceParts(blankToNull(req.lastServiceParts));
        if (req.bluetoothDeviceName != null) {
            v.setBluetoothDeviceName(blankToNull(req.bluetoothDeviceName));
        }
        if (req.bluetoothDeviceAddress != null) {
            v.setBluetoothDeviceAddress(blankToNull(req.bluetoothDeviceAddress));
        }
        v.setUpdatedAt(Instant.now());
        if (odometerChanged) v.setOdometerUpdatedAt(Instant.now());

        v = vehicleRepository.save(v);

        if (odometerChanged) {
            VehicleOdometerLog log = new VehicleOdometerLog();
            log.setVehicle(v);
            log.setOdometerKm(req.odometerKm);
            odometerLogRepository.save(log);
        }

        // Persist initial service record from onboarding checklist idempotently
        if (v.getLastServiceDate() != null && (v.getLastServiceOdometerKm() != null || v.getLastServiceParts() != null)) {
            int serviceOdo = v.getLastServiceOdometerKm() != null ? v.getLastServiceOdometerKm() : v.getOdometerKm();
            boolean alreadyLogged = serviceRecordRepository.existsByVehicleIdAndServiceDateAndOdometerKm(
                    v.getId(), v.getLastServiceDate(), serviceOdo);
            if (!alreadyLogged) {
                VehicleServiceRecord initialService = new VehicleServiceRecord();
                initialService.setVehicle(v);
                initialService.setServiceDate(v.getLastServiceDate());
                initialService.setOdometerKm(serviceOdo);
                initialService.setServiceType("General Service");
                initialService.setPartsReplaced(v.getLastServiceParts());
                initialService.setNotes("Recorded during vehicle setup");
                serviceRecordRepository.save(initialService);
            }
        }

        return ApiResponse.ok(toDto(v));
    }

    @PutMapping("/me/odometer")
    @Transactional
    public ApiResponse<VehicleDto> updateOdometer(@AuthenticationPrincipal AuthenticatedUser principal,
                                                    @Valid @RequestBody UpdateOdometerRequest req) {
        if (!rateLimiter.allow("vehicle:odometer:" + principal.userId(), 30, java.time.Duration.ofHours(1))) {
            throw new ApiException(org.springframework.http.HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED", "Odometer updates too frequent. Please wait.");
        }

        Vehicle v = requireVehicle(principal);

        // "Validate that the new odometer value does not move backwards unless an authorized
        // correction flow exists" — no correction flow exists yet, so backward moves are
        // simply rejected rather than silently allowed or fabricated around.
        if (v.getOdometerKm() != null && req.odometerKm < v.getOdometerKm()) {
            throw ApiException.badRequest(
                    "ODOMETER_DECREASED",
                    "New odometer (" + req.odometerKm + " km) is lower than the current reading (" + v.getOdometerKm() + " km)"
            );
        }

        v.setOdometerKm(req.odometerKm);
        v.setOdometerUpdatedAt(Instant.now());
        v.setUpdatedAt(Instant.now());
        vehicleRepository.save(v);

        VehicleOdometerLog log = new VehicleOdometerLog();
        log.setVehicle(v);
        log.setOdometerKm(req.odometerKm);
        odometerLogRepository.save(log);

        return ApiResponse.ok(toDto(v));
    }

    @GetMapping("/me/health")
    public ApiResponse<CarHealthDto> health(@AuthenticationPrincipal AuthenticatedUser principal) {
        Vehicle v = requireVehicle(principal);
        return ApiResponse.ok(carHealthService.compute(v, v.getUser()));
    }

    @GetMapping("/me/service-records")
    public ApiResponse<List<ServiceRecordDto>> serviceRecords(@AuthenticationPrincipal AuthenticatedUser principal) {
        Vehicle v = requireVehicle(principal);
        List<ServiceRecordDto> dtos = serviceRecordRepository.findByVehicleIdOrderByServiceDateDesc(v.getId())
                .stream().map(this::toDto).collect(Collectors.toList());
        return ApiResponse.ok(dtos);
    }

    /** Adding a record also advances the vehicle's current odometer if the record's reading
     * is higher than what's on file — a real observed reading from the user, not a guess. */
    @PostMapping("/me/service-records")
    @Transactional
    public ApiResponse<ServiceRecordDto> addServiceRecord(@AuthenticationPrincipal AuthenticatedUser principal,
                                                            @Valid @RequestBody CreateServiceRecordRequest req) {
        if (!rateLimiter.allow("vehicle:service:" + principal.userId(), 30, java.time.Duration.ofHours(1))) {
            throw new ApiException(org.springframework.http.HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED", "Service record additions too frequent. Please wait.");
        }

        Vehicle v = requireVehicle(principal);

        VehicleServiceRecord record = new VehicleServiceRecord();
        record.setVehicle(v);
        record.setServiceDate(parseDate(req.serviceDate, "serviceDate"));
        record.setOdometerKm(req.odometerKm);
        record.setServiceType(req.serviceType.trim());
        record.setNotes(blankToNull(req.notes));
        record.setCost(req.cost);
        record.setWorkshopName(blankToNull(req.workshopName));
        record.setPartsReplaced(blankToNull(req.partsReplaced));
        record = serviceRecordRepository.save(record);

        if (OdometerRules.advances(v.getOdometerKm(), req.odometerKm)) {
            v.setOdometerKm(req.odometerKm);
            v.setOdometerUpdatedAt(Instant.now());
            v.setUpdatedAt(Instant.now());
            vehicleRepository.save(v);

            VehicleOdometerLog log = new VehicleOdometerLog();
            log.setVehicle(v);
            log.setOdometerKm(req.odometerKm);
            odometerLogRepository.save(log);
        }

        // A logged general/oil service also counts as the vehicle's "last service" for
        // scoring/reminders purposes if it's the most recent one on file.
        if ("Oil Change".equalsIgnoreCase(record.getServiceType()) || "General Service".equalsIgnoreCase(record.getServiceType())) {
            if (v.getLastServiceDate() == null || !record.getServiceDate().isBefore(v.getLastServiceDate())) {
                v.setLastServiceDate(record.getServiceDate());
                v.setLastServiceOdometerKm(record.getOdometerKm());
                vehicleRepository.save(v);
            }
        }

        return ApiResponse.ok(toDto(record));
    }

    @PutMapping("/me/bluetooth")
    @Transactional
    public ApiResponse<VehicleDto> updateBluetoothDevice(@AuthenticationPrincipal AuthenticatedUser principal,
                                                         @Valid @RequestBody BluetoothDeviceRequest req) {
        if (!rateLimiter.allow("vehicle:bt:" + principal.userId(), 30, java.time.Duration.ofHours(1))) {
            throw new ApiException(org.springframework.http.HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED", "Bluetooth device updates too frequent. Please wait.");
        }
        Vehicle v = requireVehicle(principal);
        v.setBluetoothDeviceName(blankToNull(req.deviceName));
        v.setBluetoothDeviceAddress(blankToNull(req.deviceAddress));
        v.setUpdatedAt(Instant.now());
        v = vehicleRepository.save(v);
        return ApiResponse.ok(toDto(v));
    }

    @GetMapping("/me/drives")
    public ApiResponse<List<VehicleDriveLogDto>> listDrives(@AuthenticationPrincipal AuthenticatedUser principal) {
        if (driveLogRepository == null) return ApiResponse.ok(List.of());
        Vehicle v = vehicleRepository.findByUserId(principal.userId()).orElse(null);
        Integer currentOdo = v != null ? v.getOdometerKm() : null;
        List<VehicleDriveLogDto> list = driveLogRepository.findTop50ByUserIdOrderByStartedAtDesc(principal.userId())
                .stream()
                .map(d -> toDto(d, currentOdo, false))
                .collect(Collectors.toList());
        return ApiResponse.ok(list);
    }

    /**
     * Idempotent automatic/offline drive recording keyed by (user_id, client_trip_id).
     * Retries when internet reconnects never duplicate records or double-increment the odometer.
     */
    @PostMapping("/me/drives")
    @Transactional
    public ApiResponse<VehicleDriveLogDto> recordDrive(@AuthenticationPrincipal AuthenticatedUser principal,
                                                       @Valid @RequestBody RecordVehicleDriveRequest req) {
        if (driveLogRepository == null) {
            throw ApiException.badRequest("NOT_SUPPORTED", "Drive logging unavailable");
        }
        if (!rateLimiter.allow("vehicle:drive:" + principal.userId(), 120, java.time.Duration.ofHours(1))) {
            throw new ApiException(org.springframework.http.HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED", "Drive sync too frequent. Please wait.");
        }

        String cleanClientTripId = req.clientTripId.trim();
        Optional<VehicleDriveLog> existing = driveLogRepository.findByUserIdAndClientTripId(principal.userId(), cleanClientTripId);
        Vehicle v = vehicleRepository.findByUserId(principal.userId()).orElse(null);
        if (existing.isPresent()) {
            return ApiResponse.ok(toDto(existing.get(), v != null ? v.getOdometerKm() : null, true));
        }

        User user = userRepository.findById(principal.userId())
                .orElseThrow(() -> ApiException.notFound("USER_NOT_FOUND", "User not found"));

        Instant startedAt = parseInstant(req.startedAt, "startedAt");
        Instant endedAt = parseInstant(req.endedAt, "endedAt");
        if (endedAt.isBefore(startedAt)) {
            throw ApiException.badRequest("INVALID_TIMESTAMPS", "endedAt cannot precede startedAt");
        }

        VehicleDriveLog.DetectionSource source = parseDetectionSource(req.detectionSource);

        VehicleDriveLog logEntry = new VehicleDriveLog();
        logEntry.setUser(user);
        logEntry.setVehicle(v);
        logEntry.setClientTripId(cleanClientTripId);
        logEntry.setDetectionSource(source);
        logEntry.setBluetoothDeviceName(blankToNull(req.bluetoothDeviceName));
        logEntry.setStartedAt(startedAt);
        logEntry.setEndedAt(endedAt);
        logEntry.setDistanceKm(req.distanceKm.setScale(2, RoundingMode.HALF_UP));
        logEntry.setMaxSpeedKmh(req.maxSpeedKmh);
        logEntry.setAvgSpeedKmh(req.avgSpeedKmh);

        Integer startOdo = req.startOdometerKm != null ? req.startOdometerKm : (v != null ? v.getOdometerKm() : null);
        int deltaKm = req.distanceKm.setScale(0, RoundingMode.HALF_UP).intValue();
        Integer targetOdo = null;
        if (v != null && v.getOdometerKm() != null) {
            // If client computed endOdometerKm from trip startOdometerKm + total trip distance,
            // never add deltaKm on top of v.getOdometerKm() again (which may already reflect
            // mid-trip syncs), preventing double-counting.
            int candidate = req.endOdometerKm != null
                    ? req.endOdometerKm
                    : (v.getOdometerKm() + Math.max(0, deltaKm));
            targetOdo = Math.max(v.getOdometerKm(), candidate);
            if (OdometerRules.advances(v.getOdometerKm(), targetOdo)) {
                v.setOdometerKm(targetOdo);
                v.setOdometerUpdatedAt(Instant.now());
                v.setUpdatedAt(Instant.now());
                vehicleRepository.save(v);

                VehicleOdometerLog odoLog = new VehicleOdometerLog();
                odoLog.setVehicle(v);
                odoLog.setOdometerKm(targetOdo);
                odometerLogRepository.save(odoLog);
            }
        }
        logEntry.setStartOdometerKm(startOdo);
        logEntry.setEndOdometerKm(targetOdo != null ? targetOdo : req.endOdometerKm);

        logEntry = driveLogRepository.save(logEntry);
        return ApiResponse.ok(toDto(logEntry, v != null ? v.getOdometerKm() : null, false));
    }

    private Vehicle requireVehicle(AuthenticatedUser principal) {
        return vehicleRepository.findByUserId(principal.userId())
                .orElseThrow(() -> ApiException.notFound("VEHICLE_NOT_FOUND", "No vehicle set up yet"));
    }

    private Vehicle.FuelType parseFuelType(String raw) {
        try {
            return Vehicle.FuelType.valueOf(raw.trim().toUpperCase());
        } catch (Exception e) {
            throw ApiException.badRequest("INVALID_FUEL_TYPE", "fuelType must be one of PETROL, DIESEL, CNG, ELECTRIC, HYBRID, LPG");
        }
    }

    private LocalDate parseDate(String raw, String field) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return LocalDate.parse(raw.trim());
        } catch (Exception e) {
            throw ApiException.badRequest("INVALID_DATE", field + " must be an ISO date (yyyy-MM-dd)");
        }
    }

    private Instant parseInstant(String raw, String field) {
        try {
            return Instant.parse(raw.trim());
        } catch (Exception e) {
            throw ApiException.badRequest("INVALID_TIMESTAMP", field + " must be an ISO-8601 instant");
        }
    }

    private VehicleDriveLog.DetectionSource parseDetectionSource(String raw) {
        try {
            return VehicleDriveLog.DetectionSource.valueOf(raw.trim().toUpperCase());
        } catch (Exception e) {
            throw ApiException.badRequest("INVALID_DETECTION_SOURCE", "detectionSource must be BLUETOOTH_GPS, GPS_ONLY, or MANUAL");
        }
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    private VehicleDto toDto(Vehicle v) {
        VehicleDto dto = new VehicleDto();
        dto.id = v.getId() == null ? null : v.getId().toString();
        dto.brand = v.getBrand();
        dto.model = v.getModel();
        dto.variant = v.getVariant();
        dto.modelYear = v.getModelYear();
        dto.fuelType = v.getFuelType() == null ? null : v.getFuelType().name();
        dto.registrationNumber = v.getRegistrationNumber();
        dto.odometerKm = v.getOdometerKm();
        dto.odometerUpdatedAt = v.getOdometerUpdatedAt() == null ? null : v.getOdometerUpdatedAt().toString();
        dto.lastServiceDate = v.getLastServiceDate() == null ? null : v.getLastServiceDate().toString();
        dto.lastServiceOdometerKm = v.getLastServiceOdometerKm();
        dto.insuranceExpiry = v.getInsuranceExpiry() == null ? null : v.getInsuranceExpiry().toString();
        dto.pucExpiry = v.getPucExpiry() == null ? null : v.getPucExpiry().toString();
        dto.tyreReplacedDate = v.getTyreReplacedDate() == null ? null : v.getTyreReplacedDate().toString();
        dto.tyreReplacedOdometerKm = v.getTyreReplacedOdometerKm();
        dto.batteryReplacedDate = v.getBatteryReplacedDate() == null ? null : v.getBatteryReplacedDate().toString();
        dto.batteryReplacedOdometerKm = v.getBatteryReplacedOdometerKm();
        dto.lastServiceParts = v.getLastServiceParts();
        dto.bluetoothDeviceName = v.getBluetoothDeviceName();
        dto.bluetoothDeviceAddress = v.getBluetoothDeviceAddress();
        dto.createdAt = v.getCreatedAt() == null ? null : v.getCreatedAt().toString();
        dto.updatedAt = v.getUpdatedAt() == null ? null : v.getUpdatedAt().toString();
        return dto;
    }

    private VehicleDriveLogDto toDto(VehicleDriveLog d, Integer currentVehicleOdometerKm, boolean deduplicated) {
        VehicleDriveLogDto dto = new VehicleDriveLogDto();
        dto.id = d.getId() != null ? d.getId().toString() : null;
        dto.clientTripId = d.getClientTripId();
        dto.vehicleId = (d.getVehicle() != null && d.getVehicle().getId() != null)
                ? d.getVehicle().getId().toString()
                : null;
        dto.detectionSource = d.getDetectionSource() != null ? d.getDetectionSource().name() : null;
        dto.bluetoothDeviceName = d.getBluetoothDeviceName();
        dto.startedAt = d.getStartedAt() != null ? d.getStartedAt().toString() : null;
        dto.endedAt = d.getEndedAt() != null ? d.getEndedAt().toString() : null;
        dto.distanceKm = d.getDistanceKm() != null ? d.getDistanceKm().doubleValue() : 0.0;
        dto.startOdometerKm = d.getStartOdometerKm();
        dto.endOdometerKm = d.getEndOdometerKm();
        dto.maxSpeedKmh = d.getMaxSpeedKmh() != null ? d.getMaxSpeedKmh().doubleValue() : null;
        dto.avgSpeedKmh = d.getAvgSpeedKmh() != null ? d.getAvgSpeedKmh().doubleValue() : null;
        dto.currentVehicleOdometerKm = currentVehicleOdometerKm;
        dto.deduplicated = deduplicated;
        return dto;
    }

    private ServiceRecordDto toDto(VehicleServiceRecord r) {
        ServiceRecordDto dto = new ServiceRecordDto();
        dto.id = r.getId().toString();
        dto.serviceDate = r.getServiceDate().toString();
        dto.odometerKm = r.getOdometerKm();
        dto.serviceType = r.getServiceType();
        dto.notes = r.getNotes();
        dto.cost = r.getCost();
        dto.workshopName = r.getWorkshopName();
        dto.partsReplaced = r.getPartsReplaced();
        dto.createdAt = r.getCreatedAt() == null ? null : r.getCreatedAt().toString();
        return dto;
    }
}
