<%@page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" import="model.ProfileDAO.Profile"%>
<!DOCTYPE html><html lang="vi"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Hồ sơ của tôi · TUNA SHOP</title>
<link rel="stylesheet" href="<%=util.Web.html(request.getContextPath())%>/styles/shop.css"></head><body>
<%@include file="header.jspf"%>
<% Profile customerProfile = (Profile) request.getAttribute("profile"); %>
<main class="page-shell profile-page">
    <h1>Hồ sơ của tôi</h1>
    <% if (request.getAttribute("profileError") != null) { %><p class="login-error" role="alert"><%=Web.html((String)request.getAttribute("profileError"))%></p><% } %>
    <% if (request.getAttribute("savedProfile") != null) { %><p class="notice notice-success" role="status"><%=Web.html((String)request.getAttribute("savedProfile"))%></p><% } %>
    <div class="profile-columns">
        <section class="profile-block"><h2>Thông tin cá nhân</h2>
            <form method="post" action="<%=navRoot%>/profile" class="login-form">
                <input type="hidden" name="action" value="profile"><input type="hidden" name="csrfToken" value="<%=Web.html(Access.csrf(session))%>">
                <label>Họ tên<input name="displayName" required maxlength="100" autocomplete="name" value="<%=Web.html(customerProfile.displayName())%>"></label>
                <h3>Địa chỉ giao hàng mặc định</h3>
                <p class="muted">Điền đủ thông tin để dùng khi đặt hàng, hoặc để trống cả ba ô.</p>
                <label>Người nhận<input name="recipient" maxlength="100" autocomplete="shipping name" value="<%=Web.html(customerProfile.recipient())%>"></label>
                <label>Số điện thoại<input type="tel" name="phone" maxlength="20" autocomplete="shipping tel" value="<%=Web.html(customerProfile.phone())%>"></label>
                <label>Địa chỉ nhận hàng<textarea name="address" rows="3" maxlength="350" autocomplete="shipping street-address"><%=Web.html(customerProfile.address())%></textarea></label>
                <button class="button button-accent" type="submit">Lưu hồ sơ</button>
            </form>
        </section>
        <section class="profile-block"><h2>Đổi mật khẩu</h2>
            <form method="post" action="<%=navRoot%>/profile" class="login-form">
                <input type="hidden" name="action" value="password"><input type="hidden" name="csrfToken" value="<%=Web.html(Access.csrf(session))%>">
                <label>Mật khẩu hiện tại<input type="password" name="currentPassword" maxlength="256" autocomplete="current-password" required></label>
                <label>Mật khẩu mới (tối thiểu 8 ký tự)<input type="password" name="newPassword" minlength="8" maxlength="256" autocomplete="new-password" required></label>
                <label>Nhập lại mật khẩu mới<input type="password" name="confirmPassword" minlength="8" maxlength="256" autocomplete="new-password" required></label>
                <button class="button button-dark" type="submit">Đổi mật khẩu</button>
            </form>
        </section>
    </div>
</main><%@include file="footer.jspf"%></body></html>
