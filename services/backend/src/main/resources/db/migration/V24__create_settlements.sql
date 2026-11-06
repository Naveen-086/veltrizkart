-- Settlements: admin marks seller earnings as settled
CREATE TABLE settlements (
    id BIGSERIAL PRIMARY KEY,
    seller_id BIGINT NOT NULL,
    settled_by_user_id BIGINT NOT NULL,
    gross_amount NUMERIC(19, 2) NOT NULL CHECK (gross_amount >= 0),
    commission_amount NUMERIC(19, 2) NOT NULL CHECK (commission_amount >= 0),
    net_amount NUMERIC(19, 2) NOT NULL CHECK (net_amount >= 0),
    note TEXT,
    settled_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_settlements_seller FOREIGN KEY (seller_id) REFERENCES sellers(id),
    CONSTRAINT fk_settlements_admin FOREIGN KEY (settled_by_user_id) REFERENCES users(id)
);

CREATE INDEX idx_settlements_seller_id ON settlements(seller_id);
CREATE INDEX idx_settlements_settled_at ON settlements(settled_at);
