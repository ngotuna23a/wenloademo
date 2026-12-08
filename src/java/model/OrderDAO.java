package model;

import java.sql.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import model.Order.*;

public class OrderDAO extends ProductDAO {
    static final String NEEDS_REVIEW = "(orders.status='PENDING' OR orders.payment_status='REFUND_PENDING' OR EXISTS (SELECT 1 FROM order_returns r"
            + " WHERE r.order_id=orders.id AND r.status='REQUESTED') OR EXISTS"
            + " (SELECT 1 FROM return_receipts rr WHERE rr.order_id=orders.id AND rr.received_at IS NULL))";
    public static final class Conflict extends Exception {
        public Conflict(String message) { super(message); }
    }

    /** Merchandise updates and order snapshots use one InnoDB transaction. */
    public long place(int customer, Draft draft, Delivery delivery) throws SQLException, Conflict {
        return place(customer, draft, delivery, PaymentMethod.COD);
    }

    public long place(int customer, Draft draft, Delivery delivery, PaymentMethod paymentMethod) throws SQLException, Conflict {
        if (paymentMethod == null) throw new IllegalArgumentException("Chọn phương thức thanh toán.");
        Connection c = openConnection();
        try {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement lock = c.prepareStatement("SELECT id FROM accounts WHERE id=? FOR UPDATE")) {
                    lock.setInt(1, customer);
                    try (ResultSet rows = lock.executeQuery()) {
                        if (!rows.next()) throw new SQLException("Account unavailable");
                    }
                }
                long id;
                try (PreparedStatement p = c.prepareStatement("INSERT INTO orders "
                        + "(customer_id,request_key,recipient,phone,address,payment_method,payment_due_at) VALUES (?,?,?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    p.setInt(1, customer);
                    p.setString(2, draft.key());
                    p.setString(3, delivery.recipient());
                    p.setString(4, delivery.phone());
                    p.setString(5, delivery.address());
                    p.setString(6, paymentMethod.name());
                    p.setTimestamp(7, paymentMethod == PaymentMethod.BANK_TRANSFER
                            ? Timestamp.from(java.time.Instant.now().plus(java.time.Duration.ofHours(paymentHours()))) : null);
                    p.executeUpdate();
                    try (ResultSet keys = p.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Missing order id");
                        id = keys.getLong(1);
                    }
                }
                // Consistent product lock order across all baskets and cancellations.
                List<Line> lines = new ArrayList<>(draft.lines());
                lines.sort(Comparator.comparingInt(Line::id));
                if (!draft.buyNow()) try (PreparedStatement cart = c.prepareStatement(
                        "SELECT quantity FROM customer_cart WHERE customer_id=? AND product_id=? FOR UPDATE")) {
                    for (Line line : lines) {
                        cart.setInt(1, customer);
                        cart.setInt(2, line.id());
                        try (ResultSet data = cart.executeQuery()) {
                            if (!data.next() || data.getInt("quantity") < line.quantity())
                                throw new Conflict("Giỏ hàng đã thay đổi ở phiên khác. Vui lòng kiểm tra lại trước khi đặt hàng.");
                        }
                    }
                }
                long total = 0;
                try (PreparedStatement lock = c.prepareStatement("SELECT name,price,discount_percent,stock,active FROM products WHERE id=? FOR UPDATE");
                     PreparedStatement reserve = c.prepareStatement("UPDATE products SET stock=stock-? WHERE id=?");
                     PreparedStatement save = c.prepareStatement("INSERT INTO order_items (order_id,product_id,product_name,unit_price,quantity,original_price) VALUES (?,?,?,?,?,?)")) {
                    for (Line item : lines) {
                        lock.setInt(1, item.id());
                        String name;
                        int price;
                        int original;
                        try (ResultSet r = lock.executeQuery()) {
                            if (!r.next() || !r.getBoolean("active") || r.getInt("stock") < item.quantity()) {
                                throw new Conflict(item.name() + " hiện không đủ số lượng. Vui lòng điều chỉnh giỏ hàng.");
                            }
                            name = r.getString("name");
                            original = r.getInt("price");
                            price = Product.discountedPrice(original, r.getInt("discount_percent"));
                            if (price != item.price()) throw new Conflict("Giá của " + name + " vừa thay đổi. Vui lòng chọn lại từ giỏ hàng.");
                        }
                        reserve.setInt(1, item.quantity());
                        reserve.setInt(2, item.id());
                        if (reserve.executeUpdate() != 1) throw new SQLException("Cannot reserve product");
                        save.setLong(1, id);
                        save.setInt(2, item.id());
                        save.setString(3, name);
                        save.setInt(4, price);
                        save.setInt(5, item.quantity());
                        save.setInt(6, original);
                        save.executeUpdate();
                        total = Math.addExact(total, (long) price * item.quantity());
                    }
                }
                try (PreparedStatement p = c.prepareStatement("UPDATE orders SET total=? WHERE id=?")) {
                    p.setLong(1, total);
                    p.setLong(2, id);
                    p.executeUpdate();
                }
                for (Line line : lines) {
                    movement(c, line.id(), customer, -line.quantity(), "Đặt đơn TS-" + id);
                    if (draft.buyNow()) continue;
                    try (PreparedStatement remove = c.prepareStatement("DELETE FROM customer_cart WHERE customer_id=? AND product_id=? AND quantity<=?");
                         PreparedStatement subtract = c.prepareStatement("UPDATE customer_cart SET quantity=quantity-? WHERE customer_id=? AND product_id=?")) {
                        remove.setInt(1, customer);
                        remove.setInt(2, line.id());
                        remove.setInt(3, line.quantity());
                        if (remove.executeUpdate() == 0) {
                            subtract.setInt(1, line.quantity());
                            subtract.setInt(2, customer);
                            subtract.setInt(3, line.id());
                            subtract.executeUpdate();
                        }
                    }
                }
                event(c, id, Status.PENDING, customer, "CUSTOMER", "");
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
        String sql = "SELECT id,recipient,phone,address,status,total,created_at,payment_method,payment_status,received_at,payment_due_at FROM orders WHERE 1=1"
                + (customer != null ? " AND customer_id=?" : "") + (orderId != null ? " AND id=?" : "")
                + (customer == null && orderId == null ? " ORDER BY " + NEEDS_REVIEW + " DESC,id DESC" : " ORDER BY id DESC");
        try (Connection c = openConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            int index = 1;
            if (customer != null) p.setInt(index++, customer);
            if (orderId != null) p.setLong(index, orderId);
            List<Order> orders = new ArrayList<>();
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    orders.add(row(r, orderId == null ? List.of() : lines(c, orderId)));
                }
            }
            return orders;
        }
    }

    private Order row(ResultSet r, List<Line> lines) throws SQLException {
        return new Order(r.getLong("id"), r.getString("recipient"), r.getString("phone"),
                r.getString("address"), Status.valueOf(r.getString("status")), r.getLong("total"), r.getTimestamp("created_at"), lines,
                PaymentMethod.valueOf(r.getString("payment_method")), PaymentStatus.valueOf(r.getString("payment_status")),
                r.getTimestamp("received_at"), r.getTimestamp("payment_due_at"));
    }

    public Page page(Integer customer, Filter filter, int number) throws SQLException {
        return page(customer, filter, number, false);
    }

    public Page page(Integer customer, Filter filter, int number, boolean returnPending) throws SQLException {
        return page(customer, filter, number, returnPending, "");
    }

    public Page page(Integer customer, Filter filter, int number, boolean returnPending, String work) throws SQLException {
        final int size = 12;
        if (number < 1) throw new IllegalArgumentException();
        StringBuilder sql = new StringBuilder("SELECT id,recipient,phone,address,status,total,created_at,payment_method,payment_status,received_at,payment_due_at FROM orders WHERE 1=1");
        List<Object> values = new ArrayList<>();
        if (!work.isEmpty()) {
            if (customer != null) throw new IllegalArgumentException();
            sql.append(" AND ").append(workCondition(work));
        }
        if (customer != null) { sql.append(" AND customer_id=?"); values.add(customer); }
        if (customer == null && filter.status() == Status.PENDING) sql.append(" AND ").append(NEEDS_REVIEW);
        else if (filter.status() != null) { sql.append(" AND status=?"); values.add(filter.status().name()); }
        if (filter.from() != null) { sql.append(" AND created_at>=?"); values.add(Date.valueOf(filter.from())); }
        if (filter.to() != null) { sql.append(" AND created_at<DATE_ADD(?,INTERVAL 1 DAY)"); values.add(Date.valueOf(filter.to())); }
        if (!filter.phone().isEmpty()) { sql.append(" AND phone LIKE ?"); values.add("%" + filter.phone() + "%"); }
        if (returnPending) sql.append(" AND EXISTS (SELECT 1 FROM order_returns r WHERE r.order_id=orders.id AND r.status='REQUESTED')");
        sql.append(customer == null ? " ORDER BY " + NEEDS_REVIEW + " DESC,id DESC" : " ORDER BY id DESC").append(" LIMIT ? OFFSET ?");
        try (Connection c = openConnection(); PreparedStatement p = c.prepareStatement(sql.toString())) {
            int index = 1;
            for (Object value : values) p.setObject(index++, value);
            p.setInt(index++, size + 1);
            p.setLong(index, (long)(number - 1) * size);
            List<Order> rows = new ArrayList<>();
            boolean more;
            try (ResultSet r = p.executeQuery()) {
                while (rows.size() < size && r.next()) rows.add(row(r, List.of()));
                more = r.next();
            }
            return new Page(rows, number, more);
        }
    }

    public record Preview(String name, String image, long quantity, int kinds) {}
    public java.util.Map<Long,Preview> previews(List<Order> orders) throws SQLException {
        java.util.Map<Long,Preview> result = new java.util.LinkedHashMap<>();
        if (orders.isEmpty()) return result;
        String marks = String.join(",", java.util.Collections.nCopies(orders.size(), "?"));
        try (Connection db = openConnection(); PreparedStatement query = db.prepareStatement(
                "SELECT products.*,content.description,content.specs,content.gallery,i.order_id,i.product_name,i.quantity AS ordered_quantity"
                + " FROM order_items i LEFT JOIN products ON products.id=i.product_id"
                + " LEFT JOIN product_content content ON content.product_id=products.id"
                + " WHERE i.order_id IN (" + marks + ") ORDER BY i.order_id,i.product_id")) {
            for (int index=0;index<orders.size();index++) query.setLong(index+1, orders.get(index).id());
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) {
                    long id=rows.getLong("order_id");
                    Preview previous=result.get(id);
                    String image = rows.getObject("id") == null ? null : readProduct(rows).getImageUrl();
                    result.put(id, previous == null ? new Preview(rows.getString("product_name"), image, rows.getLong("ordered_quantity"), 1)
                            : new Preview(previous.name(), previous.image(), previous.quantity()+rows.getLong("ordered_quantity"), previous.kinds()+1));
                }
            }
        }
        return result;
    }

    public static String workCondition(String work) {
        return switch (work) {
            case "new" -> "orders.status='PENDING'";
            case "returns" -> "EXISTS (SELECT 1 FROM order_returns r WHERE r.order_id=orders.id AND r.status='REQUESTED')";
            case "receiving" -> "EXISTS (SELECT 1 FROM return_receipts rr WHERE rr.order_id=orders.id AND rr.received_at IS NULL)";
            case "unpaid" -> "orders.payment_method='BANK_TRANSFER' AND orders.payment_status='UNPAID' AND orders.status IN ('PENDING','CONFIRMED')";
            case "refunds" -> "orders.payment_status='REFUND_PENDING'";
            default -> throw new IllegalArgumentException();
        };
    }

    public List<Event> timeline(long id, Integer customer) throws SQLException {
        String sql = "SELECT e.status,e.actor_role,e.note,e.created_at,a.display_name FROM order_events e "
                + "JOIN orders o ON o.id=e.order_id LEFT JOIN accounts a ON a.id=e.actor_id WHERE e.order_id=?"
                + (customer == null ? "" : " AND o.customer_id=?") + " ORDER BY e.id";
        try (Connection c = openConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setLong(1, id);
            if (customer != null) p.setInt(2, customer);
            List<Event> events = new ArrayList<>();
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) events.add(new Event(Status.valueOf(r.getString(1)), r.getString(5), r.getString(2), r.getString(3), r.getTimestamp(4)));
            }
            return events;
        }
    }
    private void event(Connection c, long id, Status status, Integer actor, String role, String note) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("INSERT INTO order_events(order_id,status,actor_id,actor_role,note) VALUES (?,?,?,?,?)")) {
            p.setLong(1, id); p.setString(2, status.name()); p.setObject(3, actor); p.setString(4, role); p.setString(5, note);
            p.executeUpdate();
        }
        NotificationDAO.orderEvent(c, id, status);
    }
    private void movement(Connection c, int product, Integer actor, int delta, String reason) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("INSERT INTO inventory_movements(product_id,actor_id,delta,reason) VALUES (?,?,?,?)")) {
            p.setInt(1, product); p.setObject(2, actor); p.setInt(3, delta); p.setString(4, reason);
            p.executeUpdate();
        }
    }

    private List<Line> lines(Connection c, long id) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("SELECT product_id,product_name,unit_price,quantity,original_price FROM order_items WHERE order_id=? ORDER BY product_id")) {
            p.setLong(1, id);
            List<Line> result = new ArrayList<>();
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) result.add(new Line(r.getInt(1), r.getString(2), r.getInt(3), r.getInt(4), r.getObject(5) == null ? -1 : r.getInt(5)));
            }
            return result;
        }
    }

    public void transition(long id, Status next) throws SQLException, Conflict {
        transition(id, next, null, true, "");
    }

    public void confirmBankPayment(long id, int actor) throws SQLException, Conflict {
        try (Connection connection = openConnection()) {
            connection.setAutoCommit(false);
            try {
                Status status;
                PaymentStatus payment;
                try (PreparedStatement query = connection.prepareStatement(
                        "SELECT status,payment_method,payment_status,payment_due_at<=CURRENT_TIMESTAMP AS expired FROM orders WHERE id=? FOR UPDATE")) {
                    query.setLong(1, id);
                    try (ResultSet row = query.executeQuery()) {
                        if (!row.next()) throw new Conflict("Không tìm thấy đơn hàng.");
                        status = Status.valueOf(row.getString("status"));
                        payment = PaymentStatus.valueOf(row.getString("payment_status"));
                        if (payment == PaymentStatus.UNPAID && row.getBoolean("expired"))
                            throw new Conflict("Đã hết hạn thanh toán. Vui lòng đối chiếu khoản chuyển tiền với khách hàng.");
                        if (!PaymentMethod.BANK_TRANSFER.name().equals(row.getString("payment_method")))
                            throw new Conflict("Đơn hàng này thanh toán khi nhận hàng.");
                    }
                }
                if (status == Status.CANCELLED || status == Status.RETURNED
                        || payment == PaymentStatus.REFUND_PENDING || payment == PaymentStatus.REFUNDED)
                    throw new Conflict("Đơn đã hủy hoặc hoàn tiền, vui lòng đối chiếu khoản chuyển tiền riêng.");
                if (payment != PaymentStatus.PAID) {
                    try (PreparedStatement update = connection.prepareStatement("UPDATE orders SET payment_status='PAID' WHERE id=?")) {
                        update.setLong(1, id);
                        update.executeUpdate();
                    }
                    try (PreparedStatement audit = connection.prepareStatement(
                            "INSERT INTO order_payment_confirmations(order_id,actor_id) VALUES(?,?)")) {
                        audit.setLong(1, id);
                        audit.setInt(2, actor);
                        audit.executeUpdate();
                    }
                    NotificationDAO.paymentEvent(connection, id, false);
                }
                connection.commit();
            } catch (SQLException | RuntimeException | Conflict failure) {
                connection.rollback();
                throw failure;
            }
        }
    }

    public void transition(long id, Status next, Integer actor, boolean admin, String note) throws SQLException, Conflict {
        transition(id, next, actor, admin, note, false);
    }

    private void transition(long id, Status next, Integer actor, boolean admin, String note, boolean expiry) throws SQLException, Conflict {
        String memo = note == null ? "" : note.strip();
        if (memo.length() > 255) throw new IllegalArgumentException("Ghi chú tối đa 255 ký tự.");
        if (!admin && (actor == null || next != Status.CANCELLED && next != Status.COMPLETED)) throw new IllegalArgumentException();
        try (Connection c = openConnection()) {
            c.setAutoCommit(false);
            try {
                Status current;
                PaymentMethod method;
                PaymentStatus payment;
                String query = "SELECT status,payment_method,payment_status,payment_due_at<=CURRENT_TIMESTAMP AS expired FROM orders WHERE id=?" + (admin ? "" : " AND customer_id=?") + " FOR UPDATE";
                try (PreparedStatement p = c.prepareStatement(query)) {
                    p.setLong(1, id);
                    if (!admin) p.setInt(2, actor);
                    try (ResultSet r = p.executeQuery()) {
                        if (!r.next()) throw new Conflict("Đơn hàng không tồn tại.");
                        current = Status.valueOf(r.getString(1));
                        method = PaymentMethod.valueOf(r.getString(2));
                        payment = PaymentStatus.valueOf(r.getString(3));
                        if (expiry && (method != PaymentMethod.BANK_TRANSFER || payment != PaymentStatus.UNPAID
                                || !r.getBoolean("expired") || current != Status.PENDING && current != Status.CONFIRMED))
                            throw new Conflict("Đơn không còn chờ thanh toán quá hạn.");
                    }
                }
                if (current != next) {
                    if (!admin && (next == Status.CANCELLED && current != Status.PENDING
                            || next == Status.COMPLETED && current != Status.SHIPPING))
                        throw new Conflict("Đơn hàng chưa ở trạng thái phù hợp cho thao tác này.");
                    if (!current.next().contains(next)) throw new Conflict("Đơn hàng đã thay đổi. Vui lòng xem lại trạng thái hiện tại.");
                    if ((next == Status.SHIPPING || next == Status.COMPLETED)
                            && method == PaymentMethod.BANK_TRANSFER && payment != PaymentStatus.PAID)
                        throw new Conflict("Xác nhận đã nhận chuyển khoản trước khi giao hàng.");
                    if (next == Status.CANCELLED) {
                        try (PreparedStatement restore = c.prepareStatement("UPDATE products SET stock=stock+? WHERE id=?")) {
                            for (Line line : lines(c, id)) {
                                restore.setInt(1, line.quantity());
                                restore.setInt(2, line.id());
                                if (restore.executeUpdate() != 1) throw new SQLException("Missing stock row");
                                movement(c, line.id(), actor, line.quantity(), "Hủy đơn TS-" + id);
                            }
                        }
                    }
                    if (next == Status.COMPLETED) updateSales(c, id, 1);
                    try (PreparedStatement update = c.prepareStatement("UPDATE orders SET status=?,"
                            + "received_at=CASE WHEN ?='COMPLETED' THEN COALESCE(received_at,CURRENT_TIMESTAMP) ELSE received_at END,"
                            + "payment_status=CASE WHEN ?='COMPLETED' AND payment_method='COD' THEN 'PAID' "
                            + "WHEN ?='CANCELLED' AND payment_status='PAID' THEN 'REFUND_PENDING' ELSE payment_status END WHERE id=?")) {
                        update.setString(1, next.name());
                        update.setString(2, next.name());
                        update.setString(3, next.name());
                        update.setString(4, next.name());
                        update.setLong(5, id);
                        update.executeUpdate();
                    }
                    event(c, id, next, actor, actor == null ? "SYSTEM" : admin ? "ADMIN" : "CUSTOMER", memo);
                }
                c.commit();
            } catch (SQLException | RuntimeException | Conflict failure) {
                c.rollback();
                throw failure;
            }
        }
    }

    static void updateSales(Connection db, long order, int direction) throws SQLException {
        try (PreparedStatement items = db.prepareStatement("SELECT product_id,quantity FROM order_items WHERE order_id=? ORDER BY product_id");
             PreparedStatement update = db.prepareStatement("UPDATE products SET sales_count=GREATEST(0,COALESCE(sales_count,0)+?) WHERE id=?")) {
            items.setLong(1, order);
            try (ResultSet rows = items.executeQuery()) {
                while (rows.next()) {
                    update.setInt(1, direction * rows.getInt(2)); update.setInt(2, rows.getInt(1));
                    update.executeUpdate();
                }
            }
        }
    }

    public static int paymentHours() {
        String value = System.getenv("SHOP_PAYMENT_HOURS");
        if (value == null || value.isBlank()) return 24;
        try {
            int hours = Integer.parseInt(value);
            if (hours >= 1 && hours <= 168) return hours;
        } catch (NumberFormatException ignored) { }
        return 24;
    }

    public void expireUnpaid() throws SQLException {
        List<Long> ids = new ArrayList<>();
        try (Connection db = openConnection(); PreparedStatement query = db.prepareStatement(
                "SELECT id FROM orders WHERE payment_method='BANK_TRANSFER' AND payment_status='UNPAID'"
                + " AND status IN ('PENDING','CONFIRMED') AND payment_due_at<=CURRENT_TIMESTAMP ORDER BY id LIMIT 100");
             ResultSet rows = query.executeQuery()) {
            while (rows.next()) ids.add(rows.getLong(1));
        }
        for (long id : ids) {
            try { transition(id, Status.CANCELLED, null, true, "Tự động hủy do quá hạn thanh toán chuyển khoản.", true); }
            catch (Conflict changed) { /* A payment or another worker already handled this order. */ }
        }
    }

    public record Refund(String actor, String note, Timestamp time) { }

    public Refund refund(long id) throws SQLException {
        try (Connection db = openConnection(); PreparedStatement query = db.prepareStatement(
                "SELECT a.display_name,r.note,r.created_at FROM order_refund_confirmations r JOIN accounts a ON a.id=r.actor_id WHERE order_id=?")) {
            query.setLong(1, id);
            try (ResultSet rows = query.executeQuery()) {
                return rows.next() ? new Refund(rows.getString(1), rows.getString(2), rows.getTimestamp(3)) : null;
            }
        }
    }

    public void confirmRefund(long id, int actor, String note) throws SQLException, Conflict {
        String memo = note == null ? "" : note.strip();
        if (memo.isEmpty() || memo.length() > 255) throw new IllegalArgumentException("Nhập ghi chú hoàn tiền tối đa 255 ký tự.");
        try (Connection db = openConnection()) {
            db.setAutoCommit(false);
            try {
                try (PreparedStatement query = db.prepareStatement("SELECT status,payment_status FROM orders WHERE id=? FOR UPDATE")) {
                    query.setLong(1, id);
                    try (ResultSet rows = query.executeQuery()) {
                        if (!rows.next() || !"CANCELLED".equals(rows.getString(1))) throw new Conflict("Chỉ xác nhận hoàn tiền cho đơn đã hủy.");
                        if ("REFUNDED".equals(rows.getString(2))) { db.commit(); return; }
                        if (!"REFUND_PENDING".equals(rows.getString(2))) throw new Conflict("Đơn hàng chưa có khoản chờ hoàn tiền.");
                    }
                }
                try (PreparedStatement insert = db.prepareStatement("INSERT INTO order_refund_confirmations(order_id,actor_id,note) VALUES(?,?,?)");
                     PreparedStatement update = db.prepareStatement("UPDATE orders SET payment_status='REFUNDED' WHERE id=?")) {
                    insert.setLong(1, id); insert.setInt(2, actor); insert.setString(3, memo); insert.executeUpdate();
                    update.setLong(1, id); update.executeUpdate();
                }
                NotificationDAO.paymentEvent(db, id, true);
                db.commit();
            } catch (SQLException | RuntimeException | Conflict failure) { db.rollback(); throw failure; }
        }
    }
}
