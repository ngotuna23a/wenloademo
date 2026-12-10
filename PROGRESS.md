# TUNA SHOP — Phiên bản chốt project

## 10/12/2026 — Nâng cấp khả năng hiểu chatbot

Đã phát hành: code `4c61907`, CI `48571416444` success, Railway `8d491b02` SUCCESS. Public read-only smoke và Serverless/resource caps sau deploy PASS. Chưa kiểm thử live-Claude; không gọi paid API trong đợt QA này.

Đã bổ sung Claude intent schema đóng cho câu khó; FAQ rõ vẫn trả lời local. Cải thiện phủ định/đổi ý, thương hiệu không thích, tham chiếu mẫu thứ nhất/thứ hai, thông số liên quan và câu hỏi kết hợp sản phẩm/chính sách. Backend giữ quyền quyết định dữ liệu, giá/tồn live, quota và scope.

Corpus local tăng từ 63/90 lên 90/90; 32 intent checks, regression hiện có, JDBC mocked provider, HTTP và browser 7 widths PASS. Không gọi Claude trả phí trong QA; không coi corpus là benchmark model. Chi tiết và giới hạn tại docs/CHATBOT_QA.md, docs/CHATBOT_KNOWLEDGE.md. Trạng thái phát hành được ghi tại HANDOFF sau khi xác minh.

Ngày 2026-12-08. Đã hoàn tất QA và Independent Review, cập nhật demo local theo xác nhận của Owner.

- Customer Portal gồm catalog/search/filter/history, giỏ, COD/chuyển khoản, đơn, trả hàng, notification và chat đã được kiểm thử.
- Đã hoàn thiện ảnh đơn cũ/fallback, thumbnail checkout/detail, số loại/số lượng, hiện mật khẩu và chat tránh control.
- Independent Review do agent khác thực hiện. Hai góp ý P3 accessibility đã sửa và được reviewer kiểm tra lại. Kết thúc với 0 phát hiện còn mở trong phạm vi diff.
- Build Java17, 48 Java regression, HTTP56, notification29, checkout concurrency, return receiving và các browser suite cuối PASS.
- Customer browser kiểm tra77 tổ hợp, customer_orders_ux kiểm tra đủ7 chiều rộng và vùng control khi cuộn. Chưa thử bàn phím mobile trên thiết bị thật.
- Demo local http://127.0.0.1:18080/Webbanloa/products đã dùng WAR mới và pass read-only smoke. Backup WAR/database trước cập nhật ở build/release-backup-20261208, được Git ignore.
- Tên/giá/số lượng trong đơn giữ snapshot, ảnh dùng catalog hiện tại. Chuyển khoản đối chiếu thủ công, ngân hàng và chính sách là mẫu demo. So sánh và đánh giá sản phẩm tiếp tục ở mức đề xuất.

Chi tiết và lịch sử kiểm thử tại [HANDOFF](docs/HANDOFF.md), [AUDIT_REPORT](docs/AUDIT_REPORT.md). Git identity local sử dụng ngotuna23a và email noreply của tài khoản mới.

Public demo Railway trial đã triển khai tại https://tuna-shop-production.up.railway.app với database/volume riêng. Owner duyệt tối đa5USD trial. Đã QA public auth/cart/COD/ảnh/persistence và responsive7kích thước. Cấu hình và giới hạn tại deployment/README.md.

## 08/12/2026 — Claude chatbot

Đã triển khai trợ lý AI vào Chat CSKH public, giữ kiến trúc Java17 và không thêm dependency. Key chỉ ở Railway. Claude chọn ID, server dựng thông tin từ DB hiện tại. Có scope filter, canonical query, budget/category retrieval, giới hạn token/request, persistent daily/lifetime quota, idempotency và chuyển manager. Footer bổ sung thông tin xử lý dữ liệu AI.

QA gồm Java regression48, bot unit43, JDBC concurrency/quota/retry/takeover, HTTP chat và56 HTTP commerce PASS. Browser7width cùng viewport390x450 PASS sau sửa compose bị clip. Review độc lập3vòng, không còn blocker đã xác minh. Public đã pass hai paid calls và replay/handoff. Test ghi dữ liệu trên disposableDB, ngoại lệ public smoke chỉ tạo hội thoại QA và chuyển nhân viên. Không tạo đơn hoặc đổi sản phẩm public trong đợt bot.

Giới hạn còn lại là rule-based language routing, yêu cầu tên/model rõ khi câu hỏi mơ hồ, chưa có multi-turn context hoặc tra cứu đơn tự động. Hạn mức backend không áp dụng cho ứng dụng khác dùng cùng key. Bằng chứng/test vận hành tại HANDOFF và deployment/README.md.

Sửa tiếp chatbot sau phản hồi Owner về câu camping. Đã thêm ngữ cảnh20tin/30phút, tư vấn theo mục đích và followup ngân sách/pin/chống nước/rẻ hơn/mẫu khác. Detail rõ mẫu trả local để tiết kiệm API, dữ liệu vẫn lấy DB hiện tại. Unit62, JDBCmultiturn/scope/TTL/reset, HTTPchat và browser7width PASS; reviewer độc lập không có blocker đã xác minh. Bản sửa không cần migration hoặc đổi secret.
Hotfix đã deploy public và pass hội thoại thực tế camping/pin/chống nước/ngân sách/mẫu khác/scope/handoff. Regression48 và botunit62 PASS.

Đã bổ sung nhóm hướng dẫn CSKH đặt/hủy/trả/hoàn sau screenshotOwner. ShopSupport trả lời local, nhận j/ntn/k và FAQfollowup sauOk; linknội bộ mởGiỏ/Đơn/danh mục. Guard và quyền không thay đổi, không thao tác commerce. Unit99, regression48, JDBCkhôngchargeAPI/khôngsửađơn-tồn, HTTPFAQs và browser7width PASS. Reviewer khôngblocker; đã sửa P3cancelrefusaltext.
PublicFAQ và browser thực desktop/mobile đã PASS cả câu trong screenshot, followups và link đơn được bảo vệ đăng nhập; không có paid API calls trong đợt FAQ.

## 09/12/2026 — Railway Serverless

Đã bậtServerless trong manifest container app/MySQL,1replica/service,500MB/1vCPU, giữvolume /data và /var/lib/mysql. ProjectMySQLkhôngSQLite, khôngmigrateDB hoặc nânggói. Hardlimit5USD bịtừchối minimum10USD, đãgiữnguyên trialkhôngpaymentmethod. Scheduler tắt ởSHOP_SERVERLESS, expirytheorequest; activitygate dừngpollingkhiidle/ẩn; sessiongiữtrênvolume khi gracefulsleep. QA48+99+10Java/27commerce/requestcleanup và browseridle-resumePASS; independentreview khôngblocker. Đã xác minh sleep/wake thực qua control-plane, kết quả cuối ở HANDOFF.

Đợt xác minh cuối sau retry đãPASS: cảapp/MySQL naturalSLEEPING, URLpublic requestđầu200 sau8,56s, guestcart vàảnhuploadpersist. Sleep quan sát683,22s ởvòngcuối,371,9s ởvòngđầu; khôngcam kếtmốcidlecốđịnh. CI86c5500PASS. Chi tiết bằng chứngởHANDOFF/buildserverless-final.

## 10/12/2026 — Chatbot refinement

Triển khai 8 nhóm cải tiến được Owner đồng ý: tài liệu kiến thức/chính sách chưa rõ; alias tiếng Việt; hỏi lại theo thiếu thông tin và đề nghị handoff khi lặp; regression corpus; ngữ cảnh ngân sách/chuyển chủ đề; gợi ý nhanh và thẻ sản phẩm live; báo cáo manager theo yêu cầu; rate limit theo session/peer và thông báo lỗi/quota riêng.

Không thêm migration/dependency, không thay đổi quyền commerce hoặc `.env`. Giữ quota persistent, Claude chỉ chọn ID, activity gate Serverless và 1 replica. QA: 48 regression, 241 bot, 6 cold-connection, 10 Serverless, JDBC, HTTP, browser 7 widths và idle/resume PASS. Chi tiết tại docs/CHATBOT_QA.md; chính sách và giới hạn tại docs/CHATBOT_KNOWLEDGE.md. Việc phát hành được ghi tiếp ở HANDOFF sau smoke public.

Đã phát hành public: code ee46ff5, CI run48558611194 success, Railway69c6fdc7 SUCCESS; GETcatalog200, hashJS khớp source, báo cáo bảo vệ guest. Serverless/config+manifest,1replica,500MB/1vCPU giữ nguyên. Không gọi Claude trong smoke public.
