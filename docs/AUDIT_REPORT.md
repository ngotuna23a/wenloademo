# Project audit — 2026-12-06

## Discovery và baseline

- Branch `main`, commit duy nhất `dfb4d52 Initial commit`; working tree ban đầu sạch. Không tự commit/push/merge hoặc thay đổi Git history.
- Không có README/AGENTS.md trên disk; áp dụng AGENTS.md do Owner cung cấp. Thư mục `test` ban đầu trống.
- Ứng dụng demo bán loa: Java Servlet/JSP, JDBC Connector/J 8.3.0, MySQL/MariaDB, Ant/NetBeans. Không framework/web API riêng, không authentication/authorization theo tài khoản; session anonymous chứa cart.
- Source: 3 Java classes ban đầu; 3 JSP, `index.html`; seed 15 products. Dữ liệu gồm name/brand/category/price/power/image/sales count, không có order/payment/inventory table.
- Luồng ban đầu: GET `/products` query top + catalog/detail → JSP; POST thêm item; GET remove/checkout → update sales từng item → xóa cart. Quantity +/- chỉ đổi DOM.
- Baseline Java compile trực tiếp bằng JDK17 và Servlet API sẵn có **PASS**, có unchecked warning. `ant test` **BLOCKED** (không có Ant trong PATH); project target23 không được compiler17 hỗ trợ. Runtime baseline **NOT TESTED**, DB mặc định không listen3306.

## Findings và xử lý

Không xác minh P0 đang bị khai thác hoặc mất dữ liệu production. Các findings dưới đây xuất phát từ source audit, được xác minh bằng regression/integration ở nơi ghi PASS.

| ID | Priority | Vị trí | Nguyên nhân và ảnh hưởng trước sửa | Giải pháp/trạng thái |
| --- | --- | --- | --- | --- |
| A01 | P1 security | `web/product_list.jsp`, `product_detail.jsp`, `cart.jsp` | Request filter và DB fields chèn raw vào text/attributes/href, reflected/stored XSS; URL query không encode | `util/Web.java`: HTML escaping, query encoding, local image allowlist. **FIXED**, HTTP payload checks cả3JSP PASS |
| A02 | P1 security | `ProductServlet.doGet/doPost`, cart/detail forms | Checkout/remove qua GET, mọi mutation thiếu CSRF; trang khác có thể kích hoạt thay đổi session/sales | POST-only + session CSRF token, GET mutation405, missing/wrong token403. Cookie HttpOnly/cookie-only session. **FIXED**, regression/HTTP PASS |
| A03 | P1 reliability | `ProductDAO.updateSalesCount` cũ, `ProductServlet` checkout | Nuốt SQLException; update từng connection; xóa cart/báo success dù DB fail hoặc chỉ cập nhật một phần | `checkoutProducts` một transaction, affected-row validation, rollback, xóa cart sau commit; DB error503. **FIXED**, real DB rollback PASS |
| A04 | P1 functional | `ProductServlet.doPost`, `Product` quantity | POST trước GET cart null; quantity cộng không kiểm soát, int overflow; missing product response rỗng200 | Lazy cart init; validate ID, quantity1–999 và cộng an toàn; missing404. **FIXED**, regression PASS |
| A05 | P1 functional | `cart.jsp` quantity script/input, servlet checkout | +/- không gửi server; checkout dùng quantity cũ, UI và sales sai lệch | POST update lưu session; named quantity fields gửi checkout; validate toàn bộ trước DB write. **FIXED**, regression/HTTP PASS; JS mock PASS |
| A06 | P2 concurrency | Servlet session cart, JSP iteration | Mutable ArrayList dùng đồng thời, dễ update/lặp không nhất quán | Lock mutation theo session; snapshot cart khi render; checkout dedup IDs. **FIXED trong single JVM**, parallel/load test NOT TESTED |
| A07 | P2 functional | `product_list.jsp` filters/sort/navigation | Sort làm mất filter; query chứa &/Unicode sai; thiếu4 hãng | Giữ hidden filters, encode query + HTML, đủ9 hãng seed. **FIXED**, HTTP filter/sort PASS |
| A08 | P2 reliability/UX | 3 JSP, `index.html` | Direct JSP NPE; root TODO; link login.jsp không tồn tại | Guard redirect controller; entry link/redirect; thay link chết bằng nhãn demo. **FIXED**, direct-view HTTP PASS |
| A09 | P2 UX | `products.sql` image_url, `web/images`, JSP/CSS | Chỉ có ảnh1–7, seed tham chiếu1–15; thiếu viewport/mobile rules | Local placeholder + onerror; responsive CSS sau inline styles, focus outlines/labels. **PARTIAL**: fallback đã có, ảnh thật8–15 chưa bổ sung; visual/mobile BLOCKED |
| A10 | P2 build | `nbproject/project.properties`, scripts | JDBC jar absolute D:/lib; target23 trên JDK17; NetBeans/Ant-specific setup | Target17, relative jar, portable javac/jar scripts tận dụng driver có sẵn. **FIXED**, WAR PASS; Ant workflow BLOCKED |
| A11 | P2 config/observability | `ProductDAO.openConnection`, servlet error handling | Hardcoded root/empty password, printStackTrace, SQL error giả thành catalog trống | Environment config, không default root; explicit JDBC registration; propagation + generic503 + operation logs không chứa secrets. **FIXED**, read failure/transaction tests PASS |
| A12 | P2 verification/docs | `test`, README/docs | Không có test, setup/demo/handoff | 31 regression groups +26 HTTP/DB checks, scripts, tài liệu. **FIXED trong phạm vi kiểm tra** |
| A13 | P2 repository hygiene | tracked `build/`, `nbproject/private/` | Generated binaries/stale JSP và private config đã tracked, bất tiện bảo trì/public | Thêm .gitignore; **OPEN** untrack/sanitize cần Owner quyết định; không đọc/sửa credential files, không xóa artifacts |
| A14 | P1 deployment | Runtime Tomcat8.5.96 sẵn trên máy | Tomcat8.5 đã hết hỗ trợ; không thể coi smoke trên runtime cũ là security approval | **OPEN**, cần chọn/cấu hình runtime được hỗ trợ trước public; không tự cài/nâng major |
| A15 | P2/P1 khi nhận giao dịch thật | `ProductDAO.checkoutProducts`, schema | Chưa có order ledger/idempotency bền vững; mất ACK commit có thể retry double count; checkout chỉ mô phỏng | **OPEN**, cần thiết kế nghiệp vụ/migration được duyệt nếu mở rộng sang đơn hàng thật |
| A16 | P2 lifecycle | `ProductServlet.destroy`, `ProductDAO.shutdown` | Start/stop thực tế phát hiện driver không deregister và MySQL abandoned cleanup thread còn chạy khi undeploy | **FIXED**: cleanup driver/thread chỉ thuộc webapp ClassLoader; independent review + actual start/stop không còn hai warning JDBC này |
| A17 | P2 runtime | Tomcat8.5.96/JDK17 test launcher | Shutdown còn warning JDK SeedGenerator thread và module-access leak detection; config test tối giản, runtime cũ | **OPEN**: không sửa JDK internals hay suppress warning. Cần cấu hình/kiểm tra lại lifecycle trên runtime được hỗ trợ trước redeploy production |

SQL filter/detail/LIMIT vẫn dùng PreparedStatement và sort allowlist; không xác minh SQL injection tại các luồng này. Không phát hiện API key trong các source/config công khai đã đọc; không thực hiện secret scan toàn repository/history hoặc đọc private credentials.

## Independent review và regression

- Backend round1 phát hiện JDBC DriverManager registration trong WAR/Tomcat và exception khi statement.close sau commit; đã sửa Class.forName, đóng statement trước commit, connection cleanup failure không đổi commit thành thất bại. Regression có case tương ứng.
- UI round1 phát hiện CSS cascade ghi đè mobile và checkbox bật lại checkout khi quantity update còn pending. Đã đưa responsive CSS xuống cuối head, thêm `isUpdating`; Node DOM/fetch mock của reviewer xác nhận pending lock và no-selection lock.
- Review sau sửa không có finding blocker mới. Không quá3 vòng Review → Fix → Retest cho một phase. Review độc lập không thay thế browser/production security test.
- Backend round3 từ log undeploy: thêm shutdown JDBC theo ClassLoader; reviewer kiểm tra source Connector/J và ownership guard. Rebuild +31 regression +26 HTTP/DB vẫn PASS; lần stop sau không còn warning JDBC driver/MySQL cleanup thread. Shared-library packaging ngoài WAR **NOT TESTED**.

## Kết quả kiểm thử thực tế

Môi trường riêng: Temurin17.0.19; Tomcat8.5.96 tại XAMPP; MariaDB10.4.32 bootstrap vào TEMP, loopback13316; Tomcat base TEMP, HTTP18080, shutdown18005. Không kết nối/thay đổi database của Owner; seed gốc không đổi.

| Check | Kết quả | Bằng chứng/phạm vi |
| --- | --- | --- |
| Java compile + WAR | **PASS** | `scripts/build.ps1 -TomcatHome C:\xampp\tomcat`; `dist/Webbanloa.war`; source17, không Servlet API trong WAR |
| Regression HTTP/JDBC proxies | **PASS:31, FAIL:0** | `scripts/test.ps1 -TomcatHome C:\xampp\tomcat`; validation, CSRF, cart, transaction rollback/cleanup, SQL binding, output encoding |
| HTTP + real MariaDB | **PASS:26, FAIL:0** | `test/http_smoke.py`; đủ3 JSP compile/render, UTF8 filters/sort, XSS, POST/remove/checkout, GET405, CSRF403,404/400, replay, overflow rollback503 + cart retained |
| Smoke safety flag | **PASS** | Thiếu `--disposable-db` bị từ chối trước SQL/HTTP, exit nonzero dự kiến |
| JS update lock | **PASS trên mock** | Independent reviewer chạy Node vm + DOM/fetch mock; không phải browser E2E |
| JDBC lifecycle start/stop | **PASS trong WAR đã test** | Sau fix, Tomcat exit0; không còn warning JDBC registration/MySQL cleanup thread; warning SeedGenerator/module-access của runtime cũ vẫn OPEN |
| Whitespace diff | **PASS** | `git diff --check` |
| Ant/NetBeans lifecycle | **BLOCKED** | Ant chưa có trong PATH; không cài dependency |
| Browser render/mobile | **BLOCKED** | Browser host unavailable; Windows Computer Use dừng vì URL policy enforcement chưa hỗ trợ browser hiện tại; không phát sinh UI input |
| Concurrency/load, HTTPS deployment, commit ACK loss, full dependency CVE scan | **NOT TESTED** | Chưa đủ môi trường/phạm vi; không suy diễn PASS |

HTTP fixture thay đổi trong DB tạm được restore bởi `finally`. Các runtime test được dừng sau audit; thư mục TEMP không bị xóa để tuân thủ quy tắc không tự xóa file.

## Performance, architecture và portfolio

Giữ MVC/JDBC/JSP hiện tại; không đổi framework hoặc thêm thư viện. Test xác nhận detail và trang filtered không còn query top-selling không dùng đến: giảm từ2 query xuống1 ở các route đó. Không đo/khẳng định mức tăng latency/CPU/RAM; không thêm pool/index/cache khi chưa có benchmark. Catalog hiện15 sản phẩm; pagination và pooling là bước sau nếu workload chứng minh cần.

Đủ cơ sở demo local các luồng catalog/cart/checkout mô phỏng và trình bày trong CV với đúng phạm vi, kèm test/transaction/security fixes. Chưa đủ cơ sở tuyên bố production-ready: runtime lifecycle, browser/mobile, durable checkout, deployment security và dependency review còn mở.

## Danh sách file thay đổi

Sửa8 file: `nbproject/project.properties`; `src/java/controller/ProductServlet.java`; `src/java/model/Product.java`; `src/java/model/ProductDAO.java`; `web/cart.jsp`; `web/index.html`; `web/product_detail.jsp`; `web/product_list.jsp`.

Thêm15 file: `.gitignore`, `.env.example`, `README.md`, `CHANGELOG.md`, `docs/AUDIT_REPORT.md`, `docs/IMPROVEMENT_PLAN.md`, `docs/HANDOFF.md`, `scripts/build.ps1`, `scripts/test.ps1`, `src/java/util/Web.java`, `test/RegressionTests.java`, `test/http_smoke.py`, `web/WEB-INF/web.xml`, `web/images/placeholder.svg`, `web/styles/responsive.css`.

## Tài liệu vendor đã đối chiếu

- [Tomcat JDBC driver loading](https://tomcat.apache.org/tomcat-9.0-doc/jndi-datasource-examples-howto.html): cần explicit loading với driver được đóng gói trong webapp.
- [Tomcat8.5 EOL](https://tomcat.apache.org/tomcat-85-eol): kết thúc hỗ trợ2024-03-31.
- [Tomcat version compatibility](https://tomcat.apache.org/whichversion), [Tomcat10 migration](https://tomcat.apache.org/migration-10): `javax.servlet` và `jakarta.servlet` cần xử lý tương thích riêng.

## Rà soát toàn bộ module để Owner đánh giá hướng portfolio

Lượt rà soát tiếp theo ngày2026-12-06, sau khi demo được khởi động lại theo yêu cầu Owner. Phạm vi: toàn bộ4 Java classes,3 JSP, CSS/assets, SQL schema/seed, build/config công khai, test và tài liệu. Không đọc private credentials. Lượt này cập nhật báo cáo đánh giá, không thay source/business logic, không xóa file hoặc redeploy demo.

### Ma trận module

| Module/phần | Đánh giá hiện tại | Quyết định đề xuất | Việc đáng làm cho CV |
| --- | --- | --- | --- |
| Catalog | GET200,15 sản phẩm; chưa pagination | GIỮ | Hoàn thiện ảnh, loading/empty state, giới hạn pagination khi có dataset đủ lớn |
| Tìm kiếm/lọc/sort | PreparedStatement, filter kết hợp và giữ state;9 hãng/4 danh mục hardcoded | GIỮ + sửa nhỏ | Gom filter metadata một nơi khi có nhu cầu quản lý catalog; giữ Unicode/encoding tests; xóa tham chiếu `sort_power` không còn chức năng |
| Product detail | GET200, thông số/quantity/add validation; chưa tồn kho | GIỮ + sửa UX | Header/link cart thống nhất; không trình bày `Còn Hàng` như dữ liệu thật khi chưa có inventory |
| Giỏ hàng | Session snapshot/lock, update server, selected checkout hoạt động | GIỮ + ưu tiên UX | Mobile card layout, tổng tiền server-rendered làm fallback, đồng bộ select-all/indeterminate, loading/error feedback; update AJAX trả dữ liệu nhỏ thay full HTML redirect |
| Checkout | Transaction/rollback/CSRF/dedup có test; chỉ tăng sales_count | GIỮ với nhãn mô phỏng | Nếu định vị CV backend commerce: bổ sung Order/OrderItem, receipt/history và idempotency theo phase/schema riêng cần Owner duyệt |
| Top bán chạy | Top4 theo seeded/demo sales_count, query chỉ khi homepage | GIỮ | Nhãn dữ liệu demo rõ; không mô tả số bán seed thành hoạt động khách hàng thật |
| Product model/controller | Nhỏ, dễ đọc; Product dùng chung catalog+cart; Servlet chứa business flow | GIỮ | Chưa cần tách nhiều layer; cân nhắc CartItem/service khi Order/inventory thực sự làm complexity tăng |
| DAO/database | Bound SQL, transaction, cleanup tốt; connection mới mỗi operation | GIỮ + cải thiện reliability | Timeout hữu hạn, consistent update order, sanitized diagnostics; chưa có căn cứ thêm pool/cache/index |
| Security/session | CSRF, escaping, cookie HttpOnly, session timeout đã có | GIỮ + hardening trước public | Error pages, HTTP security headers phù hợp inline assets, TLS/Secure cookie và app DB user ít quyền; không tự bật CSP nghiêm ngặt làm hỏng JS inline |
| UI/media |8 ảnh gốc thiếu; CSS/JS inline3 JSP; cart70% + row680px | ƯU TIÊN SỬA | Đủ ảnh phù hợp, UI thống nhất và cart mobile; tách CSS/JS thành assets cache được theo từng trang, tránh đổi framework |
| Build/runtime | Java17/WAR scripts hoạt động; jar fallback nằm trong generated build; Tomcat8.5 cũ | GIỮ scripts + chuẩn hóa | Chọn driver location/version/checksum có tài liệu trước untrack build; kiểm thử clean checkout và runtime được hỗ trợ |
| Tests |31 proxy groups;26 HTTP/DB checks của lượt trước | GIỮ + mở rộng có mục tiêu | Thêm DOM tests lưu trong repo, timeout/ordering/concurrency tests; CI chạy test+build khi có runtime/dependency setup tái lập được |
| Tài liệu/repository | README/audit/plan/handoff có; generated/private đã tracked | GIỮ docs + DỌN CÓ DUYỆT | Untrack generated/private sau Owner duyệt; screenshot/GIF, ERD/architecture và CV bullet đúng phạm vi |

Không có module login, admin, persistent order hoặc payment trong source hiện tại. Không xem đây là các module hỏng cần sửa. Chỉ bổ sung khi Owner chọn mở rộng scope.

### Findings mới hoặc được xác nhận lại

| ID | Mức | Vị trí | Bằng chứng/ảnh hưởng | Đề xuất và acceptance criteria |
| --- | --- | --- | --- | --- |
| M01 | P2, ưu tiên portfolio cao | `web/images`,3 JSP image tags | HTTP xác minh8/15 URL ảnh trả404; onerror fallback có nhưng chưa có ảnh sản phẩm thật | Đủ15 ảnh phù hợp có quyền sử dụng; mọi catalog image URL200; browser xác minh aspect ratio/lazy loading |
| M02 | P2, ưu tiên portfolio cao | `cart.jsp:22`, `responsive.css:14` | Container vẫn max-width70%; mobile chỉ cho overflow-x với row min-width680px, chưa là layout mobile hoàn chỉnh | Card layout≤760px, không horizontal page overflow tại360/390/768px; keyboard/checkbox/total vẫn đúng; browser check bắt buộc |
| M03 | P2 UX | `product_detail.jsp:103`, `ProductServlet.java:105` | GET mới `products?id=1&added=true` cũng hiện success dù không POST add | Dùng one-time server flash như checkout; GET tự tạo query không hiện success |
| M04 | P2 UX/transfer | `cart.jsp:153`, `ProductServlet.java:109` | Fetch update nhận302 rồi GET lại toàn bộ cart HTML để JS bỏ body; quantity control25px chật cho999 | Trả JSON/204 cho AJAX sau persist, giữ PRG cho form nếu cần; DOM chỉ cập nhật khi request thành công, pending/no-selection guard vẫn pass |
| M05 | P2 reliability | `ProductDAO.java:49`, `ProductServlet.java:83` | Không timeout trong default URL/statements; POST giữ session lock qua JDBC, DB treo có thể chặn cart cùng session | Cấu hình connect/socket/query timeout hữu hạn, test failure giữ cart/trả503 trong thời gian hữu hạn; không bỏ session lock tùy tiện |
| M06 | P2 concurrency risk | `ProductDAO.java:100`, `ProductServlet.java:118` | Các row UPDATE theo thứ tự client;2 session có thể lock cùng products theo thứ tự ngược. Chưa tái hiện deadlock runtime | Sort bản sao checkout theo ID trước transaction; test binding order, giữ dedup+rollback. Không auto-retry commit ambiguous |
| M07 | P2 observability | `ProductServlet.java:71` | Mọi DB failure chỉ có cùng warning generic, không phân biệt missing driver/config/down/deadlock | Log operation+SQLState+vendor code và request ID; tuyệt đối không log SQL exception message, URL, query hay credentials |
| M08 | P2 cleanup | `product_list.jsp:344`, `product_detail.jsp:64`, `cart.jsp:46`, `index.html:2` | `sort_power` không được controller xử lý; CSS `.add-to-cart-form`/`.item-checkbox` không có markup dùng; template comment NetBeans dư | Bỏ references/selectors/comment sau xác minh references; không xóa module/catalog/SQL seed hoặc NetBeans project chỉ để giảm file |
| M09 | P2 deployment | `scripts/build.ps1:10`, `nbproject/project.properties:31` | Script fallback driver trong build tracked; đường dẫn jar NetBeans mới chưa có file ở web/WEB-INF/lib | Chọn driver location/override và mô tả dependency trước dọn build; clean checkout build với documented parameters PASS |
| M10 | P2 UX/credibility | `product_detail.jsp:139`, `cart.jsp:287`, schema `products.sql` | `Còn Hàng` và `MUA HÀNG` dễ được hiểu là commerce hoàn chỉnh, nhưng không inventory/orders/payment | Nhãn mô phỏng thống nhất trong UI/CV; hoặc phase Order/inventory được duyệt, không mở rộng ngầm |

M05 dựa trên source hiện tại và [Connector/J networking defaults](https://dev.mysql.com/doc/connector-j/en/connector-j-connp-props-networking.html): timeout0 nghĩa là không giới hạn. M06 là suy luận concurrency từ ordering source và [hướng dẫn consistent update order của MySQL](https://dev.mysql.com/doc/refman/8.4/en/innodb-deadlocks-handling.html), chưa phải lỗi deadlock đã tái hiện trên demo.

### Đo và kiểm tra lại trong lượt này

- **PASS:** chạy lại `scripts/test.ps1 -TomcatHome C:\xampp\tomcat`:31 groups,0 FAIL. Independent reviewer xác minh lại backend và cùng kết quả.
- **PASS:**8 read-only HTTP assertions: catalog/detail/cart/filter200, unknown404, invalid ID400, GET checkout405, invalid sort400. Reflected script được HTML-escape; query-controlled add-success được tái hiện bằng GET, không mutate cart/DB.
- Local timings: một warm-up rồi5 GET/route, request không giữ cookie; median catalog29.6ms/detail29.8ms/filter30.6ms/cart15.8ms. HTML tương ứng27647/6538/14798/10118bytes. Không bao gồm render/JS/image waterfall; không phải load test hoặc đo mức tăng hiệu năng. Không dùng số này để claim throughput/production latency trong CV.
- Catalog render19 image elements (top4+catalog15),15 URL unique;8 URL404. Không chạy HTTP smoke có mutation trên instance Owner đang dùng, vì fixture restore có thể ghi đè checkout của Owner.26 HTTP/DB checks vẫn là bằng chứng lượt trước, không gắn nhãn rerun lần này.
- **BLOCKED/NOT TESTED:** visual/mobile browser vẫn chưa xác minh do công cụ URL policy; chưa test timeout failure/concurrent DB deadlock/load/CVE scan đầy đủ. Không restart hoặc redeploy demo đang chạy.

### Phần nên bỏ và phần chưa nên đầu tư

Nên bỏ khỏi repository public sau Owner duyệt: generated `build/`, `nbproject/private/`, và binary dependency nếu đã có cách resolve/cung cấp tái lập được. Untrack khác xóa dữ liệu local; không chạy Git cleanup trong lượt review. Bỏ code/selector/template comment dư trong M08 khi thực hiện phase polish.

Giữ6 module nghiệp vụ: catalog, tìm kiếm/lọc/sort, detail, cart, checkout mô phỏng và top bán chạy. Chưa có bằng chứng chúng dư thừa. Không thêm Redis, microservices, Kubernetes, AI recommendation, payment gateway, auth/admin hay đổi Spring/React chỉ để làm CV trông nhiều công nghệ hơn. Pagination/pool/cache/index nên dựa trên dataset, profiling và mục tiêu vị trí ứng tuyển.

### Roadmap Owner đánh giá

1. **Portfolio polish:** M01–M04/M08/M10, đầy đủ ảnh, mobile cart, status/error UX, tách assets vừa đủ. Acceptance:15 ảnh200,3 viewport được kiểm tra, demo flow rõ ràng, tests hiện tại vẫn pass.
2. **Backend reliability:** M05–M07, thêm regression cho timeouts/update order và test concurrency riêng trên DB disposable. Giữ stack/schema hiện tại.
3. **Public reproducibility:** M09+A13/A14, runtime được hỗ trợ, jar/config có tài liệu, repo sạch, CI và screenshots. Không tự cài dependency/untrack file/nâng runtime khi Owner chưa duyệt.
4. **Nâng chiều sâu backend nếu cần:** Order/OrderItem+receipt/status+idempotency, có ERD và transaction integration test. Đây là thay đổi schema/nghiệp vụ riêng; hiện là đề xuất chờ Owner đánh giá.

Tomcat9 còn tương thích `javax.servlet`, nhưng9.0 cũng có [mốc kết thúc hỗ trợ2027-03-31](https://tomcat.apache.org/tomcat-9.0.x-eos.html). Do đó lựa chọn runtime cho public cần kế hoạch maintenance, không chỉ thay8.5 bằng một phiên bản cài tạm. Không thay runtime trong lượt review này.

Định vị CV hiện tại phù hợp: **Java Servlet/JSP audio-store demo**, thể hiện MVC/JDBC, combined filters, session cart, transaction rollback, CSRF/XSS controls và regression/integration testing. Nếu muốn gọi là **order management/e-commerce backend**, cần hoàn thiện phase4 trước và có bằng chứng test tương ứng.

## Review mở rộng — 2026-12-07

Các findings trước về filter phải xác nhận, vùng card khó bấm, ảnh đơn, nội dung phụ thuộc tên, checkout thiếu order ledger và thiếu auth/admin đã được xử lý qua 5 đợt. Thêm schema additive cho content/inventory/accounts/orders và các route khách/quản lý. Checkout transaction/idempotency và kiểm quyền được xác minh bằng MariaDB thật. Review độc lập bắt lỗi validation retry ghi đè tồn và nội dung rỗng phục hồi seed, đã sửa và chạy inventory smoke lại PASS.

Kết quả cuối Java38/38, HTTP/DB50/50, auth25/25 trên app đầy đủ, Chrome desktop/mobile/E2E và inventory smoke PASS. Xem HANDOFF cho phạm vi, cách chạy và giới hạn. Bộ dữ liệu giá/tồn phục vụ trình diễn local, quyền sử dụng ảnh thương mại và runtime public tiếp tục cần xác nhận.


## Audit sau mở rộng module — 2026-12-07

Đã xử lý các khoảng trống vận hành gồm thiếu create product/upload, facets cố định, catalog/đơn tải toàn bộ, cart theo session, thiếu profile/default delivery/password update, thiếu customer cancel/reorder, timeline/audit và dashboard.

Tính nhất quán được kiểm tra bằng transaction đặt/hủy kèm history/movements, account row lock khi merge/replace/confirm, optimistic cart compare và stock/version trên form quản lý. Checkout hiện đối chiếu cả tồn/giá và persisted cart, gửi lại cùng request key vẫn trả đơn cũ. Profile password update dùng PBKDF2 và compare hash gốc để ngăn hai cập nhật đè nhau.

Kết quả38 Java regression,51 HTTP/DB,18 advanced order checks,5 JDBC concurrency/rollback, profile/catalog-inventory/dashboard smoke và Chrome E2E đềuPASS. Root tự review tích hợp sau khi subagent không hoàn tất review cuối do credit. Chưa kiểm tải, public deployment hoặc quyền thương mại ảnh. Upload WebP kiểm tra container/header, JPG/PNG có decode; file upload chưa gắn sản phẩm được giữ lại.


## Kiểm tra UI/catalog mở rộng — 2026-12-07

Rà storefront/account/cart/admin/error pages và xử lý độ rời rạc của màu sắc/spacing/typography, card không đều, banner mobile quá dài và pagination thiếu page numbers. Shared header/navigation/footer được thống nhất; gallery/form/table/timeline/stock ledger/dashboard dùng cùng surfaces. Mobile tăng font controls và min44px cho thao tác chính.

Catalog thêm21model/63WebP từ nguồn chính thức, không hardcodeID. Migration006 có unique catalog_key và chỉ init dữ liệu khi insert mới, đã thử duplicate rerun và manager edits preservation. Tất cả36records paginate đúng theo DB,21newdetail có3gallery/specs đầy đủ và63imageHTTP200. Giá/tồn mẫu ghi rõ trong tài liệu. Runtimepublic/ảnh thương mại chưa được xác minh.

PASS38Java regression,52HTTP/DB và ChromeE2E360/390/768/1280, gồm gallery/fullcard/filter/page/customer-manager/COD/upload/profile/error403. Root đã inspect ảnh chụp desktop/mobile trước triển khai18080.


## Customer Portal refinement và QA — 2026-12-08

Đã xử lý các vấn đề P2 về search trùng, điều kiện lọc bị mất khi chọn danh mục, default sort và nhãn tồn kho. Các cải tiến P3 gồm CTA card, thương hiệu, thông tin mua hàng và footer. Test cũ được cập nhật theo nghiệp vụ và selector hiện tại.

Build Java 17 và 48 Java regression PASS. HTTP/database, luồng COD/chuyển khoản, thông báo/chat, concurrency và browser responsive tại 7 chiều rộng đã được kiểm tra. Kết quả, bằng chứng ảnh và giới hạn review nằm trong [HANDOFF](HANDOFF.md), mục Customer Portal refinement và QA ngày 2026-12-08.

Trạng thái Final Owner Review Gate. Cần Owner xác nhận chính sách bảo mật/bảo hành và reviewer độc lập thứ hai. Workspace chưa commit/push, chỉ cập nhật instance test 18081 trong đợt này.


Owner đã duyệt chính sách mẫu demo ngày 2026-12-08. Đã thêm bảo hành 12 tháng, bảo mật và đồng bộ detail/footer. Build và Chrome responsive đủ 7 chiều rộng PASS. Chi tiết tại mục Chính sách mẫu cho demo trong HANDOFF.md.


## Retest ảnh đơn hàng và Customer Portal — 2026-12-08

Đã sửa lỗi ảnh đơn cũ và chat che control. Bổ sung thumbnail detail/checkout, preview đơn nhiều loại, số đếm giỏ và hiện/ẩn mật khẩu. Build, 48 Java regression, 18 purchase, 77 fulfillment, profile HTTP/database cùng browser smoke, notifications và test customer_orders_ux PASS. Giới hạn ảnh lịch sử và bàn phím thiết bị thật được ghi tại HANDOFF.md.


## Final review và local release — 2026-12-08

Independent reviewer đã xác nhận0 phát hiện còn mở sau sửa2 góp ý P3 accessibility. QA cuối và read-only smoke demo18080 PASS. Mục Chốt phiên bản CV/demo trong HANDOFF.md ghi bằng chứng, backup và giới hạn. Các trạng thái pending review trước đó là lịch sử của đợt triển khai.
