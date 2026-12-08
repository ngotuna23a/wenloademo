package model;

import java.sql.*;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ReturnReceivingDAO extends ProductDAO {
    public record Item(int quantity, int restocked) {}
    public record Receipt(Timestamp receivedAt, String actor, String note, Map<Integer,Item> items) {}

    static void prepare(Connection db, long order) throws SQLException {
        try (PreparedStatement query = db.prepareStatement("INSERT INTO return_receipts(order_id) VALUES(?)")) {
            query.setLong(1, order); query.executeUpdate();
        }
        try (PreparedStatement query = db.prepareStatement("INSERT INTO return_receipt_items(order_id,product_id,quantity,restocked)"
                + " SELECT order_id,product_id,SUM(quantity),0 FROM order_items WHERE order_id=? GROUP BY order_id,product_id")) {
            query.setLong(1, order); query.executeUpdate();
        }
    }

    public Receipt find(long order) throws SQLException {
        try (Connection db = openConnection(); PreparedStatement query = db.prepareStatement(
                "SELECT r.received_at,r.note,a.display_name FROM return_receipts r LEFT JOIN accounts a ON a.id=r.received_by WHERE order_id=?")) {
            query.setLong(1, order);
            try (ResultSet rows = query.executeQuery()) {
                if (!rows.next()) return null;
                return new Receipt(rows.getTimestamp(1), rows.getString(3), rows.getString(2), items(db, order));
            }
        }
    }

    private Map<Integer,Item> items(Connection db, long order) throws SQLException {
        Map<Integer,Item> items = new LinkedHashMap<>();
        try (PreparedStatement query = db.prepareStatement("SELECT product_id,quantity,restocked FROM return_receipt_items WHERE order_id=? ORDER BY product_id")) {
            query.setLong(1, order);
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) items.put(rows.getInt(1), new Item(rows.getInt(2), rows.getInt(3)));
            }
        }
        return items;
    }

    public void receive(long order, int actor, Map<Integer,Integer> quantities, String rawNote) throws SQLException, OrderDAO.Conflict {
        String note = rawNote == null ? "" : rawNote.strip();
        if (note.length() > 1000) throw new IllegalArgumentException("Ghi chú tối đa 1000 ký tự.");
        try (Connection db = openConnection()) {
            db.setAutoCommit(false);
            try {
                try (PreparedStatement lock = db.prepareStatement("SELECT status FROM orders WHERE id=? FOR UPDATE")) {
                    lock.setLong(1, order);
                    try (ResultSet rows = lock.executeQuery()) {
                        if (!rows.next() || !"RETURNED".equals(rows.getString(1))) throw new OrderDAO.Conflict("Đơn chưa được duyệt trả hàng.");
                    }
                }
                try (PreparedStatement lock = db.prepareStatement("SELECT received_at FROM return_receipts WHERE order_id=? FOR UPDATE")) {
                    lock.setLong(1, order);
                    try (ResultSet rows = lock.executeQuery()) {
                        if (!rows.next()) throw new OrderDAO.Conflict("Đơn cũ cần đối chiếu lịch sử nhập kho trước khi điều chỉnh tồn.");
                        if (rows.getTimestamp(1) != null) { db.commit(); return; }
                    }
                }
                Map<Integer,Item> items = items(db, order);
                if (items.isEmpty() || !items.keySet().equals(quantities.keySet())) throw new IllegalArgumentException("Kiểm tra đủ sản phẩm trong đơn trả.");
                for (Map.Entry<Integer,Item> entry : items.entrySet()) {
                    int id = entry.getKey(), count = quantities.get(id);
                    if (count < 0 || count > entry.getValue().quantity()) throw new IllegalArgumentException("Số nhập kho phải từ 0 đến số lượng đã trả.");
                    if (count < entry.getValue().quantity() && note.isBlank()) throw new IllegalArgumentException("Ghi lý do cho hàng không nhập lại kho.");
                    try (PreparedStatement lock = db.prepareStatement("SELECT stock FROM products WHERE id=? FOR UPDATE")) {
                        lock.setInt(1, id);
                        try (ResultSet rows = lock.executeQuery()) {
                            if (!rows.next() || (long) rows.getInt(1) + count > Integer.MAX_VALUE) throw new OrderDAO.Conflict("Tồn kho vượt giới hạn hoặc sản phẩm không tồn tại.");
                        }
                    }
                    if (count > 0) {
                        try (PreparedStatement update = db.prepareStatement("UPDATE products SET stock=stock+?,admin_version=admin_version+1 WHERE id=?")) {
                            update.setInt(1, count); update.setInt(2, id); update.executeUpdate();
                        }
                        try (PreparedStatement log = db.prepareStatement("INSERT INTO inventory_movements(product_id,actor_id,delta,reason) VALUES(?,?,?,?)")) {
                            log.setInt(1, id); log.setInt(2, actor); log.setInt(3, count); log.setString(4, "Nhập hàng trả TS-" + order); log.executeUpdate();
                        }
                    }
                    try (PreparedStatement update = db.prepareStatement("UPDATE return_receipt_items SET restocked=? WHERE order_id=? AND product_id=?")) {
                        update.setInt(1, count); update.setLong(2, order); update.setInt(3, id); update.executeUpdate();
                    }
                }
                try (PreparedStatement update = db.prepareStatement("UPDATE return_receipts SET received_at=CURRENT_TIMESTAMP,received_by=?,note=? WHERE order_id=?")) {
                    update.setInt(1, actor); update.setString(2, note); update.setLong(3, order); update.executeUpdate();
                }
                db.commit();
            } catch (SQLException | RuntimeException | OrderDAO.Conflict failure) { db.rollback(); throw failure; }
        }
    }
}
