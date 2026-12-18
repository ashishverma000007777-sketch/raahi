-- Enforce single-account-per-device login binding and single-person-per-Aadhaar uniqueness
ALTER TABLE users ADD COLUMN IF NOT EXISTS bound_device_id VARCHAR(128);
CREATE UNIQUE INDEX IF NOT EXISTS ux_users_bound_device_id
    ON users (bound_device_id)
    WHERE bound_device_id IS NOT NULL AND TRIM(bound_device_id) <> '';

ALTER TABLE helper_applications ADD COLUMN IF NOT EXISTS aadhaar_hash VARCHAR(64);
CREATE UNIQUE INDEX IF NOT EXISTS ux_helper_applications_aadhaar_hash
    ON helper_applications (aadhaar_hash)
    WHERE aadhaar_hash IS NOT NULL AND TRIM(aadhaar_hash) <> '';
