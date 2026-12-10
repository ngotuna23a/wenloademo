# TUNA SHOP — Web bán loa

Cửa hàng loa và tai nghe xây bằng Java 17, Servlet/JSP và JDBC. Khách có thể lọc giá/tồn kho, xem ảnh và sản phẩm liên quan, lưu giỏ theo tài khoản, đặt COD hoặc chuyển khoản, theo dõi đơn và yêu cầu trả hàng. Quản lý có khu vực riêng để thêm sản phẩm, upload ảnh, điều chỉnh tồn, xử lý đơn và xem dashboard.

Catalog mặc định có **36 mẫu**, chia **12 sản phẩm/trang**. UI khách hàng và quản lý dùng cùng hệ màu navy, nền sáng, form và navigation responsive. Mỗi sản phẩm có3 ảnh và thông số trực tiếp.

Khuyến mãi khởi tạo một lần ở mức ngẫu nhiên 5–15% cho mỗi sản phẩm hiện có. Quản lý sửa mức giảm trong form sản phẩm, nhập 0 để tắt. Giá gốc lưu riêng, giá sau giảm dùng cho bộ lọc, sắp xếp, giỏ và checkout, làm tròn xuống đến đồng. Đơn đã đặt giữ giá tại thời điểm mua. Sản phẩm tạo mới có mức giảm mặc định 0%.

![Giao diện catalog](docs/screenshots/catalog-desktop.png)

## Live Demo

**[Mở TUNA SHOP](https://tuna-shop-production.up.railway.app)**

| Vai trò | Username | Password |
| --- | --- | --- |
| Khách hàng demo | customerdemo | customer123 |
| Quản lý demo | managerdemo | manager123 |

Bản public dùng database demo riêng, thông tin thanh toán và chính sách là mẫu. Hosting đang dùng5USD credit Railway trial trong30ngày, dịch vụ có thể dừng khi credit hoặc trial hết. Chi tiết cấu hình, kiểm thử và cập nhật tại [deployment](deployment/README.md).

## Chức năng đã hoàn thiện

Chatbot: [kiến thức và giới hạn](docs/CHATBOT_KNOWLEDGE.md), [kết quả QA refinement](docs/CHATBOT_QA.md). Manager mở **Tin nhắn khách hàng → Xem / cập nhật báo cáo** để xem câu cần làm rõ và quota; báo cáo không tự polling.

| Khu vực | Khả năng |
| --- | --- |
| Cửa hàng | Tìm kiếm kết hợp bộ lọc, sắp Nổi bật/giá/mới nhất, phân trang, gallery và thông số |
| Mua hàng | Giỏ theo tài khoản, mua ngay, COD/chuyển khoản, tổng giá gốc và tiết kiệm, dự kiến giao |
| Sau bán | Hủy đơn, xác nhận nhận hàng, yêu cầu trả trong 7 ngày, hoàn tiền và nhận hàng trả riêng |
| Quản lý | Dashboard 7 ngày, sản phẩm/gallery, tồn kho và lịch sử, xử lý đơn, notification và inbox |

JDBC transaction khóa sản phẩm theo thứ tự ID để kiểm tra giá/tồn và đặt hàng. requestKey chống tạo đơn trùng khi gửi lại. Duyệt trả hàng cập nhật doanh thu, còn nhập lại kho diễn ra khi manager xác nhận nhận hàng trả và số lượng còn bán được. Tên, giá và số lượng trong đơn được lưu tại lúc mua, thumbnail dùng ảnh hiện tại của catalog.

Giao diện có trạng thái tải/lỗi/trống, badge đơn và chat chưa đọc, ảnh dự phòng và nút hiện mật khẩu. Bản desktop/mobile đã có kiểm thử browser tại 360/390/768/1024/1280/1440/1920px. Chuyển khoản được đối chiếu thủ công với thông tin nhận tiền mẫu, bảo hành và bảo mật dùng nội dung mẫu đã được Owner duyệt cho demo.

## Chạy trên Windows

Chuẩn bị JDK 17, MySQL/MariaDB và Tomcat tương thích `javax.servlet`. Tomcat 10+ dùng `jakarta.servlet`. Repository đã có Connector/J 8.3.0 trong `web/WEB-INF/lib`. [Apache Tomcat compatibility](https://tomcat.apache.org/whichversion.html).

1. Mở MySQL client bằng tài khoản có quyền tạo bảng. Với **database mới**, chạy lần lượt các lệnh dưới đây và đổi đường dẫn theo vị trí repo. Với **database đã có bảng và dữ liệu products**, dùng `USE` để chọn đúng database rồi bắt đầu từ `001-inventory.sql`. Các script bổ sung có thể chạy lại.

   ```sql
   CREATE DATABASE webloa CHARACTER SET utf8mb4;
   USE webloa;
   SOURCE D:/Webbanloa/products.sql;
   SOURCE D:/Webbanloa/sql/001-inventory.sql;
   SOURCE D:/Webbanloa/scripts/accounts.sql;
   SOURCE D:/Webbanloa/sql/002-account-usernames.sql;
   SOURCE D:/Webbanloa/db/orders.sql;
   SOURCE D:/Webbanloa/sql/003-catalog.sql;
   SOURCE D:/Webbanloa/sql/004-customer.sql;
   SOURCE D:/Webbanloa/db/005-order-history.sql;
   SOURCE D:/Webbanloa/sql/006-expanded-catalog.sql;
   SOURCE D:/Webbanloa/sql/007-support-chat.sql;
   SOURCE D:/Webbanloa/sql/008-product-promotions.sql;
   SOURCE D:/Webbanloa/sql/009-complete-product-content.sql;
   SOURCE D:/Webbanloa/sql/010-order-fulfillment.sql;
   SOURCE D:/Webbanloa/sql/011-order-returns.sql;
   SOURCE D:/Webbanloa/sql/012-return-refunds.sql;
   SOURCE D:/Webbanloa/sql/013-order-notifications.sql;
   SOURCE D:/Webbanloa/sql/014-commerce-updates.sql;
   SOURCE D:/Webbanloa/sql/015-manager-notifications.sql;
   SOURCE D:/Webbanloa/sql/016-return-receiving.sql;
   SOURCE D:/Webbanloa/sql/017-shop-bot.sql;
   SOURCE D:/Webbanloa/scripts/local-accounts.sql;
   ```

   Script cuối thêm hai tài khoản dành cho máy cá nhân. Migration khởi tạo tồn kho **20 sản phẩm/mẫu** cho dữ liệu hiện có. Quản lý có thể điều chỉnh trong **Sản phẩm**. Giá trong seed là dữ liệu minh họa. Ảnh và thông số theo phiên bản ghi trong [nguồn sản phẩm](docs/PRODUCT_SOURCES.md).

2. Trong PowerShell sẽ khởi động Tomcat, cấu hình kết nối và build. Đổi `JAVA_HOME` và `CATALINA_HOME` theo bản JDK17 và Tomcat đã cài trên máy.

   ```powershell
   $env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-17.0.19.10-hotspot'
   $env:Path = "$env:JAVA_HOME\bin;$env:Path"
   $env:CATALINA_HOME = 'C:\tools\apache-tomcat-9'
   $env:DB_URL = 'jdbc:mysql://127.0.0.1:3306/webloa?useUnicode=true&characterEncoding=UTF-8'
   $env:DB_USER = 'webloa_app'
   # Đặt DB_PASSWORD của tài khoản DB vào environment cục bộ.
   $env:SHOP_LOCAL_ACCOUNTS = 'true'
   .\scripts\test.ps1 -TomcatHome $env:CATALINA_HOME
   .\scripts\build.ps1 -TomcatHome $env:CATALINA_HOME
   ```

   Tách tài khoản chạy app khỏi tài khoản migration. App cần SELECT/INSERT/UPDATE trên `accounts`, `products`, `product_content`, `orders`, `order_items`, `inventory_movements`, `order_events`, `customer_profiles`, `cart_merges`, `support_conversations`, `support_messages`, `order_returns`, `order_notifications`, SELECT trên `payment_settings`, SELECT/INSERT trên `order_payment_confirmations` và SELECT/INSERT/UPDATE/DELETE trên `customer_cart`. `DB_USER` là bắt buộc. Ứng dụng đọc environment của process và package driver vào WAR. NetBeans/Ant dùng `build.xml` hiện có.

3. Với Tomcat local riêng, copy `dist/Webbanloa.war` vào `webapps`, chạy `bin\catalina.bat run` và mở [catalog local](http://127.0.0.1:8080/Webbanloa/products). Instance dành cho buổi trình diễn của repo dùng [port 18080](http://127.0.0.1:18080/Webbanloa/products) khi được bật.

## Khách hàng và quản lý

Trang **Đăng nhập** yêu cầu tên đăng nhập và mật khẩu. Trang **Đăng ký** tạo tài khoản khách hàng mới, sau đó đăng nhập để mua hàng.

| Vai trò | Username | Mật khẩu mẫu công khai |
|---|---|---|
| Khách hàng | `customerdemo` | `customer123` |
| Quản lý | `managerdemo` | `manager123` |

Tài khoản mẫu chỉ hoạt động khi Tomcat bật `SHOP_LOCAL_ACCOUNTS=true` và nhận kết nối loopback. Khi triển khai sau reverse proxy hoặc trên máy chủ public, để cờ này tắt và dùng database riêng.

Database hiện có cần chạy `sql/002-account-usernames.sql` trước `scripts/local-accounts.sql`. Migration giữ ID tài khoản và lịch sử đơn. Username mới gồm 3–32 ký tự a–z, 0–9 hoặc dấu gạch dưới. Mật khẩu đăng ký dài 8–256 ký tự và lưu bằng PBKDF2.

1. Tại `/products`, chọn thương hiệu hoặc danh mục, chạm sản phẩm rồi thêm vào giỏ. Chọn sản phẩm cần mua và tiến hành đặt hàng.
2. Đăng nhập vai khách, nhập thông tin nhận hàng, chọn COD hoặc chuyển khoản và mở **Đơn của tôi** để xem mã đơn, thanh toán và lịch giao dự kiến 3–5 ngày. Đơn lưu tên và giá của từng mặt hàng tại thời điểm đặt. Chọn tên tài khoản rồi **Đăng xuất**.
3. Đăng nhập vai quản lý, mở **Đơn hàng**, chọn đơn vừa đặt và cập nhật trạng thái. Đăng nhập lại vai khách để kiểm tra thay đổi. Quản lý có thể chỉnh giá, số lượng tồn và trạng thái kinh doanh tại **Sản phẩm**.

## Cấu trúc và kiểm thử

Khách mở **Hồ sơ** từ menu tài khoản để lưu địa chỉ giao hàng và đổi mật khẩu. Giỏ hợp nhất khi đăng nhập, giữ lại khi quay lại bằng phiên mới. Trong **Đơn của tôi**, khách lọc trạng thái, xem timeline, mua lại với giá/tồn hiện tại và hủy đơn đang chờ xác nhận.

Chuông **Thông báo đơn hàng** hiển thị số chưa đọc khi đơn được tiếp nhận, xác nhận, giao, hoàn tất, hủy hoặc có quyết định trả hàng. Bấm thông báo để mở đúng đơn và đánh dấu đã đọc, hoặc đánh dấu tất cả thông báo hiện có. Trạng thái đã đọc lưu theo tài khoản. Khung hiển thị20 thông báo mới nhất, tự cập nhật mỗi10 giây khi tab đang mở. Thông báo được ghi cùng transaction của đơn, retry không tạo trùng. Migration013 bổ sung thông báo cho thay đổi thực tế trong30 ngày gần nhất và giữ trạng thái đọc khi chạy lại.

Nút **Chat CSKH** có badge đỏ số tin shop phản hồi chưa đọc, cập nhật mỗi5 giây kể cả khi đóng khung chat. Đổi trang hoặc mở lại tài khoản vẫn giữ số chưa đọc. Badge hết khi mở và xem đến tin cuối, đọc tin cũ không tự đánh dấu các tin mới bên dưới. Khách vãng lai giữ hội thoại trong phiên trình duyệt. Các bộ đếm tạm ngừng polling khi tab ẩn và cập nhật khi quay lại.

Bộ lọc đơn cập nhật ngay khi chọn, ngày nằm trong 01/01/2026 đến hôm nay theo giờ Việt Nam. Khách xác nhận **Đã nhận được hàng** khi đơn đang giao. Yêu cầu trả hàng cần lý do, gửi trong 168 giờ từ thời điểm nhận, mỗi đơn một yêu cầu. Yêu cầu mới được tính trong **Đơn cần xử lý** trên dashboard và bộ lọc quản lý, có thể lọc riêng **Chờ duyệt trả hàng**. Quản lý xác nhận trả hàng/hoàn tiền toàn bộ đơn hoặc từ chối kèm phản hồi. Chấp nhận chuyển đơn sang **Trả hàng/hoàn tiền**, thanh toán sang **Đã hoàn tiền**, loại khỏi đơn hoàn tất, doanh thu, biểu đồ và bán chạy. Từ chối giữ đơn hoàn tất và doanh thu, hiện thêm nhãn **Từ chối trả hàng**. Đơn cũ chỉ có mốc nhận nếu lịch sử hoàn tất đã được ghi nhận, các đơn thiếu mốc nhận cần đối chiếu qua CSKH.

Chuyển khoản dùng thông tin mẫu do Owner cung cấp **TunaShop · 9993979 · ABCBank**, lưu tại bản ghi id=1 của `payment_settings`. Migration giữ cấu hình đã chỉnh khi chạy lại. Quản lý đối chiếu và xác nhận tiền vào thủ công trước khi giao. Hủy đơn chuyển khoản đã trả tiền chuyển sang **Chờ hoàn tiền**. Xác nhận trả hàng cập nhật trạng thái hoàn tiền và doanh thu trong cùng transaction, chống ghi hoàn trùng. Cửa hàng thực hiện chuyển tiền ngoài hệ thống trước khi xác nhận, việc nhận lại hàng và nhập kho được xử lý riêng. Migration012 chuyển các yêu cầu đã được chấp nhận trước đây sang trạng thái mới, giữ phản hồi/thời điểm quyết định và có thể chạy lại.

Quản lý mở **Tổng quan**, **Sản phẩm**, **Đơn hàng** hoặc **Lịch sử tồn kho**. Doanh thu và bán chạy chỉ tính đơn hoàn tất. Điều chỉnh tồn cần lý do, lịch sử ghi người thực hiện và thời gian. Danh sách đơn lọc theo ngày, trạng thái và số điện thoại.

Upload nhận JPG, PNG và WebP tĩnh, tối đa5MB/ảnh, tối đa8192px mỗi chiều và16triệu pixel. Đặt environment `SHOP_UPLOAD_DIR` vào thư mục lưu ảnh lâu dài có quyền ghi cho Tomcat. Mặc định dùng `shop-uploads` trong `catalina.base`, nằm ngoài WAR nên giữ ảnh khi redeploy. Backup thư mục này cùng database. JPG/PNG được giải mã kiểm tra, WebP được kiểm tra cấu trúc RIFF/VP8 vì Java17 chưa có decoder tích hợp. Các file upload chưa gắn sản phẩm được giữ trong thư mục upload.

- `src/java/controller` xử lý HTTP, session và phân quyền. `src/java/model` chứa entity, JDBC và transaction. JSP hiển thị nội dung, CSS/JavaScript và ảnh local nằm trong `web`.
- Đặt hàng ghi đơn, dòng hàng và tồn kho trong một transaction. Bảng đơn có khóa duy nhất theo khách và yêu cầu đặt hàng. Session giữ giỏ khi đăng nhập. Đăng xuất kết thúc phiên.
- Chạy regression Java bằng `scripts/test.ps1`. Dùng instance và database **bản sao** cho integration test. Các script HTTP gọi trực tiếp shop đang chạy. Các test thay đổi fixture cần đúng cờ và database theo hướng dẫn của script.
- Với instance local ở port 18081 đã có dữ liệu và hai tài khoản, chạy `python -B test/account_smoke.py http://127.0.0.1:18081/Webbanloa`. Test dùng session riêng, tạo giỏ, đăng nhập cả hai vai trò và xác minh giới hạn truy cập.
- Chạy `node test/browser_smoke.mjs http://127.0.0.1:18081/Webbanloa` khi Chrome DevTools đang chạy trên loopback port 19222. Ảnh PNG trong `docs/screenshots` ghi giao diện hiện tại. GIF giữ lượt redesign trước. Thêm `--disposable-commerce` để kiểm tra COD và đổi vai trên instance bản sao port18081, test tạo đơn rồi hủy hoàn tồn.

Inventory smoke dùng `python -B test/inventory_smoke.py --url http://127.0.0.1:18081/Webbanloa --disposable-db webloa_redesign_verify --mysql-bin C:\xampp\mysql\bin\mysql.exe`. HTTP/database smoke dùng `python -B test/http_smoke.py --url http://127.0.0.1:18081/Webbanloa --database webloa_redesign_verify --mysql-bin C:\xampp\mysql\bin\mysql.exe --disposable-db`. Chạy tuần tự các test có fixture database.

Các test bổ sung chạy trên cùng instance bản sao18081 và database `webloa_redesign_verify`.

```powershell
python -B test/catalog_inventory_smoke.py --mysql-bin C:\xampp\mysql\bin\mysql.exe
python -B test/profile_smoke.py --url http://127.0.0.1:18081/Webbanloa --database webloa_redesign_verify --mysql-bin C:\xampp\mysql\bin\mysql.exe
python -B test/advanced_orders_smoke.py --url http://127.0.0.1:18081/Webbanloa --database webloa_redesign_verify --mysql-bin C:\xampp\mysql\bin\mysql.exe
python -B test/dashboard_smoke.py --mysql-bin C:\xampp\mysql\bin\mysql.exe
python -B test/fulfillment_smoke.py --disposable-db
node test/fulfillment_browser.mjs http://127.0.0.1:18081/Webbanloa
python -B test/notification_smoke.py --disposable-db
node test/notifications_browser.mjs
python -B test/commerce_updates_smoke.py --disposable-db
python -B test/setup_smoke.py --disposable-db
node test/commerce_browser.mjs
node test/manager_updates_browser.mjs
node test/hero_storefront_smoke.mjs http://127.0.0.1:18081/Webbanloa
```

`test/CartPersistenceIT.java` kiểm tra JDBC merge retry, rollback và hai cập nhật giỏ đồng thời. Chỉ chạy khi DB_URL trỏ database bản sao loopback13316. Migration005 backfill mốc tạo đơn cũ, lịch sử chuyển trạng thái và biến động tồn được ghi từ lần nâng cấp này.

Migration014 chạy khi ứng dụng đã dừng, đồng bộ số đã bán theo số lượng trong đơn COMPLETED. Giá gốc của đơn cũ chưa có snapshot được giữ NULL. Đơn chuyển khoản cũ còn chờ tiền được cấp 24 giờ từ lần nâng cấp đầu tiên. Đơn mới dùng `SHOP_PAYMENT_HOURS` (1–168 giờ, mặc định24), lưu hạn ngay khi tạo, kiểm tra quá hạn mỗi phút khi ứng dụng chạy. Xác nhận nhận tiền cần hoàn tất trước hạn. Đơn quá hạn tự hủy, trả tồn kho và thông báo khách.

Manager xác nhận hoàn tiền cho đơn CANCELLED/REFUND_PENDING sau khi hoàn tiền thực tế, bắt buộc ghi chú, lưu người và thời điểm. Đơn cần hoàn tiền nằm trong chỉ số Đơn cần xử lý. Inbox manager và badge tin chưa đọc tự cập nhật mỗi5giây khi tab hiển thị. GitHub Actions trong `.github/workflows/build.yml` chạy48 nhóm Java regression và build WAR. Các kiểm thử có database/browser chạy riêng theo lệnh phía trên.

`sql/006-expanded-catalog.sql` thêm21 mẫu JBL, Marshall, Sonos và Edifier qua khóa `catalog_key`, tự sinh ID và giữ chỉnh sửa quản lý khi chạy lại. Mỗi mẫu mới có3 ảnh WebP local, tổng63 ảnh khoảng3,85MB. Giá và tồn khởi tạo là dữ liệu mẫu có thể sửa trong quản lý. Nguồn thông số và ảnh nằm trong `docs/PRODUCT_SOURCES.md`.

Kiểm tra catalog và tất cả gallery bổ sung bằng `python -B test/expanded_catalog_smoke.py --url http://127.0.0.1:18081/Webbanloa --database webloa_redesign_verify --mysql-bin C:\xampp\mysql\bin\mysql.exe`. Script này chỉ đọc dữ liệu. Browser test hỗ trợ nhiều trang và số lượng sản phẩm tăng thêm.

## Phạm vi triển khai

Trang quản lý có nhóm việc riêng cho đơn mới, yêu cầu trả hàng và chờ hoàn tiền. Nút tiếp theo của đơn đổi theo trạng thái, chuyển khoản cần được xác nhận tiền trước khi bật giao hàng. Sản phẩm tách bộ lọc hết hàng0 và sắp hết1–9, hỗ trợ sắp tồn tăng dần. Form sửa có giá sau giảm trực tiếp và nhập thông số từng hàng. Lịch sử tồn tìm theo tên/mã, lọc ngày và liên kết đơn. Inbox tìm tên, lọc chưa đọc, phân trang và cập nhật tự động giữ nội dung đang soạn.

Luồng thanh toán hỗ trợ COD và chuyển khoản được quản lý đối chiếu thủ công. Trước khi mở public, cần chuẩn bị môi trường có TLS, cookie Secure, backup và monitoring. Runtime local hiện có Tomcat 8.5.96 đã hết hỗ trợ. `build/` và `nbproject/private/` đã được track từ commit gốc, cần rà lại trước khi công khai repo. [Tomcat 8.5 lifecycle](https://tomcat.apache.org/tomcat-85-eol).

Các kết quả test theo từng đợt và giới hạn kiểm tra được ghi trong [handoff](docs/HANDOFF.md), [audit report](docs/AUDIT_REPORT.md), [improvement plan](docs/IMPROVEMENT_PLAN.md) và [changelog](CHANGELOG.md).


Kiểm thử Customer Portal refinement ngày 2026-12-08 dùng instance disposable 18081 và database webloa_redesign_verify. Chạy tuần tự khi có fixture ghi dữ liệu.

```powershell
python -B test/checkout_concurrency_smoke.py --disposable-db
node test/customer_refinement_browser.mjs
```

Browser test cần Chrome DevTools loopback 19222, xuất ma trận route/width vào build/refinement-results/responsive.json và ảnh vào docs/screenshots/customer-refinement/after. Baseline 390/1280 ở thư mục before. Kết quả và giới hạn kiểm tra được ghi trong [HANDOFF](docs/HANDOFF.md).

Kiểm tra regression ảnh đơn hàng, thumbnail, password toggle và chat tránh control bằng `node test/customer_orders_ux.mjs` với cùng instance disposable18081 và Chrome CDP19222. Script tạo một fixture đơn nhiều loại, cleanup trong finally và lưu ảnh Before/After tại docs/screenshots/customer-orders-fix.

## Trợ lý AI trong Chat CSKH

Public demo đã bật Claude tại [TUNA SHOP](https://tuna-shop-production.up.railway.app). Bot tìm sản phẩm theo tên, loại, thông số và khoảng giá. Chính sách/greeting/câu ngoài phạm vi được xử lý local. Thêm hoặc sửa sản phẩm trong manager sẽ được đọc ở câu hỏi tiếp theo, không cần upload tài liệu hay tạo lại index.

Claude chỉ chọn tối đa2 product ID từ tối đa6 ứng viên. Server kiểm tra ID và đọc lại giá/tồn kho rồi dựng câu trả lời, ưu tiên thông số được hỏi. Từ khóa gửi API được dựng lại từ dữ liệu công khai của catalog và feature vocabulary, không gửi nguyên câu chat, hồ sơ, đơn hàng hoặc lịch sử hội thoại. Link sản phẩm được client tạo cùng domain. Bot không tra cứu/sửa đơn hoặc tự duyệt trả hàng, hoàn tiền.

Có nút **Gặp nhân viên/Bật trợ lý AI**. Khi manager trả lời, bot tự tắt cho hội thoại đó. Badge chưa đọc tính cả phản hồi AI. Khi Claude lỗi hoặc hết hạn mức, tin khách vẫn được lưu và khách có thể chuyển nhân viên.

Cấu hình server trong Railway Variables của service tuna-shop gồm `ANTHROPIC_API_KEY` và `SHOP_BOT_ENABLED=true`. Không đưa key vào repository hoặc JavaScript. Áp migration017 trước khi bật. Tắt bằng `SHOP_BOT_ENABLED=false` để giữ chat nhân viên. Xem [hướng dẫn vận hành](deployment/README.md).

Giới hạn cố định hiện tại là30 API calls/ngày UTC toàn shop,10/hội thoại/ngày và500 calls tổng, lưu bền trong database. Mỗi câu tối đa400 ký tự, request tối đa10000 bytes, output tối đa128 tokens,2 requests đồng thời mỗi instance, deadline toàn response12 giây và response tối đa64KiB. Lượt thất bại cũng giữ reservation, không tự retry API. Chính sách local và manager chat vẫn hoạt động khi chạm hạn mức. Filter theo rule có giới hạn hiểu ngôn ngữ, câu mơ hồ có thể cần hỏi lại bằng tên/model cụ thể.

Kiểm thử bot trên database disposable, không dùng dữ liệu demo chính

```powershell
.\test\shop_bot.ps1 -DisposableDb
python -B test/shop_bot_smoke.py
node test/shop_bot_browser.mjs
```

Hai script HTTP/browser cần instance18081 bật bot, database webloa_redesign_verify, Chrome CDP19222 cho browser. Unit/JDBC dùng mock selector, không có paid calls. Model hiện cố định `claude-haiku-5-5`, tắt thinking và không khai báo tools. Tham khảo [Claude model](https://platform.claude.com/docs/en/models/haiku-5-5/overview) và [Messages API](https://platform.claude.com/docs/en/api/messages/create).

### Hội thoại nối tiếp

Bot giữ ngữ cảnh mua sắm tối đa20tin trong30phút của đúng hội thoại. Hiểu các nhu cầu camping/cắm trại, dã ngoại, du lịch, gym, bàn làm việc/chơi game và dùng tại nhà. Câu tiếp như “pin dùng bao lâu?”, “nó có chống nước không?”, “rẻ hơn được không?”, “tầm 1 triệu”, “còn mẫu khác không” dùng loại sản phẩm, khoảng giá và các mẫu vừa tư vấn để xử lý tiếp. Thông số mẫu đã xác định được đọc trực tiếp từ DB, không gọi Claude thêm. Mẫu được nhắc tên rõ sẽ được lọc khỏi các gợi ý trước đó.

Context tự hết hạn hoặc reset khi chuyển nhân viên/bật lại bot. Không gửi raw history tới Claude; chỉ gửi từ khóa catalog và metadata nhu cầu/ngân sách đã xác định. Câu thiếu thông tin được hỏi lại thay vì luôn đẩy sang nhân viên. Đây là hỗ trợ hội thoại có giới hạn, chưa bảo đảm hiểu mọi cách diễn đạt. Bot giữ nguyên quota và không thay đổi nghiệp vụ mua hàng.

### Hướng dẫn mua hàng trong chat

Bot trả lời local các câu như “Đặt hàng kiểu j”, “đặt ở đâu”, “mua ntn”, “trả/hoàn hàng”, “hủy được k”, thanh toán và theo dõi đơn. Có link cùng domain mở Giỏ hàng, Đơn của tôi hoặc danh mục. “Ok” được phản hồi xác nhận; câu ngắn như “ở đâu”, “bao lâu”, “làm như nào” tiếp nối chủ đề CSKH trước đó trong cùng giới hạn context.

Hướng dẫn dựa trên luồng hiện tại: khách tự hủy khi Chờ xác nhận; gửi yêu cầu trả trong7ngày từ khi nhận; hoàn tiền được cửa hàng xác nhận riêng. Không hứa thời gian xử lý hoàn tiền/phí gửi trả khi shop chưa quy định. Bot không tra cứu đơn cá nhân hoặc thực hiện hủy/trả/hoàn thay khách. Các câu hướng dẫn này không gọi Claude hoặc trừ quotaAPI.

## Railway Serverless

Public bật Serverless cho app và MySQL, một replica/service, trần500MB RAM/1vCPU. Giữ volumeMySQL và ảnh, chưa sử dụngSQLite. Chế độ SHOP_SERVERLESS=true tắt jobnền kiểm tra đơn; xử lý đơn quá hạn khi córequest. Polling chat/thông báo/manager dừng sau60giây không tương tác hoặc tabẩn, tự cập nhật khi tương tác trở lại. Banner5giây vẫn chạy local như cũ.

Có thể có coldstart khi truy cập sau thời gian không sử dụng. Session lưu trên volume khi Tomcat dừng graceful; dữ liệu database/ảnh giữ trên volume hiện có. Hosting vẫn tiêu thụcredit cho compute đang chạy và storage. Hardlimit5USD không được gói hiện tại chấp nhận (minimum10USD), không tự đặt cao hơn hoặc nânggói. Chi tiết và script kiểm chứng manifest ở [deployment/README.md](deployment/README.md).

```powershell
.\scripts\check-railway-serverless.ps1
python -B test/commerce_updates_smoke.py --disposable-db --serverless
node test/serverless_browser.mjs
```

Hai test cuối chỉ chạy trên bản sao18081/webloa_redesign_verify với SHOP_SERVERLESS=true. Test JavaServerless nằm trong scripts/test.ps1. Không dùng các script kiểm thử làm cron/keepalive trên public.
