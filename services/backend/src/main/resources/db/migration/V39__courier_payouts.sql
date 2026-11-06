ALTER TABLE courier_partners
    ADD COLUMN payout_method VARCHAR(20),
    ADD COLUMN cashfree_beneficiary_id VARCHAR(50),
    ADD COLUMN payout_destination_masked VARCHAR(100);

ALTER TABLE courier_assignments
    ADD COLUMN delivery_payout_amount NUMERIC(19, 2)
        CHECK (delivery_payout_amount >= 0);

ALTER TABLE settlements
    ADD COLUMN courier_payout_amount NUMERIC(19, 2) NOT NULL DEFAULT 0
        CHECK (courier_payout_amount >= 0),
    ADD COLUMN courier_payout_status VARCHAR(30) NOT NULL DEFAULT 'NOT_REQUIRED',
    ADD COLUMN courier_transfer_id VARCHAR(50),
    ADD COLUMN courier_provider_transfer_id VARCHAR(100),
    ADD COLUMN courier_transfer_utr VARCHAR(100),
    ADD COLUMN courier_failure_reason VARCHAR(1000);

CREATE UNIQUE INDEX idx_settlements_courier_transfer_id
    ON settlements(courier_transfer_id)
    WHERE courier_transfer_id IS NOT NULL;
