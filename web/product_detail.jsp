<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="model.Product,java.text.NumberFormat,java.util.Locale,util.Web"%>
<%
    Product product = (Product) request.getAttribute("product");
    if (product == null) {
        response.sendRedirect(request.getContextPath() + "/products");
        return;
    }
    NumberFormat money = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
    NumberFormat units = NumberFormat.getIntegerInstance(new Locale("vi", "VN"));
    String catalogReturn = (String) request.getAttribute("catalogReturn");
    if (catalogReturn == null) catalogReturn = "products";
    boolean added = Integer.valueOf(product.getId()).equals(request.getAttribute("addedProductId"));
    String[] gallery = product.getGallery();
    java.util.Map<String, String> specs = product.getSpecifications();
    boolean available = product.getStock() > 0;
%>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><%=Web.html(product.getName())%> — TUNA SHOP</title>
    <link rel="stylesheet" href="styles/shop.css?v=refinement-1">
    <link rel="stylesheet" href="styles/gallery.css">
    <script src="scripts/shop.js?v=promotions-1" defer></script>
    <script src="scripts/gallery.js" defer></script>
</head>
<body>
<%@include file="WEB-INF/views/header.jspf"%>
<main class="page-shell detail-page">
    <nav class="breadcrumb" aria-label="Đường dẫn"><a href="<%=Web.html(catalogReturn)%>">Quay lại sản phẩm</a><span aria-hidden="true">/</span><span><%=Web.html(product.getCategory())%></span><span aria-hidden="true">/</span><span><%=Web.html(product.getName())%></span></nav>
    <div class="cart-toast" role="status" aria-live="polite" <%=added ? "data-show-toast" : "hidden"%>>Đã thêm vào giỏ hàng</div>
    <p class="purchase-feedback" role="alert" hidden></p>
    <section class="detail-grid">
        <div class="product-gallery" data-gallery>
            <a class="detail-media gallery-zoom" href="<%=Web.image(gallery[0])%>" aria-label="Phóng to ảnh sản phẩm">
                <img src="<%=Web.image(gallery[0])%>" alt="<%=Web.html(product.getName())%>" fetchpriority="high" width="700" height="700" onerror="this.onerror=null;this.src='images/placeholder.svg';">
                <span class="zoom-label" aria-hidden="true">Phóng to</span>
            </a>
            <% if (gallery.length > 1) { %>
            <div class="gallery-strip" aria-label="Ảnh sản phẩm">
                <% for (int i = 0; i < gallery.length; i++) { %>
                <a data-gallery-thumb href="<%=Web.image(gallery[i])%>" aria-label="Xem ảnh <%=i + 1%> của <%=Web.html(product.getName())%>" <%=i == 0 ? "aria-current=\"true\"" : ""%>>
                    <img src="<%=Web.image(gallery[i])%>" alt="" width="66" height="66" loading="lazy">
                </a>
                <% } %>
            </div>
            <% } %>
            <dialog class="gallery-dialog" aria-label="Ảnh sản phẩm phóng to">
                <form method="dialog"><button class="button button-dark" aria-label="Đóng ảnh phóng to">Đóng ×</button></form>
                <img alt="<%=Web.html(product.getName())%>" width="900" height="760">
                <div class="gallery-controls">
                    <% if (gallery.length > 1) { %><button type="button" data-previous aria-label="Ảnh trước">Trước</button><% } %>
                    <span data-gallery-count aria-live="polite"></span>
                    <% if (gallery.length > 1) { %><button type="button" data-next aria-label="Ảnh tiếp theo">Sau</button><% } %>
                </div>
            </dialog>
        </div>
        <div class="detail-copy"><div class="detail-brandline"><p class="eyebrow"><%=Web.html(product.getBrand())%></p><span class="detail-category"><%=Web.html(product.getCategory())%></span></div><h1><%=Web.html(product.getName())%></h1><p class="detail-description"><%=Web.html(product.getSummary())%></p>
            <div class="detail-price-block">
                <% if (product.getDiscountPercent() > 0) { %><div class="promotion-line"><del aria-label="Giá gốc"><%=money.format(product.getOriginalPrice())%></del><span class="discount-badge">−<%=product.getDiscountPercent()%>%</span></div><% } %>
                <p class="detail-price"><%=money.format(product.getPrice())%></p>
                <p class="stock-status" data-available="<%=available%>"><%=available ? "Còn " + product.getStock() + " sản phẩm trong kho" : "Hết hàng"%></p>
                <p class="product-sales detail-sales">Đã bán <%=units.format(product.getSalesCount())%> sản phẩm</p>
            </div>
            <form class="purchase-form" action="products" method="POST">
                <input type="hidden" name="csrfToken" value="<%=Web.html((String) request.getAttribute("csrfToken"))%>">
                <input type="hidden" name="id" value="<%=product.getId()%>">
                <input type="hidden" name="return_to" value="<%=Web.html(catalogReturn)%>">
                <% if (available) { %>
                <label class="field-label" for="detail-quantity">Số lượng</label>
                <div class="quantity-control"><button type="button" data-detail-step="-1" aria-label="Giảm số lượng">−</button><input id="detail-quantity" name="quantity" type="number" min="1" max="<%=Math.min(product.getStock(), Product.MAX_QUANTITY)%>" value="1" required inputmode="numeric"><button type="button" data-detail-step="1" aria-label="Tăng số lượng">+</button></div>
                <div class="buy-buttons"><button class="button button-outline add-to-cart-btn" name="action" value="add" type="submit">Thêm vào giỏ hàng</button><button class="button button-accent" name="action" value="buy" type="submit">Mua ngay</button></div>
                <% } else { %><button class="button button-dark" type="submit" disabled>Hết hàng</button><% } %>
            </form>
        </div>
    </section>
    <section class="purchase-assurance" aria-label="Thông tin mua hàng">
        <div><h2>Giao hàng</h2><p>Dự kiến 3–5 ngày từ khi đặt hàng. Xem khoảng ngày cụ thể khi thanh toán.</p></div>
        <div><h2>Đổi trả</h2><p>Gửi yêu cầu trả hàng trong 7 ngày kể từ khi nhận. Cửa hàng xem xét lý do và phản hồi trong đơn hàng.</p></div>
        <div><h2>Bảo hành</h2><p>12 tháng cho lỗi kỹ thuật theo chính sách mẫu của bản demo. Xem điều kiện tại mục Bảo hành cuối trang hoặc liên hệ 1999000.</p></div>
    </section>
    <section class="product-description" aria-labelledby="description-title">
        <h2 id="description-title">Mô tả sản phẩm</h2>
        <% for (String paragraph : product.getDescription().split("\\R\\s*\\R")) { %><p><%=Web.html(paragraph)%></p><% } %>
    </section>
    <% if (!specs.isEmpty()) { %>
    <section class="detail-specs detail-specs-full"><h2>Thông số kỹ thuật</h2>
        <dl><% for (java.util.Map.Entry<String, String> spec : specs.entrySet()) { %>
            <div><dt><%=Web.html(spec.getKey())%></dt><dd><%=Web.html(spec.getValue())%></dd></div>
        <% } %></dl>
    </section>
    <% } %>
    <% java.util.List<Product> related = (java.util.List<Product>)request.getAttribute("related");
       if (related != null && !related.isEmpty()) { %>
    <section class="popular-section" aria-labelledby="related-title">
        <div class="section-heading"><h2 id="related-title">Sản phẩm liên quan</h2></div>
        <div class="popular-grid"><% for (Product other : related) { %>
            <article class="top-product-item"><img src="<%=Web.image(other.getImageUrl())%>" alt="" loading="lazy" width="88" height="88">
                <div><p class="eyebrow"><%=Web.html(other.getBrand())%></p>
                <h3><a href="products?id=<%=other.getId()%>&amp;return_to=<%=Web.query(catalogReturn)%>"><%=Web.html(other.getName())%></a></h3>
                <% if (other.getDiscountPercent() > 0) { %><div class="promotion-line"><del><%=money.format(other.getOriginalPrice())%></del><span class="discount-badge">−<%=other.getDiscountPercent()%>%</span></div><% } %><p class="price"><%=money.format(other.getPrice())%></p></div>
            </article><% } %></div>
    </section><% } %>
</main>
<%@include file="WEB-INF/views/footer.jspf"%>
</body>
</html>
