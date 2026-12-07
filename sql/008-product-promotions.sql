-- Run after 007-support-chat.sql. Existing products receive a promotion once.
-- Nullable staging makes an interrupted migration safe to resume.
SET @promotion_ddl = IF(EXISTS(
    SELECT 1 FROM information_schema.columns
    WHERE table_schema=DATABASE() AND table_name='products' AND column_name='discount_percent'
), 'SELECT 1', 'ALTER TABLE products ADD COLUMN discount_percent TINYINT UNSIGNED NULL DEFAULT NULL');
PREPARE promotion_statement FROM @promotion_ddl;
EXECUTE promotion_statement;
DEALLOCATE PREPARE promotion_statement;

UPDATE products SET discount_percent=5+FLOOR(RAND()*11) WHERE discount_percent IS NULL;

SET @promotion_ddl = IF(EXISTS(
    SELECT 1 FROM information_schema.columns
    WHERE table_schema=DATABASE() AND table_name='products' AND column_name='discount_percent' AND is_nullable='YES'
), 'ALTER TABLE products MODIFY COLUMN discount_percent TINYINT UNSIGNED NOT NULL DEFAULT 0', 'SELECT 1');
PREPARE promotion_statement FROM @promotion_ddl;
EXECUTE promotion_statement;
DEALLOCATE PREPARE promotion_statement;
