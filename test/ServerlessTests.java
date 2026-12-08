package controller;

import java.sql.SQLException;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

public final class ServerlessTests {
    private static int checks;
    private static void check(boolean value) { if(!value) throw new AssertionError("Serverless check "+checks);checks++; }
    public static void main(String[] args) throws Exception {
        AtomicBoolean enabled=new AtomicBoolean(false);
        AtomicLong time=new AtomicLong(100000);
        AtomicInteger calls=new AtomicInteger(),chains=new AtomicInteger();
        var filter=new OrderExpiryFilter(enabled::get,time::get,()->calls.incrementAndGet());
        filter.doFilter(null,null,(request,response)->chains.incrementAndGet());
        check(calls.get()==0 && chains.get()==1);
        enabled.set(true);
        filter.doFilter(null,null,(request,response)->chains.incrementAndGet());
        check(calls.get()==1 && chains.get()==2);
        time.addAndGet(59000);
        filter.doFilter(null,null,(request,response)->chains.incrementAndGet());check(calls.get()==1);
        time.addAndGet(1000);
        filter.doFilter(null,null,(request,response)->chains.incrementAndGet());check(calls.get()==2);
        time.addAndGet(1000000);check(calls.get()==2); // Time alone never performs work.
        filter.doFilter(null,null,(request,response)->chains.incrementAndGet());check(calls.get()==3);
        var failing=new OrderExpiryFilter(()->true,time::get,()->{throw new SQLException("simulated");});
        failing.doFilter(null,null,(request,response)->chains.incrementAndGet());check(chains.get()==6);
        var started=new CountDownLatch(1);var release=new CountDownLatch(1);
        var once=new AtomicInteger();
        var concurrent=new OrderExpiryFilter(()->true,time::get,()->{
            once.incrementAndGet();started.countDown();
            try { if(!release.await(5,TimeUnit.SECONDS)) throw new AssertionError("test gate"); }
            catch(InterruptedException e) { Thread.currentThread().interrupt();throw new SQLException(e); }
        });
        var pool=Executors.newSingleThreadExecutor();
        try {
            var task=pool.submit(()->{concurrent.doFilter(null,null,(request,response)->{});return null;});
            check(started.await(5,TimeUnit.SECONDS));
            concurrent.doFilter(null,null,(request,response)->chains.incrementAndGet());
            check(once.get()==1 && chains.get()==7);
            release.countDown();task.get(5,TimeUnit.SECONDS);
        } finally {release.countDown();pool.shutdownNow();}
        if(!util.RuntimeMode.serverless()) throw new AssertionError("Run with SHOP_SERVERLESS=true");
        var listener=new OrderMaintenance();listener.contextInitialized(null);
        var field=OrderMaintenance.class.getDeclaredField("worker");field.setAccessible(true);
        check(field.get(listener)==null);listener.contextDestroyed(null);
        System.out.println("SERVERLESS_JAVA_PASS "+checks+" checks, no background worker, request expiry/concurrency/failure");
    }
}
