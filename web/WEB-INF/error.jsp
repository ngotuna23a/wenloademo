<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%
    Object status = request.getAttribute("javax.servlet.error.status_code");
    int code = status instanceof Integer ? (Integer) status : 500;
    String title = code == 404 ? "Trang bạn tìm chưa có ở đây" : code == 503 ? "Cửa hàng đang kết nối lại" : "Thao tác chưa hoàn tất";
    String message = code == 404 ? "Bạn có thể quay về cửa hàng để chọn một sản phẩm khác."
        : code == 503 ? "Vui lòng thử lại sau ít phút. Các sản phẩm trong giỏ vẫn được giữ."
        : "Vui lòng tải lại trang và kiểm tra lựa chọn trước khi thử lại.";
%>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><%=title%> · TUNA SHOP</title>
    <link rel="stylesheet" href="<%=request.getContextPath()%>/styles/shop.css">
</head>
<body>
    <main style="max-width:640px;margin:12vh auto;padding:32px">
        <a href="<%=request.getContextPath()%>/products">TUNA SHOP</a>
        <h1><%=title%></h1>
        <p><%=message%></p>
        <p><a href="<%=request.getContextPath()%>/products?action=cart">Xem giỏ hàng</a></p>
    </main>
</body>
</html>
