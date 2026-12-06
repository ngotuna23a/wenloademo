package model;

import java.util.HashMap;
import java.util.Map;

/** Curated manufacturer information for the seed catalog, keyed by stable product ID. */
public final class CatalogContent {
    private static final Map<Integer, Entry> PRODUCTS = new HashMap<>();

    static {
        add(1, "N/A", "https://www.harmankardon.com/AURASTUDIO4.html",
                "Âm thanh trong không gian sống, kết hợp vòm trong suốt và ánh sáng theo nhạc.",
                "Kết nối: Bluetooth", "Chiếu sáng: 5 chủ đề ánh sáng theo nhạc", "Âm trầm: Subwoofer hướng xuống");
        add(2, "N/A", "https://jblpro.com/en/products/eon-one-compact",
                "Hệ thống PA di động dành cho trình diễn, thuyết trình và những buổi gặp gỡ.",
                "Bộ trộn: Mixer kỹ thuật số 4 kênh", "Nguồn điện: Pin sạc tích hợp", "Kết nối không dây: Bluetooth");
        add(3, "100W", "https://www.jbl.com/AUTHENTICS-300.html",
                "Thiết kế cổ điển cùng kết nối không dây cho việc nghe nhạc tại nhà và di chuyển giữa các phòng.",
                "Công suất: 100 W", "Kết nối: Wi-Fi và Bluetooth", "Thời lượng pin: Tối đa 8 giờ", "Hiệu chỉnh: Tự động theo phòng nghe");
        add(4, "N/A", "https://www.bose.com/p/speakers/bose-portable-smart-speaker/PORTSS-SPEAKERWIRELESS.html",
                "Loa thông minh có quai xách, phát nhạc qua Wi-Fi ở nhà và Bluetooth khi di chuyển.",
                "Phạm vi phát âm: 360°", "Thời lượng pin: Tối đa 12 giờ", "Kháng nước: IPX4", "Kết nối: Wi-Fi và Bluetooth");
        add(5, "N/A", "https://www.denon.com/en-us/product/wireless-speakers/denon-home-350/137286-01-00-101.html",
                "Loa stereo không dây cho không gian nghe nhạc tại nhà, tích hợp hệ sinh thái HEOS.",
                "Hệ thống loa: 6 củ loa", "Phát đa phòng: HEOS", "Truyền nhạc: AirPlay 2", "Ngõ vào: AUX 3,5 mm");
        add(6, "N/A", "https://news.harman.com/releases/harman-kardon-go-%2B-play-to-debut-with-iconic-design-premium-sound-and-wireless-convenience",
                "GO + PLAY thế hệ 2016 với quai xách thép và hệ thống bốn củ loa.",
                "Thế hệ: GO + PLAY 2016", "Kết nối: Bluetooth", "Quai xách: Thép không gỉ", "Thời lượng pin: Tối đa 8 giờ");
        add(7, "N/A", "https://www.sony.com/electronics/support/wireless-headphones-bluetooth-headphones/wh-1000xm5/specifications",
                "Tai nghe chụp tai chống ồn cho hành trình đi làm, cuộc gọi và thời gian nghe nhạc riêng.",
                "Kiểu đeo: Chụp tai", "Chống ồn: Chủ động", "Xử lý tín hiệu: DSEE Extreme", "Điều khiển: Cảm ứng trên tai nghe");
        add(8, "N/A", "https://www.sony.com/electronics/support/speakers-wireless-speakers/srs-xb13/specifications",
                "Loa Bluetooth nhỏ gọn có dây đeo, phù hợp mang theo trong những chuyến đi.",
                "Tăng cường âm trầm: EXTRA BASS", "Kết nối: Bluetooth", "Ghép stereo: Cần hai loa SRS-XB13");
        add(9, "N/A", "https://support.apple.com/en-us/111851",
                "AirPods Pro 2 với chip H2 và chống ồn chủ động. Đi kèm hộp sạc MagSafe với cổng Lightning, phiên bản 2022.",
                "Phiên bản: AirPods Pro 2 (2022)", "Bộ xử lý: Apple H2", "Hộp sạc: MagSafe với cổng Lightning", "Chống ồn: Chủ động", "Thời gian nghe: Tối đa 6 giờ mỗi lần sạc");
        add(10, "450W", "https://nanomax.com.vn/loa-keo-nanomax-s-1000/",
                "Loa karaoke di động với loa bass 30 cm và kết nối micro không dây UHF.",
                "Loa bass: 30 cm", "Kết nối: Bluetooth 5.0", "Công suất hãng công bố: 450 W", "Micro: Không dây UHF");
        add(11, "200W RMS", "https://news.logitech.com/press-releases/news-details/2010/THX-Certified-Logitech-Speaker-System-Z623-Ready-to-Rock-the-House/default.aspx",
                "Hệ thống loa 2.1 dành cho máy tính, phim và trò chơi với một loa subwoofer riêng.",
                "Hệ thống loa: 2.1 với subwoofer rời", "Công suất: 200 W RMS", "Chứng nhận: THX");
        add(12, "N/A", "https://www.bose.com/p/headphones/bose-quietcomfort-ultra-headphones/QCUH-HEADPHONEARN.html",
                "Tai nghe chụp tai với chống ồn và Bose Immersive Audio cho trải nghiệm nghe cá nhân.",
                "Kiểu đeo: Chụp tai", "Chống ồn: Chủ động", "Âm thanh không gian: Bose Immersive Audio", "Kết nối: Bluetooth");
        add(13, "N/A", "https://www.jbl.com/FLIP-6-.html",
                "Loa Bluetooth di động với hệ thống hai đường tiếng cho những buổi nghe nhạc ngoài trời.",
                "Chống bụi và nước: IP67", "Thời lượng pin: Tối đa 12 giờ", "Ghép nhiều loa: JBL PartyBoost", "Hệ thống: Hai đường tiếng");
        add(14, "N/A", "https://www.denon.com/en-us/product/wireless-speakers/denon-home-250/137285-01-00-101.html",
                "Loa không dây stereo kích thước vừa, hỗ trợ nghe nhạc đa phòng với HEOS.",
                "Hệ thống loa: 4 củ loa", "Phát đa phòng: HEOS", "Truyền nhạc: AirPlay 2", "Kết nối: Wi-Fi và Bluetooth");
        add(15, "150W RMS", "https://soncamedia.com/products/acnos-cs450",
                "Loa karaoke xách tay có pin Li-ion và ngõ vào optical. Model đã ngừng sản xuất theo hãng.",
                "Kết nối: Bluetooth 5.0", "Ngõ vào: Optical và guitar", "Công suất: 150 W RMS", "Nguồn di động: Pin Li-ion");
    }

    private CatalogContent() { }

    private static void add(int id, String power, String source, String description, String... specs) {
        PRODUCTS.put(id, new Entry(power, source, description, String.join("\n", specs)));
    }

    static boolean has(int id) { return PRODUCTS.containsKey(id); }

    static String power(int id, String fallback) {
        Entry entry = PRODUCTS.get(id);
        return entry == null ? fallback : entry.power();
    }

    static String description(int id) {
        Entry entry = PRODUCTS.get(id);
        return entry == null ? "" : entry.description();
    }

    static String specifications(int id) {
        Entry entry = PRODUCTS.get(id);
        return entry == null ? "" : entry.specifications();
    }

    static String source(int id) {
        Entry entry = PRODUCTS.get(id);
        return entry == null ? "" : entry.source();
    }

    private record Entry(String power, String source, String description, String specifications) {}
}
