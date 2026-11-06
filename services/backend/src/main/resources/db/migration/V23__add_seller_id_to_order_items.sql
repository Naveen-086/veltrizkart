-- Add seller_id to order_items for accurate per-seller reporting
ALTER TABLE order_items ADD COLUMN seller_id BIGINT;

-- Backfill from products table
UPDATE order_items oi
SET seller_id = p.seller_id
FROM products p
WHERE oi.product_id = p.id;

-- Add FK constraint
ALTER TABLE order_items
    ADD CONSTRAINT fk_order_items_seller
    FOREIGN KEY (seller_id) REFERENCES sellers(id);

CREATE INDEX idx_order_items_seller_id ON order_items(seller_id);
