ALTER TABLE courier_assignments
    ADD COLUMN out_for_delivery_at TIMESTAMP WITH TIME ZONE;

ALTER TABLE orders DROP CONSTRAINT chk_order_status;
ALTER TABLE orders ADD CONSTRAINT chk_order_status CHECK (
    status IN (
        'PLACED',
        'CONFIRMED',
        'PACKING',
        'READY_FOR_PICKUP',
        'SHIPPED',
        'OUT_FOR_DELIVERY',
        'DELIVERED',
        'CANCELLED'
    )
);
