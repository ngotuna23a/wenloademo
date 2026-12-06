package model;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Driver;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Enumeration;
import java.util.logging.Logger;
import java.util.Properties;
import java.util.Comparator;

public class ProductDAO {
    private static final Logger LOG = Logger.getLogger(ProductDAO.class.getName());

    /** Release only JDBC resources owned by this webapp on undeploy. */
    public void shutdown() {
        Enumeration<Driver> drivers = DriverManager.getDrivers();
        while (drivers.hasMoreElements()) {
            Driver driver = drivers.nextElement();
            ClassLoader loader = driver.getClass().getClassLoader();
            if (loader != ProductDAO.class.getClassLoader()) continue;
            if (driver.getClass().getName().startsWith("com.mysql.cj.")) {
                try {
                    Class.forName("com.mysql.cj.jdbc.AbandonedConnectionCleanupThread", false, loader)
                            .getMethod("checkedShutdown").invoke(null);
                } catch (ReflectiveOperationException failure) {
                    LOG.warning("Could not stop webapp MySQL cleanup thread.");
                }
            }
            try { DriverManager.deregisterDriver(driver); }
            catch (SQLException failure) { LOG.warning("Could not deregister webapp JDBC driver."); }
        }
    }

    protected Connection openConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException failure) {
            throw new SQLException("MySQL JDBC driver is unavailable", "08001", failure);
        }
        String url = System.getenv("DB_URL");
        String user = System.getenv("DB_USER");
        String password = System.getenv("DB_PASSWORD");
        if (user == null || user.trim().isEmpty()) {
            throw new SQLException("DB_USER is required", "08001");
        }
        Properties settings = new Properties();
        settings.setProperty("user", user);
        settings.setProperty("password", password == null ? "" : password);
        settings.setProperty("connectTimeout", "5000");
        settings.setProperty("socketTimeout", "10000");
        return DriverManager.getConnection(
                url == null ? "jdbc:mysql://localhost:3306/webloa?useUnicode=true&characterEncoding=UTF-8" : url,
                settings);
    }

    private Product readProduct(ResultSet rs) throws SQLException {
        return new Product(rs.getInt("id"), rs.getString("name"), rs.getString("brand"),
                rs.getString("category"), rs.getInt("price"), rs.getString("power"),
                rs.getString("image_url"), rs.getInt("sales_count"));
    }

    public List<Product> getProducts(String brand, String category, String search, String sort)
            throws SQLException {
        String sql = "SELECT id, name, brand, category, price, power, image_url, sales_count FROM products WHERE 1=1";
        if (hasText(category)) sql += " AND category = ?";
        if (hasText(brand)) sql += " AND brand = ?";
        if (hasText(search)) sql += " AND name LIKE ?";
        sql += " ORDER BY price " + ("asc".equals(sort) ? "ASC" : "DESC") + ", id ASC";
        List<Product> products = new ArrayList<>();
        try (Connection connection = openConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            int index = 1;
            if (hasText(category)) statement.setString(index++, category);
            if (hasText(brand)) statement.setString(index++, brand);
            if (hasText(search)) statement.setString(index++, "%" + search + "%");
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) products.add(readProduct(rs));
            }
        }
        return products;
    }

    public Product getProductById(int id) throws SQLException {
        String sql = "SELECT id, name, brand, category, price, power, image_url, sales_count FROM products WHERE id = ?";
        try (Connection connection = openConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? readProduct(rs) : null;
            }
        }
    }

    /** All selected items succeed together. Caller removes cart items only after commit. */
    public void checkoutProducts(List<Product> items) throws SQLException {
        if (items == null || items.isEmpty()) throw new IllegalArgumentException("Cart is empty");
        List<Product> orderedItems = new ArrayList<>(items);
        orderedItems.sort(Comparator.comparingInt(Product::getId));
        String sql = "UPDATE products SET sales_count = COALESCE(sales_count, 0) + ?"
                + " WHERE id = ? AND COALESCE(sales_count, 0) <= ?";
        Connection connection = openConnection();
        try {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    for (Product item : orderedItems) {
                        int quantity = item.getQuantity();
                        if (item.getId() <= 0 || quantity < 1 || quantity > Product.MAX_QUANTITY) {
                            throw new IllegalArgumentException("Invalid cart item");
                        }
                        statement.setInt(1, quantity);
                        statement.setInt(2, item.getId());
                        statement.setInt(3, Integer.MAX_VALUE - quantity);
                        if (statement.executeUpdate() != 1) throw new SQLException("Product unavailable or sales limit reached");
                    }
                }
                connection.commit();
            } catch (SQLException | RuntimeException failure) {
                try { connection.rollback(); } catch (SQLException rollbackFailure) { failure.addSuppressed(rollbackFailure); }
                throw failure;
            }
        } finally {
            try { connection.close(); }
            catch (SQLException cleanupFailure) {
                // A successful commit stays successful even if releasing the connection fails.
                LOG.warning("Could not close checkout database connection.");
            }
        }
    }

    public List<Product> getTopSellingProducts(int limit) throws SQLException {
        if (limit < 1 || limit > 100) throw new IllegalArgumentException("Invalid limit");
        String sql = "SELECT id, name, brand, category, price, power, image_url, sales_count"
                + " FROM products ORDER BY sales_count DESC, id ASC LIMIT ?";
        List<Product> products = new ArrayList<>();
        try (Connection connection = openConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, limit);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) products.add(readProduct(rs));
            }
        }
        return products;
    }

    private static boolean hasText(String value) { return value != null && !value.isEmpty(); }
}
