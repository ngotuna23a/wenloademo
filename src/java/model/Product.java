package model;

import java.util.LinkedHashMap;
import java.util.Map;

public class Product implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    public static final int MAX_QUANTITY = 999;
    private int id;
    private String name;
    private String brand;
    private String category;
    private int price;
    private int discountPercent;
    private String power;
    private String imageUrl;
    private String description;
    private String specs;
    private String gallery;
    private int stock = 20;
    private int quantity; 
    private int salesCount; 

    // Constructor chuẩn (load từ DB)
    public Product(int id, String name, String brand, String category, int price, String power, String imageUrl, int salesCount) {
        this.id = id;
        this.name = name;
        this.brand = brand;
        this.category = category;
        this.price = price;
        this.power = power;
        this.imageUrl = imageUrl;
        this.salesCount = salesCount; 
        this.quantity = 0; 
    }
    
    // Constructor cho Giỏ hàng
    public Product(Product baseProduct, int quantity) {
        this.id = baseProduct.id;
        this.name = baseProduct.name;
        this.brand = baseProduct.brand;
        this.category = baseProduct.category;
        this.price = baseProduct.price;
        this.discountPercent = baseProduct.discountPercent;
        this.power = baseProduct.power;
        this.imageUrl = baseProduct.imageUrl;
        this.applyContent(baseProduct.description, baseProduct.specs, baseProduct.gallery);
        this.stock = baseProduct.stock;
        this.salesCount = baseProduct.salesCount;
        setQuantity(quantity);
    }

    // Getters
    public int getId() { return id; }
    public String getName() { return name; }
    public String getBrand() { return brand; }
    public String getCategory() { return category; }
    public int getPrice() { return discountedPrice(price, discountPercent); }
    public int getOriginalPrice() { return price; }
    public int getDiscountPercent() { return discountPercent; }
    public void setDiscountPercent(int discountPercent) {
        if (discountPercent < 0 || discountPercent > 100)
            throw new IllegalArgumentException("Khuyến mãi phải từ 0 đến 100%.");
        this.discountPercent = discountPercent;
    }
    public static int discountedPrice(int originalPrice, int discountPercent) {
        if (originalPrice < 0 || discountPercent < 0 || discountPercent > 100)
            throw new IllegalArgumentException("Giá hoặc khuyến mãi không hợp lệ.");
        return (int) ((long) originalPrice * (100 - discountPercent) / 100);
    }
    public int getStock() { return stock; }
    public void setStock(int stock) {
        if (stock < 0) throw new IllegalArgumentException("Tồn kho phải từ 0");
        this.stock = stock;
    }
    public void applyContent(String description, String specs, String gallery) {
        this.description = description;
        this.specs = specs;
        this.gallery = gallery;
    }
    public String getPower() { return CatalogContent.power(id, power); }
    public String getImageUrl() { return getGallery()[0]; }
    public String[] getGallery() {
        if (gallery != null && !gallery.isBlank()) {
            String[] images = gallery.lines().map(String::trim).filter(s -> !s.isEmpty())
                    .distinct().toArray(String[]::new);
            if (images.length > 0) return images;
        }
        if (!CatalogContent.has(id)) return new String[] {imageUrl};
        String prefix = "images/product-" + id;
        // Older seeds stored the mismatched anhN images. Preserve any administrator replacement.
        String cover = imageUrl == null || imageUrl.matches("images/anh[0-9]+\\.[a-zA-Z]+")
                ? prefix + ".webp" : imageUrl;
        return new String[] {cover, prefix + "-2.webp", prefix + "-3.webp"};
    }
    public String getDescription() {
        return description == null || description.isBlank() ? CatalogContent.description(id) : description;
    }
    public String getSummary() { return getDescription().split("\\R\\s*\\R", 2)[0]; }
    public Map<String, String> getSpecifications() {
        String lines = specs == null || specs.isBlank() ? CatalogContent.specifications(id) : specs;
        Map<String, String> result = new LinkedHashMap<>();
        for (String line : lines.lines().toList()) {
            int split = line.indexOf(':');
            if (split > 0 && split < line.length() - 1) {
                result.put(line.substring(0, split).trim(), line.substring(split + 1).trim());
            }
        }
        return result;
    }
    public String getSourceUrl() { return CatalogContent.source(id); }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) {
        if (quantity < 1 || quantity > MAX_QUANTITY) {
            throw new IllegalArgumentException("Số lượng phải từ 1 đến " + MAX_QUANTITY);
        }
        this.quantity = quantity;
    }
    public int getSalesCount() { return salesCount; }
}
