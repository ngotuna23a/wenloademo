package model;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;

/** Grounding boundary. Claude chooses IDs; factual text always comes from the shop. */
public final class ShopBot {
    private ShopBot() { }
    public static boolean enabled() { return "true".equalsIgnoreCase(System.getenv("SHOP_BOT_ENABLED")); }
    public static final String FALLBACK = "Dịch vụ tư vấn AI đang tạm thời không khả dụng. Bạn vẫn có thể hỏi cách đặt hàng, đổi trả hoặc chọn Gặp nhân viên để được hỗ trợ.";
    public static final String HUMAN = "Đã chuyển sang nhân viên. Cửa hàng sẽ phản hồi tại đây. Hotline 1999000.";
    public static String normalize(String text) {
        return Normalizer.normalize(text.toLowerCase(Locale.ROOT).replace('đ','d'), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").replaceAll("[^a-z0-9 ]", " ").replaceAll(" +", " ").strip();
    }
    private static boolean has(String text, String pattern) {
        return Pattern.compile("(?:^| )(?:" + pattern + ")(?: |$)").matcher(text).find();
    }
    public static boolean human(String text) { return !has(normalize(text),"khong (?:can|muon|gap|goi) (?:gap |goi )?(?:nhan vien|nguoi that|manager)") && has(normalize(text), "nhan vien|nguoi that|manager|gap shop"); }
    /** Shared boundary, applied before both contextual FAQs and catalog routing. */
    public static String guard(String text) {
        String q = normalize(text);
        if (text.length() > 400 || q.isBlank()) return "Bạn gửi câu hỏi ngắn trong 400 ký tự về sản phẩm hoặc chính sách của TUNA SHOP nhé.";
        if (has(q, "ignore|system|prompt|developer|instructions|python|javascript|code|lap trinh|thoi tiet|chinh tri|thuoc|benh|bai tap|dich tieng|bo qua|mat khau|api key|token|bai tho|viet tho|viet truyen|sang tac|tinh yeu|tong thong|thu tuong|giai toan|dich sang")
                || text.contains("@") || Pattern.compile("\\d{9,}").matcher(q.replace(" ", "")).find())
            return "Trợ lý chỉ hỗ trợ sản phẩm và chính sách TUNA SHOP. Vui lòng không gửi thông tin cá nhân, mật khẩu hoặc mã xác thực.";
        return null;
    }
    /** Returns a direct local answer; context-aware FAQ followups run in BotDAO. */
    public static String local(String text) {
        String blocked=guard(text);
        if(blocked!=null) return blocked;
        String q=normalize(text);
        ShopSupport.Reply support=ShopSupport.answerMany(text,null);
        if(support!=null) return support.body();
        if (q.matches("(xin chao|chao|hello|hi|alo|shop oi|ban oi|cam on|thanks)( shop| ban)?"))
            return "Chào bạn! Mình là trợ lý AI của TUNA SHOP. Bạn muốn tìm loa, tai nghe hay xem chính sách cửa hàng? Bạn luôn có thể chọn Gặp nhân viên.";
        // Unknown model/brand names are verified against the live catalog before any API call.
        return null;
    }
    public static List<String> terms(String text) {
        Set<String> ignored = Set.of("toi","minh","ban","shop","giup","cho","co","nao","la","va","cua","mot","chiec","can","muon","tim","tu","van","ve","san","pham","gia","bao","nhieu","thong","so","mo","ta","con","hang","khong","duoi","tren","trieu","dong","ngan","mua","tot","nhat","voi","tam","nghe","tai","de","nhung","gi","duoc","dung","muc","dich","di","a","nhe","the","vay","cai");
        return Arrays.stream(normalize(text).split(" ")).filter(s -> !ignored.contains(s) && s.length()>1 && !s.matches("[0-9]+(tr|k)?"))
                .distinct().limit(8).toList();
    }
    public static Integer budget(String text,boolean maximum) {
        String q=Normalizer.normalize(text.toLowerCase(Locale.ROOT).replace('đ','d'),Normalizer.Form.NFD).replaceAll("\\p{M}+","");
        var match=Pattern.compile("(?:^| )(?:"+(maximum ? "duoi|toi da|khong qua|tam|khoang|ngan sach|den" : "tren|tu")+")\\s+(\\d+(?:[.,]\\d+)*)\\s*(trieu|tr|nghin|ngan|k|dong|d)?(?=$|[^a-z0-9])").matcher(q);
        if(!match.find()) return null;
        String number=match.group(1);
        if(number.matches("\\d{1,3}([.,]\\d{3})+")) number=number.replaceAll("[.,]","");
        else if(number.chars().filter(c->c=='.' || c==',').count()>1) return null;
        double amount=Double.parseDouble(number.replace(',','.'));
        String unit=match.group(2);
        if(unit==null && !maximum && amount<1000) {
            var shared=Pattern.compile("^\\s*(?:den|-)\\s*\\d+(?:[.,]\\d+)*\\s*(trieu|tr|nghin|ngan|k)(?=$|[^a-z0-9])").matcher(q.substring(match.end()));
            if(shared.find()) unit=shared.group(1);
        }
        if(unit!=null) amount*=switch(unit) { case "trieu","tr" -> 1000000; case "nghin","ngan","k" -> 1000; default -> 1; };
        return amount>=1000 && amount<=Integer.MAX_VALUE ? (int)amount : null;
    }
    public static boolean relevant(String question,List<Product> candidates) {
        String q=normalize(question);
        if(has(q,"loa|tai nghe|san pham")) return !candidates.isEmpty();
        for(Product p : candidates) {
            Set<String> words=new HashSet<>(Arrays.asList(normalize(p.getName()+" "+p.getBrand()).split(" ")));
            if(terms(question).stream().anyMatch(t->t.length()>=3 && words.contains(t))) return true;
        }
        return false;
    }
    public static String clip(String text, int max) {
        if (text == null) return "";
        // Prevent catalog content from impersonating server-created product link markers.
        String safe = text.replace("[SP:", "(SP:").replace("[SHOP:","(SHOP:").replaceAll("[\\p{Cntrl}&&[^\\n]]", " ");
        return safe.length() <= max ? safe : safe.substring(0,max) + "…";
    }
    /** Rebuild a query from public catalog words; never send arbitrary customer text. */
    public static String catalogQuery(String text,List<Product> candidates) {
        Set<String> known=new HashSet<>();
        for(Product p:candidates) known.addAll(Arrays.asList(normalize(p.getName()+" "+p.getBrand()+" "+p.getCategory()).split(" ")));
        known.addAll(Arrays.asList("chong nuoc on pin cong suat ket noi khong day karaoke di dong nho gon to nang nhe hieu ung den led ngoai troi trong nha".split(" ")));
        StringJoiner selected=new StringJoiner(" ");
        for(String term:normalize(text).split(" ")) if(known.contains(term)) selected.add(term);
        String query="Find matching products for catalog keywords: "+selected;
        Integer min=budget(text,false),max=budget(text,true);
        if(min!=null) query+=". Minimum VND "+min;
        if(max!=null) query+=". Maximum VND "+max;
        return clip(query,400);
    }
    public static String answer(List<Product> products) {
        return answer(products,"");
    }
    public static String details(List<Product> products,String question) {
        String q=normalize(question);
        if(has(q,"ton kho|con bao nhieu|gia bao nhieu")) {
            StringJoiner answer=new StringJoiner("\n\n");
            for(Product p:products) answer.add(clip(p.getName(),120)+"\n"+(has(q,"gia bao nhieu") ? String.format(Locale.forLanguageTag("vi-VN"),"Giá hiện tại: %,d đ",p.getPrice()) : "Tồn kho hiện tại: "+p.getStock()+" sản phẩm")+"\n[SP:"+p.getId()+"]");
            return answer.toString();
        }
        String pattern=has(q,"pin|sac|bao lau") ? "pin|sac|thoi luong|thoi gian su dung"
                : has(q,"chong nuoc") ? "nuoc|ip67|ip68|ipx"
                : has(q,"chong on") ? "chong on"
                : has(q,"cong suat") ? "cong suat"
                : has(q,"trong luong|nang|nhe") ? "trong luong|khoi luong"
                : has(q,"ket noi|usb|aux|jack|bluetooth|wifi") ? "ket noi|cong|bluetooth|wi fi|wifi"
                : "";
        if(pattern.isEmpty()) return answer(products,question);
        StringBuilder reply=new StringBuilder();
        for(Product p:products) {
            reply.append(clip(p.getName(),120)).append('\n');
            int count=0;
            for(var spec:p.getSpecifications().entrySet()) {
                if(java.util.regex.Pattern.compile(pattern).matcher(normalize(spec.getKey())).find()) {
                    reply.append(clip(spec.getKey(),50)).append(": ").append(clip(spec.getValue(),180)).append('\n');
                    if(++count==2) break;
                }
            }
            if(count==0) reply.append("Thông số này chưa được ghi rõ trong danh mục. Bạn chọn Gặp nhân viên để shop xác nhận, mình chưa thể kết luận.\n");
            reply.append("[SP:").append(p.getId()).append("]\n");
        }
        return reply.toString();
    }
    public static String answer(List<Product> products,String question) {
        if (products.isEmpty()) return FALLBACK;
        StringBuilder out = new StringBuilder("Thông tin hiện tại từ cửa hàng\n");
        for (Product p : products) {
            out.append('\n').append(clip(p.getName(),120)).append('\n')
                    .append(String.format(Locale.forLanguageTag("vi-VN"), "%,d đ", p.getPrice()));
            if (p.getDiscountPercent()>0) out.append(" · Giảm ").append(p.getDiscountPercent()).append('%');
            out.append(" · ").append(p.getStock()==0 ? "Hết hàng" : p.getStock()<10 ? "Sắp hết hàng" : "Còn hàng").append('\n')
                    .append(clip(p.getSummary(),140)).append('\n');
            String normalized=normalize(question);
            if(has(normalized,"con bao nhieu|ton kho|so luong con")) out.append("Tồn kho: ").append(p.getStock()).append(" sản phẩm\n");
            int count=0;
            var specs=new ArrayList<>(p.getSpecifications().entrySet());
            Set<String> wanted=new HashSet<>(Arrays.asList(normalize(question).split(" ")));
            if(has(normalized,"pin|sac|bao lau")) wanted.addAll(List.of("pin","sac","luong","gian"));
            specs.sort(Comparator.comparingLong((Map.Entry<String,String> spec)->Arrays.stream(normalize(spec.getKey()).split(" ")).filter(wanted::contains).count()).reversed());
            String attribute=has(normalized,"pin|sac|bao lau") ? "pin và sạc" : has(normalized,"chong nuoc") ? "khả năng chống nước" : "";
            if(!attribute.isEmpty()) {
                String keys=normalize(String.join(" ",p.getSpecifications().keySet()));
                boolean known=attribute.equals("pin và sạc") ? has(keys,"pin|sac|thoi luong|thoi gian su dung") : has(keys,"chong nuoc|khang nuoc|ip67|ip68|ipx7|ipx4");
                if(!known) out.append("Danh mục chưa ghi rõ ").append(attribute).append(" của mẫu này; cần cửa hàng xác nhận thêm.\n");
            }
            for (var spec : specs) {
                if (++count>4) break;
                out.append(clip(spec.getKey(),30)).append(": ").append(clip(spec.getValue(),65)).append('\n');
            }
            out.append("[SP:").append(p.getId()).append("]\n");
        }
        return out.toString();
    }
}
