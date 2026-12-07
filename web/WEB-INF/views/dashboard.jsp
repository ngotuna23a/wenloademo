<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="model.DashboardDAO,java.text.NumberFormat,java.util.Locale,java.time.format.DateTimeFormatter,util.Web"%>
<% String root=request.getContextPath();
   DashboardDAO.Overview overview=(DashboardDAO.Overview)request.getAttribute("overview");
   DashboardDAO.Ledger ledger=(DashboardDAO.Ledger)request.getAttribute("ledger");
   NumberFormat money=NumberFormat.getCurrencyInstance(Locale.forLanguageTag("vi-VN"));
   DateTimeFormatter stamp=DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"); %>
<!DOCTYPE html><html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title><%=ledger==null ? "Tổng quan" : "Lịch sử tồn kho"%> · TUNA SHOP</title>
<link rel="stylesheet" href="<%=root%>/styles/shop.css"><link rel="stylesheet" href="<%=root%>/styles/management.css"></head>
<body><%@include file="header.jspf"%><main class="page-shell management-page"><%@include file="admin-nav.jspf"%>
<% if (overview!=null) { %>
<div class="management-title"><p class="eyebrow">QUẢN LÝ CỬA HÀNG</p><h1>Tổng quan</h1></div>
<div class="metric-grid">
    <a href="<%=root%>/admin/orders?status=PENDING" data-metric="pending" data-value="<%=overview.pending()%>"><span>Đơn chờ xác nhận</span><strong><%=overview.pending()%></strong><small>Xử lý đơn</small></a>
    <a href="<%=root%>/admin/orders?status=COMPLETED" data-metric="revenue" data-value="<%=overview.completedRevenue()%>"><span>Doanh thu đơn hoàn tất</span><strong><%=money.format(overview.completedRevenue())%></strong><small>Xem đơn hoàn tất</small></a>
    <a href="<%=root%>/admin/products?state=active&amp;stock=low" data-metric="low" data-value="<%=overview.lowStock()%>"><span>Hàng sắp hết (&lt; 10)</span><strong><%=overview.lowStock()%></strong><small>Kiểm tra tồn</small></a>
    <a href="<%=root%>/admin/products?state=active" data-metric="active" data-value="<%=overview.activeProducts()%>"><span>Sản phẩm đang bán</span><strong><%=overview.activeProducts()%></strong><small>Xem danh mục</small></a>
</div>
<section class="management-panel"><h2>Doanh thu theo ngày đặt trong 30 ngày gần nhất</h2><p class="muted">Chỉ tính đơn đã hoàn tất.</p>
<% if(overview.days().isEmpty()) { %><p class="dashboard-empty">Chưa có đơn hoàn tất trong khoảng này.</p>
<% } else { long maximum=1; for(DashboardDAO.Day day:overview.days()) maximum=Math.max(maximum,day.revenue()); %>
<ul class="revenue-chart"><% for(DashboardDAO.Day day:overview.days()) { %><li><time><%=day.date().format(DateTimeFormatter.ofPattern("dd/MM"))%></time><span class="revenue-track"><span style="width:<%=Math.max(1,Math.round(100.0*day.revenue()/maximum))%>%"></span></span><strong><%=money.format(day.revenue())%></strong></li><% } %></ul><% } %></section>
<section class="management-panel"><h2>Sản phẩm bán chạy</h2><p class="muted">Theo số lượng trong đơn hoàn tất.</p>
<% if(overview.bestSellers().isEmpty()) { %><p class="dashboard-empty">Chưa có dữ liệu bán hàng hoàn tất.</p><% } %>
<ul class="best-sellers"><% for(DashboardDAO.BestSeller item:overview.bestSellers()) { %><li><a href="<%=root%>/admin/products?id=<%=item.id()%>"><%=Web.html(item.name())%></a><span><%=item.quantity()%> sản phẩm</span><strong><%=money.format(item.revenue())%></strong></li><% } %></ul></section>
<% } else { %>
<div class="management-title"><h1>Lịch sử tồn kho</h1><p class="muted">Ghi nhận nhập hàng, điều chỉnh, đặt hàng và hoàn tồn.</p></div>
<form class="ledger-filter" method="get" data-auto-filter><label>Mã sản phẩm<input name="product" type="number" min="1" value="<%=request.getAttribute("productFilter")==null ? "" : request.getAttribute("productFilter")%>"></label><button class="button button-dark" data-filter-submit>Lọc lịch sử</button><a class="button" href="<%=root%>/admin/stock">Tất cả</a></form>
<p><%=ledger.total()%> thay đổi</p><ol class="ledger-list">
<% for(DashboardDAO.Movement row:ledger.rows()) { %><li><div><a href="<%=root%>/admin/products?id=<%=row.productId()%>"><strong><%=Web.html(row.product())%></strong></a><small>#<%=row.productId()%> · <%=stamp.format(row.createdAt().toLocalDateTime())%> · <%=Web.html(row.actor())%></small><p><%=Web.html(row.reason())%></p></div><strong class="<%=row.delta()>0 ? "stock-in" : "stock-out"%>"><%=row.delta()>0 ? "+" : ""%><%=row.delta()%></strong></li><% } %></ol>
<% if(ledger.rows().isEmpty()) { %><p class="dashboard-empty">Chưa có biến động tồn kho phù hợp.</p><% } %>
<nav class="ledger-pages" aria-label="Trang lịch sử"><% String query=request.getAttribute("productFilter")==null ? "" : "&product="+request.getAttribute("productFilter"); if(ledger.page()>1) { %><a class="button" href="?page=<%=ledger.page()-1%><%=query%>">Trước</a><% } %><span>Trang <%=ledger.page()%></span><% if(ledger.page()*20L<ledger.total()) { %><a class="button" href="?page=<%=ledger.page()+1%><%=query%>">Tiếp</a><% } %></nav>
<% } %></main><%@include file="footer.jspf"%></body></html>
