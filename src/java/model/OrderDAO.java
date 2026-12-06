package model;

import java.sql.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import model.Order.*;

public class OrderDAO extends ProductDAO {
    public static final class Conflict extends Exception {
        public Conflict(String message) { super(message); }
    }

    /** Merchandise updates and order snapshots use one InnoDB transaction. */
    public long place(int customer, Draft draft, Delivery delivery) throws SQLException, Conflict {
        Connection c = openConnection();
        try {
            c.setAutoCommit(false);
            try {
                long id;
                try (PreparedStatement p = c.prepareStatement("INSERT INTO orders "
                        + "(customer_id,request_key,recipient,phone,address) VALUES (?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    p.setInt(1, customer);
                    p.setString(2, draft.key());
                    p.setString(3, delivery.recipient());
                    p.setString(4, delivery.phone());
                    p.setString(5, delivery.address());
                    p.executeUpdate();
                    try (ResultSet keys = p.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Missing order id");
                        id = keys.getLong(1);
                    }
                }
                // Consistent product lock order across all baskets and cancellations.
                List<Line> lines = new ArrayList<>(draft.lines());
                lines.sort(Comparator.comparingInt(Line::id));
                long total = 0;
                try (PreparedStatement lock = c.prepareStatement("SELECT name,price,stock,active FROM products WHERE id=? FOR UPDATE");
                     PreparedStatement reserve = c.prepareStatement("UPDATE products SET stock=stock-?,sales_count=COALESCE(sales_count,0)+? WHERE id=? AND COALESCE(sales_count,0)<=?");
                     PreparedStatement save = c.prepareStatement("INSERT INTO order_items (order_id,product_id,product_name,unit_price,quantity) VALUES (?,?,?,?,?)")) {
                    for (Line item : lines) {
                        lock.setInt(1, item.id());
                        String name;
                        int price;
                        try (ResultSet r = lock.executeQuery()) {
                            if (!r.next() || !r.getBoolean("active") || r.getInt("stock") < item.quantity()) {
                                throw new Conflict(item.name() + " hiện không đủ số lượng. Vui lòng điều chỉnh giỏ hàng.");
                            }
                            name = r.getString("name");
                            price = r.getInt("price");
                            if (price != item.price()) throw new Conflict("Giá của " + name + " vừa thay đổi. Vui lòng chọn lại từ giỏ hàng.");
                        }
                        reserve.setInt(1, item.quantity());
                        reserve.setInt(2, item.quantity());
                        reserve.setInt(3, item.id());
                        reserve.setInt(4, Integer.MAX_VALUE - item.quantity());
                        if (reserve.executeUpdate() != 1) throw new SQLException("Cannot reserve product");
                        save.setLong(1, id);
                        save.setInt(2, item.id());
                        save.setString(3, name);
                        save.setInt(4, price);
                        save.setInt(5, item.quantity());
                        save.executeUpdate();
                        total = Math.addExact(total, (long) price * item.quantity());
                    }
                }
                try (PreparedStatement p = c.prepareStatement("UPDATE orders SET total=? WHERE id=?")) {
                    p.setLong(1, total);
                    p.setLong(2, id);
                    p.executeUpdate();
                }
                c.commit();
                return id;
            } catch (SQLException failure) {
                c.rollback();
                if (failure.getErrorCode() == 1062) {
                    Long existing = findByKey(c, customer, draft.key());
                    if (existing != null) return existing;
                }
                throw failure;
            } catch (RuntimeException | Conflict failure) {
                c.rollback();
                throw failure;
            }
        } finally {
            try { c.close(); }
            catch (SQLException closeFailure) {
                java.util.logging.Logger.getLogger(OrderDAO.class.getName()).warning("Could not close order database connection.");
            }
        }
    }

    public Long findByKey(int customer, String key) throws SQLException {
        try (Connection c = openConnection()) { return findByKey(c, customer, key); }
    }
    private Long findByKey(Connection c, int customer, String key) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("SELECT id FROM orders WHERE customer_id=? AND request_key=?")) {
            p.setInt(1, customer);
            p.setString(2, key);
            try (ResultSet r = p.executeQuery()) { return r.next() ? r.getLong(1) : null; }
        }
    }

    /** null customer is used only after server-side ADMIN authorization. */
    public List<Order> read(Integer customer, Long orderId) throws SQLException {
        String sql = "SELECT id,recipient,phone,address,status,total,created_at FROM orders WHERE 1=1"
                + (customer != null ? " AND customer_id=?" : "") + (orderId != null ? " AND id=?" : "")
                + " ORDER BY id DESC";
        try (Connection c = openConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            int index = 1;
            if (customer != null) p.setInt(index++, customer);
            if (orderId != null) p.setLong(index, orderId);
            List<Order> orders = new ArrayList<>();
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    orders.add(new Order(r.getLong("id"), r.getString("recipient"), r.getString("phone"),
                            r.getString("address"), Status.valueOf(r.getString("status")), r.getLong("total"),
                            r.getTimestamp("created_at"), orderId == null ? List.of() : lines(c, orderId)));
                }
            }
            if (customer == null && orderId == null)
                orders.sort(Comparator.comparing(order -> order.status() != Status.PENDING));
            return orders;
        }
    }

    private List<Line> lines(Connection c, long id) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("SELECT product_id,product_name,unit_price,quantity FROM order_items WHERE order_id=? ORDER BY product_id")) {
            p.setLong(1, id);
            List<Line> result = new ArrayList<>();
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) result.add(new Line(r.getInt(1), r.getString(2), r.getInt(3), r.getInt(4)));
            }
            return result;
        }
    }

    public void transition(long id, Status next) throws SQLException, Conflict {
        try (Connection c = openConnection()) {
            c.setAutoCommit(false);
            try {
                Status current;
                try (PreparedStatement p = c.prepareStatement("SELECT status FROM orders WHERE id=? FOR UPDATE")) {
                    p.setLong(1, id);
                    try (ResultSet r = p.executeQuery()) {
                        if (!r.next()) throw new Conflict("Đơn hàng không tồn tại.");
                        current = Status.valueOf(r.getString(1));
                    }
                }
                if (current != next) {
                    if (!current.next().contains(next)) throw new Conflict("Đơn hàng đã thay đổi. Vui lòng xem lại trạng thái hiện tại.");
                    if (next == Status.CANCELLED) {
                        try (PreparedStatement restore = c.prepareStatement("UPDATE products SET stock=stock+?, sales_count=GREATEST(0,COALESCE(sales_count,0)-?) WHERE id=?")) {
                            for (Line line : lines(c, id)) {
                                restore.setInt(1, line.quantity());
                                restore.setInt(2, line.quantity());
                                restore.setInt(3, line.id());
                                if (restore.executeUpdate() != 1) throw new SQLException("Missing stock row");
                            }
                        }
                    }
                    try (PreparedStatement update = c.prepareStatement("UPDATE orders SET status=? WHERE id=?")) {
                        update.setString(1, next.name());
                        update.setLong(2, id);
                        update.executeUpdate();
                    }
                }
                c.commit();
            } catch (SQLException | RuntimeException | Conflict failure) {
                c.rollback();
                throw failure;
            }
        }
    }
}
