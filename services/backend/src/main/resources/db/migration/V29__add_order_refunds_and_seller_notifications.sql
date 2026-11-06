ALTER TABLE payments
    ADD COLUMN refund_status VARCHAR(30) NOT NULL DEFAULT 'NONE',
    ADD COLUMN refund_id VARCHAR(100),
    ADD COLUMN refund_idempotency_key VARCHAR(36),
    ADD COLUMN provider_refund_id VARCHAR(100),
    ADD COLUMN refund_amount NUMERIC(19, 2),
    ADD COLUMN refund_failure_reason VARCHAR(1000),
    ADD COLUMN refund_requested_at TIMESTAMPTZ,
    ADD COLUMN refund_completed_at TIMESTAMPTZ,
    ADD CONSTRAINT chk_payment_refund_status
        CHECK (refund_status IN ('NONE', 'REQUESTED', 'PROCESSING', 'SUCCESS', 'FAILED'));

CREATE UNIQUE INDEX idx_payments_refund_id
    ON payments(refund_id)
    WHERE refund_id IS NOT NULL;

CREATE TABLE seller_notifications (
    id BIGSERIAL PRIMARY KEY,
    seller_id BIGINT NOT NULL REFERENCES sellers(id),
    order_id BIGINT NOT NULL REFERENCES orders(id),
    notification_type VARCHAR(40) NOT NULL,
    title VARCHAR(150) NOT NULL,
    message VARCHAR(1000) NOT NULL,
    email_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    email_error VARCHAR(1000),
    read_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_seller_notification_email_status
        CHECK (email_status IN ('PENDING', 'SENT', 'FAILED', 'NOT_CONFIGURED')),
    CONSTRAINT uq_seller_notification_order_type
        UNIQUE (seller_id, order_id, notification_type)
);

CREATE INDEX idx_seller_notifications_seller_created
    ON seller_notifications(seller_id, created_at DESC);
