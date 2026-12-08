-- Run after 011-order-returns.sql, before deploying the refund workflow.
-- Reconcile previously approved returns with the full-order refund decision.
START TRANSACTION;
UPDATE orders o JOIN order_returns r ON r.order_id=o.id
SET o.status='RETURNED',o.payment_status='REFUNDED'
WHERE r.status='APPROVED' AND o.status IN ('COMPLETED','RETURNED')
AND (o.status<>'RETURNED' OR o.payment_status<>'REFUNDED');

INSERT INTO order_events(order_id,status,actor_id,actor_role,note,created_at)
SELECT o.id,'RETURNED',r.decided_by,IF(r.decided_by IS NULL,'SYSTEM','ADMIN'),
       'Xác nhận trả hàng và hoàn tiền toàn bộ đơn.',COALESCE(r.decided_at,CURRENT_TIMESTAMP)
FROM orders o JOIN order_returns r ON r.order_id=o.id
WHERE o.status='RETURNED' AND r.status='APPROVED'
AND NOT EXISTS (SELECT 1 FROM order_events e WHERE e.order_id=o.id AND e.status='RETURNED');
COMMIT;
