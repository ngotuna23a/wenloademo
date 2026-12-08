package model;

import java.sql.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ChatDAO extends ProductDAO {
    public record Message(long id, String role, String body, String time) { }
    public record Conversation(long id, String name, String preview, long unread, String time) { }
    public record History(long conversation, List<Message> messages, long unread, boolean more) { }

    public Long owned(Integer customer, String guest) throws SQLException {
        try (Connection c = openConnection(); PreparedStatement p = c.prepareStatement(
                "SELECT id FROM support_conversations WHERE " + (customer == null ? "guest_key=?" : "customer_id=?"))) {
            p.setObject(1, customer == null ? guest : customer);
            try (ResultSet r = p.executeQuery()) { return r.next() ? r.getLong(1) : null; }
        }
    }

    public List<Conversation> inbox(int page) throws SQLException {
        return inbox(page, "", false);
    }
    public List<Conversation> inbox(int page, String search, boolean unreadOnly) throws SQLException {
        List<Conversation> items = new ArrayList<>();
        String sql = "SELECT c.id,COALESCE(a.display_name,CONCAT('Khách #',c.id)) AS name,c.updated_at,"
                + "(SELECT body FROM support_messages WHERE conversation_id=c.id ORDER BY id DESC LIMIT 1) AS preview,"
                + "(SELECT COUNT(*) FROM support_messages WHERE conversation_id=c.id AND sender_role='CUSTOMER' AND id>c.admin_seen) AS unread "
                + "FROM support_conversations c LEFT JOIN accounts a ON a.id=c.customer_id "
                + "WHERE COALESCE(a.display_name,CONCAT('Khách #',c.id)) LIKE ? "
                + (unreadOnly ? "AND EXISTS (SELECT 1 FROM support_messages m WHERE m.conversation_id=c.id AND m.sender_role='CUSTOMER' AND m.id>c.admin_seen) " : "")
                + "ORDER BY c.updated_at DESC,c.id DESC LIMIT 21 OFFSET ?";
        try (Connection c = openConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, "%" + search + "%");
            p.setLong(2, (long)(page - 1) * 20);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) items.add(new Conversation(r.getLong("id"), r.getString("name"),
                        r.getString("preview"), r.getLong("unread"), r.getTimestamp("updated_at").toString()));
            }
        }
        return items;
    }

    public History history(long id, boolean admin, long before) throws SQLException {
        try (Connection c = openConnection()) {
            long seen;
            try (PreparedStatement p = c.prepareStatement("SELECT customer_seen,admin_seen FROM support_conversations WHERE id=?")) {
                p.setLong(1, id);
                try (ResultSet r = p.executeQuery()) {
                    if (!r.next()) return null;
                    seen = r.getLong(admin ? "admin_seen" : "customer_seen");
                }
            }
            long unread;
            try (PreparedStatement p = c.prepareStatement("SELECT COUNT(*) FROM support_messages WHERE conversation_id=? AND " + (admin ? "sender_role=?" : "sender_role<>?") + " AND id>?")) {
                p.setLong(1, id); p.setString(2, "CUSTOMER"); p.setLong(3, seen);
                try (ResultSet r = p.executeQuery()) { r.next(); unread = r.getLong(1); }
            }
            List<Message> messages = new ArrayList<>();
            try (PreparedStatement p = c.prepareStatement("SELECT id,sender_role,body,created_at FROM support_messages WHERE conversation_id=? AND id<? ORDER BY id DESC LIMIT 51")) {
                p.setLong(1, id); p.setLong(2, before == 0 ? Long.MAX_VALUE : before);
                try (ResultSet r = p.executeQuery()) {
                    while (r.next()) messages.add(new Message(r.getLong(1), r.getString(2), r.getString(3), r.getTimestamp(4).toString()));
                }
            }
            boolean more = messages.size() > 50;
            if (more) messages.remove(50);
            Collections.reverse(messages);
            return new History(id, messages, unread, more);
        }
    }

    public long unread(long id, boolean admin) throws SQLException {
        String seen = admin ? "admin_seen" : "customer_seen";
        try (Connection db = openConnection(); PreparedStatement query = db.prepareStatement(
                "SELECT COUNT(*) FROM support_messages m JOIN support_conversations c ON c.id=m.conversation_id"
                + " WHERE c.id=? AND m.sender_role" + (admin ? "=?" : "<>?") + " AND m.id>c." + seen)) {
            query.setLong(1, id); query.setString(2, "CUSTOMER");
            try (ResultSet rows = query.executeQuery()) { rows.next(); return rows.getLong(1); }
        }
    }

    public long inboxUnread() throws SQLException {
        try (Connection db = openConnection(); PreparedStatement query = db.prepareStatement(
                "SELECT COUNT(*) FROM support_messages m JOIN support_conversations c ON c.id=m.conversation_id"
                + " WHERE m.sender_role='CUSTOMER' AND m.id>c.admin_seen"); ResultSet rows = query.executeQuery()) {
            rows.next(); return rows.getLong(1);
        }
    }

    public long send(Long id, Integer customer, String guest, boolean admin, String key, String body) throws SQLException {
        try (Connection c = openConnection()) {
            c.setAutoCommit(false);
            try {
                if (!admin) {
                    try (PreparedStatement p = c.prepareStatement("INSERT INTO support_conversations(customer_id,guest_key) VALUES (?,?) ON DUPLICATE KEY UPDATE id=LAST_INSERT_ID(id)", Statement.RETURN_GENERATED_KEYS)) {
                        p.setObject(1, customer); p.setString(2, customer == null ? guest : null); p.executeUpdate();
                        try (ResultSet r = p.getGeneratedKeys()) { r.next(); id = r.getLong(1); }
                    }
                }
                try (PreparedStatement p = c.prepareStatement("SELECT id FROM support_conversations WHERE id=? FOR UPDATE")) {
                    p.setLong(1, id);
                    try (ResultSet r = p.executeQuery()) { if (!r.next()) throw new IllegalArgumentException(); }
                }
                try (PreparedStatement p = c.prepareStatement("INSERT INTO support_messages(conversation_id,request_key,sender_role,body) VALUES (?,?,?,?) ON DUPLICATE KEY UPDATE id=id")) {
                    p.setLong(1, id); p.setString(2, key); p.setString(3, admin ? "ADMIN" : "CUSTOMER"); p.setString(4, body); p.executeUpdate();
                }
                try (PreparedStatement p = c.prepareStatement("UPDATE support_conversations SET updated_at=CURRENT_TIMESTAMP WHERE id=?")) {
                    p.setLong(1, id); p.executeUpdate();
                }
                if (admin && ShopBot.enabled()) {
                    try (PreparedStatement p = c.prepareStatement("UPDATE support_conversations SET bot_disabled=TRUE,bot_revision=bot_revision+1 WHERE id=?")) {
                        p.setLong(1,id); p.executeUpdate();
                    }
                }
                c.commit();
                return id;
            } catch (SQLException | RuntimeException failure) { c.rollback(); throw failure; }
        }
    }

    public void read(long id, boolean admin, long through) throws SQLException {
        String column = admin ? "admin_seen" : "customer_seen";
        try (Connection c = openConnection(); PreparedStatement p = c.prepareStatement(
                "UPDATE support_conversations SET " + column + "=GREATEST(" + column
                + ",LEAST(?,COALESCE((SELECT MAX(id) FROM support_messages WHERE conversation_id=?),0))) WHERE id=?")) {
            p.setLong(1, through); p.setLong(2, id); p.setLong(3, id); p.executeUpdate();
        }
    }
}
