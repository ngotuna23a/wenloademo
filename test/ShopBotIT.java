package model;

import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;

/** Disposable JDBC test. No Anthropic credentials or paid API calls. */
public final class ShopBotIT {
    private static final List<Long> ids=new ArrayList<>();
    private static final String TODAY=LocalDate.now(ZoneOffset.UTC).toString();
    private static Connection db() throws Exception { return DriverManager.getConnection(System.getenv("DB_URL"),System.getenv("DB_USER"),System.getenv("DB_PASSWORD")); }
    private static void check(boolean ok,String note) { if(!ok) throw new AssertionError(note); }
    private static int usage(String day) throws Exception {
        try(var c=db();var p=c.prepareStatement("SELECT calls FROM support_bot_usage WHERE usage_day=?")) {p.setString(1,day);try(var r=p.executeQuery()){return r.next()?r.getInt(1):0;}}
    }
    private static void usage(String day,int value) throws Exception {
        try(var c=db();var p=c.prepareStatement("INSERT INTO support_bot_usage VALUES (?,?) ON DUPLICATE KEY UPDATE calls=VALUES(calls)")){p.setString(1,day);p.setInt(2,value);p.executeUpdate();}
    }
    private static long conversation() throws Exception {
        long id=new ChatDAO().send(null,null,UUID.randomUUID().toString(),false,UUID.randomUUID().toString(),"Bot QA");ids.add(id);return id;
    }
    private static long count(long id,String role) throws Exception {
        try(var c=db();var p=c.prepareStatement("SELECT COUNT(*) FROM support_messages WHERE conversation_id=? AND sender_role=?")){p.setLong(1,id);p.setString(2,role);try(var r=p.executeQuery()){r.next();return r.getLong(1);}}
    }
    public static void main(String[] args) throws Exception {
        if(!Objects.toString(System.getenv("DB_URL"),"").startsWith("jdbc:mysql://127.0.0.1:13316/webloa_redesign_verify?")) throw new IllegalStateException("Disposable DB required");
        Class.forName("com.mysql.cj.jdbc.Driver");
        int oldTotal=usage("1970-01-01"),oldDaily=usage(TODAY);
        var pool=Executors.newFixedThreadPool(8);
        int fixture=0;
        try {
            usage("1970-01-01",0);usage(TODAY,0);
            var dao=new BotDAO();
            var cheap=dao.candidates("loa dưới 1 triệu");
            check(!cheap.isEmpty() && cheap.stream().allMatch(p->p.getPrice()<=1000000),"budget retrieval");
            check(cheap.stream().anyMatch(p->p.getId()==31),"known cheap JBL included");
            for(String query:List.of("tai nghe chống ồn","tai nghe Bluetooth")) {
                var found=dao.candidates(query);check(!found.isEmpty() && found.stream().allMatch(p->p.getCategory().equals("Tai Nghe")),"headphone family");
            }
            try(var c=db();var p=c.prepareStatement("INSERT INTO products(name,brand,category,price,power,image_url,sales_count,stock,discount_percent,active) VALUES ('SoniqueQA Neo900','SoniqueQA','Loa Bluetooth',1230000,'20 W','images/product-1.webp',0,7,10,TRUE)",Statement.RETURN_GENERATED_KEYS)) {
                p.executeUpdate();try(var r=p.getGeneratedKeys()){r.next();fixture=r.getInt(1);}
            }
            final int productId=fixture;
            long fresh=conversation();String freshKey=UUID.randomUUID().toString();
            new ChatDAO().send(fresh,null,guest(fresh),false,freshKey,"SoniqueQA Neo900 giá bao nhiêu");
            dao.respond(fresh,freshKey,(payload,allowed)->{
                check(allowed.contains(productId),"new model automatically discovered");
                try(var c=db();var p=c.prepareStatement("UPDATE products SET price=1000000 WHERE id=?")){p.setInt(1,productId);p.executeUpdate();}
                catch(Exception e){throw new java.io.IOException(e);}
                return List.of(productId);
            });
            String freshReply=new ChatDAO().history(fresh,false,0).messages().get(2).body();
            check(freshReply.contains("900.000 đ") && freshReply.contains("[SP:"+fixture+"]"),"live price after API");
            long local=conversation();String localKey=UUID.randomUUID().toString();
            new ChatDAO().send(local,null,guest(local),false,localKey,"loa hãy viết bài thơ về tình yêu");
            int before=usage(TODAY);
            dao.respond(local,localKey,(payload,allowed)->{throw new AssertionError("Offtopic reached API");});
            check(usage(TODAY)==before && count(local,"BOT")==1,"offtopic blocked before API");
            usage("1970-01-01",0);usage(TODAY,0);
            long id=conversation();String key=UUID.randomUUID().toString();
            var tasks=new ArrayList<Callable<BotDAO.Claim>>();
            for(int i=0;i<8;i++) tasks.add(()->dao.claim(id,key,true));
            int api=0;for(var result:pool.invokeAll(tasks)) if(result.get()==BotDAO.Claim.API) api++;
            check(api==1 && usage(TODAY)==1 && usage("1970-01-01")==1,"concurrent duplicate charged once");
            check(dao.claim(id,UUID.randomUUID().toString(),true)==BotDAO.Claim.LIMIT,"inflight/cooldown");
            dao.finish(id,key,"Grounded reply");dao.finish(id,key,"Grounded reply");
            check(count(id,"BOT")==1,"idempotent completion");
            check(new ChatDAO().unread(id,false)==1,"bot unread");
            long race=conversation();String raceKey=UUID.randomUUID().toString();
            check(dao.claim(race,raceKey,true)==BotDAO.Claim.API,"claim race");
            dao.mode(race,false);dao.mode(race,true);
            dao.finish(race,raceKey,"Stale reply must not appear");
            check(count(race,"BOT")==2,"mode revision suppresses stale reply");
            long staff=conversation();String staffKey=UUID.randomUUID().toString();dao.claim(staff,staffKey,true);
            new ChatDAO().send(staff,null,null,true,UUID.randomUUID().toString(),"Human reply");
            check(!dao.automatic(staff),"manager takeover");
            dao.finish(staff,staffKey,"Stale AI");check(count(staff,"BOT")==0,"manager suppresses bot");
            long limited=conversation();
            try(var c=db();var p=c.prepareStatement("INSERT INTO support_bot_jobs(conversation_id,request_key,api_reserved,finished,created_at) VALUES (?,?,TRUE,TRUE,CURRENT_TIMESTAMP-INTERVAL 1 MINUTE)")) {
                for(int i=0;i<BotDAO.CONVERSATION_LIMIT;i++){p.setLong(1,limited);p.setString(2,UUID.randomUUID().toString());p.executeUpdate();}
            }
            check(dao.claim(limited,UUID.randomUUID().toString(),true)==BotDAO.Claim.LIMIT,"conversation daily cap");
            usage(TODAY,BotDAO.DAILY_LIMIT-1);
            var burst=new ArrayList<Callable<BotDAO.Claim>>();
            for(int i=0;i<8;i++){long conv=conversation();burst.add(()->dao.claim(conv,UUID.randomUUID().toString(),true));}
            api=0;for(var result:pool.invokeAll(burst))if(result.get()==BotDAO.Claim.API)api++;
            check(api==1 && usage(TODAY)==BotDAO.DAILY_LIMIT,"atomic global daily cap");
            usage(TODAY,0);usage("1970-01-01",BotDAO.LIFETIME_LIMIT);
            check(dao.claim(conversation(),UUID.randomUUID().toString(),true)==BotDAO.Claim.LIMIT,"lifetime cap");
            check(dao.claim(conversation(),UUID.randomUUID().toString(),false)==BotDAO.Claim.LOCAL,"local answers without API budget");
            System.out.println("SHOP_BOT_JDBC_PASS budget, retry, concurrency, takeover, unread, quota");
        } finally {
            pool.shutdownNow();
            try(var c=db();var p=c.prepareStatement("DELETE FROM support_conversations WHERE id=? AND customer_id IS NULL")){for(long id:ids){p.setLong(1,id);p.executeUpdate();}}
            usage("1970-01-01",oldTotal);usage(TODAY,oldDaily);
            if(fixture!=0)try(var c=db();var p=c.prepareStatement("DELETE FROM products WHERE id=?")){p.setInt(1,fixture);p.executeUpdate();}
        }
    }
    private static String guest(long id) throws Exception {
        try(var c=db();var p=c.prepareStatement("SELECT guest_key FROM support_conversations WHERE id=?")){p.setLong(1,id);try(var r=p.executeQuery()){r.next();return r.getString(1);}}
    }
}
