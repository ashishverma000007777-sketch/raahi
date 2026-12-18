package in.raahi.backend.repository;

import in.raahi.backend.entity.VehicleDriveLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VehicleDriveLogRepository extends JpaRepository<VehicleDriveLog, UUID> {
    Optional<VehicleDriveLog> findByUserIdAndClientTripId(UUID userId, String clientTripId);
    List<VehicleDriveLog> findTop50ByUserIdOrderByStartedAtDesc(UUID userId);
}
