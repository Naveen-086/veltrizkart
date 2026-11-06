ALTER TABLE platform_settings
    ADD COLUMN low_stock_threshold INTEGER NOT NULL DEFAULT 5;
