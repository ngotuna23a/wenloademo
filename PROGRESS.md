# TUNA SHOP — Phiên bản chốt project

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
