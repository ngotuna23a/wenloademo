package model;

import java.util.HashMap;
import java.util.Map;

/** Curated manufacturer information for the original demo catalog. */
public final class CatalogContent {
    private static final Map<String, Entry> PRODUCTS = new HashMap<>();

    static {
        add("Loa Harman Kardon Aura Studio 4", 1, "webp", "N/A", "https://www.harmankardon.com/AURASTUDIO4.html",
                "Âm thanh trong không gian sống, kết hợp vòm trong suốt và ánh sáng theo nhạc.",
                "Kết nối Bluetooth", "5 chủ đề ánh sáng", "Loa subwoofer hướng xuống");
        add("Loa JBL EON ONE Compact", 2, "webp", "N/A", "https://jblpro.com/en/products/eon-one-compact",
                "Hệ thống PA di động dành cho trình diễn, thuyết trình và những buổi gặp gỡ.",
                "Mixer kỹ thuật số 4 kênh", "Pin sạc tích hợp", "Kết nối Bluetooth");
        add("Loa JBL Authentics 300", 3, "webp", "100W", "https://www.jbl.com/AUTHENTICS-300.html",
                "Thiết kế cổ điển cùng kết nối không dây cho việc nghe nhạc tại nhà và di chuyển giữa các phòng.",
                "Wi-Fi và Bluetooth", "Pin lên đến 8 giờ", "Hiệu chỉnh âm thanh tự động");
        add("Loa Bose Portable Smart Speaker", 4, "webp", "N/A", "https://www.bose.com/p/speakers/bose-portable-smart-speaker/PORTSS-SPEAKERWIRELESS.html",
                "Loa thông minh có quai xách, phát nhạc qua Wi-Fi ở nhà và Bluetooth khi di chuyển.",
                "Âm thanh 360 độ", "Pin lên đến 12 giờ", "Kháng nước IPX4");
        add("Loa Denon Home 350", 5, "webp", "N/A", "https://www.denon.com/en-us/product/wireless-speakers/denon-home-350/137286-01-00-101.html",
                "Loa stereo không dây cho không gian nghe nhạc tại nhà, tích hợp hệ sinh thái HEOS.",
                "6 củ loa", "HEOS và AirPlay 2", "Ngõ vào AUX 3,5 mm");
        add("Loa Harman Kardon Go+Play", 6, "webp", "N/A", "https://news.harman.com/releases/harman-kardon-go-%2B-play-to-debut-with-iconic-design-premium-sound-and-wireless-convenience",
                "GO + PLAY thế hệ 2016 với quai xách thép và hệ thống bốn củ loa. Cần đối chiếu thế hệ khi mua.",
                "Phiên bản tham chiếu 2016", "Kết nối Bluetooth", "Quai xách thép không gỉ");
        add("Tai Nghe Sony WH-1000XM5", 7, "webp", "N/A", "https://www.sony.com/electronics/support/wireless-headphones-bluetooth-headphones/wh-1000xm5/specifications",
                "Tai nghe chụp tai chống ồn cho hành trình đi làm, cuộc gọi và thời gian nghe nhạc riêng.",
                "Chống ồn chủ động", "DSEE Extreme", "Điều khiển cảm ứng");
        add("Loa Bluetooth Mini Sony SRS-XB13", 8, "webp", "N/A", "https://www.sony.com/electronics/support/speakers-wireless-speakers/srs-xb13/specifications",
                "Loa Bluetooth nhỏ gọn có dây đeo, phù hợp mang theo trong những chuyến đi.",
                "EXTRA BASS", "Kết nối Bluetooth", "Ghép đôi stereo với hai SRS-XB13");
        add("Tai Nghe Không Dây Apple AirPods Pro (2nd Gen)", 9, "webp", "N/A", "https://support.apple.com/en-us/111851",
                "AirPods Pro 2 với chip H2 và chống ồn chủ động. Ảnh và thông tin tham chiếu bản hộp Lightning 2022.",
                "Chip Apple H2", "Chống ồn chủ động", "Nghe đến 6 giờ mỗi lần sạc");
        add("Loa Kéo Karaoke Nanomax S-1000", 10, "webp", "450W", "https://nanomax.com.vn/loa-keo-nanomax-s-1000/",
                "Loa karaoke di động với loa bass 30 cm và kết nối micro không dây UHF.",
                "Loa bass 30 cm", "Bluetooth 5.0", "Công suất hãng công bố 450W");
        add("Loa Máy Tính Logitech Z623", 11, "webp", "200W RMS", "https://news.logitech.com/press-releases/news-details/2010/THX-Certified-Logitech-Speaker-System-Z623-Ready-to-Rock-the-House/default.aspx",
                "Hệ thống loa 2.1 dành cho máy tính, phim và trò chơi với một loa subwoofer riêng.",
                "Hệ thống 2.1", "Chứng nhận THX", "Công suất 200W RMS");
        add("Tai Nghe Chụp Tai Bose QuietComfort Ultra", 12, "webp", "N/A", "https://www.bose.com/p/headphones/bose-quietcomfort-ultra-headphones/QCUH-HEADPHONEARN.html",
                "Tai nghe chụp tai với chống ồn và Bose Immersive Audio cho trải nghiệm nghe cá nhân.",
                "Chống ồn chủ động", "Bose Immersive Audio", "Kết nối Bluetooth");
        add("Loa Bluetooth JBL Flip 6", 13, "webp", "N/A", "https://www.jbl.com/FLIP-6-.html",
                "Loa Bluetooth di động với hệ thống hai đường tiếng cho những buổi nghe nhạc ngoài trời.",
                "Kháng nước và bụi IP67", "Pin lên đến 12 giờ", "Ghép loa với PartyBoost");
        add("Loa Denon Home 250", 14, "webp", "N/A", "https://www.denon.com/en-us/product/wireless-speakers/denon-home-250/137285-01-00-101.html",
                "Loa không dây stereo kích thước vừa, hỗ trợ nghe nhạc đa phòng với HEOS.",
                "4 củ loa", "HEOS và AirPlay 2", "Wi-Fi và Bluetooth");
        add("Loa Kéo Acnos CS450", 15, "webp", "150W RMS", "https://soncamedia.com/products/acnos-cs450",
                "Loa karaoke xách tay có pin Li-ion và ngõ vào optical. Model đã ngừng sản xuất theo hãng.",
                "Bluetooth 5.0", "Ngõ vào optical và guitar", "Công suất 150W RMS");
    }

    private CatalogContent() { }

    private static void add(String name, int id, String extension, String power, String source,
            String description, String... highlights) {
        PRODUCTS.put(name, new Entry("images/product-" + id + "." + extension, power, source, description, highlights));
    }

    public static String image(String name, String fallback) {
        Entry entry = PRODUCTS.get(name);
        return entry == null ? fallback : entry.image;
    }

    public static String power(String name, String fallback) {
        Entry entry = PRODUCTS.get(name);
        return entry == null ? fallback : entry.power;
    }

    public static String description(String name) {
        Entry entry = PRODUCTS.get(name);
        return entry == null ? "Khám phá thiết bị âm thanh phù hợp với cách bạn nghe nhạc." : entry.description;
    }

    public static String[] highlights(String name) {
        Entry entry = PRODUCTS.get(name);
        return entry == null ? new String[0] : entry.highlights.clone();
    }

    public static String source(String name) {
        Entry entry = PRODUCTS.get(name);
        return entry == null ? "" : entry.source;
    }

    private static final class Entry {
        final String image;
        final String power;
        final String source;
        final String description;
        final String[] highlights;

        Entry(String image, String power, String source, String description, String[] highlights) {
            this.image = image;
            this.power = power;
            this.source = source;
            this.description = description;
            this.highlights = highlights;
        }
    }
}
