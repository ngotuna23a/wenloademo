package model;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ReturnDAO extends ProductDAO {
    public enum Status {
        REQUESTED("Chờ duyệt trả hàng"), APPROVED("Đã xác nhận trả hàng/hoàn tiền"), REJECTED("Từ chối trả hàng");

        public final String label;
        Status(String label) { this.label = label; }
    }

    public record Request(long id, long orderId, Status status, String reason, String response,
                          Timestamp requestedAt, Timestamp decidedAt, Integer decidedBy) { }

    public Request find(long orderId, Integer customer) throws SQLException {
        String sql = "SELECT r.* FROM order_returns r JOIN orders o ON o.id=r.order_id WHERE r.order_id=?"
                + (customer == null ? "" : " AND o.customer_id=?");
        try (Connection connection = openConnection(); PreparedStatement query = connection.prepareStatement(sql)) {
            query.setLong(1, orderId);
            if (customer != null) query.setInt(2, customer);
            try (ResultSet rows = query.executeQuery()) { return rows.next() ? row(rows) : null; }
        }
    }

    public Map<Long, Request> findForOrders(List<Order> orders, Integer customer) throws SQLException {
        Map<Long, Request> requests = new LinkedHashMap<>();
        if (orders.isEmpty()) return requests;
        String placeholders = String.join(",", Collections.nCopies(orders.size(), "?"));
        String sql = "SELECT r.* FROM order_returns r JOIN orders o ON o.id=r.order_id WHERE r.order_id IN ("
                + placeholders + ")" + (customer == null ? "" : " AND o.customer_id=?");
        try (Connection connection = openConnection(); PreparedStatement query = connection.prepareStatement(sql)) {
            int index = 1;
            for (Order order : orders) query.setLong(index++, order.id());
            if (customer != null) query.setInt(index, customer);
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) {
                    Request request = row(rows);
                    requests.put(request.orderId(), request);
                }
            }
        }
        return requests;
    }

    public boolean eligible(long orderId, int customer) throws SQLException {
        String sql = "SELECT id FROM orders WHERE id=? AND customer_id=? AND status='COMPLETED'"
                + " AND received_at<=CURRENT_TIMESTAMP AND received_at>=DATE_SUB(CURRENT_TIMESTAMP,INTERVAL 7 DAY)"
                + " AND NOT EXISTS (SELECT 1 FROM order_returns WHERE order_id=orders.id)";
        try (Connection connection = openConnection(); PreparedStatement query = connection.prepareStatement(sql)) {
            query.setLong(1, orderId);
            query.setInt(2, customer);
            try (ResultSet rows = query.executeQuery()) { return rows.next(); }
        }
    }

    /** The order row serializes duplicate requests and concurrent seller decisions. */
    public long request(long orderId, int customer, String reason) throws SQLException, OrderDAO.Conflict {
        String explanation = text(reason, true, "Vui lòng nhập lý do trả hàng (tối đa 1000 ký tự).");
        try (Connection connection = openConnection()) {
            connection.setAutoCommit(false);
            try {
                boolean allowed;
                try (PreparedStatement lock = connection.prepareStatement(
                        "SELECT status='COMPLETED' AND received_at<=CURRENT_TIMESTAMP"
                        + " AND received_at>=DATE_SUB(CURRENT_TIMESTAMP,INTERVAL 7 DAY) AS allowed"
                        + " FROM orders WHERE id=? AND customer_id=? FOR UPDATE")) {
                    lock.setLong(1, orderId);
                    lock.setInt(2, customer);
                    try (ResultSet rows = lock.executeQuery()) {
                        if (!rows.next()) throw new OrderDAO.Conflict("Đơn hàng không tồn tại.");
                        allowed = rows.getBoolean("allowed");
                    }
                }
                Request existing = locked(connection, orderId);
                if (existing != null) {
                    connection.commit();
                    return existing.id();
                }
                if (!allowed) throw new OrderDAO.Conflict("Bạn có thể yêu cầu trả hàng trong vòng 7 ngày kể từ lúc nhận hàng.");
                long id;
                try (PreparedStatement insert = connection.prepareStatement(
                        "INSERT INTO order_returns(order_id,reason) VALUES (?,?)", Statement.RETURN_GENERATED_KEYS)) {
                    insert.setLong(1, orderId);
                    insert.setString(2, explanation);
                    insert.executeUpdate();
                    try (ResultSet keys = insert.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Missing return request ID");
                        id = keys.getLong(1);
                    }
                }
                NotificationDAO.managerEvent(connection, orderId, "RETURN_REQUESTED", "Có yêu cầu trả hàng");
                connection.commit();
                return id;
            } catch (SQLException | RuntimeException | OrderDAO.Conflict failure) {
                connection.rollback();
                throw failure;
            }
        }
    }

    public void decide(long orderId, int actor, Status decision, String response)
            throws SQLException, OrderDAO.Conflict {
        if (decision != Status.APPROVED && decision != Status.REJECTED) throw new IllegalArgumentException();
        String answer = text(response, decision == Status.REJECTED,
                "Nhập phản hồi khi từ chối trả hàng (tối đa 1000 ký tự).");
        try (Connection connection = openConnection()) {
            connection.setAutoCommit(false);
            try {
                String orderStatus;
                try (PreparedStatement lock = connection.prepareStatement("SELECT status FROM orders WHERE id=? FOR UPDATE")) {
                    lock.setLong(1, orderId);
                    try (ResultSet rows = lock.executeQuery()) {
                        if (!rows.next()) throw new OrderDAO.Conflict("Đơn hàng không tồn tại.");
                        orderStatus = rows.getString("status");
                    }
                }
                Request existing = locked(connection, orderId);
                if (existing == null) throw new OrderDAO.Conflict("Đơn hàng chưa có yêu cầu trả hàng.");
                if (existing.status() == decision) {
                    connection.commit();
                    return;
                }
                if (existing.status() != Status.REQUESTED)
                    throw new OrderDAO.Conflict("Yêu cầu trả hàng đã được xử lý. Vui lòng tải lại trang.");
                if (!Order.Status.COMPLETED.name().equals(orderStatus))
                    throw new OrderDAO.Conflict("Chỉ xử lý trả hàng cho đơn đã hoàn tất.");
                try (PreparedStatement update = connection.prepareStatement(
                        "UPDATE order_returns SET status=?,response=?,decided_by=?,decided_at=CURRENT_TIMESTAMP WHERE id=?")) {
                    update.setString(1, decision.name());
                    update.setString(2, answer);
                    update.setInt(3, actor);
                    update.setLong(4, existing.id());
                    update.executeUpdate();
                }
                if (decision == Status.APPROVED) {
                    ReturnReceivingDAO.prepare(connection, orderId);
                    NotificationDAO.managerEvent(connection, orderId, "RETURN_RECEIVING", "Đơn đã duyệt, chờ nhận hàng trả");
                    OrderDAO.updateSales(connection, orderId, -1);
                    try (PreparedStatement update = connection.prepareStatement(
                            "UPDATE orders SET status='RETURNED',payment_status='REFUNDED' WHERE id=?")) {
                        update.setLong(1, orderId);
                        update.executeUpdate();
                    }
                    try (PreparedStatement event = connection.prepareStatement(
                            "INSERT INTO order_events(order_id,status,actor_id,actor_role,note) VALUES(?,'RETURNED',?,'ADMIN',?)")) {
                        event.setLong(1, orderId);
                        event.setInt(2, actor);
                        event.setString(3, "Xác nhận trả hàng và hoàn tiền toàn bộ đơn.");
                        event.executeUpdate();
                    }
                    NotificationDAO.orderEvent(connection, orderId, Order.Status.RETURNED);
                } else {
                    NotificationDAO.returnRejected(connection, orderId);
                }
                connection.commit();
            } catch (SQLException | RuntimeException | OrderDAO.Conflict failure) {
                connection.rollback();
                throw failure;
            }
        }
    }

    private Request locked(Connection connection, long orderId) throws SQLException {
        try (PreparedStatement query = connection.prepareStatement("SELECT * FROM order_returns WHERE order_id=? FOR UPDATE")) {
            query.setLong(1, orderId);
            try (ResultSet rows = query.executeQuery()) { return rows.next() ? row(rows) : null; }
        }
    }

    private Request row(ResultSet rows) throws SQLException {
        Integer actor = rows.getObject("decided_by") == null ? null : rows.getInt("decided_by");
        return new Request(rows.getLong("id"), rows.getLong("order_id"), Status.valueOf(rows.getString("status")),
                rows.getString("reason"), rows.getString("response"), rows.getTimestamp("requested_at"),
                rows.getTimestamp("decided_at"), actor);
    }

    private String text(String raw, boolean required, String message) {
        String value = raw == null ? "" : raw.strip();
        if ((required && value.isEmpty()) || value.length() > 1000) throw new IllegalArgumentException(message);
        return value;
    }
}
