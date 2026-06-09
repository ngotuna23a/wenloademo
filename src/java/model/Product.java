package model;

public class Product {
    private int id;
    private String name;
    private String brand;
    private String category;
    private int price;
    private String power;
    private String imageUrl;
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
        this.power = baseProduct.power;
        this.imageUrl = baseProduct.imageUrl;
        this.salesCount = baseProduct.salesCount;
        this.quantity = quantity;
    }

    // Getters
    public int getId() { return id; }
    public String getName() { return name; }
    public String getBrand() { return brand; }
    public String getCategory() { return category; }
    public int getPrice() { return price; }
    public String getPower() { return power; }
    public String getImageUrl() { return imageUrl; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public int getSalesCount() { return salesCount; }
}