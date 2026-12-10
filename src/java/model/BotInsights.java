package model;

import java.sql.*;
import java.util.*;

/** On-demand, bounded operational report from existing history. No scheduler or schema change. */
public final class BotInsights extends ProductDAO {
    public record Review(long conversation,String question,String reason) { }
    public record Report(int sampled,int clarification,int unavailable,int limited,int handoffs,
                         int daily,int lifetime,List<Review> review) { }
    public static String category(String body) {
        if(body.equals(ShopBot.HUMAN)) return "handoff";
        if(body.equals(ShopBot.FALLBACK) || body.equals(BotConversation.BUSY)) return "unavailable";
        if(body.equals(BotConversation.LIMIT) || body.startsWith("Trợ lý đã đạt hạn mức")) return "limit";
        if(BotConversation.unresolved(body)) return "clarify";
        return "answered";
    }
    public Report report() throws SQLException {
        int sampled=0,clarify=0,unavailable=0,limited=0,handoffs=0,daily=0,lifetime=0;
        List<long[]> flagged=new ArrayList<>(); List<Review> reviews=new ArrayList<>();
        try(Connection c=openConnection()) {
            try(PreparedStatement p=c.prepareStatement("SELECT id,conversation_id,body FROM support_messages WHERE sender_role='BOT' AND created_at>=CURRENT_TIMESTAMP-INTERVAL 7 DAY ORDER BY id DESC LIMIT 1000");ResultSet r=p.executeQuery()) {
                while(r.next()) {
                    sampled++;
                    String category=category(r.getString(3));
                    switch(category) {
                        case "clarify" -> clarify++;
                        case "unavailable" -> unavailable++;
                        case "limit" -> limited++;
                        case "handoff" -> handoffs++;
                        default -> { }
                    }
                    if(category.equals("clarify") && flagged.size()<5) flagged.add(new long[]{r.getLong(1),r.getLong(2)});
                }
            }
            for(long[] item:flagged) {
                try(PreparedStatement p=c.prepareStatement("SELECT body FROM support_messages WHERE conversation_id=? AND sender_role='CUSTOMER' AND id<? ORDER BY id DESC LIMIT 1")) {
                    p.setLong(1,item[1]);p.setLong(2,item[0]);
                    try(ResultSet r=p.executeQuery()) {
                        if(r.next()) reviews.add(new Review(item[1],ShopBot.clip(r.getString(1),160),"Cần làm rõ / chưa có mẫu phù hợp"));
                    }
                }
            }
            try(PreparedStatement p=c.prepareStatement("SELECT usage_day,calls FROM support_bot_usage WHERE usage_day IN ('1970-01-01',UTC_DATE())");ResultSet r=p.executeQuery()) {
                while(r.next()) if(r.getString(1).equals("1970-01-01")) lifetime=r.getInt(2); else daily=r.getInt(2);
            }
        }
        return new Report(sampled,clarify,unavailable,limited,handoffs,daily,lifetime,List.copyOf(reviews));
    }
}
