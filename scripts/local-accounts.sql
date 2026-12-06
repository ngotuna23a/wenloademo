-- Optional loopback fixtures. Run after accounts.sql on a local database.
SET NAMES utf8mb4;
INSERT INTO accounts (email, display_name, role, password_hash, local_only) VALUES
    ('khach@example.test', 'Minh Anh', 'CUSTOMER', '600000:jmPPSUgzJX/FfVvMKt3bVQ==:5xZnxjPcAxz5YIzvNXQ1CKwtmTCu0mEMcLjnOE5/STw=', TRUE),
    ('quanly@example.test', 'Quản lý cửa hàng', 'ADMIN', '600000:ab+dprEfbHqsOktc3M1UMQ==:/SHNWmHQCmr7xVqHNj168VrOYIxLfJR2XbP8ImxBmQQ=', TRUE)
ON DUPLICATE KEY UPDATE email = VALUES(email);
