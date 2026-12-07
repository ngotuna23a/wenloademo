-- Run after 009-complete-product-content.sql. Additive and rerunnable.
SET @fulfillment_ddl = IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='orders' AND column_name='payment_method'), 'SELECT 1', 'ALTER TABLE orders ADD COLUMN payment_method VARCHAR(20) NOT NULL DEFAULT ''COD'', ADD COLUMN payment_status VARCHAR(20) NOT NULL DEFAULT ''UNPAID'', ADD COLUMN received_at TIMESTAMP NULL DEFAULT NULL');
PREPARE fulfillment_statement FROM @fulfillment_ddl;
EXECUTE fulfillment_statement;
DEALLOCATE PREPARE fulfillment_statement;

-- Historical delivery dates use actual completion events only.
UPDATE orders o JOIN (
    SELECT order_id, MIN(created_at) AS completed_at FROM order_events
    WHERE status='COMPLETED' GROUP BY order_id
) e ON e.order_id=o.id SET o.received_at=e.completed_at
WHERE o.status='COMPLETED' AND o.received_at IS NULL;
UPDATE orders SET payment_status='PAID'
WHERE status='COMPLETED' AND payment_method='COD' AND payment_status='UNPAID';

CREATE TABLE IF NOT EXISTS payment_settings (
    id TINYINT NOT NULL PRIMARY KEY,
    bank_name VARCHAR(100) NOT NULL DEFAULT '',
    account_number VARCHAR(50) NOT NULL DEFAULT '',
    account_holder VARCHAR(150) NOT NULL DEFAULT ''
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
INSERT IGNORE INTO payment_settings(id,bank_name,account_number,account_holder)
VALUES(1,'ABCBank','9993979','TunaShop');

CREATE TABLE IF NOT EXISTS order_payment_confirmations (
    order_id BIGINT NOT NULL PRIMARY KEY,
    actor_id INT NOT NULL,
    confirmed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    FOREIGN KEY (actor_id) REFERENCES accounts(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
