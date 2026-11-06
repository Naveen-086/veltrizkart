ALTER TABLE sellers
    ADD COLUMN payout_method VARCHAR(20),
    ADD COLUMN cashfree_beneficiary_id VARCHAR(50),
    ADD COLUMN payout_destination_masked VARCHAR(100);

ALTER TABLE settlements
    ADD COLUMN payout_status VARCHAR(30) NOT NULL DEFAULT 'MANUAL_RECORDED',
    ADD COLUMN transfer_id VARCHAR(50),
    ADD COLUMN provider_transfer_id VARCHAR(100),
    ADD COLUMN transfer_utr VARCHAR(100),
    ADD COLUMN failure_reason VARCHAR(1000);

CREATE UNIQUE INDEX idx_settlements_transfer_id
    ON settlements(transfer_id)
    WHERE transfer_id IS NOT NULL;

ALTER TABLE order_items
    ADD COLUMN settlement_id BIGINT,
    ADD CONSTRAINT fk_order_items_settlement
        FOREIGN KEY (settlement_id) REFERENCES settlements(id);

CREATE INDEX idx_order_items_settlement_id ON order_items(settlement_id);
