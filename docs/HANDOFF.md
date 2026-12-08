# Handoff — 2026-12-06

## Cập nhật manager theo ba đợt — 2026-12-08

Dashboard thêm ba nhóm việc có số lượng và link work=new/returns/refunds. OrderServlet/OrderDAO kiểm tra work whitelist và chỉ cho admin, giữ bộ lọc qua pagination. Chi tiết đơn dùng nút xác nhận/giao/hoàn tất theo trạng thái, khóa giao hàng BANK_TRANSFER chưa PAID. Nút hủy đỏ độc lập dùng details xác nhận, bỏ lựa chọn hủy trùng trong select. API transition và kiểm tra quyền/CSRF giữ hành vi caller cũ.

InventoryServlet/InventoryDAO thêm stock=empty (0), stock=low (1–9), sort=stock. Dashboard chỉ số sắp hết cũng dùng1–9 để khớp link. Form inventory-edit có giá sau giảm trực tiếp, editor thông số theo hàng chuyển về trường specs cũ, giữ fallback và validation backend. DashboardDAO/Servlet ledger tìm tên hoặc mã, lọc ngày01/01/2026 đến hôm nay và link đơn từ lý do đặt/hủy được sinh bởi hệ thống. Link pagination giữ bộ lọc.

ChatDAO/Servlet lọc tên và chưa đọc trước LIMIT/OFFSET. admin-support.js xử lý filter/reset/page/history riêng để giữ DOM hội thoại và nội dung đang soạn, xử lý request đang chạy khi đổi lọc, badge tổng vẫn theo toàn bộ inbox. Các JSP/CSS tương ứng được chỉnh responsive.

PASS48 Java regression/build,77 fulfillment HTTP/database, dashboard smoke, fulfillment browser, commerce browser (thêm kiểm tra đổi/xóa lọc chat giữ draft). MANAGER_UPDATES_BROWSER_PASS kiểm tra nhóm việc, form thanh toán→giao thực tế, stock0/9/10 và sort, giá1.000.000 giảm10%=900.000, round-trip thông số cũ bằng form, ledger link, chat filters và invalid filters400. Layout360/390/768/1280 PASS, root xem ảnh mobile editor/dashboard/chat. Test fixtures trên clone đã cleanup và xác nhận0 còn lại. Bản demo18080 đã deploy, DEMO_COMMERCE_REVIEW_PASS kiểm tra chỉ đọc customer/manager pages và inbox. Không sửa dữ liệu đơn thật khi review. File kiểm thử mới test/manager_updates_browser.mjs, kết quả ảnh ở build/manager-update-ui. Chưa commit/push.

## Tối ưu thanh toán, chat và chi tiết sản phẩm — 2026-12-08

Hoàn thành ba đợt theo plan Owner duyệt. OrderDAO/OrderServlet/NotificationDAO thêm xác nhận hoàn tiền cho CANCELLED/REFUND_PENDING, bắt buộc ghi chú, audit người/thời điểm và thông báo cùng transaction. Khóa order bảo đảm retry/concurrent chỉ ghi một lần, failure notification rollback cả receipt/payment. Xác nhận nhận chuyển khoản gửi thông báo. Dashboard và bộ lọc Cần xử lý bao gồm đơn chờ hoàn tiền, danh sách hiện badge thanh toán.

Migration014 thêm original_price nullable cho order_items, payment_due_at và index cho orders, bảng order_refund_confirmations. Snapshot giá gốc lấy từ product đang khóa cùng giá thực trả. Đơn cũ thiếu snapshot giữ NULL và ẩn tổng giá gốc/tiết kiệm. Đơn mới hiển thị giá gốc, tiết kiệm và tổng thanh toán trong lịch sử hai vai. Sales_count được đồng bộ theo số lượng trong đơn COMPLETED, tăng khi hoàn tất và giảm khi duyệt trả hàng, có chống replay. Các số seed minh họa trước đây được thay bằng số đối chiếu đơn thực tế.

OrderMaintenance chạy mỗi phút, chỉ hủy BANK_TRANSFER/UNPAID ở PENDING hoặc CONFIRMED khi quá payment_due_at. Cancellation tái dùng transaction hoàn tồn/event/notification, khóa và kiểm lại điều kiện để tránh đua với xác nhận tiền. SHOP_PAYMENT_HOURS từ1–168, mặc định24. Đơn cũ còn chờ tiền được cấp24giờ từ lần áp dụng014 đầu tiên. Công việc tự tiếp tục khi ứng dụng khởi động lại.

ChatDAO/ChatServlet thêm summary và inbox JSON chỉ cho ADMIN. Header và admin-nav hiển thị badge, admin-support.js polling5giây khi tab hiển thị, thay danh sách bằng textContent, giữ selected/focus/scroll và nội dung đang soạn. support.js dùng delegated clicks và giữ draft từng hội thoại. Product_detail.jsp đưa mô tả và thông số xuống toàn chiều rộng, bảng thông số hai cột desktop/một cột mobile.

File mới gồm sql/014-commerce-updates.sql, controller/OrderMaintenance.java, web/scripts/admin-support.js, test/commerce_updates_smoke.py, test/commerce_browser.mjs, test/setup_smoke.py và .github/workflows/build.yml. File điều chỉnh gồm OrderDAO/Order/ReturnDAO/NotificationDAO, OrderServlet/ChatServlet/ChatDAO, header/admin-nav/orders/checkout/dashboard/support-inbox JSP, product_detail.jsp, support.js, shop/orders/support CSS, regression/dashboard/fulfillment tests và README.

PASS48 Java regression và WAR build. PASS27 commerce HTTP/database checks gồm refund concurrent/rollback/CSRF/role, price snapshot/legacy fallback, sold completed/return, deadline/scheduler/COD/future-order safeguards, inventory idempotence và inbox permissions. PASS77 fulfillment HTTP/database,17 notification checks, dashboard smoke, notification browser và fulfillment browser. COMMERCE_BROWSER_PASS xác minh inbox mới tự xuất hiện, badge, draft preservation và refund form/receipt/savings cùng responsive360/390/768/960/1280/1920. Root xem screenshots mobile chat/refund và desktop detail. SETUP_SMOKE_PASS chạy đúng thứ tự SQL trong README trên database mới và cleanup, đủ36 sản phẩm/hai tài khoản/tables, migration rerun. Build từ bản sao source riêng PASS. CI chưa chạy trên GitHub vì lượt này giữ thay đổi local.

Đã sao lưu demo vào build/commerce-demo-before-014-20261208-095011.sql (ignored), dừng ứng dụng trước migration014, áp dụng và deploy18080. DEMO_COMMERCE_REVIEW_PASS kiểm tra chỉ đọc các trang customer/manager, responsive390/1280 và inbox summary. Số đã bán demo đối chiếu COMPLETED khớp toàn bộ products. Không đặt/hủy/hoàn đơn thật để kiểm thử. Bản demo được giữ chạy. Chưa commit/push.

## Thông báo đơn hàng và tin nhắn chưa đọc — 2026-12-07

Thêm NotificationDAO/NotificationServlet, migration013 và notifications.js/css. Thông báo tạo trong transaction đặt/chuyển trạng thái/hủy/trả hàng, có unique(order_id,event_type), retry không trùng. Feed20 mục và tổng chưa đọc theo customer_id, chỉ tài khoản khách được xem, POST đọc một mục hoặc tất cả đến ID đã tải có CSRF và ownership. Read_at lưu DB qua phiên mới, GET không đánh dấu đã đọc. Migration backfill các event thực tế và từ chối trả hàng trong30 ngày gần đây, giữ read_at khi chạy lại. Chuông có badge đỏ, dropdown liên kết đến đúng đơn, thao tác đọc tất cả/Escape/outside-click, cập nhật10 giây khi tab hiển thị. Header mobile bố trí logo/chuông/tài khoản phía trên, tìm kiếm/giỏ phía dưới để không chật.

Chat tận dụng customer_seen có sẵn, thêm summary GET nhẹ không trả body hay tạo hội thoại. Badge đỏ ở launcher poll5 giây cả lúc đóng, tồn tại qua đổi trang và phiên tài khoản, chỉ đánh dấu đã đọc khi chat mở/tab hiển thị và xem đến cuối. Cuộn đọc lịch sử cũ giữ tin mới chưa đọc. Kiểm quyền hội thoại vẫn dùng customer_id/guest session, không tin conversation do khách gửi. Không thêm dependency, không sửa .env, không commit/push.

PASS48 Java regression/build,17 kiểm tra notification HTTP/database gồm ownership/CSRF, các giai đoạn, retry, read-all cursor không nuốt tin mới, phiên đăng nhập mới, migration rerun giữ timestamp.77 fulfillment HTTP/database PASS với notification cùng transaction. SUPPORT_CHAT_SMOKE_PASS cho unread summary/privacy/CSRF/idempotence. NOTIFICATIONS_BROWSER_PASS xác minh cập nhật xác nhận/đang giao khi khách xem catalog, deep link/read/read-all/reload, badge chat phản hồi khi đóng/đổi trang/mở đọc và header/panel trên360/390/768/960/1280/1920. SUPPORT_BROWSER_PASS kiểm chat guest và manager, badge guest, gallery/buy-now/login/checkout. Root đã xem ảnh chuông desktop/mobile và badge chat. Đã sửa lỗi SQL tên id không rõ ở query publish, tất cả kiểm tra sau sửa PASS.

Đã áp dụng013 và deploy WAR lên18080. Root xác minh trực tiếp feed/badge/dropdown, bounds360/390/768/960/1280 và chat summary, mở dropdown không làm mất trạng thái chưa đọc. Kiểm tra demo chỉ đọc, không đặt đơn, chuyển trạng thái hoặc đánh dấu thông báo/tin thật. Ảnh review trong build/notifications-ui và build/notifications-demo. Dừng Chrome/Tomcat kiểm thử khi xong, giữ demo chạy. Không có lỗi kiểm thử còn mở, chưa commit/push.

## Nút hủy đơn riêng cho quản lý — 2026-12-07

Thao tác CANCELLED đã được backend hỗ trợ cho PENDING/CONFIRMED nhưng khó thấy trong dropdown không có caret. Bổ sung details Hủy đơn hàng nền đỏ riêng ở panel quản lý, mở lý do255 ký tự và xác nhận POST có CSRF/id/status=CANCELLED, tránh trùng tên status với form cập nhật. Chỉ hiện khi trạng thái cho phép hủy, giữ tùy chọn dropdown cũ và các quyền khách hiện tại. Đơn đã trả tiền có hướng dẫn chuyển sang chờ hoàn tiền, đơn chưa trả tiền có thể hủy mà không cần xác nhận thanh toán. Sửa orders.jsp và orders.css, tăng version stylesheet.

Build/diff PASS.77 HTTP/database checks PASS gồm hủy đơn BANK_TRANSFER CONFIRMED/UNPAID, quyền/CSRF, trạng thái CANCELLED/UNPAID, hoàn kho và sales_count đúng một lần, replay không trùng event/movement, khách thấy lý do, ẩn thao tác sau hủy và chặn SHIPPING. Browser mở form và submit thật trên fixture PENDING/CONFIRMED của clone, control44px/không tràn360/390/768/1280 PASS. Root xem ảnh mobile, fixtures và movement đã cleanup. Đã deploy18080, xác minh riêng nút đỏ trên TS-9 ở390/1280 mà không hủy đơn thật. Không commit/push theo yêu cầu Owner.

## Đồng bộ trả hàng, hoàn tiền và doanh thu — 2026-12-07

Theo yêu cầu Owner, yêu cầu REQUESTED được tính cùng đơn mua PENDING trong dashboard Đơn chờ xác nhận và bộ lọc quản lý, ưu tiên trước pagination. Dùng cùng điều kiện SQL để bộ đếm và danh sách nhất quán, bộ lọc chờ đơn của khách giữ nghĩa đơn mua. Quản lý chấp nhận sẽ cập nhật order_returns APPROVED, orders RETURNED/payment REFUNDED và event RETURNED trong một transaction. Doanh thu, biểu đồ và bán chạy vốn tính status COMPLETED nên loại đơn này ngay. Từ chối giữ COMPLETED/PAID/doanh thu, danh sách và chi tiết có dòng Từ chối trả hàng cùng phản hồi. Trả hàng/hoàn tiền là trạng thái cuối, không thể xác nhận lại tiền ngân hàng. Nhập kho chỉ thực hiện sau khi nhận lại hàng và vẫn xử lý riêng. Việc chuyển tiền thực tế thực hiện ngoài ứng dụng, nút xác nhận ghi nhận quyết định hoàn toàn bộ giá trị đơn.

Migration012 chuyển các yêu cầu APPROVED cũ sang RETURNED/REFUNDED, ghi event tại thời điểm quyết định đã có, giữ phản hồi và mốc nhận hàng, chạy lại không trừ lần nữa hoặc thêm event trùng. README cập nhật trình tự migration và quy trình mới. Thay đổi giữ local theo yêu cầu không push ở lượt trước.

PASS48 Java regression, build Java17,69 HTTP/database checks gồm dashboard/filter hàng chờ, revenue trước/sau chấp nhận và từ chối, trạng thái đôi order/payment, retry/concurrency, bank confirmation sau refund, lỗi event rollback cả transaction và migration012 chạy hai lần. Dashboard reconciliation PASS. Browser luồng khách gửi yêu cầu→manager mở từ tile chờ xác nhận→duyệt→đơn RETURNED/payment REFUNDED, doanh thu giảm đúng giá trị và pending giảm1 PASS; từ chối vẫn COMPLETED kèm badge REJECTED PASS. Layout/control360/390/768/1280 PASS, root đã xem ảnh refund mobile/desktop. Cleanup fixture đã sửa theo thứ tự khóa ngoại và chạy lại PASS, không còn lỗi mở.

Đã deploy WAR mới lên18080 sau migration012. Một yêu cầu APPROVED cũ của demo được đồng bộ, đã đối chiếu SUM doanh thu trước/sau giảm đúng toàn bộ giá trị đơn đó. Browser trực tiếp demo PASS dashboard/hàng chờ, manager và customer filter RETURNED, detail order/payment và loại khỏi COMPLETED. Không tạo thêm đơn hoặc yêu cầu hoàn trên demo. Clone xác nhận0 fixture còn lại, instance kiểm thử dừng sau khi hoàn tất, demo tiếp tục chạy. Chưa commit/push.

## Giá gốc, tiết kiệm và menu tài khoản — 2026-12-07

Theo yêu cầu Owner, giữ thay đổi local, không push đợt này. Giỏ hiển thị tổng giá gốc/tiết kiệm/tổng thanh toán, JavaScript tính theo đúng dòng được chọn và số lượng đã lưu. Checkout nhận snapshot giá gốc từ ProductServlet qua Order.Line/Draft, hỗ trợ cả mua từ giỏ và Mua ngay, giữ constructor4tham số để đọc lịch sử cũ và không đổi schema. Menu tài khoản có nhãn Tùy chọn và icon ba chấm, dùng details native, giữ menu theo quyền. Thêm36px khoảng cách giữa mô tả và sản phẩm liên quan. Đã sửa JSP, CSS và shop.js kèm version assets.

PASS48 Java regression gồm nhiều dòng, số lượng, làm tròn khuyến mãi, giảm100%, số tiền vượt int và validation giá gốc. Browser PASS chọn/bỏ chọn/tất cả, số lượng và tổng0, checkout từ giỏ qua login, Mua ngay, menu khách/quản lý, không tràn trên360/390/768/1280/1920 và khoảng cách section. Root đã xem ảnh checkout desktop/mobile và detail. Build Java17, JavaScript syntax và diff check PASS. Không đặt đơn mới trên demo.

## Dàn hàng giỏ hàng — 2026-12-07

Sửa `web/cart.jsp` và `web/styles/shop.css`: desktop chia cột checkbox/ảnh/thông tin/số lượng/thành tiền/Xóa, responsive chuyển hàng ở900px và summary xuống dưới khi khung không đủ rộng. Nút Xóa nền đỏ có nhãn truy cập theo sản phẩm, nút checkout rút gọn Đặt hàng, bỏ dòng hướng dẫn chọn thanh toán. Giữ tên input, ID, form POST và CSRF. Browser trên360/390/768/900/1024/1200/1280/1440/1920 PASS, không tràn, nút tối thiểu44px, cột desktop theo hàng ngang. Tăng số lượng lưu qua reload, select-all/disabled checkout và Xóa bằng POST PASS. Root đã xem ảnh desktop/mobile. Build và diff check PASS, không đổi backend hoặc database.

## Thanh toán, giao hàng và trả hàng — 2026-12-07

Đã push backend `010327a` và UI `7c5a5b9` lên main. Demo18080 đã chạy migration010/011 và WAR mới. Hero tự luân phiên5 giây, bỏ nút tạm dừng/tiếp tục, giữ chọn slide và dừng khi hover/focus/tab ẩn. CSS reduced-motion đã sửa specificity để tắt fade nhưng tiếp tục đổi sản phẩm. Giỏ bỏ liên kết tiếp tục mua sắm ở đầu trang. Danh sách đơn dùng cột đồng đều và bố cục mobile, nút chi tiết/xóa lọc rõ hơn, bộ lọc chọn là áp dụng với ngày01/01/2026 đến hôm nay theo giờ Việt Nam.

Checkout hỗ trợ COD/chuyển khoản, thông tin mẫu Owner cung cấp TunaShop · 9993979 · ABCBank và ETA theo ngày đặt+3/+5. Quản lý xác nhận chuyển khoản thủ công trước khi giao, ghi audit riêng và retry idempotent. Hủy đơn đã chuyển khoản chuyển payment_status sang REFUND_PENDING. Khách xác nhận đã nhận đơn đang giao, thời điểm nhận chỉ ghi một lần. Migration chỉ backfill receipt từ event COMPLETED thực tế, giữ NULL với lịch sử không đủ.

Trả hàng dùng request riêng, trong168 giờ từ receipt, lý do tối đa1000 ký tự, mỗi đơn một yêu cầu. Khách và quản lý thấy trạng thái/phản hồi, quản lý có bộ lọc Chờ duyệt trả hàng trước pagination và lấy badges theo một bulk query. Duyệt/từ chối có khóa transaction, chống xử lý trùng, bắt buộc phản hồi khi từ chối, ownership/CSRF đầy đủ. Việc nhận lại hàng, nhập kho và hoàn tiền xử lý thủ công, quyết định trả hàng chỉ cập nhật yêu cầu. Lỗi form PRG giữ nội dung đã nhập, không tự gửi lại POST.

PASS47 Java regression, build Java17,53 HTTP/database checks gồm payment/ETA/datebounds/receipt/168h/ownership/CSRF/replay/concurrent decisions và return queue. Chrome fulfillment kiểm tra luồng receive→return→manager reject→customer reply, checkout COD/bank, filter/reset và control tối thiểu44px trên360/390/768/1280. Hero autoplay/hover/focus/hidden/reduced-motion/category AJAX/empty results PASS. Commerce regression catalog/detail/cart/toast2s/COD/manager/upload/profile/dashboard PASS. Review backend/migration độc lập không còn blocker. Fixtures chỉ ở clone và đã cleanup/restore. Migration rerun clone PASS, demo migration PASS.

Root đã kiểm tra trực tiếp demo18080 bằng session riêng của hai vai trò, xác minh hero3slide không có toggle, bộ lọc đơn, hàng chờ trả, checkout ngân hàng mẫu và mobile/desktop. Không đặt thêm đơn hoặc sửa dữ liệu mua hàng ở demo. Đã xem screenshots danh sách đơn, form trả hàng và checkout, ảnh trong docs/screenshots cập nhật. Checkout screenshots dùng profile trống của clone. README/CHANGELOG và test scripts đã bổ sung. Không có lỗi kiểm thử còn mở.

Discovery → Audit → Plan →3 phase Implementation → Testing → Independent Review/Fix → Documentation hoàn tất trong phạm vi thay đổi an toàn. Baseline `main/dfb4d52`, ban đầu sạch; chưa commit/push. Xem AUDIT_REPORT.md cho findings và đủ23 file thay đổi.

## Tiến độ theo phase

1. Backend: transaction/rollback, POST/CSRF, validation, DB config/errors, session locking/snapshot; review driver loading + cleanup đã xử lý. Compile/regression PASS.
   Backend round3 sau actual undeploy: thêm `destroy`/`shutdown` giải phóng driver/MySQL thread của WAR. Review ownership PASS; rebuild,31 regression,26 HTTP/DB và start/stop retest PASS.
2. UI: escaping/filter/quantity server sync/placeholder/direct view guards, mobile CSS; review CSS cascade + pending-update race đã xử lý. HTTP3JSP + JS mock PASS; visual/mobile BLOCKED.
3. Verification/docs: Java17 scripts,31 regression groups và26 HTTP/real DB checks PASS,0 FAIL; README/plan/audit/changelog/config example hoàn tất. Không thêm dependency, không sửa SQL seed/schema, private credentials hoặc Git history.

## Tiếp tục làm việc

- Build: `scripts/build.ps1 -TomcatHome <compatible-Tomcat-home>` → `dist/Webbanloa.war` (ignored). Driver fallback lấy jar đã có tại `build/web/WEB-INF/lib`; có thể truyền `-JdbcJar`. Không deploy generated snapshot `build/web` cũ.
- Test: `scripts/test.ps1 -TomcatHome <compatible-Tomcat-home>`. HTTP smoke chỉ dùng instance disposable theo README, bắt buộc `--disposable-db`.
- Runtime integration đã dùng JDK17/Tomcat8.5.96/MariaDB10.4.32 sẵn có; DB và Tomcat base đều TEMP riêng, port13316/18080, không đụng DB Owner. Fixtures restored; runtime dừng sau audit, TEMP giữ nguyên, không xóa file.
- Browser host unavailable và Windows helper dừng vì URL policy chưa hỗ trợ browser hiện tại; **BLOCKED** kiểm tra screenshot/viewport/JS trên browser thật. Ant thiếu PATH nên Ant/NetBeans workflow **BLOCKED**. Concurrency/load, HTTPS triển khai, full dependency CVE scan, mất ACK commit **NOT TESTED**.

## Owner decisions / residual risks

- Có thể demo local và đưa vào CV với phạm vi catalog/cart/checkout mô phỏng; chưa production-ready. Cần kiểm tra visual/mobile thủ công hoặc browser tool tương thích trước buổi demo.
- Tomcat8.5 EOL: chọn runtime được hỗ trợ trước public. `javax.servlet` không chạy trực tiếp trên Tomcat10+ khi chưa migration. Chưa tự cài/nâng version.
- `build/` và `nbproject/private/` đã tracked: .gitignore không untrack; Owner cần duyệt xử lý/sanitize trước public. Không đọc/sửa private credentials trong audit.
- Chưa order ledger/payment/inventory/auth/persistent idempotency. Commit thành công nhưng mất ACK có thể retry double count; session locking chỉ single JVM. Cần quyết định nghiệp vụ trước khi thêm schema/chức năng.
- Chưa có benchmark để quyết định pagination/pooling/index; catalog seed15 sản phẩm. Chưa khẳng định cải thiện latency; chỉ xác minh giảm1 query không cần thiết ở detail/filtered routes.
- Runtime Tomcat8.5/JDK17 cũ còn warning JDK SeedGenerator thread/module-access khi stop; cần kiểm tra cấu hình lifecycle trên runtime được hỗ trợ. Không còn warning JDBC driver/MySQL cleanup thread sau fix. Shared-library packaging ngoài WAR NOT TESTED.

## Cập nhật theo yêu cầu rà soát lại module để đưa vào CV

- Demo đã được khởi động lại theo yêu cầu Owner sau audit: `http://127.0.0.1:18080/Webbanloa/products`, DB tạm loopback13316; để chạy cho Owner sử dụng. Phát biểu runtime dừng ở phần audit lịch sử phía trên chỉ đúng thời điểm kết thúc lượt audit trước.
- Rà lại toàn bộ module/source/config công khai và independent backend review. **PASS lần này:**31 regression groups+8 read-only HTTP assertions,0 FAIL. Không rerun mutating smoke vào demo Owner đang sử dụng;26 HTTP/DB checks là kết quả lượt trước.
- Đã cập nhật AUDIT_REPORT.md với matrix giữ/sửa/bỏ,10 findings M01–M10, số đo local và4 phase Owner đánh giá. Chỉ3 file docs thay đổi trong lượt review; source/demo/schema và Git tracking giữ nguyên.
- Ưu tiên portfolio:8/15 ảnh404, cart mobile70%/min680px, success add phụ thuộc query, AJAX update tải fullHTML; timeout/order row locks/log diagnostics; dọn generated/private sau duyệt. Runtime mới/CI/screenshots là bước public kế tiếp.
- Không có module login/admin/orders/payment hiện hữu. Nếu muốn CV backend commerce có chiều sâu, đề xuất Order/OrderItem/status/idempotency riêng cần duyệt schema/nghiệp vụ. Không tự thêm framework/dependency hoặc xóa module.

## Redesign đã triển khai

UI catalog/detail/cart mới dùng shop.css/shop.js và JSP fragments UTF-8. Có filter-state theo return_to nội bộ, server flash, JSON quantity, cart mobile cards, SSR totals và error pages. Backend có finite JDBC timeouts, sorted row-lock order và SQLState/vendor code logging.

15 ảnh/model đã đối chiếu nguồn hãng, WebP759.856bytes tổng. CatalogContent khớp exact name để áp dụng với dữ liệu cũ. Seed metadata được sửa, Denon categoryLoaWi-Fi đã cập nhật trong database demo13316/webloa và bản sao webloa_redesign_verify. Xem PRODUCT_SOURCES.md để biết phiên bản AirPods/Go+Play, model ngừng sản xuất, giá demo và provenance.

Kiểm tra cuối36regression+26HTTP/realDB PASS. Chrome thật headless PASS360/390/768/1280 cho3trang,15ảnhkhôngfallback, UTF8, filter-return, JSON update, pending lock và select-all. Screenshots/GIF trong docs/screenshots. Bài HTTP mutation chạy trên DB bản sao, fixture được restore. Browser và HTTP chạy tuần tự sau khi phát hiện xung đột fixture tạm.

Đóng gói driver có sẵn tại web/WEB-INF/lib. Giữ Git history và tracking để Owner review riêng. Runtime Tomcat8.5 sẵn có tiếp tục là giới hạn triển khai public đã ghi ở audit. Bản demo mới dùng cùng URL18080 sau cập nhật.

## Git milestones theo yêu cầu Owner

Các thay đổi được chia thành các commit hiện tại để theo dõi tiến độ.

- `d451c1e` chuẩn hóa build Java17, cấu hình mẫu và dependency có sẵn.
- `21140a5` chuẩn hóa catalog, thông số và15 ảnh WebP.
- `2b2f744` giao diện responsive và luồng cart/checkout an toàn.
- `2fc89f7` regression, HTTP/database và browser tests.
- Commit tài liệu bổ sung README, audit, kế hoạch, changelog, screenshots và GIF.

Trước khi tạo milestones đã fetch và xác nhận local/remote main đồng bộ. Regression chạy lại36groups PASS,0FAIL. Các ghi chú chưa commit trong phần lịch sử phía trên mô tả thời điểm audit ban đầu.

## Hoàn tất 5 đợt mở rộng — 2026-12-07

Catalog lọc ngay khi chọn, search debounce 300ms, giữ focus, bỏ từng chip và thẻ sản phẩm bấm toàn vùng. 15 mẫu có 3 ảnh/model, gallery mobile/lightbox và bảng thông số trực tiếp. Metadata theo product ID, nội dung chỉnh trong quản lý được ưu tiên.

Khách có login/logout, giỏ, checkout COD và lịch sử đơn. Quản lý tại /admin sửa tên, giá, tồn, trạng thái bán, mô tả, thông số và thứ tự ảnh trong thư viện local. /admin/orders tìm mã đơn và chuyển trạng thái. Server kiểm tra role/CSRF, rotate session khi login. Hai tài khoản seed chỉ hoạt động khi SHOP_LOCAL_ACCOUNTS=true qua loopback. Thông tin tài khoản và thứ tự migration trong README.

Đơn lưu snapshot giá/tên, có unique request key chống gửi lặp, transaction kiểm tồn/trừ tồn và hủy hoàn tồn một lần. Form quản lý kiểm version và tồn gốc để ngăn ghi đè thay đổi đồng thời, kể cả sau lỗi validation. Bắt buộc mô tả, thông số và ít nhất một ảnh raster local.

PASS Java17 build và 38 regression groups. PASS 50 HTTP/MariaDB checks trên database bản sao, fixture hoàn nguyên. PASS 25 auth checks toàn module trên staging và bản chạy18080. Bổ sung 4 checks local-account-disabled trong lượt auth riêng. Inventory smoke PASS validation, media, permissions, concurrent edit và visibility. Chrome PASS catalog/detail/cart 360/390/768/1280, instant filters, gallery, quantity race và luồng COD khách → quản lý xác nhận → khách xem trạng thái → hủy hoàn tồn. 45 ảnh giải mã thành công, tổng2.682.832bytes. Review độc lập tìm 2 findings đã sửa và retest. Ảnh chụp hiện tại trong docs/screenshots, GIF lưu lượt redesign trước.

Bản chạy local đã cập nhật http://127.0.0.1:18080/Webbanloa/products và /login, giữ chạy cho Owner. Migration additive đã áp dụng vào DB local webloa, mặc định tồn20 mỗi mẫu. Quyết định triển khai dùng COD, phí giao hàng0, số điện thoại VN, thư viện ảnh local. Giá và tồn khởi tạo là dữ liệu mẫu để Owner chỉnh. Chưa xác nhận quyền thương mại ảnh nguồn. Tomcat8.5 hiện có đã EOL, chưa kiểm tải/triển khai TLS public.

Commits chức năng 1a880c8, 8d26605, 2337614, 6d70627, 2413a63. Git push trước đó bị403 do account ngotuna23a thiếu quyền repo nvtuan04/Webbanloa. Tiếp tục theo kết quả push cuối lượt.


## Đăng nhập và đăng ký — 2026-12-07

Đã gỡ chọn vai ở giao diện và backend. Login bằng username/password, tài khoản cũ tiếp tục đăng nhập email. Đăng ký tạo CUSTOMER, có xác nhận mật khẩu, validation, CSRF, unique username/email và PBKDF2 salt riêng. Có link qua lại login/register giữ bước checkout. Hai tài khoản local managerdemo/manager123 và customerdemo/customer123, giữ ID và lịch sử đơn của seed cũ. Database hiện có chạy sql/002-account-usernames.sql rồi scripts/local-accounts.sql.

PASS build Java17,38 regression,22 auth assertions, registration HTTP/database validation/duplicates/hash/permissions/logout và Chrome E2E nhập credentials cả hai vai. Tài khoản đăng ký bình thường local_only=false. Cập nhật seed trên DB local webloa và bản chạy18080. Kết quả lịch sử picker bên trên mô tả phiên bản trước.


## Hoàn tất kế hoạch mở rộng module — 2026-12-07

Các đợt1–3 có commit72feb15 gồm thêm sản phẩm, sửa brand/category, upload ảnh ngoài WAR, audit nhập/điều chỉnh tồn, catalog phân trang12/màn hình, filter giá/còn hàng/mới nhất, facets từ DB, related products, hồ sơ/địa chỉ/đổi mật khẩu và cart theo tài khoản. Đợt4–5 commitcaf79ab gồm filter/phân trang đơn, customer cancel pending, reorder theo giá/tồn hiện tại, timeline actor/time/note, stock movements trong transaction đặt/hủy. Đợt6 commit59ae8a4 gồm dashboard có link thao tác, doanh thu/bán chạy chỉ từ đơn hoàn tất, biểu đồ30 ngày theo ngày đặt và ledger phân trang.

Migrations additive chạy theo thứ tự003-catalog,004-customer,005-order-history sau các bảng cũ. 005 chỉ backfill mốc tạo đơn chắc chắn. Lịch sử trạng thái/tồn bắt đầu ghi đầy đủ từ lần nâng cấp này. Ảnh upload mặc định catalina.base/shop-uploads hoặc SHOP_UPLOAD_DIR, giữ qua redeploy. Giới hạn5MB,8192px/chiều,16MP, JPG/PNG giải mã, WebP kiểm tra cấu trúc static vì runtime không có decoder. File upload chưa dùng được giữ lại để tránh xóa nội dung người dùng.

PASS build Java17 và38 Java regression. PASS51 HTTP/realDB legacy cập nhật phân trang và giữ số lượng đã review trong cart. PASS18 advanced orders HTTP/DB, gồm giỏ bị giảm ở session khác chặn confirm, timeline/actor/note, own cancellation/restock once, reorder và filter/date/phone/pagination. PASS profile HTTP, upload/catalog/inventory HTTP và dashboard đối chiếu dữ liệu khác0 với database. PASS5 JDBC cart integration checks gồm concurrent CAS, merge retry, rollback và cap999. Chrome PASS4 viewport catalog/detail/cart/dashboard/editor, filter/page, gallery, quantity race, COD/đổi vai, upload preview thật, ledger và profile mobile. Ảnh PNG được cập nhật. Các fixture DB đã cleanup/restore, test upload nằm trong build/redesign-verify/shop-uploads ignored.

Tự review phát hiện nguy cơ confirm draft sau khi cart thay đổi ở phiên khác. Đã khóa account và kiểm quantity trong transaction, đồng bộ lượng khách review vào persisted cart trước confirm, bổ sung regression HTTP. Luồng GET cart lúc DB mất kết nối vẫn hiển thị snapshot và thông báo cần kiểm tra lại, các thao tác đặt hàng vẫn yêu cầu DB. Review độc lập cuối đợt chưa hoàn tất vì subagent dừng do giới hạn credit, root đã tự review và kiểm thử tích hợp như trên.

Sau triển khai dùng link18080 và tài khoản managerdemo/manager123, customerdemo/customer123. Nội dung mẫu giá/tồn và phí giao hàng0 được giữ theo quyết định lượt trước. Runtimepublic/TLS, quyền thương mại ảnh và load benchmark vẫn là phạm vi chưa xác minh.


Triển khai cuối đã apply003/004/005 vào DB local webloa, redeploy WAR và xác nhận GET catalog/page2/register cùng đăng nhập cả hai tài khoản vào dashboard/profile HTTP200. Ảnh upload trên instance kiểm thử vẫn HTTP200 sau redeploy. Bản18080 được giữ chạy cho Owner.


## UI toàn diện và catalog36 — 2026-12-07

Commit16d6d89 làm lại storefront, header/footer, category shortcuts, bộ lọc sidebar desktop, product cards, detail/buy panel, giỏ hàng, auth/profile, admin inventory/orders/dashboard/ledger và error pages. Palette navy/neutral/lime, typography và controls mobile lớn hơn, phân trang có số trang, active nav và focus states. Error403/404/409/413/415/503 có recovery links và shared layout. Không thêm dependency.

Commit201a408 bổ sung21 model từ JBL/Marshall/Sonos/Edifier, tổng36 mẫu, mặc định12/trang (3trang). 63 ảnh WebP mới tối đa900px, decode/hash distinct PASS, tổng3.853.800bytes. Mỗi model có3 ảnh và3–5 specs/mô tả từ nguồn hãng, có provenance trong PRODUCT_SOURCES.md. Giá VND và tồn20/mẫu là dữ liệu seed, không phải báo giá/tồn thực tế. Quyền thương mại ảnh chưa xác nhận.

006-expanded-catalog dùng nullable unique catalog_key, ID tự sinh và chỉ seed content/audit khi tạo item mới. Rerun trên clone xác nhận không duplicate/không thêm audit và giữ admin-edited price/stock/description. Đã áp dụng006 vào webloa và deploy WAR mới lên18080, read-only check36products/all21newdetails/63images PASS. Ảnh upload của quản lý nằm ngoài WAR như trước.

Kiểm tra cuối PASS Java17 build/38regression,52HTTP+realDB (3trang,transaction/security), expanded catalog HTTP và Chrome360/390/768/1280 gồm pagination, filter/keyboardfocus/fullcard click, detailgallery/specs, cartquantity/reload/pendinglock, COD/customer/manager, uploadpreview, profile/dashboard/editor/ledger và friendly403. Root đã xem screenshots desktop/mobile, tăng cỡ chữ và44px controls, chỉnh cart panels/navy summary và đồng bộ category active state sau filter. Screenshot PNG được cập nhật theo catalog36. Browser dữ liệu mutation chạy trên DBclone, fixtures restored. Runtime18080 tiếp tục chạy cho Owner.

Independent read-only review storefront/detail/error/filter/pagination/escaping/CSRF hoàn tất, không phát hiện bug mới cần sửa. Các kết quả browser và dữ liệu phía trên là kiểm thử thực tế của root.

## Mua ngay và chat CSKH — 2026-12-07

Commit ad8ed60 thêm hai nút ở chi tiết sản phẩm. Mua ngay tạo draft riêng theo số lượng chọn, chuyển checkout và giữ draft qua login. OrderDAO vẫn kiểm giá/tồn và ghi order, stock movement, timeline trong transaction, giữ nguyên cart khi mua ngay. Cart checkout cũ giữ cách trừ giỏ và chống replay. AJAX thêm giỏ cập nhật badge tại chỗ, toast tự ẩn sau 2,2 giây. Fallback POST hoạt động khi JavaScript tắt. Đã gỡ link Tiếp tục xem sản phẩm dưới form login.

Commit deb4711 bổ sung footer hotline 1999000, địa chỉ Quang Trung, Hà Đông, Hà Nội và chat CSKH. Guest dùng hội thoại riêng theo session, khách đăng nhập dùng hội thoại theo account. Hai lịch sử này độc lập khi đăng nhập. Quản lý mở /admin/chat để xem inbox phân trang, số chưa đọc và trả lời. Danh sách inbox có nút làm mới, hội thoại đang mở polling mỗi 5 giây khi tab hiển thị. Có tải lịch sử cũ, UUID chống gửi trùng, CSRF và kiểm ownership. Nút chat mobile tự tránh các CTA mua hàng. Migration sql/007-support-chat.sql thêm hai bảng support_conversations/support_messages, chạy lại được. Tài khoản DB runtime cần SELECT/INSERT/UPDATE trên hai bảng này.

PASS build Java17, 42 Java regression, 52 HTTP/database regression, 18 kiểm tra mua ngay HTTP/database và support_chat_smoke. Chrome PASS luồng cũ cùng chat ở 360/390/768/1280, gửi/nhận hai browser context, literal XSS hiển thị text, mở lại lịch sử, Escape, nút chat tránh CTA, guest mua ngay qua login đến checkout đúng số lượng. Review độc lập đã sửa read receipt khi đóng chat hoặc ẩn tab và footer admin trỏ inbox. Browser phát hiện form.action bị control tên action che khuất, đã sửa fetch dùng getAttribute và chạy lại PASS.

Migration 007 đã áp dụng vào DB local webloa. Bản review tiếp tục dùng http://127.0.0.1:18080/Webbanloa/products. Hotline và địa chỉ do Owner cung cấp. Chat phản hồi qua quản lý cửa hàng. Ảnh kiểm thử mới nằm trong docs/screenshots, dữ liệu mutation kiểm thử dùng database clone.

Theo yêu cầu tiếp theo của Owner, footer chỉ hiển thị thương hiệu và thông tin liên hệ. Đã bỏ các liên kết khám phá/giỏ/đơn, nút chat footer và link logo. Thêm email tunashop688@gmail.com, bố cục hai cột desktop và một cột mobile, chừa khoảng dưới cho launcher chat. Widget chat nổi tiếp tục hoạt động. Build Java17 PASS, kiểm tra Chrome ở 360/390/768/1366/1920 PASS về nội dung, không có control trong footer, không tràn ngang và launcher không che liên hệ. Đã cập nhật bản chạy18080 và điều chỉnh browser smoke dùng launcher.

Owner yêu cầu làm đẹp footer thêm. Đã đổi sang logo mark lime lớn và ba cụm hotline/email/địa chỉ cùng hàng trên desktop, có đường phân cách và hotline nổi bật. Tablet xếp thương hiệu trên thông tin, mobile dùng các hàng có divider. Giữ toàn bộ thông tin dạng văn bản. Đã build/deploy18080, kiểm tra Chrome360/390/768/1366/1920 PASS và xem ảnh desktop1920/mobile390 thực tế. Không có control trong footer, không tràn ngang, chat launcher mở bình thường và không che thông tin.

## Nội dung đầy đủ, khuyến mãi và tồn kho — 2026-12-07

Commit f03d247 thêm discount_percent lưu riêng với giá gốc. Migration008 gán ngẫu nhiên5–15% đúng một lần cho sản phẩm đang có, chạy lại giữ mức đã chỉnh. Sản phẩm mới mặc định0. Quản lý nhập0–100%, 0 tắt giảm giá. Giá bán làm tròn xuống đến đồng, dùng chung cho Product/cart/checkout và SQLsort/filter. Transaction khóa sản phẩm và so giá sau giảm, lịch sử đơn giữ snapshot. Đã thêm giá gốc gạch ngang, badge giảm, số tồn trên catalog/detail, thông tin khuyến mãi ở giỏ và quản lý. Bỏ link Tiếp tục chọn sản phẩm. Toast dùng timer2000ms và CSSexpiry2s, reset khi thêm tiếp, ẩn khi quay lại BFCache, version shop.js để cập nhật cache.

Commit0d676ed thêm009 với mô tả3đoạn và10–12specs cho đủ36model. Nội dung có nguồn hãng trong PRODUCT_SOURCES.md, phân biệt GO+PLAY2016, AirPodsPro2Lightning2022 và BoseQC Ultra2023. Mỗi field chỉ cập nhật khi còn blank hoặc khớp seed cũ, giữ gallery và chỉnh sửa admin. Clone xác nhận rerun không đổi dữ liệu, thử chỉnh riêng description/specs được giữ và fixture đã restore.

PASS Java17WAR,45Java regression,13promotionHTTP/database,52legacyHTTP/database và18buy-nowHTTP/database. ChromePASS360/390/768/1280 gồm noJSnativePOST toast tự mất, reload không lặp flash, thêm tiếp reset timer, giá/giỏ/checkout, commerce,upload/profile. Cốc Cốc headless xác nhận toast tự ẩn sau2001ms. Root kiểm tra HTTP cả36detail trên clone vàdemo đều có3đoạn/ít nhất10specs, giá giảm và tồn kho. FinalUIroot đã xem ảnh mobile/desktop. Không có lỗi kiểm thử còn mở.

Đã apply008/009 vào webloa và deploy WAR mới lên18080. Mức giảm demo hiện cố định trong DB, mỗi mẫu5–15% theo yêu cầu Owner. Giá gốc và tồn khởi tạo vẫn là dữ liệu mẫu. Ảnh docs catalog/detail được cập nhật theo nội dung và khuyến mãi mới.

Đã thêm số Đã bán trên card catalog và trang chi tiết, định dạng số theo vi-VN và hiện cả0. Dùng products.sales_count hiện có, tăng khi đặt đơn và giảm khi hủy đơn theo transaction OrderDAO, gồm bộ đếm khởi tạo của seed. Số này bao gồm đơn đang xử lý. Hai JSP và shop.css được cập nhật. Build Java17 và HTTP đối chiếu số đếm với DB cho sản phẩm cũ/mới cùng12card trên18080 PASS, git diff --check PASS. Đã deploy bản review mới.

## Tối ưu giao diện quản lý — 2026-12-07

Commit fb4280e sửa editor dùng toàn bộ chiều rộng, hai cột bán hàng/nội dung và thư viện ảnh trên desktop, một cột mobile. Cặp input dùng grid, checkbox bỏ padding kế thừa, text nhập font400. Gom nút ảnh thành nhóm, thêm màu thao tác bỏ ảnh và trạng thái disabled, làm rõ upload/select và thanh lưu/hủy. Bỏ breadcrumb quay lại trùng lặp. Đồng bộ navigation, primary/secondary buttons, bộ lọc, dashboard, ledger, đơn hàng và chat quản lý. Order nav nằm trong cùng shell, status badge có màu theo trạng thái. CSS phần đơn được scope manager-orders. Các trường POST, version, originalStock và CSRF tiếp tục dùng cùng tên.

PASS build Java17,13 promotion HTTP/database gồm lưu form quản lý và rollback validation. Chrome kiểm tra8màn hình trên360/390/768/1280/1440, không tràn trang hoặc input vượt label, control tối thiểu44px, căn hàng input, gallery thêm/giải mã ảnh/đổi thứ tự và native validation giữ token chỉnh sửa. Kiểm tra riêng form đơn PENDING trên5kích thước, select/note/nút cập nhật vừa khung và không submit. Fixture đơn chỉ tạo trong clone, đã xóa đúng ID/UUID và xác nhận0 bản ghi. Root đã xem ảnh editor/list/order và xác nhận bản18080 trên390/1280 gồm font400 và nút xóa bộ lọc có viền. Không có lỗi kiểm tra còn mở.

Đã deploy bản quản lý mới lên18080, ảnh dashboard/editor/list trong docs/screenshots cập nhật. Test/manager_ui_smoke.mjs là kiểm tra bố cục quản lý qua Chrome CDP, dùng instance kiểm thử18081.

Theo yêu cầu Owner, ngưỡng hàng sắp hết đổi thành stock<10. Bộ lọc danh sách và chỉ số dashboard cùng hiển thị Hàng sắp hết (<10), bao gồm0–9. Build PASS, HTTP/database clone kiểm tra0,9,10 xác nhận filter và dashboard khớp nhau, fixture đã restore. Đã cập nhật bản18080.

## Điều hướng và bộ lọc tự động — 2026-12-07

Đã bỏ mũi tên trang trí ở nút/liên kết, caret tài khoản, select và spinner inputnumber. Gallery dùng nhãn Trước/Sau. Menu manager có Quản lý dẫn dashboard, Cửa hàng dẫn products và Đăng xuất POST có CSRF. Đã bỏ nút Quản lý đứng cạnh menu và breadcrumb Quản lý cửa hàng trên danh sách đơn.

Thêm management-filters.js dùng GET AJAX cho đơn quản lý, danh sách sản phẩm và lịch sử tồn. Select/date áp dụng ngay, từ khóa/điện thoại/mã sản phẩm debounce300ms. Giữ focus/caret, hủy request cũ ngay khi nhập tiếp, cập nhật URL/back/forward, xóa lọc tại chỗ và báo lỗi ngày/không tải được dữ liệu. Nút lọc thủ công chỉ hiện khi JavaScript chưa hoạt động. Tìm chính xác mã đơn tiếp tục dùng form riêng.

Build PASS, Chrome MANAGER_FILTER_SMOKE_PASS gồm status/date/phone, race request, focus/caret, back/reset, khoảng ngày sai, inventory q/state/stock, ledgerproduct, dropdown/POSTlogout và mobile. Hai fixture đơn chỉ tạo trên clone, đã cleanup đúng ID/UUID và xác nhận0 bản ghi. BROWSER_SMOKE_PASS luồng catalog/filter/gallery/cart/toast/COD/manager/upload/profile/dashboard. Root kiểm tra bản18080 ở1280/390, xem ảnh menu và trang đơn thực tế. Đã deploy bản review, không có lỗi kiểm tra còn mở.

## Header, danh mục và bộ lọc bám cuộn — 2026-12-07

Đã gỡ nhóm liên kết cạnh logo. Header dùng grid cho logo, tìm kiếm và tài khoản/giỏ hàng, tìm kiếm xuống hàng riêng trên mobile. Năm thẻ danh mục dùng ảnh local của sản phẩm hiện có, có trạng thái hover/focus/đang chọn. Tablet hiển thị năm thẻ cùng hàng, mobile dùng hai cột và thẻ lẻ cuối chiếm cả hàng. Tra ảnh theo tên danh mục đã chuẩn hóa chữ hoa/thường.

Bộ lọc sticky trên màn hình rộng hơn 760px, bám cách mép trên 20px và dừng trong khung catalog. Khi cửa sổ thấp, khung lọc có thanh cuộn riêng để truy cập các mục cuối. Mobile dùng bố cục thường. Launcher chat tránh hàng tiêu đề bộ lọc để thao tác Đặt lại thuận tiện. CSS storefront/account được thêm phiên bản URL để tải kiểu mới.

Build và Chrome BROWSER_SMOKE_PASS cho catalog, phân trang, lọc, gallery, toast, giỏ và cập nhật số lượng. STOREFRONT_LAYOUT_SMOKE_PASS trên 360/390/768/1280/1920 cùng cửa sổ cao 600px, kiểm tra vị trí sticky khi cuộn nhiều lần, giới hạn trước footer, ảnh danh mục, tìm kiếm và menu tài khoản. Đã sửa lỗi tương thích JSP và đường dẫn ảnh trong giai đoạn kiểm thử. Root xem ảnh desktop/mobile và kiểm tra trực tiếp bản18080, gồm launcher không che Đặt lại. Tìm kiếm kiểm thử dùng tên sản phẩm đang bán để hỗ trợ dữ liệu quản lý đã chỉnh. Đã triển khai website review và cập nhật ảnh catalog.

## Giỏ hàng và trình chiếu loa nổi bật — 2026-12-07

Commit f992c80 làm nổi bật giỏ bằng nền lime và badge số lượng tương phản, thêm vùng bấm44px cho Đặt lại/Xóa bộ lọc. Ảnh danh mục tai nghe dùng ảnh Bose QuietComfort Ultra nền trong suốt hiện có. Phần giới thiệu được render trên mọi trang catalog, kể cả khi lọc không có kết quả. Bấm thẻ danh mục và Đặt lại dùng AJAX, giữ nguyên vị trí và hero, trạng thái slide/tạm dừng tiếp tục được giữ khi lọc.

Trình chiếu dùng ba mẫu đang bán với ID1/3/4 gồm Aura Studio4, JBL Authentics300 và Bose Portable Smart Speaker. DAO chỉ lấy mẫu active. Ảnh local hiện có đã kiểm tra kênh alpha, trình chiếu chuyển mỗi5giây với hiệu ứng fade, có lựa chọn trực tiếp và tạm dừng/tiếp tục. Tự dừng khi hover/focus/tab ẩn và theo prefers-reduced-motion. Khi cả ba mẫu bị ngừng bán, phần chữ giới thiệu tiếp tục render. Các selector hero được tách khỏi vùng AJAX thay thế.

PASS build Java17 và45 Java regression, Chrome BROWSER_SMOKE_PASS cho catalog/filter/pagination/gallery/cart/toast. HERO_STOREFRONT_SMOKE_PASS trên360/390/768/1280 xác minh ba ảnh RGBA, thumbnail tai nghe sáng, vùng bấm44px, liên kết từng slide, tự chuyển5giây, tạm dừng, hover/focus, tab ẩn và reduced motion. Năm danh mục GET giữ giới thiệu, bấm danh mục/Đặt lại AJAX giữ node/slide/pause, lọc không kết quả và xóa lọc đều PASS. Root đã xem ảnh desktop/mobile. Đã deploy18080 và kiểm tra HTTP trang mặc định, danh mục tai nghe và tìm kiếm không kết quả đều giữ phần giới thiệu với ba slide. Ảnh catalog trong docs được cập nhật.
# Manager dashboard và thông báo đơn hàng — 2026-12-08

Dashboard hiển thị đủ 7 ngày theo ngày đặt, ngày không có doanh thu hiện 0 ₫. Thẻ doanh thu ghi rõ lũy kế. Ba nhóm chờ xác nhận, yêu cầu trả hàng và chờ hoàn tiền có vùng bấm, badge số lượng riêng, màu nhấn khi có công việc. Thẻ tồn kho chứa cả sắp hết 1–9 và hết hàng 0 với liên kết lọc tương ứng. URL management.css được cập nhật phiên bản để trình duyệt tải giao diện mới.

Migration 015-manager-notifications.sql tạo sự kiện manager dùng chung và trạng thái đọc theo từng tài khoản. Đơn mới, yêu cầu trả hàng và khoản chờ hoàn tiền được ghi cùng transaction nghiệp vụ, khóa unique chống trùng. Chuông tự cập nhật mỗi 10 giây khi tab hiển thị, mở đúng đơn, hỗ trợ đọc từng mục hoặc tất cả đến con trỏ hiện tại. Đánh dấu đã đọc giữ nguyên công việc đang chờ. Migration bổ sung các công việc đang tồn tại và giữ trạng thái đọc khi chạy lại.

Danh sách sản phẩm phân trang 20 mục, truy vấn lấy tối đa 21 để xác định trang tiếp theo. Bộ lọc, sắp xếp và trang được giữ khi mở/sửa/lưu sản phẩm và xử lý đơn, gồm duyệt trả hàng. Tham số quay lại chỉ chứa các trường bộ lọc được cho phép, liên kết luôn trỏ về danh sách trong ứng dụng.

PASS 48 Java regression, build WAR, 26 HTTP/database notification checks, dashboard đối soát dữ liệu và ranh giới 7 ngày, setup mới với migration 015 và chạy lại. Chrome PASS manager dashboard, chuông và đánh dấu đọc, vòng lưu sản phẩm, phân trang, quay lại danh sách sau xác nhận thanh toán, inbox/refund và responsive 360/390/768/1280. Đã xem ảnh desktop/mobile. Demo 18080 được sao lưu vào build/manager-demo-before-015-20261208.sql, áp dụng migration và triển khai, kiểm tra lại trang khách/manager. Chưa commit/push.
# Nhận hàng trả và giữ bản nháp manager — 2026-12-08

Migration 016-return-receiving.sql bổ sung phiếu nhận hàng trả và số lượng theo sản phẩm. Chỉ các lượt duyệt trả hàng mới tạo phiếu chờ nhận. Đơn đã duyệt trước nâng cấp hiện hướng dẫn đối chiếu tồn kho thủ công. Manager xác nhận khi nhận đủ hàng trả, nhập số lượng còn bán được và ghi lý do khi có hàng không nhập kho. Transaction khóa đơn và sản phẩm theo thứ tự ID, kiểm tra giới hạn số lượng/tồn kho, ghi biến động cùng phiếu nhận. Retry và submit đồng thời chỉ cộng kho một lần. Việc nhận hàng giữ doanh thu và trạng thái hoàn tiền đã ghi nhận khi duyệt.

Dashboard có thêm nhóm Chờ nhận hàng trả, tính trong Đơn cần xử lý, tự cập nhật số đếm mỗi 10 giây khi tab hiển thị qua truy vấn summary riêng. Duyệt trả tạo thông báo manager chờ nhận hàng. Danh sách đơn có bộ lọc Chờ chuyển khoản và nhãn hạn thanh toán ngay trên dòng đơn. Hủy chỉnh sửa sản phẩm giữ bộ lọc/trang. Xung đột chỉnh sửa giữ nội dung nhập, cập nhật version và tồn kho mới để manager đối chiếu và lưu lại.

PASS 48 Java regression, build WAR, 26 notification checks, dashboard đối soát, setup database mới và migration chạy lại. return_receiving_smoke.py PASS nhập một phần hàng còn bán được, validation, CSRF, rollback khi lỗi giữa transaction, 4 submit đồng thời, bản nháp sau xung đột tồn, bộ lọc chờ thanh toán, bảo vệ đơn cũ. Chrome PASS nhận hàng trả qua form, dashboard tự giảm số chờ sau nhận, cùng luồng manager trước đó trên 390/1280 và kiểm tra các trang ở 360/390/768/1280. Demo 18080 được sao lưu ở build/demo-before-016-20261208.sql trước migration và triển khai. Chưa commit/push.
