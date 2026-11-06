DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_name = 'sellers'
          AND column_name = 'status'
    ) THEN
        ALTER TABLE sellers
            ADD COLUMN status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE';
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'chk_seller_status'
    ) THEN
        ALTER TABLE sellers
            ADD CONSTRAINT chk_seller_status
            CHECK (status IN ('ACTIVE', 'SUSPENDED', 'INACTIVE'));
    END IF;
END $$;