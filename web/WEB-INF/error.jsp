<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%
    Object status = request.getAttribute("javax.servlet.error.status_code");
    int code = status instanceof Integer ? (Integer) status : 500;
    String title;
    String message;
    switch (code) {
        case 403:
            title = "Bạn chưa có quyền truy cập";
            message = "Đăng nhập bằng tài khoản phù hợp để tiếp tục thao tác.";
            break;
        case 404:
            title = "Không tìm thấy trang";
            message = "Trang hoặc sản phẩm này hiện chưa khả dụng. Bạn có thể tìm lựa chọn khác trong cửa hàng.";
            break;
        case 409:
            title = "Thông tin vừa thay đổi";
            message = "Mở lại trang để kiểm tra giá, số lượng và trạng thái mới nhất trước khi tiếp tục.";
            break;
        case 413:
            title = "Ảnh vượt giới hạn dung lượng";
            message = "Chọn ảnh nhỏ hơn hoặc bằng 5 MB rồi thử tải lại.";
            break;
        case 415:
            title = "Định dạng ảnh chưa được hỗ trợ";
            message = "Chọn ảnh JPG, PNG hoặc WebP tĩnh hợp lệ rồi thử lại.";
            break;
        case 503:
            title = "Cửa hàng đang kết nối lại";
            message = "Dữ liệu tạm thời chưa khả dụng. Vui lòng thử lại sau ít phút.";
            break;
        default:
            title = "Thao tác chưa hoàn tất";
            message = "Kiểm tra thông tin và tải lại trang trước khi thử lại.";
    }
%>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><%=title%> · TUNA SHOP</title>
    <link rel="stylesheet" href="<%=request.getContextPath()%>/styles/shop.css">
    <link rel="stylesheet" href="<%=request.getContextPath()%>/styles/errors.css">
</head>
<body>
    <%@include file="views/header.jspf"%>
    <main class="page-shell error-page">
        <section class="error-panel" aria-labelledby="error-title">
            <p class="eyebrow">TUNA SHOP</p>
            <h1 id="error-title"><%=title%></h1>
            <p class="error-description"><%=message%></p>
            <div class="error-actions">
                <a class="button button-accent" href="<%=request.getContextPath()%>/products">Về cửa hàng →</a>
                <% if (code == 403) { %><a class="button" href="<%=request.getContextPath()%>/login">Đăng nhập</a>
                <% } else { %><a class="button" href="<%=request.getContextPath()%>/products?action=cart">Xem giỏ hàng</a><% } %>
            </div>
        </section>
    </main>
    <%@include file="views/footer.jspf"%>
</body>
</html>
