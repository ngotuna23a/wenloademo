<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="model.Order,model.PaymentSettings,model.ReturnDAO,util.Access,util.Web,java.util.List,java.text.NumberFormat,java.util.Locale,java.time.format.DateTimeFormatter"%>
<%
    String root = request.getContextPath();
    boolean adminView = Access.current(request).isAdmin();
    String ordersUrl = root + (adminView ? "/admin/orders" : "/orders");
    List<Order> orders = (List<Order>) request.getAttribute("orders");
    Order order = (Order) request.getAttribute("order");
    String title = order == null ? (adminView ? "Quản lý đơn hàng" : "Đơn của tôi") : "Đơn hàng " + order.code();
    NumberFormat money = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
    DateTimeFormatter date = DateTimeFormatter.ofPattern("HH:mm · dd/MM/yyyy");
    DateTimeFormatter deliveryDate = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    PaymentSettings.Details bank = (PaymentSettings.Details) request.getAttribute("bankSettings");
    ReturnDAO.Request returnRequest = (ReturnDAO.Request) request.getAttribute("returnRequest");
    java.util.Map<Long,ReturnDAO.Request> returnRequests = (java.util.Map<Long,ReturnDAO.Request>)request.getAttribute("returnRequests");
    Order.Page resultsPage = (Order.Page) request.getAttribute("page");
    String stateFilter = request.getParameter("status");
    String query = "status=" + Web.query(stateFilter) + "&from=" + Web.query(request.getParameter("from"))
            + "&to=" + Web.query(request.getParameter("to")) + "&phone=" + Web.query(request.getParameter("phone"))
            + (Boolean.TRUE.equals(request.getAttribute("returnPending")) ? "&return_pending=1" : "");
%>
<!DOCTYPE html>
<html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title><%=title%> — TUNA SHOP</title><link rel="stylesheet" href="<%=root%>/styles/shop.css"><link rel="stylesheet" href="<%=root%>/styles/orders.css?v=fulfillment-1"></head>
<body><%@include file="header.jspf"%>
<main class="page-shell order-page orders-page<%=adminView ? " manager-orders" : " customer-orders"%>">
    <% if (adminView) { %><%@include file="admin-nav.jspf"%><% } %>
    <% if (order != null) { %><nav class="breadcrumb"><a class="button button-secondary" href="<%=ordersUrl%>">Danh sách đơn hàng</a></nav><% } %>
    <h1><%=title%></h1>
    <% if (request.getAttribute("orderNotice") != null) { %><p role="status" class="notice notice-success"><%=Web.html((String)request.getAttribute("orderNotice"))%></p><% } %>
    <% if (request.getAttribute("orderError") != null) { %><p role="alert" class="notice notice-error"><%=Web.html((String) request.getAttribute("orderError"))%></p><% } %>
    <% if (order == null) { %>
        <% if (adminView) { %><form class="order-search" method="get" action="<%=ordersUrl%>"><label for="order-code">Tìm theo mã đơn</label><div><input id="order-code" name="id" placeholder="Ví dụ TS-125" required><button class="button button-dark">Tìm đơn</button></div></form><% } %>
        <form class="order-filters" method="get" action="<%=ordersUrl%>" data-auto-filter>
            <label>Trạng thái<select name="status"><option value="">Tất cả</option>
                <% for (Order.Status option : Order.Status.values()) { %><option value="<%=option%>" <%=option.name().equals(stateFilter) ? "selected" : ""%>><%=option.label%></option><% } %>
            </select></label>
            <label>Từ ngày<input type="date" name="from" min="<%=Order.MIN_FILTER_DATE%>" max="<%=Order.today()%>" value="<%=Web.html(request.getParameter("from"))%>"></label>
            <label>Đến ngày<input type="date" name="to" min="<%=Order.MIN_FILTER_DATE%>" max="<%=Order.today()%>" value="<%=Web.html(request.getParameter("to"))%>"></label>
            <% if (adminView) { %><label>Điện thoại<input type="tel" name="phone" maxlength="20" value="<%=Web.html(request.getParameter("phone"))%>"></label><% } %>
            <% if (adminView) { %><label class="return-filter"><input type="checkbox" name="return_pending" value="1" <%=Boolean.TRUE.equals(request.getAttribute("returnPending")) ? "checked" : ""%>> Chờ duyệt trả hàng</label><% } %>
            <button type="submit" class="button button-dark" data-filter-submit>Lọc đơn</button><a class="order-reset" href="<%=ordersUrl%>">Xóa bộ lọc</a>
        </form>
        <% if (orders.isEmpty() && request.getAttribute("orderError") == null) { %>
        <section class="empty-state"><h2><%=request.getQueryString() != null ? "Không tìm thấy đơn phù hợp" : adminView ? "Chưa có đơn hàng" : "Bạn chưa có đơn hàng"%></h2>
            <% if (!adminView) { %><a href="<%=root%>/products" class="button button-accent">Chọn sản phẩm</a><% } %></section>
        <% } else { %><div class="order-list">
            <% for (Order row : orders) { ReturnDAO.Request rowReturn = returnRequests == null ? null : returnRequests.get(row.id()); %>
            <a class="order-list-row" href="<%=ordersUrl%>?id=<%=row.id()%>">
                <div class="order-reference"><strong><%=row.code()%></strong><small><%=date.format(row.createdAt().toLocalDateTime())%></small></div>
                <div class="order-recipient"><small>Người nhận</small><span><%=Web.html(row.recipient())%></span></div>
                <div class="order-progress"><span class="order-status" data-status="<%=row.status()%>"><%=row.status().label%></span><% if (rowReturn != null) { %><span class="return-badge" data-return="<%=rowReturn.status()%>"><%=rowReturn.status().label%></span><% } %></div>
                <div class="order-total"><small>Tổng thanh toán</small><strong><%=money.format(row.total())%></strong></div>
                <span class="order-open">Xem chi tiết</span>
            </a>
            <% } %>
        </div><% } %>
        <% if (resultsPage != null && (resultsPage.number() > 1 || resultsPage.hasNext())) { %>
        <nav aria-label="Phân trang đơn hàng" class="order-pagination">
            <% if (resultsPage.number() > 1) { %><a class="button" href="<%=ordersUrl%>?<%=Web.html(query)%>&amp;page=<%=resultsPage.number()-1%>">Trang trước</a><% } %>
            <span>Trang <%=resultsPage.number()%></span>
            <% if (resultsPage.hasNext()) { %><a class="button" href="<%=ordersUrl%>?<%=Web.html(query)%>&amp;page=<%=resultsPage.number()+1%>">Trang sau</a><% } %>
        </nav><% } %>
    <% } else { %>
    <p class="order-meta"><span class="order-status" data-status="<%=order.status()%>"><%=order.status().label%></span> <time><%=date.format(order.createdAt().toLocalDateTime())%></time></p>
    <% if (order.status() != Order.Status.CANCELLED) { %><div class="delivery-estimate"><strong><%=order.receivedAt() != null ? "Đã nhận hàng" : order.status() == Order.Status.COMPLETED ? "Đã hoàn tất giao hàng" : "Dự kiến nhận hàng"%></strong><span><%=order.receivedAt() != null ? date.format(order.receivedAt().toLocalDateTime()) : order.status() == Order.Status.COMPLETED ? "Thời điểm nhận hàng đang được đối chiếu." : deliveryDate.format(order.estimatedFrom()) + " – " + deliveryDate.format(order.estimatedTo())%></span></div><% } %>
    <div class="delivery-layout">
        <section class="order-panel"><h2>Sản phẩm đã đặt</h2>
        <% for (Order.Line line : order.items()) { %>
            <div class="order-row"><span><%=Web.html(line.name())%><small><%=money.format(line.price())%> × <%=line.quantity()%></small></span><strong><%=money.format(line.subtotal())%></strong></div>
        <% } %>
            <div class="order-row order-sum"><span>Tổng thanh toán</span><strong><%=money.format(order.total())%></strong></div>
        </section>
        <aside class="order-panel"><h2>Thông tin nhận hàng</h2><strong><%=Web.html(order.recipient())%></strong><p><%=Web.html(order.phone())%></p><p><%=Web.html(order.address())%></p>
        <div class="order-payment"><h3>Thanh toán</h3><p><%=order.paymentMethod().label%></p><span class="payment-state" data-payment="<%=order.paymentStatus()%>"><%=order.paymentStatus().label%></span>
        <% if (order.paymentMethod() == Order.PaymentMethod.BANK_TRANSFER && order.paymentStatus() == Order.PaymentStatus.UNPAID && order.status() != Order.Status.CANCELLED && bank != null && bank.configured()) { %>
            <dl class="bank-details"><div><dt>Ngân hàng</dt><dd><%=Web.html(bank.bankName())%></dd></div><div><dt>Số tài khoản</dt><dd><%=Web.html(bank.accountNumber())%></dd></div><div><dt>Chủ tài khoản</dt><dd><%=Web.html(bank.accountHolder())%></dd></div><div><dt>Nội dung</dt><dd><%=order.code()%></dd></div><div><dt>Số tiền</dt><dd><%=money.format(order.total())%></dd></div></dl>
            <p class="payment-demo">Thông tin chuyển khoản mẫu do cửa hàng cung cấp.</p>
            <% if (adminView) { %><form action="<%=ordersUrl%>" method="post" class="payment-confirm"><input type="hidden" name="csrfToken" value="<%=Web.html(Access.csrf(session))%>"><input type="hidden" name="id" value="<%=order.id()%>"><button class="button button-accent" name="action" value="payment">Xác nhận đã nhận chuyển khoản</button></form><% } %>
        <% } %></div>
        <% if (adminView && !order.status().next().isEmpty()) { %>
            <form class="order-state-form" action="<%=ordersUrl%>" method="post">
                <input type="hidden" name="csrfToken" value="<%=Web.html(Access.csrf(session))%>">
                <input type="hidden" name="id" value="<%=order.id()%>">
                <label for="next-status">Trạng thái tiếp theo</label>
                <select id="next-status" name="status"><% for (Order.Status next : order.status().next()) { %><option value="<%=next.name()%>"><%=next.label%></option><% } %></select>
                <label for="state-note">Ghi chú cho khách (tùy chọn)</label><textarea id="state-note" name="note" rows="2" maxlength="255"></textarea>
                <button class="button button-dark" type="submit">Cập nhật đơn hàng</button>
            </form>
        <% } %>
        </aside>
    </div>
    <section class="order-panel order-timeline"><h2>Lịch sử đơn hàng</h2>
        <ol><% for (Order.Event event : (List<Order.Event>)request.getAttribute("events")) { %>
            <li><strong><%=event.status().label%></strong> · <time><%=date.format(event.time().toLocalDateTime())%></time>
                <small><%="ADMIN".equals(event.role()) ? "Quản lý" : "CUSTOMER".equals(event.role()) ? "Khách hàng" : "Hệ thống"%><%=event.actor() != null ? " · " + Web.html(event.actor()) : ""%></small>
                <% if (!event.note().isEmpty()) { %><p><%=Web.html(event.note())%></p><% } %>
            </li>
        <% } %></ol>
    </section>
    <% if (request.getAttribute("returnError") != null) { %><p class="notice notice-error" role="alert" data-return-error><%=Web.html((String)request.getAttribute("returnError"))%></p><% } %>
    <% if (returnRequest != null) { %>
    <section class="order-panel return-panel"><div class="return-heading"><h2>Yêu cầu trả hàng</h2><span class="order-status"><%=returnRequest.status().label%></span></div>
        <p class="return-time">Gửi lúc <%=date.format(returnRequest.requestedAt().toLocalDateTime())%></p>
        <h3>Lý do của khách hàng</h3><p class="return-message"><%=Web.html(returnRequest.reason())%></p>
        <% if (returnRequest.response() != null && !returnRequest.response().isBlank()) { %><h3>Phản hồi của cửa hàng</h3><p class="return-message"><%=Web.html(returnRequest.response())%></p><% } %>
        <% if (adminView && returnRequest.status() == ReturnDAO.Status.REQUESTED) { %>
        <form action="<%=root%>/admin/returns" method="post" class="return-review"><input type="hidden" name="csrfToken" value="<%=Web.html(Access.csrf(session))%>"><input type="hidden" name="id" value="<%=order.id()%>">
            <label>Phản hồi cho khách<textarea name="response" rows="3" maxlength="1000" required placeholder="Nêu hướng dẫn trả hàng hoặc lý do từ chối"><%=Web.html((String)request.getAttribute("returnReason"))%></textarea></label>
            <div class="return-review-actions"><button class="button button-accent" name="action" value="approve">Chấp nhận trả hàng</button><button class="button button-danger" name="action" value="reject">Từ chối yêu cầu</button></div>
        </form><% } %>
    </section>
    <% } else if (!adminView && Boolean.TRUE.equals(request.getAttribute("returnEligible"))) { %>
    <section class="order-panel return-panel"><h2>Trả hàng trong 7 ngày</h2><p>Gửi lý do để cửa hàng xem xét và phản hồi yêu cầu trả hàng.</p><p>Có thể gửi yêu cầu đến <%=date.format(order.receivedAt().toLocalDateTime().plusDays(7))%>.</p>
        <form action="<%=root%>/returns" method="post" class="return-request"><input type="hidden" name="csrfToken" value="<%=Web.html(Access.csrf(session))%>"><input type="hidden" name="id" value="<%=order.id()%>">
            <label>Lý do trả hàng<textarea name="reason" rows="4" maxlength="1000" required placeholder="Mô tả vấn đề của sản phẩm và lý do bạn muốn trả hàng"><%=Web.html((String)request.getAttribute("returnReason"))%></textarea></label>
            <button class="button button-accent" name="action" value="request">Gửi yêu cầu trả hàng</button>
        </form>
    </section><% } else if (!adminView && order.status() == Order.Status.COMPLETED) { %><section class="order-panel return-panel"><h2>Hỗ trợ sau nhận hàng</h2><p><%=order.receivedAt() == null ? "Vui lòng liên hệ chăm sóc khách hàng để đối chiếu thời điểm nhận hàng và hỗ trợ trả hàng." : "Thời hạn gửi yêu cầu trả hàng 7 ngày đã kết thúc vào " + date.format(order.receivedAt().toLocalDateTime().plusDays(7)) + "."%></p></section><% } %>
    <% if (!adminView) { %><section class="order-actions" aria-label="Thao tác đơn hàng">
        <% if (order.status() == Order.Status.SHIPPING) { %><form action="<%=ordersUrl%>" method="post"><input type="hidden" name="id" value="<%=order.id()%>"><input type="hidden" name="csrfToken" value="<%=Web.html(Access.csrf(session))%>"><button class="button button-accent" name="action" value="receive">Đã nhận được hàng</button></form><% } %>
        <form action="<%=ordersUrl%>" method="post">
            <input type="hidden" name="id" value="<%=order.id()%>"><input type="hidden" name="csrfToken" value="<%=Web.html(Access.csrf(session))%>">
            <button class="button button-dark" name="action" value="reorder">Mua lại sản phẩm</button>
        </form>
        <% if (order.status() == Order.Status.PENDING) { %><details class="order-cancel"><summary>Hủy đơn hàng</summary><form action="<%=ordersUrl%>" method="post">
            <input type="hidden" name="id" value="<%=order.id()%>"><input type="hidden" name="csrfToken" value="<%=Web.html(Access.csrf(session))%>">
            <label>Lý do hủy (tùy chọn)<input name="note" maxlength="255"></label>
            <button class="button button-dark" name="action" value="cancel">Xác nhận hủy đơn</button>
        </form></details><% } %>
    </section><% } %>
    <% } %>
</main><%@include file="footer.jspf"%></body></html>
