package model;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class AccountDAO {
    private static final String DUMMY_HASH =
            "600000:KT5uO7KGzNSXpCgIqAdHGw==:JxVEJq3gKeVj5qJGCk9tg7GmJoNsVkQv+QkI4yFMNns=";
    private final ProductDAO database = new ProductDAO();

    /** Only seeded local accounts are eligible for the loopback profile picker. */
    public Account localProfile(boolean admin) throws SQLException {
        String sql = "SELECT id, display_name FROM accounts WHERE email = ? AND role = ? AND local_only = TRUE";
        try (Connection connection = database.openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, admin ? "quanly@example.test" : "khach@example.test");
            statement.setString(2, admin ? "ADMIN" : "CUSTOMER");
            try (ResultSet row = statement.executeQuery()) {
                return row.next() ? new Account(row.getInt("id"), row.getString("display_name"), admin, true) : null;
            }
        }
    }

    public Account authenticate(String email, char[] password, boolean allowLocal) throws SQLException {
        String sql = "SELECT id, display_name, role, password_hash, local_only FROM accounts WHERE email = ?";
        Account account = null;
        String hash = DUMMY_HASH;
        try (Connection connection = database.openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email);
            try (ResultSet row = statement.executeQuery()) {
                if (row.next()) {
                    account = new Account(row.getInt("id"), row.getString("display_name"),
                            "ADMIN".equals(row.getString("role")), row.getBoolean("local_only"));
                    hash = row.getString("password_hash");
                }
            }
        }
        boolean matches = matches(password, hash);
        return matches && account != null && (!account.isLocalOnly() || allowLocal) ? account : null;
    }

    static boolean matches(char[] password, String encoded) {
        if (encoded == null) return false;
        String[] parts = encoded.split(":", -1);
        if (parts.length != 3) return false;
        try {
            int rounds = Integer.parseInt(parts[0]);
            if (rounds < 100000 || rounds > 2000000) return false;
            byte[] salt = Base64.getDecoder().decode(parts[1]);
            byte[] expected = Base64.getDecoder().decode(parts[2]);
            if (salt.length < 16 || expected.length != 32) return false;
            PBEKeySpec spec = new PBEKeySpec(password, salt, rounds, 256);
            try {
                byte[] actual = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
                try { return MessageDigest.isEqual(expected, actual); }
                finally { Arrays.fill(actual, (byte) 0); }
            } finally { spec.clearPassword(); }
        } catch (IllegalArgumentException malformed) {
            return false;
        } catch (GeneralSecurityException unavailable) {
            throw new IllegalStateException("PBKDF2 unavailable", unavailable);
        }
    }
}
