<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="model.Order,model.ProfileDAO,model.PaymentSettings,util.Access,util.Web,java.text.NumberFormat,java.util.Locale,java.time.LocalDate,java.time.format.DateTimeFormatter"%>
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
    PaymentSettings.Details bank = (PaymentSettings.Details)request.getAttribute("bankSettings");
    boolean bankSelected = "BANK_TRANSFER".equals(request.getParameter("paymentMethod"));
    DateTimeFormatter deliveryDate = DateTimeFormatter.ofPattern("dd/MM/yyyy");
%>
<!DOCTYPE html>
<html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Đặt hàng — TUNA SHOP</title><link rel="stylesheet" href="<%=root%>/styles/shop.css?v=savings-1"><link rel="stylesheet" href="<%=root%>/styles/orders.css?v=customer-images-1"><script src="<%=root%>/scripts/checkout.js" defer></script></head>
<body><%@include file="header.jspf"%>
<main class="page-shell order-page checkout-page">
    <nav class="breadcrumb"><a href="<%=root%>/<%=draft.buyNow() ? "products?id=" + draft.lines().get(0).id() : "products?action=cart"%>"><%=draft.buyNow() ? "Quay lại sản phẩm" : "Quay lại giỏ hàng"%></a></nav>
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
            <fieldset class="payment-options"><legend>Phương thức thanh toán</legend>
                <label class="payment-choice"><input type="radio" name="paymentMethod" value="COD" <%=bankSelected ? "" : "checked"%> required><span><strong>Thanh toán khi nhận hàng</strong><small>Thanh toán cho đơn vị giao hàng khi nhận sản phẩm.</small></span></label>
                <label class="payment-choice"><input type="radio" name="paymentMethod" value="BANK_TRANSFER" <%=bankSelected ? "checked" : ""%> <%=bank != null && bank.configured() ? "" : "disabled"%>><span><strong>Chuyển khoản ngân hàng</strong><small>Thanh toán trong <%=request.getAttribute("paymentHours")%> giờ. Đơn tự hủy khi quá hạn chưa được xác nhận thanh toán.</small></span></label>
            </fieldset>
            <% if (bank != null && bank.configured()) { %><div class="bank-checkout" data-bank-instructions <%=bankSelected ? "" : "hidden"%>>
                <h3>Thông tin chuyển khoản mẫu</h3>
                <dl class="bank-details checkout-bank-details"><div><dt>Ngân hàng</dt><dd><%=Web.html(bank.bankName())%></dd></div><div><dt>Số tài khoản</dt><dd><%=Web.html(bank.accountNumber())%></dd></div><div><dt>Chủ tài khoản</dt><dd><%=Web.html(bank.accountHolder())%></dd></div></dl>
                <p>Mã đơn và nội dung chuyển khoản được hiển thị sau khi đặt hàng.</p>
            </div><% } %>
        </section>
        <aside class="order-panel order-recap">
            <h2>Sản phẩm đã chọn</h2>
            <% for (Order.Line item : draft.lines()) { %>
            <div class="order-row order-product-row"><img class="order-product-image" src="<%=root%>/<%=Web.image(((java.util.Map<Integer,String>)request.getAttribute("orderImages")).get(item.id()))%>" alt="" width="56" height="56" onerror="this.onerror=null;this.src='<%=root%>/images/placeholder.svg';"><span><%=Web.html(item.name())%><small>Số lượng <%=item.quantity()%></small></span><strong><%=money.format(item.subtotal())%></strong></div>
            <% } %>
            <div class="order-row"><span>Tổng giá gốc</span><strong data-checkout-original><%=money.format(draft.originalTotal())%></strong></div>
            <div class="order-row order-savings"><span>Tiết kiệm</span><strong data-checkout-savings><%=money.format(draft.savings())%></strong></div>
            <div class="order-row"><span>Giao hàng</span><strong>Miễn phí</strong></div>
            <div class="order-row order-sum"><span>Tổng thanh toán</span><strong><%=money.format(draft.total())%></strong></div>
            <div class="delivery-estimate checkout-estimate"><strong>Dự kiến nhận hàng</strong><span><%=deliveryDate.format((LocalDate)request.getAttribute("estimatedFrom"))%> – <%=deliveryDate.format((LocalDate)request.getAttribute("estimatedTo"))%></span><small>Khoảng 3–5 ngày từ khi đặt hàng.</small></div>
            <button class="button button-accent" type="submit">Xác nhận đặt hàng</button>
        </aside>
    </form>
</main><%@include file="footer.jspf"%></body></html>
