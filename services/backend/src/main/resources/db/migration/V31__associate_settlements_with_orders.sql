ALTER TABLE settlements
    ADD COLUMN order_id BIGINT REFERENCES orders(id);

CREATE INDEX idx_settlements_order_id ON settlements(order_id);
