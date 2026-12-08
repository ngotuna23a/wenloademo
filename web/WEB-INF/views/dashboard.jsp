<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="model.DashboardDAO,java.text.NumberFormat,java.util.Locale,java.time.format.DateTimeFormatter,util.Web"%>
<% String root=request.getContextPath();
   DashboardDAO.Overview overview=(DashboardDAO.Overview)request.getAttribute("overview");
   DashboardDAO.Ledger ledger=(DashboardDAO.Ledger)request.getAttribute("ledger");
   NumberFormat money=NumberFormat.getCurrencyInstance(Locale.forLanguageTag("vi-VN"));
   DateTimeFormatter stamp=DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"); %>
<!DOCTYPE html><html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title><%=ledger==null ? "Tổng quan" : "Lịch sử tồn kho"%> · TUNA SHOP</title>
<link rel="stylesheet" href="<%=root%>/styles/shop.css"><link rel="stylesheet" href="<%=root%>/styles/management.css?v=manager-5"></head>
<body><%@include file="header.jspf"%><main class="page-shell management-page"><%@include file="admin-nav.jspf"%>
<% if (overview!=null) { %>
<div class="management-title"><p class="eyebrow">QUẢN LÝ CỬA HÀNG</p><h1>Tổng quan</h1></div>
<div class="metric-grid">
    <a href="<%=root%>/admin/orders?status=PENDING" data-metric="pending" data-value="<%=overview.pending()%>"><span>Đơn cần xử lý</span><strong data-work-count="pending"><%=overview.pending()%></strong><small>Chờ xác nhận, trả hàng, hoàn tiền hoặc nhận hàng trả</small></a>
    <a href="<%=root%>/admin/orders?status=COMPLETED" data-metric="revenue" data-value="<%=overview.completedRevenue()%>"><span>Doanh thu lũy kế</span><strong><%=money.format(overview.completedRevenue())%></strong><small>Xem đơn hoàn tất</small></a>
    <section class="stock-metric" data-metric="low" data-value="<%=overview.lowStock()%>"><span>Tồn kho cần chú ý</span><div class="stock-numbers"><a href="<%=root%>/admin/products?state=active&amp;stock=low"><small>Sắp hết (1–9)</small><strong><%=overview.lowStock()%></strong></a><a href="<%=root%>/admin/products?state=active&amp;stock=empty"><small>Hết hàng</small><strong><%=overview.emptyStock()%></strong></a></div><small>Bấm số lượng để kiểm tra tồn</small></section>
    <a href="<%=root%>/admin/products?state=active" data-metric="active" data-value="<%=overview.activeProducts()%>"><span>Sản phẩm đang bán</span><strong><%=overview.activeProducts()%></strong><small>Xem danh mục</small></a>
</div>
<nav data-work-summary="<%=root%>/admin/dashboard?summary=1" class="work-queues" aria-label="Đơn cần xử lý">
    <a href="<%=root%>/admin/orders?work=new"><span>Đơn chờ xác nhận</span><strong data-work-count="new" data-count="<%=overview.newOrders()%>"><%=overview.newOrders()%></strong></a>
    <a href="<%=root%>/admin/orders?work=returns"><span>Yêu cầu trả hàng</span><strong data-work-count="returns" data-count="<%=overview.returns()%>"><%=overview.returns()%></strong></a>
    <a href="<%=root%>/admin/orders?work=refunds"><span>Chờ hoàn tiền</span><strong data-work-count="refunds" data-count="<%=overview.refunds()%>"><%=overview.refunds()%></strong></a>
    <a href="<%=root%>/admin/orders?work=receiving"><span>Chờ nhận hàng trả</span><strong data-work-count="receiving" data-count="<%=overview.receiving()%>"><%=overview.receiving()%></strong></a>
</nav><p data-work-feedback class="muted" role="status"></p><script src="<%=root%>/scripts/manager-dashboard.js?v=serverless-1" defer></script>
<section class="management-panel"><h2>Doanh thu theo ngày đặt trong 7 ngày gần nhất</h2><p class="muted">Chỉ tính đơn đã hoàn tất.</p>
<% if(overview.days().isEmpty()) { %><p class="dashboard-empty">Chưa có đơn hoàn tất trong khoảng này.</p>
<% } else { long maximum=1; for(DashboardDAO.Day day:overview.days()) maximum=Math.max(maximum,day.revenue()); %>
<ul class="revenue-chart"><% for(DashboardDAO.Day day:overview.days()) { %><li><time><%=day.date().format(DateTimeFormatter.ofPattern("dd/MM"))%></time><span class="revenue-track"><span style="width:<%=Math.round(100.0*day.revenue()/maximum)%>%"></span></span><strong><%=money.format(day.revenue())%></strong></li><% } %></ul><% } %></section>
<section class="management-panel"><h2>Sản phẩm bán chạy</h2><p class="muted">Theo số lượng trong đơn hoàn tất.</p>
<% if(overview.bestSellers().isEmpty()) { %><p class="dashboard-empty">Chưa có dữ liệu bán hàng hoàn tất.</p><% } %>
<ul class="best-sellers"><% for(DashboardDAO.BestSeller item:overview.bestSellers()) { %><li><a href="<%=root%>/admin/products?id=<%=item.id()%>"><%=Web.html(item.name())%></a><span><%=item.quantity()%> sản phẩm</span><strong><%=money.format(item.revenue())%></strong></li><% } %></ul></section>
<% } else { %>
<div class="management-title"><h1>Lịch sử tồn kho</h1><p class="muted">Ghi nhận nhập hàng, điều chỉnh, đặt hàng và hoàn tồn.</p></div>
<form class="ledger-filter" method="get" data-auto-filter>
<label>Tên hoặc mã sản phẩm<input name="q" type="search" maxlength="255" value="<%=Web.html(request.getParameter("q"))%>"></label>
<% if(request.getAttribute("productFilter")!=null) { %><input type="hidden" name="product" value="<%=request.getAttribute("productFilter")%>"><% } %>
<label>Từ ngày<input name="from" type="date" min="2026-01-01" max="<%=model.Order.today()%>" value="<%=Web.html(request.getParameter("from"))%>"></label>
<label>Đến ngày<input name="to" type="date" min="2026-01-01" max="<%=model.Order.today()%>" value="<%=Web.html(request.getParameter("to"))%>"></label>
<button class="button button-dark" data-filter-submit>Lọc lịch sử</button><a class="button" href="<%=root%>/admin/stock">Xóa bộ lọc</a></form>
<p><%=ledger.total()%> thay đổi</p><ol class="ledger-list">
<% for(DashboardDAO.Movement row:ledger.rows()) { %><li><div><a href="<%=root%>/admin/products?id=<%=row.productId()%>&amp;back=<%=Web.query("ledger="+Web.query(Web.managerBack(request.getQueryString())))%>"><strong><%=Web.html(row.product())%></strong></a><small>#<%=row.productId()%> · <%=stamp.format(row.createdAt().toLocalDateTime())%> · <%=Web.html(row.actor())%></small><p><%=Web.html(row.reason())%></p><% if(row.orderId()!=null) { %><a class="button button-secondary" href="<%=root%>/admin/orders?id=<%=row.orderId()%>&amp;back=<%=Web.query("ledger="+Web.query(Web.managerBack(request.getQueryString())))%>">Xem đơn TS-<%=row.orderId()%></a><% } %></div><strong class="<%=row.delta()>0 ? "stock-in" : "stock-out"%>"><%=row.delta()>0 ? "+" : ""%><%=row.delta()%></strong></li><% } %></ol>
<% if(ledger.rows().isEmpty()) { %><p class="dashboard-empty">Chưa có biến động tồn kho phù hợp.</p><% } %>
<nav class="ledger-pages" aria-label="Trang lịch sử"><% String query=(request.getAttribute("productFilter")==null ? "" : "&product="+request.getAttribute("productFilter")) + "&q="+Web.query(request.getParameter("q"))+"&from="+Web.query(request.getParameter("from"))+"&to="+Web.query(request.getParameter("to")); if(ledger.page()>1) { %><a class="button" href="?page=<%=ledger.page()-1%><%=Web.html(query)%>">Trước</a><% } %><span>Trang <%=ledger.page()%></span><% if(ledger.page()*20L<ledger.total()) { %><a class="button" href="?page=<%=ledger.page()+1%><%=Web.html(query)%>">Tiếp</a><% } %></nav>
<% } %></main><%@include file="footer.jspf"%></body></html>
