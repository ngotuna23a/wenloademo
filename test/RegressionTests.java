package controller;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.RequestDispatcher;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import model.Product;
import model.ProductDAO;
import model.Order;
import model.OrderDAO;
import util.Web;

/** Dependency-free regression suite. Proxies simulate HTTP/JDBC, not a real DB/container. */
public final class RegressionTests {
    private static int passed;
    private static int failed;
    private static final String TOKEN = "regression-session-token";

    public static void main(String[] args) throws Exception {
        run("GET mutations rejected", () -> {
            for (String action : Arrays.asList("checkout", "remove", "update", "add", "buy")) {
                Fixture f = new Fixture();
                f.params("action", action, "id", "1").get();
                equal(405, f.status);
                check(!f.session.containsKey("orderDraft"), "invalid request created checkout draft");
                equal(0, f.dao.lookups);
            }
        });
        run("POST requires correct CSRF", () -> {
            for (String token : Arrays.asList(null, "wrong-token")) {
                Fixture f = new Fixture();
                f.params("id", "1", "quantity", "2");
                if (token != null) f.params("csrfToken", token);
                f.post();
                equal(403, f.status);
                equal(0, f.dao.lookups);
                check(!f.session.containsKey("cart"), "invalid CSRF mutated cart");
            }
        });
        run("first POST initializes missing cart", () -> {
            Fixture f = new Fixture();
            f.authorized().params("id", "1", "quantity", "2").post();
            equal(302, f.status);
            equal(2, f.cart().get(0).getQuantity());
            equal("products?id=1&added=true", f.redirect);
        });
        run("adding existing product merges quantity", () -> {
            Fixture f = new Fixture();
            f.add(1, 3);
            f.authorized().params("id", "1", "quantity", "4").post();
            equal(1, f.cart().size());
            equal(7, f.cart().get(0).getQuantity());
        });
        run("invalid quantities rejected without lookup", () -> {
            for (String quantity : Arrays.asList(null, "0", "-1", "1000", "2147483648", "abc")) {
                Fixture f = new Fixture();
                f.authorized().params("id", "1");
                if (quantity != null) f.params("quantity", quantity);
                f.post();
                equal(400, f.status);
                equal(0, f.dao.lookups);
                equal(0, f.cart().size());
            }
        });
        run("invalid IDs rejected", () -> {
            for (String id : Arrays.asList("0", "-1", "2147483648", "abc")) {
                Fixture f = new Fixture();
                f.authorized().params("id", id, "quantity", "1").post();
                equal(400, f.status);
                equal(0, f.dao.lookups);
            }
        });
        run("quantity sum limit preserves original", () -> {
            Fixture f = new Fixture();
            f.add(1, Product.MAX_QUANTITY);
            f.authorized().params("id", "1", "quantity", "1").post();
            equal(400, f.status);
            equal(Product.MAX_QUANTITY, f.cart().get(0).getQuantity());
        });
        run("missing product returns 404", () -> {
            Fixture f = new Fixture();
            f.dao.missing = true;
            f.authorized().params("id", "99", "quantity", "1").post();
            equal(404, f.status);
            equal(0, f.cart().size());
        });
        run("update persists server quantity", () -> {
            Fixture f = new Fixture();
            f.add(1, 2);
            f.authorized().params("action", "update", "id", "1", "quantity", "8").post();
            equal(302, f.status);
            equal(8, f.cart().get(0).getQuantity());
        });
        run("invalid update preserves quantity", () -> {
            Fixture f = new Fixture();
            f.add(1, 2);
            f.authorized().params("action", "update", "id", "1", "quantity", "-3").post();
            equal(400, f.status);
            equal(2, f.cart().get(0).getQuantity());
        });
        run("AJAX update returns persisted quantity without redirect", () -> {
            Fixture f = new Fixture();
            f.add(1, 2);
            f.requestHeaders.put("Accept", "application/json");
            f.authorized().params("action", "update", "id", "1", "quantity", "8").post();
            equal(200, f.status);
            equal(null, f.redirect);
            equal("application/json;charset=UTF-8", f.contentType);
            equal("{\"quantity\":8,\"count\":8,\"stock\":20}", f.body.toString());
            equal(8, f.cart().get(0).getQuantity());
        });
        run("add success requires real server flash and is consumed once", () -> {
            Fixture forged = new Fixture();
            forged.params("id", "1", "added", "true").get();
            equal(null, forged.attrs.get("addedProductId"));
            Fixture real = new Fixture();
            real.authorized().params("id", "1", "quantity", "2").post();
            equal(1, real.session.get("addedProductId"));
            real.parameters.clear();
            real.params("id", "1").get();
            equal(1, real.attrs.get("addedProductId"));
            check(!real.session.containsKey("addedProductId"), "add flash not consumed");
            real.attrs.clear();
            real.get();
            equal(null, real.attrs.get("addedProductId"));
        });
        run("catalog return retains encoded filters through detail", () -> {
            Fixture f = new Fixture();
            f.params("brand_filter", "JBL", "category_filter", "Loa Bluetooth",
                    "search_keyword", "A&B", "sort_order", "asc").get();
            String expected = "products?brand_filter=JBL&category_filter=Loa+Bluetooth&search_keyword=A%26B&sort_order=asc";
            equal(expected, f.session.get("catalogReturn"));
            f.parameters.clear();
            f.params("id", "1").get();
            equal(expected, f.attrs.get("catalogReturn"));
        });
        run("per-tab return URL survives add and rejects external or header URLs", () -> {
            String returnTo = "products?brand_filter=JBL&sort_order=asc";
            Fixture detail = new Fixture();
            detail.session.put("catalogReturn", "products?brand_filter=Sony");
            detail.params("id", "1", "return_to", returnTo).get();
            equal(returnTo, detail.attrs.get("catalogReturn"));
            Fixture added = new Fixture();
            added.authorized().params("id", "1", "quantity", "1", "return_to", returnTo).post();
            equal("products?id=1&added=true&return_to=" + Web.query(returnTo), added.redirect);
            for (String unsafe : Arrays.asList("https://example.com", "//example.com",
                    "products?x=1\r\nInjected: true", "products?" + "x".repeat(2048))) {
                Fixture invalid = new Fixture();
                invalid.authorized().params("id", "1", "quantity", "1", "return_to", unsafe).post();
                equal("products?id=1&added=true", invalid.redirect);
            }
        });
        run("remove deletes selected item only", () -> {
            Fixture f = new Fixture();
            f.add(1, 2); f.add(2, 3);
            f.authorized().params("action", "remove", "id", "1").post();
            equal(302, f.status);
            equal(1, f.cart().size());
            equal(2, f.cart().get(0).getId());
        });
        run("buy now uses exact selection and preserves existing cart", () -> {
            Fixture f = new Fixture();
            f.add(1, 2); f.add(2, 3);
            f.authorized().params("action", "buy", "id", "1", "quantity", "1").post();
            equal("checkout", f.redirect);
            Order.Draft draft = (Order.Draft) f.session.get("orderDraft");
            check(draft.buyNow(), "direct purchase flag missing");
            equal(1, draft.lines().size());
            equal(1, draft.lines().get(0).quantity());
            equal(2, f.cart().get(0).getQuantity());
            equal(3, f.cart().get(1).getQuantity());
            f.post();
            equal(draft.key(), ((Order.Draft) f.session.get("orderDraft")).key());
            f.params("quantity", "2").post();
            check(!draft.key().equals(((Order.Draft) f.session.get("orderDraft")).key()), "changed selection reused order key");
        });
        run("buy now validates CSRF and stock before creating draft", () -> {
            Fixture denied = new Fixture();
            denied.params("action", "buy", "id", "1", "quantity", "1").post();
            equal(403, denied.status);
            Fixture stock = new Fixture();
            stock.authorized().params("action", "buy", "id", "1", "quantity", "21").post();
            equal(409, stock.status);
            check(!stock.session.containsKey("orderDraft"), "unavailable item created draft");
            Fixture missing = new Fixture();
            missing.dao.missing = true;
            missing.authorized().params("action", "buy", "id", "1", "quantity", "1").post();
            equal(404, missing.status);
        });
        run("cart checkout replaces matching buy now draft", () -> {
            Fixture f = new Fixture();
            f.add(1, 2);
            f.authorized().params("action", "buy", "id", "1", "quantity", "2").post();
            Order.Draft direct = (Order.Draft) f.session.get("orderDraft");
            f.params("action", "checkout", "quantity_1", "2").values("selected_items", "1").post();
            Order.Draft cartDraft = (Order.Draft) f.session.get("orderDraft");
            check(!cartDraft.buyNow(), "cart checkout retained direct purchase flag");
            check(!direct.key().equals(cartDraft.key()), "different checkout mode reused order key");
        });
        run("JSON add returns count without redirect", () -> {
            Fixture f = new Fixture();
            f.requestHeaders.put("Accept", "application/json");
            f.authorized().params("action", "add", "id", "1", "quantity", "2").post();
            equal(200, f.status);
            equal(null, f.redirect);
            equal("{\"count\":2}", f.body.toString());
            equal("application/json;charset=UTF-8", f.contentType);
        });
        run("checkout validates empty/unknown/missing quantity", () -> {
            for (String selected : Arrays.asList(null, "99", "1")) {
                Fixture f = new Fixture();
                f.add(1, 2);
                f.authorized().params("action", "checkout");
                if (selected != null) f.values("selected_items", selected);
                f.post();
                equal(400, f.status);
                check(!f.session.containsKey("orderDraft"), "invalid request created checkout draft");
                equal(1, f.cart().size());
            }
        });
        run("checkout uses submitted quantity and deduplicates IDs", () -> {
            Fixture f = new Fixture();
            f.add(1, 2); f.add(2, 3);
            f.authorized().params("action", "checkout", "quantity_1", "7")
                    .values("selected_items", "1", "1").post();
            equal(302, f.status);
            Order.Draft draft = (Order.Draft) f.session.get("orderDraft");
            equal(1, draft.lines().size());
            equal(7, draft.lines().get(0).quantity());
            equal(2, f.cart().size());
            equal("checkout", f.redirect);
            f.post();
            equal(draft.key(), ((Order.Draft) f.session.get("orderDraft")).key());
        });
        run("checkout validates all before database write", () -> {
            Fixture f = new Fixture();
            f.add(1, 2); f.add(2, 3);
            f.authorized().params("action", "checkout", "quantity_1", "7", "quantity_2", "0")
                    .values("selected_items", "1", "2").post();
            equal(400, f.status);
            equal(2, f.cart().size());
            equal(2, f.cart().get(0).getQuantity());
        });
        run("checkout DB failure preserves cart and no success flash", () -> {
            Fixture f = new Fixture();
            f.add(1, 2);
            f.dao.fail = true;
            f.authorized().params("action", "checkout", "quantity_1", "7")
                    .values("selected_items", "1").post();
            equal(503, f.status);
            equal(1, f.cart().size());
            equal(2, f.cart().get(0).getQuantity());
            check(!f.session.containsKey("checkoutSuccess"), "failure showed success");
        });
        run("cart GET works without DB and snapshots session", () -> {
            Fixture f = new Fixture();
            f.add(1, 2);
            f.dao.fail = true;
            f.params("action", "cart").get();
            equal("/cart.jsp", f.forward);
            equal(2L, f.attrs.get("cartCount"));
            equal("no-store", f.headers.get("Cache-Control"));
            check(f.attrs.get("csrfToken") != null, "CSRF token missing");
            @SuppressWarnings("unchecked") List<Product> snapshot = (List<Product>) f.attrs.get("cart");
            snapshot.get(0).setQuantity(8);
            equal(2, f.cart().get(0).getQuantity());
        });
        run("new cart mutation invalidates pending confirmation", () -> {
            Fixture f = new Fixture();
            f.add(1, 2);
            f.authorized().params("action", "checkout", "quantity_1", "2").values("selected_items", "1").post();
            check(f.session.containsKey("orderDraft"), "draft missing");
            f.authorized().params("action", "update", "id", "1", "quantity", "1").post();
            check(!f.session.containsKey("orderDraft"), "stale draft retained");
        });
        run("delivery normalizes telephone and rejects missing address", () -> {
            Order.Delivery address = new Order.Delivery(" An ", "+84 912345678", " Hà Nội ");
            equal("+84912345678", address.phone());
            equal("An", address.recipient());
            expect(IllegalArgumentException.class, () -> new Order.Delivery("An", "0912345678", " "));
            expect(IllegalArgumentException.class, () -> new Order.Delivery("An", "bad", "Hà Nội"));
        });
        run("order filters enforce opening and current date boundaries", () -> {
            java.time.LocalDate first = java.time.LocalDate.of(2026, 1, 1);
            java.time.LocalDate today = Order.today();
            new Order.Filter(null, first, today, "");
            expect(IllegalArgumentException.class, () -> new Order.Filter(null, first.minusDays(1), null, ""));
            expect(IllegalArgumentException.class, () -> new Order.Filter(null, null, first.minusDays(1), ""));
            expect(IllegalArgumentException.class, () -> new Order.Filter(null, today.plusDays(1), null, ""));
            expect(IllegalArgumentException.class, () -> new Order.Filter(null, null, today.plusDays(1), ""));
            expect(IllegalArgumentException.class, () -> new Order.Filter(null, today, first.minusDays(1), ""));
        });
        run("delivery estimate uses Vietnam placement date across year boundary", () -> {
            Order order = new Order(1, "Buyer", "0912345678", "Address", Order.Status.PENDING, 1000,
                    java.sql.Timestamp.from(java.time.Instant.parse("2026-12-31T20:00:00Z")), List.of());
            equal(java.time.LocalDate.of(2027, 1, 4), order.estimatedFrom());
            equal(java.time.LocalDate.of(2027, 1, 6), order.estimatedTo());
            check(order.receivedAt() == null, "legacy order invented a receipt timestamp");
        });
        run("delivery status allows cancellation only before shipping", () -> {
            check(Order.Status.CONFIRMED.next().contains(Order.Status.CANCELLED), "confirmed cancellation missing");
            check(!Order.Status.SHIPPING.next().contains(Order.Status.CANCELLED), "shipped order cancellable");
            check(Order.Status.COMPLETED.next().isEmpty() && Order.Status.CANCELLED.next().isEmpty()
                    && Order.Status.RETURNED.next().isEmpty(), "terminal state changed");
        });
        run("catalog and detail route with valid attributes", () -> {
            Fixture catalog = new Fixture();
            catalog.get();
            equal("/product_list.jsp", catalog.forward);
            equal(1, catalog.dao.topReads);
            Fixture detail = new Fixture();
            detail.params("id", "1").get();
            equal("/product_detail.jsp", detail.forward);
            check(detail.attrs.get("product") != null, "detail product absent");
            equal(0, detail.dao.topReads);
        });
        run("filter validation and no unnecessary top query", () -> {
            Fixture f = new Fixture();
            f.params("brand_filter", " JBL ", "sort_order", "asc").get();
            equal("JBL", f.attrs.get("currentBrandFilter"));
            equal(0, f.dao.topReads);
            equal(3, ((List<?>) f.attrs.get("heroProducts")).size());
            Fixture invalid = new Fixture();
            invalid.params("sort_order", "price; DROP TABLE products").get();
            equal(400, invalid.status);
            Fixture longFilter = new Fixture();
            longFilter.params("search_keyword", "x".repeat(256)).get();
            equal(400, longFilter.status);
        });
        run("DB read failures return 503", () -> {
            Fixture f = new Fixture();
            f.dao.fail = true;
            f.get();
            equal(503, f.status);
            check(f.forward == null, "failed DB read rendered empty catalog");
        });
        run("transaction reserves stock and commits all updates", () -> {
            Jdbc jdbc = new Jdbc();
            jdbc.place(Arrays.asList(item(1, 2), item(2, 3)));
            equal(1, jdbc.commits); equal(0, jdbc.rollbacks);
            equal(2, jdbc.reservations.size());
            equal(2, jdbc.reservations.get(0).get(1));
            equal(1, jdbc.reservations.get(0).get(2));
            equal(15000000L, jdbc.total);
            check(jdbc.transaction, "autocommit was not disabled");
            check(jdbc.statementClosedAtCommit, "commit happened before statement close");
            check(jdbc.connectionClosed && jdbc.statementClosed, "JDBC resource leak");
        });
        run("statement close failure rolls back before commit", () -> {
            Jdbc jdbc = new Jdbc();
            jdbc.failStatementClose = true;
            expect(SQLException.class, () -> jdbc.place(Arrays.asList(item(1, 2))));
            equal(0, jdbc.commits); equal(1, jdbc.rollbacks);
            check(jdbc.statementClosed && jdbc.connectionClosed, "close failure leaked connection");
        });
        run("checkout locks rows by ID without reordering caller list", () -> {
            Jdbc jdbc = new Jdbc();
            List<Product> selected = new ArrayList<>(Arrays.asList(item(3, 4), item(1, 2), item(2, 3)));
            jdbc.place(selected);
            equal(1, jdbc.reservations.get(0).get(2));
            equal(2, jdbc.reservations.get(1).get(2));
            equal(3, jdbc.reservations.get(2).get(2));
            equal(3, selected.get(0).getId());
            equal(1, jdbc.commits);
        });
        run("connection close failure preserves successful commit", () -> {
            Jdbc jdbc = new Jdbc();
            jdbc.failConnectionClose = true;
            jdbc.place(Arrays.asList(item(1, 2)));
            equal(1, jdbc.commits); equal(0, jdbc.rollbacks);
            check(jdbc.statementClosedAtCommit, "commit happened before statement close");
            check(jdbc.connectionClosed, "connection close was not attempted");
        });
        run("transaction rolls back partial SQL failure", () -> {
            Jdbc jdbc = new Jdbc();
            jdbc.failAt = 4;
            expect(SQLException.class, () -> jdbc.place(Arrays.asList(item(1, 2), item(2, 3))));
            equal(0, jdbc.commits); equal(1, jdbc.rollbacks);
            check(jdbc.connectionClosed && jdbc.statementClosed, "failed transaction resource leak");
        });
        run("zero affected row rolls back (missing or overflow product)", () -> {
            Jdbc jdbc = new Jdbc();
            jdbc.zeroAt = 4;
            expect(SQLException.class, () -> jdbc.place(Arrays.asList(item(1, 2), item(2, 3))));
            equal(0, jdbc.commits); equal(1, jdbc.rollbacks);
        });
        run("commit failure rolls back", () -> {
            Jdbc jdbc = new Jdbc();
            jdbc.failCommit = true;
            expect(SQLException.class, () -> jdbc.place(Arrays.asList(item(1, 2))));
            equal(1, jdbc.rollbacks);
        });
        run("invalid transaction item rejects draft before DB write", () -> {
            Jdbc jdbc = new Jdbc();
            Product catalogOnly = product(2);
            expect(IllegalArgumentException.class,
                    () -> jdbc.place(Arrays.asList(item(1, 2), catalogOnly)));
            equal(0, jdbc.opens);
        });
        run("empty transaction rejected before opening connection", () -> {
            Jdbc jdbc = new Jdbc();
            expect(IllegalArgumentException.class, () -> jdbc.place(new ArrayList<>()));
            equal(0, jdbc.opens);
        });
        run("SQL filter values remain bound parameters", () -> {
            Jdbc jdbc = new Jdbc();
            String attack = "' OR 1=1 --";
            jdbc.dao().getProducts(attack, "Loa Kéo", "A&B", "asc");
            check(!jdbc.sql.contains(attack), "user input interpolated in SQL");
            check(jdbc.sql.replace(" ", "").endsWith("ORDERBYFLOOR(price*(100-discount_percent)/100)ASC,idASC"), "effective price sort missing or unstable");
            equal("Loa Kéo", jdbc.bindings.get(1));
            equal(attack, jdbc.bindings.get(2));
            equal("%A&B%", jdbc.bindings.get(3));
            check(jdbc.connectionClosed && jdbc.statementClosed && jdbc.resultClosed, "read resource leak");
        });
        run("model quantity setter enforces limits atomically", () -> {
            Product item = item(1, 3);
            expect(IllegalArgumentException.class, () -> item.setQuantity(0));
            expect(IllegalArgumentException.class, () -> item.setQuantity(Product.MAX_QUANTITY + 1));
            equal(3, item.getQuantity());
        });
        run("promotion prices use integer VND and preserve original price in cart", () -> {
            Product promoted = new Product(42, "Promotion", "Brand", "Category", 1001, "", "", 0);
            promoted.setDiscountPercent(15);
            equal(1001, promoted.getOriginalPrice());
            equal(850, promoted.getPrice());
            Product copy = new Product(promoted, 2);
            equal(15, copy.getDiscountPercent());
            equal(850, copy.getPrice());
            equal(1001, copy.getOriginalPrice());
            equal(1825361099, Product.discountedPrice(Integer.MAX_VALUE, 15));
            equal(1001, Product.discountedPrice(1001, 0));
            equal(0, Product.discountedPrice(1001, 100));
            expect(IllegalArgumentException.class, () -> promoted.setDiscountPercent(-1));
            expect(IllegalArgumentException.class, () -> promoted.setDiscountPercent(101));
            equal(15, promoted.getDiscountPercent());
        });
        run("checkout savings preserve original prices quantities and integer rounding", () -> {
            Order.Draft draft = new Order.Draft(List.of(
                    new Order.Line(1, "Discounted", Product.discountedPrice(1001, 15), 3, 1001),
                    new Order.Line(2, "Regular", 2000, 2),
                    new Order.Line(3, "Free", 0, 1, 99)));
            equal(7102L, draft.originalTotal());
            equal(6550L, draft.total());
            equal(552L, draft.savings());
            Order.Draft large = new Order.Draft(List.of(new Order.Line(4, "Large", 1000000000, 999, 2000000000)));
            equal(1998000000000L, large.originalTotal());
            equal(999000000000L, large.savings());
            expect(IllegalArgumentException.class, () -> new Order.Draft(List.of(new Order.Line(5, "Invalid", 101, 1, 100))));
        });
        run("order transaction snapshots effective promotional price", () -> {
            Jdbc jdbc = new Jdbc();
            jdbc.discount = 15;
            Product promoted = item(1, 2);
            promoted.setDiscountPercent(15);
            jdbc.place(List.of(promoted));
            equal(5100000L, jdbc.total);
            equal(1, jdbc.commits);
            equal(0, jdbc.rollbacks);
        });
        run("changed promotion rolls back stale order price", () -> {
            Jdbc jdbc = new Jdbc();
            jdbc.discount = 15;
            expect(OrderDAO.Conflict.class, () -> jdbc.place(List.of(item(1, 2))));
            equal(0, jdbc.commits);
            equal(1, jdbc.rollbacks);
            equal(0, jdbc.reservations.size());
        });
        run("HTML/query encoding and local image allowlist", () -> {
            equal("&lt;script&gt;&quot;&#39;&amp;", Web.html("<script>\"'&"));
            equal("", Web.html(null));
            equal("A%26B%3D%22%3C", Web.query("A&B=\"<"));
            equal("images/anh1.jpg", Web.image("images/anh1.jpg"));
            for (String image : Arrays.asList(null, "javascript:alert(1)", "https://example.com/x.jpg",
                    "images/../x.jpg", "images/x.jpg\" onerror=\"alert(1)")) {
                equal("images/placeholder.svg", Web.image(image));
            }
        });
        System.out.println("RESULT: " + passed + " PASS, " + failed + " FAIL");
        if (failed != 0) throw new AssertionError("Regression suite failed");
    }

    private static Product product(int id) {
        return new Product(id, "Loa " + id, "JBL", "Loa Bluetooth", 3000000, "30W", "images/anh1.jpg", 10);
    }
    private static Product item(int id, int quantity) { return new Product(product(id), quantity); }
    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
    private static void equal(Object expected, Object actual) {
        if (!java.util.Objects.equals(expected, actual)) {
            throw new AssertionError("Expected " + expected + ", got " + actual);
        }
    }
    private interface Checked { void run() throws Exception; }
    private static void expect(Class<? extends Throwable> type, Checked action) throws Exception {
        try { action.run(); } catch (Throwable error) {
            if (type.isInstance(error)) return;
            throw new AssertionError("Unexpected exception " + error.getClass().getName(), error);
        }
        throw new AssertionError("Expected " + type.getName());
    }
    private static void run(String name, Checked test) {
        try { test.run(); passed++; System.out.println("PASS " + name); }
        catch (Throwable failure) { failed++; System.out.println("FAIL " + name); failure.printStackTrace(System.out); }
    }
    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive() || type == void.class) return null;
        if (type == boolean.class) return false;
        if (type == long.class) return 0L;
        if (type == double.class) return 0D;
        if (type == float.class) return 0F;
        if (type == short.class) return (short) 0;
        if (type == byte.class) return (byte) 0;
        if (type == char.class) return '\0';
        return 0;
    }
    private static <T> T proxy(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler));
    }

    private static final class FakeDAO extends ProductDAO {
        boolean missing, fail;
        int lookups, topReads;
        @Override public Product getProductById(int id) throws SQLException {
            lookups++;
            if (fail) throw new SQLException("simulated read failure");
            return missing ? null : product(id);
        }
        @Override public List<Product> getProducts(String brand, String category, String search, String sort) throws SQLException {
            if (fail) throw new SQLException("simulated read failure");
            return Arrays.asList(product(1));
        }
        @Override public List<Product> getTopSellingProducts(int limit) { topReads++; return Arrays.asList(product(1)); }
        @Override public List<Product> getFeaturedSpeakers() { return Arrays.asList(product(1), product(3), product(4)); }
        @Override public CatalogPage catalogPage(CatalogFilter filter, int page) throws SQLException {
            return new CatalogPage(getProducts(filter.brand(),filter.category(),filter.search(),filter.sort()),
                    1,1,1,List.of("JBL"),List.of("Loa Bluetooth"));
        }
        @Override public List<Product> related(Product item) { return List.of(); }

    }

    private static final class Fixture {
        final Map<String, Object> session = new HashMap<>(), attrs = new HashMap<>();
        final Map<String, String[]> parameters = new HashMap<>();
        final Map<String, String> headers = new HashMap<>();
        final Map<String, String> requestHeaders = new HashMap<>();
        final StringWriter body = new StringWriter();
        final FakeDAO dao = new FakeDAO();
        final ProductServlet servlet = new ProductServlet();
        final HttpServletRequest request;
        final HttpServletResponse response;
        int status = 200;
        String redirect, forward, contentType;

        Fixture() throws Exception {
            Field field = ProductServlet.class.getDeclaredField("productDAO");
            field.setAccessible(true); field.set(servlet, dao);
            HttpSession httpSession = proxy(HttpSession.class, (p, method, args) -> {
                switch (method.getName()) {
                    case "getAttribute": return session.get(args[0]);
                    case "setAttribute": session.put((String) args[0], args[1]); return null;
                    case "removeAttribute": session.remove(args[0]); return null;
                    default: return defaultValue(method.getReturnType());
                }
            });
            request = proxy(HttpServletRequest.class, (p, method, args) -> {
                switch (method.getName()) {
                    case "getSession": return httpSession;
                    case "getHeader": return requestHeaders.get(args[0]);
                    case "getParameter":
                        String[] values = parameters.get(args[0]); return values == null ? null : values[0];
                    case "getParameterValues": return parameters.get(args[0]);
                    case "getAttribute": return attrs.get(args[0]);
                    case "setAttribute": attrs.put((String) args[0], args[1]); return null;
                    case "getRequestDispatcher":
                        String path = (String) args[0];
                        return proxy(RequestDispatcher.class, (d, operation, arguments) -> {
                            if ("forward".equals(operation.getName())) forward = path;
                            return null;
                        });
                    default: return defaultValue(method.getReturnType());
                }
            });
            response = proxy(HttpServletResponse.class, (p, method, args) -> {
                switch (method.getName()) {
                    case "sendError": status = (Integer) args[0]; return null;
                    case "sendRedirect": status = 302; redirect = (String) args[0]; return null;
                    case "setHeader": headers.put((String) args[0], (String) args[1]); return null;
                    case "setContentType": contentType = (String) args[0]; return null;
                    case "getWriter": return new PrintWriter(body);
                    default: return defaultValue(method.getReturnType());
                }
            });
        }
        Fixture params(String... pairs) {
            for (int i = 0; i < pairs.length; i += 2) values(pairs[i], pairs[i + 1]);
            return this;
        }
        Fixture values(String key, String... values) { parameters.put(key, values); return this; }
        Fixture authorized() { session.put("csrfToken", TOKEN); return params("csrfToken", TOKEN); }
        @SuppressWarnings("unchecked") List<Product> cart() {
            return (List<Product>) session.computeIfAbsent("cart", key -> new ArrayList<Product>());
        }
        void add(int id, int quantity) { cart().add(item(id, quantity)); }
        void get() throws Exception { servlet.doGet(request, response); }
        void post() throws Exception { servlet.doPost(request, response); }
    }

    private static final class Jdbc {
        int opens, commits, rollbacks, executeCount, failAt, zeroAt, discount;
        boolean transaction, connectionClosed, statementClosed, resultClosed, failCommit;
        boolean failStatementClose, failConnectionClose, statementClosedAtCommit;
        String sql;
        final Map<Integer, Object> bindings = new LinkedHashMap<>();
        final List<Map<Integer, Object>> reservations = new ArrayList<>();
        int openStatements;
        long total;

        OrderDAO dao() {
            return new OrderDAO() {
                @Override protected Connection openConnection() {
                    opens++;
                    return connection();
                }
            };
        }
        void place(List<Product> products) throws Exception {
            List<Order.Line> lines = new ArrayList<>();
            for (Product product : products)
                lines.add(new Order.Line(product.getId(), product.getName(), product.getPrice(), product.getQuantity()));
            long id = dao().place(1, new Order.Draft(lines), new Order.Delivery("Buyer", "0912345678", "Street 1"));
            equal(9L, id);
        }
        Connection connection() {
            return proxy(Connection.class, (p, method, args) -> {
                switch (method.getName()) {
                    case "setAutoCommit": transaction = !((Boolean) args[0]); return null;
                    case "prepareStatement":
                        sql = (String) args[0];
                        openStatements++;
                        return statement(sql);
                    case "commit":
                        statementClosedAtCommit = openStatements == 0;
                        if (failCommit) throw new SQLException("simulated commit failure");
                        commits++;
                        return null;
                    case "rollback": rollbacks++; return null;
                    case "close":
                        connectionClosed = true;
                        if (failConnectionClose) throw new SQLException("simulated connection close failure");
                        return null;
                    default: return defaultValue(method.getReturnType());
                }
            });
        }
        ResultSet result(boolean hasRow) {
            return proxy(ResultSet.class, new InvocationHandler() {
                boolean unread = hasRow;
                public Object invoke(Object r, java.lang.reflect.Method method, Object[] args) {
                    switch (method.getName()) {
                        case "next":
                            boolean next = unread;
                            unread = false;
                            return next;
                        case "getBoolean": return true;
                        case "getInt":
                            if ("stock".equals(args[0])) return 20;
                            if ("discount_percent".equals(args[0])) return discount;
                            return 3000000;
                        case "getLong": return 9L;
                        case "getString": return "Product";
                        case "close": resultClosed = true; return null;
                        default: return defaultValue(method.getReturnType());
                    }
                }
            });
        }
        PreparedStatement statement(String statementSql) {
            Map<Integer, Object> values = new LinkedHashMap<>();
            return proxy(PreparedStatement.class, (p, method, args) -> {
                switch (method.getName()) {
                    case "setInt": case "setLong": case "setString":
                        values.put((Integer) args[0], args[1]);
                        bindings.put((Integer) args[0], args[1]);
                        return null;
                    case "executeUpdate":
                        executeCount++;
                        if (statementSql.startsWith("UPDATE products")) reservations.add(new LinkedHashMap<>(values));
                        if (statementSql.startsWith("UPDATE orders SET total")) total = (Long) values.get(1);
                        if (executeCount == failAt) throw new SQLException("simulated update failure");
                        return executeCount == zeroAt ? 0 : 1;
                    case "getGeneratedKeys": return result(true);
                    case "executeQuery": return result(statementSql.endsWith("FOR UPDATE"));
                    case "close":
                        openStatements--;
                        statementClosed = true;
                        if (failStatementClose) throw new SQLException("simulated statement close failure");
                        return null;
                    default: return defaultValue(method.getReturnType());
                }
            });
        }
    }
}
