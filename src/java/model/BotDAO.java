package model;

import java.sql.*;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.Semaphore;
import java.util.logging.Logger;

public final class BotDAO extends ProductDAO {
    private static final Logger LOG=Logger.getLogger(BotDAO.class.getName());
    private static final Semaphore SLOTS=new Semaphore(2);
    public static final int DAILY_LIMIT=30, CONVERSATION_LIMIT=10, LIFETIME_LIMIT=500;
    public enum Claim { SKIP, LOCAL, API, LIMIT }
    public boolean automatic(long id) throws SQLException {
        try(Connection c=openConnection(); PreparedStatement p=c.prepareStatement("SELECT bot_disabled FROM support_conversations WHERE id=?")) {
            p.setLong(1,id); try(ResultSet r=p.executeQuery()) { return r.next() && !r.getBoolean(1); }
        }
    }
    public void mode(long id, boolean automatic) throws SQLException {
        try(Connection c=openConnection()) {
            c.setAutoCommit(false);
            try {
                lock(c,id);
                try(PreparedStatement p=c.prepareStatement("UPDATE support_conversations SET bot_disabled=?,bot_revision=bot_revision+1,updated_at=CURRENT_TIMESTAMP WHERE id=?")) {
                    p.setBoolean(1,!automatic); p.setLong(2,id); p.executeUpdate();
                }
                insert(c,id,UUID.randomUUID().toString(),automatic ? "Đã bật trợ lý AI. Bạn có thể hỏi về sản phẩm và chính sách TUNA SHOP." : ShopBot.HUMAN);
                c.commit();
            } catch(SQLException | RuntimeException e) { c.rollback(); throw e; }
        }
    }
    private static boolean lock(Connection c,long id) throws SQLException {
        try(PreparedStatement p=c.prepareStatement("SELECT bot_disabled FROM support_conversations WHERE id=? FOR UPDATE")) {
            p.setLong(1,id); try(ResultSet r=p.executeQuery()) { if(!r.next()) throw new IllegalArgumentException(); return !r.getBoolean(1); }
        }
    }
    private static void insert(Connection c,long id,String key,String body) throws SQLException {
        try(PreparedStatement p=c.prepareStatement("INSERT INTO support_messages(conversation_id,request_key,sender_role,body) VALUES (?,?,'BOT',?) ON DUPLICATE KEY UPDATE id=id")) {
            p.setLong(1,id); p.setString(2,key); p.setString(3,body); p.executeUpdate();
        }
        try(PreparedStatement p=c.prepareStatement("UPDATE support_conversations SET updated_at=CURRENT_TIMESTAMP WHERE id=?")) { p.setLong(1,id); p.executeUpdate(); }
    }
    public Claim claim(long id,String key,boolean api) throws SQLException {
        try(Connection c=openConnection()) {
            c.setAutoCommit(false);
            try {
                boolean automatic=lock(c,id);
                try(PreparedStatement p=c.prepareStatement("INSERT IGNORE INTO support_bot_jobs(conversation_id,request_key,bot_revision) SELECT id,?,bot_revision FROM support_conversations WHERE id=?")) {
                    p.setString(1,key); p.setLong(2,id);
                    if(p.executeUpdate()==0) { c.rollback(); return Claim.SKIP; }
                }
                if(!automatic) { c.commit(); return Claim.SKIP; }
                Claim result=Claim.LOCAL;
                if(api) {
                    // Lock all-time budget first. Every instance uses the same order.
                    int total=counter(c,"1970-01-01");
                    String today=LocalDate.now(ZoneOffset.UTC).toString();
                    int daily=counter(c,today);
                    long count; boolean recent;
                    try(PreparedStatement p=c.prepareStatement("SELECT COUNT(*),COALESCE(MAX(created_at>CURRENT_TIMESTAMP-INTERVAL 5 SECOND OR (finished=FALSE AND created_at>CURRENT_TIMESTAMP-INTERVAL 30 SECOND)),FALSE) FROM support_bot_jobs WHERE conversation_id=? AND api_reserved=TRUE AND created_at>=?")) {
                        p.setLong(1,id); p.setString(2,today);
                        try(ResultSet r=p.executeQuery()) { r.next(); count=r.getLong(1); recent=r.getBoolean(2); }
                    }
                    if(total>=LIFETIME_LIMIT || daily>=DAILY_LIMIT || count>=CONVERSATION_LIMIT || recent) result=Claim.LIMIT;
                    else {
                        try(PreparedStatement p=c.prepareStatement("UPDATE support_bot_usage SET calls=calls+1 WHERE usage_day IN ('1970-01-01',?)")) { p.setString(1,today); p.executeUpdate(); }
                        try(PreparedStatement p=c.prepareStatement("UPDATE support_bot_jobs SET api_reserved=TRUE WHERE conversation_id=? AND request_key=?")) { p.setLong(1,id); p.setString(2,key); p.executeUpdate(); }
                        result=Claim.API;
                    }
                }
                c.commit(); return result;
            } catch(SQLException | RuntimeException e) { c.rollback(); throw e; }
        }
    }
    private static int counter(Connection c,String day) throws SQLException {
        // ON DUPLICATE takes an exclusive row lock immediately; INSERT IGNORE +
        // SELECT FOR UPDATE can deadlock when multiple requests upgrade shared locks.
        try(PreparedStatement p=c.prepareStatement("INSERT INTO support_bot_usage(usage_day) VALUES (?) ON DUPLICATE KEY UPDATE calls=calls")) { p.setString(1,day); p.executeUpdate(); }
        try(PreparedStatement p=c.prepareStatement("SELECT calls FROM support_bot_usage WHERE usage_day=? FOR UPDATE")) {
            p.setString(1,day); try(ResultSet r=p.executeQuery()) { r.next(); return r.getInt(1); }
        }
    }
    public void finish(long id,String key,String reply) throws SQLException {
        try(Connection c=openConnection()) {
            c.setAutoCommit(false);
            try {
                boolean automatic=lock(c,id), sameRevision=false;
                try(PreparedStatement p=c.prepareStatement("SELECT 1 FROM support_bot_jobs j JOIN support_conversations c ON c.id=j.conversation_id WHERE j.conversation_id=? AND j.request_key=? AND j.bot_revision=c.bot_revision")) {
                    p.setLong(1,id); p.setString(2,key); try(ResultSet r=p.executeQuery()) { sameRevision=r.next(); }
                }
                if(automatic && sameRevision) insert(c,id,UUID.nameUUIDFromBytes(("bot:"+key).getBytes(StandardCharsets.UTF_8)).toString(),reply);
                try(PreparedStatement p=c.prepareStatement("UPDATE support_bot_jobs SET finished=TRUE WHERE conversation_id=? AND request_key=?")) {
                    p.setLong(1,id); p.setString(2,key); p.executeUpdate();
                }
                c.commit();
            } catch(SQLException | RuntimeException e) { c.rollback(); throw e; }
        }
    }
    public List<Product> candidates(String question) throws SQLException {
        List<String> terms=ShopBot.terms(question);
        if(terms.isEmpty()) terms=List.of(ShopBot.normalize(question).contains("tai nghe") ? "tai nghe" : "loa");
        Integer min=ShopBot.budget(question,false), max=ShopBot.budget(question,true);
        String normalized=" "+ShopBot.normalize(question)+" ";
        boolean headphones=normalized.contains(" tai nghe "), speakers=normalized.contains(" loa ");
        String expression=String.join("+",Collections.nCopies(terms.size(),"(LOWER(CONCAT(products.name,' ',products.brand,' ',products.category,' ',COALESCE(content.specs,''),' ',COALESCE(content.description,''))) LIKE ?)"));
        String sql=CATALOG_SELECT.replace(" FROM products",", ("+expression+") AS bot_score FROM products")
                +" WHERE products.active=TRUE"+(headphones && !speakers ? " AND products.category='Tai Nghe'" : speakers && !headphones ? " AND products.category<>'Tai Nghe'" : "")
                +(min==null ? "" : " AND FLOOR(products.price*(100-products.discount_percent)/100)>=?")
                +(max==null ? "" : " AND FLOOR(products.price*(100-products.discount_percent)/100)<=?")
                +" HAVING bot_score>0 ORDER BY bot_score DESC,products.sales_count DESC,products.id DESC LIMIT 6";
        try(Connection c=openConnection();PreparedStatement p=c.prepareStatement(sql)) {
            for(int i=0;i<terms.size();i++) p.setString(i+1,"%"+terms.get(i)+"%");
            int next=terms.size()+1;
            if(min!=null) p.setInt(next++,min);
            if(max!=null) p.setInt(next,max);
            List<Product> found=new ArrayList<>();
            try(ResultSet r=p.executeQuery()) { while(r.next()) found.add(readProduct(r)); }
            return found;
        }
    }
    public void respond(long id,String key) throws SQLException {
        respond(id,key,(payload,allowed)->new ClaudeClient().choose(payload,allowed));
    }
    @FunctionalInterface interface Selector {
        List<Integer> choose(String payload,Set<Integer> allowed) throws java.io.IOException,InterruptedException;
    }
    // Package-private injection used by disposable tests, never configured through HTTP/env.
    void respond(long id,String key,Selector selector) throws SQLException {
        String body;
        try(Connection c=openConnection();PreparedStatement p=c.prepareStatement("SELECT body FROM support_messages WHERE conversation_id=? AND request_key=? AND sender_role='CUSTOMER'")) {
            p.setLong(1,id); p.setString(2,key); try(ResultSet r=p.executeQuery()) { if(!r.next()) return; body=r.getString(1); }
        }
        if(!automatic(id)) return;
        if(ShopBot.human(body)) {
            if(claim(id,key,false)!=Claim.SKIP) mode(id,false);
            return;
        }
        String local=ShopBot.local(body);
        List<Product> candidates=local==null ? candidates(body) : List.of();
        if(local==null && !ShopBot.relevant(body,candidates)) local=ShopBot.FALLBACK;
        boolean slot=local==null && SLOTS.tryAcquire();
        try {
            Claim claim=claim(id,key,local==null && slot);
            if(claim==Claim.SKIP) return;
            String reply=local;
            if(claim==Claim.LIMIT) reply="Trợ lý đã đạt hạn mức hoặc bạn đang gửi quá nhanh. Vui lòng thử lại sau hoặc chọn Gặp nhân viên.";
            else if(reply==null && !slot) reply=ShopBot.FALLBACK;
            else if(claim==Claim.API) {
                try {
                    String payload=ClaudeClient.payload(ShopBot.catalogQuery(body,candidates),candidates);
                    Set<Integer> allowed=new HashSet<>(); candidates.forEach(p->allowed.add(p.getId()));
                    List<Product> fresh=new ArrayList<>();
                    for(int productId : selector.choose(payload,allowed)) {
                        if(!allowed.contains(productId) || fresh.size()>=2) throw new IllegalArgumentException("Untrusted product ID");
                        Product p=getProductById(productId); // Active catalog only, live prices and stock.
                        Integer min=ShopBot.budget(body,false),max=ShopBot.budget(body,true);
                        if(p!=null && (min==null || p.getPrice()>=min) && (max==null || p.getPrice()<=max)) fresh.add(p);
                    }
                    reply=ShopBot.answer(fresh,body);
                } catch(InterruptedException e) { Thread.currentThread().interrupt(); reply=ShopBot.FALLBACK; }
                catch(java.io.IOException | RuntimeException e) {
                    // Never log request, key, response body or customer data.
                    LOG.warning("Shop bot unavailable ("+(e instanceof ClaudeClient.ProviderException provider ? "HTTP "+provider.status : e.getClass().getSimpleName())+")"); reply=ShopBot.FALLBACK;
                }
            }
            finish(id,key,reply==null ? ShopBot.FALLBACK : reply);
        } finally { if(slot) SLOTS.release(); }
    }
}
