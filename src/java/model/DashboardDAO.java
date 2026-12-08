package model;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class DashboardDAO extends ProductDAO {
    public record BestSeller(int id, String name, long quantity, long revenue) {}
    public record Day(LocalDate date, long revenue) {}
    public record Overview(long pending, long completedRevenue, long lowStock, long activeProducts,
                           List<BestSeller> bestSellers, List<Day> days, long newOrders, long returns, long refunds, long emptyStock, long receiving) {}
    public record Movement(long id, int productId, String product, String actor, int delta,
                           String reason, Timestamp createdAt) {
        public Long orderId() {
            if (reason == null || !reason.matches("(Đặt đơn|Hủy đơn|Nhập hàng trả) TS-[0-9]+")) return null;
            try { return Long.valueOf(reason.substring(reason.lastIndexOf('-') + 1)); }
            catch (NumberFormatException invalid) { return null; }
        }
    }
    public record Ledger(List<Movement> rows, long total, int page) {}

    public Overview overview() throws SQLException {
        try (Connection db = openConnection()) {
            db.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            db.setAutoCommit(false);
            try {
                long pending, revenue, low, active, empty;
                try (PreparedStatement query = db.prepareStatement("SELECT COUNT(*) FROM orders WHERE " + OrderDAO.NEEDS_REVIEW);
                     ResultSet data = query.executeQuery()) { data.next(); pending = data.getLong(1); }
                try (PreparedStatement query = db.prepareStatement("SELECT COALESCE(SUM(total),0) FROM orders WHERE status='COMPLETED'");
                     ResultSet data = query.executeQuery()) { data.next(); revenue = data.getLong(1); }
                try (PreparedStatement query = db.prepareStatement(
                        "SELECT COALESCE(SUM(stock BETWEEN 1 AND 9),0), COUNT(*), COALESCE(SUM(stock=0),0) FROM products WHERE active=TRUE");
                     ResultSet data = query.executeQuery()) { data.next(); low = data.getLong(1); active = data.getLong(2); empty = data.getLong(3); }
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
                        + " AND created_at>=CURRENT_DATE-INTERVAL 6 DAY AND created_at<CURRENT_DATE+INTERVAL 1 DAY GROUP BY DATE(created_at) ORDER BY DATE(created_at)");
                     ResultSet data = query.executeQuery()) {
                    while (data.next()) days.add(new Day(data.getDate(1).toLocalDate(), data.getLong(2)));
                }
                List<Day> week = new ArrayList<>();
                for (int offset = 6; offset >= 0; offset--) {
                    LocalDate date = Order.today().minusDays(offset);
                    long amount = days.stream().filter(day -> day.date().equals(date)).mapToLong(Day::revenue).findFirst().orElse(0);
                    week.add(new Day(date, amount));
                }
                long[] counts = new long[4];
                int index = 0;
                for (String work : List.of("new", "returns", "refunds", "receiving")) {
                    try (PreparedStatement query = db.prepareStatement("SELECT COUNT(*) FROM orders WHERE " + OrderDAO.workCondition(work));
                         ResultSet data = query.executeQuery()) { data.next(); counts[index++] = data.getLong(1); }
                }
                db.commit();
                return new Overview(pending, revenue, low, active, best, week, counts[0], counts[1], counts[2], empty, counts[3]);
            } catch (SQLException failure) { db.rollback(); throw failure; }
        }
    }

    public long[] workSummary() throws SQLException {
        String sql = "SELECT COALESCE(SUM(" + OrderDAO.NEEDS_REVIEW + "),0)";
        for (String work : List.of("new", "returns", "refunds", "receiving"))
            sql += ",COALESCE(SUM(" + OrderDAO.workCondition(work) + "),0)";
        try (Connection db = openConnection(); PreparedStatement query = db.prepareStatement(sql + " FROM orders");
             ResultSet row = query.executeQuery()) {
            row.next();
            return new long[]{row.getLong(1), row.getLong(2), row.getLong(3), row.getLong(4), row.getLong(5)};
        }
    }

    public Ledger movements(Integer product, int page) throws SQLException {
        return movements(product, page, "", null, null);
    }
    public Ledger movements(Integer product, int page, String search, LocalDate from, LocalDate to) throws SQLException {
        String where = " WHERE 1=1";
        List<Object> parameters = new ArrayList<>();
        if (product != null) { where += " AND m.product_id=?"; parameters.add(product); }
        if (!search.isBlank()) { where += " AND (p.name LIKE ? OR CAST(p.id AS CHAR)=?)"; parameters.add("%" + search + "%"); parameters.add(search); }
        if (from != null) { where += " AND m.created_at>=?"; parameters.add(Date.valueOf(from)); }
        if (to != null) { where += " AND m.created_at<DATE_ADD(?,INTERVAL 1 DAY)"; parameters.add(Date.valueOf(to)); }
        try (Connection db = openConnection()) {
            long total;
            try (PreparedStatement query = db.prepareStatement("SELECT COUNT(*) FROM inventory_movements m JOIN products p ON p.id=m.product_id" + where)) {
                for(int i=0;i<parameters.size();i++) query.setObject(i+1,parameters.get(i));
                try (ResultSet data = query.executeQuery()) { data.next(); total = data.getLong(1); }
            }
            int current = (int)Math.min(page, Math.max(1, (total + 19) / 20));
            List<Movement> rows = new ArrayList<>();
            try (PreparedStatement query = db.prepareStatement(
                    "SELECT m.id,m.product_id,p.name,COALESCE(a.display_name,'Hệ thống'),m.delta,m.reason,m.created_at"
                    + " FROM inventory_movements m JOIN products p ON p.id=m.product_id LEFT JOIN accounts a ON a.id=m.actor_id"
                    + where + " ORDER BY m.id DESC LIMIT 20 OFFSET ?")) {
                int index = 1;
                for(Object value:parameters) query.setObject(index++,value);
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
