package in.raahi.backend.controller;

import in.raahi.backend.dto.ApiResponse;
import in.raahi.backend.dto.VehicleDtos.*;
import in.raahi.backend.entity.User;
import in.raahi.backend.entity.Vehicle;
import in.raahi.backend.entity.VehicleDriveLog;
import in.raahi.backend.entity.VehicleOdometerLog;
import in.raahi.backend.entity.VehicleServiceRecord;
import in.raahi.backend.repository.UserRepository;
import in.raahi.backend.repository.VehicleDriveLogRepository;
import in.raahi.backend.repository.VehicleOdometerLogRepository;
import in.raahi.backend.repository.VehicleRepository;
import in.raahi.backend.repository.VehicleServiceRecordRepository;
import in.raahi.backend.security.AuthenticatedUser;
import in.raahi.backend.security.RateLimiter;
import in.raahi.backend.service.CarHealthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class VehicleControllerDriveAndOnboardingTest {

    private VehicleRepository vehicleRepository;
    private VehicleServiceRecordRepository serviceRecordRepository;
    private VehicleOdometerLogRepository odometerLogRepository;
    private VehicleDriveLogRepository driveLogRepository;
    private UserRepository userRepository;
    private RateLimiter rateLimiter;
    private VehicleController controller;

    private UUID userId;
    private User user;
    private AuthenticatedUser principal;

    @BeforeEach
    void setUp() {
        vehicleRepository = mock(VehicleRepository.class);
        serviceRecordRepository = mock(VehicleServiceRecordRepository.class);
        odometerLogRepository = mock(VehicleOdometerLogRepository.class);
        driveLogRepository = mock(VehicleDriveLogRepository.class);
        userRepository = mock(UserRepository.class);
        rateLimiter = mock(RateLimiter.class);

        when(rateLimiter.allow(anyString(), anyInt(), any())).thenReturn(true);

        controller = new VehicleController(
                vehicleRepository,
                serviceRecordRepository,
                odometerLogRepository,
                driveLogRepository,
                userRepository,
                new CarHealthService(),
                rateLimiter
        );

        userId = UUID.randomUUID();
        user = new User();
        user.setId(userId);
        principal = new AuthenticatedUser(userId, "DRIVER");
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
    }

    @Test
    void upsertPersistsServicePartsAndCreatesInitialServiceRecord() {
        when(vehicleRepository.findByUserId(userId)).thenReturn(Optional.empty());
        when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(inv -> {
            Vehicle v = inv.getArgument(0);
            try {
                var idField = Vehicle.class.getDeclaredField("id");
                idField.setAccessible(true);
                if (idField.get(v) == null) idField.set(v, UUID.randomUUID());
            } catch (Exception ignored) {}
            return v;
        });
        when(serviceRecordRepository.existsByVehicleIdAndServiceDateAndOdometerKm(any(), any(), any())).thenReturn(false);

        UpsertVehicleRequest req = new UpsertVehicleRequest();
        req.brand = "Hyundai";
        req.model = "Creta";
        req.variant = "SX(O)";
        req.modelYear = 2023;
        req.fuelType = "DIESEL";
        req.registrationNumber = "DL01AB1234";
        req.odometerKm = 24500;
        req.lastServiceDate = "2026-09-15";
        req.lastServiceOdometerKm = 20000;
        req.lastServiceParts = "Engine Oil, Oil Filter, Air Filter";

        ApiResponse<VehicleDto> res = controller.upsert(principal, req);

        assertTrue(res.success);
        assertEquals("Engine Oil, Oil Filter, Air Filter", res.data.lastServiceParts);
        verify(odometerLogRepository, times(1)).save(any(VehicleOdometerLog.class));
        verify(serviceRecordRepository, times(1)).save(any(VehicleServiceRecord.class));
    }

    @Test
    void recordDriveDeduplicatesByClientTripIdWithoutDoubleCountingOdometer() {
        Vehicle v = new Vehicle();
        v.setUser(user);
        v.setBrand("Tata");
        v.setModel("Nexon");
        v.setModelYear(2024);
        v.setFuelType(Vehicle.FuelType.PETROL);
        v.setRegistrationNumber("MH12XY9988");
        v.setOdometerKm(12000);
        when(vehicleRepository.findByUserId(userId)).thenReturn(Optional.of(v));
        when(driveLogRepository.findByUserIdAndClientTripId(userId, "trip-101")).thenReturn(Optional.empty());
        when(driveLogRepository.save(any(VehicleDriveLog.class))).thenAnswer(inv -> inv.getArgument(0));

        RecordVehicleDriveRequest req = new RecordVehicleDriveRequest();
        req.clientTripId = "trip-101";
        req.detectionSource = "BLUETOOTH_GPS";
        req.bluetoothDeviceName = "Nexon Harman";
        req.startedAt = Instant.now().minusSeconds(1200).toString();
        req.endedAt = Instant.now().toString();
        req.distanceKm = new BigDecimal("18.40");

        ApiResponse<VehicleDriveLogDto> first = controller.recordDrive(principal, req);
        assertTrue(first.success);
        assertFalse(first.data.deduplicated);
        assertEquals(12018, v.getOdometerKm());
        verify(odometerLogRepository, times(1)).save(any(VehicleOdometerLog.class));

        // Simulate retry with the same clientTripId
        VehicleDriveLog persisted = new VehicleDriveLog();
        persisted.setUser(user);
        persisted.setVehicle(v);
        persisted.setClientTripId("trip-101");
        persisted.setDetectionSource(VehicleDriveLog.DetectionSource.BLUETOOTH_GPS);
        persisted.setStartedAt(Instant.parse(req.startedAt));
        persisted.setEndedAt(Instant.parse(req.endedAt));
        persisted.setDistanceKm(req.distanceKm);
        persisted.setStartOdometerKm(12000);
        persisted.setEndOdometerKm(12018);
        when(driveLogRepository.findByUserIdAndClientTripId(userId, "trip-101")).thenReturn(Optional.of(persisted));

        ApiResponse<VehicleDriveLogDto> retry = controller.recordDrive(principal, req);
        assertTrue(retry.success);
        assertTrue(retry.data.deduplicated);
        assertEquals(12018, v.getOdometerKm());
        verify(odometerLogRepository, times(1)).save(any(VehicleOdometerLog.class));
        verify(driveLogRepository, times(1)).save(any(VehicleDriveLog.class));
    }

    @Test
    void updateBluetoothDevicePersistsPairedCarAudio() {
        Vehicle v = new Vehicle();
        v.setUser(user);
        v.setBrand("Maruti Suzuki");
        v.setModel("Swift");
        v.setModelYear(2022);
        v.setFuelType(Vehicle.FuelType.PETROL);
        v.setRegistrationNumber("PB65CD4321");
        v.setOdometerKm(32000);
        when(vehicleRepository.findByUserId(userId)).thenReturn(Optional.of(v));
        when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(inv -> inv.getArgument(0));

        BluetoothDeviceRequest req = new BluetoothDeviceRequest();
        req.deviceName = "SmartPlay Studio";
        req.deviceAddress = "AA:BB:CC:11:22:33";

        ApiResponse<VehicleDto> res = controller.updateBluetoothDevice(principal, req);
        assertTrue(res.success);
        assertEquals("SmartPlay Studio", res.data.bluetoothDeviceName);
        assertEquals("AA:BB:CC:11:22:33", res.data.bluetoothDeviceAddress);
    }

    @Test
    void recordDriveDoesNotDoubleCountOdometerAfterMidTripSync() {
        Vehicle v = new Vehicle();
        v.setUser(user);
        v.setBrand("Hyundai");
        v.setModel("Creta");
        v.setModelYear(2023);
        v.setFuelType(Vehicle.FuelType.DIESEL);
        v.setRegistrationNumber("DL01CD9900");
        // Mid-trip odometer sync already moved odometer from 12000 -> 12011
        v.setOdometerKm(12011);
        when(vehicleRepository.findByUserId(userId)).thenReturn(Optional.of(v));
        when(driveLogRepository.findByUserIdAndClientTripId(userId, "trip-mid-sync")).thenReturn(Optional.empty());
        when(driveLogRepository.save(any(VehicleDriveLog.class))).thenAnswer(inv -> inv.getArgument(0));

        RecordVehicleDriveRequest req = new RecordVehicleDriveRequest();
        req.clientTripId = "trip-mid-sync";
        req.detectionSource = "BLUETOOTH_GPS";
        req.startedAt = Instant.now().minusSeconds(1200).toString();
        req.endedAt = Instant.now().toString();
        req.distanceKm = new BigDecimal("12.40");
        req.startOdometerKm = 12000;
        req.endOdometerKm = 12012;

        ApiResponse<VehicleDriveLogDto> res = controller.recordDrive(principal, req);
        assertTrue(res.success);
        assertEquals(12012, v.getOdometerKm());
    }

    @Test
    void upsertPersistsServiceRecordEvenWhenServiceOdometerIsOmitted() {
        when(vehicleRepository.findByUserId(userId)).thenReturn(Optional.empty());
        when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(inv -> {
            Vehicle v = inv.getArgument(0);
            try {
                var idField = Vehicle.class.getDeclaredField("id");
                idField.setAccessible(true);
                if (idField.get(v) == null) idField.set(v, UUID.randomUUID());
            } catch (Exception ignored) {}
            return v;
        });
        when(serviceRecordRepository.existsByVehicleIdAndServiceDateAndOdometerKm(any(), any(), any())).thenReturn(false);

        UpsertVehicleRequest req = new UpsertVehicleRequest();
        req.brand = "Maruti Suzuki";
        req.model = "Swift";
        req.modelYear = 2022;
        req.fuelType = "PETROL";
        req.registrationNumber = "MH01AB1234";
        req.odometerKm = 18500;
        req.lastServiceDate = "2026-10-15";
        req.lastServiceOdometerKm = null;
        req.lastServiceParts = "Brake Pads / Shoes, Wiper Blades";

        ApiResponse<VehicleDto> res = controller.upsert(principal, req);
        assertTrue(res.success);
        verify(serviceRecordRepository, times(1)).save(any(VehicleServiceRecord.class));
    }

    @Test
    void manualOdometerEditAndUpsertAllowLowerCorrectedReading() {
        Vehicle v = new Vehicle();
        v.setUser(user);
        v.setBrand("Hyundai");
        v.setModel("Creta");
        v.setModelYear(2023);
        v.setFuelType(Vehicle.FuelType.PETROL);
        v.setRegistrationNumber("DL01EF5678");
        v.setOdometerKm(45000);
        try {
            var idField = Vehicle.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(v, UUID.randomUUID());
        } catch (Exception ignored) {}
        when(vehicleRepository.findByUserId(userId)).thenReturn(Optional.of(v));
        when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateOdometerRequest odoReq = new UpdateOdometerRequest();
        odoReq.odometerKm = 15000;
        ApiResponse<VehicleDto> odoRes = controller.updateOdometer(principal, odoReq);
        assertTrue(odoRes.success);
        assertEquals(15000, odoRes.data.odometerKm);

        UpsertVehicleRequest upsertReq = new UpsertVehicleRequest();
        upsertReq.brand = "Hyundai";
        upsertReq.model = "Creta";
        upsertReq.modelYear = 2023;
        upsertReq.fuelType = "PETROL";
        upsertReq.registrationNumber = "DL01EF5678";
        upsertReq.odometerKm = 12000;
        ApiResponse<VehicleDto> upsertRes = controller.upsert(principal, upsertReq);
        assertTrue(upsertRes.success);
        assertEquals(12000, upsertRes.data.odometerKm);
        verify(odometerLogRepository, times(2)).save(any(VehicleOdometerLog.class));
    }
}
