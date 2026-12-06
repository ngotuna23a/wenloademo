<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="model.Product,java.text.NumberFormat,java.util.Locale,util.Web"%>
<%
    Product product = (Product) request.getAttribute("product");
    if (product == null) {
        response.sendRedirect(request.getContextPath() + "/products");
        return;
    }
    NumberFormat money = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
    String catalogReturn = (String) request.getAttribute("catalogReturn");
    if (catalogReturn == null) catalogReturn = "products";
    boolean added = Integer.valueOf(product.getId()).equals(request.getAttribute("addedProductId"));
%>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><%=Web.html(product.getName())%> — TUNA SHOP</title>
    <link rel="stylesheet" href="styles/shop.css">
    <script src="scripts/shop.js" defer></script>
</head>
<body>
<%@include file="WEB-INF/views/header.jspf"%>
<main class="page-shell detail-page">
    <nav class="breadcrumb" aria-label="Đường dẫn"><a href="<%=Web.html(catalogReturn)%>">← Quay lại sản phẩm</a><span aria-hidden="true">/</span><span><%=Web.html(product.getBrand())%></span></nav>
    <% if (added) { %><div class="notice notice-success" role="status"><div><strong>Đã thêm vào giỏ hàng</strong><p><%=Web.html(product.getName())%> đã sẵn sàng trong giỏ của bạn.</p></div><a class="button button-dark" href="products?action=cart">Xem giỏ hàng →</a></div><% } %>
    <section class="detail-grid">
        <div class="detail-media"><img src="<%=Web.image(product.getImageUrl())%>" alt="<%=Web.html(product.getName())%>" fetchpriority="high" width="700" height="700" onerror="this.onerror=null;this.src='images/placeholder.svg';"></div>
        <div class="detail-copy"><p class="eyebrow"><%=Web.html(product.getBrand())%> · <%=Web.html(product.getCategory())%></p><h1><%=Web.html(product.getName())%></h1><p class="detail-description"><%=Web.html(product.getDescription())%></p><p class="detail-price"><%=money.format(product.getPrice())%></p><p class="price-note">Giá tham khảo cho bản demo.</p>
            <form class="purchase-form" action="products" method="POST">
                <input type="hidden" name="csrfToken" value="<%=Web.html((String) request.getAttribute("csrfToken"))%>">
                <input type="hidden" name="id" value="<%=product.getId()%>">
                <input type="hidden" name="return_to" value="<%=Web.html(catalogReturn)%>">
                <label class="field-label" for="detail-quantity">Số lượng</label><div class="purchase-actions"><div class="quantity-control"><button type="button" data-detail-step="-1" aria-label="Giảm số lượng">−</button><input id="detail-quantity" name="quantity" type="number" min="1" max="<%=Product.MAX_QUANTITY%>" value="1" required inputmode="numeric"><button type="button" data-detail-step="1" aria-label="Tăng số lượng">+</button></div><button class="button button-accent add-to-cart-btn" type="submit">Thêm vào giỏ <span aria-hidden="true">↗</span></button></div>
            </form>
            <div class="detail-specs"><h2>Điểm nổi bật</h2><ul><% for (String highlight : product.getHighlights()) { %><li><%=Web.html(highlight)%></li><% } %></ul><% if (product.getSourceUrl() != null && !product.getSourceUrl().isEmpty()) { %><a class="source-link" href="<%=Web.html(product.getSourceUrl())%>" target="_blank" rel="noopener noreferrer">Thông tin từ nhà sản xuất ↗</a><% } %></div>
            <a class="text-link" href="<%=Web.html(catalogReturn)%>">Tiếp tục chọn sản phẩm</a>
        </div>
    </section>
</main>
<%@include file="WEB-INF/views/footer.jspf"%>
</body>
</html>