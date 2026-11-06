ALTER TABLE courier_assignments
    ADD COLUMN delivery_otp_hash VARCHAR(64),
    ADD COLUMN delivery_otp_expires_at TIMESTAMP WITH TIME ZONE,
    ADD COLUMN delivery_otp_attempts INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN delivery_photo_url VARCHAR(500);
