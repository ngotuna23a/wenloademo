package model;

import java.sql.*;

public final class ProfileDAO extends ProductDAO {
    public record Profile(String displayName, String recipient, String phone, String address) { }

    public Profile find(int customer) throws SQLException {
        String sql = "SELECT a.display_name,COALESCE(p.recipient,''),COALESCE(p.phone,''),COALESCE(p.address,'') "
                + "FROM accounts a LEFT JOIN customer_profiles p ON p.customer_id=a.id WHERE a.id=? AND a.role='CUSTOMER'";
        try (Connection db = openConnection(); PreparedStatement query = db.prepareStatement(sql)) {
            query.setInt(1, customer);
            try (ResultSet row = query.executeQuery()) {
                return row.next() ? new Profile(row.getString(1),row.getString(2),row.getString(3),row.getString(4)) : null;
            }
        }
    }

    public void save(int customer, Profile profile) throws SQLException {
        try (Connection db = openConnection()) {
            db.setAutoCommit(false);
            try {
                try (PreparedStatement name = db.prepareStatement("UPDATE accounts SET display_name=? WHERE id=? AND role='CUSTOMER'")) {
                    name.setString(1, profile.displayName());
                    name.setInt(2, customer);
                    name.executeUpdate();
                }
                String sql = "INSERT INTO customer_profiles(customer_id,recipient,phone,address) VALUES(?,?,?,?) "
                        + "ON DUPLICATE KEY UPDATE recipient=VALUES(recipient),phone=VALUES(phone),address=VALUES(address)";
                try (PreparedStatement save = db.prepareStatement(sql)) {
                    save.setInt(1,customer);
                    save.setString(2,profile.recipient());
                    save.setString(3,profile.phone());
                    save.setString(4,profile.address());
                    save.executeUpdate();
                }
                db.commit();
            } catch (SQLException | RuntimeException failure) { db.rollback(); throw failure; }
        }
    }
}
