# Handoff — 2026-12-06

## Nâng cấp hiểu chatbot — 10/12/2026

Phát hành đã xác minh: code `4c6190751fbe5aed1970f067cf8c89a31b6a0fd2` trên origin/main, tác giả ngotuna23a; GitHub Actions run `48571416444` success. Railway app deployment `8d491b02-799f-44fe-a1d2-f69221c25585` SUCCESS. Public catalog HTTP 200, support.js khớp source, guest không đọc được báo cáo. Sau deploy cả app/MySQL vẫn Serverless config+manifest true, một replica, 500 MB/1 vCPU. Không đổi MySQL deployment/volume/billing. Smoke public chỉ đọc, không tạo chat/đơn, 0 paid Claude calls; không chạy lại natural sleep/wake. Runtime QA riêng đã dừng. Bằng chứng ignored: build/bot-public-smoke.json.

Owner duyệt cải thiện khả năng hiểu câu hỏi. Đã thêm BotIntent với schema ID/topic/detail/ask, prompt nhận câu hiện tại đã lọc từ và context có cấu trúc. FAQ rõ chạy local; câu khó/mixed dùng một API call trong quota hiện có. Backend dựng chính sách/thông số, đọc lại giá/tồn, không cấp quyền thao tác commerce. Ngữ cảnh bổ sung thương hiệu tránh, sở thích, phủ định/đổi ý và tham chiếu mẫu thứ nhất/thứ hai; câu mơ hồ làm rõ trước.

QA Java: 48 regression, 241 bot, 90 corpus, 32 intent, 6 cold connection, 10 Serverless PASS. Corpus local trước/sau 63/90 → 90/90, không phải live-model benchmark. JDBC mocked Planner, HTTP và browser 7 widths/390×450 PASS. Dữ liệu test chỉ trên webloa_redesign_verify/18081; không có Claude key trong runtime QA. Không thay dependency, migration hoặc credential. Chi tiết giới hạn tại CHATBOT_QA.md và CHATBOT_KNOWLEDGE.md.

Đã kiểm tra control-plane trước release: trial=true, không payment method, credit khoảng 4,939 USD; app/MySQL Serverless config+manifest true, một replica, 500 MB/1 vCPU. Không thay billing/volume. Chưa đo live-Claude accuracy/token/latency/cost của prompt mới. Thông tin phát hành ghi bổ sung sau khi deploy được xác minh.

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


## Customer Portal refinement và QA — 2026-12-08

Trạng thái Final Owner Review Gate. Thay đổi ở workspace và instance test loopback 18081. Database webloa_redesign_verify trên port 13316. Instance được khởi động bằng build/deploy-support.ps1 với database test mặc định. Demo chính 18080 và database webloa không được triển khai hoặc ghi dữ liệu trong đợt này. Chưa commit/push.

### Phát hiện và xử lý

| Mức độ | Phát hiện | Kết quả |
| --- | --- | --- |
| P2 | Hai ô tìm kiếm cùng màn hình | Giữ ô header, dùng hidden field để bộ lọc tiếp tục gửi từ khóa |
| P2 | Chọn danh mục làm mất tìm kiếm và bộ lọc | Giữ điều kiện hiện tại, reset page khi đổi điều kiện, đồng bộ header kể cả native form, hỗ trợ Back/Forward |
| P2 | Mặc định giá giảm dần và nhiều nhãn nhiễu | Mặc định Nổi bật theo sales_count DESC, id ASC. Giữ tùy chọn giá và mới nhất. Catalog ẩn Đã bán 0, hiện trạng thái stock 0/1–9/10+ |
| P3 | Thiếu CTA rõ trên card và tên thương hiệu lệch | Thêm Xem chi tiết trên vùng click của card, thống nhất TUNA SHOP. Mô tả đã clamp 2 dòng nên giữ quy tắc hiện có |
| P3 | Khối cuối catalog lặp ý tưởng banner | Dùng khối Bán chạy gọn, chỉ lấy sản phẩm sales_count > 0, tự ẩn khi chưa có dữ liệu |
| P2 | Thiếu hướng dẫn sau bán tại detail/footer | Thêm ETA 3–5 ngày và yêu cầu trả hàng trong 7 ngày có shop duyệt. Bảo hành hướng khách liên hệ để xác nhận từng sản phẩm |
| P3 | Test cũ dùng selector và kỳ vọng nghiệp vụ cũ | Cập nhật selector header, nút chuyển trạng thái/hủy, link có back và queue work. HTTP checkout kiểm tra bán tăng ở bước hoàn tất, dùng lỗi constraint để kiểm tra rollback |

Product Detail giữ gallery, specs, số tồn cụ thể, quantity và mua ngay/thêm giỏ. Banner giữ nguyên scripts/hero.js với chu kỳ 5 giây và hành vi hover/focus/tab ẩn. Cart, Checkout, Profile, Orders, Notifications và Chat đã được rà qua test HTTP/browser. Các màn hình này giữ bố cục hiện có khi chưa phát hiện lỗi tái hiện.

Lưu ý dữ liệu bán hàng đã đối chiếu lại với code hiện tại. OrderDAO tăng sales_count khi COMPLETED và ReturnDAO giảm khi duyệt trả. Đây là dữ liệu hiện có, có thể bao gồm dữ liệu khởi tạo trước đây. Không thêm lượt bán mẫu trong đợt này.

### Kết quả test

- Java regression 48 PASS, 0 FAIL. Build WAR bằng Java 17 PASS.
- HTTP/database regression 56 PASS, purchase 18 PASS, promotions 13 PASS, fulfillment 77 PASS, notifications 29 PASS, commerce updates 27 PASS.
- Account, registration, profile, support chat và return receiving PASS. Receiving gồm rollback và 4 submit đồng thời chỉ cộng kho một lần.
- checkout_concurrency_smoke.py PASS hai session tranh sản phẩm cuối và cùng requestKey submit đồng thời. Đối soát số đơn, stock và cleanup fixture trong finally.
- BROWSER_SMOKE_PASS cho gallery, full-card click, filter/pagination, toast 2 giây, cart quantity, native/AJAX add, COD, manager xác nhận và khách thấy trạng thái.
- HERO_STOREFRONT_SMOKE_PASS kiểm tra tự chuyển, hover/focus/tab ẩn, danh mục và empty results giữ banner.
- NOTIFICATIONS_BROWSER_PASS kiểm tra trạng thái đơn, badge chat phản hồi, chưa đọc qua trang và đọc tin. COMMERCE_BROWSER_PASS kiểm tra inbox và xác nhận hoàn tiền qua form.
- customer_refinement_browser.mjs PASS ma trận 7 chiều rộng 360/390/768/1024/1280/1440/1920. Có catalog, detail, login, register, profile, orders, order detail khi có fixture, cart, checkout, notification và chat panel. Kiểm tra tràn ngang, field bị cắt và lưu kết quả từng route/width ở build/refinement-results/responsive.json.
- Kiểm tra riêng native header search khi tắt JS giữ brand/price/sort. AJAX thất bại chuyển sang navigation thông thường. Search/category/history và empty state PASS.
- git diff --check PASS. Cảnh báo LF/CRLF của Git không làm thất bại check.

Log thô ở build/refinement-results, là thư mục ignored. Một lần redirect toàn bộ stderr của PowerShell làm dừng Java test tại warning cố ý trong test lỗi DB. Đã chạy lại không redirect và nhận 48 PASS. Các lần thất bại do assertion cũ đã được sửa và retest, không tính là PASS trước khi chạy lại.

### Review và bằng chứng

Ảnh Before/After cùng route products và products?id=1 tại 390/1280 nằm trong docs/screenshots/customer-refinement/before và after. Đã xem ảnh full-page để chỉnh footer và loại khối bán chạy rỗng. Catalog trước/sau có thứ tự khác vì thay default sort theo phạm vi duyệt. Database test có fixture từ các đợt trước, ảnh dùng để đánh giá bố cục.

Đã thực hiện một lượt review riêng theo checklist và một vòng Fix/Retest. Review mã nguồn và ảnh do cùng agent thực hiện. Chưa có reviewer độc lập thứ hai nên chưa xác nhận hoàn thành Independent Review theo nghĩa người/agent khác.

### Owner cần xác nhận

- Chính sách bảo mật chưa được đăng vì chưa có nội dung xác nhận về mục đích dùng dữ liệu, thời gian lưu, chia sẻ và cách yêu cầu xử lý dữ liệu.
- Bảo hành hiện là hướng dẫn liên hệ. Cần thời hạn, điều kiện, đơn vị tiếp nhận và phạm vi từng sản phẩm trước khi đăng thành chính sách.
- Giao hàng và trả hàng chỉ mô tả chức năng đã có. Điều kiện phí vận chuyển, hàng lỗi, phí trả, đổi mới và thời hạn xử lý cần Owner xác nhận nếu muốn công bố thêm.
- Thông tin ngân hàng vẫn là demo theo lựa chọn trước của Owner. Kiểm thử chuyển khoản là xác nhận thủ công, chưa kiểm chứng giao dịch tiền thực.

### Hai tính năng nâng cấp

So sánh sản phẩm có giá trị cho các mẫu cùng danh mục. Đề xuất tối đa 3 sản phẩm, chuẩn hóa key và đơn vị specs, hiển thị Chưa có dữ liệu với trường thiếu. Trước khi implement cần Owner duyệt phạm vi danh mục, danh sách trường và vị trí thao tác. Chi phí trung bình vì specs hiện là các cặp text khác nhau giữa loại hàng.

Đánh giá từ người đã mua giúp bổ sung thông tin trải nghiệm. Đề xuất gắn với order_item đã nhận, một đánh giá mỗi lượt mua, chốt cách xử lý đơn đã trả, quyền chỉnh sửa và moderation. Chi phí cao hơn vì cần schema, quyền truy cập, xử lý spam và giao diện duyệt. Hai tính năng đang ở mức đề xuất.

Bước tiếp theo là Owner review UI trên instance 18081 và xác nhận nội dung chính sách. Cần reviewer độc lập trước khi xác nhận hoàn tất cổng Independent Review.


## Chính sách mẫu cho demo — 2026-12-08

Owner đã duyệt dùng chính sách mẫu về bảo hành và bảo mật vì dự án đang demo. Mục này thay thế các ghi chú chờ xác nhận hai chính sách trong đợt refinement trước.

Đã thêm nội dung mẫu tại footer dùng chung. Chọn thời hạn bảo hành mẫu 12 tháng kể từ khi nhận cho lỗi kỹ thuật, có hướng dẫn liên hệ theo mã đơn và phạm vi loại trừ. Detail dùng cùng thời hạn và ghi rõ đây là chính sách mẫu. Mục bảo mật mô tả các nhóm dữ liệu tài khoản/đơn/chat, mục đích sử dụng, cookie phiên, quyền theo tài khoản, yêu cầu xem/sửa/xóa và việc reset dữ liệu demo. Bốn mục footer xếp bốn cột desktop và một cột mobile. Vận chuyển 3–5 ngày, trả hàng 7 ngày và thông tin liên hệ tiếp tục dùng nội dung hiện có.

Nội dung được tự soạn cho TUNA SHOP, tham khảo cách tổ chức chủ đề của [chính sách bảo hành CellphoneS](https://cellphones.com.vn/chinh-sach-bao-hanh) và [chính sách bảo mật CellphoneS](https://cellphones.com.vn/chinh-sach-bao-mat). Mốc 12 tháng là lựa chọn mẫu cho demo, không phải dữ liệu bảo hành đã xác minh của từng hãng.

Build WAR Java 17 PASS. POLICY_UI_PASS trên Chrome thật tại 360/390/768/1024/1280/1440/1920, mở cả bốn mục để kiểm tra tràn ngang và đối chiếu bảo hành ở detail. Đã xem ảnh mobile. Ảnh kiểm tra nằm ở build/refinement-results/policies. Chỉ cập nhật instance test 18081, chưa commit/push hoặc triển khai demo chính. Reviewer độc lập vẫn là phần chưa hoàn thành của cổng review trước.


## Ảnh đơn hàng và thao tác Customer Portal — 2026-12-08

Đã thực hiện plan tiếp theo sau review UI/UX. Thay đổi ở workspace và instance test 18081, database disposable webloa_redesign_verify. Demo chính chưa được cập nhật, chưa commit/push.

- P2 ảnh đơn cũ bị vỡ. OrderDAO preview dùng cùng Product/readProduct/getImageUrl với catalog, bao gồm gallery và quy tắc đường dẫn ảnh seed cũ. Đã thêm fallback khi tải ảnh lỗi. ProductDAO.images truy vấn theo nhóm ID để phục vụ thumbnail checkout và chi tiết đơn, giữ cả sản phẩm đã ngừng bán. Không sửa dữ liệu sản phẩm để che lỗi đường dẫn.
- P2 chat che các nút và vùng thanh toán. Mở rộng vùng tránh va chạm cho button, field, order-open và payment-choice trên cả desktop/mobile. Chat theo visualViewport và chiều cao panel khi viewport bị thu nhỏ. Khi không còn khoảng trống an toàn, launcher tạm ẩn và cập nhật lại khi cuộn/focus/resize.
- P3 đơn nhiều loại gây hiểu nhầm. Preview ghi số loại và tổng số lượng, thêm dòng và … loại sản phẩm khác. Chi tiết đơn và checkout có ảnh từng dòng với ảnh dự phòng.
- P3 số đếm giỏ không rõ nghĩa. Header giữ tổng số lượng, tiêu đề giỏ và tóm tắt ghi số loại cùng tổng số lượng. Tóm tắt tính theo các dòng được chọn và cập nhật khi đổi quantity.
- P3 thiếu hiện/ẩn mật khẩu. Thêm control ở đăng nhập, đăng ký và ba ô đổi mật khẩu, giữ nội dung, autocomplete và validation. Nút có aria-label và aria-pressed.

### Kết quả kiểm thử

Build Java17 WAR PASS. 48 Java regression PASS. Purchase 18 PASS, fulfillment COD/bank/returns 77 PASS và profile HTTP/database PASS. BROWSER_SMOKE_PASS gồm filter/pagination/gallery, toast, cart quantity/select-all. NOTIFICATIONS_BROWSER_PASS gồm trạng thái đơn, badge chat, đánh dấu đọc và preview đơn.

Test mới test/customer_orders_ux.mjs chỉ chạy trên port18081/database disposable. PASS ảnh đơn cũ tải được, đơn hai loại/năm sản phẩm, ảnh lỗi chuyển placeholder, hiện/ẩn password giữ giá trị, selection summary, thumbnail detail/checkout. PASS 7 chiều rộng 360/390/768/1024/1280/1440/1920 cho orders, detail, profile, cart và checkout, cuộn qua các control để đo không giao với launcher. PASS panel nhập chat trong viewport cao450px.

Đã xem ảnh mobile/desktop sau sửa. Ảnh Before/After nằm ở docs/screenshots/customer-orders-fix. Các ảnh After có fixture đơn hai loại và fixture được cleanup sau test. Review toàn trang trên build/customer-review kiểm tra tràn ngang ở84 tổ hợp, checkout bổ sung7 tổ hợp. Thêm script mới vào hướng dẫn kiểm thử README.

### Giới hạn bàn giao

Thumbnail của đơn hiện lấy ảnh hiện tại trong catalog. Tên, giá và số lượng giữ snapshot của đơn. Chưa có snapshot ảnh tại thời điểm mua. Kiểm tra bàn phím dùng mô phỏng viewport thu nhỏ trong Chrome, chưa kiểm tra bàn phím trên thiết bị mobile thật.

Dừng tại Owner Review Gate với bản test http://127.0.0.1:18081/Webbanloa/products. Demo18080 vẫn dùng bản trước nên cần review ở18081 để thấy các sửa đổi.


## Chốt phiên bản CV/demo — 2026-12-08

Owner đã cho phép Independent Review, cập nhật demo local và commit/push sau QA. Mục này thay thế trạng thái Owner Review Gate của các đợt trước.

Reviewer độc lập đã rà toàn bộ diff và bằng chứng test. Kết quả không có lỗi P1/P2 chặn demo. Hai góp ý P3 về accessible description của số giỏ và nhãn hiện mật khẩu theo từng trường đã được sửa, reviewer retest và xác nhận 0 phát hiện còn mở.

QA cuối gồm build Java17,48 Java regression, HTTP56, notification29, concurrency checkout cùng requestKey và tranh sản phẩm cuối, return receiving rollback/concurrent retry PASS. CUSTOMER_ORDERS_UX_PASS, CUSTOMER_REFINEMENT_PASS77 viewport checks và NOTIFICATIONS_BROWSER_PASS trên bản build cuối. Đã sửa predicate chờ tải notification trong test về chuỗi UTF-8 đúng, bổ sung cập nhật vị trí chat khi nội dung DOM thay đổi.

Đã sao lưu WAR/database demo tại build/release-backup-20261208, triển khai dist/Webbanloa.war lên demo18080. Không áp dụng migration mới trong đợt này. DEMO_RELEASE_SMOKE_PASS read-only cho catalog, AirPodsPro id9, DenonHome250 id14, login/register, ảnh, footer4 mục, mobile390 và desktop1280. Đã cập nhật ảnh catalog desktop/mobile từ demo chính. Database ghi test chỉ dùng webloa_redesign_verify.

Remote là https://github.com/ngotuna23a/wenloademo.git, nhánh main. Git local dùng user.name ngotuna23a và email noreply235090213 của tài khoản mới. Trước phát hành, remote không có commit mới ngoài các commit local đang chờ push.

Giới hạn được giữ rõ cho người xem CV. Thanh toán chuyển khoản xác nhận thủ công, thông tin ngân hàng và chính sách là mẫu demo, ảnh lịch sử dùng catalog hiện tại. Responsive kiểm tra Chrome thật với viewport mô phỏng, bàn phím thiết bị thật chưa được kiểm tra. Runtime demo vẫn dùng Tomcat local hiện có. Phiên bản dành cho trình diễn trên máy hiện tại.


## Public Railway trial deployment — 2026-12-08

Owner xác nhận tạo project tuna-shop-demo, sau đó duyệt dùng toàn bộ5USD credit trial khi Railway không cho đặt hardlimit4,5USD/4USD. Softalert tối thiểu5USD, hardlimit tối thiểu10USD hoặc0. Không có hạn mức4,5USD được đặt thành công, không nâng gói trả phí. Dịch vụ dừng theo chính sách hết credit/trial của Railway.

Đã build/deploy Tomcat9/Java17 tại https://tuna-shop-production.up.railway.app, database MySQL8 riêng và volume ảnh riêng. Init job dùng mạng nội bộ, không mở TCP proxy database public. Từng thử tạo proxy nhưng automatic approval review từ chối vì bề mặt DB Internet, đã chuyển sang job nội bộ thành công. Job kết thúc0 và policyNEVER.

Phát hiện migration014 dùng ALTER/INDEX IF NOT EXISTS không tương thích MySQL8. Đã sửa theo information_schema/PREPARE, giữ hành vi rerunnable. Setup disposable local PASS. Cloud init đủ36sản phẩm và2tài khoảnpublic, không dùng dữ liệu đơn/tài khoản thật từ database local.

Cloud HTTP/browser PASS HTTPS, Secure/HttpOnly cookie, auth/phân quyền, ảnh/gallery, filter/pagination, toast, cart, COD replay/cancel/restock. Upload ảnh được đối chiếu SHA256 và giữ qua restart cùng account/đơn. Browser test đã sửa xử lý contextPath rỗng để chạy được tại domain gốc, ma trận7chiều rộng PASS. Script test riêng và logs tạm ở build, không commit credential.

Independent review hạ tầng không thấy lỗi chặn bản chạy. Góp ýP2 CRLF đã sửa bằng .gitattributes và P3 tài liệu đã cập nhật. LiveDemo, tài khoảndemo và thời hạn trial được ghi trong README. Docker engine local chưa chạy, image được build/kiểm thử thực trên Railway.

## 08/12/2026 — Claude chatbot release

Owner đã thêm key vào Railway và yêu cầu tiếp tục tích hợp. Key được kiểm tra bằng boolean presence, không đọc ra output hoặc lưu vào source. Migration017 đã chạy private database qua job migration-only, giữ snapshot chat trước nâng cấp. Public app đã deploy với SHOP_BOT_ENABLED=true, healthcheck PASS.

Bot trả chính sách local; câu catalog dùng retrieval tối đa6 sản phẩm, có budget/category constraints và dữ liệu mới theo từng câu hỏi. Claude chỉ trả tối đa2 IDs trong JSON, response được kiểm tra chặt. Giá/tồn/spec được lấy lại từ DB sau API. Nội dung hiển thị dùng text node, chỉ server-created marker mới thành link nội bộ. Câu query gửi Claude được dựng lại từ catalog words/features và khoảng giá, không gửi nguyên lời khách, tài khoản, đơn hoặc history. Không có tools hay tác vụ ghi commerce.

Quota reservation30/ngày toàn shop,10/hội thoại/ngày,500 lifetime lưu DB trước request. Same requestKey không charge lại. API failure cũng giữ reservation và không retry. Có2slot/instance, input400ký tự/10000bytes, output128tokens, response64KiB/deadline12s. Manager reply hoặc Gặp nhân viên dừng bot. Bot revision loại phản hồi in-flight cũ kể cả đã bật lại AI.

Các vấn đề đã xác minh và sửa trong QA/review

- P2 counter INSERT IGNORE nâng shared lock thành exclusive gây deadlock khi concurrency. Đổi upsert lấy exclusive lock ngay, burst sát trần chỉ cho đúng1call còn lại.
- P2 retrieval bỏ lọt sản phẩm rẻ trướcLIMIT, mất family tai nghe và feature constraints. Đã thêm price/category constraints, score cả specs/description và canonical feature vocabulary.
- P2 routing bao lâu trả nhầm policyshipping cho câu hỏi pin. Scope chặn rõ code/prompt injection/thơ/dịch và dữ liệu email/số điện thoại trước API.
- P2 stream body có thể vượt timeout. Bounded subscriber và deadline toàn response đã thêm, có test slowbody thật trên loopback.
- P2 compose mobile bị clip tại390x450 khi thêm controls. Compact welcome, min-height0 cho log và giữ compose, browser retest PASS.
- P2 response stale khi manager tiếp quản hoặc tắt/bật lại bot. Revision trong transaction cùng conversation lock, JDBC race test PASS.

Kết quả thực tế

- 48 Java regression PASS,43 bot unit checks gồm JSON strict/unknownID/XSS marker/budget/size/HTTP429/oversize/slowbody, không gọi API trả phí trong unit.
- JDBC disposable PASS new product discovery và giá cập nhật sau mock call, budget/category, concurrent duplicate, cooldown, perconversation/global/lifetime caps, unread, mode revision và manager takeover.
- Chat legacy flagfalse smoke PASS. Bot HTTP PASS scope/policy/privacy/CSRF/ownership/replay/human/manager/unread. HTTP commerce56 PASS và restore fixtures.
- Browser360/390/768/1024/1280/1440/1920 PASS, link sameorigin, text XSS, mode controls và390x450 composeInside. Đã xem ảnh sau sửa trong build/shop-bot-ui, là ignored evidence. Chưa test bàn phím thiết bị thật.
- Independent Review do agent khác thực hiện3vòng, final no verified P1/P2 blocker, independent unit42 PASS trước khi bổ sung slowbody check43.
- Public2paid Claude calls PASS cho JBLGo4 dưới1triệu và tai nghe chốngồnBluetooth. Replay giữ nguyên sốmessage, policy/scope trả local, handoff thành công. Assertion đầu dùng nhầm ID31 của DBtest, đã sửa test đối chiếu ID thực trong cloudcatalog và pass.

Giới hạn được giữ rõ trong README. Bot chưa xử lý order lookup, hành động hủy/trả/hoàn hoặc multi-turn pronoun context. Rule-based filter có thể từ chối câu phù hợp/mơ hồ, không bảo đảm hiểu mọi cách diễn đạt. Facts backend được ground từ catalog nhưng chất lượng lựa chọn theo feature vẫn phụ thuộc dữ liệu và model. API quota không đồng nghĩa spending cap Anthropic, Railway vẫn trong trial đã được Owner duyệt.

## 08/12/2026 — Sửa tư vấn nhu cầu và hội thoại nối tiếp

Owner tái hiện câu “tôi dùng cho mục đích đi camping” bị trả fallback sau khi đã nhận gợi ý. Root cause là retrieval không map nhu cầu sang catalog, relevance gate chỉ tìm tên/loại sản phẩm và mỗi câu bị xử lý độc lập. Đã bổ sung BotConversation với typed purpose/family/budget/focus/exclude. Camping ưu tiên loa Bluetooth đang còn hàng với pin/độ gọn/chống nước trong truy vấn; câu ngữ cảnh có ngân sách mới sẽ dùng giá mới, giữ nhu cầu cũ.

BotDAO đọc tối đa20tin/30phút trước request hiện tại từ chính conversation đã xác minh. Chỉ roleBOT có marker hợp lệ mới cung cấp last productIDs, đọc lại sản phẩm active hiện tại. Context reset khi roleADMIN hoặc modehandoff/resume. Không dùng raw history hoặc thông tin khách trong payloadClaude. Chi tiết pin, sạc, chống nước, kết nối, giá và tồn của mẫu vừa tư vấn được trả local, thông số thiếu được nói rõ. Gọi tên mẫu cụ thể giữa nhiều gợi ý sẽ narrow focus. Gợi ý thêm/rẻ hơn loại các mẫu trước và kế thừa budget, không có lựa chọn phù hợp sẽ giải thích và hỏi lại.

Đã bỏ cooldown5giây sau khi request hoàn tất để người dùng hỏi nối tiếp tự nhiên. Pendingguard30giây, rate500ms/session, quota persistent30/10/500, idempotency và2slot vẫn giữ. Không thêm dependency/migration, không sửa key hoặc.env.

QA62unit PASS bao gồm câu camping chính xác trong screenshot, purpose/dynamicquery/privacy, ngân sách, more/cheaper, specificmodel giữa2mẫu, pronoun, thông số pin và giới hạn message2000ký tự. JDBC disposable PASS hội thoại nhiều lượt, kế thừa budget, detail không gọi selector/không chargeAPI, scopefilter sau history, guestisolation, contextreset và TTL31phút. HTTPbot/browser7width và390x450 PASS. Reviewer độc lập chạy61unit và xác nhận không còn blockerP1/P2 đã xác minh trước khi bổ sung checkmessage-length62.

Public hotfix đã pass chuỗi camping → pin → chống nước → ngân sách1triệu → mẫu khác → scopefilter → handoff trên hội thoại QA riêng. Java regression48 và botunit62 PASS trên bản cuối. Đã cập nhật service tuna-shop, không đổi dữ liệu sản phẩm/đơn, schema hoặc key.


## 08/12/2026 — Hướng dẫn CSKH đặt/hủy/trả/hoàn

Owner đưa screenshot “Ok”, “Đặt hàng kiểu j”, “Đặt oè đâu” bị trả câu hỏi chọn loa/tai nghe. Rootcause là localrouter không có intent hướng dẫn đặt hàng, câu trả lời đơn hàng còn chung chung và fallback chỉ hướng về catalog. Thêm ShopSupport với chuẩn hóa viết tắt, hướng dẫn cụ thể và supporttopic trong context đã bounded20tin/30phút. Ack không reset chủ đề; topic được reset theo handoff hoặc khi chuyển sang tư vấn sản phẩm. Guard privacy/scope vẫn chạy trước FAQ/context.

Nội dung được đối chiếu checkout.jsp, orders.jsp, OrderDAO và ReturnDAO: Mua ngay hoặc Giỏ hàng → Đặt hàng → thông tin nhận/phương thức → Xác nhận đặt hàng; hủy chỉ PENDING; xác nhận nhận hàng khi SHIPPING; yêu cầu trả trong7ngày theo receivedAt; hoàn tiền cần xác nhận riêng. Không bịa SLA hoàn tiền hoặc phí gửi trả. Câu từ chối được tách riêng cho hủy/trả/hoàn. Chỉ hướng dẫn, không đọc/sửa commerce.

Link token[SHOP:products|cart|orders] chỉ render cho roleBOT, tạo URLcùngorigin bằng allowlist, có cả contextPath và domainroot. Catalogcontent được striptoken, textADMIN/CUSTOMER không trở thành link. Unknown/admin/external token không được render. Tăng cacheversion support.js ở customer và manager. Không thêm dependency, migration hoặc sửa secret.

QA99unit PASS; JDBC FAQmultiturn/ack/topicisolation/reset, quota không tăng và fingerprint đơn/tồn không đổi PASS trên disposableDB. HTTP thêm các câu trong screenshot và hướng dẫn trả/hủy/thanh toán PASS. Browser7width và390x450 PASS, có kiểm tra hrefGiỏ hàng/Đơn của tôi, XSS, tokenngoàiallowlist và tokenroleCUSTOMER không thành link. Java regression48 PASS. Independentreview97unit PASS, khôngblockerP1/P2; P3 nhầm phản hồi từ chối hủy sang trả hàng đã sửa và thêm2unitcheck thành99.

Public đã deploy hotfix và pass toàn bộ chuỗi screenshot/FAQ trên hội thoại QA riêng, không dùng hội thoại của khách khác. Browser public desktop/mobile PASS formsend và linkdomainroot; guest bấmĐơn của tôi được đưa tới login?next=orders, không xem được dữ liệu đơn. Đã xem ảnh UI tại build/public-support-ui/return-guide-mobile.png. Toàn bộ publicFAQsmoke không gọi Claude hoặc tạo/sửa đơn.

## 09/12/2026 — Railway Serverless, resource cap và sleep/wake

Owner yêu cầu Serverless tựsleep/wake, khôngkeepalive, trầnusage phù hợpcredit,1replica, giữvolume vàkhôngnânggói. Project thực tế làMySQL8, khôngSQLite. Đã giữ nguyên mysql-volume/var/lib/mysql (2eeecebd-e80a-4928-ab30-75fad47e54c8) và tuna-shop-volume/data (d177536b-58dc-4048-bf67-649ea6d3e60e), mỗi500MB. KhôngmigrateDB hoặc tạo/xóa/resizevolume.

Cả2service cấu hình vàmanifest container đều sleepApplication=true,1replica (kiểm cảmultiRegionConfig), CPU1 vàmemory500000000bytes. Runtime metrics xác nhận MEMORY_LIMIT_GB~0,49999872 vàCPU_LIMIT1. Mẫu idle đầu saudeploy đo app0,200–0,214GB, MySQL0,237GB; không suy ra benchmark tải. TuningJVM192mheap/128mmeta/48mcodecache/SerialGC/1CPU/512kstack, Tomcat20worker/2spare; MySQL64Mbuffer/30connections/cache4/128.

SHOP_SERVERLESS=true tắtScheduledExecutor ởOrderMaintenance. OrderExpiryFilter xử lý theo request (batch tối đa100, mỗi60giây, mộtworkerđồngthời), không cótimer. Nghiệp vụ từ chối nhận thanh toán quá hạn vẫn ởDAO. Activitygate dừng4poller khi tabẩn hoặc60s khônginput thật; response/DOMfocus/scroll khônggia hạnactivity. Banner5giây chỉlocal, không thêmuptimeping. Khi tabactive trở lại, tính năng refresh tiếp.

StandardManager lưu /data/sessions.ser khi dừnggraceful, ngoàiwebroot vàuploadpath. Giữcookie/session/login/cart/guestidentity qua graceful sleep, sessiontimeout30phút như cũ; khôngcam kết persistence khiOOM/crash/kill khônggraceful. Các sessionattributes kiểmtra đềuSerializable.

RailwayAPI giai đoạnđầu có lỗi JSONBOM củaPowerShell và lỗi mạng tạm thời. Đã sửaencoding/đọclạikếtquả, không coi configthành công nếucommandlỗi. Đã phát hiện redeployMySQL dùng lại snapshotmanifest cũ dùcờservice=true. Tạo deploymentmới bằngserviceInstanceDeploy mới áptrue; app dùngrailwayup buildmới. scripts/check-railway-serverless.ps1 đọccontrol-plane để soConfigured/Applied, actualreplicacount vàresourcecap, khôngpingapp/DB.

HardComputeLimit5USD bịtừchối vìminimum10USD hoặc0. Không đặt10vượtcredit, khôngđặt0nhưzero-spend vàkhôngnânggói. APIbaseline vẫntrial30ngày, nopaymentmethod, credit~4,95USD. Agentlimit5USD là ngân sách khác, khôngphảiCompute hoặcClaudeAPI. Giữ cơ chếstop khi hếtcredit/trial; volumestorage vẫn tínhcredit trongsleep.

QA banđầu
- 48Java regression,99botunit và10ServerlessJava checks PASS. TestSQLfailure có warning môphỏngcóchủđích, chain vẫn chạy.
- COMMERCE_UPDATES_PASS27 trên disposableDB/--serverless: xácnhậncleanup bằngrequest, hoàn tồn/event/notification đúngmộtlần và restorefixtures.
- SERVERLESS_BROWSER_PASS: Chrome thật/clockadvance, qua chu kỳ5/10s khôngrequest khiidle; syntheticfocus khôngrenew; trustedkeyresume cho catalog/chat, managerdashboard/inbox/notifications.
- IndependentReviewread-only không thấyblocker; reviewer khôngpingpublic đểgiữidle. Ghi rõ coldrequest cóthểchậm vìMySQL+cleanup.

Thực nghiệmpublic lần1
- Khôngrequestpublic/DB trongidle; chỉđọccontrol-plane mỗi30giây trongthời gianverification.
- Cảapp/MySQL chuyểnSLEEPING sau371,9giây (~6phút12giây).
- PublicURL đánhthức lại, chuỗiHTTP[503,200], tổng8,34s. Guestcart/cookie vẫn giữ, hashảnhupload trênvolume trùngbaseline.
- Log appđợt9c5f57bc xácnhậnSQLState08S01 tạiwake, khôngphải mấtdatabase. Đã thêmretry tối đa3lượt chỉmởconnection vớiSQLstate08, delay1s/2s ngaytrongrequest. KhôngretrySQL/authfail/transaction; khôngjobnền. COLD_CONNECTION_PASS6checks.
- Appmới fbef6c81 triểnkhai retry; read-only10routeJSP/manager vàauthPASS dưới memorycap. Đang kiểm tra chu kỳidle/wake lần2 trước khi chốt kết quả requestđầu.

Bằng chứngignored tại build/serverless-results/sleep-wake-initial.json và build/serverless-final/sleep-wake.json. Không lưu cookie/token/key vào artifact. Tài liệu thao tác deployment/README.md và script kiểm chứng đã cậpnhật.

### Kết quả sleep/wake cuối sau retry cold-DB

Appdeployment fbef6c81-d894-4030-ac8d-10e880180b74, MySQLdeployment da592506-bef4-4446-9bd4-5c3135763f2c. Đã naturalverify lần2: cả2serviceSLEEPING sau683,22giây (~11phút23giây), publicGET đầu tiên trả200 sau8,56giây, không cần reload trong lần đo này. Guestcart/cookie vẫn giữ vàhashảnhupload trênvolume khôngđổi. 10routeJSP/auth/manager read-onlyPASS dưới cap500MB. Khôngtạo/sửađơn, khônguploadthêmảnh, khônggọiClaude trong vòngtest này; chỉchuẩnbị/rồi dọngiỏguestriêng.

Thời gian sleep quan sát khác nhau giữa2vòng (371,9s và683,22s). Khôngcam kết mốc5/10phút cốđịnh; coldstart còn phụthuộcRailway/database/tải. Lognetwork/HTTP gần đây đượcđọcqua control-plane, khôngpháthiện requestmới trongcửa sổ3phút được kiểmtra lúcchờ. Retry tốiđa3lượt chỉmởconnection đãđược6unitchecks vàIndependentReview xácnhận khôngreplaytransaction.

Bằng chứngcuối ignored: build/serverless-final/sleep-wake.json. Kết quả resultPASS, wakeHTTPStatuses[200], guestCartPersisted=true, uploadPersisted=true. Vòngđầu503/200 đượcgiữ riêng ở build/serverless-results/sleep-wake-initial.json đểtruyvết nguyênnhân. CIcommit86c5500 đãPASS 48regression/99bot/6coldconnection/10serverless checks. Script kiểmchứng đọc manifest/actualreplica/cap đãPASS; hai volume vàtrial/no-paymentmethod khôngđổi, hardlimit5USD vẫnunsupportedkhôngnânglên10USD.

## 10/12/2026 — Chatbot refinement, 8 nhóm được duyệt

Đã bổ sung alias tiếng Việt trong ShopSupport, câu hỏi làm rõ theo thông tin thiếu, handoff khi lặp lại cùng phản hồi chưa giải quyết, ngân sách đứng trước family và ngân sách ngắn trong context. FAQ chuyển chủ đề sẽ bỏ product focus cũ; explicit reset cũng có hiệu lực qua lượt tiếp theo. Guard, context ownership/30 phút/20 tin, quota DB, selector Claude và việc bot không thao tác commerce được giữ.

Chat có gợi ý nhanh chỉ điền draft, card ảnh/giá hiện tại/tình trạng từ batch query active catalog; chỉ marker BOT được hydrate, ảnh qua Web.image và DOM textContent. Không thêm API endpoint công khai hoặc polling. Manager có báo cáo on-demand tại /admin/chat?insights=1, mẫu tối đa 1.000 phản hồi/7 ngày, các câu cần xem lại và link mở hội thoại, quota UTC/ngày và tổng. Không coi số giữ quota là token/chi phí thực tế hay tỷ lệ giải quyết thành công.

ChatRateLimit giới hạn 12 send/mode mỗi session/phút và 120 mỗi peer/phút, tối đa 4096 khóa RAM, lazy expiry theo request, không scheduler. Không tin forwarded headers; proxy peer có thể dùng chung. Đây là biện pháp bổ sung cho quota persistent, không thay thế WAF. Error API, busy, quota và HTTP429 có nội dung rõ hơn, draft vẫn giữ.

Không migration/dependency mới, không sửa .env/secret, không đổi kiến trúc hoặc thêm nghiệp vụ bot đọc/sửa đơn. Tài liệu nguồn/chính sách chưa xác nhận: CHATBOT_KNOWLEDGE.md. QA chi tiết và các lỗi test đã xử lý: CHATBOT_QA.md. Java 48 regression +241 bot +6 cold connection +10 Serverless PASS; JDBC mocked và browser7width/keyboard/XSS/mode/report PASS; HTTP và idle/resume PASS. Data mutation chỉ trên webloa_redesign_verify/18081, local runtime không có Claude key.

Trước phát hành đã đọc control-plane: trial=true, chưa có payment method, credit khoảng4,94USD; app/MySQL đều SLEEPING, Serverless/config+manifest true,1replica,500MB/1vCPU. Không tăng quota, không thay gói hoặc volume. Public release smoke được ghi tiếp sau deploy.

### Phát hành đã xác minh

Code commit ee46ff510be90a2ed0b36414175297b3840e99e7 đã push origin/main, CI run48558611194 completed/success. Railway deployment69c6fdc7-a93a-4541-bb44-c31006ccb21e SUCCESS. Public /products trả200, có gợi ý nhanh mới; SHA256 file support.js public khớp source local; guest vào báo cáo được chuyển tới login, không lộ Quota API. Smoke public không gửi chat/đặt đơn hoặc gọi Claude (0 paid calls).

Kiểm tra sau deploy: app/MySQL vẫn Serverless ở config lẫn manifest,1replica,500MB/1vCPU. Không đổi cấu hình volume/billing/env. Vòng này xác minh activity gate bằng browser và cấu hình sau deploy; không tuyên bố chạy lại toàn bộ natural sleep/wake. Bằng chứng public ignored: build/bot-public-smoke.json. Chi tiết bot và các giới hạn còn lại xem CHATBOT_KNOWLEDGE.md/CHATBOT_QA.md.
