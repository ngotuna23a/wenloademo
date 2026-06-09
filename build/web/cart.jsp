<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="model.Product"%>
<%@page import="java.util.List"%>
<%@page import="java.text.NumberFormat"%>
<%@page import="java.util.Locale"%>

<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <title>Giỏ Hàng Của Bạn</title>
    <style>
        /* CSS CHUNG VÀ CƠ SỞ */
        body { font-family: Arial, sans-serif; background-color: #f4f4f4; margin: 0; padding: 15px; }
        .cart-container { 
            max-width: 70%; /* Độ rộng 70% */
            margin: 0 auto; 
            background-color: white; 
            padding: 20px; 
            border-radius: 6px; 
            box-shadow: 0 0 10px rgba(0,0,0,0.1); 
        }
        h1 { color: #ff5722; border-bottom: 2px solid #ff5722; padding-bottom: 8px; margin-bottom: 15px; font-size: 1.4em; } 
        .success-message { background-color: #d4edda; color: #155724; border: 1px solid #c3e6cb; padding: 10px; margin-bottom: 15px; border-radius: 4px; font-size: 0.9em; text-align: center; }

        /* HEADER CỘT (Đã tối ưu phân bổ width) */
        .cart-header { font-weight: bold; border-bottom: 1px solid #ccc; padding: 8px 0; display: flex; align-items: center; font-size: 0.85em; margin-bottom: 5px; }
        .cart-header > div { padding: 0 5px; }
        .cart-header .col-select { width: 30px; } 
        .cart-header .col-product { flex-grow: 1; margin-left: 10px; }
        .cart-header .col-price { width: 100px; text-align: right; } /* Fixed Width */
        .cart-header .col-qty { width: 120px; text-align: center; } /* Fixed Width */
        .cart-header .col-subtotal { width: 120px; text-align: right; } /* Fixed Width */
        .cart-header .col-action { width: 60px; text-align: center; }

        /* DÒNG SẢN PHẨM (Đảm bảo cấu trúc nội dung trùng khớp với Header) */
        .cart-item-wrapper { display: flex; align-items: center; border-bottom: 1px solid #eee; padding: 8px 0; gap: 10px; } 
        .cart-item-wrapper:last-of-type { border-bottom: none; }
        
        .item-checkbox { width: 30px; text-align: center; }
        
        .cart-item { 
            display: flex; 
            align-items: center; 
            flex-grow: 1; /* Cho phép nội dung sản phẩm chiếm hết không gian còn lại */
        }
        
        .item-image img { width: 40px; height: 40px; object-fit: contain; border: 1px solid #eee; border-radius: 3px; margin-right: 10px; }
        .item-details { flex-grow: 1; }
        .item-details h3 { margin: 0; font-size: 0.95em; color: #333; }
        
        /* CONTAINER CHO CÁC CỘT GIÁ TRỊ (RẤT QUAN TRỌNG ĐỂ CĂN CHỈNH) */
        .item-value-group { 
            display: flex; 
            align-items: center; 
            flex-shrink: 0; /* KHÔNG CHO CÁC CỘT NÀY BỊ CO */
            margin-left: auto; /* Đẩy nhóm giá trị sang phải */
        }
        
        /* CÁC CỘT GIÁ TRỊ CỐ ĐỊNH */
        .value-price { width: 100px; text-align: right; font-size: 0.85em; margin-right: 20px; }
        .value-qty-control { width: 120px; text-align: center; margin-right: 5px; } 
        .value-subtotal { width: 120px; text-align: right; font-weight: bold; color: #ff5722; font-size: 0.9em; margin-right: 20px; }
        .value-action { width: 60px; text-align: center; }

        /* CONTROL SỐ LƯỢNG */
        .quantity-control { display: flex; align-items: center; border: 1px solid #ccc; border-radius: 4px; width: 80px; margin: 0 auto; overflow: hidden; flex-shrink: 0; } /* Đã bỏ bo tròn mạnh */
        .qty-btn { background-color: #f0f0f0; border: none; padding: 3px 6px; cursor: pointer; font-size: 0.9em; font-weight: bold; line-height: 1; }
        .qty-input { width: 25px; padding: 3px 0; text-align: center; border: none; font-weight: bold; font-size: 0.85em; -moz-appearance: textfield; }
        .col-action { width: 60px; text-align: center; } /* Giữ lại để căn chỉnh */


        /* NÚT XÓA */
        .delete-button { background-color: #dc3545; color: white; border: none; padding: 4px 8px; border-radius: 3px; cursor: pointer; text-decoration: none; font-size: 0.8em; }
        
        /* FOOTER & MUA HÀNG */
        .cart-footer { margin-top: 20px; padding-top: 15px; border-top: 2px solid #ff5722; display: flex; justify-content: space-between; align-items: center; }
        .cart-total { text-align: right; }
        .cart-total h2 { margin: 0; font-size: 1.3em; color: #333; }
        .checkout-button { padding: 10px 20px; background-color: #28a745; color: white; border: none; border-radius: 4px; font-size: 1em; font-weight: bold; cursor: pointer; }

        .empty-cart { text-align: center; color: gray; padding: 30px 0; }
        
        /* NÚT BACK VÀO TRANG CHỦ */
        .back-link-container { text-align: center; padding-top: 20px; }
        .back-link { display: inline-block; margin-top: 10px; color: #007bff; text-decoration: none; font-size: 1em; padding: 8px 15px; border: 1px solid #007bff; border-radius: 4px; }
        .back-link:hover { background-color: #eaf5ff; }
        
    </style>
    <script>
        // Hàm định dạng tiền tệ
        const formatter = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND', });
        
        // Hàm tính toán và cập nhật tổng tiền hàng đã chọn (Subtotal)
        function calculateTotal() {
            let total = 0;
            const form = document.getElementById('checkout-form'); 
            if (!form) return; 

            const checkboxes = form.querySelectorAll('input[name="selected_items"]:checked');
            
            checkboxes.forEach(checkbox => {
                const itemId = checkbox.value;
                const priceElement = document.getElementById('price-value-' + itemId);
                const quantityElement = document.getElementById('qty-input-' + itemId);
                
                if (priceElement && quantityElement) {
                    const priceStr = priceElement.getAttribute('data-price');
                    const quantity = parseInt(quantityElement.value);
                    const price = parseInt(priceStr);
                    
                    if (!isNaN(price) && !isNaN(quantity)) {
                        total += price * quantity;
                    }
                }
            });
            
            document.getElementById('total-amount').textContent = formatter.format(total);
        }

        // Hàm cập nhật giá trị Thành tiền cho một sản phẩm cụ thể
        function updateItemSubtotal(itemId, quantity) {
            const priceElement = document.getElementById('price-value-' + itemId);
            const subtotalElement = document.getElementById('subtotal-value-' + itemId); 
            
            if (priceElement && subtotalElement) {
                const price = parseInt(priceElement.getAttribute('data-price'));
                const subtotal = price * quantity;
                subtotalElement.textContent = formatter.format(subtotal);
            }
        }
        
        // Hàm cập nhật số lượng và tính toán lại tổng tiền
        function updateQuantity(itemId, change) {
            const qtyInput = document.getElementById('qty-input-' + itemId);
            let currentValue = parseInt(qtyInput.value);
            let newValue = currentValue + change;
            
            if (newValue < 1) {
                newValue = 1;
            }
            
            qtyInput.value = newValue;
            
            updateItemSubtotal(itemId, newValue);
            calculateTotal();
        }
        
        // Script cho Chọn tất cả
        function toggleSelectAll(source) {
            checkboxes = document.getElementsByName('selected_items');
            for(var i=0, n=checkboxes.length; i<n; i++) {
                checkboxes[i].checked = source.checked;
            }
            calculateTotal();
        }

        document.addEventListener('DOMContentLoaded', function() {
            if (document.getElementById('checkout-form')) {
                calculateTotal();
            }
            
            document.querySelectorAll('input[name="selected_items"]').forEach(checkbox => {
                checkbox.addEventListener('change', calculateTotal);
            });

            // Gắn sự kiện cho checkbox 'Chọn tất cả'
            const selectAllCheckbox = document.getElementById('select-all');
            if (selectAllCheckbox) {
                selectAllCheckbox.addEventListener('change', function() {
                    toggleSelectAll(this);
                });
            }
        });
    </script>
</head>
<body>
    <div class="cart-container">
        <h1>🛒 Giỏ Hàng Của Tôi</h1>
        
        <%
            String checkoutStatus = request.getParameter("checkout");
            if ("success".equals(checkoutStatus)) {
        %>
                <div class="success-message">
                    🎉 Mua hàng thành công! Các sản phẩm đã chọn đã được xử lý.
                </div>
        <%
            }

            List<Product> cart = (List<Product>) session.getAttribute("cart");
            NumberFormat currencyFormatter = NumberFormat.getCurrencyInstance(new Locale("vi", "VN")); 
            
            if (cart == null || cart.isEmpty()) {
        %>
                <div class="empty-cart">
                    <p>Giỏ hàng của bạn hiện đang trống.</p>
                </div>
        <%
            } else {
        %>
            
            <form method="GET" action="products" id="checkout-form">
                <input type="hidden" name="action" value="checkout">
            
                <div class="cart-header">
                    <div class="col-select"></div> 
                    <div class="col-product">
                        <input type="checkbox" id="select-all" checked style="margin-right: 5px;">
                        Sản phẩm
                    </div>
                    <div class="col-price">Đơn giá</div>
                    <div class="col-qty">Số lượng</div>
                    <div class="col-subtotal">Thành tiền</div>
                    <div class="col-action"></div> </div>

                <%
                    for (Product item : cart) {
                        long subTotal = (long)item.getPrice() * item.getQuantity();
                %>
                        <div class="cart-item-wrapper">
                            
                            <div class="col-select">
                                <input type="checkbox" name="selected_items" value="<%=item.getId()%>" checked>
                            </div>
                            
                            <div class="cart-item">
                                
                                <div class="item-image">
                                    <img src="<%=item.getImageUrl()%>" alt="<%=item.getName()%>" class="item-image">
                                </div>
                                <div class="item-details">
                                    <h3><%=item.getName()%></h3>
                                </div>
                                
                                <div class="item-value-group">
                                
                                    <div class="value-price" id="price-value-<%=item.getId()%>" data-price="<%=item.getPrice()%>">
                                        <%=currencyFormatter.format(item.getPrice())%>
                                    </div>
                                    
                                    <div class="value-qty-control">
                                        <div class="quantity-control">
                                            <button type="button" class="qty-btn" onclick="updateQuantity(<%=item.getId()%>, -1)">-</button>
                                            <input type="number" id="qty-input-<%=item.getId()%>" value="<%=item.getQuantity()%>" min="1" class="qty-input" readonly>
                                            <button type="button" class="qty-btn" onclick="updateQuantity(<%=item.getId()%>, 1)">+</button>
                                        </div>
                                    </div>
                                    
                                    <div class="value-subtotal" id="subtotal-value-<%=item.getId()%>">
                                        <%=currencyFormatter.format(subTotal)%>
                                    </div>

                                    <div class="value-action">
                                        <a href="products?action=remove&id=<%=item.getId()%>" class="delete-button">Xóa</a>
                                    </div>
                                </div>
                                
                            </div>
                        </div>
                <%
                    }
                %>
                
                <div class="cart-footer">
                    <div class="cart-total">
                        <h2>Tổng tiền hàng đã chọn: <span id="total-amount">0 ₫</span></h2>
                    </div>
                    <button type="submit" class="checkout-button">
                        MUA HÀNG
                    </button>
                </div>
            </form>
        <%
            }
        %>
        
        <div class="back-link-container">
             <a href="products" class="back-link">← Tiếp tục mua sắm</a>
        </div>
    </div>
</body>
</html>