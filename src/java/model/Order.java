package model;

import java.io.Serializable;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public record Order(long id, String recipient, String phone, String address, Status status,
                    long total, Timestamp createdAt, List<Line> items, PaymentMethod paymentMethod,
                    PaymentStatus paymentStatus, Timestamp receivedAt, Timestamp paymentDueAt) {
    public static final ZoneId SHOP_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    public static final LocalDate MIN_FILTER_DATE = LocalDate.of(2026, 1, 1);
    public static LocalDate today() { return LocalDate.now(SHOP_ZONE); }
    public Order(long id, String recipient, String phone, String address, Status status,
            long total, Timestamp createdAt, List<Line> items, PaymentMethod method,
            PaymentStatus payment, Timestamp receivedAt) {
        this(id, recipient, phone, address, status, total, createdAt, items, method, payment, receivedAt, null);
    }
    public boolean hasOriginalPrices() { return !items.isEmpty() && items.stream().allMatch(line -> line.originalPrice() >= 0); }
    public long originalTotal() { return items.stream().mapToLong(Line::originalSubtotal).sum(); }
    public long savings() { return originalTotal() - total; }
    public Order(long id, String recipient, String phone, String address, Status status,
            long total, Timestamp createdAt, List<Line> items) {
        this(id, recipient, phone, address, status, total, createdAt, items, PaymentMethod.COD,
                status == Status.COMPLETED ? PaymentStatus.PAID : PaymentStatus.UNPAID, null);
    }
    public String code() { return "TS-" + id; }
    public LocalDate estimatedFrom() { return createdAt.toInstant().atZone(SHOP_ZONE).toLocalDate().plusDays(3); }
    public LocalDate estimatedTo() { return createdAt.toInstant().atZone(SHOP_ZONE).toLocalDate().plusDays(5); }

    public enum PaymentMethod {
        COD("Thanh toán khi nhận hàng"), BANK_TRANSFER("Chuyển khoản ngân hàng");
        public final String label;
        PaymentMethod(String label) { this.label = label; }
    }
    public enum PaymentStatus {
        UNPAID("Chưa thanh toán"), PAID("Đã thanh toán"), REFUND_PENDING("Chờ hoàn tiền"), REFUNDED("Đã hoàn tiền");
        public final String label;
        PaymentStatus(String label) { this.label = label; }
    }

    public record Event(Status status, String actor, String role, String note, Timestamp time) {}
    public record Filter(Status status, LocalDate from, LocalDate to, String phone) {
        public Filter {
            LocalDate latest = today();
            if (from != null && (from.isBefore(MIN_FILTER_DATE) || from.isAfter(latest))
                    || to != null && (to.isBefore(MIN_FILTER_DATE) || to.isAfter(latest)))
                throw new IllegalArgumentException("Ngày lọc cần từ 01/01/2026 đến hôm nay.");
            if (from != null && to != null && from.isAfter(to)) throw new IllegalArgumentException("Khoảng ngày không hợp lệ.");
            phone = phone == null ? "" : phone.strip().replace(" ", "").replace("-", "");
            if (!phone.matches("(\\+?[0-9]{1,15})?")) throw new IllegalArgumentException("Số điện thoại không hợp lệ.");
        }
    }
    public record Page(List<Order> rows, int number, boolean hasNext) {}

    public enum Status {
        PENDING("Chờ xác nhận"), CONFIRMED("Đã xác nhận"), SHIPPING("Đang giao"),
        COMPLETED("Hoàn tất"), CANCELLED("Đã hủy"), RETURNED("Trả hàng/hoàn tiền");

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

    public record Line(int id, String name, int price, int quantity, int originalPrice) implements Serializable {
        public Line(int id, String name, int price, int quantity) { this(id, name, price, quantity, price); }
        public long subtotal() { return (long) price * quantity; }
        public long originalSubtotal() { return (long) (originalPrice < 0 ? price : originalPrice) * quantity; }
    }

    public record Draft(String key, List<Line> lines, boolean buyNow) implements Serializable {
        public Draft {
            if (lines == null || lines.isEmpty()) throw new IllegalArgumentException("Giỏ hàng trống.");
            lines = List.copyOf(lines);
            Set<Integer> ids = new HashSet<>();
            for (Line line : lines) {
                if (line.id() <= 0 || line.price() < 0 || line.originalPrice() < line.price() || line.quantity() < 1 || line.quantity() > Product.MAX_QUANTITY || !ids.add(line.id()))
                    throw new IllegalArgumentException("Sản phẩm hoặc số lượng không hợp lệ.");
            }
        }
        public Draft(String key, List<Line> items) { this(key, items, false); }
        public Draft(List<Line> items) { this(UUID.randomUUID().toString(), items, false); }
        public Draft(List<Line> items, boolean buyNow) { this(UUID.randomUUID().toString(), items, buyNow); }
        public long total() { return lines.stream().mapToLong(Line::subtotal).sum(); }
        public long originalTotal() { return lines.stream().mapToLong(Line::originalSubtotal).sum(); }
        public long savings() { return originalTotal() - total(); }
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
