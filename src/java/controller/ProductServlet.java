package controller;

import model.Product;
import model.ProductDAO;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.servlet.RequestDispatcher;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.util.stream.Collectors;

@WebServlet("/products") 
public class ProductServlet extends HttpServlet {
    private ProductDAO productDAO;

    @Override
    public void init() throws ServletException {
        productDAO = new ProductDAO();
    }
    
    // Xử lý thêm vào giỏ hàng (Form gửi bằng POST)
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession();
        List<Product> cart = (List<Product>) session.getAttribute("cart");
        
        String idParam = request.getParameter("id");
        String quantityParam = request.getParameter("quantity");
        
        try {
            int productId = Integer.parseInt(idParam);
            int quantity = Integer.parseInt(quantityParam);
            
            if (quantity <= 0) {
                response.sendRedirect("products?id=" + productId + "&error=quantity");
                return;
            }
            
            Product productToAdd = productDAO.getProductById(productId);
            
            if (productToAdd != null) {
                boolean found = false;
                
                // 1. Kiểm tra và CẬP NHẬT số lượng
                for (Product item : cart) {
                    if (item.getId() == productId) {
                        item.setQuantity(item.getQuantity() + quantity);
                        found = true;
                        break;
                    }
                }
                
                // 2. Nếu chưa có, thêm sản phẩm mới
                if (!found) {
                    Product newItem = new Product(productToAdd, quantity); 
                    cart.add(newItem);
                }
                
                response.sendRedirect("products?id=" + productId + "&added=true");
                return; 
            }
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Tham số không hợp lệ.");
        }
    }

    // Xử lý hiển thị, xóa giỏ hàng, và MUA HÀNG (GET request)
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        request.setCharacterEncoding("UTF-8");
        
        HttpSession session = request.getSession();
        List<Product> cart = (List<Product>) session.getAttribute("cart");
        if (cart == null) {
            cart = new ArrayList<>();
            session.setAttribute("cart", cart);
        }
        
        String action = request.getParameter("action");
        String idParam = request.getParameter("id");
        
        if (action != null) {
            
            if (action.equals("remove") && idParam != null) {
                // Xóa khỏi giỏ hàng
                try {
                    int productId = Integer.parseInt(idParam);
                    for (int i = 0; i < cart.size(); i++) {
                        if (cart.get(i).getId() == productId) {
                            cart.remove(i);
                            break; 
                        }
                    }
                } catch (NumberFormatException e) { /* Bỏ qua */ }
                response.sendRedirect("cart.jsp");
                return;
                
            } else if (action.equals("checkout")) {
                // XỬ LÝ MUA HÀNG (CHECKOUT)
                String[] selectedIds = request.getParameterValues("selected_items");
                
                if (selectedIds != null) {
                    List<Product> itemsToRemove = new ArrayList<>();
                    
                    for (String sId : selectedIds) {
                        try {
                            int checkoutId = Integer.parseInt(sId);
                            for (Product item : cart) {
                                if (item.getId() == checkoutId && !itemsToRemove.contains(item)) {
                                    itemsToRemove.add(item);
                                    // CẬP NHẬT SỐ LƯỢNG ĐÃ BÁN VÀO DB
                                    productDAO.updateSalesCount(item.getId(), item.getQuantity()); 
                                    break; 
                                }
                            }
                        } catch (NumberFormatException e) { /* Bỏ qua ID lỗi */ }
                    }
                    
                    cart.removeAll(itemsToRemove);
                    response.sendRedirect("cart.jsp?checkout=success");
                    return;
                }
            }
        }
        
        // --- CHẾ ĐỘ HIỂN THỊ ---
        
        // Lấy Top Bán Chạy và đặt vào request
        List<Product> topSelling = productDAO.getTopSellingProducts(4);
        request.setAttribute("topSelling", topSelling); 
        
        // Đặt số lượng giỏ hàng vào request
        request.setAttribute("cartCount", cart.stream().mapToInt(Product::getQuantity).sum()); 
        
        if (idParam != null && !idParam.isEmpty()) {
            // A. HIỂN THỊ CHI TIẾT SẢN PHẨM
            try {
                int productId = Integer.parseInt(idParam);
                Product product = productDAO.getProductById(productId);
                
                if (product != null) {
                    request.setAttribute("product", product);
                    request.getRequestDispatcher("/product_detail.jsp").forward(request, response);
                } else {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND, "Không tìm thấy sản phẩm này.");
                }
            } catch (NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "ID sản phẩm không hợp lệ.");
            }
            
        } else {
            // B. HIỂN THỊ DANH SÁCH SẢN PHẨM
            String brandFilter = request.getParameter("brand_filter");
            String categoryFilter = request.getParameter("category_filter"); 
            String searchKeyword = request.getParameter("search_keyword");
            String sortOrder = request.getParameter("sort_order");
            
            var productList = productDAO.getProducts(brandFilter, categoryFilter, searchKeyword, sortOrder);
            
            request.setAttribute("productList", productList);
            request.setAttribute("currentBrandFilter", brandFilter);
            request.setAttribute("currentCategoryFilter", categoryFilter);
            request.setAttribute("currentSearchKeyword", searchKeyword);
            request.setAttribute("currentSortOrder", sortOrder);
            
            request.getRequestDispatcher("/product_list.jsp").forward(request, response);
        }
    }
}