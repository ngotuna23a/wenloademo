package model;

import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

public final class ColdConnectionTests {
    public static void main(String[] args) throws Exception {
        var calls=new AtomicInteger();var delays=new ArrayList<Long>();
        ProductDAO.connect(()->{if(calls.incrementAndGet()<3)throw new SQLException("cold","08001");return null;},true,delays::add);
        if(calls.get()!=3 || !delays.equals(List.of(1000L,2000L))) throw new AssertionError("cold readiness retry");
        for(String state:Arrays.asList("28000",null)) {
            calls.set(0);
            try { ProductDAO.connect(()->{calls.incrementAndGet();throw new SQLException("not connection readiness",state);},true,delays::add);throw new AssertionError("missing failure"); }
            catch(SQLException expected) { if(calls.get()!=1)throw new AssertionError("retried auth/non-transient failure"); }
        }
        for(boolean enabled:List.of(false,true)) {
            calls.set(0);
            try { ProductDAO.connect(()->{calls.incrementAndGet();throw new SQLException("unavailable","08S01");},enabled,delays::add);throw new AssertionError("missing failure"); }
            catch(SQLException expected) { if(calls.get()!=(enabled?3:1))throw new AssertionError("unbounded retries"); }
        }
        try { ProductDAO.connect(()->{throw new SQLException("cold","08001");},true,millis->{throw new InterruptedException();});throw new AssertionError("interrupt swallowed"); }
        catch(SQLException expected) { if(!Thread.interrupted())throw new AssertionError("interrupt flag lost"); }
        System.out.println("COLD_CONNECTION_PASS 6 checks, bounded open-only retry; no statement/transaction retry");
    }
}
