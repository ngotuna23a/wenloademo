package model;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ProductDAO {
    private static final String JDBC_URL = "jdbc:mysql://localhost:3306/webloa?useUnicode=true&characterEncoding=UTF-8";
    private static final String JDBC_USER = "root";
    private static final String JDBC_PASSWORD = "";
    
    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.out.println("Lỗi: Không tìm thấy Driver MySQL JDBC!");
            e.printStackTrace();
        }
    }

    // Hàm hỗ trợ tạo đối tượng Product từ ResultSet
    private Product createProductFromResultSet(ResultSet rs) throws SQLException {
        return new Product(
            rs.getInt("id"),
            rs.getString("name"),
            rs.getString("brand"),
            rs.getString("category"),
            rs.getInt("price"),
            rs.getString("power"),
            rs.getString("image_url"),
            rs.getInt("sales_count")
        );
    }
    
    // Lấy danh sách sản phẩm (có lọc, tìm kiếm, sắp xếp)
    public List<Product> getProducts(String brandFilter, String categoryFilter, String searchKeyword, String sortOrder) {
        List<Product> productList = new ArrayList<>();
        int paramIndex = 1;
        
        try (Connection connection = DriverManager.getConnection(JDBC_URL, JDBC_USER, JDBC_PASSWORD)) {
            
            String sql = "SELECT id, name, brand, category, price, power, image_url, sales_count FROM products WHERE 1=1";
            
            if (categoryFilter != null && !categoryFilter.isEmpty()) { sql += " AND category = ?"; }
            if (brandFilter != null && !brandFilter.isEmpty()) { sql += " AND brand = ?"; }
            if (searchKeyword != null && !searchKeyword.isEmpty()) { sql += " AND name LIKE ?"; }
            
            String orderBy = " ORDER BY price ";
            if ("asc".equals(sortOrder)) { orderBy += "ASC"; } 
            else { orderBy += "DESC"; }
            sql += orderBy;
            
            try (PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
                
                if (categoryFilter != null && !categoryFilter.isEmpty()) { preparedStatement.setString(paramIndex++, categoryFilter); }
                if (brandFilter != null && !brandFilter.isEmpty()) { preparedStatement.setString(paramIndex++, brandFilter); }
                if (searchKeyword != null && !searchKeyword.isEmpty()) { preparedStatement.setString(paramIndex++, "%" + searchKeyword + "%"); }

                try (ResultSet rs = preparedStatement.executeQuery()) {
                    while (rs.next()) {
                        productList.add(createProductFromResultSet(rs));
                    }
                }
            }
        } catch (SQLException e) {
            System.out.println("Lỗi truy vấn danh sách sản phẩm!");
            e.printStackTrace();
        }
        return productList;
    }
    
    // Lấy chi tiết sản phẩm theo ID
    public Product getProductById(int productId) {
        Product product = null;
        String sql = "SELECT id, name, brand, category, price, power, image_url, sales_count FROM products WHERE id = ?";
        
        try (Connection connection = DriverManager.getConnection(JDBC_URL, JDBC_USER, JDBC_PASSWORD);
             PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            
            preparedStatement.setInt(1, productId);
            
            try (ResultSet rs = preparedStatement.executeQuery()) {
                if (rs.next()) {
                    product = createProductFromResultSet(rs);
                }
            }
        } catch (SQLException e) {
            System.out.println("Lỗi truy vấn chi tiết sản phẩm!");
            e.printStackTrace();
        }
        return product;
    }
    
    // Phương thức: Tăng số lượng đã bán khi MUA HÀNG
    public void updateSalesCount(int productId, int quantitySold) {
        String sql = "UPDATE products SET sales_count = sales_count + ? WHERE id = ?";
        try (Connection connection = DriverManager.getConnection(JDBC_URL, JDBC_USER, JDBC_PASSWORD);
             PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            
            preparedStatement.setInt(1, quantitySold);
            preparedStatement.setInt(2, productId);
            preparedStatement.executeUpdate();
            
        } catch (SQLException e) {
            System.out.println("Lỗi cập nhật sales_count!");
            e.printStackTrace();
        }
    }
    
    // Phương thức: Lấy Top Bán Chạy
    public List<Product> getTopSellingProducts(int limit) {
        List<Product> topList = new ArrayList<>();
        String sql = "SELECT id, name, brand, category, price, power, image_url, sales_count FROM products ORDER BY sales_count DESC LIMIT ?";
        
        try (Connection connection = DriverManager.getConnection(JDBC_URL, JDBC_USER, JDBC_PASSWORD);
             PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            
            preparedStatement.setInt(1, limit);
            try (ResultSet rs = preparedStatement.executeQuery()) {
                while(rs.next()) {
                    topList.add(createProductFromResultSet(rs));
                }
            }
        } catch (SQLException e) {
            System.out.println("Lỗi truy vấn Top Selling!");
            e.printStackTrace();
        }
        return topList;
    }
}