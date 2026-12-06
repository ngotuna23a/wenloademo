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
        <% if ("checkout".equals(request.getParameter("next"))) { %><p>Đăng nhập để tiếp tục đặt các sản phẩm đã chọn.</p><% } %>
        <% if (Boolean.TRUE.equals(request.getAttribute("loginError"))) { %>
            <p class="login-error" role="alert">Email hoặc mật khẩu chưa đúng. Vui lòng kiểm tra lại.</p>
        <% } %>
        <form class="login-form" method="post" action="<%=navRoot%>/login">
            <input type="hidden" name="csrfToken" value="<%=Web.html((String) request.getAttribute("csrfToken"))%>">
            <input type="hidden" name="next" value="<%=Web.html(request.getParameter("next"))%>">
            <label>Email<input type="email" name="email" maxlength="254" required autocomplete="username" value="<%=Web.html(request.getParameter("email"))%>"></label>
            <label>Mật khẩu<input name="password" type="password" maxlength="256" required autocomplete="current-password"></label>
            <button class="button button-accent" type="submit">Đăng nhập</button>
        </form>
        <% if (Access.localAccountsAllowed(request)) { %>
            <form class="local-profiles" action="<%=navRoot%>/login" method="post">
                <input type="hidden" name="csrfToken" value="<%=Web.html((String) request.getAttribute("csrfToken"))%>">
                <input type="hidden" name="next" value="<%=Web.html(request.getParameter("next"))%>">
                <fieldset><legend>Tài khoản trên máy này</legend>
                    <button type="submit" name="localProfile" value="customer">Vào vai khách hàng</button>
                    <button type="submit" name="localProfile" value="admin">Vào vai quản lý</button>
                </fieldset>
            </form>
        <% } %>
        <a class="login-back" href="<%=navRoot%>/products">← Tiếp tục xem sản phẩm</a>
    </section>
</main>
<%@include file="footer.jspf"%>
</body></html>
