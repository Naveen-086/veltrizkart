ALTER TABLE seller_applications
    ADD COLUMN user_id BIGINT;

ALTER TABLE seller_applications
    ADD CONSTRAINT fk_seller_applications_user
        FOREIGN KEY (user_id) REFERENCES users(id);

CREATE INDEX idx_seller_applications_user_id
    ON seller_applications(user_id);