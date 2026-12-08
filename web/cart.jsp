<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="model.Product,java.util.List,java.text.NumberFormat,java.util.Locale,util.Web"%>
<%
    if (request.getAttribute("cart") == null) {
        response.sendRedirect(request.getContextPath() + "/products?action=cart");
        return;
    }
    List<Product> cart = (List<Product>) request.getAttribute("cart");
    NumberFormat money = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
    long total = 0, originalTotal = 0, cartUnits = 0;
    for (Product item : cart) {
        cartUnits += item.getQuantity();
        total += (long) item.getPrice() * item.getQuantity();
        originalTotal += (long) item.getOriginalPrice() * item.getQuantity();
    }
    String csrf = Web.html((String) request.getAttribute("csrfToken"));
%>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Giỏ hàng — TUNA SHOP</title>
    <link rel="stylesheet" href="styles/shop.css?v=customer-counts-1">
    <script src="scripts/shop.js?v=customer-counts-1" defer></script>
</head>
<body>
<%@include file="WEB-INF/views/header.jspf"%>
<main class="page-shell cart-page">
    <div class="section-heading"><div><p class="eyebrow">LỰA CHỌN CỦA BẠN</p><h1>Giỏ hàng</h1></div><p class="result-count"><%=cart.size()%> loại · <%=cartUnits%> sản phẩm</p></div>
    <% if (request.getAttribute("cartError") != null) { %><p class="notice notice-error" role="alert"><%=Web.html((String)request.getAttribute("cartError"))%></p><% } %>
    <% if (request.getAttribute("reorderNotice") != null) { %><p class="notice notice-success" role="status"><%=Web.html((String)request.getAttribute("reorderNotice"))%></p><% } %>
    <% if (cart.isEmpty()) { %>
    <section class="empty-state"><span class="empty-symbol" aria-hidden="true">♫</span><h2>Giỏ hàng đang chờ chất âm của bạn.</h2><p>Khám phá loa và tai nghe để tìm lựa chọn phù hợp.</p><a class="button button-accent" href="products">Khám phá sản phẩm</a></section>
    <% } else { %>
    <div id="cart-feedback" class="notice notice-error" role="alert" hidden></div>
    <form id="checkout-form" class="cart-layout" method="POST" action="products">
        <input type="hidden" name="csrfToken" value="<%=csrf%>">
        <input type="hidden" name="action" value="checkout">
        <section class="cart-items" aria-label="Sản phẩm trong giỏ"><div class="cart-select-all"><label><input type="checkbox" id="select-all" checked> Chọn tất cả (<%=cart.size()%>)</label></div>
            <% for (Product item : cart) { long subtotal = (long) item.getPrice() * item.getQuantity(); %>
            <article class="cart-item-wrapper" data-item-id="<%=item.getId()%>" data-price="<%=item.getPrice()%>" data-original-price="<%=item.getOriginalPrice()%>">
                <div class="cart-selection"><label class="sr-only" for="select-<%=item.getId()%>">Chọn <%=Web.html(item.getName())%></label><input id="select-<%=item.getId()%>" type="checkbox" name="selected_items" value="<%=item.getId()%>" checked></div>
                <a class="cart-product-image" href="products?id=<%=item.getId()%>" tabindex="-1" aria-hidden="true"><img src="<%=Web.image(item.getImageUrl())%>" alt="" width="120" height="120" onerror="this.onerror=null;this.src='images/placeholder.svg';"></a>
                <div class="cart-product-copy"><p class="eyebrow"><%=Web.html(item.getBrand())%></p><h2><a href="products?id=<%=item.getId()%>"><%=Web.html(item.getName())%></a></h2><% if (item.getDiscountPercent() > 0) { %><div class="promotion-line"><del><%=money.format(item.getOriginalPrice())%></del><span class="discount-badge">−<%=item.getDiscountPercent()%>%</span></div><% } %><p class="cart-unit-price"><%=money.format(item.getPrice())%> / sản phẩm</p></div>
                <div class="cart-row-actions"><span class="cart-column-label">Số lượng</span><div class="quantity-control"><button type="button" class="qty-btn" data-cart-step="-1" aria-label="Giảm số lượng <%=Web.html(item.getName())%>">−</button><input type="number" name="quantity_<%=item.getId()%>" id="qty-input-<%=item.getId()%>" value="<%=item.getQuantity()%>" min="1" max="<%=Math.min(Product.MAX_QUANTITY, item.getStock())%>" readonly aria-label="Số lượng <%=Web.html(item.getName())%>"><button type="button" class="qty-btn" data-cart-step="1" aria-label="Tăng số lượng <%=Web.html(item.getName())%>">+</button></div><small data-cart-stock>Chỉ còn <%=item.getStock()%> sản phẩm</small></div>
                <div class="cart-line-total"><span class="cart-column-label">Thành tiền</span><p class="cart-subtotal" id="subtotal-value-<%=item.getId()%>"><%=money.format(subtotal)%></p></div>
                <button type="submit" form="remove-<%=item.getId()%>" class="delete-button" aria-label="Xóa <%=Web.html(item.getName())%> khỏi giỏ hàng">Xóa</button>
            </article>
            <% } %>
        </section>
        <aside class="order-summary"><h2>Tóm tắt giỏ hàng</h2><div class="summary-row"><span>Sản phẩm đã chọn</span><strong id="selected-count"><%=cart.size()%> loại · <%=cartUnits%> sản phẩm</strong></div><div class="summary-row summary-original"><span>Tổng giá gốc</span><strong id="original-amount"><%=money.format(originalTotal)%></strong></div><div class="summary-row summary-savings"><span>Tiết kiệm</span><strong id="saved-amount"><%=money.format(originalTotal - total)%></strong></div><div class="summary-total"><span>Tổng thanh toán</span><strong id="total-amount"><%=money.format(total)%></strong></div><button type="submit" class="button button-accent checkout-button">Đặt hàng</button><a class="text-link" href="products">Tiếp tục mua sắm</a></aside>
    </form>
    <% for (Product item : cart) { %><form method="POST" action="products" id="remove-<%=item.getId()%>"><input type="hidden" name="csrfToken" value="<%=csrf%>"><input type="hidden" name="action" value="remove"><input type="hidden" name="id" value="<%=item.getId()%>"></form><% } %>
    <% } %>
</main>
<%@include file="WEB-INF/views/footer.jspf"%>
</body>
</html>
