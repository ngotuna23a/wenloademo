package util;

import java.util.HashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/** Single-replica abuse guard. No worker, persistent identifier or forwarded-header trust. */
public final class ChatRateLimit {
    private record Window(long until, int count) { }
    private final Map<String,Window> windows = new HashMap<>();
    private final LongSupplier clock;
    public ChatRateLimit() { this(System::currentTimeMillis); }
    public ChatRateLimit(LongSupplier clock) { this.clock=clock; }
    public synchronized boolean allow(String session, String peer) {
        long now=clock.getAsLong();
        windows.entrySet().removeIf(e->e.getValue().until()<=now);
        String s="session:"+session, p="peer:"+peer;
        // A reverse proxy may share its peer address: use a looser aggregate ceiling.
        if(exhausted(s,12) || exhausted(p,120) || windows.size()+2>4096) return false;
        increment(s,now); increment(p,now); return true;
    }
    private boolean exhausted(String key,int max) { return windows.containsKey(key) && windows.get(key).count()>=max; }
    private void increment(String key,long now) {
        Window old=windows.get(key);
        windows.put(key,new Window(old==null ? now+60000 : old.until(),old==null ? 1 : old.count()+1));
    }
}
