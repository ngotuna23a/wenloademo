<%@page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html lang="vi">
<head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Đăng nhập · TUNA SHOP</title>
<link rel="stylesheet" href="<%=util.Web.html(request.getContextPath())%>/styles/shop.css"></head>
<body>
<%@include file="header.jspf"%>
<main class="account-page">
    <section class="login-panel" aria-labelledby="login-title">
        <p class="eyebrow">TÀI KHOẢN TUNA SHOP</p>
        <h1 id="login-title">Đăng nhập</h1>
        <% if (Boolean.TRUE.equals(request.getAttribute("registered"))) { %><p class="notice notice-success" role="status">Đã tạo tài khoản. Bạn có thể đăng nhập ngay.</p><% } %>
        <% if ("checkout".equals(request.getParameter("next"))) { %><p>Đăng nhập để tiếp tục đặt các sản phẩm đã chọn.</p><% } %>
        <% if (Boolean.TRUE.equals(request.getAttribute("loginError"))) { %>
            <p class="login-error" role="alert">Tên đăng nhập hoặc mật khẩu chưa đúng. Vui lòng kiểm tra lại.</p>
        <% } %>
        <form class="login-form" method="post" action="<%=navRoot%>/login">
            <input type="hidden" name="csrfToken" value="<%=Web.html((String) request.getAttribute("csrfToken"))%>">
            <input type="hidden" name="next" value="<%=Web.html(request.getParameter("next"))%>">
            <label>Tên đăng nhập hoặc email<input name="username" maxlength="254" required autocomplete="username" autocapitalize="none" spellcheck="false" value="<%=Web.html(request.getParameter("username"))%>"></label>
            <label>Mật khẩu<input name="password" type="password" maxlength="256" required autocomplete="current-password"></label>
            <button class="button button-accent" type="submit">Đăng nhập</button>
        </form>
        <p>Chưa có tài khoản? <a class="login-back" href="<%=navRoot%>/register?next=<%=Web.query(request.getParameter("next"))%>">Đăng ký</a></p>
        <a class="login-back" href="<%=navRoot%>/products">← Tiếp tục xem sản phẩm</a>
    </section>
</main>
<%@include file="footer.jspf"%>
</body></html>
