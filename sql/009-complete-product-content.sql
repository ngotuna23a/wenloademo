-- Complete manufacturer-based content for the 36 original catalog models.
-- Run after 006. Existing custom descriptions/specs and all gallery values are preserved.
-- Each field is upgraded only when blank or equal to its original seed value.
SET NAMES utf8mb4;
START TRANSACTION;

-- Loa Harman Kardon Aura Studio 4
SET @content_description = 'Aura Studio 4 kết hợp loa nghe nhạc tại nhà với vòm trong suốt và ánh sáng chuyển động theo nhạc. Thiết kế phù hợp đặt trên bàn hoặc kệ trong phòng khách, nơi cả âm thanh và hình dáng sản phẩm đều được chú ý.\n\nHệ thống khuếch đại gồm hai kênh trung cao và một kênh trầm riêng. Năm chủ đề ánh sáng giúp thay đổi bầu không khí khi nghe playlist thư giãn, tiếp khách hoặc tổ chức một buổi gặp gỡ tại nhà.\n\nBạn phát nhạc từ điện thoại qua Bluetooth và cấp nguồn bằng dây điện đi kèm. Khi bố trí loa, nên dành khoảng trống xung quanh để dễ quan sát vòm sáng và thao tác điều khiển.';
SET @content_specs = 'Loại sản phẩm: Loa Bluetooth để bàn\nCông suất khuếch đại: 2 × 15 W RMS + 1 × 100 W RMS\nDải tần: 45 Hz – 20 kHz (-6 dB)\nBluetooth: 4.2\nKhối lượng: 3,6 kg\nChiếu sáng: 5 chủ đề ánh sáng chuyển động theo nhạc\nThiết kế: Vòm trong suốt, họa tiết ánh sáng dạng kim cương\nNguồn điện: Dây nguồn AC\nChia sẻ nhạc: Ghép nối nhiều thiết bị di động\nPhụ kiện nguồn: Dây điện đi kèm';
SET @original_description = 'Âm thanh trong không gian sống, kết hợp vòm trong suốt và ánh sáng theo nhạc.';
SET @original_specs = 'Kết nối: Bluetooth\nChiếu sáng: 5 chủ đề ánh sáng theo nhạc\nÂm trầm: Subwoofer hướng xuống';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.id=1 AND BINARY p.name=BINARY 'Loa Harman Kardon Aura Studio 4' AND p.catalog_key IS NULL
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- Loa JBL EON ONE Compact
SET @content_description = 'JBL EON ONE Compact là hệ thống PA có pin dành cho hát mộc, thuyết trình và biểu diễn nhỏ. Quai xách cùng thiết kế liền khối giúp vận chuyển loa, còn mixer tích hợp cho phép kết nối micro, nhạc cụ và nguồn phát trong cùng một bộ máy.\n\nHai cổng combo nhận micro hoặc tín hiệu line, ngõ hi-Z phục vụ guitar và AUX nhận nhạc nền. Reverb, delay và chorus hỗ trợ xử lý tiếng hát ngay trên hệ thống, phù hợp các buổi trình diễn cần thiết lập gọn.\n\nPin có thể thay mà không cần dụng cụ. Khi chuẩn bị một chương trình dài, bạn có thể dùng điện trực tiếp hoặc bố trí pin dự phòng tương thích, đồng thời kiểm tra mức pin trước khi di chuyển.';
SET @content_specs = 'Hệ thống loa: Hai đường tiếng, woofer 8 inch và tweeter 1 inch\nCông suất đỉnh: 150 W peak\nÁp suất âm tối đa: 112 dB SPL\nDải tần: 37,5 Hz – 20 kHz\nBộ trộn: 4 kênh\nNgõ vào: 2 XLR/TRS combo, 1 hi-Z 6,35 mm, 1 AUX 3,5 mm\nHiệu ứng: Reverb, delay, chorus\nKết nối không dây: Bluetooth, điều khiển và phát nhạc\nThời lượng pin: Tối đa 12 giờ theo thử nghiệm hãng\nThời gian sạc: 2,5 giờ khi không phát tín hiệu, 6 giờ khi đang phát\nKích thước R × C × S: 255 × 399 × 291 mm\nKhối lượng: 8 kg';
SET @original_description = 'Hệ thống PA di động dành cho trình diễn, thuyết trình và những buổi gặp gỡ.';
SET @original_specs = 'Bộ trộn: Mixer kỹ thuật số 4 kênh\nNguồn điện: Pin sạc tích hợp\nKết nối không dây: Bluetooth';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.id=2 AND BINARY p.name=BINARY 'Loa JBL EON ONE Compact' AND p.catalog_key IS NULL
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- Loa JBL Authentics 300
SET @content_description = 'JBL Authentics 300 mang dáng vẻ loa cổ điển với lưới Quadrex, quai kim loại và pin sạc tích hợp. Đây là lựa chọn cho người muốn nghe nhạc trong nhiều phòng nhưng vẫn giữ thao tác điều khiển trực tiếp ngay trên loa.\n\nHệ thống công suất 100 W phối hợp hai tweeter với một woofer để phát nhạc stereo. Kết nối Wi-Fi phục vụ truyền nhạc tại nhà, còn Bluetooth và ngõ audio in thuận tiện khi đổi nguồn phát hoặc sử dụng thiết bị khác.\n\nBạn có thể mang loa từ phòng khách sang góc làm việc bằng quai xách. Các chức năng trực tuyến và trợ lý giọng nói phụ thuộc dịch vụ, thiết lập mạng và khu vực sử dụng, vì vậy nên kiểm tra tính tương thích khi cài đặt.';
SET @content_specs = 'Công suất: 100 W RMS tại THD 1%\nHệ thống loa: 2 tweeter 25 mm và 1 woofer 133 mm\nDải tần: 45 Hz – 20 kHz (-6 dB)\nKết nối: Wi-Fi, Bluetooth, Ethernet và audio in\nWi-Fi: 802.11 a/b/g/n/ac/ax, băng tần 2,4 và 5 GHz\nThời lượng pin: Tối đa 8 giờ theo công bố hãng\nHiệu chỉnh âm: Tự động theo môi trường đặt loa\nKích thước R × C × S: 342 × 195,6 × 180,3 mm\nKhối lượng: 4,9 kg\nNguồn điện: AC 100–240 V, 50/60 Hz\nThiết kế: Quai xách kim loại, lưới Quadrex\nCổng USB: Chức năng phát USB tùy phiên bản thị trường';
SET @original_description = 'Thiết kế cổ điển cùng kết nối không dây cho việc nghe nhạc tại nhà và di chuyển giữa các phòng.';
SET @original_specs = 'Công suất: 100 W\nKết nối: Wi-Fi và Bluetooth\nThời lượng pin: Tối đa 8 giờ\nHiệu chỉnh: Tự động theo phòng nghe';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.id=3 AND BINARY p.name=BINARY 'Loa JBL Authentics 300' AND p.catalog_key IS NULL
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- Loa Bose Portable Smart Speaker
SET @content_description = 'Bose Portable Smart Speaker là loa có quai xách cho nhu cầu nghe nhạc tại nhà và mang theo giữa các không gian. Âm thanh lan tỏa xung quanh giúp loa phù hợp đặt trên bàn trong những buổi trò chuyện hoặc nghe nhạc thư giãn.\n\nKhi có Wi-Fi, loa kết nối ứng dụng Bose, AirPlay 2 và hệ thống âm thanh đa phòng tương thích. Bluetooth cho phép phát âm thanh trực tiếp từ điện thoại, tiện dùng với video, bản ghi hoặc nhạc lưu trong thiết bị.\n\nLoa có pin sạc và cổng USB-C. Chuẩn IPX4 hỗ trợ chống nước bắn trong sinh hoạt. Hãy bố trí nơi sạc khô ráo và kiểm tra dịch vụ giọng nói theo khu vực nếu bạn muốn điều khiển loa bằng khẩu lệnh.';
SET @content_specs = 'Loại sản phẩm: Loa thông minh di động\nPhạm vi phát âm: Âm thanh 360°\nKết nối: Wi-Fi và Bluetooth 4.2\nTruyền nhạc: Apple AirPlay 2\nỨng dụng: Bose Music\nThời lượng pin: Tối đa 12 giờ theo thử nghiệm hãng\nCổng sạc: USB-C\nKháng nước bắn: IPX4\nKhối lượng: Khoảng 1,06 kg (2,34 lb)\nKích thước C × R × S: 7,54 × 4,69 × 4,09 inch\nTiện ích: Micro tích hợp, phát đa phòng và SimpleSync\nDi chuyển: Quai xách tích hợp';
SET @original_description = 'Loa thông minh có quai xách, phát nhạc qua Wi-Fi ở nhà và Bluetooth khi di chuyển.';
SET @original_specs = 'Phạm vi phát âm: 360°\nThời lượng pin: Tối đa 12 giờ\nKháng nước: IPX4\nKết nối: Wi-Fi và Bluetooth';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.id=4 AND BINARY p.name=BINARY 'Loa Bose Portable Smart Speaker' AND p.catalog_key IS NULL
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- Loa Denon Home 350
SET @content_description = 'Denon Home 350 là loa stereo không dây dành cho phòng khách và không gian nghe nhạc tại nhà. Hệ thống sáu củ loa được đặt trong một thân loa, giúp bố trí dàn nghe nhạc gọn mà vẫn có nhiều lựa chọn nguồn phát.\n\nHEOS hỗ trợ quản lý nhạc và nhóm các thiết bị tương thích trong nhiều phòng. Bạn có thể truyền nhạc bằng AirPlay 2, kết nối Bluetooth hoặc sử dụng mạng dây khi vị trí đặt loa đã có sẵn Ethernet.\n\nUSB và AUX 3,5 mm mở rộng khả năng sử dụng với thư viện nhạc lưu trữ hoặc nguồn âm thanh analog. Loa dùng điện AC, vì vậy nên lựa chọn vị trí gần ổ cắm và có đường mạng ổn định cho các tính năng trực tuyến.';
SET @content_specs = 'Loại sản phẩm: Loa stereo không dây gia đình\nHệ thống củ loa: 6 củ loa\nĐa phòng: HEOS built-in\nKết nối không dây: Wi-Fi 2,4/5 GHz và Bluetooth\nTruyền nhạc: Apple AirPlay 2\nNgõ vào analog: AUX 3,5 mm\nKết nối mạng dây: RJ-45 Ethernet\nUSB: Phát nhạc từ thiết bị lưu trữ USB\nKích thước R × C × S: 380 × 225 × 180 mm\nKhối lượng: 6,3 kg\nNguồn điện: AC 100–240 V, 50/60 Hz\nMàu hãng công bố: Đen và trắng';
SET @original_description = 'Loa stereo không dây cho không gian nghe nhạc tại nhà, tích hợp hệ sinh thái HEOS.';
SET @original_specs = 'Hệ thống loa: 6 củ loa\nPhát đa phòng: HEOS\nTruyền nhạc: AirPlay 2\nNgõ vào: AUX 3,5 mm';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.id=5 AND BINARY p.name=BINARY 'Loa Denon Home 350' AND p.catalog_key IS NULL
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- Loa Harman Kardon Go+Play
SET @content_description = 'Harman Kardon GO + PLAY trong danh mục này là phiên bản ra mắt năm 2016. Kiểu dáng bo tròn và quai thép không gỉ tạo nên một loa xách tay có thể đặt trong phòng khách, góc làm việc hoặc mang sang không gian khác khi cần.\n\nHệ thống bốn củ loa phát nhạc từ thiết bị Bluetooth. Pin sạc tích hợp hỗ trợ nghe nhạc khi di chuyển trong nhà, còn quai xách giúp cầm loa chắc tay và thuận tiện hơn khi thay đổi vị trí đặt.\n\nLoa có chức năng đàm thoại nhờ micro kép, cùng khả năng sạc thiết bị qua USB. Trước một buổi nghe nhạc dài, bạn nên sạc đầy pin và chuẩn bị nguồn điện để có thể tiếp tục sử dụng khi cần.';
SET @content_specs = 'Phiên bản: GO + PLAY thế hệ 2016\nLoại sản phẩm: Loa Bluetooth xách tay\nHệ thống củ loa: 2 woofer 90 mm và 2 tweeter 20 mm\nKết nối: Bluetooth 4.1\nThời lượng pin: Tối đa 8 giờ theo công bố hãng\nQuai xách: Thép không gỉ\nĐàm thoại: Micro kép, hỗ trợ giảm nhiễu và tiếng vọng\nUSB: Sạc thiết bị di động\nChia sẻ nguồn nhạc: Kết nối tối đa 3 thiết bị theo công bố ra mắt\nGhép loa: Wireless Dual Sound với loa tương thích\nKích thước R × C × S: 417,5 × 211,5 × 181,5 mm\nKhối lượng: 3433 g';
SET @original_description = 'GO + PLAY thế hệ 2016 với quai xách thép và hệ thống bốn củ loa.';
SET @original_specs = 'Thế hệ: GO + PLAY 2016\nKết nối: Bluetooth\nQuai xách: Thép không gỉ\nThời lượng pin: Tối đa 8 giờ';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.id=6 AND BINARY p.name=BINARY 'Loa Harman Kardon Go+Play' AND p.catalog_key IS NULL
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- Tai Nghe Sony WH-1000XM5
SET @content_description = 'Sony WH-1000XM5 là tai nghe chụp tai không dây dành cho đi làm, nghe nhạc riêng và gọi điện. Thiết kế ôm quanh tai kết hợp chống ồn giúp người dùng tập trung hơn khi nghe nội dung trong môi trường có nhiều âm thanh xung quanh.\n\nDSEE Extreme hỗ trợ xử lý âm thanh, trong khi chế độ Ambient Sound giúp điều chỉnh lượng âm thanh môi trường đi vào tai nghe. Cảm ứng trên earcup cho phép thay đổi âm lượng và thao tác phát nhạc mà không cần cầm điện thoại liên tục.\n\nTai nghe hỗ trợ Bluetooth cùng dây âm thanh có thể tháo rời. Khi chuẩn bị cho chuyến đi dài, bạn có thể sạc qua USB và lựa chọn chế độ chống ồn phù hợp để cân đối thời lượng sử dụng.';
SET @content_specs = 'Kiểu đeo: Over-ear, closed dynamic\nKết nối: Bluetooth và dây stereo mini jack\nCodec Bluetooth: SBC, AAC và LDAC\nChống ồn: Chủ động, có chế độ Ambient Sound\nXử lý âm thanh: DSEE Extreme\nĐiều khiển âm lượng: Cảm ứng\nThời lượng nghe nhạc: Tối đa 30 giờ khi bật NC, 40 giờ khi tắt NC\nThời gian sạc: Khoảng 3,5 giờ\nSạc: USB\nKhối lượng: Khoảng 250 g (8,82 oz)\nDải tần có dây: 4 Hz – 40 kHz theo JEITA\nCáp âm thanh: Có thể tháo rời, dài khoảng 1,2 m';
SET @original_description = 'Tai nghe chụp tai chống ồn cho hành trình đi làm, cuộc gọi và thời gian nghe nhạc riêng.';
SET @original_specs = 'Kiểu đeo: Chụp tai\nChống ồn: Chủ động\nXử lý tín hiệu: DSEE Extreme\nĐiều khiển: Cảm ứng trên tai nghe';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.id=7 AND BINARY p.name=BINARY 'Tai Nghe Sony WH-1000XM5' AND p.catalog_key IS NULL
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- Loa Bluetooth Mini Sony SRS-XB13
SET @content_description = 'Sony SRS-XB13 là loa Bluetooth nhỏ gọn có dây đeo cho việc nghe nhạc hằng ngày và mang theo trong hành lý. Hình dáng trụ giúp đặt loa trên bàn hoặc gắn vào đồ dùng cá nhân khi thay đổi không gian nghe.\n\nCủ loa toàn dải kết hợp hệ thống EXTRA BASS phục vụ nhu cầu nghe nhạc từ điện thoại. Nếu có hai loa SRS-XB13, bạn có thể thiết lập cặp stereo để tạo hai kênh trái phải trong một góc nghe nhạc nhỏ.\n\nPin sạc tích hợp cho thời gian nghe dài theo thử nghiệm hãng, còn USB-C giúp việc sạc thuận tiện. Loa có chức năng rảnh tay cho cuộc gọi, phù hợp khi điện thoại đang đặt xa hoặc bạn cần trao đổi trong lúc làm việc.';
SET @content_specs = 'Loại sản phẩm: Loa Bluetooth di động\nCủ loa: Toàn dải 46 mm\nÂm trầm: EXTRA BASS\nBluetooth: 4.2\nCodec: SBC và AAC\nProfile Bluetooth: A2DP, AVRCP, HFP, HSP\nThời lượng pin: Khoảng 16 giờ theo thử nghiệm hãng\nCổng sạc: USB-C\nĐàm thoại rảnh tay: Có\nGhép stereo: Dùng 2 loa SRS-XB13\nKhối lượng: Khoảng 255 g (9 oz)\nNguồn điện: Pin sạc tích hợp';
SET @original_description = 'Loa Bluetooth nhỏ gọn có dây đeo, phù hợp mang theo trong những chuyến đi.';
SET @original_specs = 'Tăng cường âm trầm: EXTRA BASS\nKết nối: Bluetooth\nGhép stereo: Cần hai loa SRS-XB13';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.id=8 AND BINARY p.name=BINARY 'Loa Bluetooth Mini Sony SRS-XB13' AND p.catalog_key IS NULL
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- Tai Nghe Không Dây Apple AirPods Pro (2nd Gen)
SET @content_description = 'AirPods Pro 2 trong danh mục là phiên bản năm 2022 với hộp sạc MagSafe dùng cổng Lightning. Tai nghe in-ear có nút silicone nhiều kích cỡ, phục vụ nghe nhạc, gọi điện và chuyển đổi giữa các thiết bị Apple tương thích.\n\nChip H2 xử lý chống ồn chủ động, Adaptive Transparency và âm thanh thích ứng theo cách đeo. Spatial Audio cá nhân hóa có theo dõi chuyển động đầu hoạt động với nội dung, phần cứng và phần mềm được hỗ trợ.\n\nBạn có thể điều chỉnh âm lượng bằng thao tác vuốt trên thân tai nghe. Hộp sạc hỗ trợ MagSafe, sạc Qi và cáp Lightning, đồng thời bổ sung pin cho nhiều lượt nghe trong ngày. Thời gian thực tế phụ thuộc âm lượng, cuộc gọi và tính năng đang bật.';
SET @content_specs = 'Phiên bản: AirPods Pro 2, năm 2022\nBộ xử lý: Apple H2, hộp sạc dùng chip U1\nKiểu đeo: In-ear với nút tai silicone XS/S/M/L\nChống ồn: Active Noise Cancellation\nNghe môi trường: Adaptive Transparency\nBluetooth: 5.3\nÂm thanh: Spatial Audio cá nhân hóa với theo dõi đầu, cần thiết bị và nội dung tương thích\nThời gian nghe: Tối đa 6 giờ mỗi lần sạc, 5,5 giờ khi bật Spatial Audio và theo dõi đầu\nTổng thời gian nghe với hộp: Tối đa 30 giờ theo thử nghiệm hãng\nHộp sạc: MagSafe, Qi, Apple Watch và cổng Lightning\nKháng mồ hôi và nước: IPX4 cho tai nghe và hộp\nĐiều khiển: Cảm ứng trên thân, vuốt để chỉnh âm lượng';
SET @original_description = 'AirPods Pro 2 với chip H2 và chống ồn chủ động. Đi kèm hộp sạc MagSafe với cổng Lightning, phiên bản 2022.';
SET @original_specs = 'Phiên bản: AirPods Pro 2 (2022)\nBộ xử lý: Apple H2\nHộp sạc: MagSafe với cổng Lightning\nChống ồn: Chủ động\nThời gian nghe: Tối đa 6 giờ mỗi lần sạc';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.id=9 AND BINARY p.name=BINARY 'Tai Nghe Không Dây Apple AirPods Pro (2nd Gen)' AND p.catalog_key IS NULL
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- Loa Kéo Karaoke Nanomax S-1000
SET @content_description = 'Nanomax S-1000 là loa karaoke di động sử dụng bass 30 cm và loa treble còi. Kiểu loa kéo phù hợp cho những buổi hát cùng gia đình, gặp gỡ bạn bè hoặc các hoạt động cần di chuyển thiết bị giữa nhiều vị trí.\n\nBluetooth cho phép nhận nhạc từ điện thoại, trong khi USB và thẻ SD phục vụ các bản nhạc lưu sẵn. Bạn có thể kết nối micro không dây UHF hoặc dùng cổng micro có dây, đồng thời ghép guitar vào ngõ riêng khi biểu diễn.\n\nLoa hoạt động bằng điện AC hoặc ắc quy. Thời lượng và thời gian sạc thay đổi theo cách sử dụng, vì vậy nên kiểm tra nguồn trước buổi hát và bố trí loa ổn định để dễ điều chỉnh âm lượng, tiếng nhạc và tiếng micro.';
SET @content_specs = 'Model: S-1000\nCông suất hãng công bố: 450 W\nHệ thống loa: 2 loa, 2 đường tiếng\nLoa bass: 30 cm\nLoa treble: Treble còi\nBluetooth: 5.0\nMicro không dây: Băng tần UHF\nNguồn phát lưu trữ: USB và thẻ nhớ SD\nNgõ vào: 2 cổng micro 6,5 mm và cổng guitar\nNguồn điện: AC 220 V hoặc ắc quy\nThời lượng và sạc: Khoảng 4–6 giờ sử dụng, khoảng 5–8 giờ sạc\nKích thước và khối lượng: 42 × 41 × 72 cm, 23,5 kg';
SET @original_description = 'Loa karaoke di động với loa bass 30 cm và kết nối micro không dây UHF.';
SET @original_specs = 'Loa bass: 30 cm\nKết nối: Bluetooth 5.0\nCông suất hãng công bố: 450 W\nMicro: Không dây UHF';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.id=10 AND BINARY p.name=BINARY 'Loa Kéo Karaoke Nanomax S-1000' AND p.catalog_key IS NULL
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- Loa Máy Tính Logitech Z623
SET @content_description = 'Logitech Z623 là bộ loa máy tính 2.1 gồm hai loa vệ tinh và một subwoofer riêng. Bộ loa phù hợp cho góc giải trí dùng máy tính, xem phim hoặc chơi game, đặc biệt khi bạn muốn bổ sung âm trầm rõ ràng từ một thùng loa độc lập.\n\nHệ thống đạt chứng nhận THX và có tổng công suất 200 W RMS. Các ngõ RCA và 3,5 mm cho phép kết nối nhiều nguồn âm thanh analog, thuận tiện với máy tính, máy nghe nhạc hoặc thiết bị giải trí có cổng phù hợp.\n\nNút nguồn, âm lượng và bass được bố trí trên loa vệ tinh bên phải. Khi sắp xếp bàn làm việc, hãy đặt hai loa hai bên màn hình và chọn vị trí đủ thoáng cho subwoofer để dễ đi dây và tiếp cận các nút điều chỉnh.';
SET @content_specs = 'Cấu hình: 2.1, gồm 2 loa vệ tinh và 1 subwoofer\nChứng nhận: THX Multimedia\nTổng công suất liên tục: 200 W RMS\nCông suất đỉnh: 400 W peak\nCông suất subwoofer: 130 W RMS\nCông suất loa vệ tinh: 2 × 35 W RMS\nDải tần: 35 Hz – 20 kHz\nNgõ vào: 2 cổng 3,5 mm và 1 cặp RCA\nNgõ ra tai nghe: Có\nĐiều khiển: Nguồn, âm lượng và bass trên loa vệ tinh phải';
SET @original_description = 'Hệ thống loa 2.1 dành cho máy tính, phim và trò chơi với một loa subwoofer riêng.';
SET @original_specs = 'Hệ thống loa: 2.1 với subwoofer rời\nCông suất: 200 W RMS\nChứng nhận: THX';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.id=11 AND BINARY p.name=BINARY 'Loa Máy Tính Logitech Z623' AND p.catalog_key IS NULL
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- Tai Nghe Chụp Tai Bose QuietComfort Ultra
SET @content_description = 'Bose QuietComfort Ultra trong danh mục là tai nghe chụp tai thế hệ đầu ra mắt năm 2023. Sản phẩm kết hợp chống ồn chủ động với Bose Immersive Audio, phù hợp nghe nhạc cá nhân, đi lại và làm việc ở nơi có nhiều âm thanh nền.\n\nCác chế độ Quiet, Aware và Immersion cho phép đổi cách nghe tùy tình huống. Bạn có thể ưu tiên sự tập trung khi làm việc, nghe thêm âm thanh xung quanh khi cần giao tiếp hoặc thử hiệu ứng không gian với nội dung yêu thích.\n\nTai nghe hỗ trợ sạc qua USB-C và sử dụng ứng dụng Bose để thiết lập. Pin đạt tối đa 24 giờ khi tắt Immersive Audio hoặc 18 giờ khi bật tính năng này theo thử nghiệm hãng. Trước chuyến đi, nên kiểm tra pin và chuẩn bị cáp sạc.';
SET @content_specs = 'Phiên bản: QuietComfort Ultra Headphones, thế hệ đầu 2023\nKiểu đeo: Chụp tai over-ear\nChống ồn: Chủ động\nChế độ nghe: Quiet, Aware và Immersion\nÂm thanh không gian: Bose Immersive Audio\nỨng dụng: Bose app\nThời lượng pin: Tối đa 24 giờ khi tắt Immersive Audio\nPin với Immersive Audio: Tối đa 18 giờ\nThời gian sạc: Tối đa khoảng 3 giờ\nSạc nhanh: 15 phút cho tối đa 2,5 giờ nghe khi tắt Immersive Audio\nCổng sạc: USB-C\nKết nối âm thanh: Bluetooth và cáp âm thanh tương thích';
SET @original_description = 'Tai nghe chụp tai với chống ồn và Bose Immersive Audio cho trải nghiệm nghe cá nhân.';
SET @original_specs = 'Kiểu đeo: Chụp tai\nChống ồn: Chủ động\nÂm thanh không gian: Bose Immersive Audio\nKết nối: Bluetooth';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.id=12 AND BINARY p.name=BINARY 'Tai Nghe Chụp Tai Bose QuietComfort Ultra' AND p.catalog_key IS NULL
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- Loa Bluetooth JBL Flip 6
SET @content_description = 'JBL Flip 6 là loa Bluetooth di động có hệ thống hai đường tiếng cho nhu cầu nghe nhạc hằng ngày. Thiết kế nhỏ gọn giúp đặt loa trên bàn, mang theo trong ba lô hoặc sử dụng trong những buổi gặp gỡ ngoài trời.\n\nWoofer dạng racetrack đảm nhiệm dải trung trầm, tweeter riêng tái tạo dải cao và hai màng cộng hưởng hỗ trợ âm bass. PartyBoost cho phép ghép nhiều loa JBL tương thích khi cần mở rộng không gian nghe nhạc.\n\nPin sạc tích hợp đạt tối đa 12 giờ theo thử nghiệm hãng và chuẩn IP67 hỗ trợ sử dụng trong môi trường có bụi hoặc nước. Bạn nên sạc qua USB-C tại nơi khô ráo và kiểm tra pin trước mỗi chuyến đi.';
SET @content_specs = 'Công suất: 30 W\nHệ thống loa: Hai đường tiếng, woofer racetrack và tweeter riêng\nMàng cộng hưởng: Hai màng bass thụ động\nDải tần: 63 Hz – 20 kHz\nBluetooth: 5.1\nGhép nhiều loa: JBL PartyBoost với loa tương thích\nThời lượng pin: Tối đa 12 giờ theo thử nghiệm hãng\nThời gian sạc: Khoảng 2,5 giờ\nKháng bụi và nước: IP67\nKích thước R × C × S: 178 × 68 × 72 mm\nKhối lượng: 0,55 kg\nCổng sạc: USB-C';
SET @original_description = 'Loa Bluetooth di động với hệ thống hai đường tiếng cho những buổi nghe nhạc ngoài trời.';
SET @original_specs = 'Chống bụi và nước: IP67\nThời lượng pin: Tối đa 12 giờ\nGhép nhiều loa: JBL PartyBoost\nHệ thống: Hai đường tiếng';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.id=13 AND BINARY p.name=BINARY 'Loa Bluetooth JBL Flip 6' AND p.catalog_key IS NULL
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- Loa Denon Home 250
SET @content_description = 'Denon Home 250 là loa stereo không dây kích thước vừa cho phòng ngủ, phòng khách hoặc góc làm việc. Bốn củ loa nằm trong một thân máy, giúp bố trí hệ thống nghe nhạc tại nhà thuận tiện và hạn chế dây kết nối giữa nhiều loa rời.\n\nHEOS hỗ trợ phát nhạc và nhóm các thiết bị tương thích trong nhiều phòng. Bạn có thể truyền nội dung bằng AirPlay 2, Bluetooth hoặc kết nối mạng qua Wi-Fi và Ethernet tùy vị trí đặt loa trong nhà.\n\nNgõ AUX 3,5 mm và cổng USB mở rộng lựa chọn nguồn nhạc. Loa dùng điện AC, vì vậy nên đặt gần ổ cắm và kiểm tra đường truyền mạng để thao tác ứng dụng, truy cập thư viện nhạc và phát các dịch vụ trực tuyến ổn định.';
SET @content_specs = 'Loại sản phẩm: Loa stereo không dây gia đình\nHệ thống củ loa: 4 củ loa\nĐa phòng: HEOS built-in\nKết nối không dây: Wi-Fi 2,4/5 GHz và Bluetooth\nTruyền nhạc: Apple AirPlay 2\nNgõ vào analog: AUX 3,5 mm\nMạng dây: RJ-45 Ethernet\nUSB: Phát nhạc từ thiết bị lưu trữ USB\nKích thước R × C × S: 295 × 216 × 120 mm\nKhối lượng: 3,7 kg\nNguồn điện: AC 100–240 V, 50/60 Hz\nMàu hãng công bố: Đen và trắng';
SET @original_description = 'Loa không dây stereo kích thước vừa, hỗ trợ nghe nhạc đa phòng với HEOS.';
SET @original_specs = 'Hệ thống loa: 4 củ loa\nPhát đa phòng: HEOS\nTruyền nhạc: AirPlay 2\nKết nối: Wi-Fi và Bluetooth';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.id=14 AND BINARY p.name=BINARY 'Loa Denon Home 250' AND p.catalog_key IS NULL
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- Loa Kéo Acnos CS450
SET @content_description = 'ACNOS CS450 là loa karaoke xách tay có thùng gỗ và pin Li-ion, hướng đến những buổi hát gia đình hoặc gặp gỡ ngoài trời. Danh mục này sử dụng đúng model CS450 đã được hãng công bố ngừng sản xuất.\n\nHai loa full và ba loa tweeter phối hợp với công suất 150 W RMS để phát nhạc và giọng hát. Bluetooth nhận nội dung từ điện thoại, còn ngõ optical giúp kết nối âm thanh từ TV có cổng tương thích trong bộ karaoke tại nhà.\n\nLoa có ngõ guitar, USB MP3 và các cổng line để mở rộng nguồn âm. Bạn có thể dùng pin khi cần di chuyển hoặc cấp điện AC cho buổi hát dài, đồng thời bố trí quai xách và dây kết nối gọn trước khi sử dụng.';
SET @content_specs = 'Model: CS450, hãng đã công bố ngừng sản xuất\nThùng loa: Thùng gỗ có quai xách\nCủ loa: 2 loa full 16 cm và 3 tweeter\nCông suất: 150 W RMS, 750 W PMPO theo hãng\nBluetooth: 5.0\nPin: Li-ion 12 V – 6 Ah, 76,8 Wh theo bảng thông số hãng\nNguồn điện: AC 110–240 V, 50/60 Hz\nNgõ vào: USB MP3, optical, line in và guitar 6,35 mm\nNgõ ra: Line out\nMicro tiêu chuẩn: 2 micro không dây UHF, model phụ kiện tùy cấu hình\nKích thước R × C × S: 465 × 255 × 260 mm\nKhối lượng: 13 kg';
SET @original_description = 'Loa karaoke xách tay có pin Li-ion và ngõ vào optical. Model đã ngừng sản xuất theo hãng.';
SET @original_specs = 'Kết nối: Bluetooth 5.0\nNgõ vào: Optical và guitar\nCông suất: 150 W RMS\nNguồn di động: Pin Li-ion';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.id=15 AND BINARY p.name=BINARY 'Loa Kéo Acnos CS450' AND p.catalog_key IS NULL
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- expanded-charge5
SET @content_description = 'JBL Charge 5 là loa Bluetooth di động kết hợp pin sạc với khả năng sạc dự phòng cho thiết bị khác. Kích thước gọn giúp đặt loa trên bàn hoặc mang theo trong các buổi dã ngoại, gặp gỡ bạn bè và chuyến đi ngắn.\n\nHệ thống gồm củ loa trung trầm, tweeter riêng và hai màng cộng hưởng thụ động. PartyBoost cho phép ghép với các loa JBL tương thích để mở rộng âm thanh, trong khi chuẩn IP67 hỗ trợ sử dụng ở môi trường có bụi hoặc nước.\n\nMột lần sạc đạt tối đa 20 giờ theo thử nghiệm hãng. Bạn nên dự trù thời lượng theo âm lượng thực tế và lượng điện dùng để sạc điện thoại, đồng thời kiểm tra cổng sạc khô ráo trước khi kết nối nguồn.';
SET @content_specs = 'Công suất: 40 W\nHệ thống loa: Củ loa trung trầm, tweeter riêng, 2 màng bass thụ động\nDải tần: 60 Hz – 20 kHz\nBluetooth: 5.1\nThời lượng pin: Tối đa 20 giờ theo thử nghiệm hãng\nThời gian sạc: Khoảng 4 giờ\nKháng bụi và nước: IP67\nGhép nhiều loa: JBL PartyBoost\nSạc thiết bị ngoài: Powerbank tích hợp\nKích thước R × C × S: 220 × 96 × 93 mm\nKhối lượng: 0,96 kg\nCổng sạc: USB-C';
SET @original_description = 'Loa di động có pin dài và sạc dự phòng, thích hợp mang nhạc đến những buổi gặp gỡ ngoài trời.';
SET @original_specs = 'Kết nối: Bluetooth\nThời lượng pin: Tối đa 20 giờ\nKháng bụi và nước: IP67\nGhép nhiều loa: JBL PartyBoost';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.catalog_key='expanded-charge5'
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- expanded-xtreme4
SET @content_description = 'JBL Xtreme 4 là loa di động có dây đeo vai, phù hợp những buổi nghe nhạc ngoài trời và các hoạt động cần mang loa theo. Thiết kế IP67 kết hợp pin dài giúp bố trí âm nhạc linh hoạt trong chuyến đi hoặc khi tụ tập bạn bè.\n\nHai woofer và hai tweeter tạo hệ thống âm thanh stereo, có AI Sound Boost hỗ trợ xử lý khi phát nhạc. Bạn có thể ghép hai Xtreme 4 thành cặp stereo hoặc nối với các loa JBL tương thích bằng Auracast để phủ âm trên khu vực rộng hơn.\n\nLoa tích hợp sạc dự phòng cho thiết bị di động và đạt tối đa 24 giờ phát nhạc theo thử nghiệm hãng. Công suất khi dùng pin khác với khi cấp điện, vì vậy hãy chọn nguồn phù hợp với thời lượng buổi nghe.';
SET @content_specs = 'Khuếch đại khi dùng điện: 2 × 30 W woofer + 2 × 20 W tweeter RMS\nKhuếch đại khi dùng pin: 2 × 20 W woofer + 2 × 15 W tweeter RMS\nDải tần: 44 Hz – 20 kHz\nBluetooth: 5.3\nGhép loa: Stereo 2 Xtreme 4 hoặc Auracast với loa tương thích\nXử lý âm: AI Sound Boost\nThời lượng pin: Tối đa 24 giờ ở chế độ thường theo hãng\nThời gian sạc: Khoảng 3,5 giờ\nKháng bụi và nước: IP67\nTiện ích: Sạc dự phòng, dây đeo vai\nKích thước R × C × S: 297 × 149 × 141 mm\nKhối lượng: 2,1 kg';
SET @original_description = 'Loa Bluetooth có dây đeo vai và AI Sound Boost, kết hợp khả năng phát nhạc dài với thiết kế mang theo.';
SET @original_specs = 'Kết nối: Bluetooth\nThời lượng pin: Tối đa 24 giờ ở chế độ thường\nGhép nhiều loa: Auracast\nTiện ích: Sạc dự phòng tích hợp';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.catalog_key='expanded-xtreme4'
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- expanded-go4
SET @content_description = 'JBL Go 4 là loa Bluetooth cỡ nhỏ có quai treo tích hợp, dễ mang theo trong túi hoặc đặt tại góc làm việc. Sản phẩm phục vụ nghe nhạc cá nhân, podcast và các chuyến đi ngắn khi bạn cần một loa có kích thước vừa lòng bàn tay.\n\nCủ loa 45 mm đi cùng công suất 4,2 W và kết nối Bluetooth 5.3. Bạn có thể ghép hai Go 4 thành cặp stereo hoặc dùng Auracast với các loa JBL tương thích khi muốn chia sẻ cùng một nội dung ở nhiều vị trí.\n\nChuẩn IP67 hỗ trợ sử dụng trong môi trường có bụi và nước. Thời lượng pin thông thường đạt tối đa 7 giờ theo hãng, vì vậy nên kiểm tra mức pin và chuẩn bị cáp USB-C trước khi mang loa đi cả ngày.';
SET @content_specs = 'Công suất: 4,2 W RMS\nCủ loa: 45 mm\nDải tần: 90 Hz – 20 kHz\nBluetooth: 5.3\nPin: Li-ion polymer 3,23 Wh, tương đương 850 mAh ở 3,8 V\nThời lượng pin: Tối đa 7 giờ ở chế độ thường theo hãng\nThời gian sạc: Khoảng 3 giờ\nKháng bụi và nước: IP67\nGhép loa: Stereo 2 Go 4 hoặc Auracast với loa tương thích\nKích thước R × C × S: 94 × 78 × 42 mm\nKhối lượng: 0,19 kg\nCổng sạc: USB-C';
SET @original_description = 'Loa nhỏ gọn có quai treo, dành cho góc làm việc, chuyến đi ngắn và nghe nhạc hằng ngày.';
SET @original_specs = 'Kết nối: Bluetooth\nThời lượng pin: Tối đa 7 giờ ở chế độ thường\nKháng bụi và nước: IP67\nGhép nhiều loa: Auracast';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.catalog_key='expanded-go4'
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- expanded-clip5
SET @content_description = 'JBL Clip 5 là loa Bluetooth di động có móc carabiner tích hợp để gắn vào ba lô hoặc hành lý. Thiết kế nhỏ nhẹ phù hợp đi bộ, dã ngoại và những hoạt động cần mang loa theo mà vẫn để tay rảnh.\n\nCủ loa 45 mm và màng cộng hưởng thụ động tái tạo âm thanh từ điện thoại qua Bluetooth. Bạn có thể ghép hai Clip 5 thành cặp stereo hoặc nối các loa JBL hỗ trợ Auracast để chia sẻ playlist trong một nhóm bạn.\n\nChuẩn IP67 hỗ trợ sử dụng ở môi trường có bụi hoặc nước. Pin đạt tối đa 12 giờ ở chế độ thường theo hãng, còn Playtime Boost giúp kéo dài thời gian nghe. Hãy kiểm tra cổng USB-C khô ráo trước khi sạc lại.';
SET @content_specs = 'Công suất: 7 W RMS\nCủ loa: 45 mm\nDải tần: 95 Hz – 20 kHz\nBluetooth: 5.3\nThời lượng pin: Tối đa 12 giờ ở chế độ thường, kéo dài với Playtime Boost\nPin: Li-ion polymer 5,32 Wh, tương đương 1400 mAh ở 3,8 V\nThời gian sạc: Khoảng 3 giờ\nKháng bụi và nước: IP67\nGhép loa: Stereo 2 Clip 5 hoặc Auracast với loa tương thích\nThiết kế: Móc carabiner tích hợp\nKích thước R × C × S: 86 × 135 × 46 mm\nKhối lượng: 0,285 kg';
SET @original_description = 'Loa di động có móc carabiner tích hợp để gắn vào ba lô, mang theo trên những hành trình.';
SET @original_specs = 'Kết nối: Bluetooth\nThời lượng pin: Tối đa 12 giờ ở chế độ thường\nKháng bụi và nước: IP67\nMóc treo: Carabiner tích hợp';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.catalog_key='expanded-clip5'
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- expanded-club120
SET @content_description = 'JBL PartyBox Club 120 là loa tiệc di động có ánh sáng theo nhạc và tay xách gập. Loa phù hợp buổi gặp gỡ gia đình, hát cùng bạn bè hoặc các hoạt động giải trí cần phối hợp nhạc nền và micro trong một thiết bị.\n\nCông suất 160 W kết hợp AI Sound Boost để xử lý âm thanh. Ngõ vào micro và guitar hỗ trợ biểu diễn, trong khi ứng dụng JBL PartyBox cho phép thiết lập hiệu ứng và điều khiển các chức năng từ điện thoại.\n\nPin tháo thay được cho thời gian phát tối đa 12 giờ theo thử nghiệm hãng. Bạn có thể ghép hai Club 120 hoặc dùng Auracast với loa tương thích. Chuẩn IPX4 hỗ trợ chống nước bắn khi tổ chức hoạt động ngoài trời.';
SET @content_specs = 'Công suất: 160 W\nDải tần: 40 Hz – 20 kHz (-6 dB)\nBluetooth: 5.4\nThời lượng pin: Tối đa 12 giờ theo thử nghiệm hãng\nThời gian sạc: Khoảng 3,5 giờ\nPin: Có thể tháo thay\nKháng nước bắn: IPX4\nNgõ vào: Micro, guitar và AUX 3,5 mm\nGhép loa: Auracast với thiết bị tương thích\nTiện ích: Ánh sáng theo nhạc, AI Sound Boost, ứng dụng JBL PartyBox\nKích thước R × C × S: 288 × 570 × 297 mm\nKhối lượng: 11,05 kg';
SET @original_description = 'Loa tiệc có ánh sáng đồng bộ theo nhạc, tay xách gập và ngõ vào cho micro hoặc guitar.';
SET @original_specs = 'Kết nối: Bluetooth\nThời lượng pin: Tối đa 12 giờ\nKháng nước bắn: IPX4\nNgõ vào: Micro và guitar\nGhép nhiều loa: Auracast';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.catalog_key='expanded-club120'
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- expanded-stage320
SET @content_description = 'JBL PartyBox Stage 320 là loa tiệc có bánh xe và tay kéo để di chuyển giữa các địa điểm. Sản phẩm phù hợp những buổi gặp gỡ, chương trình giải trí và hát cùng bạn bè khi bạn muốn gom nhạc, ánh sáng và ngõ vào biểu diễn trong một thiết bị.\n\nCông suất 240 W đi cùng AI Sound Boost và hiệu ứng ánh sáng. Các ngõ micro, guitar và AUX cho phép linh hoạt nguồn âm, còn ứng dụng JBL PartyBox hỗ trợ điều chỉnh từ điện thoại trong quá trình sử dụng.\n\nPin có thể tháo thay và đạt tối đa 18 giờ theo thử nghiệm hãng. Auracast giúp nối các loa tương thích để mở rộng hệ thống, trong khi chuẩn IPX4 hỗ trợ chống nước bắn tại các hoạt động ngoài trời.';
SET @content_specs = 'Công suất: 240 W\nDải tần: 40 Hz – 20 kHz (-6 dB)\nBluetooth: 5.4\nThời lượng pin: Tối đa 18 giờ theo thử nghiệm hãng\nThời gian sạc: Khoảng 3 giờ\nPin: Có thể tháo thay\nKháng nước bắn: IPX4\nNgõ vào: Micro, guitar và AUX 3,5 mm\nGhép loa: Auracast với thiết bị tương thích\nDi chuyển: Bánh xe và tay kéo\nKích thước R × C × S: 335 × 670 × 385 mm\nKhối lượng: 16,5 kg';
SET @original_description = 'Loa tiệc có bánh xe và tay kéo, kết hợp hiệu ứng ánh sáng với ngõ vào biểu diễn trực tiếp.';
SET @original_specs = 'Kết nối: Bluetooth\nThời lượng pin: Tối đa 18 giờ\nKháng nước bắn: IPX4\nDi chuyển: Bánh xe và tay kéo\nNgõ vào: Micro và guitar';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.catalog_key='expanded-stage320'
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- expanded-tune770nc
SET @content_description = 'JBL Tune 770NC là tai nghe chụp tai không dây có chống ồn thích ứng cho nghe nhạc, học tập và đi lại. Thiết kế gập gọn thuận tiện cất trong túi, trong khi các nút điều khiển trên tai nghe giúp thao tác khi đang di chuyển.\n\nCủ loa 40 mm phối hợp với chất âm JBL Pure Bass. Chức năng Smart Ambient hỗ trợ nghe thêm âm thanh xung quanh, còn kết nối hai thiết bị đồng thời giúp chuyển giữa nội dung trên máy tính bảng và cuộc gọi trên điện thoại.\n\nỨng dụng JBL Headphones cho phép chỉnh âm theo sở thích. Pin đạt tối đa 70 giờ khi tắt ANC hoặc 44 giờ khi bật ANC theo hãng. Bạn có thể sạc qua USB và kiểm tra mức pin trước một chuyến đi dài.';
SET @content_specs = 'Kiểu đeo: Over-ear, thiết kế gập gọn\nCủ loa: Dynamic 40 mm\nDải tần: 20 Hz – 20 kHz\nTrở kháng: 32 ohm\nBluetooth: 5.3\nChống ồn: Adaptive Noise Cancelling, Smart Ambient\nKết nối đa điểm: Hai thiết bị Bluetooth đồng thời\nThời lượng pin: Tối đa 70 giờ tắt ANC, 44 giờ bật ANC\nThời gian sạc: Khoảng 2 giờ từ mức cạn\nKhối lượng: 232 g\nĐàm thoại: Micro tích hợp, VoiceAware\nỨng dụng: JBL Headphones';
SET @original_description = 'Tai nghe chụp tai chống ồn thích ứng, có thiết kế gập gọn cho hành trình đi làm và nghe nhạc riêng.';
SET @original_specs = 'Kiểu đeo: Chụp tai\nChống ồn: Adaptive Noise Cancelling\nThời lượng pin: Tối đa 70 giờ khi tắt ANC, 44 giờ khi bật ANC\nThiết kế: Gập gọn';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.catalog_key='expanded-tune770nc'
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- expanded-emberton2
SET @content_description = 'Marshall Emberton II là loa di động nhỏ gọn cho nhu cầu nghe nhạc khi đi chơi và sinh hoạt hằng ngày. Phong cách lưới loa cùng logo Marshall tạo điểm nhấn, còn khối lượng nhẹ thuận tiện mang theo giữa các không gian.\n\nHai củ loa toàn dải và hai màng cộng hưởng phối hợp với True Stereophonic để phát âm đa hướng. Bluetooth 5.1 nhận nhạc từ điện thoại, trong khi ứng dụng Marshall cho phép chọn các thiết lập EQ phù hợp với nội dung đang nghe.\n\nPin đạt hơn 30 giờ theo công bố hãng và hỗ trợ sạc nhanh cho các chuyến đi. Vỏ đạt IP67 giúp sử dụng linh hoạt ở nơi có bụi hoặc nước, đồng thời núm điều khiển đa hướng cho phép thao tác trực tiếp trên loa.';
SET @content_specs = 'Hệ thống loa: 2 củ toàn dải 2 inch, 2 màng cộng hưởng thụ động\nÂm thanh: True Stereophonic đa hướng 360°\nBluetooth: 5.1\nThời lượng pin: Hơn 30 giờ theo công bố hãng\nThời gian sạc: Khoảng 3 giờ\nSạc nhanh: 20 phút cho khoảng 4 giờ nghe theo hãng\nKháng bụi và nước: IP67\nKích thước R × C × S: 160 × 68 × 76 mm\nKhối lượng: 0,7 kg\nĐiều khiển: Núm đa hướng và nút ghép Bluetooth\nTùy chỉnh âm: EQ preset trong ứng dụng\nCổng sạc: USB-C';
SET @original_description = 'Loa Marshall di động với âm thanh đa hướng và lớp vỏ bền, dễ mang theo trong những chuyến đi.';
SET @original_specs = 'Kết nối: Bluetooth\nThời lượng pin: Hơn 30 giờ theo công bố hãng\nKháng bụi và nước: IP67\nÂm thanh: True Stereophonic 360°';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.catalog_key='expanded-emberton2'
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- expanded-middleton
SET @content_description = 'Marshall Middleton là loa Bluetooth di động dành cho các buổi nghe nhạc trong nhà và ngoài trời. Quai mang giúp vận chuyển loa, còn bố cục điều khiển phía trên thuận tiện chỉnh âm lượng, bass và treble mà không cần liên tục mở điện thoại.\n\nTrue Stereophonic phát âm đa hướng để nhiều người cùng nghe ở các vị trí xung quanh. Bluetooth nhận nhạc từ thiết bị di động, trong khi Stack Mode hỗ trợ kết nối các loa tương thích khi bạn muốn mở rộng không gian phát nhạc.\n\nPin đạt hơn 20 giờ theo hãng và có thể cấp điện cho thiết bị khác bằng chức năng powerbank. Chuẩn IP67 hỗ trợ dùng khi đi chơi, còn sạc nhanh giúp bổ sung thời gian nghe trước khi bạn tiếp tục hành trình.';
SET @content_specs = 'Âm thanh: True Stereophonic đa hướng 360°\nKết nối: Bluetooth\nGhép nhiều loa: Stack Mode với loa tương thích\nĐiều chỉnh âm: Bass, treble và âm lượng trên loa\nThời lượng pin: Hơn 20 giờ theo công bố hãng\nThời gian sạc: Khoảng 4,5 giờ\nSạc nhanh: 20 phút cho khoảng 2 giờ nghe theo hãng\nKháng bụi và nước: IP67\nSạc thiết bị ngoài: Powerbank tích hợp\nKích thước R × C × S: 230 × 109 × 95 mm\nKhối lượng: 1,8 kg\nPhụ kiện mang theo: Dây đeo tháo rời';
SET @original_description = 'Loa di động có âm thanh đa hướng và tính năng sạc dự phòng, đi cùng các buổi nghe nhạc ngoài trời.';
SET @original_specs = 'Kết nối: Bluetooth\nThời lượng pin: Hơn 20 giờ theo công bố hãng\nKháng bụi và nước: IP67\nÂm thanh: True Stereophonic 360°\nTiện ích: Sạc dự phòng';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.catalog_key='expanded-middleton'
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- expanded-acton3
SET @content_description = 'Marshall Acton III là loa Bluetooth để bàn có kích thước gọn trong dòng loa gia đình Marshall. Thiết kế lấy cảm hứng từ ampli phù hợp đặt trên kệ hoặc bàn làm việc, tạo một góc nghe nhạc với các núm điều khiển dễ tiếp cận.\n\nBluetooth và ngõ AUX 3,5 mm giúp kết nối điện thoại hoặc thiết bị phát analog. Dynamic Loudness điều chỉnh cân bằng âm khi thay đổi âm lượng, còn các núm bass và treble giúp bạn tinh chỉnh theo bản nhạc và vị trí đặt loa.\n\nLoa dùng nguồn AC và được điều khiển trực tiếp hoặc qua ứng dụng Marshall. Khi lựa chọn vị trí lắp đặt, hãy dành đủ khoảng trống phía sau cho dây nguồn, dây âm thanh và thao tác đổi nguồn phát.';
SET @content_specs = 'Loại sản phẩm: Loa Bluetooth để bàn dùng điện AC\nBluetooth: 5.2\nNgõ vào: AUX 3,5 mm\nKhuếch đại: 1 × 30 W + 2 × 15 W Class D\nCân bằng âm lượng: Dynamic Loudness\nĐiều chỉnh âm: Bass, treble và âm lượng\nỨng dụng: Marshall Bluetooth\nKích thước R × C × S: 260 × 170 × 150 mm\nKhối lượng: 2,83 kg\nĐiều khiển phát: Play/pause, chuyển bài, chọn nguồn\nKhoảng cách Bluetooth công bố: 10 m trong điều kiện phù hợp\nNguồn phát: Thiết bị Bluetooth hoặc nguồn analog tương thích';
SET @original_description = 'Loa để bàn nhỏ gọn với các núm chỉnh bass và treble, dành cho không gian nghe nhạc tại nhà.';
SET @original_specs = 'Kết nối: Bluetooth 5.2\nNgõ vào: AUX 3,5 mm\nKhuếch đại: 1 × 30 W và 2 × 15 W Class D\nĐiều chỉnh: Bass, treble và âm lượng';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.catalog_key='expanded-acton3'
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- expanded-stanmore3
SET @content_description = 'Marshall Stanmore III là loa gia đình có kiểu dáng ampli và nhiều ngõ vào cho các thiết bị nghe nhạc. Kích thước tầm trung phù hợp bố trí trên kệ phòng khách hoặc khu vực giải trí, nơi bạn thường thay đổi giữa các nguồn phát.\n\nHệ thống hai đường tiếng phối hợp woofer với các tweeter để tái tạo âm thanh stereo. Bạn có thể dùng Bluetooth khi phát nhạc từ điện thoại, RCA cho nguồn analog hoặc AUX 3,5 mm cho thiết bị có cổng tai nghe tương thích.\n\nCác núm bass, treble và âm lượng cho phép chỉnh ngay trên loa. Ứng dụng Marshall hỗ trợ thiết lập thêm, còn nguồn AC phục vụ nghe nhạc cố định tại nhà. Hãy kiểm tra không gian đặt loa và lối đi dây trước khi bố trí.';
SET @content_specs = 'Loại sản phẩm: Loa Bluetooth gia đình dùng điện AC\nBluetooth: 5.2\nNgõ vào analog: RCA và AUX 3,5 mm\nKhuếch đại: 1 × 50 W + 2 × 15 W Class D\nHệ thống âm thanh: Hai đường tiếng, stereo\nĐiều chỉnh âm: Bass, treble và âm lượng\nỨng dụng: Marshall Bluetooth\nKích thước R × C × S: 350 × 203 × 188 mm\nKhối lượng: 4,25 kg\nĐiều khiển phát: Chọn nguồn, phát/dừng và chuyển bài\nKhoảng cách Bluetooth công bố: 10 m trong điều kiện phù hợp\nThiết kế: Lưới loa và núm chỉnh theo phong cách ampli Marshall';
SET @original_description = 'Loa gia đình với thiết kế lấy cảm hứng từ ampli Marshall và nhiều lựa chọn kết nối nguồn nhạc.';
SET @original_specs = 'Kết nối: Bluetooth\nNgõ vào: RCA và AUX 3,5 mm\nKhuếch đại: 1 × 50 W và 2 × 15 W Class D\nĐiều chỉnh: Bass, treble và âm lượng';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.catalog_key='expanded-stanmore3'
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- expanded-woburn3
SET @content_description = 'Marshall Woburn III là loa gia đình cỡ lớn cho không gian giải trí có nhiều thiết bị. Thiết kế ampli đặc trưng cùng mặt điều khiển trực tiếp phù hợp đặt trên kệ rộng, nơi bạn muốn kết hợp nghe nhạc và âm thanh từ TV.\n\nBluetooth phục vụ phát nhạc không dây, còn HDMI, RCA và AUX cung cấp thêm đường kết nối. Dynamic Loudness điều chỉnh cân bằng âm ở các mức âm lượng, trong khi bass và treble có thể chỉnh bằng núm trên thân loa.\n\nLoa dùng điện AC và hỗ trợ ứng dụng Marshall để thiết lập. Khi kết nối TV hoặc nguồn analog, hãy chọn dây tương thích với ngõ ra của thiết bị, đồng thời dành đủ chiều sâu cho dây phía sau loa và kiểm tra tải trọng của kệ.';
SET @content_specs = 'Loại sản phẩm: Loa Bluetooth gia đình dùng điện AC\nBluetooth: 5.2\nNgõ vào: HDMI, RCA và AUX 3,5 mm\nKhuếch đại: 1 × 90 W, 2 × 15 W mid, 2 × 15 W tweeter\nCân bằng âm lượng: Dynamic Loudness\nĐiều chỉnh âm: Bass, treble và âm lượng\nỨng dụng: Marshall Bluetooth\nKích thước R × C × S: 400 × 317 × 203 mm\nKhối lượng: 7,42 kg\nNguồn điện: 100–240 V, 50–60 Hz\nĐiều khiển phát: Chọn nguồn, phát/dừng và chuyển bài\nKhoảng cách Bluetooth công bố: 10 m trong điều kiện phù hợp';
SET @original_description = 'Loa gia đình cỡ lớn với HDMI và ngõ vào analog, phù hợp kết nối nhiều thiết bị giải trí.';
SET @original_specs = 'Kết nối: Bluetooth\nNgõ vào: HDMI, RCA và AUX 3,5 mm\nKhuếch đại: 1 × 90 W, 2 × 15 W mid và 2 × 15 W tweeter\nĐiều chỉnh: Bass, treble và âm lượng';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.catalog_key='expanded-woburn3'
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- expanded-emberton3
SET @content_description = 'Marshall Emberton III là loa di động có âm thanh đa hướng dành cho nghe nhạc tại nhà và mang theo khi đi chơi. Kích thước nhỏ thuận tiện đặt trong hành lý, còn các nút trên thân giúp điều khiển nhạc mà không phải lấy điện thoại ra liên tục.\n\nTrue Stereophonic tạo vùng nghe xung quanh loa, phù hợp khi nhiều người ngồi ở các phía khác nhau. Bluetooth 5.3 LE nhận nhạc từ thiết bị tương thích, trong khi micro tích hợp hỗ trợ đàm thoại khi bạn có cuộc gọi đến.\n\nPin đạt hơn 32 giờ theo công bố hãng và có sạc nhanh cho những lúc chuẩn bị đi gấp. Chuẩn IP67 hỗ trợ sử dụng ở môi trường có bụi hoặc nước, còn ứng dụng Marshall cung cấp thêm lựa chọn thiết lập.';
SET @content_specs = 'Âm thanh: True Stereophonic đa hướng 360°\nHệ thống: Loa toàn dải và 2 màng cộng hưởng thụ động\nDải tần: 65 Hz – 20 kHz\nBluetooth: 5.3 LE\nĐàm thoại: Micro tích hợp\nThời lượng pin: Hơn 32 giờ theo công bố hãng\nThời gian sạc: Khoảng 2 giờ\nSạc nhanh: 20 phút cho khoảng 6 giờ nghe theo hãng\nKháng bụi và nước: IP67\nKích thước R × C × S: 160 × 68 × 76,9 mm\nKhối lượng: 0,67 kg\nỨng dụng: Marshall Bluetooth cho iOS và Android';
SET @original_description = 'Loa di động với âm thanh đa hướng, micro đàm thoại và thời gian nghe dài cho sinh hoạt hằng ngày.';
SET @original_specs = 'Kết nối: Bluetooth\nThời lượng pin: Hơn 32 giờ theo công bố hãng\nKháng bụi và nước: IP67\nÂm thanh: True Stereophonic 360°\nĐàm thoại: Micro tích hợp';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.catalog_key='expanded-emberton3'
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- expanded-willen2
SET @content_description = 'Marshall Willen II là loa di động nhỏ nhẹ có dây gắn linh hoạt ở phía sau. Sản phẩm phù hợp đặt tại bàn làm việc, mang trong túi hoặc gắn vào đồ dùng cá nhân khi bạn muốn có âm nhạc trong những chuyến đi ngắn.\n\nBluetooth 5.3 LE phục vụ phát nhạc từ thiết bị tương thích. Núm đa hướng cho phép thao tác ngay trên loa, còn micro tích hợp hỗ trợ cuộc gọi khi bạn đang nghe nhạc hoặc muốn trao đổi mà không cầm điện thoại.\n\nPin đạt hơn 17 giờ theo công bố hãng và có sạc nhanh qua USB-C. Vỏ IP67 hỗ trợ dùng ở nơi có bụi hoặc nước. Trước khi sạc, hãy kiểm tra cổng kết nối khô ráo và lựa chọn nguồn điện phù hợp.';
SET @content_specs = 'Loại sản phẩm: Loa Bluetooth di động nhỏ gọn\nBluetooth: 5.3 LE\nĐàm thoại: Micro tích hợp\nThời lượng pin: Hơn 17 giờ theo công bố hãng\nThời gian sạc: Khoảng 2,5 giờ\nSạc nhanh: 20 phút cho khoảng 5,5 giờ nghe theo hãng\nKháng bụi và nước: IP67\nKích thước R × C × S: 100,5 × 100,5 × 43,4 mm\nKhối lượng: 0,36 kg\nĐiều khiển: Núm đa hướng, nút nguồn và nút Bluetooth\nCổng sạc: USB-C\nThiết kế mang theo: Dây gắn tích hợp phía sau';
SET @original_description = 'Loa nhỏ nhẹ có dây gắn linh hoạt và micro đàm thoại, dễ đặt vào hành lý cá nhân.';
SET @original_specs = 'Kết nối: Bluetooth 5.3 LE\nThời lượng pin: Hơn 17 giờ theo công bố hãng\nKháng bụi và nước: IP67\nĐàm thoại: Micro tích hợp';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.catalog_key='expanded-willen2'
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- expanded-major5
SET @content_description = 'Marshall Major V là tai nghe on-ear không dây có thiết kế gập, phù hợp mang theo khi đi làm và nghe nhạc hằng ngày. Cấu trúc tựa trên vành tai tạo kiểu đeo gọn, còn phong cách Marshall giúp sản phẩm đồng bộ với các phụ kiện âm nhạc khác.\n\nNút M có thể tùy chỉnh để truy cập chức năng bạn thường dùng. Kết nối Bluetooth phục vụ nghe không dây, trong khi cáp 3,5 mm tạo thêm lựa chọn với nguồn phát có cổng tương thích.\n\nPin đạt hơn 100 giờ theo công bố hãng và hỗ trợ cả USB-C lẫn sạc không dây. Khi sắp xếp lịch sử dụng, bạn có thể tận dụng sạc nhanh trong thời gian ngắn hoặc cắm sạc đầy trước một chuyến đi kéo dài.';
SET @content_specs = 'Kiểu đeo: On-ear\nThiết kế: Gập gọn\nCủ loa: Dynamic 40 mm\nKết nối: Bluetooth 5.3 và cáp 3,5 mm\nThời lượng pin: Hơn 100 giờ theo công bố hãng\nThời gian sạc đầy: Khoảng 3 giờ\nSạc nhanh: 15 phút cho khoảng 15 giờ nghe theo hãng\nSạc: USB-C và sạc không dây\nKhối lượng: 186 g\nĐiều khiển tùy chỉnh: Nút M\nỨng dụng: Marshall Bluetooth\nTiện ích pin: Chế độ bảo vệ pin trong ứng dụng';
SET @original_description = 'Tai nghe on-ear gập gọn có nút M tùy chỉnh và sạc không dây cho việc nghe nhạc hằng ngày.';
SET @original_specs = 'Kiểu đeo: On-ear\nKết nối: Bluetooth 5.3 và cáp 3,5 mm\nThời lượng pin: Hơn 100 giờ theo công bố hãng\nCủ loa: 40 mm\nSạc: USB-C và sạc không dây';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.catalog_key='expanded-major5'
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- expanded-kilburn2
SET @content_description = 'Marshall Kilburn II là loa di động có quai xách và bộ núm điều chỉnh âm ở mặt trên. Thiết kế lấy cảm hứng từ ampli phù hợp nghe nhạc tại nhà, các buổi gặp gỡ hoặc mang sang một không gian khác khi cần.\n\nTrue Stereophonic tạo âm thanh đa hướng, còn Bluetooth 5.0 và AUX 3,5 mm cho phép chọn nguồn phát không dây hoặc có dây. Bạn có thể chỉnh bass, treble và âm lượng trực tiếp để phù hợp với bản nhạc đang nghe.\n\nPin đạt hơn 20 giờ theo công bố hãng và hỗ trợ sạc nhanh. Chuẩn IPX2 phù hợp khả năng chống nước nhỏ giọt được hãng công bố. Khi mang theo, hãy kiểm tra mức pin và giữ dây nguồn gọn để tiện sạc tại địa điểm mới.';
SET @content_specs = 'Âm thanh: True Stereophonic đa hướng 360°\nBluetooth: 5.0\nNgõ vào analog: AUX 3,5 mm\nKhuếch đại: 1 × 20 W + 2 × 8 W Class D\nThời lượng pin: Hơn 20 giờ theo công bố hãng\nThời gian sạc: Khoảng 2,5 giờ\nSạc nhanh: 20 phút cho khoảng 3 giờ nghe theo hãng\nKháng nước: IPX2\nKích thước R × C × S: 243 × 162 × 140 mm\nKhối lượng: 2,5 kg\nĐiều chỉnh âm: Bass, treble và âm lượng\nNguồn điện sạc: AC 100–240 V, 50–60 Hz';
SET @original_description = 'Loa di động có quai xách và núm chỉnh âm, mang phong cách Marshall đến những không gian nghe nhạc linh hoạt.';
SET @original_specs = 'Kết nối: Bluetooth 5.0 và AUX 3,5 mm\nThời lượng pin: Hơn 20 giờ theo công bố hãng\nKháng nước: IPX2\nKhuếch đại: 1 × 20 W và 2 × 8 W Class D';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.catalog_key='expanded-kilburn2'
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- expanded-era100
SET @content_description = 'Sonos Era 100 là loa stereo nhỏ gọn cho các phòng trong nhà. Bạn có thể đặt trên kệ hoặc bàn làm việc và phát nhạc qua Wi-Fi, Bluetooth hay AirPlay 2, tùy thiết bị đang sử dụng và cách bố trí mạng tại nhà.\n\nHai tweeter đặt góc kết hợp một midwoofer và ba ampli Class D tạo hệ thống âm thanh trong một thân loa. Trueplay hiệu chỉnh EQ theo phòng nghe, còn ứng dụng Sonos cho phép chỉnh bass, treble và loudness theo sở thích.\n\nLoa dùng điện AC và có micro với công tắc ngắt phần cứng. Nếu muốn kết nối nguồn analog, bạn có thể dùng bộ chuyển line-in tương thích bán riêng. Hãy bố trí vị trí gần ổ điện và kiểm tra thiết lập ứng dụng trước khi nghe.';
SET @content_specs = 'Hệ thống loa: 2 tweeter đặt góc và 1 midwoofer\nKhuếch đại: 3 ampli kỹ thuật số Class D\nWi-Fi: Wi-Fi 6, băng tần 2,4/5 GHz\nBluetooth: 5.3\nTruyền nhạc: Apple AirPlay 2\nHiệu chỉnh âm: Trueplay, hỗ trợ iOS và Android\nĐiều chỉnh EQ: Bass, treble và loudness trong ứng dụng Sonos\nLine-in: Cần bộ chuyển Sonos tương thích bán riêng\nKích thước R × C × S: 120 × 182,5 × 130,5 mm\nKhối lượng: 2,02 kg\nNguồn điện: AC 100–240 V, 50/60 Hz\nMicro: Có công tắc ngắt phần cứng';
SET @original_description = 'Loa stereo nhỏ gọn cho các phòng trong nhà, phát nhạc qua Wi-Fi hoặc kết nối Bluetooth.';
SET @original_specs = 'Kết nối: Wi-Fi và Bluetooth\nTruyền nhạc: Apple AirPlay 2\nHệ thống loa: 2 tweeter và 1 midwoofer\nHiệu chỉnh: Trueplay';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.catalog_key='expanded-era100'
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- expanded-era300
SET @content_description = 'Sonos Era 300 là loa gia đình hỗ trợ âm thanh không gian với nội dung Dolby Atmos tương thích. Hình dáng đặc trưng và hệ thống loa nhiều hướng phù hợp một góc nghe nhạc nơi bạn muốn thử cảm giác không gian từ các album được hỗ trợ.\n\nBốn tweeter và hai woofer được điều khiển bằng sáu ampli Class D. Tweeter hướng lên tận dụng phản xạ trần khi phát nội dung Atmos, trong khi Trueplay hỗ trợ hiệu chỉnh theo đặc điểm phòng và vị trí đặt loa.\n\nBạn có thể phát nhạc qua Wi-Fi, Bluetooth hoặc AirPlay 2. Line-in cần bộ chuyển tương thích bán riêng. Khi thiết lập, nên kiểm tra dịch vụ và nội dung hỗ trợ âm thanh không gian, đồng thời chừa khoảng trống quanh các hướng phát âm.';
SET @content_specs = 'Hệ thống loa: 4 tweeter và 2 woofer\nKhuếch đại: 6 ampli kỹ thuật số Class D\nÂm thanh không gian: Dolby Atmos với nội dung và dịch vụ tương thích\nKết nối: Wi-Fi và Bluetooth\nTruyền nhạc: Apple AirPlay 2\nHiệu chỉnh âm: Trueplay, hỗ trợ iOS và Android\nĐiều chỉnh EQ: Bass, treble và loudness trong ứng dụng Sonos\nLine-in: Cần bộ chuyển Sonos tương thích bán riêng\nKhối lượng: 4,47 kg\nĐiều khiển: Cảm ứng trên loa và ứng dụng Sonos\nMicro: Có công tắc ngắt phần cứng\nNguồn điện: AC';
SET @original_description = 'Loa gia đình hỗ trợ âm thanh không gian Dolby Atmos với nội dung và dịch vụ tương thích.';
SET @original_specs = 'Kết nối: Wi-Fi và Bluetooth\nÂm thanh không gian: Dolby Atmos với nội dung tương thích\nTruyền nhạc: Apple AirPlay 2\nKhuếch đại: 6 ampli kỹ thuật số Class D';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.catalog_key='expanded-era300'
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- expanded-roam2
SET @content_description = 'Sonos Roam 2 là loa di động nhỏ gọn dùng được tại nhà và khi mang theo bên ngoài. Thiết kế có thể đặt đứng hoặc nằm giúp bố trí trên bàn, kệ hoặc trong những không gian nghe nhạc hạn chế diện tích.\n\nMột tweeter và một midwoofer phối hợp với hai ampli Class H. Bluetooth phát nhạc trực tiếp từ điện thoại, còn Wi-Fi giúp loa tham gia hệ thống Sonos tại nhà. Automatic Trueplay tối ưu âm thanh theo môi trường khi được bật trong ứng dụng.\n\nPin đạt tối đa 10 giờ ở mức âm lượng vừa theo hãng và có thể sạc qua USB-C. Chuẩn IP67 hỗ trợ sử dụng khi đi chơi, trong khi Sound Swap giúp chuyển nhạc giữa Roam 2 và thiết bị Sonos gần nhất trong hệ thống.';
SET @content_specs = 'Hệ thống loa: 1 tweeter và 1 midwoofer\nKhuếch đại: 2 ampli kỹ thuật số Class H\nBluetooth: 5.2\nWi-Fi: 802.11 a/b/g/n/ac, băng tần 2,4/5 GHz\nThời lượng pin: Tối đa 10 giờ ở âm lượng vừa theo hãng\nPin: Li-ion 5000 mAh\nCổng sạc: USB-C\nKháng bụi và nước: IP67\nHiệu chỉnh âm: Automatic Trueplay, cần bật trong ứng dụng Sonos\nChuyển nhạc: Sound Swap với thiết bị Sonos trong hệ thống\nKích thước R × C × S: 62 × 168 × 60 mm\nKhối lượng: 0,43 kg';
SET @original_description = 'Loa Sonos nhỏ gọn có Wi-Fi tại nhà và Bluetooth khi ra ngoài, cùng thiết kế kháng bụi nước.';
SET @original_specs = 'Kết nối: Wi-Fi và Bluetooth 5.2\nThời lượng pin: Tối đa 10 giờ\nKháng bụi và nước: IP67\nHiệu chỉnh: Automatic Trueplay\nTruyền nhạc: Apple AirPlay 2';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.catalog_key='expanded-roam2'
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- expanded-move2
SET @content_description = 'Sonos Move 2 là loa di động cho nhu cầu nghe nhạc ở nhiều vị trí trong nhà và ngoài hiên. Tay cầm phía sau hỗ trợ di chuyển loa, còn đế sạc không dây giúp đặt về một vị trí quen thuộc sau mỗi lần sử dụng.\n\nHai tweeter đặt góc và một midwoofer tạo hệ thống stereo với ba ampli Class D. Wi-Fi, Bluetooth và AirPlay 2 cung cấp nhiều lựa chọn phát nhạc, trong khi Automatic Trueplay tự hiệu chỉnh theo nơi đặt loa và nội dung đang phát.\n\nPin đạt tối đa 24 giờ theo công bố hãng. Chuẩn IP56 hỗ trợ chống bụi và nước trong điều kiện tương ứng, còn công tắc micro cho phép kiểm soát phần cứng. Bạn nên kiểm tra pin trước khi mang loa đi và giữ khu vực sạc khô ráo.';
SET @content_specs = 'Hệ thống loa: 2 tweeter đặt góc và 1 midwoofer\nKhuếch đại: 3 ampli kỹ thuật số Class D\nWi-Fi: Wi-Fi 6, băng tần 2,4/5 GHz\nBluetooth: 5.3\nTruyền nhạc: Apple AirPlay 2\nThời lượng pin: Tối đa 24 giờ theo công bố hãng\nSạc: Đế sạc không dây đi kèm, hỗ trợ USB-C PD tương thích\nKháng bụi và nước: IP56\nHiệu chỉnh âm: Automatic Trueplay\nKích thước R × C × S: 160 × 241 × 127 mm\nKhối lượng: 3 kg\nMicro: Có công tắc ngắt phần cứng';
SET @original_description = 'Loa stereo di động có quai xách và đế sạc, chuyển giữa việc nghe nhạc trong nhà và ngoài trời.';
SET @original_specs = 'Kết nối: Wi-Fi và Bluetooth\nThời lượng pin: Tối đa 24 giờ\nKháng bụi và nước: IP56\nHiệu chỉnh: Automatic Trueplay\nTruyền nhạc: Apple AirPlay 2';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.catalog_key='expanded-move2'
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

-- expanded-r1280db
SET @content_description = 'Edifier R1280DB là bộ loa bookshelf active hai kênh cho bàn làm việc hoặc góc giải trí tại nhà. Thùng gỗ MDF cùng hệ thống điều khiển bên hông phù hợp bố trí cố định, giúp bạn chuyển giữa nguồn nhạc từ máy tính, TV và điện thoại.\n\nCặp loa có tổng công suất 42 W RMS, kết hợp woofer 4 inch với tweeter 0,5 inch. Bluetooth phục vụ nghe nhạc không dây, còn optical, coaxial và hai ngõ RCA tạo nhiều lựa chọn kết nối cho thiết bị có sẵn.\n\nBạn có thể chỉnh bass, treble và âm lượng bằng núm trên loa hoặc sử dụng điều khiển từ xa. Khi lắp đặt, hãy dành chỗ cho cả hai loa, kiểm tra dây nối và chọn đúng ngõ vào tương ứng với nguồn phát.';
SET @content_specs = 'Cấu hình: Bộ loa bookshelf active stereo\nCông suất: 21 W + 21 W RMS\nCủ loa: Woofer 4 inch và tweeter 0,5 inch\nDải tần: 55 Hz – 20 kHz\nBluetooth: 5.1 theo trang hãng đang công bố\nNgõ vào: Optical, coaxial, Bluetooth và 2 RCA\nTỷ lệ tín hiệu trên nhiễu: Từ 85 dB(A)\nThùng loa: MDF, cổng bass reflex hướng trước\nĐiều chỉnh âm: Bass, treble và âm lượng bên hông\nĐiều khiển từ xa: Có\nKích thước mỗi loa R × C × S: 146 × 234 × 196 mm\nKhối lượng bộ loa: 4,9 kg';
SET @original_description = 'Bộ loa bookshelf chủ động hai chiếc có Bluetooth và đầu vào số, dành cho bàn làm việc hoặc góc nghe nhạc.';
SET @original_specs = 'Công suất: Tổng 42 W theo công bố hãng\nNgõ vào: Bluetooth, optical, coaxial và RCA\nĐiều chỉnh: Bass, treble và âm lượng\nĐiều khiển: Remote không dây';
INSERT INTO product_content(product_id,description,specs,gallery)
SELECT p.id,@content_description,@content_specs,'' FROM products p WHERE p.catalog_key='expanded-r1280db'
ON DUPLICATE KEY UPDATE
    description=IF(description='' OR BINARY description=BINARY @original_description,VALUES(description),description),
    specs=IF(specs='' OR BINARY specs=BINARY @original_specs,VALUES(specs),specs);

COMMIT;
