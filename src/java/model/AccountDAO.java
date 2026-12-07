package model;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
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

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int PASSWORD_ROUNDS = 600000;

    private static String encode(char[] password) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        byte[] digest = derive(password, salt, PASSWORD_ROUNDS);
        try {
            return PASSWORD_ROUNDS + ":" + Base64.getEncoder().encodeToString(salt) + ":"
                    + Base64.getEncoder().encodeToString(digest);
        } finally { Arrays.fill(digest, (byte) 0); }
    }

    public boolean register(String username, String displayName, String email, char[] password) throws SQLException {
        String hash = encode(password);
        String sql = "INSERT INTO accounts(username,display_name,email,password_hash,role,local_only)"
                + " VALUES (?,?,?,?,'CUSTOMER',FALSE)";
        try (Connection connection = database.openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            statement.setString(2, displayName);
            statement.setString(3, email);
            statement.setString(4, hash);
            statement.executeUpdate();
            return true;
        } catch (SQLException failure) {
            if (failure.getErrorCode() == 1062) return false;
            throw failure;
        }
    }

    public boolean changePassword(int customer, char[] current, char[] replacement) throws SQLException {
        String original;
        try (Connection db = database.openConnection();
             PreparedStatement query = db.prepareStatement("SELECT password_hash FROM accounts WHERE id=? AND role='CUSTOMER'")) {
            query.setInt(1, customer);
            try (ResultSet row = query.executeQuery()) {
                if (!row.next()) return false;
                original = row.getString(1);
            }
        }
        if (!matches(current, original)) return false;
        String hash = encode(replacement);
        String sql = "UPDATE accounts SET password_hash=? WHERE id=? AND role='CUSTOMER' AND BINARY password_hash=?";
        try (Connection db = database.openConnection(); PreparedStatement update = db.prepareStatement(sql)) {
            update.setString(1, hash);
            update.setInt(2, customer);
            update.setString(3, original);
            return update.executeUpdate() == 1;
        }
    }

    public Account authenticate(String identifier, char[] password, boolean allowLocal) throws SQLException {
        String sql = "SELECT id, display_name, role, password_hash, local_only FROM accounts WHERE "
                + (identifier.contains("@") ? "email = ?" : "username = ?");
        Account account = null;
        String hash = DUMMY_HASH;
        try (Connection connection = database.openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, identifier);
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
            byte[] actual = derive(password, salt, rounds);
            try { return MessageDigest.isEqual(expected, actual); }
            finally { Arrays.fill(actual, (byte) 0); }
        } catch (IllegalArgumentException malformed) {
            return false;
        }
    }

    private static byte[] derive(char[] password, byte[] salt, int rounds) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, rounds, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException unavailable) {
            throw new IllegalStateException("PBKDF2 unavailable", unavailable);
        } finally { spec.clearPassword(); }
    }
}
