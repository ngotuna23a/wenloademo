-- Run before enabling SHOP_BOT_ENABLED. Additive and rerunnable on MySQL/MariaDB.
ALTER TABLE support_messages MODIFY sender_role ENUM('CUSTOMER','ADMIN','BOT') NOT NULL;
SET @bot_ddl = IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='support_conversations' AND column_name='bot_disabled'), 'SELECT 1', 'ALTER TABLE support_conversations ADD COLUMN bot_disabled BOOLEAN NOT NULL DEFAULT FALSE');
PREPARE bot_statement FROM @bot_ddl;
EXECUTE bot_statement;
DEALLOCATE PREPARE bot_statement;
SET @bot_ddl = IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='support_conversations' AND column_name='bot_revision'), 'SELECT 1', 'ALTER TABLE support_conversations ADD COLUMN bot_revision INT NOT NULL DEFAULT 0');
PREPARE bot_statement FROM @bot_ddl;
EXECUTE bot_statement;
DEALLOCATE PREPARE bot_statement;
CREATE TABLE IF NOT EXISTS support_bot_jobs (
    conversation_id BIGINT NOT NULL,
    request_key CHAR(36) CHARACTER SET ascii NOT NULL,
    api_reserved BOOLEAN NOT NULL DEFAULT FALSE,
    finished BOOLEAN NOT NULL DEFAULT FALSE,
    bot_revision INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY(conversation_id,request_key),
    INDEX bot_conversation_time(conversation_id,created_at),
    FOREIGN KEY(conversation_id) REFERENCES support_conversations(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS support_bot_usage (
    usage_day DATE NOT NULL PRIMARY KEY,
    calls INT NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
