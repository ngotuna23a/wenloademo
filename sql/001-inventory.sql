-- Additive, rerunnable migration for the existing products table (MySQL/MariaDB).
SET @ddl = IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='products' AND column_name='stock'), 'SELECT 1', 'ALTER TABLE products ADD COLUMN stock INT NOT NULL DEFAULT 20');
PREPARE inventory_step FROM @ddl;
EXECUTE inventory_step;
DEALLOCATE PREPARE inventory_step;
SET @ddl = IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='products' AND column_name='active'), 'SELECT 1', 'ALTER TABLE products ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE');
PREPARE inventory_step FROM @ddl;
EXECUTE inventory_step;
DEALLOCATE PREPARE inventory_step;
SET @ddl = IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='products' AND column_name='admin_version'), 'SELECT 1', 'ALTER TABLE products ADD COLUMN admin_version INT NOT NULL DEFAULT 0');
PREPARE inventory_step FROM @ddl;
EXECUTE inventory_step;
DEALLOCATE PREPARE inventory_step;
CREATE TABLE IF NOT EXISTS product_content (
    product_id INT PRIMARY KEY,
    description TEXT NOT NULL,
    specs TEXT NOT NULL,
    gallery TEXT NOT NULL,
    FOREIGN KEY (product_id) REFERENCES products(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
