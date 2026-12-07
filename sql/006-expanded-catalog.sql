-- Expanded catalog. Run after migrations 001–005. Existing products/admin edits are preserved.
-- Prices and opening stock are local seed values, not a verified retail quotation.
SET NAMES utf8mb4;
SET @ddl = IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='products' AND column_name='catalog_key'), 'SELECT 1', 'ALTER TABLE products ADD COLUMN catalog_key VARCHAR(64) CHARACTER SET ascii COLLATE ascii_general_ci NULL UNIQUE');
PREPARE catalog_step FROM @ddl;
EXECUTE catalog_step;
DEALLOCATE PREPARE catalog_step;
START TRANSACTION;
-- Loa JBL Charge 5
INSERT IGNORE INTO products(catalog_key,name,brand,category,price,power,image_url,sales_count,stock,active) VALUES('expanded-charge5','Loa JBL Charge 5','JBL','Loa Bluetooth',3690000,'N/A','images/catalog-charge5-1.webp',0,20,TRUE);
SET @catalog_created = ROW_COUNT();
INSERT INTO product_content(product_id,description,specs,gallery) SELECT id,'Loa di động có pin dài và sạc dự phòng, thích hợp mang nhạc đến những buổi gặp gỡ ngoài trời.','Kết nối: Bluetooth\nThời lượng pin: Tối đa 20 giờ\nKháng bụi và nước: IP67\nGhép nhiều loa: JBL PartyBoost','images/catalog-charge5-1.webp\nimages/catalog-charge5-2.webp\nimages/catalog-charge5-3.webp' FROM products WHERE catalog_key='expanded-charge5' AND @catalog_created=1;
INSERT INTO inventory_movements(product_id,actor_id,delta,reason) SELECT id,NULL,20,'Bổ sung danh mục ngày 2026-12-07' FROM products WHERE catalog_key='expanded-charge5' AND @catalog_created=1;
-- Loa JBL Xtreme 4
INSERT IGNORE INTO products(catalog_key,name,brand,category,price,power,image_url,sales_count,stock,active) VALUES('expanded-xtreme4','Loa JBL Xtreme 4','JBL','Loa Bluetooth',7490000,'N/A','images/catalog-xtreme4-1.webp',0,20,TRUE);
SET @catalog_created = ROW_COUNT();
INSERT INTO product_content(product_id,description,specs,gallery) SELECT id,'Loa Bluetooth có dây đeo vai và AI Sound Boost, kết hợp khả năng phát nhạc dài với thiết kế mang theo.','Kết nối: Bluetooth\nThời lượng pin: Tối đa 24 giờ ở chế độ thường\nGhép nhiều loa: Auracast\nTiện ích: Sạc dự phòng tích hợp','images/catalog-xtreme4-1.webp\nimages/catalog-xtreme4-2.webp\nimages/catalog-xtreme4-3.webp' FROM products WHERE catalog_key='expanded-xtreme4' AND @catalog_created=1;
INSERT INTO inventory_movements(product_id,actor_id,delta,reason) SELECT id,NULL,20,'Bổ sung danh mục ngày 2026-12-07' FROM products WHERE catalog_key='expanded-xtreme4' AND @catalog_created=1;
-- Loa JBL Go 4
INSERT IGNORE INTO products(catalog_key,name,brand,category,price,power,image_url,sales_count,stock,active) VALUES('expanded-go4','Loa JBL Go 4','JBL','Loa Bluetooth',990000,'N/A','images/catalog-go4-1.webp',0,20,TRUE);
SET @catalog_created = ROW_COUNT();
INSERT INTO product_content(product_id,description,specs,gallery) SELECT id,'Loa nhỏ gọn có quai treo, dành cho góc làm việc, chuyến đi ngắn và nghe nhạc hằng ngày.','Kết nối: Bluetooth\nThời lượng pin: Tối đa 7 giờ ở chế độ thường\nKháng bụi và nước: IP67\nGhép nhiều loa: Auracast','images/catalog-go4-1.webp\nimages/catalog-go4-2.webp\nimages/catalog-go4-3.webp' FROM products WHERE catalog_key='expanded-go4' AND @catalog_created=1;
INSERT INTO inventory_movements(product_id,actor_id,delta,reason) SELECT id,NULL,20,'Bổ sung danh mục ngày 2026-12-07' FROM products WHERE catalog_key='expanded-go4' AND @catalog_created=1;
-- Loa JBL Clip 5
INSERT IGNORE INTO products(catalog_key,name,brand,category,price,power,image_url,sales_count,stock,active) VALUES('expanded-clip5','Loa JBL Clip 5','JBL','Loa Bluetooth',1590000,'N/A','images/catalog-clip5-1.webp',0,20,TRUE);
SET @catalog_created = ROW_COUNT();
INSERT INTO product_content(product_id,description,specs,gallery) SELECT id,'Loa di động có móc carabiner tích hợp để gắn vào ba lô, mang theo trên những hành trình.','Kết nối: Bluetooth\nThời lượng pin: Tối đa 12 giờ ở chế độ thường\nKháng bụi và nước: IP67\nMóc treo: Carabiner tích hợp','images/catalog-clip5-1.webp\nimages/catalog-clip5-2.webp\nimages/catalog-clip5-3.webp' FROM products WHERE catalog_key='expanded-clip5' AND @catalog_created=1;
INSERT INTO inventory_movements(product_id,actor_id,delta,reason) SELECT id,NULL,20,'Bổ sung danh mục ngày 2026-12-07' FROM products WHERE catalog_key='expanded-clip5' AND @catalog_created=1;
-- Loa JBL PartyBox Club 120
INSERT IGNORE INTO products(catalog_key,name,brand,category,price,power,image_url,sales_count,stock,active) VALUES('expanded-club120','Loa JBL PartyBox Club 120','JBL','Loa Kéo',8990000,'N/A','images/catalog-club120-1.webp',0,20,TRUE);
SET @catalog_created = ROW_COUNT();
INSERT INTO product_content(product_id,description,specs,gallery) SELECT id,'Loa tiệc có ánh sáng đồng bộ theo nhạc, tay xách gập và ngõ vào cho micro hoặc guitar.','Kết nối: Bluetooth\nThời lượng pin: Tối đa 12 giờ\nKháng nước bắn: IPX4\nNgõ vào: Micro và guitar\nGhép nhiều loa: Auracast','images/catalog-club120-1.webp\nimages/catalog-club120-2.webp\nimages/catalog-club120-3.webp' FROM products WHERE catalog_key='expanded-club120' AND @catalog_created=1;
INSERT INTO inventory_movements(product_id,actor_id,delta,reason) SELECT id,NULL,20,'Bổ sung danh mục ngày 2026-12-07' FROM products WHERE catalog_key='expanded-club120' AND @catalog_created=1;
-- Loa JBL PartyBox Stage 320
INSERT IGNORE INTO products(catalog_key,name,brand,category,price,power,image_url,sales_count,stock,active) VALUES('expanded-stage320','Loa JBL PartyBox Stage 320','JBL','Loa Kéo',12990000,'N/A','images/catalog-stage320-1.webp',0,20,TRUE);
SET @catalog_created = ROW_COUNT();
INSERT INTO product_content(product_id,description,specs,gallery) SELECT id,'Loa tiệc có bánh xe và tay kéo, kết hợp hiệu ứng ánh sáng với ngõ vào biểu diễn trực tiếp.','Kết nối: Bluetooth\nThời lượng pin: Tối đa 18 giờ\nKháng nước bắn: IPX4\nDi chuyển: Bánh xe và tay kéo\nNgõ vào: Micro và guitar','images/catalog-stage320-1.webp\nimages/catalog-stage320-2.webp\nimages/catalog-stage320-3.webp' FROM products WHERE catalog_key='expanded-stage320' AND @catalog_created=1;
INSERT INTO inventory_movements(product_id,actor_id,delta,reason) SELECT id,NULL,20,'Bổ sung danh mục ngày 2026-12-07' FROM products WHERE catalog_key='expanded-stage320' AND @catalog_created=1;
-- Tai Nghe JBL Tune 770NC
INSERT IGNORE INTO products(catalog_key,name,brand,category,price,power,image_url,sales_count,stock,active) VALUES('expanded-tune770nc','Tai Nghe JBL Tune 770NC','JBL','Tai Nghe',2190000,'N/A','images/catalog-tune770nc-1.webp',0,20,TRUE);
SET @catalog_created = ROW_COUNT();
INSERT INTO product_content(product_id,description,specs,gallery) SELECT id,'Tai nghe chụp tai chống ồn thích ứng, có thiết kế gập gọn cho hành trình đi làm và nghe nhạc riêng.','Kiểu đeo: Chụp tai\nChống ồn: Adaptive Noise Cancelling\nThời lượng pin: Tối đa 70 giờ khi tắt ANC, 44 giờ khi bật ANC\nThiết kế: Gập gọn','images/catalog-tune770nc-1.webp\nimages/catalog-tune770nc-2.webp\nimages/catalog-tune770nc-3.webp' FROM products WHERE catalog_key='expanded-tune770nc' AND @catalog_created=1;
INSERT INTO inventory_movements(product_id,actor_id,delta,reason) SELECT id,NULL,20,'Bổ sung danh mục ngày 2026-12-07' FROM products WHERE catalog_key='expanded-tune770nc' AND @catalog_created=1;
-- Loa Marshall Emberton II
INSERT IGNORE INTO products(catalog_key,name,brand,category,price,power,image_url,sales_count,stock,active) VALUES('expanded-emberton2','Loa Marshall Emberton II','Marshall','Loa Bluetooth',3490000,'N/A','images/catalog-emberton2-1.webp',0,20,TRUE);
SET @catalog_created = ROW_COUNT();
INSERT INTO product_content(product_id,description,specs,gallery) SELECT id,'Loa Marshall di động với âm thanh đa hướng và lớp vỏ bền, dễ mang theo trong những chuyến đi.','Kết nối: Bluetooth\nThời lượng pin: Hơn 30 giờ theo công bố hãng\nKháng bụi và nước: IP67\nÂm thanh: True Stereophonic 360°','images/catalog-emberton2-1.webp\nimages/catalog-emberton2-2.webp\nimages/catalog-emberton2-3.webp' FROM products WHERE catalog_key='expanded-emberton2' AND @catalog_created=1;
INSERT INTO inventory_movements(product_id,actor_id,delta,reason) SELECT id,NULL,20,'Bổ sung danh mục ngày 2026-12-07' FROM products WHERE catalog_key='expanded-emberton2' AND @catalog_created=1;
-- Loa Marshall Middleton
INSERT IGNORE INTO products(catalog_key,name,brand,category,price,power,image_url,sales_count,stock,active) VALUES('expanded-middleton','Loa Marshall Middleton','Marshall','Loa Bluetooth',6490000,'N/A','images/catalog-middleton-1.webp',0,20,TRUE);
SET @catalog_created = ROW_COUNT();
INSERT INTO product_content(product_id,description,specs,gallery) SELECT id,'Loa di động có âm thanh đa hướng và tính năng sạc dự phòng, đi cùng các buổi nghe nhạc ngoài trời.','Kết nối: Bluetooth\nThời lượng pin: Hơn 20 giờ theo công bố hãng\nKháng bụi và nước: IP67\nÂm thanh: True Stereophonic 360°\nTiện ích: Sạc dự phòng','images/catalog-middleton-1.webp\nimages/catalog-middleton-2.webp\nimages/catalog-middleton-3.webp' FROM products WHERE catalog_key='expanded-middleton' AND @catalog_created=1;
INSERT INTO inventory_movements(product_id,actor_id,delta,reason) SELECT id,NULL,20,'Bổ sung danh mục ngày 2026-12-07' FROM products WHERE catalog_key='expanded-middleton' AND @catalog_created=1;
-- Loa Marshall Acton III
INSERT IGNORE INTO products(catalog_key,name,brand,category,price,power,image_url,sales_count,stock,active) VALUES('expanded-acton3','Loa Marshall Acton III','Marshall','Loa Bluetooth',6490000,'N/A','images/catalog-acton3-1.webp',0,20,TRUE);
SET @catalog_created = ROW_COUNT();
INSERT INTO product_content(product_id,description,specs,gallery) SELECT id,'Loa để bàn nhỏ gọn với các núm chỉnh bass và treble, dành cho không gian nghe nhạc tại nhà.','Kết nối: Bluetooth 5.2\nNgõ vào: AUX 3,5 mm\nKhuếch đại: 1 × 30 W và 2 × 15 W Class D\nĐiều chỉnh: Bass, treble và âm lượng','images/catalog-acton3-1.webp\nimages/catalog-acton3-2.webp\nimages/catalog-acton3-3.webp' FROM products WHERE catalog_key='expanded-acton3' AND @catalog_created=1;
INSERT INTO inventory_movements(product_id,actor_id,delta,reason) SELECT id,NULL,20,'Bổ sung danh mục ngày 2026-12-07' FROM products WHERE catalog_key='expanded-acton3' AND @catalog_created=1;
-- Loa Marshall Stanmore III
INSERT IGNORE INTO products(catalog_key,name,brand,category,price,power,image_url,sales_count,stock,active) VALUES('expanded-stanmore3','Loa Marshall Stanmore III','Marshall','Loa Bluetooth',9990000,'N/A','images/catalog-stanmore3-1.webp',0,20,TRUE);
SET @catalog_created = ROW_COUNT();
INSERT INTO product_content(product_id,description,specs,gallery) SELECT id,'Loa gia đình với thiết kế lấy cảm hứng từ ampli Marshall và nhiều lựa chọn kết nối nguồn nhạc.','Kết nối: Bluetooth\nNgõ vào: RCA và AUX 3,5 mm\nKhuếch đại: 1 × 50 W và 2 × 15 W Class D\nĐiều chỉnh: Bass, treble và âm lượng','images/catalog-stanmore3-1.webp\nimages/catalog-stanmore3-2.webp\nimages/catalog-stanmore3-3.webp' FROM products WHERE catalog_key='expanded-stanmore3' AND @catalog_created=1;
INSERT INTO inventory_movements(product_id,actor_id,delta,reason) SELECT id,NULL,20,'Bổ sung danh mục ngày 2026-12-07' FROM products WHERE catalog_key='expanded-stanmore3' AND @catalog_created=1;
-- Loa Marshall Woburn III
INSERT IGNORE INTO products(catalog_key,name,brand,category,price,power,image_url,sales_count,stock,active) VALUES('expanded-woburn3','Loa Marshall Woburn III','Marshall','Loa Bluetooth',14990000,'N/A','images/catalog-woburn3-1.webp',0,20,TRUE);
SET @catalog_created = ROW_COUNT();
INSERT INTO product_content(product_id,description,specs,gallery) SELECT id,'Loa gia đình cỡ lớn với HDMI và ngõ vào analog, phù hợp kết nối nhiều thiết bị giải trí.','Kết nối: Bluetooth\nNgõ vào: HDMI, RCA và AUX 3,5 mm\nKhuếch đại: 1 × 90 W, 2 × 15 W mid và 2 × 15 W tweeter\nĐiều chỉnh: Bass, treble và âm lượng','images/catalog-woburn3-1.webp\nimages/catalog-woburn3-2.webp\nimages/catalog-woburn3-3.webp' FROM products WHERE catalog_key='expanded-woburn3' AND @catalog_created=1;
INSERT INTO inventory_movements(product_id,actor_id,delta,reason) SELECT id,NULL,20,'Bổ sung danh mục ngày 2026-12-07' FROM products WHERE catalog_key='expanded-woburn3' AND @catalog_created=1;
-- Loa Marshall Emberton III
INSERT IGNORE INTO products(catalog_key,name,brand,category,price,power,image_url,sales_count,stock,active) VALUES('expanded-emberton3','Loa Marshall Emberton III','Marshall','Loa Bluetooth',4490000,'N/A','images/catalog-emberton3-1.webp',0,20,TRUE);
SET @catalog_created = ROW_COUNT();
INSERT INTO product_content(product_id,description,specs,gallery) SELECT id,'Loa di động với âm thanh đa hướng, micro đàm thoại và thời gian nghe dài cho sinh hoạt hằng ngày.','Kết nối: Bluetooth\nThời lượng pin: Hơn 32 giờ theo công bố hãng\nKháng bụi và nước: IP67\nÂm thanh: True Stereophonic 360°\nĐàm thoại: Micro tích hợp','images/catalog-emberton3-1.webp\nimages/catalog-emberton3-2.webp\nimages/catalog-emberton3-3.webp' FROM products WHERE catalog_key='expanded-emberton3' AND @catalog_created=1;
INSERT INTO inventory_movements(product_id,actor_id,delta,reason) SELECT id,NULL,20,'Bổ sung danh mục ngày 2026-12-07' FROM products WHERE catalog_key='expanded-emberton3' AND @catalog_created=1;
-- Loa Marshall Willen II
INSERT IGNORE INTO products(catalog_key,name,brand,category,price,power,image_url,sales_count,stock,active) VALUES('expanded-willen2','Loa Marshall Willen II','Marshall','Loa Bluetooth',2690000,'N/A','images/catalog-willen2-1.webp',0,20,TRUE);
SET @catalog_created = ROW_COUNT();
INSERT INTO product_content(product_id,description,specs,gallery) SELECT id,'Loa nhỏ nhẹ có dây gắn linh hoạt và micro đàm thoại, dễ đặt vào hành lý cá nhân.','Kết nối: Bluetooth 5.3 LE\nThời lượng pin: Hơn 17 giờ theo công bố hãng\nKháng bụi và nước: IP67\nĐàm thoại: Micro tích hợp','images/catalog-willen2-1.webp\nimages/catalog-willen2-2.webp\nimages/catalog-willen2-3.webp' FROM products WHERE catalog_key='expanded-willen2' AND @catalog_created=1;
INSERT INTO inventory_movements(product_id,actor_id,delta,reason) SELECT id,NULL,20,'Bổ sung danh mục ngày 2026-12-07' FROM products WHERE catalog_key='expanded-willen2' AND @catalog_created=1;
-- Tai Nghe Marshall Major V
INSERT IGNORE INTO products(catalog_key,name,brand,category,price,power,image_url,sales_count,stock,active) VALUES('expanded-major5','Tai Nghe Marshall Major V','Marshall','Tai Nghe',3490000,'N/A','images/catalog-major5-1.webp',0,20,TRUE);
SET @catalog_created = ROW_COUNT();
INSERT INTO product_content(product_id,description,specs,gallery) SELECT id,'Tai nghe on-ear gập gọn có nút M tùy chỉnh và sạc không dây cho việc nghe nhạc hằng ngày.','Kiểu đeo: On-ear\nKết nối: Bluetooth 5.3 và cáp 3,5 mm\nThời lượng pin: Hơn 100 giờ theo công bố hãng\nCủ loa: 40 mm\nSạc: USB-C và sạc không dây','images/catalog-major5-1.webp\nimages/catalog-major5-2.webp\nimages/catalog-major5-3.webp' FROM products WHERE catalog_key='expanded-major5' AND @catalog_created=1;
INSERT INTO inventory_movements(product_id,actor_id,delta,reason) SELECT id,NULL,20,'Bổ sung danh mục ngày 2026-12-07' FROM products WHERE catalog_key='expanded-major5' AND @catalog_created=1;
-- Loa Marshall Kilburn II
INSERT IGNORE INTO products(catalog_key,name,brand,category,price,power,image_url,sales_count,stock,active) VALUES('expanded-kilburn2','Loa Marshall Kilburn II','Marshall','Loa Bluetooth',5990000,'N/A','images/catalog-kilburn2-1.webp',0,20,TRUE);
SET @catalog_created = ROW_COUNT();
INSERT INTO product_content(product_id,description,specs,gallery) SELECT id,'Loa di động có quai xách và núm chỉnh âm, mang phong cách Marshall đến những không gian nghe nhạc linh hoạt.','Kết nối: Bluetooth 5.0 và AUX 3,5 mm\nThời lượng pin: Hơn 20 giờ theo công bố hãng\nKháng nước: IPX2\nKhuếch đại: 1 × 20 W và 2 × 8 W Class D','images/catalog-kilburn2-1.webp\nimages/catalog-kilburn2-2.webp\nimages/catalog-kilburn2-3.webp' FROM products WHERE catalog_key='expanded-kilburn2' AND @catalog_created=1;
INSERT INTO inventory_movements(product_id,actor_id,delta,reason) SELECT id,NULL,20,'Bổ sung danh mục ngày 2026-12-07' FROM products WHERE catalog_key='expanded-kilburn2' AND @catalog_created=1;
-- Loa Sonos Era 100
INSERT IGNORE INTO products(catalog_key,name,brand,category,price,power,image_url,sales_count,stock,active) VALUES('expanded-era100','Loa Sonos Era 100','Sonos','Loa Wi-Fi',5990000,'N/A','images/catalog-era100-1.webp',0,20,TRUE);
SET @catalog_created = ROW_COUNT();
INSERT INTO product_content(product_id,description,specs,gallery) SELECT id,'Loa stereo nhỏ gọn cho các phòng trong nhà, phát nhạc qua Wi-Fi hoặc kết nối Bluetooth.','Kết nối: Wi-Fi và Bluetooth\nTruyền nhạc: Apple AirPlay 2\nHệ thống loa: 2 tweeter và 1 midwoofer\nHiệu chỉnh: Trueplay','images/catalog-era100-1.webp\nimages/catalog-era100-2.webp\nimages/catalog-era100-3.webp' FROM products WHERE catalog_key='expanded-era100' AND @catalog_created=1;
INSERT INTO inventory_movements(product_id,actor_id,delta,reason) SELECT id,NULL,20,'Bổ sung danh mục ngày 2026-12-07' FROM products WHERE catalog_key='expanded-era100' AND @catalog_created=1;
-- Loa Sonos Era 300
INSERT IGNORE INTO products(catalog_key,name,brand,category,price,power,image_url,sales_count,stock,active) VALUES('expanded-era300','Loa Sonos Era 300','Sonos','Loa Wi-Fi',11990000,'N/A','images/catalog-era300-1.webp',0,20,TRUE);
SET @catalog_created = ROW_COUNT();
INSERT INTO product_content(product_id,description,specs,gallery) SELECT id,'Loa gia đình hỗ trợ âm thanh không gian Dolby Atmos với nội dung và dịch vụ tương thích.','Kết nối: Wi-Fi và Bluetooth\nÂm thanh không gian: Dolby Atmos với nội dung tương thích\nTruyền nhạc: Apple AirPlay 2\nKhuếch đại: 6 ampli kỹ thuật số Class D','images/catalog-era300-1.webp\nimages/catalog-era300-2.webp\nimages/catalog-era300-3.webp' FROM products WHERE catalog_key='expanded-era300' AND @catalog_created=1;
INSERT INTO inventory_movements(product_id,actor_id,delta,reason) SELECT id,NULL,20,'Bổ sung danh mục ngày 2026-12-07' FROM products WHERE catalog_key='expanded-era300' AND @catalog_created=1;
-- Loa Sonos Roam 2
INSERT IGNORE INTO products(catalog_key,name,brand,category,price,power,image_url,sales_count,stock,active) VALUES('expanded-roam2','Loa Sonos Roam 2','Sonos','Loa Wi-Fi',4490000,'N/A','images/catalog-roam2-1.webp',0,20,TRUE);
SET @catalog_created = ROW_COUNT();
INSERT INTO product_content(product_id,description,specs,gallery) SELECT id,'Loa Sonos nhỏ gọn có Wi-Fi tại nhà và Bluetooth khi ra ngoài, cùng thiết kế kháng bụi nước.','Kết nối: Wi-Fi và Bluetooth 5.2\nThời lượng pin: Tối đa 10 giờ\nKháng bụi và nước: IP67\nHiệu chỉnh: Automatic Trueplay\nTruyền nhạc: Apple AirPlay 2','images/catalog-roam2-1.webp\nimages/catalog-roam2-2.webp\nimages/catalog-roam2-3.webp' FROM products WHERE catalog_key='expanded-roam2' AND @catalog_created=1;
INSERT INTO inventory_movements(product_id,actor_id,delta,reason) SELECT id,NULL,20,'Bổ sung danh mục ngày 2026-12-07' FROM products WHERE catalog_key='expanded-roam2' AND @catalog_created=1;
-- Loa Sonos Move 2
INSERT IGNORE INTO products(catalog_key,name,brand,category,price,power,image_url,sales_count,stock,active) VALUES('expanded-move2','Loa Sonos Move 2','Sonos','Loa Wi-Fi',11990000,'N/A','images/catalog-move2-1.webp',0,20,TRUE);
SET @catalog_created = ROW_COUNT();
INSERT INTO product_content(product_id,description,specs,gallery) SELECT id,'Loa stereo di động có quai xách và đế sạc, chuyển giữa việc nghe nhạc trong nhà và ngoài trời.','Kết nối: Wi-Fi và Bluetooth\nThời lượng pin: Tối đa 24 giờ\nKháng bụi và nước: IP56\nHiệu chỉnh: Automatic Trueplay\nTruyền nhạc: Apple AirPlay 2','images/catalog-move2-1.webp\nimages/catalog-move2-2.webp\nimages/catalog-move2-3.webp' FROM products WHERE catalog_key='expanded-move2' AND @catalog_created=1;
INSERT INTO inventory_movements(product_id,actor_id,delta,reason) SELECT id,NULL,20,'Bổ sung danh mục ngày 2026-12-07' FROM products WHERE catalog_key='expanded-move2' AND @catalog_created=1;
-- Loa Máy Tính Edifier R1280DB
INSERT IGNORE INTO products(catalog_key,name,brand,category,price,power,image_url,sales_count,stock,active) VALUES('expanded-r1280db','Loa Máy Tính Edifier R1280DB','Edifier','Loa Máy tính',2790000,'N/A','images/catalog-r1280db-1.webp',0,20,TRUE);
SET @catalog_created = ROW_COUNT();
INSERT INTO product_content(product_id,description,specs,gallery) SELECT id,'Bộ loa bookshelf chủ động hai chiếc có Bluetooth và đầu vào số, dành cho bàn làm việc hoặc góc nghe nhạc.','Công suất: Tổng 42 W theo công bố hãng\nNgõ vào: Bluetooth, optical, coaxial và RCA\nĐiều chỉnh: Bass, treble và âm lượng\nĐiều khiển: Remote không dây','images/catalog-r1280db-1.webp\nimages/catalog-r1280db-2.webp\nimages/catalog-r1280db-3.webp' FROM products WHERE catalog_key='expanded-r1280db' AND @catalog_created=1;
INSERT INTO inventory_movements(product_id,actor_id,delta,reason) SELECT id,NULL,20,'Bổ sung danh mục ngày 2026-12-07' FROM products WHERE catalog_key='expanded-r1280db' AND @catalog_created=1;
COMMIT;
