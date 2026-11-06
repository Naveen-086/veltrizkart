CREATE TABLE platform_settings (
    id BIGSERIAL PRIMARY KEY,
    commission_rate NUMERIC(5, 2) NOT NULL CHECK (commission_rate >= 0 AND commission_rate <= 100),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO platform_settings (commission_rate) VALUES (10.00);

ALTER TABLE orders
    ADD COLUMN commission_rate NUMERIC(5, 2) NOT NULL DEFAULT 10.00,
    ADD COLUMN commission_amount NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    ADD COLUMN seller_payout NUMERIC(19, 2) NOT NULL DEFAULT 0.00;
