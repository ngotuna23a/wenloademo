<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="model.Order,util.Access,util.Web,java.util.List,java.text.NumberFormat,java.util.Locale,java.time.format.DateTimeFormatter"%>
<%
    String root = request.getContextPath();
    boolean adminView = Access.current(request).isAdmin();
    String ordersUrl = root + (adminView ? "/admin/orders" : "/orders");
    List<Order> orders = (List<Order>) request.getAttribute("orders");
    Order order = (Order) request.getAttribute("order");
    String title = order == null ? (adminView ? "Quản lý đơn hàng" : "Đơn của tôi") : "Đơn hàng " + order.code();
    NumberFormat money = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
    DateTimeFormatter date = DateTimeFormatter.ofPattern("HH:mm · dd/MM/yyyy");
    Order.Page resultsPage = (Order.Page) request.getAttribute("page");
    String stateFilter = request.getParameter("status");
    String query = "status=" + Web.query(stateFilter) + "&from=" + Web.query(request.getParameter("from"))
            + "&to=" + Web.query(request.getParameter("to")) + "&phone=" + Web.query(request.getParameter("phone"));
%>
<!DOCTYPE html>
<html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title><%=title%> — TUNA SHOP</title><link rel="stylesheet" href="<%=root%>/styles/shop.css"><link rel="stylesheet" href="<%=root%>/styles/orders.css"></head>
<body><%@include file="header.jspf"%>
<main class="page-shell order-page<%=adminView ? " manager-orders" : ""%>">
    <% if (adminView) { %><%@include file="admin-nav.jspf"%><% } %>
    <nav class="breadcrumb"><% if (order != null) { %><a href="<%=ordersUrl%>">← Danh sách đơn hàng</a>
        <% } else if (adminView) { %><a href="<%=root%>/admin">← Quản lý cửa hàng</a>
        <% } else { %><a href="<%=root%>/products">← Tiếp tục mua sắm</a><% } %></nav>
    <h1><%=title%></h1>
    <% if (request.getAttribute("orderNotice") != null) { %><p role="status" class="notice notice-success"><%=Web.html((String)request.getAttribute("orderNotice"))%></p><% } %>
    <% if (request.getAttribute("orderError") != null) { %><p role="alert" class="notice notice-error"><%=Web.html((String) request.getAttribute("orderError"))%></p><% } %>
    <% if (order == null) { %>
        <% if (adminView) { %><form class="order-search" method="get" action="<%=ordersUrl%>"><label for="order-code">Tìm theo mã đơn</label><div><input id="order-code" name="id" placeholder="Ví dụ TS-125" required><button class="button button-dark">Tìm đơn</button></div></form><% } %>
        <form class="order-filters" method="get" action="<%=ordersUrl%>">
            <label>Trạng thái<select name="status"><option value="">Tất cả</option>
                <% for (Order.Status option : Order.Status.values()) { %><option value="<%=option%>" <%=option.name().equals(stateFilter) ? "selected" : ""%>><%=option.label%></option><% } %>
            </select></label>
            <label>Từ ngày<input type="date" name="from" value="<%=Web.html(request.getParameter("from"))%>"></label>
            <label>Đến ngày<input type="date" name="to" value="<%=Web.html(request.getParameter("to"))%>"></label>
            <% if (adminView) { %><label>Điện thoại<input type="tel" name="phone" maxlength="20" value="<%=Web.html(request.getParameter("phone"))%>"></label><% } %>
            <button type="submit" class="button button-dark">Lọc đơn</button><a href="<%=ordersUrl%>">Xóa bộ lọc</a>
        </form>
        <% if (orders.isEmpty() && request.getAttribute("orderError") == null) { %>
        <section class="empty-state"><h2><%=request.getQueryString() != null ? "Không tìm thấy đơn phù hợp" : adminView ? "Chưa có đơn hàng" : "Bạn chưa có đơn hàng"%></h2>
            <% if (!adminView) { %><a href="<%=root%>/products" class="button button-accent">Chọn sản phẩm</a><% } %></section>
        <% } else { %><div class="order-list">
            <% for (Order row : orders) { %>
            <a class="order-list-row" href="<%=ordersUrl%>?id=<%=row.id()%>">
                <div><strong><%=row.code()%></strong><small><%=date.format(row.createdAt().toLocalDateTime())%></small></div>
                <span><%=Web.html(row.recipient())%></span><span class="order-status" data-status="<%=row.status()%>"><%=row.status().label%></span><strong><%=money.format(row.total())%></strong>
                <span aria-hidden="true">→</span>
            </a>
            <% } %>
        </div><% } %>
        <% if (resultsPage != null && (resultsPage.number() > 1 || resultsPage.hasNext())) { %>
        <nav aria-label="Phân trang đơn hàng" class="order-pagination">
            <% if (resultsPage.number() > 1) { %><a class="button" href="<%=ordersUrl%>?<%=Web.html(query)%>&amp;page=<%=resultsPage.number()-1%>">← Trang trước</a><% } %>
            <span>Trang <%=resultsPage.number()%></span>
            <% if (resultsPage.hasNext()) { %><a class="button" href="<%=ordersUrl%>?<%=Web.html(query)%>&amp;page=<%=resultsPage.number()+1%>">Trang sau →</a><% } %>
        </nav><% } %>
    <% } else { %>
    <p class="order-meta"><span class="order-status" data-status="<%=order.status()%>"><%=order.status().label%></span> <time><%=date.format(order.createdAt().toLocalDateTime())%></time></p>
    <div class="delivery-layout">
        <section class="order-panel"><h2>Sản phẩm đã đặt</h2>
        <% for (Order.Line line : order.items()) { %>
            <div class="order-row"><span><%=Web.html(line.name())%><small><%=money.format(line.price())%> × <%=line.quantity()%></small></span><strong><%=money.format(line.subtotal())%></strong></div>
        <% } %>
            <div class="order-row order-sum"><span>Tổng thanh toán</span><strong><%=money.format(order.total())%></strong></div>
        </section>
        <aside class="order-panel"><h2>Thông tin nhận hàng</h2><strong><%=Web.html(order.recipient())%></strong><p><%=Web.html(order.phone())%></p><p><%=Web.html(order.address())%></p><p>Thanh toán khi nhận hàng (COD)</p>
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
    <% if (!adminView) { %><section class="order-actions" aria-label="Thao tác đơn hàng">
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
