<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="model.Product,java.util.List,java.text.NumberFormat,java.util.Locale,util.Web"%>
<%
    if (request.getAttribute("productList") == null) {
        response.sendRedirect(request.getContextPath() + "/products");
        return;
    }
    List<Product> productList = (List<Product>) request.getAttribute("productList");
    List<Product> topSelling = (List<Product>) request.getAttribute("topSelling");
    String currentBrandFilter = (String) request.getAttribute("currentBrandFilter");
    String currentCategoryFilter = (String) request.getAttribute("currentCategoryFilter");
    String currentSearchKeyword = (String) request.getAttribute("currentSearchKeyword");
    String currentSortOrder = (String) request.getAttribute("currentSortOrder");
    String catalogReturn = (String) request.getAttribute("catalogReturn");
    if (catalogReturn == null) catalogReturn = "products";
    NumberFormat money = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
    String[] categories = {"Loa Bluetooth", "Loa Wi-Fi", "Loa Máy tính", "Loa Kéo", "Tai Nghe"};
    String[] brands = {"JBL", "Harman Kardon", "Bose", "Denon", "Sony", "Apple", "Nanomax", "Logitech", "Acnos"};
    boolean hasFilter = currentBrandFilter != null || currentCategoryFilter != null || currentSearchKeyword != null;
%>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="description" content="Khám phá loa và tai nghe tại TUNA SHOP. Chọn theo thương hiệu, nhu cầu và mức giá của bạn.">
    <title>Loa &amp; tai nghe — TUNA SHOP</title>
    <link rel="stylesheet" href="styles/shop.css">
    <script src="scripts/catalog.js" defer></script>
    <script src="scripts/shop.js" defer></script>
</head>
<body>
<%@include file="WEB-INF/views/header.jspf"%>
<main class="page-shell">
    <% if (topSelling != null && !topSelling.isEmpty()) { Product hero = topSelling.get(0); %>
    <section class="hero">
        <div class="hero-copy"><p class="eyebrow">LOA &amp; TAI NGHE</p><h1>Tìm chất âm<br>của bạn.</h1><p>Từ một góc làm việc đến những buổi gặp gỡ.<br>Chọn âm thanh phù hợp với cuộc sống của bạn.</p><a class="button button-dark" href="#catalog">Khám phá sản phẩm <span aria-hidden="true">↗</span></a></div>
        <a class="hero-visual" href="products?id=<%=hero.getId()%>&amp;return_to=<%=Web.query(catalogReturn)%>" aria-label="Xem <%=Web.html(hero.getName())%>"><div class="hero-orbit"></div><img src="<%=Web.image(hero.getImageUrl())%>" alt="<%=Web.html(hero.getName())%>" fetchpriority="high" onerror="this.onerror=null;this.src='images/placeholder.svg';"><span class="hero-caption"><%=Web.html(hero.getBrand())%><span><%=Web.html(hero.getName())%></span></span></a>
    </section>
    <% } %>
    <section id="catalog" class="catalog-section" aria-labelledby="catalog-title">
        <div class="section-heading"><div><p class="eyebrow">BỘ SƯU TẬP ÂM THANH</p><h2 id="catalog-title">Chọn âm thanh, chọn cảm hứng.</h2></div><p class="result-count" role="status"><%=productList.size()%> sản phẩm</p></div>
        <form class="catalog-filters" method="GET" action="products">
            <div class="filter-field filter-search"><label for="catalog-search">Tìm kiếm</label><input id="catalog-search" type="search" name="search_keyword" maxlength="255" placeholder="Tên sản phẩm…" value="<%=Web.html(currentSearchKeyword)%>"></div>
            <div class="filter-field"><label for="category-filter">Danh mục</label><select id="category-filter" name="category_filter"><option value="">Tất cả danh mục</option><% for (String category : categories) { %><option value="<%=Web.html(category)%>" <%=category.equals(currentCategoryFilter) ? "selected" : ""%>><%=Web.html(category)%></option><% } %></select></div>
            <div class="filter-field"><label for="brand-filter">Thương hiệu</label><select id="brand-filter" name="brand_filter"><option value="">Tất cả thương hiệu</option><% for (String brand : brands) { %><option value="<%=Web.html(brand)%>" <%=brand.equals(currentBrandFilter) ? "selected" : ""%>><%=Web.html(brand)%></option><% } %></select></div>
            <div class="filter-field"><label for="sort-filter">Sắp xếp</label><select id="sort-filter" name="sort_order"><option value="desc" <%=!"asc".equals(currentSortOrder) ? "selected" : ""%>>Giá cao đến thấp</option><option value="asc" <%= "asc".equals(currentSortOrder) ? "selected" : ""%>>Giá thấp đến cao</option></select></div>
            <noscript><button class="button button-dark" type="submit">Tìm sản phẩm</button></noscript>
        </form>
        <div id="catalog-results">
        <% if (hasFilter) { %><div class="active-filters"><span>Đang xem</span><% if (currentSearchKeyword != null) { %><a class="filter-chip" aria-label="Bỏ lọc <%=Web.html(currentSearchKeyword)%>" href="<%=Web.html(catalogReturn.replaceFirst("([?&]search_keyword=)[^&]*", "$1"))%>#catalog">“<%=Web.html(currentSearchKeyword)%>” ×</a><% } %><% if (currentCategoryFilter != null) { %><a class="filter-chip" aria-label="Bỏ lọc <%=Web.html(currentCategoryFilter)%>" href="<%=Web.html(catalogReturn.replaceFirst("([?&]category_filter=)[^&]*", "$1"))%>#catalog"><%=Web.html(currentCategoryFilter)%> ×</a><% } %><% if (currentBrandFilter != null) { %><a class="filter-chip" aria-label="Bỏ lọc <%=Web.html(currentBrandFilter)%>" href="<%=Web.html(catalogReturn.replaceFirst("([?&]brand_filter=)[^&]*", "$1"))%>#catalog"><%=Web.html(currentBrandFilter)%> ×</a><% } %><a href="products#catalog">Xóa bộ lọc</a></div><% } %>
        <% if (productList.isEmpty()) { %><div class="empty-state"><span class="empty-symbol" aria-hidden="true">⌕</span><h3>Chưa tìm thấy sản phẩm phù hợp</h3><p>Thử tên model ngắn hơn hoặc thay đổi thương hiệu, danh mục.</p><a class="button button-dark" href="products#catalog">Xem tất cả sản phẩm</a></div><% } else { %>
        <div class="product-grid">
            <% for (Product product : productList) { %>
            <article class="product-item">
                <div class="product-image"><img src="<%=Web.image(product.getImageUrl())%>" alt="" loading="lazy" decoding="async" width="400" height="300" onerror="this.onerror=null;this.src='images/placeholder.svg';"></div>
                <div class="product-card-copy"><p class="product-meta"><%=Web.html(product.getBrand())%><span><%=Web.html(product.getCategory())%></span></p><h3><a href="products?id=<%=product.getId()%>&amp;return_to=<%=Web.query(catalogReturn)%>"><%=Web.html(product.getName())%></a></h3><p class="card-description"><%=Web.html(product.getDescription())%></p><div class="card-bottom"><p class="price"><%=money.format(product.getPrice())%></p><span class="card-arrow" aria-hidden="true">↗</span></div></div>
            </article>
            <% } %>
        </div>
        <% } %>
        </div>
    </section>
    <% if (topSelling != null && !topSelling.isEmpty()) { %>
    <section class="popular-section" aria-labelledby="popular-title"><div class="section-heading"><div><p class="eyebrow">ĐƯỢC QUAN TÂM</p><h2 id="popular-title">Những lựa chọn nổi bật.</h2></div></div><div class="popular-grid"><% for (Product topItem : topSelling) { %><article class="top-product-item"><img src="<%=Web.image(topItem.getImageUrl())%>" alt="" loading="lazy" onerror="this.onerror=null;this.src='images/placeholder.svg';"><div><p class="eyebrow"><%=Web.html(topItem.getBrand())%></p><h3><a href="products?id=<%=topItem.getId()%>&amp;return_to=<%=Web.query(catalogReturn)%>"><%=Web.html(topItem.getName())%></a></h3><p class="price"><%=money.format(topItem.getPrice())%></p></div></article><% } %></div></section>
    <% } %>
</main>
<%@include file="WEB-INF/views/footer.jspf"%>
</body>
</html>
