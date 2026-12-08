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
    java.util.Map<Long,model.OrderDAO.Preview> previews=(java.util.Map<Long,model.OrderDAO.Preview>)request.getAttribute("orderPreviews");
    Order.Page resultsPage = (Order.Page) request.getAttribute("page");
    String stateFilter = request.getParameter("status");
    String query = "status=" + Web.query(stateFilter) + "&from=" + Web.query(request.getParameter("from"))
            + "&to=" + Web.query(request.getParameter("to")) + "&phone=" + Web.query(request.getParameter("phone"))
            + (Boolean.TRUE.equals(request.getAttribute("returnPending")) ? "&return_pending=1" : "")
            + "&work=" + Web.query((String)request.getAttribute("work"));
%>
<!DOCTYPE html>
<html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title><%=title%> — TUNA SHOP</title><link rel="stylesheet" href="<%=root%>/styles/shop.css"><link rel="stylesheet" href="<%=root%>/styles/orders.css?v=customer-images-1"></head>
<body><%@include file="header.jspf"%>
<main class="page-shell order-page orders-page<%=adminView ? " manager-orders" : " customer-orders"%>">
    <% if (adminView) { %><%@include file="admin-nav.jspf"%><% } %>
    <% String stockBack=Web.stockBack(request.getParameter("back")); if (order != null) { %><nav class="breadcrumb"><a class="button button-secondary" href="<%=stockBack == null ? ordersUrl+"?"+Web.html(Web.managerBack(request.getParameter("back"))) : request.getContextPath()+"/admin/stock?"+Web.html(stockBack)%>"><%=stockBack == null ? "Danh sách đơn hàng" : "Quay lại lịch sử tồn kho"%></a></nav><% } %>
    <h1><%=title%></h1>
    <% if (request.getAttribute("orderNotice") != null) { %><p role="status" class="notice notice-success"><%=Web.html((String)request.getAttribute("orderNotice"))%></p><% } %>
    <% if (request.getAttribute("orderError") != null) { %><p role="alert" class="notice notice-error"><%=Web.html((String) request.getAttribute("orderError"))%></p><% } %>
    <% if (order == null) { %>
        <% if (adminView) { %><form class="order-search" method="get" action="<%=ordersUrl%>"><label for="order-code">Tìm theo mã đơn</label><div><input id="order-code" name="id" value="<%=Web.html(request.getParameter("id"))%>" placeholder="Ví dụ TS-125" required><button class="button button-dark">Tìm đơn</button></div></form><% } %>
        <form class="order-filters" method="get" action="<%=ordersUrl%>" data-auto-filter>
            <% if(adminView) { %><label>Công việc<select name="work">
            <% String[] workValues={"","new","returns","refunds","receiving","unpaid"}; String[] workLabels={"Tất cả","Chờ xác nhận","Duyệt trả hàng","Chờ hoàn tiền","Chờ nhận hàng trả","Chờ chuyển khoản"}; for(int wi=0;wi<workValues.length;wi++) { %><option value="<%=workValues[wi]%>" <%=workValues[wi].equals(request.getAttribute("work")) ? "selected" : ""%>><%=workLabels[wi]%></option><% } %></select></label><% } %>
            <label>Trạng thái<select name="status"><option value="">Tất cả</option>
                <% for (Order.Status option : Order.Status.values()) { %><option value="<%=option%>" <%=option.name().equals(stateFilter) ? "selected" : ""%>><%=adminView && option == Order.Status.PENDING ? "Cần xử lý" : option.label%></option><% } %>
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
            <a class="order-list-row" href="<%=ordersUrl%>?id=<%=row.id()%>&amp;back=<%=Web.query(Web.managerBack(request.getQueryString()))%>">
                <div class="order-reference"><strong><%=row.code()%></strong><small><%=date.format(row.createdAt().toLocalDateTime())%></small></div>
                <% model.OrderDAO.Preview preview=previews==null ? null : previews.get(row.id()); if(preview!=null) { %><div class="order-recipient order-preview"><img src="<%=root%>/<%=Web.image(preview.image())%>" alt="" width="64" height="64" onerror="this.onerror=null;this.src='<%=root%>/images/placeholder.svg';"><div><strong><%=Web.html(preview.name())%></strong><% if (preview.kinds() > 1) { %><small>và <%=preview.kinds()-1%> loại sản phẩm khác</small><% } %><small><%=preview.kinds()%> loại · <%=preview.quantity()%> sản phẩm</small><span>Người nhận <%=Web.html(row.recipient())%></span></div></div><% } else { %><div class="order-recipient"><small>Người nhận</small><span><%=Web.html(row.recipient())%></span></div><% } %>
                <div class="order-progress"><span class="order-status" data-status="<%=row.status()%>"><%=row.status().label%></span><% if (rowReturn != null && rowReturn.status() != ReturnDAO.Status.APPROVED) { %><span class="return-badge" data-return="<%=rowReturn.status()%>"><%=rowReturn.status().label%></span><% } %></div>
                <div class="order-total"><small>Tổng thanh toán</small><strong><%=money.format(row.total())%></strong><% if(row.paymentStatus() == Order.PaymentStatus.REFUND_PENDING || row.paymentStatus() == Order.PaymentStatus.REFUNDED) { %><span class="payment-state" data-payment="<%=row.paymentStatus()%>"><%=row.paymentStatus().label%></span><% } %><% if(row.paymentMethod()==Order.PaymentMethod.BANK_TRANSFER && row.paymentStatus()==Order.PaymentStatus.UNPAID && (row.status()==Order.Status.PENDING || row.status()==Order.Status.CONFIRMED)) { %><span class="payment-waiting"><strong>Chờ chuyển khoản</strong><% if(row.paymentDueAt()!=null) { %><small>Hạn <%=date.format(row.paymentDueAt().toLocalDateTime())%></small><% } %></span><% } %></div>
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
    <% if (returnRequest != null && returnRequest.status() != ReturnDAO.Status.APPROVED) { %><p class="order-return-note"><span class="return-badge" data-return="<%=returnRequest.status()%>"><%=returnRequest.status().label%></span></p><% } %>
    <% if (order.status() != Order.Status.CANCELLED) { %><div class="delivery-estimate"><strong><%=order.receivedAt() != null ? "Đã nhận hàng" : order.status() == Order.Status.COMPLETED ? "Đã hoàn tất giao hàng" : "Dự kiến nhận hàng"%></strong><span><%=order.receivedAt() != null ? date.format(order.receivedAt().toLocalDateTime()) : order.status() == Order.Status.COMPLETED ? "Thời điểm nhận hàng đang được đối chiếu." : deliveryDate.format(order.estimatedFrom()) + " – " + deliveryDate.format(order.estimatedTo())%></span></div><% } %>
    <div class="delivery-layout">
        <section class="order-panel"><h2>Sản phẩm đã đặt</h2>
        <% for (Order.Line line : order.items()) { %>
            <div class="order-row order-product-row"><img class="order-product-image" src="<%=root%>/<%=Web.image(((java.util.Map<Integer,String>)request.getAttribute("orderImages")).get(line.id()))%>" alt="" width="56" height="56" onerror="this.onerror=null;this.src='<%=root%>/images/placeholder.svg';"><span><%=Web.html(line.name())%><small><%=money.format(line.price())%> × <%=line.quantity()%></small></span><strong><%=money.format(line.subtotal())%></strong></div>
        <% } %>
            <% if (order.hasOriginalPrices()) { %>
            <div class="order-row"><span>Tổng giá gốc</span><strong><%=money.format(order.originalTotal())%></strong></div>
            <div class="order-row order-savings"><span>Đã tiết kiệm</span><strong><%=money.format(order.savings())%></strong></div>
            <% } %>
            <div class="order-row order-sum"><span>Tổng thanh toán</span><strong><%=money.format(order.total())%></strong></div>
        </section>
        <aside class="order-panel"><h2>Thông tin nhận hàng</h2><strong><%=Web.html(order.recipient())%></strong><p><%=Web.html(order.phone())%></p><p><%=Web.html(order.address())%></p>
        <div class="order-payment"><h3>Thanh toán</h3><p><%=order.paymentMethod().label%></p><span class="payment-state" data-payment="<%=order.paymentStatus()%>"><%=order.paymentStatus().label%></span>
        <% if (order.paymentMethod() == Order.PaymentMethod.BANK_TRANSFER && order.paymentStatus() == Order.PaymentStatus.UNPAID && order.status() != Order.Status.CANCELLED && bank != null && bank.configured()) { %>
            <% if (order.paymentDueAt() != null) { %><p class="payment-deadline"><strong>Hạn thanh toán</strong><span><%=date.format(order.paymentDueAt().toLocalDateTime())%></span><small>Đơn sẽ tự hủy nếu quá hạn và chưa được xác nhận thanh toán.</small></p><% } %>
            <dl class="bank-details"><div><dt>Ngân hàng</dt><dd><%=Web.html(bank.bankName())%></dd></div><div><dt>Số tài khoản</dt><dd><%=Web.html(bank.accountNumber())%></dd></div><div><dt>Chủ tài khoản</dt><dd><%=Web.html(bank.accountHolder())%></dd></div><div><dt>Nội dung</dt><dd><%=order.code()%></dd></div><div><dt>Số tiền</dt><dd><%=money.format(order.total())%></dd></div></dl>
            <p class="payment-demo">Thông tin chuyển khoản mẫu do cửa hàng cung cấp.</p>
            <% if (adminView) { %><form action="<%=ordersUrl%>" method="post" class="payment-confirm"><input type="hidden" name="back" value="<%=Web.html(Web.managerBack(request.getParameter("back")))%>"><input type="hidden" name="csrfToken" value="<%=Web.html(Access.csrf(session))%>"><input type="hidden" name="id" value="<%=order.id()%>"><button class="button button-accent" name="action" value="payment">Xác nhận đã nhận chuyển khoản</button></form><% } %>
        <% } %>
        <% model.OrderDAO.Refund refund = (model.OrderDAO.Refund)request.getAttribute("refundConfirmation"); if (refund != null) { %>
            <div class="refund-receipt"><h3>Xác nhận hoàn tiền</h3><p><%=date.format(refund.time().toLocalDateTime())%></p><p>Người xác nhận · <%=Web.html(refund.actor())%></p><p><%=Web.html(refund.note())%></p></div>
        <% } %>
        <% if (adminView && order.status() == Order.Status.CANCELLED && order.paymentStatus() == Order.PaymentStatus.REFUND_PENDING) { %>
            <form class="order-state-form" action="<%=ordersUrl%>" method="post"><input type="hidden" name="back" value="<%=Web.html(Web.managerBack(request.getParameter("back")))%>">
                <input type="hidden" name="csrfToken" value="<%=Web.html(Access.csrf(session))%>"><input type="hidden" name="id" value="<%=order.id()%>">
                <label for="refund-note">Ghi chú hoặc mã giao dịch hoàn tiền</label><textarea id="refund-note" name="note" maxlength="255" required rows="3"></textarea>
                <p class="muted">Xác nhận sau khi đã hoàn <%=money.format(order.total())%> cho khách hàng.</p>
                <button class="button button-accent" name="action" value="refund">Xác nhận đã hoàn tiền</button>
            </form>
        <% } %></div>
        <% if (adminView && order.status() != Order.Status.CANCELLED && order.status() != Order.Status.COMPLETED && order.status() != Order.Status.RETURNED) {
            Order.Status advance = order.status() == Order.Status.PENDING ? Order.Status.CONFIRMED : order.status() == Order.Status.CONFIRMED ? Order.Status.SHIPPING : Order.Status.COMPLETED;
            boolean blocked = order.paymentMethod() == Order.PaymentMethod.BANK_TRANSFER && order.paymentStatus() != Order.PaymentStatus.PAID && advance != Order.Status.CONFIRMED;
        %>
            <form class="order-state-form" action="<%=ordersUrl%>" method="post"><input type="hidden" name="back" value="<%=Web.html(Web.managerBack(request.getParameter("back")))%>">
                <input type="hidden" name="csrfToken" value="<%=Web.html(Access.csrf(session))%>">
                <input type="hidden" name="id" value="<%=order.id()%>">
                <input type="hidden" name="status" value="<%=advance%>">
                <label for="state-note">Ghi chú cho khách (tùy chọn)</label><textarea id="state-note" name="note" rows="2" maxlength="255"></textarea>
                <% if(blocked) { %><p class="notice notice-error">Xác nhận đã nhận chuyển khoản trước khi giao hàng.</p><% } %>
                <button class="button button-dark" type="submit" <%=blocked ? "disabled" : ""%>><%=advance == Order.Status.CONFIRMED ? "Xác nhận đơn hàng" : advance == Order.Status.SHIPPING ? "Giao hàng" : "Hoàn tất đơn hàng"%></button>
            </form>
        <% } %>
        <% if (adminView && order.status().next().contains(Order.Status.CANCELLED)) { %>
            <details class="order-cancel manager-cancel"><summary class="button button-danger">Hủy đơn hàng</summary>
                <form action="<%=ordersUrl%>" method="post"><input type="hidden" name="back" value="<%=Web.html(Web.managerBack(request.getParameter("back")))%>">
                    <input type="hidden" name="csrfToken" value="<%=Web.html(Access.csrf(session))%>">
                    <input type="hidden" name="id" value="<%=order.id()%>">
                    <input type="hidden" name="status" value="CANCELLED">
                    <p class="muted"><%=order.paymentStatus() == Order.PaymentStatus.PAID ? "Đơn đã thanh toán sẽ chuyển sang chờ hoàn tiền sau khi hủy." : "Có thể hủy đơn khi khách chưa thanh toán hoặc không còn nhu cầu."%></p>
                    <label for="cancel-note">Lý do hủy (tùy chọn)</label>
                    <textarea id="cancel-note" name="note" rows="2" maxlength="255" placeholder="Ví dụ: Khách chưa thanh toán"></textarea>
                    <button class="button button-danger" type="submit">Xác nhận hủy đơn</button>
                </form>
            </details>
        <% } %>
        </aside>
    </div>
    <% if(adminView && returnRequest!=null && returnRequest.status()==ReturnDAO.Status.APPROVED) {
        model.ReturnReceivingDAO.Receipt receipt=(model.ReturnReceivingDAO.Receipt)request.getAttribute("returnReceipt"); %>
    <section class="order-panel return-receiving"><h2>Nhận hàng trả</h2>
    <% if(receipt==null) { %><p>Đơn được duyệt trước khi có chức năng nhận hàng trả. Kiểm tra lịch sử tồn kho trước khi điều chỉnh thủ công.</p>
    <% } else if(receipt.receivedAt()!=null) { %><p>Đã nhận lúc <%=date.format(receipt.receivedAt().toLocalDateTime())%> · <%=Web.html(receipt.actor())%></p>
    <ul><% for(Order.Line line:order.items()) { model.ReturnReceivingDAO.Item ri=receipt.items().get(line.id()); if(ri!=null) { %><li><%=Web.html(line.name())%> · Đã trả <%=ri.quantity()%> · Nhập kho <%=ri.restocked()%></li><% } } %></ul><p><%=Web.html(receipt.note())%></p>
    <% } else { %><p>Xác nhận khi đã nhận đủ hàng trả. Nhập số lượng còn bán được cho từng sản phẩm.</p>
    <form action="<%=root%>/admin/returns" method="post" class="return-review"><input type="hidden" name="action" value="receive"><input type="hidden" name="id" value="<%=order.id()%>"><input type="hidden" name="csrfToken" value="<%=Web.html(Access.csrf(session))%>"><input type="hidden" name="back" value="<%=Web.html(Web.managerBack(request.getParameter("back")))%>">
    <% for(Order.Line line:order.items()) { model.ReturnReceivingDAO.Item ri=receipt.items().get(line.id()); if(ri!=null) { %><label><%=Web.html(line.name())%> · Số đã trả <%=ri.quantity()%><small>Số lượng nhập lại kho</small><input type="number" name="restock_<%=line.id()%>" min="0" max="<%=ri.quantity()%>" value="0" required aria-label="Số lượng nhập kho <%=Web.html(line.name())%>"></label><% } } %>
    <label>Ghi chú kiểm tra hàng<textarea name="note" rows="3" maxlength="1000" placeholder="Ghi lý do nếu có hàng hỏng hoặc không nhập kho"></textarea></label><button class="button button-accent" type="submit">Đã nhận hàng trả</button></form>
    <% } %></section><% } %>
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
        <form action="<%=root%>/admin/returns" method="post" class="return-review"><input type="hidden" name="back" value="<%=Web.html(Web.managerBack(request.getParameter("back")))%>"><input type="hidden" name="csrfToken" value="<%=Web.html(Access.csrf(session))%>"><input type="hidden" name="id" value="<%=order.id()%>">
            <label>Phản hồi cho khách<textarea name="response" rows="3" maxlength="1000" required placeholder="Nêu hướng dẫn trả hàng hoặc lý do từ chối"><%=Web.html((String)request.getAttribute("returnReason"))%></textarea></label>
            <p class="muted">Xác nhận đồng nghĩa chấp thuận trả hàng và hoàn tiền toàn bộ đơn.</p>
            <div class="return-review-actions"><button class="button button-accent" name="action" value="approve">Xác nhận trả hàng/hoàn tiền</button><button class="button button-danger" name="action" value="reject">Từ chối yêu cầu</button></div>
        </form><% } %>
    </section>
    <% } else if (!adminView && Boolean.TRUE.equals(request.getAttribute("returnEligible"))) { %>
    <section class="order-panel return-panel"><h2>Trả hàng trong 7 ngày</h2><p>Gửi lý do để cửa hàng xem xét và phản hồi yêu cầu trả hàng.</p><p>Có thể gửi yêu cầu đến <%=date.format(order.receivedAt().toLocalDateTime().plusDays(7))%>.</p>
        <form action="<%=root%>/returns" method="post" class="return-request"><input type="hidden" name="back" value="<%=Web.html(Web.managerBack(request.getParameter("back")))%>"><input type="hidden" name="csrfToken" value="<%=Web.html(Access.csrf(session))%>"><input type="hidden" name="id" value="<%=order.id()%>">
            <label>Lý do trả hàng<textarea name="reason" rows="4" maxlength="1000" required placeholder="Mô tả vấn đề của sản phẩm và lý do bạn muốn trả hàng"><%=Web.html((String)request.getAttribute("returnReason"))%></textarea></label>
            <button class="button button-accent" name="action" value="request">Gửi yêu cầu trả hàng</button>
        </form>
    </section><% } else if (!adminView && order.status() == Order.Status.COMPLETED) { %><section class="order-panel return-panel"><h2>Hỗ trợ sau nhận hàng</h2><p><%=order.receivedAt() == null ? "Vui lòng liên hệ chăm sóc khách hàng để đối chiếu thời điểm nhận hàng và hỗ trợ trả hàng." : "Thời hạn gửi yêu cầu trả hàng 7 ngày đã kết thúc vào " + date.format(order.receivedAt().toLocalDateTime().plusDays(7)) + "."%></p></section><% } %>
    <% if (!adminView) { %><section class="order-actions" aria-label="Thao tác đơn hàng">
        <% if (order.status() == Order.Status.SHIPPING) { %><form action="<%=ordersUrl%>" method="post"><input type="hidden" name="back" value="<%=Web.html(Web.managerBack(request.getParameter("back")))%>"><input type="hidden" name="id" value="<%=order.id()%>"><input type="hidden" name="csrfToken" value="<%=Web.html(Access.csrf(session))%>"><button class="button button-accent" name="action" value="receive">Đã nhận được hàng</button></form><% } %>
        <form action="<%=ordersUrl%>" method="post"><input type="hidden" name="back" value="<%=Web.html(Web.managerBack(request.getParameter("back")))%>">
            <input type="hidden" name="id" value="<%=order.id()%>"><input type="hidden" name="csrfToken" value="<%=Web.html(Access.csrf(session))%>">
            <button class="button button-dark" name="action" value="reorder">Mua lại sản phẩm</button>
        </form>
        <% if (order.status() == Order.Status.PENDING) { %><details class="order-cancel"><summary>Hủy đơn hàng</summary><form action="<%=ordersUrl%>" method="post"><input type="hidden" name="back" value="<%=Web.html(Web.managerBack(request.getParameter("back")))%>">
            <input type="hidden" name="id" value="<%=order.id()%>"><input type="hidden" name="csrfToken" value="<%=Web.html(Access.csrf(session))%>">
            <label>Lý do hủy (tùy chọn)<input name="note" maxlength="255"></label>
            <button class="button button-dark" name="action" value="cancel">Xác nhận hủy đơn</button>
        </form></details><% } %>
    </section><% } %>
    <% } %>
</main><%@include file="footer.jspf"%></body></html>
