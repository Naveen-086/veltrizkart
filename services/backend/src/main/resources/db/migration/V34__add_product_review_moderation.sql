ALTER TABLE product_reviews
    ADD COLUMN moderation_status VARCHAR(20) NOT NULL DEFAULT 'APPROVED'
        CHECK (moderation_status IN ('PENDING', 'APPROVED', 'REJECTED'));

ALTER TABLE product_reviews
    ALTER COLUMN moderation_status DROP DEFAULT;

CREATE INDEX idx_product_reviews_moderation_status
    ON product_reviews (moderation_status, created_at);
