package controller;

import java.sql.SQLException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;
import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;
import model.OrderDAO;

@WebListener
public final class OrderMaintenance implements ServletContextListener {
    private ScheduledExecutorService worker;

    @Override public void contextInitialized(ServletContextEvent event) {
        if (util.RuntimeMode.serverless()) return;
        worker = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "shop-unpaid-orders");
            thread.setDaemon(true);
            return thread;
        });
        worker.scheduleWithFixedDelay(() -> {
            try { new OrderDAO().expireUnpaid(); }
            catch (SQLException | RuntimeException failure) {
                Logger.getLogger(OrderMaintenance.class.getName()).warning("Could not process expired bank orders. Will retry next minute.");
            }
        }, 15, 60, TimeUnit.SECONDS);
    }

    @Override public void contextDestroyed(ServletContextEvent event) {
        if (worker == null) return;
        worker.shutdownNow();
        try { worker.awaitTermination(15, TimeUnit.SECONDS); }
        catch (InterruptedException interrupted) { Thread.currentThread().interrupt(); }
    }
}
