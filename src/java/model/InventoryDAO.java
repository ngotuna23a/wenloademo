package model;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public final class InventoryDAO extends ProductDAO {
    public record Entry(Product product, boolean active, int version) {}
    public record Edit(int id, int version, int originalStock, String name, String brand, String category,
            int price, int stock, boolean active, String description, String specs, String gallery, String reason,
            int discountPercent) {
        public Edit {
            Product.discountedPrice(price, discountPercent);
        }
        public Edit(int id, int version, int originalStock, String name, String brand, String category,
                int price, int stock, boolean active, String description, String specs, String gallery, String reason) {
            this(id, version, originalStock, name, brand, category, price, stock, active, description, specs, gallery, reason, 0);
        }
    }

    public List<Entry> list(String search, String state, boolean lowStock) throws SQLException {
        return list(search, state, lowStock ? "all-low" : "", "");
    }
    public List<Entry> list(String search, String state, String stock, String sort) throws SQLException {
        return list(search, state, stock, sort, 0);
    }
    public List<Entry> list(String search, String state, String stock, String sort, int page) throws SQLException {
        String sql = CATALOG_SELECT + " WHERE 1=1";
        if (!search.isEmpty()) sql += " AND (name LIKE ? OR brand LIKE ? OR category LIKE ?)";
        if (!state.isEmpty()) sql += " AND active=?";
        if ("all-low".equals(stock)) sql += " AND stock < 10";
        if ("low".equals(stock)) sql += " AND stock BETWEEN 1 AND 9";
        if ("empty".equals(stock)) sql += " AND stock=0";
        sql += "stock".equals(sort) ? " ORDER BY stock ASC,name,id" : " ORDER BY active DESC, name, id";
        if (page > 0) sql += " LIMIT 21 OFFSET " + ((page - 1L) * 20);
        List<Entry> rows = new ArrayList<>();
        try (Connection db = openConnection(); PreparedStatement query = db.prepareStatement(sql)) {
            int index = 1;
            if (!search.isEmpty()) {
                for (int i=0; i<3; i++) query.setString(index++, "%" + search + "%");
            }
            if (!state.isEmpty()) query.setBoolean(index, "active".equals(state));
            try (ResultSet data = query.executeQuery()) {
                while (data.next()) rows.add(entry(data));
            }
        }
        return rows;
    }

    public Entry find(int id) throws SQLException {
        try (Connection db = openConnection(); PreparedStatement query = db.prepareStatement(CATALOG_SELECT + " WHERE id=?")) {
            query.setInt(1, id);
            try (ResultSet data = query.executeQuery()) { return data.next() ? entry(data) : null; }
        }
    }

    private Entry entry(ResultSet data) throws SQLException {
        return new Entry(readProduct(data), data.getBoolean("active"), data.getInt("admin_version"));
    }

    /** Return zero on an optimistic-lock conflict. All edits and audit entries share one commit. */
    public int save(Edit edit, int actor) throws SQLException {
        boolean create = edit.id() == 0;
        String statement = create
                ? "INSERT INTO products(name,brand,category,price,stock,active,image_url,discount_percent,power,sales_count) VALUES(?,?,?,?,?,?,?,?,'N/A',0)"
                : "UPDATE products SET name=?,brand=?,category=?,price=?,stock=?,active=?,image_url=?,discount_percent=?,admin_version=admin_version+1"
                    + " WHERE id=? AND admin_version=? AND stock=?";
        String content = "INSERT INTO product_content(product_id,description,specs,gallery) VALUES (?,?,?,?)"
                + " ON DUPLICATE KEY UPDATE description=?, specs=?, gallery=?";
        try (Connection db = openConnection()) {
            db.setAutoCommit(false);
            try {
                int id = edit.id();
                try (PreparedStatement save = db.prepareStatement(statement, Statement.RETURN_GENERATED_KEYS)) {
                    save.setString(1,edit.name()); save.setString(2,edit.brand()); save.setString(3,edit.category());
                    save.setInt(4,edit.price()); save.setInt(5,edit.stock()); save.setBoolean(6,edit.active());
                    save.setString(7,edit.gallery().lines().findFirst().orElseThrow());
                    save.setInt(8,edit.discountPercent());
                    if (!create) {
                        save.setInt(9,id); save.setInt(10,edit.version()); save.setInt(11,edit.originalStock());
                    }
                    if (save.executeUpdate() != 1) { db.rollback(); return 0; }
                    if (create) {
                        try (ResultSet keys = save.getGeneratedKeys()) {
                            if (!keys.next()) throw new SQLException("Missing generated product ID");
                            id = keys.getInt(1);
                        }
                    }
                }
                try (PreparedStatement save = db.prepareStatement(content)) {
                    save.setInt(1,id);
                    for (int offset : new int[] {2,5}) {
                        save.setString(offset,edit.description()); save.setString(offset+1,edit.specs());
                        save.setString(offset+2,edit.gallery());
                    }
                    save.executeUpdate();
                }
                int delta = edit.stock() - (create ? 0 : edit.originalStock());
                if (delta != 0) {
                    try (PreparedStatement audit = db.prepareStatement(
                            "INSERT INTO inventory_movements(product_id,actor_id,delta,reason) VALUES(?,?,?,?)")) {
                        audit.setInt(1,id); audit.setInt(2,actor); audit.setInt(3,delta); audit.setString(4,edit.reason());
                        audit.executeUpdate();
                    }
                }
                db.commit();
                return id;
            } catch (SQLException | RuntimeException failure) {
                db.rollback();
                throw failure;
            }
        }
    }
}
