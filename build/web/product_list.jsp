<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="model.Product"%>
<%@page import="java.util.List"%>
<%@page import="java.text.NumberFormat"%>
<%@page import="java.util.Locale"%>
<%@page import="javax.servlet.http.HttpSession"%>

<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <title>TUNA SHOP - ÂM THANH CHẤT, GIÁ CHUẨN</title>
    <style>
        /* CSS CHUNG VÀ CƠ SỞ */
        body { font-family: Arial, sans-serif; background-color: #f4f4f4; margin: 0; padding: 0; }
        .header { background-color: #ff5722; color: white; padding: 10px 20px; text-align: center; }
        .header h1 { margin: 0; font-size: 1.8em; }
        
        /* CONTAINER CHO TÌM KIẾM (ĐÃ SỬA LỖI CĂN CHỈNH VÀ BỐ CỤC) */
        .search-container-top { 
            display: flex; 
            align-items: center; 
            gap: 15px; 
            padding: 10px 20px;
            background-color: white; 
            border-bottom: 1px solid #ff7043; 
        }
        
        /* NÚT TRANG CHỦ (FIX CSS) */
        .home-button {
            padding: 8px 15px;
            background-color: #5bc0de;
            color: white; 
            text-decoration: none;
            border-radius: 4px;
            font-size: 0.9em;
            font-weight: bold;
            flex-shrink: 0;
            cursor: pointer;
            transition: background-color 0.3s;
            display: flex;
            align-items: center;
        }
        .home-button:hover {
            background-color: #46b8da;
        }

        .search-form { display: flex; gap: 10px; flex-grow: 1; }
        .search-form input[type="text"] { padding: 8px 10px; flex-grow: 1; border: 1px solid #ccc; border-radius: 4px; }
        .search-form button { padding: 8px 15px; background-color: #ff7043; color: white; border: none; border-radius: 4px; cursor: pointer; transition: background-color 0.3s; }
        .search-form button:hover { background-color: #e04e1e; }
        
        .header-actions { display: flex; gap: 15px; font-size: 0.9em; align-items: center; }
        .header-actions a { color: #333; text-decoration: none; padding: 5px 10px; border: 1px solid #ccc; border-radius: 4px; transition: background-color 0.3s; }
        .header-actions a:hover { background-color: #eee; }

        .cart-icon { position: relative; font-weight: bold; }
        .cart-count { 
            position: absolute; top: -8px; right: -8px; 
            background-color: #ff5722; color: white; 
            border-radius: 50%; padding: 2px 6px; 
            font-size: 0.7em; font-weight: bold; 
        }
        /* NAVIGATION */
        .navigation { background-color: white; padding: 5px 0; border-bottom: 2px solid #ff5722; }
        .navigation ul { list-style: none; margin: 0; padding: 0; display: flex; justify-content: center; gap: 20px; }
        .navigation ul li a { color: #333; text-decoration: none; padding: 8px 0; display: block; font-size: 1em; font-weight: bold; transition: color 0.2s; }
        .navigation ul li a:hover { color: #ff5722; }
        .navigation ul li .active { color: #ff5722; border-bottom: 3px solid #ff5722; }
        
        /* KHU VỰC TOP SELLING */
        .top-selling-title { 
            text-align: center; 
            background-color: #fce7e7; 
            color: #d63333; 
            padding: 15px; 
            margin-bottom: 20px;
            font-size: 1.5em;
            font-weight: bold;
            border-radius: 8px;
            box-shadow: 0 4px 8px rgba(255, 0, 0, 0.1);
        }
        .top-selling-grid {
            display: grid;
            grid-template-columns: repeat(4, 1fr); 
            gap: 20px; 
            padding-bottom: 30px;
            margin-bottom: 10px;
        }
        .top-product-item {
            border: 2px solid #ff7043; 
            padding: 15px; 
            text-align: center;
            border-radius: 10px; 
            background-color: #fffaf0; 
            box-shadow: 0 6px 15px rgba(255, 100, 0, 0.2); 
            transition: transform 0.3s ease, box-shadow 0.3s ease; /* HIỆU ỨNG NỔI */
            display: flex;
            flex-direction: column;
        }
        .top-product-item:hover {
            transform: translateY(-5px) scale(1.02); 
            box-shadow: 0 10px 20px rgba(255, 100, 0, 0.3); 
        }
        .top-product-item img { max-width: 80%; height: auto; margin: 0 auto 10px; } 
        .top-product-item .sales-info { font-size: 0.9em; color: #d63333; font-weight: bold; margin-top: 8px; } 
        .top-product-item .price { font-size: 1.2em; margin-bottom: 10px; }
        .top-product-item a { 
            background-color: #ff5722; 
            color: white;
            padding: 8px;
            margin-top: 12px;
            border-radius: 6px;
            font-size: 1em;
            text-decoration: none;
            display: block;
            width: 100%;
            box-sizing: border-box;
            transition: background-color 0.3s;
        }

        /* DANH SÁCH SẢN PHẨM & THANH LỌC */
        .main-content { padding: 20px; max-width: 1200px; margin: 0 auto; background-color: white; border-radius: 0 0 8px 8px; box-shadow: 0 4px 10px rgba(0,0,0,0.1); }
        h2 { font-size: 1.5em; margin-bottom: 20px; } 

        .filter-bar { 
            display: flex; 
            align-items: center; 
            gap: 30px; 
            padding: 10px 0;
            margin-bottom: 25px; 
            border-bottom: 1px solid #ddd;
        }
        .filter-group { display: flex; align-items: center; gap: 10px; }
        .filter-group-row { display: flex; gap: 15px; align-items: center; }
        .select-wrapper select { padding: 8px 10px; border: 1px solid #ccc; border-radius: 4px; font-size: 0.9em; }

        .product-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(280px, 1fr)); gap: 20px; }
        
        .product-item { 
            border: 1px solid #ccc; 
            padding: 15px; 
            text-align: center; 
            border-radius: 8px; 
            box-shadow: 0 2px 5px rgba(0,0,0,0.05); 
            
            transition: transform 0.3s ease, box-shadow 0.3s ease; /* THÊM HIỆU ỨNG CHO SẢN PHẨM THƯỜNG */
            
            display: flex;
            flex-direction: column;
        }
        .product-item:hover {
            transform: translateY(-3px); /* NỔI LÊN KHI HOVER */
            box-shadow: 0 5px 15px rgba(0,0,0,0.2); 
            border-color: #ffaa99; 
        }
        
        .product-item img { max-width: 90%; max-height: 160px; width: auto; object-fit: contain; margin: 0 auto 10px; }
        
        .product-item .product-info-box { 
            flex-grow: 1; 
            display: flex;
            flex-direction: column;
            justify-content: space-between;
            align-items: center;
        }
        .product-item h3 { margin-top: 5px; margin-bottom: 5px; font-size: 1em; min-height: 40px; display: flex; align-items: center; justify-content: center; }
        .product-item .price { color: #ff5722; font-weight: bold; font-size: 1.2em; margin-top: 5px; }
        
        .product-item a { 
            margin-top: auto !important; 
            display: block; 
            background-color: #ff5722; 
            color: white; 
            padding: 10px; 
            text-decoration: none; 
            border-radius: 4px;
            width: 100%; 
            box-sizing: border-box;
            transition: background-color 0.3s;
        }
        .product-item a:hover {
             background-color: #e04e1e; 
        }
    </style>
</head>
<body>

    <div class="header">
        <h1>TUNA SHOP - ÂM THANH CHẤT, GIÁ CHUẨN</h1> 🎶
    </div>

    <% 
        String currentCategoryFilter = (String) request.getAttribute("currentCategoryFilter");
        String currentBrandFilter = (String) request.getAttribute("currentBrandFilter");
        String currentSearchKeyword = (String) request.getAttribute("currentSearchKeyword");
        String currentSortOrder = (String) request.getAttribute("currentSortOrder");
        List<Product> productList = (List<Product>) request.getAttribute("productList");
        NumberFormat currencyFormatter = NumberFormat.getCurrencyInstance(new Locale("vi", "VN")); 
        
        List<Product> topSelling = (List<Product>) request.getAttribute("topSelling");
        int cartCount = (Integer) request.getAttribute("cartCount"); 

        boolean isHomePage = (currentCategoryFilter == null || currentCategoryFilter.isEmpty()) && 
                             (currentBrandFilter == null || currentBrandFilter.isEmpty()) && 
                             (currentSearchKeyword == null || currentSearchKeyword.isEmpty()) &&
                             (request.getParameter("sort_order") == null || request.getParameter("sort_order").isEmpty());
    %>
    
    <div class="search-container-top">
        <a href="products" class="home-button">🏠 Trang Chủ</a>

        <form class="search-form" method="GET" action="products">
            <% if (currentCategoryFilter != null && !currentCategoryFilter.isEmpty()) { %>
                <input type="hidden" name="category_filter" value="<%=currentCategoryFilter%>">
            <% } %>
            <% if (currentBrandFilter != null && !currentBrandFilter.isEmpty()) { %>
                <input type="hidden" name="brand_filter" value="<%=currentBrandFilter%>">
            <% } %>
            <% if (currentSortOrder != null && !currentSortOrder.isEmpty()) { %>
                <input type="hidden" name="sort_order" value="<%=currentSortOrder%>">
            <% } %>

            <input type="text" name="search_keyword" placeholder="Tìm kiếm theo tên sản phẩm..." 
                   value="<%= (currentSearchKeyword != null) ? currentSearchKeyword : "" %>">
            <button type="submit">Tìm kiếm</button>
        </form>
        
        <div class="header-actions">
            <a href="login.jsp">👤 Đăng Nhập</a>
            <a href="cart.jsp" class="cart-icon">
                🛒 Giỏ Hàng
                <span class="cart-count"><%= cartCount %></span>
            </a>
        </div>
    </div>
    
    <div class="navigation">
        <% String[] categories = {"Tất cả", "Loa Bluetooth", "Loa Máy tính", "Loa Kéo", "Tai Nghe"}; %>
        <ul>
            <%
                for (String category : categories) {
                    String categoryParam = category.equals("Tất cả") ? "" : category;
                    
                    String url = "products?category_filter=" + java.net.URLEncoder.encode(categoryParam, "UTF-8");
                    if (currentBrandFilter != null && !currentBrandFilter.isEmpty()) url += "&brand_filter=" + currentBrandFilter;
                    if (currentSearchKeyword != null && !currentSearchKeyword.isEmpty()) url += "&search_keyword=" + currentSearchKeyword;
                    if (currentSortOrder != null && !currentSortOrder.isEmpty()) url += "&sort_order=" + currentSortOrder;
                    
                    boolean isActive = (category.equals("Tất cả") && (currentCategoryFilter == null || currentCategoryFilter.isEmpty())) ||
                                       (category.equals(currentCategoryFilter));
                    String activeClass = isActive ? "active" : "";
            %>
                    <li>
                        <a href="<%=url%>" class="<%=activeClass%>">
                            <%=category%>
                        </a>
                    </li>
            <%
                }
            %>
        </ul>
    </div>
    
    <div class="main-content">
        
        <% 
            if (isHomePage) { 
        %>
        <div class="top-selling-title">
            🔥 TOP BÁN CHẠY
        </div>
        <div class="top-selling-grid">
            <%
                if (topSelling != null) {
                    for (Product topItem : topSelling) {
                        String formattedPrice = currencyFormatter.format(topItem.getPrice());
            %>
                        <div class="top-product-item">
                            <img src="<%=topItem.getImageUrl()%>" alt="<%=topItem.getName()%>">
                            
                            <div class="product-info-box">
                                <p style="font-size: 0.9em; font-weight: 500; margin-bottom: 5px;"><%=topItem.getName()%></p>
                                <p class="price" style="font-size: 1em;"><%=formattedPrice%></p>
                                <p class="sales-info">Đã bán: <%=topItem.getSalesCount()%> sản phẩm</p>
                                
                                <a href="products?id=<%=topItem.getId()%>">
                                    CHỌN MUA / XEM CHI TIẾT
                                </a>
                            </div>
                        </div>
            <%
                    }
                }
            %>
        </div>
        <% } %>
        <h2>DANH SÁCH SẢN PHẨM</h2>
        
        <div class="filter-bar">
            
            <div class="filter-group">
                <label>Hãng SX:</label>
                <form method="GET" action="products" class="select-wrapper">
                    <% if (currentCategoryFilter != null && !currentCategoryFilter.isEmpty()) { %>
                        <input type="hidden" name="category_filter" value="<%=currentCategoryFilter%>">
                    <% } %>
                    <% if (currentSearchKeyword != null && !currentSearchKeyword.isEmpty()) { %>
                        <input type="hidden" name="search_keyword" value="<%=currentSearchKeyword%>">
                    <% } %>
                    <% if (currentSortOrder != null && !currentSortOrder.isEmpty()) { %>
                        <input type="hidden" name="sort_order" value="<%=currentSortOrder%>">
                    <% } %>
                    
                    <select name="brand_filter" onchange="this.form.submit()">
                        <option value="" <%=(currentBrandFilter == null || currentBrandFilter.isEmpty()) ? "selected" : ""%>>-- Tất cả Hãng SX --</option>
                        <% 
                            String[] brands = {"JBL", "Harman Kardon", "Bose", "Denon", "Sony"};
                            for (String brand : brands) {
                                String selected = (brand.equals(currentBrandFilter)) ? "selected" : "";
                                out.println("<option value='" + brand + "' " + selected + ">" + brand + "</option>");
                            }
                        %>
                    </select>
                </form>
            </div>
            
            <div class="filter-group">
                <label>Sắp xếp:</label>
                <div class="filter-group-row">
                    
                    <form method="GET" action="products" class="select-wrapper">
                        <select name="sort_order" onchange="this.form.submit()">
                            <option value="desc" <%=(("desc".equals(currentSortOrder) || currentSortOrder == null) && request.getParameter("sort_power") == null) ? "selected" : ""%>>Giá: Cao đến Thấp</option>
                            <option value="asc" <%=("asc".equals(currentSortOrder)) ? "selected" : ""%>>Giá: Thấp đến Cao</option>
                        </select>
                    </form>
                    
                </div>
            </div>
            
        </div>
        
        <div class="product-grid">
            <%
            if (productList != null && !productList.isEmpty()) {
                for (Product product : productList) {
                    String formattedPrice = currencyFormatter.format(product.getPrice());
            %>
                    <div class="product-item">
                        <img src="<%=product.getImageUrl()%>" alt="<%=product.getName()%>">
                        
                        <div class="product-info-box">
                            <h3><%=product.getName()%></h3>
                            <p>Danh mục: <strong><%=product.getCategory()%></strong></p>
                            <p class="sales-info">Đã bán: <%=product.getSalesCount()%> sản phẩm</p>
                            <p class="price"><%=formattedPrice%></p>
                             <a href="products?id=<%=product.getId()%>">
                                CHỌN MUA / XEM CHI TIẾT
                            </a>
                        </div>
                    </div>
            <%
                }
            } else {
                out.println("<p>Không tìm thấy sản phẩm nào phù hợp với điều kiện lọc/tìm kiếm.</p>");
            }
            %>
        </div>
        </div>
</body>
</html>