# Changelog

## 2026-12-07 — Thanh toán, nhận hàng và trả hàng

- Hero tự luân phiên mỗi 5 giây, bỏ nút tạm dừng/tiếp tục, giảm hiệu ứng theo thiết lập hệ điều hành.
- Căn lại danh sách đơn, làm rõ thao tác và tự áp dụng bộ lọc với giới hạn ngày 01/01/2026 đến hôm nay.
- Checkout chọn COD hoặc chuyển khoản, hiện thông tin ngân hàng mẫu và dự kiến giao sau 3–5 ngày.
- Quản lý đối chiếu chuyển khoản thủ công, khách xác nhận nhận hàng và gửi lý do trả trong 7 ngày.
- Quản lý có hàng chờ duyệt trả, chấp nhận hoặc từ chối kèm phản hồi. Nhận lại hàng và hoàn tiền xử lý thủ công.
- Migration 010/011 có thể chạy lại, giữ cấu hình và mốc nhận đã lưu. PASS 47 Java regression, 53 HTTP/database, browser desktop/mobile và commerce regression.

## 2026-12-07 — UI đồng bộ và36 sản phẩm

- Làm lại storefront/detail/cart, auth/profile, admin và error pages theo navy/neutral/lime.
- Sidebar filters, category links, cards đồng đều, số trang và mobile controls44px.
- Thêm21model cùng63ảnh WebP, thông số hãng và seed006 có thể chạy lại.
- PASS38regression,52HTTP/DB,21newdetail/63images và ChromeE2E4viewport.


## 2026-12-07 — Vận hành sản phẩm, tài khoản và đơn hàng

- Thêm sản phẩm mới, brand/category, upload durable images và lý do/audit điều chỉnh tồn.
- Catalog phân trang12, lọc giá/còn hàng/mới nhất, facets DB và related products.
- Profile/default address/password và cart lưu theo tài khoản, merge retry, concurrent update checks.
- Đơn có filters/pagination/timeline, customer reorder/cancel, atomic stock movements.
- Dashboard doanh thu/bán chạy đơn hoàn tất, low-stock, chart30 ngày và ledger.
- Java38/38,HTTP51/51,advanced orders18/18,JDBC cart5/5,profile/upload/dashboard và Chrome E2E PASS.


## 2026-12-07 — Catalog, tài khoản và quản lý đơn

- Lọc tức thì, thẻ bấm toàn vùng, 3 ảnh/model và thông số trực tiếp.
- Login/logout khách và quản lý, hai tài khoản local có lựa chọn nhanh.
- COD lưu đơn, snapshot giá, tồn kho, chống trùng và trạng thái đơn.
- Quản lý sửa nội dung/ảnh/giá/tồn, ngừng bán và bảo vệ concurrent edits.
- Java38/38, HTTP/DB50/50, auth25/25, inventory và Chrome E2E PASS.


## 2026-12-06 — Redesign trải nghiệm mua sắm

- Làm lại catalog/detail/cart, header/footer chung, CSS/JS assets và card mobile.
- Chuẩn hóa15 ảnh/model từ nguồn hãng, WebP khoảng742KiB tổng, có mô tả/highlights/source và phiên bản tham chiếu.
- Sửa filter return, add flash, JSON quantity, select-all/indeterminate, error pages, JDBC timeouts và consistent row update order.
- Chuẩn hóa danh mục DenonHome thànhLoaWi-Fi và seed ảnh/power, giữ nhãn giá demo.
- 36 regression groups, 26 HTTP/DB checks và Chrome 4 viewport PASS. Bổ sung screenshots/GIF và browser test.

## 2026-12-06 — Audit và ổn định demo

- Sửa checkout transaction/rollback, lỗi DB trả503 và giữ cart; xử lý JDBC driver loading/cleanup.
- Bổ sung servlet destroy hook giải phóng JDBC driver/MySQL cleanup thread thuộc webapp khi undeploy; xác minh actual start/stop.
- POST + CSRF cho add/update/remove/checkout; validate ID/quantity1–999, chống overflow, dedup checkout, session locking/snapshots.
- Sửa quantity UI gửi server và dùng quantity đã submit khi checkout; khóa nút trong lúc request pending.
- Escape HTML/query, giới hạn local image URL, fallback ảnh; giữ filter khi sort, đủ hãng seed, direct JSP redirects, root entry và bỏ login link hỏng.
- Thêm mobile CSS, labels/focus states, HttpOnly cookie/cookie-only session; cấu hình DB qua environment.
- Thêm portable Java17 WAR build/test scripts,31 regression groups,26 HTTP/real DB checks; không thêm dependency.
- Thêm README, audit/plan/handoff, .env.example và .gitignore. Không đổi schema/seed/private credentials hoặc Git history.
- Còn mở: browser/mobile verification, Ant lifecycle, runtime EOL/dependency review, tracked generated/private files, durable order/idempotency cho production.
- Runtime test cũ còn warning JDK SeedGenerator/module-access lúc shutdown; đã ghi handoff, không suppress hoặc thay đổi JDK.


## Đăng nhập và đăng ký — 2026-12-07

Đã gỡ chọn vai ở giao diện và backend. Login bằng username/password, tài khoản cũ tiếp tục đăng nhập email. Đăng ký tạo CUSTOMER, có xác nhận mật khẩu, validation, CSRF, unique username/email và PBKDF2 salt riêng. Có link qua lại login/register giữ bước checkout. Hai tài khoản local managerdemo/manager123 và customerdemo/customer123, giữ ID và lịch sử đơn của seed cũ. Database hiện có chạy sql/002-account-usernames.sql rồi scripts/local-accounts.sql.

PASS build Java17,38 regression,22 auth assertions, registration HTTP/database validation/duplicates/hash/permissions/logout và Chrome E2E nhập credentials cả hai vai. Tài khoản đăng ký bình thường local_only=false. Cập nhật seed trên DB local webloa và bản chạy18080. Kết quả lịch sử picker bên trên mô tả phiên bản trước.


## 2026-12-08 — Chốt Customer Portal refinement

- Thống nhất TUNA SHOP, search header kết hợp filter, default nổi bật và phân trang ổn định.
- Tinh gọn card, sửa ảnh đơn cũ/fallback, thumbnail checkout/detail, số loại/số lượng và nút hiện mật khẩu.
- Chat tránh control, theo visualViewport và cập nhật sau thay đổi nội dung.
- Bổ sung chính sách mẫu, tài liệu CV/demo và ảnh giao diện mới.
- Hoàn tất Independent Review, regression/database/browser QA và cập nhật demo local18080 theo Owner phê duyệt.


## 2026-12-08 — Public demo trên Railway trial

- Đóng gói Java 17/Tomcat 9 bằng Docker, hỗ trợ PORT, HTTPS proxy và healthcheck.
- Khởi tạo MySQL 8 qua job private network, tách database cloud và volume upload.
- Sửa migration014 để chạy trên cả MySQL và MariaDB, test lại setup idempotent.
- Kiểm tra public auth, phân quyền, COD replay/cancel/restock, ảnh upload sau restart/redeploy và responsive7chiều rộng.
- Ghi Live Demo, tài khoản mẫu và giới hạn5USD/30ngày của trial trong README/deployment.
