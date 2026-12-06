# TUNA SHOP — Web bán loa

![Giao diện catalog](docs/screenshots/catalog-desktop.png)

Giao diện mới có catalog responsive, bộ lọc kết hợp, trang chi tiết với nguồn hãng và giỏ hàng đồng bộ số lượng. 15 ảnh WebP được tải local theo đúng model, tổng khoảng 742 KiB. Giá trong seed là giá demo. Các phiên bản tham chiếu và nguồn thông số được ghi tại [PRODUCT_SOURCES.md](docs/PRODUCT_SOURCES.md).

![Luồng trải nghiệm](docs/screenshots/shop-demo.gif)

Demo local trong phiên làm việc hiện tại dùng http://127.0.0.1:18080/Webbanloa/products.

Verification sau redesign gồm 36 regression groups, 26 HTTP/real DB checks trên database bản sao và Chrome headless kiểm tra catalog, detail, cart tại 360/390/768/1280px. Chạy browser test bằng `node test/browser_smoke.mjs <app-url>` khi Chrome headless DevTools đã mở tại loopback19222. Browser test dùng session riêng, thao tác giỏ hàng và chụp ảnh. HTTP smoke có mutation chỉ chạy trên DB disposable.

Connector/J có sẵn đã được đặt tại `web/WEB-INF/lib/mysql-connector-j-8.3.0.jar`. SHA-256 của binary hiện tại là `94e7fa815370cdcefed915db7f53f88445fac110f8c3818392b992ec9ee6d295`. Khi dùng database cũ, sửa nhóm Denon Home 250/350 thành `Loa Wi-Fi` để khớp bộ lọc mới. Source SQL mới đã chứa danh mục và đường dẫn ảnh chuẩn hóa.

Ứng dụng demo cửa hàng âm thanh bằng Java Servlet/JSP và JDBC: xem catalog, tìm kiếm, lọc hãng/danh mục, sắp xếp giá, chi tiết sản phẩm, giỏ hàng theo session và checkout mô phỏng cập nhật số lượng đã bán.

Checkout **chỉ cập nhật `sales_count`**, chưa có thanh toán, order ledger, tồn kho hoặc tài khoản người dùng. Không dùng demo để nhận đơn hàng thật.

## Tech stack và cấu trúc

- Java 17; `javax.servlet`, JSP; JDBC MySQL Connector/J 8.3.0 đã có trong repository.
- MySQL/MariaDB với bảng InnoDB `products`; seed 15 sản phẩm tại `products.sql`.
- NetBeans/Ant giữ nguyên; có PowerShell build/test độc lập với NetBeans.
- `src/java/controller`: HTTP routing/validation/session; `model`: entity/JDBC; `util/Web`: output encoding.
- `web`: JSP/CSS/ảnh; `test`: regression và HTTP/DB smoke; `docs`: audit, kế hoạch, handoff.

Luồng: browser → `/products` → ProductServlet → ProductDAO → database → JSP. Mutation đi qua POST + CSRF token; checkout dùng một transaction rồi mới xóa item khỏi session cart. Giới hạn mỗi dòng cart: 1–999 sản phẩm.

## Quickstart trên Windows

Chuẩn bị JDK 17 (`java`, `javac`, `jar` trong PATH), MySQL/MariaDB và Tomcat tương thích **javax.servlet**. Dùng bản Tomcat 9 còn được hỗ trợ cho môi trường mới; Tomcat 10+ chuyển sang `jakarta.servlet`, cần migration riêng. [Apache compatibility](https://tomcat.apache.org/whichversion), [migration guide](https://tomcat.apache.org/migration-10).

1. Tạo database **mới/trống** tên `webloa` bằng MySQL client, chọn database đó rồi import seed:

   ```sql
   CREATE DATABASE webloa CHARACTER SET utf8mb4;
   USE webloa;
   SOURCE D:/Webbanloa/products.sql;
   ```

   Đổi đường dẫn theo checkout của bạn. Seed tạo bảng và thêm dữ liệu, không phải migration lặp lại; không import vào database đang có dữ liệu. Tài khoản chạy ứng dụng chỉ cần `SELECT` và `UPDATE` trên `webloa.products`; không dùng root ngoài môi trường test cô lập.

2. Thiết lập environment trong PowerShell **sẽ khởi động Tomcat**:

   ```powershell
   $env:CATALINA_HOME = 'C:\tools\apache-tomcat-9'
   $env:DB_URL = 'jdbc:mysql://localhost:3306/webloa?useUnicode=true&characterEncoding=UTF-8'
   $env:DB_USER = 'webloa_app'
   # Đặt DB_PASSWORD trong environment cục bộ, không lưu vào repository.
   ```

   `.env.example` chỉ là tài liệu tham chiếu, ứng dụng không tự đọc `.env`. `DB_USER` bắt buộc; `DB_URL` mặc định localhost:3306/webloa; `DB_PASSWORD` không đặt tương đương chuỗi rỗng, chỉ phù hợp DB demo local được cấu hình như vậy. Nếu chạy Tomcat bằng Windows service, cấu hình environment cho service và restart.

3. Build/test từ thư mục project:

   ```powershell
   .\scripts\test.ps1 -TomcatHome $env:CATALINA_HOME
   .\scripts\build.ps1 -TomcatHome $env:CATALINA_HOME
   ```

   Build dùng Connector/J trong `web/WEB-INF/lib`, fallback về jar **đã có** tại `build/web/WEB-INF/lib/mysql-connector-j-8.3.0.jar`. Có thể truyền `-JdbcJar 'C:\libs\mysql-connector-j-8.3.0.jar'`. Script không tải/cài dependency và không đóng gói Servlet API vào WAR. Kết quả: `dist/Webbanloa.war`; staging ở TEMP, đường dẫn được in khi build. Không dùng `build/web` cũ để deploy vì đó là generated snapshot từ commit ban đầu.

4. Với Tomcat demo riêng, copy WAR vào `webapps` rồi chạy `bin\catalina.bat run` từ cùng PowerShell. Mở `http://localhost:8080/Webbanloa/products`. Không ghi đè deployment đang phục vụ người dùng. NetBeans vẫn dùng `build.xml`; đặt Server/Java Platform và JDBC jar phù hợp trước khi Build/Run.

## Kịch bản demo

1. Trang chủ hiển thị Top bán chạy và catalog; tìm `Loa`, chọn JBL/danh mục, sort giá tăng dần.
2. Mở chi tiết → thêm 2 sản phẩm → mở giỏ hàng.
3. Nhấn `+`; reload để kiểm tra số lượng đã lưu session. Chọn một phần giỏ → mua hàng → kiểm tra `sales_count` tăng đúng và item đã chọn được xóa.
4. Gửi mutation qua GET bị 405; POST thiếu CSRF bị 403; ID/quantity sai trả 400, sản phẩm không tồn tại trả 404; DB lỗi trả 503 và giữ cart.

Catalog mới có đủ15 ảnh WebP local. Ảnh dự phòng được dùng khi một tài nguyên không tải được. Catalog chỉ cho URL ảnh thuộc thư mục `images/`.

## Verification

Ngày 2026-12-06: **36 regression groups PASS**, **26 HTTP + real DB checks PASS**, WAR/Java/JSP runtime PASS. Môi trường kiểm tra dùng Temurin17.0.19, Tomcat8.5.96 và MariaDB10.4.32 có sẵn, instance tạm riêng trên loopback. Chrome headless xác minh cả3trang ở4viewport và các thao tác giỏ hàng.

HTTP smoke chỉ chạy trên **disposable app/DB**: app `127.0.0.1:18080/Webbanloa`, DB `127.0.0.1:13316/webloa` với seed gốc và root local không password. Nó thay đổi rồi restore fixture, bắt buộc flag xác nhận:

```powershell
python test/http_smoke.py --url http://127.0.0.1:18080/Webbanloa --mysql-bin C:\xampp\mysql\bin\mysql.exe --port 13316 --disposable-db
```

Script không tự tạo/start DB hoặc Tomcat. Không trỏ nó vào dữ liệu thật. Không có dependency Python bên ngoài stdlib. Regression Java sử dụng HTTP/JDBC proxies, không thay thế integration test.

Browser visual/mobile và JavaScript interaction đã **PASS** trên Chrome headless, có screenshot và GIF tại docs/screenshots. Ant workflow **BLOCKED** do chưa có Ant trong PATH. Load test, HTTPS deployment, dependency vulnerability scan đầy đủ và commit-network-failure **NOT TESTED**.

## Giới hạn triển khai

Tomcat 8.5 đã [hết hỗ trợ từ 2024-03-31](https://tomcat.apache.org/tomcat-85-eol); cần runtime được hỗ trợ trước khi public. Không tự nâng major/dependencies trong audit này. Cần kiểm tra phiên bản Connector/J/MariaDB theo môi trường triển khai thực tế.

Undeploy đã giải phóng JDBC driver/MySQL cleanup thread trong packaging WAR được kiểm tra. Runtime test cũ vẫn phát warning JDK SeedGenerator/module-access khi dừng; cần kiểm tra lại cấu hình lifecycle trên runtime mới. Chưa test cách đóng gói model/driver vào shared libraries.

Checkout chưa có persistent idempotency/order ledger: nếu DB commit thành công nhưng kết nối mất trước khi ứng dụng nhận ACK, retry có thể tăng sales thêm lần nữa. Session cart không thay thế dữ liệu đơn hàng bền vững; khóa chỉ có hiệu lực trong một JVM. Cần thiết kế riêng nếu nhận giao dịch thật hoặc scale nhiều instance. Production cần TLS/Secure cookie, cấu hình server, error pages, logging/monitoring và security review triển khai.

`build/` và `nbproject/private/` đã tracked từ commit gốc. `.gitignore` ngăn file mới được thêm, không tự untrack file cũ. Audit không đọc/sửa credentials/private files và không thay đổi Git history; Owner cần xử lý các file đã tracked trước khi public repository.

Xem [Audit report](docs/AUDIT_REPORT.md), [Improvement plan](docs/IMPROVEMENT_PLAN.md), [Handoff](docs/HANDOFF.md), [Changelog](CHANGELOG.md).
