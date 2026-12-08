-- Apply with the application stopped. Legacy prices stay unknown.
ALTER TABLE order_items ADD COLUMN IF NOT EXISTS original_price INT NULL;
ALTER TABLE orders ADD COLUMN IF NOT EXISTS payment_due_at TIMESTAMP NULL DEFAULT NULL;
CREATE INDEX IF NOT EXISTS order_payment_expiry ON orders(payment_method,payment_status,status,payment_due_at);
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
