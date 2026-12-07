package model;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class InventoryDAO extends ProductDAO {
    public record Entry(Product product, boolean active, int version) {}
    public record Edit(int id, int version, int originalStock, String name, int price, int stock,
                       boolean active, String description, String specs, String gallery) {}

    public List<Entry> list() throws SQLException {
        List<Entry> rows = new ArrayList<>();
        try (Connection db = openConnection();
             PreparedStatement query = db.prepareStatement(CATALOG_SELECT + " ORDER BY active DESC, name, id");
             ResultSet data = query.executeQuery()) {
            while (data.next()) rows.add(entry(data));
        }
        return rows;
    }

    public Entry find(int id) throws SQLException {
        try (Connection db = openConnection();
             PreparedStatement query = db.prepareStatement(CATALOG_SELECT + " WHERE id=?")) {
            query.setInt(1, id);
            try (ResultSet data = query.executeQuery()) {
                return data.next() ? entry(data) : null;
            }
        }
    }

    private Entry entry(ResultSet data) throws SQLException {
        return new Entry(readProduct(data), data.getBoolean("active"), data.getInt("admin_version"));
    }

    public boolean save(Edit edit) throws SQLException {
        String update = "UPDATE products SET name=?, price=?, stock=?, active=?, admin_version=admin_version+1"
                + " WHERE id=? AND admin_version=? AND stock=?";
        String content = "INSERT INTO product_content(product_id,description,specs,gallery) VALUES (?,?,?,?)"
                + " ON DUPLICATE KEY UPDATE description=?, specs=?, gallery=?";
        try (Connection db = openConnection()) {
            db.setAutoCommit(false);
            try {
                try (PreparedStatement save = db.prepareStatement(update)) {
                    save.setString(1, edit.name());
                    save.setInt(2, edit.price());
                    save.setInt(3, edit.stock());
                    save.setBoolean(4, edit.active());
                    save.setInt(5, edit.id());
                    save.setInt(6, edit.version());
                    save.setInt(7, edit.originalStock());
                    if (save.executeUpdate() != 1) {
                        db.rollback();
                        return false;
                    }
                }
                try (PreparedStatement save = db.prepareStatement(content)) {
                    save.setInt(1, edit.id());
                    for (int offset : new int[] {2, 5}) {
                        save.setString(offset, edit.description());
                        save.setString(offset + 1, edit.specs());
                        save.setString(offset + 2, edit.gallery());
                    }
                    save.executeUpdate();
                }
                db.commit();
                return true;
            } catch (SQLException | RuntimeException failure) {
                db.rollback();
                throw failure;
            }
        }
    }
}
