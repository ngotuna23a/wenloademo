-- Run after 014-commerce-updates.sql. Reruns preserve read state.
CREATE TABLE IF NOT EXISTS manager_notifications (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 order_id BIGINT NOT NULL,
 event_type VARCHAR(24) NOT NULL,
 title VARCHAR(100) NOT NULL,
 body VARCHAR(350) NOT NULL,
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE KEY manager_order_event(order_id,event_type),
 FOREIGN KEY(order_id) REFERENCES orders(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS manager_notification_reads (
 manager_id INT NOT NULL,
 notification_id BIGINT NOT NULL,
 read_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY(manager_id,notification_id),
 FOREIGN KEY(manager_id) REFERENCES accounts(id) ON DELETE CASCADE,
 FOREIGN KEY(notification_id) REFERENCES manager_notifications(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
INSERT IGNORE INTO manager_notifications(order_id,event_type,title,body)
 SELECT id,'NEW_ORDER','Có đơn hàng mới',CONCAT('Đơn TS-',id,' đang chờ xác nhận.') FROM orders WHERE status='PENDING';
INSERT IGNORE INTO manager_notifications(order_id,event_type,title,body)
 SELECT order_id,'RETURN_REQUESTED','Có yêu cầu trả hàng',CONCAT('Khách yêu cầu trả hàng cho đơn TS-',order_id,'.') FROM order_returns WHERE status='REQUESTED';
INSERT IGNORE INTO manager_notifications(order_id,event_type,title,body)
 SELECT id,'REFUND_PENDING','Có khoản cần hoàn tiền',CONCAT('Đơn TS-',id,' đang chờ hoàn tiền.') FROM orders WHERE payment_status='REFUND_PENDING';
