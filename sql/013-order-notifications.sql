-- Run after 012-return-refunds.sql. Safe to run repeatedly.
CREATE TABLE IF NOT EXISTS order_notifications (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    customer_id INT NOT NULL,
    order_id BIGINT NOT NULL,
    event_type VARCHAR(24) NOT NULL,
    title VARCHAR(100) NOT NULL,
    body VARCHAR(350) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    read_at TIMESTAMP NULL DEFAULT NULL,
    UNIQUE KEY order_notification_event (order_id,event_type),
    INDEX customer_unread (customer_id,read_at,id),
    FOREIGN KEY (customer_id) REFERENCES accounts(id) ON DELETE CASCADE,
    FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Existing recent changes stay discoverable, reruns preserve read state.
INSERT IGNORE INTO order_notifications(customer_id,order_id,event_type,title,body,created_at)
SELECT o.customer_id,o.id,e.status,
    CASE e.status
        WHEN 'CONFIRMED' THEN 'Cửa hàng đã xác nhận đơn'
        WHEN 'SHIPPING' THEN 'Đơn hàng đang được giao'
        WHEN 'COMPLETED' THEN 'Đơn hàng đã hoàn tất'
        WHEN 'CANCELLED' THEN 'Đơn hàng đã hủy'
        WHEN 'RETURNED' THEN 'Đã xác nhận trả hàng/hoàn tiền'
    END,
    CONCAT('Đơn TS-',o.id,': ',CASE e.status
        WHEN 'CONFIRMED' THEN 'Đã xác nhận'
        WHEN 'SHIPPING' THEN 'Đang giao'
        WHEN 'COMPLETED' THEN 'Hoàn tất'
        WHEN 'CANCELLED' THEN 'Đã hủy'
        WHEN 'RETURNED' THEN 'Trả hàng/hoàn tiền'
    END,'. Xem chi tiết đơn hàng.'),e.created_at
FROM order_events e JOIN orders o ON o.id=e.order_id
WHERE e.status IN ('CONFIRMED','SHIPPING','COMPLETED','CANCELLED','RETURNED')
AND e.created_at>=CURRENT_TIMESTAMP-INTERVAL 30 DAY
ORDER BY e.id;

INSERT IGNORE INTO order_notifications(customer_id,order_id,event_type,title,body,created_at)
SELECT o.customer_id,o.id,'RETURN_REJECTED','Cửa hàng đã phản hồi yêu cầu trả hàng',
    CONCAT('Yêu cầu trả hàng của đơn TS-',o.id,' đã bị từ chối. Xem phản hồi trong chi tiết đơn.'),r.decided_at
FROM order_returns r JOIN orders o ON o.id=r.order_id
WHERE r.status='REJECTED' AND r.decided_at>=CURRENT_TIMESTAMP-INTERVAL 30 DAY;
