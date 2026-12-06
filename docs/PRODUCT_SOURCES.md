# Nguồn sản phẩm và ảnh

Đối chiếu ngày 2026-12-06. CatalogContent gắn nội dung gốc của 15 mẫu với product_id, giữ nguyên khi quản lý đổi tên. Mô tả được viết lại bằng tiếng Việt từ thông tin hãng. Giá hiện tại của ứng dụng là giá mẫu ban đầu của cửa hàng trong seed, chưa đối chiếu thành báo giá bán lẻ tại Việt Nam.

Ảnh là tài sản của các hãng hoặc đơn vị vận hành website nguồn, được lưu local để trình diễn sản phẩm trong portfolio. Danh sách nguồn dưới đây ghi provenance, không xác nhận giấy phép phân phối lại ảnh hoặc sử dụng thương mại. Cần xác nhận quyền sử dụng trước khi phát hành ngoài phạm vi demo.

Các ảnh gốc anh1–anh7 không được tái sử dụng cho catalog mới vì đã phát hiện gắn sai model, gồm anh1 là Bose SoundLink, anh3 là JBL Authentics 500 và anh7 là Aura Studio. Ảnh mới dùng tên product-ID, khớp nguồn model riêng.

Đặc điểm cần lưu ý khi trình bày sản phẩm

- AirPods Pro 2 dùng ảnh/thông số hộp Lightning bản 2022, theo trang Apple Support 111851. Pin tối đa 6 giờ là điều kiện thử của hãng, thay đổi theo cách sử dụng.
- GO + PLAY trong dữ liệu cũ thiếu năm phiên bản. Nội dung/ảnh mới tham chiếu thế hệ 2016, ghi rõ trong mô tả, không dùng Go + Play 3 thay thế.
- ACNOS CS450 theo trang Soncamedia đã ngừng sản xuất. Công suất RMS 150W, khác CS450neo 200W. Không khẳng định tồn kho.
- Nanomax S-1000 công bố tổng công suất 450W và bass 30cm. Không gắn nhãn RMS khi nguồn không nêu RMS.
- Tai nghe, Bose và Denon không bị gán công suất watts suy đoán. Power trả N/A khi chưa xác minh được công suất khuếch đại phù hợp.
- Denon Home 250/350 là loa không dây trong nhà dùng HEOS. Category đã được chuẩn hóa thành “Loa Wi-Fi” trong seed, database demo và bộ lọc.
- Thời lượng pin là mức tối đa hãng công bố, tùy âm lượng, nội dung và tính năng sử dụng.

## Nguồn thông tin kỹ thuật

CatalogContent lưu URL hãng cho từng model. Khách xem thông số trực tiếp trên trang chi tiết. Những nguồn bổ sung để đối chiếu gồm [Aura Studio 4 spec sheet](https://www.harmankardon.com/on/demandware.static/-/Sites-masterCatalog_Harman/default/dwadc9dc78/pdfs/HK_Aura_Studio_4_Spec_Sheet_EN.pdf), [Authentics lineup](https://global.jbl.com/authentics.html), [Logitech Z623 announcement](https://news.logitech.com/press-releases/news-details/2010/THX-Certified-Logitech-Speaker-System-Z623-Ready-to-Rock-the-House/default.aspx), [Sony SRS-XB13 official store](https://store.sony.com.my/products/srs-xb13/).

## Provenance ảnh tải về

Ảnh được mã hóa cho web bằng WebP chất lượng 86, giữ tỷ lệ gốc và giới hạn cạnh lớn nhất 900px. Tổng 15 asset là 759.856 byte. Bản tải gốc được giữ trong TEMP để đối chiếu. Các URL dưới đây là nguồn của nội dung ảnh trước bước mã hóa, không phải đường dẫn ảnh WebP trên website hãng.

| Model | Local asset | Nguon trang | Nguon anh |
| --- | --- | --- | --- |
| Loa Harman Kardon Aura Studio 4 | images/product-1.webp | [Official page](https://www.harmankardon.com/AURASTUDIO4.html) | [Image](https://www.harmankardon.com/on/demandware.static/-/Sites-masterCatalog_Harman/default/dw69e29a75/HK_AURA_STUDIO_4_BLACK_HERO_CLOUD_41834_x7.png) |
| Loa JBL EON ONE Compact | images/product-2.webp | [Official page](https://jblpro.com/en/products/eon-one-compact) | [Image](https://adn.harmanpro.com/productattachment/10076/product_attachment/x_large-3defc6a65261644a7f60b1ed22f93429.webp) |
| Loa JBL Authentics 300 | images/product-3.webp | [Official page](https://www.jbl.com/AUTHENTICS-300.html) | [Image](https://www.jbl.com/on/demandware.static/-/Sites-masterCatalog_Harman/default/dw4bee8397/JBL_AUTHENTICS_300_HERO_42814_x4.png) |
| Loa Bose Portable Smart Speaker | images/product-4.webp | [Official page](https://www.bose.com/p/speakers/bose-portable-smart-speaker/PORTSS-SPEAKERWIRELESS.html) | [Image](https://assets.bosecreative.com/transform/c02e3ed2-ca8a-4f86-a4ed-ae9da2b6cf2c/PHS_Black_003_RGB?io=width:816,height:667,transform:fit) |
| Loa Denon Home 350 | images/product-5.webp | [Official page](https://www.denon.com/en-us/product/wireless-speakers/denon-home-350/137286-01-00-101.html) | [Image](https://www.denon.com/on/demandware.static/-/Sites-master-catalog-soundunited/default/dwa2672e70/denon/PDP_images/WirelessSpeakers/Denon-Home-350_Black/Denon-Home-350-black-angled.png) |
| Loa Harman Kardon Go+Play | images/product-6.webp | [Official page](https://news.harman.com/releases/harman-kardon-go-%2B-play-to-debut-with-iconic-design-premium-sound-and-wireless-convenience) | [Image](https://iprsoftwaremedia.com/214/files/20163/571536d12cfac212c331d342_HK_GO%2BPlay_Black_Hero_x1/HK_GO%2BPlay_Black_Hero_x1_mid.jpg?v=f7d5acd3-9d75-4bab-a162-3915d06bc76b) |
| Tai Nghe Sony WH-1000XM5 | images/product-7.webp | [Official page](https://partners.sony.com.my/products/wh-1000xm5-wireless-noise-cancelling-headphones) | [Image](https://partners.sony.com.my/cdn/shop/files/1_WH-1000XM5_standard_black-Mid_grande.png?v=1771836387) |
| Loa Bluetooth Mini Sony SRS-XB13 | images/product-8.webp | [Official page](https://store.sony.com.my/products/srs-xb13/) | [Image](https://store.sony.com.my/cdn/shop/files/SRS-XB13_Packshot_Square_grande.jpg?v=1794315424) |
| Tai Nghe Không Dây Apple AirPods Pro (2nd Gen) | images/product-9.webp | [Official page](https://support.apple.com/en-us/111851) | [Image](https://cdsassets.apple.com/live/SZLF0YNV/images/sp/111851_sp880-airpods-Pro-2nd-gen.png) |
| Loa Kéo Karaoke Nanomax S-1000 | images/product-10.webp | [Official page](https://nanomax.com.vn/loa-keo-nanomax-s-1000/) | [Image](https://nanomax.com.vn/wp-content/uploads/2023/03/loa-keo-nanomax-s-1000-1-600x600.jpg) |
| Loa Máy Tính Logitech Z623 | images/product-11.webp | [Official page](https://support.logi.com/hc/en-us/articles/360025994454--Product-Gallery-Speaker-System-Z623) | [Image](https://secure.logitech.com/assets/65160/6/marquee-banner.png) |
| Tai Nghe Chụp Tai Bose QuietComfort Ultra | images/product-12.webp | [Official page](https://www.bose.com/p/headphones/bose-quietcomfort-ultra-headphones/QCUH-HEADPHONEARN.html) | [Image](https://assets.bosecreative.com/transform/0030bb24-fa1a-4b4f-acd2-966244b3181b/QCUHLE24_PDP_GALLERY_SF_Sandstone_01_2400x1800?quality=90&amp;io=width:816,height:667,transform:fit) |
| Loa Bluetooth JBL Flip 6 | images/product-13.webp | [Official page](https://www.jbl.com/FLIP-6-.html) | [Image](https://www.jbl.com/on/demandware.static/-/Sites-masterCatalog_Harman/default/dw9e823dce/1_JBL_FLIP6_HERO_BLACK_29391_x2.png) |
| Loa Denon Home 250 | images/product-14.webp | [Official page](https://www.denon.com/en-us/product/wireless-speakers/denon-home-250/137285-01-00-101.html) | [Image](https://www.denon.com/on/demandware.static/-/Sites-master-catalog-soundunited/default/dw36785b90/denon/PDP_images/WirelessSpeakers/Denon-Home-250_Black/Denon-Home-250_Black_Angled.png) |
| Loa Kéo Acnos CS450 | images/product-15.webp | [Official page](https://soncamedia.com/products/acnos-cs450) | [Image](https://product.hstatic.net/200000355219/product/loa-karaoke-acnos-cs450-ksnet450-product_8834daaba2c44ec4afa93ba8a3557ba5_1024x1024.jpg) |

## Các góc ảnh bổ sung

Mỗi mẫu có 3 ảnh local. Ảnh bổ sung giữ tỷ lệ gốc, định dạng WebP, cạnh tối đa 1000 px. Hai cột tương ứng với các file `product-ID-2.webp` và `product-ID-3.webp`.

| ID | Ảnh 2 | Ảnh 3 |
| --- | --- | --- |
| 1 | [Nguồn ảnh](https://www.harmankardon.com/on/demandware.static/-/Sites-masterCatalog_Harman/default/dw1a247539/HK_AURA_STUDIO_4_BLACK_BACK_41849_x2.png) | [Nguồn ảnh](https://www.harmankardon.com/on/demandware.static/-/Sites-masterCatalog_Harman/default/dw22210e87/HK_AURA_STUDIO_4_TOP_MAIN_x1.png) |
| 2 | [Nguồn ảnh](https://adn.harmanpro.com/product_attachments/product_attachments/8904_1728974434/EonOneCompact_3-4_MonitorSide_x_large_2x.webp) | [Nguồn ảnh](https://adn.harmanpro.com/product_attachments/product_attachments/8907_1728974393/EonOneCompact_Detail_Mixer_x_large_2x.webp) |
| 3 | [Nguồn ảnh](https://www.jbl.com/on/demandware.static/-/Sites-masterCatalog_Harman/default/dw23d71df4/JBL_AUTHENTICS_300_BACK_42826_x5.png) | [Nguồn ảnh](https://www.jbl.com/on/demandware.static/-/Sites-masterCatalog_Harman/default/dw52f673e2/JBL_AUTHENTICS_300_RIGHT_42833_x4.png) |
| 4 | [Nguồn ảnh](https://assets.bosecreative.com/transform/44ea5f10-7515-41d9-b121-83cb87ce3c89/PHS_Black_005_RGB?io=width:816,height:667,transform:fit) | [Nguồn ảnh](https://assets.bosecreative.com/transform/fdf8da39-58e7-4054-b32d-1d3c4511483a/PHS_Black_006_RGB?io=width:816,height:667,transform:fit) |
| 5 | [Nguồn ảnh](https://www.denon.com/on/demandware.static/-/Sites-master-catalog-soundunited/default/dw646b0e94/denon/PDP_images/WirelessSpeakers/Denon-Home-350_Black/Denon-Home-350_back-closeup.png) | [Nguồn ảnh](https://www.denon.com/on/demandware.static/-/Sites-master-catalog-soundunited/default/dw15e51133/denon/PDP_images/WirelessSpeakers/Denon-Home-350_Black/Denon-Home-350_top.png) |
| 6 | [Nguồn ảnh](https://www.harmankardon.com/on/demandware.static/-/Sites-masterCatalog_Harman/default/dw6ff27dbc/HK_GO-Play_Black_Back_x1-1606x1606px_dvHAMaster.png) | [Nguồn ảnh](https://www.harmankardon.com/on/demandware.static/-/Sites-masterCatalog_Harman/default/dwc4d30df8/HK_GO-Play_Black_Phone_x2-1606x1606px_dvHAMaster.png) |
| 7 | [Nguồn ảnh](https://hanoicomputercdn.com/media/product/87703_tai_nghe_khong_day_sony_wh1000xm5_bme_mau_den_2.jpg) | [Nguồn ảnh](https://hanoicomputercdn.com/media/product/87703_tai_nghe_khong_day_sony_wh1000xm5_bme_mau_den_3.jpg) |
| 8 | [Nguồn ảnh](https://store.sony.com.my/cdn/shop/products/XB13B2_grande.jpg?v=1698201440) | [Nguồn ảnh](https://store.sony.com.my/cdn/shop/products/XB13B4.jpg?v=1698201440&width=1500) |
| 9 | [Nguồn ảnh](https://www.apple.com/newsroom/images/product/airpods/standard/Apple-AirPods-Pro-2nd-gen-l-and-r-220907_inline.jpg.large.jpg) | [Nguồn ảnh](https://www.apple.com/newsroom/images/product/airpods/standard/Apple-AirPods-Pro-2nd-lanyard-loop-lifestyle-220907_inline.jpg.large.jpg) |
| 10 | [Nguồn ảnh](https://cdn.tgdd.vn/Products/Images/2162/226094/nanomax-s-1000-4-org.jpg) | [Nguồn ảnh](https://cdn.tgdd.vn/Products/Images/2162/226094/nanomax-s-1000-8-org.jpg) |
| 11 | [Nguồn ảnh](https://hanoicomputercdn.com/media/product/10138_loa_logitech_z623__3_.jpg) | [Nguồn ảnh](https://hanoicomputercdn.com/media/product/10138_loa_logitech_z623__4_.jpg) |
| 12 | [Nguồn ảnh](https://assets.bosecreative.com/transform/d45f2620-e463-463e-ba39-4e3e857cba10/SF_QCUH_sandstone_gallery_3_816x612_x2?quality=100&io=width:816,height:667,transform:fit) | [Nguồn ảnh](https://assets.bosecreative.com/transform/bda594a7-d8a6-4e84-8e44-bd07e5ed93a1/SF_QCUH_sandstone_gallery_4_816x612_x2?quality=100&io=width:816,height:667,transform:fit) |
| 13 | [Nguồn ảnh](https://www.jbl.com/on/demandware.static/-/Sites-masterCatalog_Harman/default/dw297ed20e/5_JBL_FLIP6_BACK_BLACK_29418_x2.png) | [Nguồn ảnh](https://www.jbl.com/on/demandware.static/-/Sites-masterCatalog_Harman/default/dwcfc175d8/JBL_FLIP6_TOP_BLACK_29537_x2.png) |
| 14 | [Nguồn ảnh](https://www.denon.com/on/demandware.static/-/Sites-master-catalog-soundunited/default/dwf60dfd60/denon/PDP_images/WirelessSpeakers/Denon-Home-250_Black/Denon-Home-250_Black_back.png) | [Nguồn ảnh](https://www.denon.com/on/demandware.static/-/Sites-master-catalog-soundunited/default/dweca5f459/denon/PDP_images/WirelessSpeakers/Denon-Home-250_Black/Denon-Home-250_Black_ports-and-buttons.png) |
| 15 | [Nguồn ảnh](https://product.hstatic.net/200000355219/product/loa-karaoke-acnos-cs450-ksnet450-trai_7f2046ac836940a1b23281dbf809e311_1024x1024.jpg) | [Nguồn ảnh](https://product.hstatic.net/200000355219/product/loa-karaoke-acnos-cs450-ksnet450-nut_6d0269d99d3f46de813fd4a9088d3cb6_1024x1024.jpg) |

Ảnh bổ sung của WH-1000XM5 và Z623 từ HACOM. Ảnh S-1000 từ Điện máy XANH. Các mẫu còn lại từ các website của hãng.
