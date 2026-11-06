CREATE TABLE product_images (
    id BIGSERIAL PRIMARY KEY,
    product_id BIGINT NOT NULL,
    original_url VARCHAR(1000) NOT NULL,
    marketplace_url VARCHAR(1000),
    status VARCHAR(30) NOT NULL DEFAULT 'UNDER_REVIEW',
    rejection_reason VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_product_images_product
        FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE,
    CONSTRAINT chk_product_image_status CHECK (
        status IN ('UNDER_REVIEW', 'VERIFIED', 'REJECTED')
    )
);

CREATE INDEX idx_product_images_product_id ON product_images(product_id);
CREATE INDEX idx_product_images_status ON product_images(status);
