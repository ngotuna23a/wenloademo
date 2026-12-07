package model;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class DashboardDAO extends ProductDAO {
    public record BestSeller(int id, String name, long quantity, long revenue) {}
    public record Day(LocalDate date, long revenue) {}
    public record Overview(long pending, long completedRevenue, long lowStock, long activeProducts,
                           List<BestSeller> bestSellers, List<Day> days) {}
    public record Movement(long id, int productId, String product, String actor, int delta,
                           String reason, Timestamp createdAt) {}
    public record Ledger(List<Movement> rows, long total, int page) {}

    public Overview overview() throws SQLException {
        try (Connection db = openConnection()) {
            db.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            db.setAutoCommit(false);
            try {
                long pending, revenue, low, active;
                try (PreparedStatement query = db.prepareStatement("SELECT COUNT(*) FROM orders WHERE status='PENDING'");
                     ResultSet data = query.executeQuery()) { data.next(); pending = data.getLong(1); }
                try (PreparedStatement query = db.prepareStatement("SELECT COALESCE(SUM(total),0) FROM orders WHERE status='COMPLETED'");
                     ResultSet data = query.executeQuery()) { data.next(); revenue = data.getLong(1); }
                try (PreparedStatement query = db.prepareStatement(
                        "SELECT COALESCE(SUM(stock<=5),0), COUNT(*) FROM products WHERE active=TRUE");
                     ResultSet data = query.executeQuery()) { data.next(); low = data.getLong(1); active = data.getLong(2); }
                List<BestSeller> best = new ArrayList<>();
                try (PreparedStatement query = db.prepareStatement(
                        "SELECT i.product_id,p.name,SUM(i.quantity),SUM(i.quantity*i.unit_price)"
                        + " FROM order_items i JOIN orders o ON o.id=i.order_id JOIN products p ON p.id=i.product_id"
                        + " WHERE o.status='COMPLETED' GROUP BY i.product_id,p.name ORDER BY SUM(i.quantity) DESC,i.product_id LIMIT 5");
                     ResultSet data = query.executeQuery()) {
                    while (data.next()) best.add(new BestSeller(data.getInt(1), data.getString(2), data.getLong(3), data.getLong(4)));
                }
                List<Day> days = new ArrayList<>();
                try (PreparedStatement query = db.prepareStatement(
                        "SELECT DATE(created_at),SUM(total) FROM orders WHERE status='COMPLETED'"
                        + " AND created_at>=CURRENT_DATE-INTERVAL 29 DAY GROUP BY DATE(created_at) ORDER BY DATE(created_at)");
                     ResultSet data = query.executeQuery()) {
                    while (data.next()) days.add(new Day(data.getDate(1).toLocalDate(), data.getLong(2)));
                }
                db.commit();
                return new Overview(pending, revenue, low, active, best, days);
            } catch (SQLException failure) { db.rollback(); throw failure; }
        }
    }

    public Ledger movements(Integer product, int page) throws SQLException {
        String where = product == null ? "" : " WHERE m.product_id=?";
        try (Connection db = openConnection()) {
            long total;
            try (PreparedStatement query = db.prepareStatement("SELECT COUNT(*) FROM inventory_movements m" + where)) {
                if (product != null) query.setInt(1, product);
                try (ResultSet data = query.executeQuery()) { data.next(); total = data.getLong(1); }
            }
            int current = (int)Math.min(page, Math.max(1, (total + 19) / 20));
            List<Movement> rows = new ArrayList<>();
            try (PreparedStatement query = db.prepareStatement(
                    "SELECT m.id,m.product_id,p.name,COALESCE(a.display_name,'Hệ thống'),m.delta,m.reason,m.created_at"
                    + " FROM inventory_movements m JOIN products p ON p.id=m.product_id LEFT JOIN accounts a ON a.id=m.actor_id"
                    + where + " ORDER BY m.id DESC LIMIT 20 OFFSET ?")) {
                int index = 1;
                if (product != null) query.setInt(index++, product);
                query.setInt(index, (current - 1) * 20);
                try (ResultSet data = query.executeQuery()) {
                    while (data.next()) rows.add(new Movement(data.getLong(1), data.getInt(2), data.getString(3),
                            data.getString(4), data.getInt(5), data.getString(6), data.getTimestamp(7)));
                }
            }
            return new Ledger(rows, total, current);
        }
    }
}
