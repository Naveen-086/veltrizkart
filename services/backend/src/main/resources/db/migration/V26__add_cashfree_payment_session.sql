ALTER TABLE payments
    ADD COLUMN provider_session_id VARCHAR(255);

ALTER TABLE payments
    ALTER COLUMN provider SET DEFAULT 'CASHFREE';
