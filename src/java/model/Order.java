package model;

import java.io.Serializable;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public record Order(long id, String recipient, String phone, String address, Status status,
                    long total, Timestamp createdAt, List<Line> items) {
    public String code() { return "TS-" + id; }

    public record Event(Status status, String actor, String role, String note, Timestamp time) {}
    public record Filter(Status status, LocalDate from, LocalDate to, String phone) {
        public Filter {
            if (from != null && to != null && from.isAfter(to)) throw new IllegalArgumentException("Khoảng ngày không hợp lệ.");
            phone = phone == null ? "" : phone.strip().replace(" ", "").replace("-", "");
            if (!phone.matches("(\\+?[0-9]{1,15})?")) throw new IllegalArgumentException("Số điện thoại không hợp lệ.");
        }
    }
    public record Page(List<Order> rows, int number, boolean hasNext) {}

    public enum Status {
        PENDING("Chờ xác nhận"), CONFIRMED("Đã xác nhận"), SHIPPING("Đang giao"),
        COMPLETED("Hoàn tất"), CANCELLED("Đã hủy");

        public final String label;
        Status(String label) { this.label = label; }

        public List<Status> next() {
            switch (this) {
                case PENDING: return List.of(CONFIRMED, CANCELLED);
                case CONFIRMED: return List.of(SHIPPING, CANCELLED);
                case SHIPPING: return List.of(COMPLETED);
                default: return List.of();
            }
        }
    }

    public record Line(int id, String name, int price, int quantity) implements Serializable {
        public long subtotal() { return (long) price * quantity; }
    }

    public record Draft(String key, List<Line> lines, boolean buyNow) implements Serializable {
        public Draft {
            if (lines == null || lines.isEmpty()) throw new IllegalArgumentException("Giỏ hàng trống.");
            lines = List.copyOf(lines);
            Set<Integer> ids = new HashSet<>();
            for (Line line : lines) {
                if (line.id() <= 0 || line.price() < 0 || line.quantity() < 1 || line.quantity() > Product.MAX_QUANTITY || !ids.add(line.id()))
                    throw new IllegalArgumentException("Sản phẩm hoặc số lượng không hợp lệ.");
            }
        }
        public Draft(String key, List<Line> items) { this(key, items, false); }
        public Draft(List<Line> items) { this(UUID.randomUUID().toString(), items, false); }
        public Draft(List<Line> items, boolean buyNow) { this(UUID.randomUUID().toString(), items, buyNow); }
        public long total() { return lines.stream().mapToLong(Line::subtotal).sum(); }
    }

    public record Delivery(String recipient, String phone, String address) {
        public Delivery {
            recipient = clean(recipient, 100, "Vui lòng nhập tên người nhận (tối đa 100 ký tự).");
            address = clean(address, 350, "Vui lòng nhập địa chỉ nhận hàng (tối đa 350 ký tự).");
            phone = phone == null ? "" : phone.strip().replace(" ", "").replace("-", "");
            if (!phone.matches("(0[0-9]{9}|\\+84[0-9]{9})")) {
                throw new IllegalArgumentException("Vui lòng nhập số điện thoại Việt Nam gồm 10 chữ số hoặc bắt đầu bằng +84.");
            }
        }
        private static String clean(String input, int limit, String message) {
            String value = input == null ? "" : input.strip();
            if (value.isEmpty() || value.length() > limit) throw new IllegalArgumentException(message);
            return value;
        }
    }
}
