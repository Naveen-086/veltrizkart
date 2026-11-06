-- Fix order status check constraint to match the full OrderStatus enum
ALTER TABLE orders DROP CONSTRAINT chk_order_status;
ALTER TABLE orders ADD CONSTRAINT chk_order_status CHECK (
    status IN (
        'PLACED',
        'CONFIRMED',
        'PACKING',
        'READY_FOR_PICKUP',
        'SHIPPED',
        'DELIVERED',
        'CANCELLED'
    )
);
