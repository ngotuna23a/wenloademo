-- Run after 010-order-fulfillment.sql. Safe to run repeatedly.
CREATE TABLE IF NOT EXISTS order_returns (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    status VARCHAR(12) NOT NULL DEFAULT 'REQUESTED',
    reason VARCHAR(1000) NOT NULL,
    response VARCHAR(1000) NOT NULL DEFAULT '',
    requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    decided_at TIMESTAMP NULL DEFAULT NULL,
    decided_by INT NULL,
    UNIQUE KEY order_return_once (order_id),
    INDEX order_return_inbox (status, requested_at),
    FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    FOREIGN KEY (decided_by) REFERENCES accounts(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
