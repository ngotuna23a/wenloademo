-- Run after scripts/accounts.sql. Safe to run repeatedly.
CREATE TABLE IF NOT EXISTS support_conversations (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    customer_id INT NULL,
    guest_key CHAR(36) CHARACTER SET ascii NULL,
    customer_seen BIGINT NOT NULL DEFAULT 0,
    admin_seen BIGINT NOT NULL DEFAULT 0,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY support_customer (customer_id),
    UNIQUE KEY support_guest (guest_key),
    INDEX support_updated (updated_at,id),
    FOREIGN KEY (customer_id) REFERENCES accounts(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS support_messages (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    conversation_id BIGINT NOT NULL,
    request_key CHAR(36) CHARACTER SET ascii NOT NULL,
    sender_role ENUM('CUSTOMER','ADMIN') NOT NULL,
    body VARCHAR(2000) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY support_request (conversation_id,request_key),
    INDEX support_history (conversation_id,id),
    FOREIGN KEY (conversation_id) REFERENCES support_conversations(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
