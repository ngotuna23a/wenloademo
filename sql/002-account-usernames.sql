-- Preserve existing accounts and their order history.
SET @ddl = IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='accounts' AND column_name='username'), 'SELECT 1', 'ALTER TABLE accounts ADD COLUMN username VARCHAR(32) CHARACTER SET ascii COLLATE ascii_general_ci NULL UNIQUE');
PREPARE account_step FROM @ddl;
EXECUTE account_step;
DEALLOCATE PREPARE account_step;
