-- Apply after products and accounts. Existing records are preserved.
CREATE TABLE IF NOT EXISTS customer_profiles (
    customer_id INT NOT NULL PRIMARY KEY,
    recipient VARCHAR(100) NOT NULL DEFAULT '',
    phone VARCHAR(20) NOT NULL DEFAULT '',
    address VARCHAR(350) NOT NULL DEFAULT '',
    FOREIGN KEY (customer_id) REFERENCES accounts(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS customer_cart (
    customer_id INT NOT NULL,
    product_id INT NOT NULL,
    quantity INT NOT NULL,
    PRIMARY KEY (customer_id, product_id),
    FOREIGN KEY (customer_id) REFERENCES accounts(id) ON DELETE CASCADE,
    FOREIGN KEY (product_id) REFERENCES products(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS cart_merges (
    customer_id INT NOT NULL,
    merge_key CHAR(36) CHARACTER SET ascii NOT NULL,
    PRIMARY KEY (customer_id, merge_key),
    FOREIGN KEY (customer_id) REFERENCES accounts(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
