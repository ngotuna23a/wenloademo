-- Apply with the application stopped. Legacy prices stay unknown.
SET @commerce_ddl = IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='order_items' AND column_name='original_price'), 'SELECT 1', 'ALTER TABLE order_items ADD COLUMN original_price INT NULL');
PREPARE commerce_statement FROM @commerce_ddl;
EXECUTE commerce_statement;
DEALLOCATE PREPARE commerce_statement;
SET @commerce_ddl = IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='orders' AND column_name='payment_due_at'), 'SELECT 1', 'ALTER TABLE orders ADD COLUMN payment_due_at TIMESTAMP NULL DEFAULT NULL');
PREPARE commerce_statement FROM @commerce_ddl;
EXECUTE commerce_statement;
DEALLOCATE PREPARE commerce_statement;
SET @commerce_ddl = IF(EXISTS(SELECT 1 FROM information_schema.statistics WHERE table_schema=DATABASE() AND table_name='orders' AND index_name='order_payment_expiry'), 'SELECT 1', 'CREATE INDEX order_payment_expiry ON orders(payment_method,payment_status,status,payment_due_at)');
PREPARE commerce_statement FROM @commerce_ddl;
EXECUTE commerce_statement;
DEALLOCATE PREPARE commerce_statement;
UPDATE orders SET payment_due_at=DATE_ADD(CURRENT_TIMESTAMP,INTERVAL 24 HOUR)
WHERE payment_method='BANK_TRANSFER' AND payment_status='UNPAID'
AND status IN ('PENDING','CONFIRMED') AND payment_due_at IS NULL;

CREATE TABLE IF NOT EXISTS order_refund_confirmations (
    order_id BIGINT NOT NULL PRIMARY KEY,
    actor_id INT NOT NULL,
    note VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    FOREIGN KEY (actor_id) REFERENCES accounts(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- The counter represents units from completed orders, including legacy orders.
UPDATE products p LEFT JOIN (
    SELECT i.product_id,SUM(i.quantity) AS sold FROM order_items i
    JOIN orders o ON o.id=i.order_id WHERE o.status='COMPLETED' GROUP BY i.product_id
) s ON s.product_id=p.id SET p.sales_count=COALESCE(s.sold,0);
