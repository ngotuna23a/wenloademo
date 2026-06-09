<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="model.Product"%>
<%@page import="java.text.NumberFormat"%>
<%@page import="java.util.Locale"%>
<%@page import="javax.servlet.http.HttpSession"%>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <title>Chi Tiết Sản Phẩm</title>
    <style>
        body { font-family: Arial, sans-serif; background-color: #f4f4f4; margin: 0; padding: 20px; }
        .detail-container { max-width: 1000px; margin: 0 auto; background-color: white; padding: 30px; border-radius: 8px; box-shadow: 0 0 15px rgba(0,0,0,0.1); }
        .product-header { border-bottom: 2px solid #ddd; padding-bottom: 10px; margin-bottom: 20px; }
        .product-header h1 { color: #333; font-size: 1.8em; margin: 0; }
        .product-info { display: flex; gap: 30px; }
        .product-image { flex: 1; text-align: center; }
        .product-image img { max-width: 100%; height: auto; border-radius: 8px; }
        .product-details { flex: 2; }
        .price { color: #ff5722; font-size: 2.2em; font-weight: bold; margin: 10px 0; }
        .specs p { margin: 5px 0; }
        
        /* KHU VỰC CHỌN SỐ LƯỢNG */
        .quantity-selector {
            display: flex;
            align-items: center;
            gap: 15px;
            margin: 20px 0;
            padding-top: 10px;
            border-top: 1px dashed #eee;
        }
        .quantity-selector label { font-weight: bold; color: #555; }
        .quantity-control {
            display: flex;
            align-items: center;
            border: 1px solid #ccc;
            border-radius: 4px;
        }
        .qty-btn {
            background-color: #f0f0f0;
            border: none;
            padding: 8px 12px;
            cursor: pointer;
            font-size: 1em;
            font-weight: bold;
        }
        .qty-input { 
            width: 40px; 
            padding: 8px 0;
            text-align: center; 
            border: none;
            font-weight: bold;
            -moz-appearance: textfield; 
        }

        /* CSS cho nút MUA và nút TRỞ LẠI */
        .action-buttons { margin-top: 30px; display: flex; gap: 15px; align-items: center; }
        .add-to-cart-form { display: flex; align-items: center; gap: 10px; }
        .add-to-cart-btn { 
            padding: 12px 25px; 
            background-color: #007bff; 
            color: white; 
            border: none;
            border-radius: 4px; 
            font-weight: bold;
            cursor: pointer;
            transition: background-color 0.3s;
        }
        .back-button { 
            display: inline-block; 
            padding: 10px 20px; 
            background-color: #555; 
            color: white; 
            text-decoration: none; 
            border-radius: 4px; 
        }

        /* CSS THÔNG BÁO */
        .success-message {
            background-color: #d4edda;
            color: #155724;
            border: 1px solid #c3e6cb;
            padding: 15px;
            margin-bottom: 20px;
            border-radius: 4px;
            font-weight: bold;
            text-align: center;
        }
    </style>
</head>
<body>
    <% 
        Product product = (Product) request.getAttribute("product");
        NumberFormat currencyFormatter = NumberFormat.getCurrencyInstance(new Locale("vi", "VN")); 
        
        String added = request.getParameter("added");
        int cartCount = (Integer) request.getAttribute("cartCount");
    %>
    
    <div class="detail-container">
        
        <% if ("true".equals(added)) { %>
            <div class="success-message">
                ✅ Đã thêm sản phẩm **<%= product.getName() %>** vào giỏ hàng thành công! 
                (Giỏ hàng hiện có: **<%= cartCount %>** sản phẩm)
            </div>
        <% } %>
        
        <% if (product != null) { %>
            <% String formattedPrice = currencyFormatter.format(product.getPrice()); %>
        
            <div class="product-header">
                <h1><%=product.getName()%></h1>
                <p style="color: gray;">Danh mục: <%=product.getCategory()%> | Hãng: <%=product.getBrand()%></p>
            </div>
            
            <div class="product-info">
                <div class="product-image">
                    <img src="<%=product.getImageUrl()%>" alt="<%=product.getName()%>">
                </div>
                
                <div class="product-details">
                    <p class="price"><%=formattedPrice%></p>
                    
                    <h2>Thông số kỹ thuật:</h2>
                    <div class="specs">
                        <p><strong>ID sản phẩm:</strong> <%=product.getId()%></p>
                        <p><strong>Danh mục:</strong> <%=product.getCategory()%></p>
                        <p><strong>Hãng sản xuất:</strong> <%=product.getBrand()%></p>
                        <p><strong>Công suất:</strong> <%=product.getPower()%></p>
                        <p><strong>Đã bán:</strong> <%=product.getSalesCount()%> sản phẩm</p>
                        <p><strong>Tình trạng:</strong> Còn Hàng (Học tập)</p>
                    </div>
                    
                    <form method="POST" action="products">
                        <input type="hidden" name="id" value="<%=product.getId()%>">

                        <div class="quantity-selector">
                            <label>Số lượng cần mua:</label>
                            <div class="quantity-control">
                                <button type="button" class="qty-btn" onclick="changeDetailQuantity(-1)">-</button>
                                <input type="number" id="detail-quantity" name="quantity" class="qty-input" value="1" min="1" required>
                                <button type="button" class="qty-btn" onclick="changeDetailQuantity(1)">+</button>
                            </div>
                        </div>
                        
                        <div class="action-buttons">
                            
                            <a href="products" class="back-button">
                                < TRỞ LẠI DANH SÁCH
                            </a>

                            <button type="submit" class="add-to-cart-btn">
                                ➕ THÊM VÀO GIỎ HÀNG
                            </button>
                            
                        </div>
                    </form>
                    </div>
            </div>
        <% } else { %>
            <div class='detail-container'><h1>Lỗi: Không tìm thấy thông tin sản phẩm!</h1></div>
        <% } %>
    </div>

    <script>
        function changeDetailQuantity(change) {
            const qtyInput = document.getElementById('detail-quantity');
            let currentValue = parseInt(qtyInput.value);
            let newValue = currentValue + change;
            
            if (newValue < 1) {
                newValue = 1;
            }
            
            qtyInput.value = newValue;
        }
    </script>
</body>
</html>