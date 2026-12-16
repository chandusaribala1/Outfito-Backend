package com.outfito.backend.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "order_items")
public class OrderItemEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "order_id", nullable = false)
  private OrderEntity order;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "vendor_id")
  private User vendor;

  @Enumerated(EnumType.STRING)
  @Column(name = "tracking_status", nullable = false, length = 20)
  private TrackingStatus trackingStatus = TrackingStatus.CONFIRMED;

  @Column(name = "product_id", nullable = false, length = 50)
  private String productId;

  @Column(nullable = false, length = 150)
  private String name;

  @Column(nullable = false, length = 100)
  private String brand;

  @Column(nullable = false, length = 20)
  private String category;

  @Column(nullable = false, length = 255)
  private String image;

  @Column(nullable = false, precision = 10, scale = 2)
  private BigDecimal price;

  @Column(name = "sale_price", nullable = false, precision = 10, scale = 2)
  private BigDecimal salePrice;

  @Column(nullable = false, length = 20)
  private String size;

  @Column(nullable = false)
  private int quantity;

  @Column(name = "expected_delivery_date")
  private LocalDate expectedDeliveryDate;

  @Column(name = "delivered_at")
  private LocalDate deliveredAt;

  protected OrderItemEntity() {}

  public OrderItemEntity(
      String productId,
      String name,
      String brand,
      String category,
      String image,
      BigDecimal price,
      BigDecimal salePrice,
      String size,
      int quantity) {
    this.productId = productId;
    this.name = name;
    this.brand = brand;
    this.category = category;
    this.image = image;
    this.price = price;
    this.salePrice = salePrice;
    this.size = size;
    this.quantity = quantity;
  }

  public void setOrder(OrderEntity order) {
    this.order = order;
  }

  public void setVendor(User vendor) {
    this.vendor = vendor;
  }

  public User getVendor() {
    return vendor;
  }

  public TrackingStatus getTrackingStatus() {
    return trackingStatus;
  }

  public void setTrackingStatus(TrackingStatus trackingStatus) {
    this.trackingStatus = trackingStatus;
  }

  public enum TrackingStatus {
    CONFIRMED,
    SHIPPED,
    DELIVERED,
    CANCELLED
  }

  public Long getId() {
    return id;
  }

  public String getProductId() {
    return productId;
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

  public String getImage() {
    return image;
  }

  public BigDecimal getPrice() {
    return price;
  }

  public BigDecimal getSalePrice() {
    return salePrice;
  }

  public String getSize() {
    return size;
  }

  public int getQuantity() {
    return quantity;
  }

  public LocalDate getExpectedDeliveryDate() { return expectedDeliveryDate; }
  public void setExpectedDeliveryDate(LocalDate date) { expectedDeliveryDate = date; }
  public LocalDate getDeliveredAt() { return deliveredAt; }
  public void setDeliveredAt(LocalDate date) { deliveredAt = date; }
}
