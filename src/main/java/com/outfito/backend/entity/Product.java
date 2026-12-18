package com.outfito.backend.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "products")
public class Product {
  @Id
  @Column(length = 50)
  private String id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "vendor_id")
  private User vendor;

  @Column(nullable = false, length = 150)
  private String name;

  @Column(nullable = false, length = 100)
  private String brand;

  @Column(nullable = false, length = 20)
  private String category;

  @Column(nullable = false, length = 50)
  private String subcategory;

  @Column(nullable = false, columnDefinition = "text")
  private String description;

  @Column(nullable = false, precision = 10, scale = 2)
  private BigDecimal price;

  @Column(name = "sale_price", nullable = false, precision = 10, scale = 2)
  private BigDecimal salePrice;

  @Column(nullable = false, precision = 2, scale = 1)
  private BigDecimal rating;

  @org.hibernate.annotations.BatchSize(size = 100)
  @ElementCollection
  @CollectionTable(name = "product_sizes", joinColumns = @JoinColumn(name = "product_id"))
  @OrderColumn(name = "sort_order")
  @Column(name = "size", nullable = false, length = 20)
  private List<String> sizes = new ArrayList<>();

  @Column(nullable = false, length = 255)
  private String image;

  @Column(name = "is_new", nullable = false)
  private boolean newArrival;

  @Column(nullable = false)
  private boolean featured;

  @Column(name = "stock_quantity", nullable = false)
  private int stockQuantity;

  @Column(name = "delivery_days", nullable = false)
  private int deliveryDays = 5;

  @Version
  @Column(nullable = false)
  private Long version = 0L;

  @Column(name = "created_at", nullable = false)
  // LEARNING NOTE: Instant is an absolute timestamp that maps to PostgreSQL TIMESTAMPTZ.
  private Instant createdAt = Instant.now();

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  protected Product() {}

  public Product(
      String id,
      String name,
      String brand,
      String category,
      String subcategory,
      String description,
      BigDecimal price,
      BigDecimal salePrice,
      BigDecimal rating,
      List<String> sizes,
      String image,
      boolean newArrival,
      boolean featured,
      int stockQuantity) {
    this.id = id;
    this.name = name;
    this.brand = brand;
    this.category = category;
    this.subcategory = subcategory;
    this.description = description;
    this.price = price;
    this.salePrice = salePrice;
    this.rating = rating;
    this.sizes = new ArrayList<>(sizes);
    this.image = image;
    this.newArrival = newArrival;
    this.featured = featured;
    this.stockQuantity = stockQuantity;
  }

  public void update(Product p) {
    name = p.name;
    brand = p.brand;
    category = p.category;
    subcategory = p.subcategory;
    description = p.description;
    price = p.price;
    salePrice = p.salePrice;
    rating = p.rating;
    sizes = new ArrayList<>(p.sizes);
    image = p.image;
    newArrival = p.newArrival;
    featured = p.featured;
    stockQuantity = p.stockQuantity;
    updatedAt = Instant.now();
  }

  public void setVendor(User vendor) {
    this.vendor = vendor;
  }

  public User getVendor() {
    return vendor;
  }

  public void reduceStock(int amount) {
    if (amount < 0 || stockQuantity < amount)
      throw new IllegalArgumentException("Stock cannot become negative.");
    stockQuantity -= amount;
  }

  public void restoreStock(int amount) {
    if (amount < 0) throw new IllegalArgumentException("Restored quantity must not be negative.");
    stockQuantity += amount;
  }

  public String getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public String getBrand() {
    return brand;
  }

  public String getCategory() {
    return category;
  }

  public String getSubcategory() {
    return subcategory;
  }

  public String getDescription() {
    return description;
  }

  public BigDecimal getPrice() {
    return price;
  }

  public BigDecimal getSalePrice() {
    return salePrice;
  }

  public BigDecimal getRating() {
    return rating;
  }

  public List<String> getSizes() {
    return sizes.isEmpty() ? List.of("Standard") : sizes;
  }

  public String getImage() {
    return image;
  }

  public boolean isNewArrival() {
    return newArrival;
  }

  public boolean isFeatured() {
    return featured;
  }

  public int getStockQuantity() {
    return stockQuantity;
  }

  public int getDeliveryDays() { return deliveryDays; }

  public void setDeliveryDays(int deliveryDays) { this.deliveryDays = deliveryDays; }

  public Long getVersion() {
    return version;
  }
}
