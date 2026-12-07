# Kế hoạch cải thiện — 2026-12-06

Giữ JSP/Servlet (`javax.servlet`), JDBC, MySQL/MariaDB và Ant/NetBeans. Không thêm dependency, không migrate database, không commit/push.

| Phase | Phạm vi/file | Acceptance criteria | Rủi ro/dependency |
| --- | --- | --- | --- |
| 1 — P1 backend/security | Product, ProductDAO, ProductServlet, util/Web | POST + CSRF cho mutation; validate ID/quantity; cart khởi tạo an toàn; checkout transaction rollback khi lỗi; DB lỗi trả 503 và giữ cart | Servlet API có sẵn; MySQL cần kiểm thử riêng; khóa theo session tránh double submit đồng thời |
| 2 — P1/P2 UI | 3 JSP, index.html, assets | Escape output; ảnh fallback; giữ filter khi sort; quantity gửi server; bỏ link chết; direct JSP không NPE; viewport/mobile | Giữ CSS/layout hiện tại; kiểm thử JSP compile và HTTP |
| 3 — P2 verification/docs | scripts, test, README, docs, CHANGELOG, .env.example, .gitignore, build properties | Regression test không thêm thư viện; compile Java/JSP; WAR portable; ghi PASS/BLOCKED/NOT TESTED đúng thực tế | Không tải/cài thư viện; Ant/MySQL thiếu sẽ ghi rõ; generated/private đã tracked không tự xóa |

Baseline: branch `main`, commit `dfb4d52`, working tree sạch; không README/AGENTS.md trong repo, test trống. `ant test` BLOCKED (Ant không có trong PATH); Java target 23 không được JDK 17 hỗ trợ. Compile trực tiếp 3 Java sources với JDK 17 + Servlet API sẵn có PASS, có unchecked warning. Chưa có runtime E2E baseline vì DB không listen cổng 3306.

Sau mỗi phase: test phù hợp → independent review → fix/retest, tối đa 3 vòng. Không tuyên bố production-ready khi chưa có DB integration và browser verification.

## Kết quả thực hiện

- Phase1: **DONE** — compile/regression PASS; independent review phát hiện driver loading/transaction cleanup, đã sửa và retest. Round3 từ actual undeploy bổ sung JDBC lifecycle cleanup;31 regression +26 HTTP/DB + start/stop retest PASS, runtime JDK warnings còn ghi OPEN.
- Phase2: **DONE trong phạm vi code** — HTTP/JSP PASS; review CSS/update lock đã sửa; JS mock PASS; browser/mobile **BLOCKED** bởi công cụ Windows URL policy.
- Phase3: **DONE** — Java/WAR PASS,31 regression +26 real DB/HTTP checks PASS, tài liệu hoàn tất. Ant **BLOCKED** (thiếu tool); load/deployment/CVE scan/ambiguous commit **NOT TESTED**.
- Cần Owner quyết định ở giai đoạn sau: runtime được hỗ trợ trước public; xử lý generated/private files đã tracked; có mở rộng checkout sang đơn hàng thật/idempotency hay không. Không cần thêm dependency hoặc migration để demo hiện tại.

## Đề xuất sau lượt rà soát module phục vụ CV

Owner yêu cầu kiểm tra lại và tóm tắt để đánh giá. Đề xuất chi tiết tại phần cuối AUDIT_REPORT.md; lượt này chưa triển khai thay đổi source/schema hoặc dọn file.

| Ưu tiên | Phase đề xuất | Files/phạm vi | Acceptance |
| --- | --- | --- | --- |
|1| Portfolio polish | images,3JSP,responsive CSS/JS assets; bỏ references/selectors dư đã xác minh |15 ảnh200, mobile360/390/768px, flash thật, AJAX update không tải lại full HTML, regression không giảm |
|2| Backend reliability | ProductDAO/ProductServlet, targeted tests | Finite timeout, consistent row update order, sanitized operation/SQLState diagnostics, rollback/cart giữ nguyên khi lỗi |
|3| Reproducible public repo | JDBC path/build/README, generated/private tracking, runtime, CI/screenshots | Clean checkout build bằng documented parameters; không phụ thuộc state TEMP/máy Owner; công bố giới hạn demo rõ |
|4, tùy mục tiêu CV| Persistent order | Order/OrderItem,receipt/status,idempotency,ERD,DB integration | Order bền vững, retry không duplicate, integration tests và user approval cho schema/business changes |

Ưu tiên1–3 trước khi thêm module mới. Giữ catalog/filter/detail/cart/checkout demo/top bán chạy; chưa có căn cứ bỏ module nghiệp vụ hoặc thêm pool/cache/framework.

## Kế hoạch thiết kế lại trải nghiệm mua sắm

**Mục tiêu demo.** Người mới vào shop có thể chọn loa đúng nhu cầu, hiểu khác biệt giữa hai mẫu, thêm vào giỏ và hoàn tất checkout mô phỏng trên cả điện thoại lẫn desktop. Luồng nghiệm thu dùng một tình huống cụ thể: tìm loa JBL, sắp giá tăng dần, xem một mẫu, quay lại đúng kết quả, thêm hai chiếc và xác nhận tổng tiền.

**Quan sát trên bản đang chạy.** Đã thử qua HTTP trong session riêng: trang đầu có 15 sản phẩm và 4 thẻ top, 8 URL ảnh trả 404. Tìm “Loa” và lọc JBL cho 3 kết quả. Trang chi tiết chỉ có một link về catalog và link này bỏ bộ lọc. Sau khi thêm, người mua vẫn ở trang chi tiết, phải qua catalog để mở giỏ. Trong session thử, đổi số lượng lên 2 thành công nhưng tải lại 14.052 byte HTML. Xóa sản phẩm đưa giỏ về trạng thái trống. CSS hiện đặt chiều rộng tối thiểu 680px cho dòng giỏ trên mobile. Browser host không khả dụng ở lượt này, nên bố cục thực tế, độ tương phản và thao tác chạm còn cần kiểm tra trực quan.

**Hướng UI đề xuất.** Giữ tên TUNA SHOP, dùng phong cách cửa hàng thiết bị âm thanh với nền sáng, chữ than và cam đậm cho hành động chính. Header chung có tên shop, tìm kiếm và giỏ hàng. Catalog dùng ảnh cùng khung 4:3, tên model tối đa hai dòng, giá và một thông tin giúp phân biệt sản phẩm. Chi tiết dùng ảnh lớn cạnh khối giá và nút thêm vào giỏ. Trên điện thoại, nội dung xếp một cột và các nút số lượng đủ lớn để chạm. Dùng một stylesheet chung cho màu, khoảng cách, chữ, nút và focus. Kiểm tra prototype bằng cả tên dài và ảnh thiếu trước khi áp dụng cho ba JSP.

| Thứ tự | Phạm vi và quyết định | Điều kiện nghiệm thu |
| --- | --- | --- |
| 1. Dữ liệu và prototype | Chuẩn hóa 15 model hiện có trước khi mở rộng catalog. Đối chiếu tên, ảnh đúng phiên bản, thông số theo loại thiết bị và giá tham khảo có nguồn/ngày. Công suất loa và thời lượng pin tai nghe là hai trường khác nhau. Bỏ thông tin tồn kho giả định. Dựng mẫu catalog và detail trên desktop/mobile. | 15 model đối chiếu được, ảnh có quyền sử dụng và trả HTTP 200. Card hiển thị thông số phù hợp từng loại. Duyệt được bố cục từ ảnh chụp ở 390px và 1280px. |
| 2. Khám phá và chọn mẫu | Giữ search, filter, sort. Gộp điều khiển thành một cụm, hiện số kết quả, bộ lọc đang chọn và “Xóa bộ lọc”. Thu gọn bộ lọc trên mobile. Thu nhỏ khối top bán chạy để catalog dễ tiếp cận. Tên/ảnh mở chi tiết, bỏ nút “CHỌN MUA / XEM CHI TIẾT” lặp trên từng thẻ. | Lọc JBL + sắp giá vẫn đúng sau khi xem chi tiết và quay lại. Tìm không ra kết quả có hướng khôi phục. Kiểm tra bằng chuột, bàn phím và màn hình hẹp. |
| 3. Chi tiết → giỏ → checkout | Thêm link “Xem giỏ hàng” ngay trong thông báo sau khi thêm, dùng flash từ server. Giữ giỏ theo session, transaction và rollback. Dùng card giỏ trên mobile, cập nhật số lượng bằng phản hồi nhỏ, hiển thị thành tiền, tổng đã chọn và trạng thái request. Đặt nhãn “Xác nhận mua mô phỏng” tại bước cuối. | Từ trang vừa thêm, mở giỏ bằng một thao tác. Giá trị sau reload khớp server. Checkbox chọn từng dòng/chọn hết và tổng tiền đồng bộ. Khi cập nhật lỗi, giao diện cho thử lại. Checkout chỉ tác động mục đã chọn. |
| 4. Kiểm thử và đóng gói portfolio | Chạy lại regression, smoke trên DB disposable và thử toàn bộ kịch bản bằng browser ở 360/390/768/1280px. Chụp catalog, chi tiết, giỏ đã chọn sản phẩm. Bổ sung GIF ngắn và đường dẫn demo vào README. Xác minh build sạch trước khi dọn generated/private files khỏi Git. | Không cuộn ngang ngoài ý muốn, tất cả nút dùng được bằng bàn phím, ảnh không vỡ, regression/integration PASS. Người mới làm theo README chạy được demo. Có ảnh thật của bản đã kiểm tra để đưa vào CV. |

**Phạm vi bản đầu.** Giữ sáu chức năng catalog, search/filter/sort, top bán chạy, detail, cart và checkout mô phỏng. Nếu muốn bổ sung một module, ưu tiên **so sánh hai sản phẩm cùng loại** sau khi dữ liệu đã chuẩn hóa. Chỉ triển khai nếu thử nghiệm cho thấy người dùng còn phải mở qua lại nhiều trang để chọn mẫu. Order history/idempotency là một hướng riêng nếu mục tiêu CV chuyển sang backend xử lý đơn. Hoàn tất luồng mua hiện có trước khi quyết định thêm module.

### Kết quả triển khai bản redesign

Đã hoàn thành catalog, detail và cart responsive, header/footer chung, CSS/JS riêng, filter kết hợp và khôi phục đúng bộ lọc theo từng link quay lại. Add-success dùng flash server, số lượng giỏ trả JSON sau khi lưu, select-all/indeterminate và pending lock đã được kiểm tra trên Chrome. Có error page cho400/403/404/405/500/503.

15 model có ảnh WebP local đúng nguồn hãng, mô tả/highlights/phiên bản tham chiếu tại PRODUCT_SOURCES.md. Tổng ảnh759.856bytes, cạnh tối đa900px. Seed cập nhật power đã xác minh và ảnh; Denon Home chuyển sang Loa Wi-Fi trong seed, catalog demo và DB kiểm thử. Giá được giữ với nhãn tham khảo demo.

36 regression groups,26 HTTP/real DB checks và browser test360/390/768/1280px PASS. Browser kiểm tra đủ15 ảnh, không dùng placeholder, không lỗi encoding, không overflow ngang. Các screenshots và GIF3frame nằm trong docs/screenshots. Một lần browser test gặp fixtureXSS đang được HTTP smoke thay tạm, sau đó chạy tuần tự cả hai bài và PASS.

Connector/J đã có tại web/WEB-INF/lib để build không phụ thuộc generated snapshot. Generated/private files đã tracked vẫn cần Owner review trước thay đổi Git tracking. Module so sánh và persistent order tiếp tục là đề xuất sau khi đánh giá bản UI mới.

## Kết quả kế hoạch mở rộng — 2026-12-07

| Đợt | Kết quả | Kiểm chứng |
|---|---|---|
|1 Catalog|Lọc ngay, search300ms, bỏ từng chip, bấm toàn card|Chrome 4 viewport|
|2 Chi tiết|3 ảnh/model, phóng to/vuốt, bảng thông số trực tiếp, ID metadata|45 ảnh decode, browser gallery|
|3 Tài khoản|Login/logout, customer/admin, hai tài khoản local|25 HTTP toàn module và4 cờ local tắt|
|4 Đơn hàng|COD, snapshot, tồn kho, idempotency, lịch sử|50 HTTP/DB,38 Java groups|
|5 Quản lý|Sửa nội dung/giá/tồn/ảnh, ngừng bán, xử lý đơn|Inventory smoke, review độc lập, Chrome E2E|

Quyết định thực hiện dùng giao hàng miễn phí, nhận SĐT Việt Nam và ảnh từ thư viện local. Tồn ban đầu20/mẫu cho bộ seed. Runtime public và quyền thương mại ảnh cần xử lý trước phát hành public.


## Nghiệm thu kế hoạch6 đợt — 2026-12-07

| Đợt | Trạng thái | Kết quả |
|---|---|---|
|1 Quản lý sản phẩm|Hoàn tất|Thêm sản phẩm, brand/category, upload preview, lọc sản phẩm, stock reason/audit|
|2 Catalog/detail|Hoàn tất|Price/in-stock/newest, database pagination12, facets và related|
|3 Tài khoản/cart|Hoàn tất|Profile/default address/password, persisted cart, merge retry/CAS|
|4 Khách đặt hàng|Hoàn tất|Giá/tồn trong giỏ, success/order code, filters/timeline, reorder/pending cancel|
|5 Quản lý đơn/tồn|Hoàn tất|Date/status/phone filters, pagination, actor/time/note, stock ledger|
|6 Dashboard/UI|Hoàn tất|Action links, completed revenue/bestsellers, low-stock, responsive admin nav|

Chi tiết kiểm thử và giới hạn nằm trong HANDOFF. Chart dùng30 ngày theo ngày tạo đơn, chỉ tính đơn đã hoàn tất. Stock thấp định nghĩa≤5, còn hàng làstock>0. Upload≤5MB,8192px/chiều,16MP. Lịch sử trước migration chỉ backfill thời điểm tạo đơn, các mốc sau bắt đầu ghi thật.


## Nâng cấp UI và tăng sản phẩm — hoàn tất2026-12-07

- UI khách và quản lý cùng palette/layout/form/button/nav, mobile readability và vùng chạm44px.
- Catalog36model,12/trang, page numbers, filter sidebar desktop/grid mobile.
- Mỗi model mới có3ảnh/specs, provenance hãng và seed006 giữ admin edits khi rerun.
- PASS build/regression38,HTTP52,21newdetail/63images và ChromeE2E4viewport.
- Giá/tồn khởi tạo phục vụ local, quyền thương mại ảnh và runtimepublic vẫn cần xác minh theo HANDOFF.
