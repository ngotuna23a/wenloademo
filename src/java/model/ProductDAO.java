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
        settings.setProperty("connectTimeout", util.RuntimeMode.serverless() ? "15000" : "5000");
        settings.setProperty("socketTimeout", "10000");
        String jdbcUrl = url == null ? "jdbc:mysql://localhost:3306/webloa?useUnicode=true&characterEncoding=UTF-8" : url;
        return connect(() -> DriverManager.getConnection(jdbcUrl, settings),util.RuntimeMode.serverless(),Thread::sleep);
    }

    @FunctionalInterface interface Connect { Connection run() throws SQLException; }
    @FunctionalInterface interface Delay { void pause(long millis) throws InterruptedException; }
    /** Retry only opening a cold connection, never statements or transactions. */
    static Connection connect(Connect operation,boolean serverless,Delay delay) throws SQLException {
        for(int attempt=0;;attempt++) {
            try { return operation.run(); }
            catch(SQLException failure) {
                if(!serverless || attempt>=2 || failure.getSQLState()==null || !failure.getSQLState().startsWith("08")) throw failure;
                try { delay.pause((attempt+1)*1000L); }
                catch(InterruptedException interrupted) { Thread.currentThread().interrupt();throw failure; }
            }
        }
    }

    protected static final String CATALOG_SELECT = "SELECT products.*, content.description, content.specs, content.gallery"
            + " FROM products LEFT JOIN product_content content ON content.product_id = products.id";
    private static final String SALE_PRICE = "FLOOR(price * (100 - discount_percent) / 100)";

    protected Product readProduct(ResultSet rs) throws SQLException {
        Product product = new Product(rs.getInt("id"), rs.getString("name"), rs.getString("brand"),
                rs.getString("category"), rs.getInt("price"), rs.getString("power"),
                rs.getString("image_url"), rs.getInt("sales_count"));
        product.setStock(rs.getInt("stock"));
        product.setDiscountPercent(rs.getInt("discount_percent"));
        product.applyContent(rs.getString("description"), rs.getString("specs"), rs.getString("gallery"));
        return product;
    }

    public java.util.Map<Integer,String> images(List<Integer> ids) throws SQLException {
        java.util.Map<Integer,String> images = new java.util.HashMap<>();
        if (ids.isEmpty()) return images;
        String marks = String.join(",", java.util.Collections.nCopies(ids.size(), "?"));
        try (Connection db = openConnection(); PreparedStatement query = db.prepareStatement(
                CATALOG_SELECT + " WHERE products.id IN (" + marks + ")")) {
            for (int i = 0; i < ids.size(); i++) query.setInt(i + 1, ids.get(i));
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) {
                    Product product = readProduct(rows);
                    images.put(product.getId(), product.getImageUrl());
                }
            }
        }
        return images;
    }

    public List<Product> getProducts(String brand, String category, String search, String sort)
            throws SQLException {
        CatalogFilter filter = new CatalogFilter(brand, category, search, sort, null, null, false);
        try (Connection connection = openConnection()) { return filtered(connection, filter, 0); }
    }

    public record CatalogFilter(String brand, String category, String search, String sort,
                                Integer minPrice, Integer maxPrice, boolean inStock) {
        private String conditions() {
            String sql = " WHERE active = TRUE";
            if (hasText(category)) sql += " AND category = ?";
            if (hasText(brand)) sql += " AND brand = ?";
            if (hasText(search)) sql += " AND name LIKE ?";
            if (minPrice != null) sql += " AND " + SALE_PRICE + " >= ?";
            if (maxPrice != null) sql += " AND " + SALE_PRICE + " <= ?";
            if (inStock) sql += " AND stock > 0";
            return sql;
        }
        private int bind(PreparedStatement statement) throws SQLException {
            int i = 1;
            if (hasText(category)) statement.setString(i++,category);
            if (hasText(brand)) statement.setString(i++,brand);
            if (hasText(search)) statement.setString(i++,"%" + search + "%");
            if (minPrice != null) statement.setInt(i++, minPrice);
            if (maxPrice != null) statement.setInt(i++, maxPrice);
            return i;
        }
    }
    public static final int PAGE_SIZE = 12;
    public record CatalogPage(List<Product> rows, int total, int page, int pages,
                              List<String> brands, List<String> categories) {}

    public CatalogPage catalogPage(CatalogFilter filter, int requestedPage) throws SQLException {
        try (Connection db = openConnection()) {
            int total;
            try (PreparedStatement count = db.prepareStatement("SELECT COUNT(*) FROM products" + filter.conditions())) {
                filter.bind(count);
                try (ResultSet rs = count.executeQuery()) { rs.next(); total = rs.getInt(1); }
            }
            int pages = Math.max(1, (int)((total + (long)PAGE_SIZE - 1) / PAGE_SIZE));
            int page = Math.min(Math.max(requestedPage,1), pages);
            return new CatalogPage(filtered(db,filter,page),total,page,pages,
                    options(db,"SELECT DISTINCT brand FROM products WHERE active=TRUE ORDER BY brand"),
                    options(db,"SELECT DISTINCT category FROM products WHERE active=TRUE ORDER BY category"));
        }
    }
    private List<String> options(Connection db, String sql) throws SQLException {
        List<String> values = new ArrayList<>();
        try (PreparedStatement query = db.prepareStatement(sql); ResultSet rs = query.executeQuery()) {
            while (rs.next()) values.add(rs.getString(1));
        }
        return values;
    }
    private List<Product> filtered(Connection db, CatalogFilter filter, int page) throws SQLException {
        String sort = "newest".equals(filter.sort()) ? "id DESC"
                : filter.sort() == null || "featured".equals(filter.sort()) ? "sales_count DESC, id ASC"
                : SALE_PRICE + " " + ("asc".equals(filter.sort()) ? "ASC" : "DESC") + ", id ASC";
        String sql = CATALOG_SELECT + filter.conditions() + " ORDER BY " + sort + (page > 0 ? " LIMIT ? OFFSET ?" : "");
        List<Product> items = new ArrayList<>();
        try (PreparedStatement query = db.prepareStatement(sql)) {
            int i = filter.bind(query);
            if (page > 0) { query.setInt(i++, PAGE_SIZE); query.setLong(i,(long)(page-1)*PAGE_SIZE); }
            try (ResultSet rs = query.executeQuery()) { while (rs.next()) items.add(readProduct(rs)); }
        }
        return items;
    }
    public List<Product> related(Product item) throws SQLException {
        String sql = CATALOG_SELECT + " WHERE active=TRUE AND id<>? AND (category=? OR brand=?)"
                + " ORDER BY (category=?)+(brand=?) DESC, (stock>0) DESC, sales_count DESC,id LIMIT 4";
        List<Product> items = new ArrayList<>();
        try (Connection db = openConnection(); PreparedStatement query = db.prepareStatement(sql)) {
            query.setInt(1,item.getId()); query.setString(2,item.getCategory()); query.setString(3,item.getBrand());
            query.setString(4,item.getCategory()); query.setString(5,item.getBrand());
            try (ResultSet rs = query.executeQuery()) { while (rs.next()) items.add(readProduct(rs)); }
        }
        return items;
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
        String sql = CATALOG_SELECT + " WHERE active = TRUE AND sales_count > 0 ORDER BY sales_count DESC, id ASC LIMIT ?";
        List<Product> products = new ArrayList<>();
        try (Connection connection = openConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, limit);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) products.add(readProduct(rs));
            }
        }
        return products;
    }

    public List<Product> getFeaturedSpeakers() throws SQLException {
        String sql = CATALOG_SELECT + " WHERE active=TRUE AND id IN (1,3,4) ORDER BY FIELD(id,1,3,4)";
        List<Product> products = new ArrayList<>();
        try (Connection connection = openConnection(); PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) products.add(readProduct(rows));
        }
        return products;
    }

    private static boolean hasText(String value) { return value != null && !value.isEmpty(); }
}
