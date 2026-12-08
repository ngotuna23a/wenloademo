-- New approvals create an awaiting receipt. Existing approved returns need manual reconciliation.
CREATE TABLE IF NOT EXISTS return_receipts (
 order_id BIGINT NOT NULL PRIMARY KEY,
 received_at TIMESTAMP NULL DEFAULT NULL,
 received_by INT NULL,
 note VARCHAR(1000) NOT NULL DEFAULT '',
 FOREIGN KEY(order_id) REFERENCES orders(id) ON DELETE CASCADE,
 FOREIGN KEY(received_by) REFERENCES accounts(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS return_receipt_items (
 order_id BIGINT NOT NULL,
 product_id INT NOT NULL,
 quantity INT NOT NULL,
 restocked INT NOT NULL,
 PRIMARY KEY(order_id,product_id),
 FOREIGN KEY(order_id) REFERENCES return_receipts(order_id) ON DELETE CASCADE,
 FOREIGN KEY(product_id) REFERENCES products(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
