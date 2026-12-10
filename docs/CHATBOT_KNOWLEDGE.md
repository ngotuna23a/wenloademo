# Kiến thức và giới hạn chatbot TUNA SHOP

Ngày cập nhật: 10/12/2026. Nội dung này mô tả chính sách demo đã được Owner duyệt và hành vi đang có trong project; không phải chính sách mới cho kinh doanh thực tế.

## Nguồn dữ liệu

| Chủ đề | Nguồn chuẩn | Cách trả lời |
| --- | --- | --- |
| Tên, ảnh, thông số, giá, khuyến mãi, tồn kho | Catalog hiện tại trong database, Product/CatalogContent | Chỉ nêu thông tin đã có. Thiếu thông số thì nói chưa rõ, không suy đoán theo thương hiệu. |
| Đặt hàng và giỏ | Cart/Checkout hiện có | Mua ngay hoặc thêm giỏ, đăng nhập, nhập địa chỉ tại checkout, xác nhận đơn. Không yêu cầu địa chỉ trong chat. |
| Thanh toán | Checkout và chi tiết đơn | COD/chuyển khoản nếu khả dụng. Thông tin chuyển khoản và hạn thanh toán lấy ở đơn; bot không xác nhận tiền. |
| Giao hàng | Luồng dự kiến giao hiện có | Dự kiến 3–5 ngày từ lúc đặt, không cam kết ngày giao thực tế. |
| Hủy đơn | OrderDAO và màn hình đơn khách hàng | Khách tự hủy khi Chờ xác nhận; trạng thái khác liên hệ nhân viên. |
| Trả hàng | Return workflow | Yêu cầu trong 7 ngày từ nhận hàng, nêu lý do, chờ shop duyệt; có thể bị từ chối. |
| Hoàn tiền | Refund workflow | Duyệt trả hàng không đồng nghĩa đã chuyển tiền. Xem Chờ hoàn tiền/Đã hoàn tiền và xác nhận của shop. |
| Bảo hành | Trang chính sách demo được duyệt | 12 tháng từ nhận hàng cho lỗi kỹ thuật khi sử dụng đúng hướng dẫn; điều kiện và loại trừ xem chính sách. |
| Liên hệ | Footer | 1999000 · tunashop688@gmail.com · Quang Trung, Hà Đông, Hà Nội. |
| Bảo mật | Chính sách hiện có và ranh giới BotDAO/ClaudeClient | Không gửi hồ sơ/đơn cá nhân/nguyên lịch sử chat sang Claude; không gửi mật khẩu, OTP trong chat. |

FAQ được xử lý tại `ShopSupport.java`, không gọi Claude. File này là tài liệu đối chiếu, không được đọc như prompt tại runtime. Khi Owner sửa chính sách cần sửa FAQ, trang chính sách và regression test tương ứng cùng một đợt.

## Chưa có dữ liệu để cam kết

- Thời gian hoàn tiền cụ thể; ai chịu phí gửi trả; địa chỉ tiếp nhận hàng trả riêng; ngoại lệ quá hạn.
- Bot hướng khách gặp nhân viên để xác nhận. Không tự bịa phí, SLA hay hứa chấp nhận mọi yêu cầu.
- Hướng dẫn chung không đồng nghĩa bot đã kiểm tra trạng thái đơn cá nhân.

## Hội thoại

- Nhận diện tiếng Việt có/không dấu và alias có giới hạn: `j`, `ntn`, `hag`, `oder`, `ck`, `bh`, `refund`… Không dùng fuzzy matching để đoán model sản phẩm.
- Giữ tối đa 20 tin/30 phút của chính hội thoại. Nhớ nhóm sản phẩm, mục đích và ngân sách; ngân sách ngắn như `1tr` chỉ kế thừa trong ngữ cảnh tư vấn đã có.
- Hỏi một câu theo thông tin còn thiếu; khi lặp lại cùng phản hồi chưa giải quyết trong hai lần liên tiếp thì đề nghị Gặp nhân viên. Nếu khách đang bổ sung thông tin khác, tiếp tục làm rõ thay vì chuyển quá sớm. Không tự đổi chế độ thay khách.
- Chuyển sang chủ đề chính sách thì bỏ ngữ cảnh sản phẩm cũ; human handoff và hết hạn cũng xóa ngữ cảnh.
- Gợi ý nhanh chỉ điền nội dung vào ô nhập; khách bấm Gửi mới tạo tin/API request.
- Thẻ sản phẩm lấy ảnh/giá/tình trạng hiện tại từ database. Nội dung tin đã gửi là lịch sử; giá trên thẻ có nhãn “Giá hiện tại”. Sản phẩm ngừng bán không được hydrate thành thẻ mới.

## Quota, bảo vệ và theo dõi

- Giữ quota persistent: 30 lượt API/ngày toàn shop (UTC), 10/hội thoại/ngày, 500 tổng; tối đa 2 request AI đồng thời/instance. Lượt giữ quota có thể gồm API lỗi, không phải số token/hóa đơn.
- Thêm 12 thao tác gửi/chuyển chế độ mỗi phiên/phút; 120 mỗi peer IP/phút. Không tin `X-Forwarded-For` do client gửi. Khi đứng sau proxy, peer có thể dùng chung nên đây là giới hạn tổng, không cam kết phân biệt mỗi người dùng.
- Counter chống spam chỉ trong RAM của một replica, hết hạn theo request, tối đa 4096 khóa; reset khi restart. Quota API trong DB vẫn giữ. Đây không thay thế WAF hoặc hệ thống chống DDoS.
- HTTP 429 có Retry-After; ô nhập giữ nội dung. Lỗi API, bận và quota có thông báo riêng, không tự retry paid call.
- Manager xem báo cáo theo yêu cầu: tối đa 1.000 phản hồi bot trong 7 ngày, câu cần làm rõ, tạm lỗi/bận, giới hạn, số lần chuyển nhân viên và tỷ lệ trên mẫu phản hồi. Không gọi đó là tỷ lệ giải quyết thành công.
- Báo cáo không gọi Claude, không thêm scheduler/polling; vẫn giữ activity gate của Serverless.

## Ngoài phạm vi

Bot không tự hủy đơn, xác nhận thanh toán, duyệt trả hàng, hoàn tiền hoặc truy cập đơn cá nhân. So sánh sản phẩm và đánh giá người mua chưa được bổ sung. Mọi thay đổi về chính sách/giới hạn mới phải dựa trên yêu cầu Owner, không tự suy ra từ shop khác.
