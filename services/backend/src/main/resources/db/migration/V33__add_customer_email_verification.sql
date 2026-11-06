ALTER TABLE users
    ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN email_verification_token_hash VARCHAR(64) UNIQUE,
    ADD COLUMN email_verification_expires_at TIMESTAMPTZ;
