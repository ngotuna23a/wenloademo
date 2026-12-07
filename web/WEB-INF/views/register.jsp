<%@page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html lang="vi">
<head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Đăng ký tài khoản · TUNA SHOP</title>
<link rel="stylesheet" href="<%=util.Web.html(request.getContextPath())%>/styles/shop.css"></head>
<body>
<%@include file="header.jspf"%>
<main class="account-page">
    <section class="login-panel" aria-labelledby="register-title">
        <h1 id="register-title">Tạo tài khoản</h1>
        <% if (request.getAttribute("registerError") != null) { %>
            <p class="login-error" role="alert"><%=Web.html((String) request.getAttribute("registerError"))%></p>
        <% } %>
        <form class="login-form" method="post" action="<%=navRoot%>/register">
            <input type="hidden" name="csrfToken" value="<%=Web.html((String) request.getAttribute("csrfToken"))%>">
            <input type="hidden" name="next" value="<%=Web.html(request.getParameter("next"))%>">
            <label>Họ tên<input name="displayName" maxlength="100" required autocomplete="name" value="<%=Web.html(request.getParameter("displayName"))%>"></label>
            <label>Tên đăng nhập<input name="username" pattern="[a-z0-9_]{3,32}" minlength="3" maxlength="32" required autocomplete="username" autocapitalize="none" spellcheck="false" aria-describedby="username-hint" value="<%=Web.html(request.getParameter("username"))%>"></label>
            <small id="username-hint">3–32 ký tự, dùng chữ thường, số hoặc dấu gạch dưới.</small>
            <label>Email<input type="email" name="email" maxlength="254" required autocomplete="email" value="<%=Web.html(request.getParameter("email"))%>"></label>
            <label>Mật khẩu (tối thiểu 8 ký tự)<input type="password" name="password" minlength="8" maxlength="256" required autocomplete="new-password"></label>
            <label>Nhập lại mật khẩu<input type="password" name="confirmPassword" minlength="8" maxlength="256" required autocomplete="new-password"></label>
            <button class="button button-accent" type="submit">Tạo tài khoản</button>
        </form>
        <p>Đã có tài khoản? <a class="login-back" href="<%=navRoot%>/login?next=<%=Web.query(request.getParameter("next"))%>">Đăng nhập</a></p>
    </section>
</main>
<%@include file="footer.jspf"%>
</body></html>
