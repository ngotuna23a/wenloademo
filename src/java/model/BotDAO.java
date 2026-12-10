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
    public List<Product> cards(List<ChatDAO.Message> messages) throws SQLException {
        Set<Integer> ids=new LinkedHashSet<>();
        for(ChatDAO.Message message:messages) if(message.role().equals("BOT")) {
            var matcher=java.util.regex.Pattern.compile("\\[SP:([1-9][0-9]{0,9})\\]").matcher(message.body());
            while(matcher.find() && ids.size()<100) try { ids.add(Integer.parseInt(matcher.group(1))); } catch(NumberFormatException ignored) { }
        }
        if(ids.isEmpty()) return List.of();
        List<Product> products=new ArrayList<>();
        try(Connection c=openConnection();PreparedStatement p=c.prepareStatement(CATALOG_SELECT+" WHERE products.active=TRUE AND products.id IN ("+String.join(",",Collections.nCopies(ids.size(),"?"))+")")) {
            int index=1;for(int id:ids) p.setInt(index++,id);
            try(ResultSet r=p.executeQuery()) { while(r.next()) products.add(readProduct(r)); }
        }
        return products;
    }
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
                    try(PreparedStatement p=c.prepareStatement("SELECT COUNT(*),COALESCE(MAX(finished=FALSE AND created_at>CURRENT_TIMESTAMP-INTERVAL 30 SECOND),FALSE) FROM support_bot_jobs WHERE conversation_id=? AND api_reserved=TRUE AND created_at>=?")) {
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
        return candidates(BotConversation.resolve(question,null,List.of()));
    }
    public List<Product> candidates(BotConversation.Search search) throws SQLException {
        List<String> terms=ShopBot.terms(search.text());
        if(terms.isEmpty()) terms=List.of(search.family().equals("headphone") ? "tai nghe" : "loa");
        Integer min=search.min(),max=search.max();
        boolean headphones=search.family().equals("headphone"),speakers=search.family().equals("speaker");
        boolean portable=speakers && Set.of("outdoor","travel").contains(search.purpose());
        String expression=String.join("+",Collections.nCopies(terms.size(),"(LOWER(CONCAT(products.name,' ',products.brand,' ',products.category,' ',COALESCE(content.specs,''),' ',COALESCE(content.description,''))) LIKE ?)"));
        String sql=CATALOG_SELECT.replace(" FROM products",", ("+expression+") AS bot_score FROM products")
                +" WHERE products.active=TRUE"+(headphones && !speakers ? " AND products.category='Tai Nghe'" : speakers && !headphones ? " AND products.category<>'Tai Nghe'" : "")
                +(portable ? " AND products.category='Loa Bluetooth'" : "")
                +(!search.purpose().isEmpty() ? " AND products.stock>0" : "")
                +(search.exclude().isEmpty() ? "" : " AND products.id NOT IN ("+String.join(",",Collections.nCopies(search.exclude().size(),"?"))+")")
                +String.join("",Collections.nCopies(search.avoid().size()," AND (LOWER(products.brand)<>? AND ? NOT LIKE CONCAT(LOWER(products.brand),' %'))"))
                +(min==null ? "" : " AND FLOOR(products.price*(100-products.discount_percent)/100)>=?")
                +(max==null ? "" : " AND FLOOR(products.price*(100-products.discount_percent)/100)<=?")
                +" HAVING bot_score>0 ORDER BY bot_score DESC,products.sales_count DESC,products.id DESC LIMIT 6";
        try(Connection c=openConnection();PreparedStatement p=c.prepareStatement(sql)) {
            for(int i=0;i<terms.size();i++) p.setString(i+1,"%"+terms.get(i)+"%");
            // Excluded IDs occur before price placeholders in the WHERE clause.
            int next=terms.size()+1;
            for(int id:search.exclude()) p.setInt(next++,id);
            for(String brand:search.avoid()) {p.setString(next++,brand);p.setString(next++,brand);}
            if(min!=null) p.setInt(next++,min);
            if(max!=null) p.setInt(next,max);
            List<Product> found=new ArrayList<>();
            try(ResultSet r=p.executeQuery()) { while(r.next()) found.add(readProduct(r)); }
            return found;
        }
    }
    private record Context(BotConversation.Search search,List<Product> products,String supportTopic,String unresolved) { }
    private Context context(long conversation,long before) throws SQLException {
        List<ChatDAO.Message> messages=new ArrayList<>();
        try(Connection c=openConnection();PreparedStatement p=c.prepareStatement("SELECT id,sender_role,body FROM support_messages WHERE conversation_id=? AND id<? AND created_at>=CURRENT_TIMESTAMP-INTERVAL 30 MINUTE ORDER BY id DESC LIMIT 20")) {
            p.setLong(1,conversation);p.setLong(2,before);
            try(ResultSet r=p.executeQuery()) { while(r.next()) messages.add(new ChatDAO.Message(r.getLong(1),r.getString(2),r.getString(3),"")); }
        }
        Collections.reverse(messages);
        BotConversation.Search state=null,pending=null;
        String topic="";
        String unresolved="";
        List<Product> selected=List.of();
        for(ChatDAO.Message m:messages) {
            if(m.role().equals("ADMIN") || m.role().equals("BOT") && (m.body().equals(ShopBot.HUMAN) || m.body().startsWith("Đã bật trợ lý AI."))) {
                state=null;pending=null;selected=List.of();topic="";unresolved="";
            } else if(m.role().equals("CUSTOMER") && ShopBot.guard(m.body())==null && !ShopBot.human(m.body())) {
                if(BotConversation.reset(m.body())) { state=null;pending=null;selected=List.of();topic="";unresolved=""; }
                ShopSupport.Reply support=ShopSupport.answerMany(m.body(),topic);
                if(support!=null && !BotIntent.mixed(m.body())) {
                    if(!support.topic().isEmpty()) { topic=support.topic(); state=null;pending=null;selected=List.of(); }
                } else if(ShopBot.local(m.body())==null || BotIntent.mixed(m.body())) {
                    pending=BotConversation.resolve(m.body(),state,selected);
                    if(pending.contextual() || !pending.family().isEmpty() || pending.min()!=null || pending.max()!=null) { state=pending;topic=""; }
                }
            } else if(m.role().equals("BOT")) {
                unresolved=BotConversation.unresolved(m.body()) ? m.body() : "";
                List<Product> products=new ArrayList<>();
                var matches=java.util.regex.Pattern.compile("\\[SP:([1-9][0-9]{0,9})\\]").matcher(m.body());
                while(matches.find() && products.size()<2) {
                    try {
                        Product product=getProductById(Integer.parseInt(matches.group(1)));
                        if(product!=null && products.stream().noneMatch(p->p.getId()==product.getId())) products.add(product);
                    } catch(NumberFormatException invalid) { /* Ignore invalid/old markers. */ }
                }
                if(!products.isEmpty()) {
                    selected=products;
                    topic="";
                    state=BotConversation.confirmed(pending!=null ? pending : state!=null ? state : BotConversation.resolve("",null,List.of()),selected);
                } else {
                    String inferred=ShopSupport.topicFromReply(m.body());
                    if(!inferred.isEmpty()) {topic=inferred;state=null;selected=List.of();}
                }
                pending=null;
            }
        }
        return new Context(state,selected,topic,unresolved);
    }
    public void respond(long id,String key) throws SQLException {
        respondSmart(id,key,(payload,allowed)->new ClaudeClient().understand(payload,allowed));
    }
    @FunctionalInterface interface Selector {
        List<Integer> choose(String payload,Set<Integer> allowed) throws java.io.IOException,InterruptedException;
    }
    // Package-private injection used by disposable tests, never configured through HTTP/env.
    void respond(long id,String key,Selector selector) throws SQLException {
        respondSmart(id,key,(payload,allowed)->BotIntent.Decision.products(selector.choose(payload,allowed)));
    }
    @FunctionalInterface interface Planner {
        BotIntent.Decision understand(String payload,Set<Integer> allowed) throws java.io.IOException,InterruptedException;
    }
    void respondSmart(long id,String key,Planner planner) throws SQLException {
        String body;long messageId;
        try(Connection c=openConnection();PreparedStatement p=c.prepareStatement("SELECT body,id FROM support_messages WHERE conversation_id=? AND request_key=? AND sender_role='CUSTOMER'")) {
            p.setLong(1,id); p.setString(2,key); try(ResultSet r=p.executeQuery()) { if(!r.next()) return; body=r.getString(1);messageId=r.getLong(2); }
        }
        if(!automatic(id)) return;
        if(ShopBot.human(body)) {
            if(claim(id,key,false)!=Claim.SKIP) mode(id,false);
            return;
        }
        String local=ShopBot.local(body);
        boolean mixed=BotIntent.mixed(body);
        if(mixed) local=null;
        Context context=local==null ? context(id,messageId) : new Context(null,List.of(),"","");
        if(local==null) {
            ShopSupport.Reply support=ShopSupport.answerMany(body,context.supportTopic());
            if(support!=null && !mixed) local=support.body();
        }
        BotConversation.Search search=BotConversation.resolve(body,context.search(),context.products());
        List<Product> candidates=local==null ? search.focus().isEmpty() ? candidates(search) : context.products().stream().filter(p->search.focus().contains(p.getId())).toList() : List.of();
        boolean semantic=BotIntent.eligible(body,context.search()!=null || !context.supportTopic().isEmpty());
        if(local==null && context.products().isEmpty() && search.family().isEmpty() && BotConversation.detail(body)
                && !ShopBot.relevant(body,candidates)) local=BotConversation.clarify(body,search);
        if(local==null && search.focus().size()>1 && ShopSupport.canonical(body).matches(".*\\b(?:mau nay|cai nay|con nay|no)\\b.*")) local=BotIntent.ask("model");
        if(local==null && !search.focus().isEmpty() && !mixed) local=BotConversation.reply(candidates,search);
        if(local==null && !(search.contextual() || ShopBot.relevant(search.text(),candidates)) && !semantic) local=BotConversation.clarify(body,search);
        if(local==null && context.search()==null && !search.family().isEmpty() && search.purpose().isEmpty()
                && search.min()==null && search.max()==null && ShopBot.terms(body).stream().allMatch(t->Set.of("loa","headphone","earbuds").contains(t)))
            local=BotConversation.clarify(body,search);
        if(local==null && candidates.isEmpty() && (!semantic || !search.family().isEmpty())) {
            local=BotConversation.reply(List.of(),search);
            if(mixed) {var policy=ShopSupport.answerMany(body,context.supportTopic());if(policy!=null) local+="\n\n"+policy.body();}
        }
        if(local!=null && BotConversation.unresolved(local)
                && (local.equals(context.unresolved()) || context.unresolved().equals(BotConversation.ESCALATE))) local=BotConversation.ESCALATE;
        boolean slot=local==null && SLOTS.tryAcquire();
        try {
            Claim claim=claim(id,key,local==null && slot);
            if(claim==Claim.SKIP) return;
            String reply=local;
            if(claim==Claim.LIMIT) reply=BotConversation.LIMIT;
            else if(reply==null && !slot) reply=BotConversation.BUSY;
            else if(claim==Claim.API) {
                try {
                    String typed="Family: "+search.family()+". Use case: "+search.purpose()
                            +(search.min()==null ? "" : ". Minimum VND "+search.min())+(search.max()==null ? "" : ". Maximum VND "+search.max())
                            +". Support topic: "+context.supportTopic()+". Preferences: "+search.preferences()+". Last suggested IDs: "+context.products().stream().map(Product::getId).toList();
                    String payload=ClaudeClient.intentPayload(BotIntent.minimize(body,candidates),typed,candidates,context.products());
                    Set<Integer> allowed=new HashSet<>(); candidates.forEach(p->allowed.add(p.getId()));
                    BotIntent.Decision decision=planner.understand(payload,allowed);
                    // Validate injected and provider results through the same closed schema.
                    String encoded="{\"product_ids\":"+decision.products()+",\"topics\":["+String.join(",",decision.topics().stream().map(util.Json::quote).toList())+"],\"detail\":"+util.Json.quote(decision.detail())+",\"ask\":"+util.Json.quote(decision.ask())+"}";
                    decision=BotIntent.parse(encoded,allowed);
                    List<Product> fresh=new ArrayList<>();
                    for(int productId : decision.products()) {
                        if(!allowed.contains(productId) || fresh.size()>=2) throw new IllegalArgumentException("Untrusted product ID");
                        Product p=getProductById(productId); // Active catalog only, live prices and stock.
                        Integer min=search.min(),max=search.max();
                        if(p!=null && BotConversation.accepts(p,search) && (min==null || p.getPrice()>=min) && (max==null || p.getPrice()<=max)
                                && (search.purpose().isEmpty() || p.getStock()>0)) fresh.add(p);
                    }
                    if(!decision.ask().equals("none")) reply=BotIntent.ask(decision.ask());
                    else {
                        List<String> answers=new ArrayList<>();
                        if(!fresh.isEmpty()) answers.add(decision.detail().equals("none") ? BotConversation.reply(fresh,search) : ShopBot.details(fresh,BotIntent.detailQuestion(decision.detail())));
                        for(String topic:decision.topics()) answers.add(ShopSupport.render(topic,body).body());
                        reply=answers.isEmpty() ? search.family().isEmpty() && !search.contextual() ? BotConversation.CLARIFY : BotConversation.reply(List.of(),search) : String.join("\n\n",answers);
                        // Message storage is bounded. Prefer a complete first answer to truncated facts/links.
                        if(reply.length()>2000) reply=answers.get(0)+"\n\nBạn hỏi tiếp từng phần còn lại để mình hướng dẫn rõ hơn nhé.";
                    }
                } catch(InterruptedException e) { Thread.currentThread().interrupt(); reply=ShopBot.FALLBACK; }
                catch(java.io.IOException | RuntimeException e) {
                    // Never log request, key, response body or customer data.
                    LOG.warning("Shop bot unavailable ("+(e instanceof ClaudeClient.ProviderException provider ? "HTTP "+provider.status : e.getClass().getSimpleName())+")"); reply=ShopBot.FALLBACK;
                }
            }
            if(reply!=null && !reply.equals(ShopBot.FALLBACK) && BotConversation.unresolved(reply) && reply.equals(context.unresolved())) reply=BotConversation.ESCALATE;
            finish(id,key,reply==null ? ShopBot.FALLBACK : reply);
        } finally { if(slot) SLOTS.release(); }
    }
}
