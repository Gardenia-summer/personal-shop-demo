USE personal_shop;

SET @shipping_company_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'shop_order'
      AND COLUMN_NAME = 'shipping_company'
);
SET @shipping_company_sql = IF(
    @shipping_company_exists = 0,
    'ALTER TABLE shop_order ADD COLUMN shipping_company VARCHAR(100) NULL COMMENT ''Shipping company'' AFTER receiver_address',
    'SELECT ''shipping_company already exists'''
);
PREPARE shipping_company_statement FROM @shipping_company_sql;
EXECUTE shipping_company_statement;
DEALLOCATE PREPARE shipping_company_statement;

SET @tracking_no_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'shop_order'
      AND COLUMN_NAME = 'tracking_no'
);
SET @tracking_no_sql = IF(
    @tracking_no_exists = 0,
    'ALTER TABLE shop_order ADD COLUMN tracking_no VARCHAR(100) NULL COMMENT ''Tracking number'' AFTER shipping_company',
    'SELECT ''tracking_no already exists'''
);
PREPARE tracking_no_statement FROM @tracking_no_sql;
EXECUTE tracking_no_statement;
DEALLOCATE PREPARE tracking_no_statement;
