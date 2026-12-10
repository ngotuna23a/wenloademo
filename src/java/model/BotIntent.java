package model;

import java.util.*;
import util.Json;

/** Closed output vocabulary. Claude interprets a minimized current question, never performs actions. */
public final class BotIntent {
    private BotIntent() { }
    public static final Set<String> TOPICS=Set.of("purchase","cart","payment","shipping","returns","refunds","cancel","orders","receive","warranty","contact","privacy");
    private static final Set<String> DETAILS=Set.of("none","battery","water","anc","power","weight","connection","stock","price");
    private static final Set<String> ASK=Set.of("none","model","budget","purpose","family","human","scope");
    private static final Set<String> WORDS=new HashSet<>(Arrays.asList(("toi minh ban shop can muon co khong chua da dung roi van moi nay kia no mau con cai chiec loai hang san pham loa tai nghe "
            +"tim chon lay mua dat bam nut cho dau cach lam gi nao sao nhu the khi bao lau nhieu may ngay hom thi de voi va hay hoac nhung ma chi chu phai khac hon cung duoc khong thich "
            +"nho gon nhe nang to lon mang bo tui balo xach cam di nha ngoai troi choi picnic camping cam trai da ngoai du lich gym chay bo game may tinh laptop phong khach ngu hoc hop online karaoke tiec "
            +"pin sac dien o cam day khong bluetooth wifi ket noi cong aux usb jack micro cong suat chong nuoc on mua am uot khoe bass tram am thanh "
            +"gia tien re dat mem duoi tren tam khoang toi da ngan sach trieu tr nghin ngan k dong "
            +"gio hang them xoa bo chot xac nhan hoan tat thanh toan cod chuyen khoan ngan hang nhan giao ship van chuyen doi tra huy hoan tien loi hong vo sai thieu du het han "
            +"bao hanh chinh sach lien he hotline dia chi email bao mat du lieu thong tin nhan vien tu choi dong y ly do phi cho doi buoc sau truoc cho nao sao lai khong thay "
            +"thu nhat hai dau tien cuoi khong phai thay vi ngoai tru bo qua thuong hieu san hang doi chu de bat dau lai giup nhe a oi nhu nao ve dau").split(" ")));
    public record Decision(List<Integer> products,List<String> topics,String detail,String ask) {
        public Decision { products=List.copyOf(products);topics=List.copyOf(topics); }
        static Decision products(List<Integer> ids) { return new Decision(ids,List.of(),"none","none"); }
    }
    public static String minimize(String text,List<Product> candidates) {
        Set<String> words=new HashSet<>(WORDS);
        for(Product p:candidates) words.addAll(Arrays.asList(ShopBot.normalize(p.getName()+" "+p.getBrand()+" "+p.getCategory()).split(" ")));
        StringJoiner out=new StringJoiner(" ");
        for(String word:ShopSupport.canonical(text).split(" ")) if(words.contains(word) && !word.isBlank()) out.add(word);
        return ShopBot.clip(out.toString(),400);
    }
    static String specs(Product p,String question) {
        String wanted=ShopSupport.canonical(question);
        if(wanted.matches(".*\\b(nho|gon|balo|tui)\\b.*")) wanted+=" kich thuoc";
        if(wanted.matches(".*\\b(nhe|nang)\\b.*")) wanted+=" trong luong";
        Set<String> tokens=new HashSet<>(Arrays.asList(wanted.split(" ")));
        var entries=new ArrayList<>(p.getSpecifications().entrySet());
        entries.sort(Comparator.comparingLong((Map.Entry<String,String> e)->Arrays.stream(ShopBot.normalize(e.getKey()).split(" ")).filter(tokens::contains).count()).reversed());
        StringJoiner out=new StringJoiner("; ");int size=0;
        for(var entry:entries) {
            String fact=entry.getKey()+": "+entry.getValue();
            if(size+fact.length()+2<=200) {out.add(fact);size+=fact.length()+2;}
        }
        return ShopBot.clip(out.toString(),200);
    }
    public static boolean eligible(String text,boolean context) {
        String q=ShopSupport.canonical(text);
        if(ShopBot.guard(text)!=null) return false;
        boolean domain=q.matches(".*\\b(loa|tai nghe|pin|sac|am thanh|bass|chot|gio hang|giao hang|ship|tra hang|huy don|hoan tien|bao hanh|thanh toan)\\b.*")
                || q.matches(".*\\b(bam|nut)\\b.*") && q.matches(".*\\b(mua|dat|chot)\\b.*");
        return domain || context && q.matches(".*\\b(nho|gon|nhe|nang|khac|thich|cai|mau|con|no|nhat|hai|cuoi|dien|day|chong|nuoc|on|bam|huy|tra|hoan|dat|giao)\\b.*");
    }
    public static boolean mixed(String text) {
        return ShopBot.guard(text)==null && ShopSupport.answerMany(text,null)!=null
                && ShopSupport.corrected(text).matches(".*\\b(?:tu van|goi y|tim loa|tim tai nghe|chon loa|chon tai nghe|muon loa|can loa|muon tai nghe|can tai nghe|pin|chong nuoc|chong on|cong suat|trong luong|ket noi|ton kho)\\b.*");
    }
    public static Decision parse(String json,Set<Integer> allowed) {
        Map<?,?> map=(Map<?,?>)Json.parse(json);
        if(!map.keySet().equals(Set.of("product_ids","topics","detail","ask"))) throw new IllegalArgumentException("Unexpected intent fields");
        List<?> rawIds=(List<?>)map.get("product_ids"),rawTopics=(List<?>)map.get("topics");
        if(rawIds.size()>2 || rawTopics.size()>2) throw new IllegalArgumentException("Intent count");
        Set<Integer> ids=new LinkedHashSet<>();Set<String> topics=new LinkedHashSet<>();
        for(Object value:rawIds) { int id=((java.math.BigDecimal)value).intValueExact();if(!allowed.contains(id)||!ids.add(id)) throw new IllegalArgumentException("Intent product"); }
        for(Object value:rawTopics) if(!(value instanceof String topic) || !TOPICS.contains(topic) || !topics.add(topic)) throw new IllegalArgumentException("Intent topic");
        String detail=(String)map.get("detail"),ask=(String)map.get("ask");
        if(!DETAILS.contains(detail)||!ASK.contains(ask) || !ask.equals("none") && (!ids.isEmpty() || !topics.isEmpty())) throw new IllegalArgumentException("Intent combination");
        return new Decision(List.copyOf(ids),List.copyOf(topics),detail,ask);
    }
    public static String detailQuestion(String detail) {
        return switch(detail) {case "battery"->"pin";case "water"->"chống nước";case "anc"->"chống ồn";case "power"->"công suất";case "weight"->"trọng lượng";case "connection"->"kết nối";case "stock"->"tồn kho";case "price"->"giá bao nhiêu";default->"";};
    }
    public static String ask(String ask) {
        return switch(ask) {
            case "model"->"Bạn đang hỏi mẫu nào? Gửi tên sản phẩm hoặc chọn mẫu thứ nhất/thứ hai trong gợi ý gần nhất nhé.";
            case "budget"->"Bạn dự định chi tối đa bao nhiêu cho sản phẩm này?";
            case "purpose"->"Bạn dự định dùng ở nhà, làm việc hay mang đi chơi?";
            case "family"->"Bạn đang muốn tìm loa hay tai nghe?";
            case "human"->"Trường hợp này cần cửa hàng kiểm tra. Bạn chọn Gặp nhân viên để tiếp tục nhé.";
            case "scope"->"Mình hỗ trợ sản phẩm và việc mua hàng tại TUNA SHOP. Bạn cần hỗ trợ phần nào trong cửa hàng?";
            default->BotConversation.CLARIFY;
        };
    }
    public static boolean clarification(String body) { return ASK.stream().filter(a->!a.equals("none")).anyMatch(a->ask(a).equals(body)); }
}
