-- V26: Store replaced/repaired service parts, paired Bluetooth vehicle device,
-- and idempotent automatic/manual vehicle drive logs (usage & odometer sync).

ALTER TABLE vehicles
    ADD COLUMN IF NOT EXISTS last_service_parts TEXT,
    ADD COLUMN IF NOT EXISTS bluetooth_device_name VARCHAR(120),
    ADD COLUMN IF NOT EXISTS bluetooth_device_address VARCHAR(64);

CREATE TABLE IF NOT EXISTS vehicle_drive_logs (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id                 UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    vehicle_id              UUID REFERENCES vehicles(id) ON DELETE SET NULL,
    client_trip_id          VARCHAR(80) NOT NULL,
    detection_source        VARCHAR(30) NOT NULL CHECK (detection_source IN ('BLUETOOTH_GPS', 'GPS_ONLY', 'MANUAL')),
    bluetooth_device_name   VARCHAR(120),
    started_at              TIMESTAMPTZ NOT NULL,
    ended_at                TIMESTAMPTZ NOT NULL,
    distance_km             NUMERIC(8, 2) NOT NULL CHECK (distance_km >= 0),
    start_odometer_km       INT,
    end_odometer_km         INT,
    max_speed_kmh           NUMERIC(6, 2),
    avg_speed_kmh           NUMERIC(6, 2),
    created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (user_id, client_trip_id)
);

CREATE INDEX IF NOT EXISTS idx_vehicle_drive_logs_user_started
    ON vehicle_drive_logs(user_id, started_at DESC);

CREATE INDEX IF NOT EXISTS idx_vehicle_drive_logs_vehicle_started
    ON vehicle_drive_logs(vehicle_id, started_at DESC);
