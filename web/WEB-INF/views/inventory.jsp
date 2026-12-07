<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="model.InventoryDAO,model.Product,java.util.List,java.util.Locale,java.text.NumberFormat,util.Web"%>
<% List<InventoryDAO.Entry> inventory = (List<InventoryDAO.Entry>) request.getAttribute("inventory");
   String root = request.getContextPath();
   NumberFormat money = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("vi-VN")); %>
<!DOCTYPE html><html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Sản phẩm · Quản lý TUNA SHOP</title><link rel="stylesheet" href="<%=root%>/styles/shop.css"><link rel="stylesheet" href="<%=root%>/styles/inventory.css"></head><body>
<%@include file="header.jspf"%>
<main class="page-shell inventory">
    <p class="eyebrow">QUẢN LÝ CỬA HÀNG</p>
    <div class="inventory-heading"><h1>Sản phẩm</h1><a class="button button-dark" href="<%=root%>/admin/orders">Quản lý đơn hàng →</a></div>
    <p class="inventory-count"><%=inventory.size()%> sản phẩm trong danh mục</p>
    <ul class="inventory-list">
    <% for (InventoryDAO.Entry row : inventory) { Product item = row.product(); %>
        <li><a href="<%=root%>/admin/products?id=<%=item.getId()%>">
            <img src="<%=root%>/<%=Web.image(item.getImageUrl())%>" alt="" width="68" height="68" loading="lazy">
            <span class="inventory-product"><small><%=Web.html(item.getBrand())%></small><strong><%=Web.html(item.getName())%></strong></span>
            <span><%=money.format(item.getPrice())%></span><span>Tồn <strong><%=item.getStock()%></strong></span>
            <span class="availability <%=row.active() ? "" : "inactive"%>"><%=row.active() ? "Đang bán" : "Ngừng bán"%></span>
            <span class="edit-link">Chỉnh sửa →</span>
        </a></li>
    <% } %></ul>
</main><%@include file="footer.jspf"%></body></html>
