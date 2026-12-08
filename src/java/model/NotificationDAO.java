package model;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class NotificationDAO extends ProductDAO {
    public record Item(long id, long orderId, String title, String body, String time, boolean unread) { }
    public record Feed(long unread, List<Item> items) { }

    /** Called inside the order transaction so rolled-back changes never produce notifications. */
    public static void orderEvent(Connection db, long order, Order.Status status) throws SQLException {
        String title = switch (status) {
            case PENDING -> "Đặt hàng thành công";
            case CONFIRMED -> "Cửa hàng đã xác nhận đơn";
            case SHIPPING -> "Đơn hàng đang được giao";
            case COMPLETED -> "Đơn hàng đã hoàn tất";
            case CANCELLED -> "Đơn hàng đã hủy";
            case RETURNED -> "Đã xác nhận trả hàng/hoàn tiền";
        };
        publish(db, order, status.name(), title, "Đơn TS-" + order + ": " + status.label + ". Xem chi tiết đơn hàng.");
        if (status == Order.Status.PENDING) managerEvent(db, order, "NEW_ORDER", "Có đơn hàng mới");
        if (status == Order.Status.CANCELLED) {
            try (PreparedStatement query = db.prepareStatement("SELECT payment_status FROM orders WHERE id=?")) {
                query.setLong(1, order);
                try (ResultSet row = query.executeQuery()) {
                    if (row.next() && "REFUND_PENDING".equals(row.getString(1)))
                        managerEvent(db, order, "REFUND_PENDING", "Có khoản cần hoàn tiền");
                }
            }
        }
    }

    public static void managerEvent(Connection db, long order, String type, String title) throws SQLException {
        try (PreparedStatement query = db.prepareStatement(
                "INSERT INTO manager_notifications(order_id,event_type,title,body) VALUES(?,?,?,?)"
                + " ON DUPLICATE KEY UPDATE id=manager_notifications.id")) {
            query.setLong(1, order); query.setString(2, type); query.setString(3, title);
            query.setString(4, "Đơn TS-" + order + ". Mở chi tiết để xử lý.");
            query.executeUpdate();
        }
    }

    public Feed managerFeed(int manager) throws SQLException {
        return managerFeed(manager, 0);
    }

    public Feed managerFeed(int manager, long before) throws SQLException {
        try (Connection db = openConnection()) {
            db.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            db.setAutoCommit(false);
            try {
                long unread;
                String join = " FROM manager_notifications n LEFT JOIN manager_notification_reads r"
                        + " ON r.notification_id=n.id AND r.manager_id=?";
                try (PreparedStatement query = db.prepareStatement("SELECT COUNT(*)" + join + " WHERE r.notification_id IS NULL")) {
                    query.setInt(1, manager);
                    try (ResultSet rows = query.executeQuery()) { rows.next(); unread = rows.getLong(1); }
                }
                List<Item> items = new ArrayList<>();
                try (PreparedStatement query = db.prepareStatement("SELECT n.id,n.order_id,n.title,n.body,n.created_at,r.read_at"
                        + join + (before > 0 ? " WHERE n.id<?" : "") + " ORDER BY n.id DESC LIMIT 20")) {
                    query.setInt(1, manager);
                    if (before > 0) query.setLong(2, before);
                    try (ResultSet rows = query.executeQuery()) {
                        while (rows.next()) items.add(new Item(rows.getLong(1), rows.getLong(2), rows.getString(3), rows.getString(4),
                                rows.getTimestamp(5).toInstant().toString(), rows.getTimestamp(6) == null));
                    }
                }
                db.commit();
                return new Feed(unread, items);
            } catch (SQLException failure) { db.rollback(); throw failure; }
        }
    }

    public void managerRead(int manager, long id, boolean allThrough) throws SQLException {
        try (Connection db = openConnection(); PreparedStatement query = db.prepareStatement(
                "INSERT IGNORE INTO manager_notification_reads(manager_id,notification_id)"
                + " SELECT ?,id FROM manager_notifications WHERE id" + (allThrough ? "<=?" : "=?"))) {
            query.setInt(1, manager); query.setLong(2, id); query.executeUpdate();
        }
    }

    public static void returnRejected(Connection db, long order) throws SQLException {
        publish(db, order, "RETURN_REJECTED", "Cửa hàng đã phản hồi yêu cầu trả hàng",
                "Yêu cầu trả hàng của đơn TS-" + order + " đã bị từ chối. Xem phản hồi của cửa hàng trong chi tiết đơn.");
    }

    public static void paymentEvent(Connection db, long order, boolean refund) throws SQLException {
        publish(db, order, refund ? "REFUND_CONFIRMED" : "PAYMENT_CONFIRMED",
                refund ? "Cửa hàng đã hoàn tiền" : "Cửa hàng đã nhận chuyển khoản",
                "Đơn TS-" + order + (refund ? " đã được xác nhận hoàn tiền. Xem chi tiết hoàn tiền trong đơn."
                        : " đã được xác nhận thanh toán. Cửa hàng sẽ tiếp tục xử lý đơn."));
    }

    private static void publish(Connection db, long order, String type, String title, String body) throws SQLException {
        try (PreparedStatement query = db.prepareStatement(
                "INSERT INTO order_notifications(customer_id,order_id,event_type,title,body)"
                + " SELECT orders.customer_id,orders.id,?,?,? FROM orders WHERE orders.id=?"
                + " ON DUPLICATE KEY UPDATE id=order_notifications.id")) {
            query.setString(1, type); query.setString(2, title); query.setString(3, body); query.setLong(4, order);
            query.executeUpdate();
        }
    }

    public Feed feed(int customer) throws SQLException { return feed(customer, 0); }

    public Feed feed(int customer, long before) throws SQLException {
        try (Connection db = openConnection()) {
            db.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            db.setAutoCommit(false);
            try {
                long unread;
                try (PreparedStatement query = db.prepareStatement("SELECT COUNT(*) FROM order_notifications WHERE customer_id=? AND read_at IS NULL")) {
                    query.setInt(1, customer);
                    try (ResultSet rows = query.executeQuery()) { rows.next(); unread = rows.getLong(1); }
                }
                List<Item> items = new ArrayList<>();
                try (PreparedStatement query = db.prepareStatement(
                        "SELECT id,order_id,title,body,created_at,read_at FROM order_notifications WHERE customer_id=?" + (before > 0 ? " AND id<?" : "") + " ORDER BY id DESC LIMIT 20")) {
                    query.setInt(1, customer);
                    if (before > 0) query.setLong(2, before);
                    try (ResultSet rows = query.executeQuery()) {
                        while (rows.next()) items.add(new Item(rows.getLong(1), rows.getLong(2), rows.getString(3), rows.getString(4),
                                rows.getTimestamp(5).toInstant().toString(), rows.getTimestamp(6) == null));
                    }
                }
                db.commit();
                return new Feed(unread, items);
            } catch (SQLException failure) { db.rollback(); throw failure; }
        }
    }

    public void read(int customer, long id, boolean allThrough) throws SQLException {
        try (Connection db = openConnection(); PreparedStatement query = db.prepareStatement(
                "UPDATE order_notifications SET read_at=COALESCE(read_at,CURRENT_TIMESTAMP) WHERE customer_id=? AND id"
                + (allThrough ? "<=?" : "=?"))) {
            query.setInt(1, customer); query.setLong(2, id); query.executeUpdate();
        }
    }
}
