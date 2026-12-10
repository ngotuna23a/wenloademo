# Chatbot refinement QA — 10/12/2026

## Phạm vi

FAQ tiếng Việt, hỏi lại và handoff, ngữ cảnh mua hàng, thẻ sản phẩm, gợi ý nhanh, báo cáo manager, quota và chống spam. Không thêm quyền thao tác đơn hàng hoặc thay đổi kiến trúc.

## Kết quả thực tế

| Kiểm tra | Công cụ / kết quả |
| --- | --- |
| Unit và regression | `scripts/test.ps1`: 48 regression, 241 bot checks, 6 cold-connection và 10 Serverless checks PASS. Một phần bot checks kiểm tra biên rate limit bằng nhiều lần gửi. |
| JDBC | `test/shop_bot.ps1 -DisposableDb`: PASS. Mock selector, không gọi Claude. |
| HTTP | `python -B test/shop_bot_smoke.py`: PASS. FAQ, CSRF, quota/retry, cách ly khách, handoff, báo cáo và quyền manager. Client tôn trọng 429 rồi thử lại cùng request key. |
| Browser | `node test/shop_bot_browser.mjs`: PASS ở 360/390/768/1024/1280/1440/1920px cho chat và báo cáo manager; viewport thấp 390×450; ảnh/thẻ/link an toàn, chế độ AI/nhân viên, draft gợi ý. |
| Idle | `node test/serverless_browser.mjs`: PASS. Polling dừng khi idle, thao tác thật mới khôi phục; catalog/chat, notifications và manager inbox/dashboard. |
| Build | Java 17/WAR PASS; JavaScript syntax và `git diff --check` PASS. |

Các test thay đổi dữ liệu chỉ chạy tại loopback 18081/database `webloa_redesign_verify` trên port 13316. Không dùng key Claude trong runtime QA. Unit/JDBC không dùng paid API; HTTP mô phỏng tình huống thiếu provider bằng môi trường không có key. Fixture hội thoại/sản phẩm được dọn sau test.

## Các trường hợp bổ sung

- `dat hag kieu j`, `oder ntn`, `ck dc k`, `bh bao lau`, `refund bao lau` nhận đúng nhóm FAQ.
- `phí ai chịu` sau trả hàng: nêu chưa có chính sách, không tự đặt phí.
- `dưới 3 triệu` → `tai nghe`: giữ ngân sách qua câu làm rõ.
- Tư vấn camping → `1tr`: cập nhật ngân sách, giữ mục đích.
- Chuyển qua hướng dẫn trả hàng hoặc `đổi chủ đề`: không tái sử dụng sản phẩm cũ.
- Hai lần lặp cùng câu làm rõ: đề nghị nhân viên; FAQ rõ ràng sau đó vẫn trả lời được.
- Thông số chưa biết mẫu: hỏi tên sản phẩm, không lấy mẫu của hội thoại khác.
- Marker sản phẩm từ CUSTOMER không được chuyển thành thẻ; marker số quá lớn bị bỏ qua; dữ liệu ảnh chỉ đi qua allowlist local.
- Quota persistent vẫn chống concurrent duplicate và in-flight reply sau human takeover.
- Rate limit: 12/phiên/phút, 120/peer/phút, hết cửa sổ thì gửi lại được. Không tin forwarded headers tùy ý.
- Guest được chuyển tới login khi vào manager; customer bị 403; không có dữ liệu báo cáo trong response guest.

## Vấn đề phát hiện trong vòng QA

- Ngân sách đứng trước nhóm sản phẩm chưa được lưu đủ: đã sửa và thêm JDBC test.
- Handoff quá sớm khi các câu làm rõ khác nhau: đã sửa, chỉ nâng cấp khi lặp cùng phản hồi chưa giải quyết.
- Một test cũ yêu cầu 403 cho guest nhưng AuthFilter thực tế chuyển tới login: sửa kỳ vọng, vẫn kiểm tra không lộ báo cáo; customer phải 403.
- Fixture tai nghe dưới 2 triệu không tồn tại trong database test: dùng mức 3 triệu cho test gợi ý thành công; không thay giá catalog để làm test pass.

## Bằng chứng và giới hạn

- Ảnh baseline từ lượt QA trước giữ tại `build/bot-refinement-before/`; ảnh sau và ma trận ở `build/shop-bot-ui/` (ignored). `product-card-390.png`, `manager-insights-1280.png`, `results.json`.
- Đây là functional/security regression có phạm vi, không phải pentest hay load test production.
- Báo cáo là mẫu tối đa 1.000 phản hồi/7 ngày, phân loại từ nội dung đã lưu; không đo token thực tế, hóa đơn hoặc tỷ lệ giải quyết thành công.
- Chống spam RAM reset khi restart, peer IP có thể dùng chung sau proxy. Quota API trong DB không reset. Chưa có WAF hay chống DDoS phân tán.
- FAQ dùng alias có giới hạn; không cam kết hiểu mọi kiểu sai chính tả. Chính sách còn thiếu xem `CHATBOT_KNOWLEDGE.md`.
