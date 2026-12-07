package model;

import java.sql.*;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

/** Integration test. DB_URL must target the disposable loopback database. */
public final class CartPersistenceIT {
    public static void main(String[] args) throws Exception {
        ProductDAO products = new ProductDAO();
        CartDAO carts = new CartDAO();
        try (Connection db = products.openConnection()) {
            String url = db.getMetaData().getURL();
            if (!url.startsWith("jdbc:mysql://127.0.0.1:13316/webloa_redesign_verify")
                    || !"webloa_redesign_verify".equals(db.getCatalog())) throw new IllegalStateException("Requires test database");
            String email = UUID.randomUUID() + "@example.test";
            int customer;
            try (PreparedStatement create = db.prepareStatement(
                    "INSERT INTO accounts(email,display_name,role,password_hash) VALUES(?,'Cart tests','CUSTOMER','disabled')",
                    Statement.RETURN_GENERATED_KEYS)) {
                create.setString(1,email);
                create.executeUpdate();
                try (ResultSet id = create.getGeneratedKeys()) { id.next(); customer = id.getInt(1); }
            }
            try {
                Product one = products.getProductById(1);
                List<Product> guest = List.of(new Product(one, 5));
                String key = UUID.randomUUID().toString();
                require(carts.merge(customer, guest, key).get(0).getQuantity() == 5, "first merge");
                require(carts.merge(customer, guest, key).get(0).getQuantity() == 5, "idempotent retry");
                List<Product> original = carts.load(customer);
                ExecutorService pool = Executors.newFixedThreadPool(2);
                try {
                    CountDownLatch start = new CountDownLatch(1);
                    Callable<Boolean> update1 = () -> { start.await(); return carts.replace(customer,original,List.of(new Product(one,7))); };
                    Callable<Boolean> update2 = () -> { start.await(); return carts.replace(customer,original,List.of(new Product(one,8))); };
                    Future<Boolean> a = pool.submit(update1), b = pool.submit(update2);
                    start.countDown();
                    require(a.get(15,TimeUnit.SECONDS) != b.get(15,TimeUnit.SECONDS), "one concurrent update succeeds");
                } finally { pool.shutdownNow(); }
                int before = carts.load(customer).get(0).getQuantity();
                Product missing = new Product(Integer.MAX_VALUE,"Missing","","",1,"","",0);
                try {
                    carts.replace(customer,List.of(new Product(missing,1)));
                    throw new AssertionError("missing foreign key accepted");
                } catch (SQLException expected) {
                    if (!"23000".equals(expected.getSQLState())) throw expected;
                    require(carts.load(customer).get(0).getQuantity() == before, "partial replace rolled back");
                }
                List<Product> capped = carts.merge(customer,List.of(new Product(one,999)),UUID.randomUUID().toString());
                require(capped.get(0).getQuantity() == Product.MAX_QUANTITY, "quantity capped");
            } finally {
                try (PreparedStatement remove = db.prepareStatement("DELETE FROM accounts WHERE id=? AND email=?")) {
                    remove.setInt(1,customer);
                    remove.setString(2,email);
                    remove.executeUpdate();
                }
            }
        }
    }
    private static void require(boolean ok, String description) {
        if (!ok) throw new AssertionError(description);
        System.out.println("PASS " + description);
    }
}
