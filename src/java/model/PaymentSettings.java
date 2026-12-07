package model;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public final class PaymentSettings extends ProductDAO {
    public record Details(String bankName, String accountNumber, String accountHolder) {
        public boolean configured() {
            return bankName != null && !bankName.isBlank() && accountNumber != null
                    && !accountNumber.isBlank() && accountHolder != null && !accountHolder.isBlank();
        }
    }

    public Details read() throws SQLException {
        try (Connection connection = openConnection(); PreparedStatement query = connection.prepareStatement(
                "SELECT bank_name,account_number,account_holder FROM payment_settings WHERE id=1");
             ResultSet rows = query.executeQuery()) {
            return rows.next() ? new Details(rows.getString(1), rows.getString(2), rows.getString(3))
                    : new Details("", "", "");
        }
    }
}
