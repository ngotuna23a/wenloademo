<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="model.Product,java.util.List,java.text.NumberFormat,java.util.Locale,util.Web"%>
<%
    if (request.getAttribute("productList") == null) {
        response.sendRedirect(request.getContextPath() + "/products");
        return;
    }
    List<Product> productList = (List<Product>) request.getAttribute("productList");
    List<Product> topSelling = (List<Product>) request.getAttribute("topSelling");
    List<Product> heroProducts = (List<Product>) request.getAttribute("heroProducts");
    String currentBrandFilter = (String) request.getAttribute("currentBrandFilter");
    String currentCategoryFilter = (String) request.getAttribute("currentCategoryFilter");
    String currentSearchKeyword = (String) request.getAttribute("currentSearchKeyword");
    String currentSortOrder = (String) request.getAttribute("currentSortOrder");
    String catalogReturn = (String) request.getAttribute("catalogReturn");
    if (catalogReturn == null) catalogReturn = "products";
    NumberFormat money = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
    NumberFormat units = NumberFormat.getIntegerInstance(new Locale("vi", "VN"));
    model.ProductDAO.CatalogPage catalog = (model.ProductDAO.CatalogPage)request.getAttribute("catalogPage");
    List<String> categories = catalog.categories(), brands = catalog.brands();
    String filterUrl = (String)request.getAttribute("filterUrl");
    Integer minPrice = (Integer)request.getAttribute("minPrice"), maxPrice = (Integer)request.getAttribute("maxPrice");
    boolean inStock = Boolean.TRUE.equals(request.getAttribute("inStock"));
    boolean hasFilter = currentBrandFilter != null || currentCategoryFilter != null || currentSearchKeyword != null || minPrice != null || maxPrice != null || inStock;
%>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="description" content="Khám phá loa và tai nghe tại TUNA SHOP. Chọn theo thương hiệu, nhu cầu và mức giá của bạn.">
    <title>Loa &amp; tai nghe — TUNA SHOP</title>
    <link rel="stylesheet" href="styles/shop.css?v=refinement-1">
    <script src="scripts/catalog.js?v=refinement-1" defer></script>
    <script src="scripts/shop.js" defer></script>
    <script src="scripts/hero.js?v=autoplay-2" defer></script>
</head>
<body>
<%@include file="WEB-INF/views/header.jspf"%>
<main class="page-shell">
    <section class="hero<%=heroProducts.isEmpty() ? " hero-text-only" : ""%>" data-hero aria-label="Sản phẩm nổi bật">
        <div class="hero-copy"><p class="eyebrow">TUNA SHOP</p><h1>Chọn loa hay.<br>Nghe theo cách bạn.</h1><p>Loa và tai nghe cho góc riêng, những chuyến đi và mọi cuộc vui.</p><a class="button button-dark" href="#catalog">Tìm âm thanh của bạn </a></div>
        <% if (!heroProducts.isEmpty()) { %><div class="hero-stage">
        <% for (int index = 0; index < heroProducts.size(); index++) { Product hero = heroProducts.get(index); %>
            <a class="hero-visual" data-hero-slide href="products?id=<%=hero.getId()%>&amp;return_to=<%=Web.query(catalogReturn)%>" aria-label="Xem <%=Web.html(hero.getName())%>" <%=index == 0 ? "" : "hidden"%>><div class="hero-orbit"></div><img src="<%=Web.image(hero.getImageUrl())%>" alt="<%=Web.html(hero.getName())%>" width="480" height="300" <%=index == 0 ? "fetchpriority=\"high\"" : "loading=\"lazy\""%> onerror="this.onerror=null;this.src='images/placeholder.svg';"><span class="hero-caption"><%=Web.html(hero.getBrand())%><span><%=Web.html(hero.getName())%></span></span></a>
        <% } %></div><% } %>
        <% if (heroProducts.size() > 1) { %><div class="hero-controls" aria-label="Chọn loa nổi bật">
            <div class="hero-indicators"><% for (int index = 0; index < heroProducts.size(); index++) { %><button type="button" data-hero-index="<%=index%>" aria-label="Xem <%=Web.html(heroProducts.get(index).getName())%>" aria-pressed="<%=index == 0%>"><span></span></button><% } %></div>
        </div><% } %>
    </section>
    <nav class="category-shortcuts" aria-label="Chọn nhanh danh mục">
        <% java.util.Map<String,String> categoryImages = new java.util.HashMap<String,String>();
           categoryImages.put("loa bluetooth", "images/catalog-go4-1.webp");
           categoryImages.put("loa kéo", "images/catalog-club120-1.webp");
           categoryImages.put("loa máy tính", "images/catalog-r1280db-1.webp");
           categoryImages.put("loa wi-fi", "images/catalog-era100-1.webp");
           categoryImages.put("tai nghe", "images/product-12.webp");
           for (String category : categories) { %>
        <a href="<%=Web.html(filterUrl.replaceFirst("([?&]category_filter=)[^&]*", "$1" + java.util.regex.Matcher.quoteReplacement(Web.query(category))))%>#catalog" <%=category.equals(currentCategoryFilter) ? "aria-current=\"true\"" : ""%>>
            <span class="category-image"><img src="<%=Web.image(categoryImages.getOrDefault(category.trim().toLowerCase(Locale.ROOT), "images/placeholder.svg"))%>" alt="" width="64" height="64" loading="lazy"></span>
            <span><%=Web.html(category)%></span>
        </a>
        <% } %>
    </nav>
    <section id="catalog" class="catalog-section" aria-labelledby="catalog-title">
        <div class="section-heading"><div><p class="eyebrow">KHÁM PHÁ CỬA HÀNG</p><h2 id="catalog-title">Âm thanh dành cho bạn.</h2></div><p class="result-count" role="status"><%=catalog.total()%> sản phẩm</p></div>
        <div class="catalog-layout">
        <form class="catalog-filters" method="GET" action="products">
            <div class="filter-title"><h3>Lọc sản phẩm</h3><button type="button" class="filter-toggle" aria-expanded="false" hidden>Mở bộ lọc</button><a class="filter-reset" href="products#catalog">Đặt lại</a></div>
            <input type="hidden" name="search_keyword" value="<%=Web.html(currentSearchKeyword)%>">
            <div class="filter-field"><label for="category-filter">Danh mục</label><select id="category-filter" name="category_filter"><option value="">Tất cả danh mục</option><% for (String category : categories) { %><option value="<%=Web.html(category)%>" <%=category.equals(currentCategoryFilter) ? "selected" : ""%>><%=Web.html(category)%></option><% } %></select></div>
            <div class="filter-field"><label for="brand-filter">Thương hiệu</label><select id="brand-filter" name="brand_filter"><option value="">Tất cả thương hiệu</option><% for (String brand : brands) { %><option value="<%=Web.html(brand)%>" <%=brand.equals(currentBrandFilter) ? "selected" : ""%>><%=Web.html(brand)%></option><% } %></select></div>
            <div class="filter-field"><label for="sort-filter">Sắp xếp</label><select id="sort-filter" name="sort_order"><option value="featured" <%=currentSortOrder == null || "featured".equals(currentSortOrder) ? "selected" : ""%>>Nổi bật</option><option value="desc" <%="desc".equals(currentSortOrder) ? "selected" : ""%>>Giá cao đến thấp</option><option value="asc" <%= "asc".equals(currentSortOrder) ? "selected" : ""%>>Giá thấp đến cao</option><option value="newest" <%="newest".equals(currentSortOrder) ? "selected" : ""%>>Mới nhất</option></select></div>
            <div class="price-filters">
                <div class="filter-field"><label for="min-price">Giá từ (₫)</label><input id="min-price" type="number" name="min_price" min="0" max="2147483647" inputmode="numeric" placeholder="Thấp nhất" value="<%=minPrice == null ? "" : minPrice%>"></div>
                <div class="filter-field"><label for="max-price">Đến (₫)</label><input id="max-price" type="number" name="max_price" min="0" max="2147483647" inputmode="numeric" placeholder="Cao nhất" value="<%=maxPrice == null ? "" : maxPrice%>"></div>
                <label class="stock-choice"><input type="checkbox" name="in_stock" value="1" <%=inStock ? "checked" : ""%>> Chỉ còn hàng</label>
            </div>
            <noscript><button class="button button-dark" type="submit">Tìm sản phẩm</button></noscript>
        </form>
        <div id="catalog-results">
        <% if (hasFilter) { %><div class="active-filters"><span>Đang xem</span><% if (currentSearchKeyword != null) { %><a class="filter-chip" aria-label="Bỏ lọc <%=Web.html(currentSearchKeyword)%>" href="<%=Web.html(filterUrl.replaceFirst("([?&]search_keyword=)[^&]*", "$1"))%>#catalog">“<%=Web.html(currentSearchKeyword)%>” ×</a><% } %><% if (currentCategoryFilter != null) { %><a class="filter-chip" aria-label="Bỏ lọc <%=Web.html(currentCategoryFilter)%>" href="<%=Web.html(filterUrl.replaceFirst("([?&]category_filter=)[^&]*", "$1"))%>#catalog"><%=Web.html(currentCategoryFilter)%> ×</a><% } %><% if (currentBrandFilter != null) { %><a class="filter-chip" aria-label="Bỏ lọc <%=Web.html(currentBrandFilter)%>" href="<%=Web.html(filterUrl.replaceFirst("([?&]brand_filter=)[^&]*", "$1"))%>#catalog"><%=Web.html(currentBrandFilter)%> ×</a><% } %><% if (minPrice != null) { %><a class="filter-chip" href="<%=Web.html(filterUrl.replaceFirst("&min_price=[0-9]+",""))%>#catalog">Từ <%=money.format(minPrice)%> ×</a><% } %>
        <% if (maxPrice != null) { %><a class="filter-chip" href="<%=Web.html(filterUrl.replaceFirst("&max_price=[0-9]+",""))%>#catalog">Đến <%=money.format(maxPrice)%> ×</a><% } %>
        <% if (inStock) { %><a class="filter-chip" href="<%=Web.html(filterUrl.replace("&in_stock=1",""))%>#catalog">Còn hàng ×</a><% } %><a class="filter-reset" href="products#catalog">Xóa bộ lọc</a></div><% } %>
        <% if (productList.isEmpty()) { %><div class="empty-state"><span class="empty-symbol" aria-hidden="true">⌕</span><h3>Chưa tìm thấy sản phẩm phù hợp</h3><p>Thử tên model ngắn hơn hoặc thay đổi thương hiệu, danh mục.</p><a class="button button-dark" href="products#catalog">Xem tất cả sản phẩm</a></div><% } else { %>
        <div class="product-grid">
            <% for (Product product : productList) { %>
            <article class="product-item">
                <div class="product-image"><img src="<%=Web.image(product.getImageUrl())%>" alt="" loading="lazy" decoding="async" width="400" height="300" onerror="this.onerror=null;this.src='images/placeholder.svg';"></div>
                <div class="product-card-copy"><p class="product-meta"><%=Web.html(product.getBrand())%><span><%=Web.html(product.getCategory())%></span></p><h3><a href="products?id=<%=product.getId()%>&amp;return_to=<%=Web.query(catalogReturn)%>"><%=Web.html(product.getName())%></a></h3><p class="card-description"><%=Web.html(product.getSummary())%></p><p class="catalog-stock"><span class="stock-label <%=product.getStock() == 0 ? "stock-empty" : product.getStock() < 10 ? "stock-low" : ""%>"><%=product.getStock() == 0 ? "Hết hàng" : product.getStock() < 10 ? "Sắp hết hàng" : "Còn hàng"%></span><% if (product.getSalesCount() > 0) { %><span class="product-sales">Đã bán <%=units.format(product.getSalesCount())%></span><% } %></p><div class="card-bottom"><div><% if (product.getDiscountPercent() > 0) { %><div class="promotion-line"><del><%=money.format(product.getOriginalPrice())%></del><span class="discount-badge">−<%=product.getDiscountPercent()%>%</span></div><% } %><p class="price"><%=money.format(product.getPrice())%></p></div><span class="card-cta" aria-hidden="true">Xem chi tiết</span></div></div>
            </article>
            <% } %>
        </div>
        <% if (catalog.pages() > 1) { %>
        <nav class="catalog-pager" aria-label="Phân trang sản phẩm">
            <% if (catalog.page() > 1) { %><a class="button button-dark" rel="prev" href="<%=Web.html(filterUrl)%>&amp;page=<%=catalog.page()-1%>#catalog">Trang trước</a><% } %>
            <div class="page-numbers">
            <% for (int pageNumber = Math.max(1, catalog.page() - 2); pageNumber <= Math.min(catalog.pages(), catalog.page() + 2); pageNumber++) { %>
                <a href="<%=Web.html(filterUrl)%>&amp;page=<%=pageNumber%>#catalog" aria-label="Trang <%=pageNumber%>" <%=pageNumber == catalog.page() ? "aria-current=\"page\"" : ""%>><%=pageNumber%></a>
            <% } %>
            </div>
            <% if (catalog.page() < catalog.pages()) { %><a class="button button-dark" rel="next" href="<%=Web.html(filterUrl)%>&amp;page=<%=catalog.page()+1%>#catalog">Trang sau</a><% } %>
        </nav><% } %>
        <% } %>
        </div>
        </div>
    </section>
    <% if (topSelling != null && !topSelling.isEmpty()) { %>
    <section class="popular-section catalog-popular" aria-labelledby="popular-title"><div class="section-heading"><div><h2 id="popular-title">Sản phẩm bán chạy</h2></div></div><div class="popular-grid"><% for (Product topItem : topSelling) { %><article class="top-product-item"><img src="<%=Web.image(topItem.getImageUrl())%>" alt="" loading="lazy" onerror="this.onerror=null;this.src='images/placeholder.svg';"><div><p class="eyebrow"><%=Web.html(topItem.getBrand())%></p><h3><a href="products?id=<%=topItem.getId()%>&amp;return_to=<%=Web.query(catalogReturn)%>"><%=Web.html(topItem.getName())%></a></h3><% if (topItem.getDiscountPercent() > 0) { %><div class="promotion-line"><del><%=money.format(topItem.getOriginalPrice())%></del><span class="discount-badge">−<%=topItem.getDiscountPercent()%>%</span></div><% } %><p class="price"><%=money.format(topItem.getPrice())%></p></div></article><% } %></div></section>
    <% } %>
</main>
<%@include file="WEB-INF/views/footer.jspf"%>
</body>
</html>
