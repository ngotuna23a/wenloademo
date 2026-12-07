<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="model.Order,model.ProfileDAO,util.Access,util.Web,java.text.NumberFormat,java.util.Locale"%>
<%
    Order.Draft draft = (Order.Draft) request.getAttribute("draft");
    NumberFormat money = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
    String root = request.getContextPath();
    String recipient = request.getParameter("recipient");
    ProfileDAO.Profile profile = (ProfileDAO.Profile)request.getAttribute("deliveryProfile");
    if (recipient == null) recipient = profile != null && profile.recipient() != null && !profile.recipient().isBlank()
            ? profile.recipient() : Access.current(request).getName();
    String phone = request.getParameter("phone"), address = request.getParameter("address");
    if (phone == null && profile != null) phone = profile.phone();
    if (address == null && profile != null) address = profile.address();
%>
<!DOCTYPE html>
<html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Đặt hàng — TUNA SHOP</title><link rel="stylesheet" href="<%=root%>/styles/shop.css"><link rel="stylesheet" href="<%=root%>/styles/orders.css"></head>
<body><%@include file="header.jspf"%>
<main class="page-shell order-page">
    <nav class="breadcrumb"><a href="<%=root%>/<%=draft.buyNow() ? "products?id=" + draft.lines().get(0).id() : "products?action=cart"%>"><%=draft.buyNow() ? "← Quay lại sản phẩm" : "← Quay lại giỏ hàng"%></a></nav>
    <h1>Đặt hàng</h1>
    <% if (request.getAttribute("orderError") != null) { %>
    <p class="notice notice-error" role="alert"><%=Web.html((String) request.getAttribute("orderError"))%></p>
    <% } %>
    <form class="delivery-layout" method="post" action="<%=root%>/checkout">
        <input type="hidden" name="csrfToken" value="<%=Web.html(Access.csrf(session))%>">
        <input type="hidden" name="requestKey" value="<%=Web.html(draft.key())%>">
        <section class="order-panel">
            <h2>Thông tin nhận hàng</h2>
            <label for="recipient">Tên người nhận</label>
            <input id="recipient" name="recipient" autocomplete="name" required maxlength="100"
                   value="<%=Web.html(recipient)%>">
            <label for="phone">Số điện thoại</label>
            <input id="phone" name="phone" type="tel" autocomplete="tel" required maxlength="20" value="<%=Web.html(phone)%>">
            <label for="address">Địa chỉ nhận hàng</label>
            <textarea id="address" name="address" rows="3" autocomplete="street-address" required maxlength="350" placeholder="Số nhà, đường, phường/xã, tỉnh/thành"><%=Web.html(address)%></textarea>
        </section>
        <aside class="order-panel order-recap">
            <h2>Sản phẩm đã chọn</h2>
            <% for (Order.Line item : draft.lines()) { %>
            <div class="order-row"><span><%=Web.html(item.name())%><small>Số lượng <%=item.quantity()%></small></span><strong><%=money.format(item.subtotal())%></strong></div>
            <% } %>
            <div class="order-row"><span>Giao hàng</span><strong>Miễn phí</strong></div>
            <div class="order-row order-sum"><span>Tổng thanh toán</span><strong><%=money.format(draft.total())%></strong></div>
            <p>Thanh toán khi nhận hàng (COD)</p>
            <button class="button button-accent" type="submit">Xác nhận đặt hàng</button>
        </aside>
    </form>
</main><%@include file="footer.jspf"%></body></html>
