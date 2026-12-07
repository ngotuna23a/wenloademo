package model;

import java.sql.*;
import java.util.*;

public final class CartDAO extends ProductDAO {
    public List<Product> load(int customer) throws SQLException {
        try (Connection db = openConnection()) { return load(db, customer); }
    }

    private List<Product> load(Connection db, int customer) throws SQLException {
        String sql = "SELECT p.*,content.description,content.specs,content.gallery,cart.quantity "
                + "FROM customer_cart cart JOIN products p ON p.id=cart.product_id "
                + "LEFT JOIN product_content content ON content.product_id=p.id "
                + "WHERE cart.customer_id=? ORDER BY p.id";
        List<Product> items = new ArrayList<>();
        try (PreparedStatement query = db.prepareStatement(sql)) {
            query.setInt(1, customer);
            try (ResultSet row = query.executeQuery()) {
                while (row.next()) {
                    Product item = readProduct(row);
                    item.setQuantity(row.getInt("quantity"));
                    items.add(item);
                }
            }
        }
        return items;
    }

    private static void lockCustomer(Connection db, int customer) throws SQLException {
        try (PreparedStatement lock = db.prepareStatement("SELECT id FROM accounts WHERE id=? AND role='CUSTOMER' FOR UPDATE")) {
            lock.setInt(1, customer);
            try (ResultSet row = lock.executeQuery()) {
                if (!row.next()) throw new SQLException("Customer unavailable");
            }
        }
    }

    public void replace(int customer, List<Product> updated) throws SQLException {
        replace(customer, null, updated);
    }

    /** Return false if another session changed a quantity after the caller loaded the cart. */
    public boolean replace(int customer, List<Product> expected, List<Product> updated) throws SQLException {
        Map<Integer,Integer> values = quantities(updated);
        try (Connection db = openConnection()) {
            db.setAutoCommit(false);
            try {
                lockCustomer(db, customer);
                if (expected != null && !quantities(expected).equals(quantities(load(db, customer)))) {
                    db.rollback();
                    return false;
                }
                try (PreparedStatement clear = db.prepareStatement("DELETE FROM customer_cart WHERE customer_id=?")) {
                    clear.setInt(1, customer);
                    clear.executeUpdate();
                }
                write(db, customer, values, false);
                db.commit();
                return true;
            } catch (SQLException | RuntimeException failure) {
                db.rollback();
                throw failure;
            }
        }
    }

    /** The request key is retained in the guest session until login completes. */
    public List<Product> merge(int customer, List<Product> guest, String key) throws SQLException {
        if (guest.isEmpty()) return load(customer);
        Map<Integer,Integer> quantities = quantities(guest);
        try (Connection db = openConnection()) {
            db.setAutoCommit(false);
            try {
                lockCustomer(db, customer);
                boolean first;
                try (PreparedStatement receipt = db.prepareStatement("INSERT INTO cart_merges(customer_id,merge_key) VALUES (?,?)")) {
                    receipt.setInt(1, customer);
                    receipt.setString(2, key);
                    try { receipt.executeUpdate(); first = true; }
                    catch (SQLException failure) {
                        if (failure.getErrorCode() != 1062) throw failure;
                        first = false;
                    }
                }
                if (first) write(db, customer, quantities, true);
                List<Product> result = load(db, customer);
                db.commit();
                return result;
            } catch (SQLException | RuntimeException failure) {
                db.rollback();
                throw failure;
            }
        }
    }

    private static Map<Integer,Integer> quantities(List<Product> items) {
        Map<Integer,Integer> quantities = new TreeMap<>();
        for (Product p : items) {
            if (p.getId() < 1 || p.getQuantity() < 1 || p.getQuantity() > Product.MAX_QUANTITY
                    || quantities.put(p.getId(), p.getQuantity()) != null) throw new IllegalArgumentException("Invalid cart");
        }
        return quantities;
    }

    private static void write(Connection db, int customer, Map<Integer,Integer> quantities, boolean merge) throws SQLException {
        if (quantities.isEmpty()) return;
        String sql = "INSERT INTO customer_cart(customer_id,product_id,quantity) VALUES (?,?,?)";
        if (merge) sql += " ON DUPLICATE KEY UPDATE quantity=LEAST(" + Product.MAX_QUANTITY + ",quantity+VALUES(quantity))";
        try (PreparedStatement insert = db.prepareStatement(sql)) {
            for (Map.Entry<Integer,Integer> item : quantities.entrySet()) {
                insert.setInt(1, customer);
                insert.setInt(2, item.getKey());
                insert.setInt(3, item.getValue());
                insert.addBatch();
            }
            insert.executeBatch();
        }
    }
}
