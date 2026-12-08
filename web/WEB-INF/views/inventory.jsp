<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="model.InventoryDAO,model.Product,java.util.List,java.util.Locale,java.text.NumberFormat,util.Web"%>
<% List<InventoryDAO.Entry> inventory = (List<InventoryDAO.Entry>) request.getAttribute("inventory");
   String root = request.getContextPath();
   int inventoryPage = (Integer)request.getAttribute("inventoryPage");
   String listQuery = Web.managerBack(request.getQueryString());
   NumberFormat money = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("vi-VN")); %>
<!DOCTYPE html><html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Sản phẩm · Quản lý TUNA SHOP</title><link rel="stylesheet" href="<%=root%>/styles/shop.css"><link rel="stylesheet" href="<%=root%>/styles/inventory.css"></head><body>
<%@include file="header.jspf"%>
<main class="page-shell inventory">
    <%@include file="admin-nav.jspf"%>
    <p class="eyebrow">QUẢN LÝ CỬA HÀNG</p>
    <div class="inventory-heading"><h1>Sản phẩm</h1><a class="button button-accent" href="<%=root%>/admin/products?action=new">Thêm sản phẩm</a></div>
    <form class="stock-filter" action="<%=root%>/admin/products" method="get" data-auto-filter>
        <label>Tìm sản phẩm<input name="q" type="search" placeholder="Tên, thương hiệu hoặc danh mục" maxlength="255" value="<%=Web.html(request.getParameter("q"))%>"></label>
        <label>Trạng thái<select name="state"><option value="">Tất cả</option><option value="active" <%="active".equals(request.getParameter("state")) ? "selected" : ""%>>Đang bán</option><option value="inactive" <%="inactive".equals(request.getParameter("state")) ? "selected" : ""%>>Ngừng bán</option></select></label>
        <label>Tồn kho<select name="stock"><option value="">Tất cả</option><option value="low" <%="low".equals(request.getParameter("stock")) ? "selected" : ""%>>Sắp hết (1–9)</option><option value="empty" <%="empty".equals(request.getParameter("stock")) ? "selected" : ""%>>Hết hàng</option></select></label>
        <label>Sắp xếp<select name="sort"><option value="">Tên sản phẩm</option><option value="stock" <%="stock".equals(request.getParameter("sort")) ? "selected" : ""%>>Tồn kho thấp nhất</option></select></label>
        <button class="button button-dark" type="submit" data-filter-submit>Tìm kiếm</button>
        <a class="text-link" href="<%=root%>/admin/products">Xóa bộ lọc</a>
    </form>
    <p class="inventory-count">Trang <%=inventoryPage%> · <%=inventory.size()%> sản phẩm</p>
    <% if (inventory.isEmpty()) { %><p>Không tìm thấy sản phẩm phù hợp.</p><% } %>
    <ul class="inventory-list">
    <% for (InventoryDAO.Entry row : inventory) { Product item = row.product(); %>
        <li><a href="<%=root%>/admin/products?id=<%=item.getId()%>&amp;back=<%=Web.query(listQuery)%>">
            <img src="<%=root%>/<%=Web.image(item.getImageUrl())%>" alt="" width="68" height="68" loading="lazy">
            <span class="inventory-product"><small><%=Web.html(item.getBrand())%></small><strong><%=Web.html(item.getName())%></strong></span>
            <span><%=money.format(item.getPrice())%><% if (item.getDiscountPercent() > 0) { %><small class="inventory-promotion">−<%=item.getDiscountPercent()%>%</small><% } %></span><span>Tồn <strong><%=item.getStock()%></strong></span>
            <span class="availability <%=row.active() ? "" : "inactive"%>"><%=row.active() ? "Đang bán" : "Ngừng bán"%></span>
            <span class="edit-link">Chỉnh sửa</span>
        </a></li>
    <% } %></ul>
<nav class="ledger-pages" aria-label="Phân trang sản phẩm">
<% String paging = "q="+Web.query(request.getParameter("q"))+"&state="+Web.query(request.getParameter("state"))+"&stock="+Web.query(request.getParameter("stock"))+"&sort="+Web.query(request.getParameter("sort")); if(inventoryPage>1) { %><a class="button" href="?<%=Web.html(paging)%>&amp;page=<%=inventoryPage-1%>">Trang trước</a><% } %>
<span>Trang <%=inventoryPage%></span><% if(Boolean.TRUE.equals(request.getAttribute("inventoryMore"))) { %><a class="button" href="?<%=Web.html(paging)%>&amp;page=<%=inventoryPage+1%>">Trang sau</a><% } %></nav>
</main><%@include file="footer.jspf"%></body></html>
