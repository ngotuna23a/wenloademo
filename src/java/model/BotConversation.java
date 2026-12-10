package model;

import java.util.*;
import java.util.regex.Pattern;

/** Bounded, server-side shopping context. Raw conversation is never sent to Claude. */
public final class BotConversation {
    private BotConversation() { }
    public static final String CLARIFY = "Bạn muốn tư vấn sản phẩm hay hướng dẫn đặt hàng, thanh toán, hủy/trả hàng hoặc hoàn tiền? Bạn nói rõ bước đang cần hỗ trợ để mình hướng dẫn nhé.";
    public static final String ESCALATE = "Mình vẫn chưa hiểu đúng yêu cầu sau các lần trao đổi. Bạn chọn Gặp nhân viên để cửa hàng tiếp tục hỗ trợ nhé. Lịch sử trao đổi vẫn được giữ tại đây.";
    public static final String BUSY = "Trợ lý đang xử lý nhiều yêu cầu. Bạn thử lại sau một lát hoặc chọn Gặp nhân viên nhé.";
    public static final String LIMIT = "Trợ lý đã đạt hạn mức tư vấn AI hoặc còn yêu cầu đang xử lý. Bạn vẫn có thể hỏi cách đặt hàng, đổi trả hoặc chọn Gặp nhân viên.";
    public static String clarify(String text,Search search) {
        String q=ShopSupport.canonical(text);
        if(detail(q)) return "Bạn muốn hỏi thông số của mẫu nào? Hãy gửi tên sản phẩm để mình kiểm tra đúng dữ liệu cửa hàng.";
        if(search.family().isEmpty() && (search.min()!=null || search.max()!=null)) return "Với ngân sách này, bạn muốn tìm loa hay tai nghe?";
        if(!search.family().isEmpty() && search.purpose().isEmpty() && search.min()==null && search.max()==null)
            return "Bạn dự định dùng "+(search.family().equals("headphone") ? "tai nghe" : "loa")+" ở nhà, làm việc hay mang đi chơi?";
        return CLARIFY;
    }
    public static boolean unresolved(String body) {
        return body.equals(CLARIFY) || body.equals(ESCALATE) || body.startsWith("Bạn muốn hỏi thông số của mẫu nào?")
                || body.startsWith("Với ngân sách này,") || body.startsWith("Bạn dự định dùng ")
                || body.startsWith("Hiện mình chưa tìm thấy mẫu") || body.startsWith("Trợ lý chưa tìm được câu trả lời phù hợp.") || body.equals(ShopBot.FALLBACK);
    }
    public static boolean reset(String text) { return has(ShopSupport.canonical(text),"doi chu de|bat dau lai|tu van lai|khong tim .* nua"); }
    public record Search(String text,String family,String purpose,Integer min,Integer max,
                         List<Integer> focus,List<Integer> exclude,boolean contextual) { }
    private static boolean has(String q,String pattern) {
        return Pattern.compile("(?:^| )(?:"+pattern+")(?: |$)").matcher(q).find();
    }
    private static String purpose(String q) {
        if(has(q,"camping|cam trai|da ngoai|picnic|ngoai troi|di phuot")) return "outdoor";
        if(has(q,"du lich|di choi|mang di|di chuyen")) return "travel";
        if(has(q,"tap gym|gym|chay bo|the thao|tap the duc")) return "sport";
        if(has(q,"choi game|gaming|game")) return "gaming";
        if(has(q,"may tinh|laptop|pc|ban lam viec|hoc online|hop online")) return "desk";
        if(has(q,"karaoke|hat ho|buoi tiec|party|lien hoan")) return "party";
        if(has(q,"phong khach|phong ngu|nghe o nha|dung o nha|trong nha")) return "home";
        return "";
    }
    public static boolean detail(String text) {
        return has(ShopBot.normalize(text),"pin|sac|bao lau|chong nuoc|chong on|cong suat|trong luong|nang|ket noi|con hang|con bao nhieu|ton kho|gia bao nhieu|usb|aux|jack|bluetooth|wifi|micro|kich thuoc");
    }
    public static Search resolve(String text,Search previous,List<Product> products) {
        String q=ShopSupport.canonical(text), use=purpose(q);
        if(reset(text)) { previous=null; products=List.of(); }
        boolean headphone=has(q,"tai nghe|headphone|earbuds"), speaker=has(q,"loa|speaker");
        boolean more=has(q,"mau khac|loai khac|con cai khac|san pham khac|goi y them|them mau"), cheaper=has(q,"re hon|gia thap hon|mem hon");
        Integer min=ShopBot.budget(text,false),max=ShopBot.budget(text,true);
        boolean budget=min!=null || max!=null;
        // A bare amount is a budget only inside an existing shopping conversation.
        if(previous!=null && !budget && q.matches("(?:tam |khoang )?[0-9]+(?: [0-9]+)? ?(?:tr|trieu|k|nghin|ngan)(?: thoi)?")) {
            max=ShopBot.budget("tam "+text.replaceFirst("(?i)^(tam|khoang)\\s+", ""),true); budget=max!=null;
        }
        Set<String> allowed=new HashSet<>(Arrays.asList("pin sac lau gio tieng du dung nghe ket noi chong nuoc on cong suat trong luong nang bao nhieu the vay a nhe nay no cua sao nao tot hon khong biet the nao thoi gian su dung co cai mau nay con hang gia bluetooth wifi".split(" ")));
        for(Product p:products) allowed.addAll(Arrays.asList(ShopBot.normalize(p.getName()+" "+p.getBrand()+" "+p.getSpecifications()).split(" ")));
        boolean reference=has(q,"mau nay|cai nay|con nay|no");
        boolean specific=!products.isEmpty() && !headphone && !speaker && !budget && !more && !cheaper
                && (reference && (detail(text) || !use.isEmpty()) || detail(text) && use.isEmpty() && ShopBot.terms(text).stream().allMatch(allowed::contains));
        boolean choosingFamily=previous!=null && previous.family().isEmpty() && (headphone != speaker);
        boolean followup=previous!=null && (choosingFamily || specific || budget || more || cheaper || !use.isEmpty());
        String family=headphone && !speaker ? "headphone" : speaker && !headphone ? "speaker" : followup ? previous.family() : "";
        if(use.isEmpty() && followup) use=previous.purpose();
        if(!use.isEmpty() && family.isEmpty()) family=use.equals("sport") ? "headphone" : "speaker";
        if(followup) {
            if(min==null && !budget) min=previous.min();
            if(max==null && !budget) max=previous.max();
        }
        if(cheaper && !products.isEmpty()) {
            int below=products.stream().mapToInt(Product::getPrice).min().orElse(0)-1;
            max=max==null ? below : Math.min(max,below);
        }
        List<Integer> ids=products.stream().map(Product::getId).toList();
        List<Integer> focus=ids;
        if(specific) {
            Set<String> words=new HashSet<>(Arrays.asList(q.split(" ")));
            Set<String> generic=Set.of("loa","tai","nghe","khong","day","bluetooth","wifi","speaker","headphone");
            Map<Integer,Long> scores=new HashMap<>();
            for(Product p:products) scores.put(p.getId(),Arrays.stream(ShopBot.normalize(p.getName()+" "+p.getBrand()).split(" ")).distinct().filter(t->!generic.contains(t) && words.contains(t)).count());
            long best=scores.values().stream().mapToLong(Long::longValue).max().orElse(0);
            if(best>0) focus=ids.stream().filter(id->scores.get(id)==best).toList();
        }
        String concepts=switch(use) {
            case "outdoor","travel" -> "pin di dong nho gon chong nuoc";
            case "sport" -> "khong day chong nuoc";
            case "gaming" -> "game ket noi";
            case "desk" -> "may tinh ket noi";
            case "party" -> "karaoke cong suat";
            case "home" -> "trong nha";
            default -> "";
        };
        String query=(family.equals("headphone") ? "tai nghe " : family.equals("speaker") ? "loa " : "")+concepts+" "+text;
        return new Search(query,family,use,min,max,specific ? focus : List.of(),more || cheaper ? ids : List.of(),followup || !use.isEmpty());
    }
    public static Search confirmed(Search search,List<Product> selected) {
        String family=search.family();
        if(family.isEmpty() && !selected.isEmpty()) {
            boolean headphones=selected.stream().allMatch(p->p.getCategory().equals("Tai Nghe"));
            boolean speakers=selected.stream().noneMatch(p->p.getCategory().equals("Tai Nghe"));
            family=headphones ? "headphone" : speakers ? "speaker" : "";
        }
        return new Search(search.text(),family,search.purpose(),search.min(),search.max(),List.of(),List.of(),true);
    }
    public static String query(Search search,List<Product> candidates) {
        String query=ShopBot.catalogQuery(search.text(),candidates);
        // Reserve space for trusted constraints even when the canonical words are long.
        query=ShopBot.clip(query,220)+". Use case: "+search.purpose()+". Family: "+search.family();
        if(search.min()!=null) query+=". Minimum VND "+search.min();
        if(search.max()!=null) query+=". Maximum VND "+search.max();
        return query;
    }
    public static String reply(List<Product> products,Search search) {
        if(products.isEmpty()) return "Hiện mình chưa tìm thấy mẫu đang bán phù hợp với yêu cầu này. Bạn có thể đổi khoảng giá hoặc cho mình biết thêm nhu cầu nhé.";
        String intro=switch(search.purpose()) {
            case "outdoor" -> "Đi camping/cắm trại, bạn nên ưu tiên dễ mang theo, pin và khả năng chống nước. Bạn có thể cân nhắc các mẫu dưới đây theo thông số cửa hàng.";
            case "travel" -> "Đi du lịch, bạn nên ưu tiên thiết kế gọn, tiện mang theo và thời lượng pin. Mình gợi ý các mẫu dưới đây.";
            case "sport" -> "Tập luyện, bạn nên ưu tiên đeo chắc, kết nối không dây và khả năng kháng nước/mồ hôi theo thông số sản phẩm.";
            case "desk","gaming" -> "Dùng ở bàn làm việc hoặc chơi game, bạn nên kiểm tra cổng kết nối phù hợp với máy. Đây là thông tin các mẫu để bạn cân nhắc.";
            case "party" -> "Cho tiệc hoặc karaoke, bạn nên xem công suất, khả năng di chuyển và kết nối micro trong thông số từng mẫu.";
            case "home" -> "Dùng tại nhà, bạn có thể cân nhắc các mẫu dưới đây theo không gian và kết nối cần dùng.";
            default -> "";
        };
        String facts=ShopBot.answer(products,search.text());
        if(!search.focus().isEmpty()) intro=(search.focus().size()==1 ? "Về mẫu mình vừa tư vấn, thông tin hiện tại như sau." : "Về các mẫu mình vừa tư vấn, thông tin hiện tại như sau.")+(intro.isEmpty() ? "" : "\n"+intro);
        return (intro.isEmpty() ? "" : intro+"\n\n")+facts;
    }
}
