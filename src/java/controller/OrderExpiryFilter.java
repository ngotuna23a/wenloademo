package controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;
import java.util.logging.Logger;
import javax.servlet.*;
import javax.servlet.annotation.WebFilter;
import model.OrderDAO;
import util.RuntimeMode;

/** Runs overdue-order cleanup only during actual traffic in serverless mode. */
@WebFilter(urlPatterns={"/products","/checkout","/checkout/*","/orders","/admin/*","/notifications","/support"})
public final class OrderExpiryFilter implements Filter {
    @FunctionalInterface interface Cleanup { void run() throws SQLException; }
    private final BooleanSupplier enabled;
    private final LongSupplier clock;
    private final Cleanup cleanup;
    private final AtomicBoolean running=new AtomicBoolean();
    private volatile long next;
    public OrderExpiryFilter() { this(RuntimeMode::serverless,System::currentTimeMillis,()->new OrderDAO().expireUnpaid()); }
    OrderExpiryFilter(BooleanSupplier enabled,LongSupplier clock,Cleanup cleanup) { this.enabled=enabled;this.clock=clock;this.cleanup=cleanup; }
    @Override public void init(FilterConfig config) { }
    @Override public void destroy() { }
    @Override public void doFilter(ServletRequest request,ServletResponse response,FilterChain chain) throws IOException,ServletException {
        long now=clock.getAsLong();
        if(enabled.getAsBoolean() && now>=next && running.compareAndSet(false,true)) {
            try {
                if(now>=next) { next=now+60000;cleanup.run(); }
            } catch(SQLException | RuntimeException failure) {
                Logger.getLogger(OrderExpiryFilter.class.getName()).warning("Could not process overdue orders during request.");
            } finally { running.set(false); }
        }
        chain.doFilter(request,response);
    }
}
