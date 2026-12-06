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

    protected static final String CATALOG_SELECT = "SELECT products.*, content.description, content.specs, content.gallery"
            + " FROM products LEFT JOIN product_content content ON content.product_id = products.id";

    protected Product readProduct(ResultSet rs) throws SQLException {
        Product product = new Product(rs.getInt("id"), rs.getString("name"), rs.getString("brand"),
                rs.getString("category"), rs.getInt("price"), rs.getString("power"),
                rs.getString("image_url"), rs.getInt("sales_count"));
        product.setStock(rs.getInt("stock"));
        product.applyContent(rs.getString("description"), rs.getString("specs"), rs.getString("gallery"));
        return product;
    }

    public List<Product> getProducts(String brand, String category, String search, String sort)
            throws SQLException {
        String sql = CATALOG_SELECT + " WHERE active = TRUE";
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
        String sql = CATALOG_SELECT + " WHERE id = ? AND active = TRUE";
        try (Connection connection = openConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? readProduct(rs) : null;
            }
        }
    }

    public List<Product> getTopSellingProducts(int limit) throws SQLException {
        if (limit < 1 || limit > 100) throw new IllegalArgumentException("Invalid limit");
        String sql = CATALOG_SELECT + " WHERE active = TRUE ORDER BY sales_count DESC, id ASC LIMIT ?";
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
