package model;

import java.util.Set;
import java.util.List;
import java.util.regex.Pattern;

/** Approved shop workflow instructions. No order lookup, mutations or paid API calls. */
public final class ShopSupport {
    private ShopSupport() { }
    public record Reply(String topic,String body) { }
    private static boolean has(String q,String pattern) {
        return Pattern.compile("(?:^| )(?:"+pattern+")(?: |$)").matcher(q).find();
    }
    static String canonical(String text) {
        return ShopBot.normalize(text).replaceAll("\\b(?:ntn|ntnao)\\b","nhu the nao")
                .replaceAll("\\bj\\b","gi").replaceAll("\\b(?:ko|k0|hok|khum|k)\\b","khong")
                .replaceAll("\\b(?:dc|duoc)\\b","duoc").replaceAll("\\b(?:oder|ordder)\\b","order")
                .replaceAll("\\bhag\\b", "hang").replaceAll("\\bbh\\b", "bao hanh")
                .replaceAll("\\b(?:bnh|bnhiu)\\b", "bao nhieu")
                .replaceAll("\\b(?:ck|banking)\\b", "chuyen khoan")
                .replaceAll("\\bshiping\\b", "ship").replaceAll("\\brefunds?\\b", "hoan tien");
    }
    static String corrected(String text) {
        return canonical(text).replaceFirst("^(?:(?:toi|minh) )?khong (?:hoi|muon|can|phai|lay).+? (?:ma |chi hoi |chi |toi hoi |toi muon |chon )", "");
    }
    public static Reply answerMany(String text,String previous) {
        String[] parts=corrected(text).split(" (?:va|con|roi|dong thoi|nhung) ");
        if(parts.length<2) return answer(text,previous);
        List<String> bodies=new java.util.ArrayList<>();String topic=previous;
        for(String part:parts) {
            Reply reply=answer(part,topic);
            if(reply!=null && !bodies.contains(reply.body())) { bodies.add(reply.body());if(!reply.topic().isEmpty()) topic=reply.topic(); }
            if(bodies.size()==2) break;
        }
        if(bodies.isEmpty()) return answer(text,previous);
        return new Reply(topic==null ? "" : topic,String.join("\n\n",bodies));
    }
    public static Reply answer(String text,String previous) {
        String q=corrected(text), topic=null;
        if(has(q,"tra hang|doi tra|doi hang|hoan hang|hoan tra|tra lai|gui tra|tra loa|tra tai nghe|hang loi|san pham loi|giao sai hang|nhan sai hang|hang bi hong|nhan thieu|mua roi thay loi|gui lai mon")) topic="returns";
        if(has(q,"chua nhan.*da giao|khong thay don|don vua dat")) topic="orders";
        if(has(q,"gio hang loi|gio bi loi")) topic="cart";
        boolean refund=has(q,"hoan tien|tien hoan|lay lai tien|nhan lai tien|tien ve|tien chua ve|refund");
        if(refund && (topic==null || has(q,"bao lau|may ngay|bao gio|khi nao|tien chua ve"))) topic="refunds";
        if(!refund && has(q,"huy don|huy hang|huy mua|bo don|khong mua nua|co huy|huy duoc|muon huy|xin huy|huy giup")) topic="cancel";
        if(topic==null && has(q,"bao hanh|bao han")) topic="warranty";
        if(topic==null && has(q,"thanh toan|chuyen khoan|chuyen tien|cod|ngan hang|tra tien|quet ma qr")) topic="payment";
        if(topic==null && has(q,"giao hang|van chuyen|phi ship|ship|shiping|khi nao nhan|bao gio nhan|bao lau nhan|may ngay toi|bao lau toi|bao lau moi toi")) topic="shipping";
        if(topic==null && has(q,"da nhan hang|nhan hang roi|xac nhan nhan hang")) topic="receive";
        if(topic==null && (has(q,"dat hang|dat mua|mua hang|len don|tao don|chot don|order|cach mua|mua nhu the nao|mua kieu|mua sao|mua the nao|mua o dau")
                || has(q,"dat|mua") && has(q,"kieu|nhu|the nao|sao|dau|cho nao|bang cach|cach|lam gi"))) topic="purchase";
        if(topic==null && has(q,"don hang|ma don|don cua toi|xem don|kiem tra don|theo doi don|don dang o dau|cho xac nhan|ts [0-9]{1,10}")) topic="orders";
        if(topic==null && has(q,"gio hang|them gio|xoa san pham khoi gio|gio bi loi|khong them duoc vao gio|vao gio|trong gio")) topic="cart";
        if(topic==null && has(q,"lien he|hotline|dia chi|email|cua hang o dau|shop o cho nao|so dien thoai")) topic="contact";
        if(topic==null && has(q,"bao mat|du lieu ca nhan|giu kin")) topic="privacy";
        if(q.matches("(?:ok|oke|okay|oki|vang|da|cam on|thanks|thank you|duoc roi|hieu roi|ro roi)(?: shop| ban| a| nhe)*"))
            return new Reply("","Vâng ạ. Bạn cần mình hướng dẫn thêm bước nào cứ nhắn nhé.");
        boolean followup=q.matches("(?:o dau|o cho nao|bam o dau|bam cho nao|vao dau|vao cho nao|lam o dau|lam sao|lam nhu nao|lam kieu gi|kieu gi|nhu nao|nhu the nao|the nao|roi sao|xong roi sao|tiep theo|lam gi tiep|bao lau|may ngay|can gi|ghi gi|ly do ghi gi|neu khong dong y|bi tu choi thi sao|co mat phi khong|phi ai chiu)(?: vay| a| nhe| nua)*");
        if(topic==null && previous!=null && !previous.isEmpty() && followup) topic=previous;
        if(topic==null && Set.of("returns","refunds","cancel").contains(previous==null ? "" : previous)
                && has(q,"tu choi|khong dong y|khong chap nhan|phi gui|phi tra|ai chiu phi|het han|qua han")) topic=previous;
        if(topic==null && previous!=null && !previous.isEmpty() && has(q,"khong thay|khong co nut|khong co cho")) topic=previous;
        if(topic==null) return null;
        return render(topic,q);
    }
    public static Reply render(String topic,String question) {
        if(!BotIntent.TOPICS.contains(topic)) throw new IllegalArgumentException("Unknown support topic");
        String q=canonical(question);
        if(Set.of("returns","refunds").contains(topic) && has(q,"phi|ai chiu"))
            return new Reply(topic,"Shop chưa có quy định phí gửi trả trong chính sách hiện tại. Bạn chọn Gặp nhân viên để xác nhận phí và cách gửi hàng, tránh tự gửi khi chưa thống nhất.");
        if(topic.equals("cancel") && has(q,"tu choi|khong dong y|khong chap nhan"))
            return new Reply(topic,"Khách chỉ tự hủy khi đơn đang Chờ xác nhận. Nếu đơn đã qua bước này, bạn chọn Gặp nhân viên để cửa hàng xem xét; khi chưa được xác nhận hủy, đơn vẫn giữ trạng thái hiện tại. Bạn theo dõi trong chi tiết đơn.\n[SHOP:orders]");
        if(topic.equals("refunds") && has(q,"tu choi|khong dong y|khong chap nhan"))
            return new Reply(topic,"Bạn kiểm tra trạng thái thanh toán và lịch sử đơn. Nếu đơn có yêu cầu trả hàng, xem thêm Phản hồi của cửa hàng trong phần đó. Chọn Gặp nhân viên nếu cần trao đổi quyết định hoặc tiến độ hoàn tiền; bot không tự duyệt hay thay đổi kết quả.\n[SHOP:orders]");
        if(topic.equals("returns") && has(q,"tu choi|khong dong y|khong chap nhan"))
            return new Reply(topic,"Bạn mở đơn tại Đơn của tôi, xem phần Yêu cầu trả hàng và Phản hồi của cửa hàng. Nếu bị từ chối, lý do sẽ hiển thị tại đó; yêu cầu trả hàng bị từ chối không tự hủy đơn hay hoàn tiền. Bạn có thể chọn Gặp nhân viên để trao đổi thêm.\n[SHOP:orders]");
        if(topic.equals("returns") && has(q,"het han|qua han"))
            return new Reply(topic,"Luồng trả hàng trên web chỉ nhận yêu cầu trong 7 ngày từ lúc nhận hàng. Nếu đã quá hạn hoặc không thấy nút trả hàng, bạn chọn Gặp nhân viên để cửa hàng kiểm tra; bot không thể tự gia hạn hay duyệt yêu cầu.\n[SHOP:orders]");
        if(topic.equals("purchase") && has(q,"bao lau|may ngay")) topic="shipping";
        if(topic.equals("refunds") && has(q,"bao lau|may ngay|khi nao|bao gio"))
            return new Reply(topic,"Shop chưa công bố thời gian xử lý hoàn tiền cụ thể. Bạn mở đơn, xem trạng thái thanh toán Chờ hoàn tiền/Đã hoàn tiền và ghi chú xác nhận của cửa hàng. Chọn Gặp nhân viên nếu cần kiểm tra tiến độ.\n[SHOP:orders]");
        return new Reply(topic,switch(topic) {
            case "purchase" -> "Bạn đặt ngay trên web theo các bước này nhé:\n1. Mở sản phẩm, chọn số lượng rồi bấm Mua ngay; hoặc Thêm vào giỏ hàng, mở Giỏ hàng, chọn sản phẩm và bấm Đặt hàng.\n2. Đăng nhập nếu web yêu cầu.\n3. Điền thông tin nhận hàng, chọn phương thức thanh toán, kiểm tra tổng tiền rồi bấm Xác nhận đặt hàng.\nSau khi tạo đơn thành công, bạn xem tại Đơn của tôi. Không cần gửi thông tin nhận hàng trong chat.\n[SHOP:cart]\n[SHOP:products]";
            case "cart" -> "Bạn mở Giỏ hàng để chọn sản phẩm cần mua, đổi số lượng bằng nút +/− hoặc Xóa. Kiểm tra tổng thanh toán rồi bấm Đặt hàng để điền thông tin nhận hàng và chọn thanh toán.\n[SHOP:cart]";
            case "returns" -> "Bạn gửi yêu cầu trả hàng như sau:\n1. Mở Đơn của tôi, chọn đơn đã nhận.\n2. Trong vòng 7 ngày từ lúc nhận hàng, tìm phần Trả hàng trong 7 ngày.\n3. Điền Lý do trả hàng, mô tả vấn đề thực tế rồi bấm Gửi yêu cầu trả hàng.\nCửa hàng sẽ duyệt và phản hồi trong đơn; có thể từ chối nếu lý do không phù hợp. Nếu không thấy nút hoặc cần thống nhất cách gửi hàng, chọn Gặp nhân viên.\n[SHOP:orders]";
            case "refunds" -> "Bạn xem việc hoàn tiền trong chi tiết đơn tại Đơn của tôi. Sau khi yêu cầu trả hàng được duyệt hoặc đơn đã thanh toán bị hủy, trạng thái có thể là Chờ hoàn tiền. Cửa hàng thực hiện và xác nhận hoàn tiền riêng; chỉ duyệt trả hàng chưa có nghĩa tiền đã về tài khoản. Khi đã xác nhận, đơn hiển thị Đã hoàn tiền và thông tin xác nhận.\n[SHOP:orders]";
            case "cancel" -> "Bạn mở Đơn của tôi, chọn đơn rồi tìm Hủy đơn hàng. Khách có thể tự hủy khi đơn đang Chờ xác nhận; nhập lý do nếu cần và bấm Xác nhận hủy đơn. Nếu không còn nút này, chọn Gặp nhân viên để cửa hàng xem xét theo trạng thái thực tế. Đơn đã thanh toán bị hủy sẽ cần cửa hàng xử lý hoàn tiền riêng.\n[SHOP:orders]";
            case "orders" -> "Bạn mở Đơn của tôi để xem các đơn của tài khoản đang đăng nhập. Chọn một đơn để xem trạng thái, thanh toán, dự kiến giao, lịch sử xử lý và phản hồi trả hàng. Bot hướng dẫn thao tác, không đọc hay thay đổi đơn cá nhân trong chat.\n[SHOP:orders]";
            case "receive" -> "Khi đã thực sự nhận được hàng, bạn mở Đơn của tôi, chọn đơn đang giao và bấm Đã nhận được hàng. Mốc nhận hàng được dùng để tính thời hạn gửi yêu cầu trả hàng 7 ngày.\n[SHOP:orders]";
            case "payment" -> "Bạn chọn phương thức tại trang Đặt hàng, sau phần thông tin nhận hàng. Shop có COD hoặc chuyển khoản khi phương thức đó khả dụng. Với chuyển khoản, mở chi tiết đơn để lấy đúng ngân hàng, số tài khoản, nội dung và số tiền; thanh toán trước hạn hiển thị trong đơn. Cửa hàng xác nhận đã nhận tiền, bot không tự xác nhận chuyển khoản.\n[SHOP:orders]";
            case "shipping" -> "Dự kiến giao hàng trong 3–5 ngày từ lúc đặt. Khoảng ngày dự kiến và tổng tiền được hiển thị khi thanh toán và trong chi tiết đơn. Bạn mở Đơn của tôi để theo dõi trạng thái giao hàng.\n[SHOP:orders]";
            case "warranty" -> "Chính sách mẫu của shop bảo hành 12 tháng kể từ ngày nhận hàng cho lỗi kỹ thuật khi sử dụng đúng hướng dẫn. Xem điều kiện và trường hợp loại trừ trong Chính sách bảo hành cuối trang. Chọn Gặp nhân viên, hotline 1999000 hoặc email tunashop688@gmail.com để cửa hàng kiểm tra sản phẩm.";
            case "contact" -> "TUNA SHOP · Hotline 1999000 · tunashop688@gmail.com · Quang Trung, Hà Đông, Hà Nội.";
            case "privacy" -> "Bạn xem Chính sách bảo mật cuối trang. Bot không gửi hồ sơ, đơn cá nhân hoặc nguyên lịch sử chat tới Claude. Không gửi thông tin cá nhân, mật khẩu hoặc mã xác thực trong chat; chọn Gặp nhân viên nếu cần hỗ trợ dữ liệu tài khoản.";
            default -> throw new IllegalArgumentException("Unknown shop support topic");
        });
    }
    public static String topicFromReply(String body) {
        String found="";int latest=-1;
        for(String topic:BotIntent.TOPICS) {
            String first=render(topic,"").body().split("[.\\n]",2)[0];
            int position=body.lastIndexOf(first);
            if(position>latest) {latest=position;found=topic;}
        }
        return found;
    }
}
