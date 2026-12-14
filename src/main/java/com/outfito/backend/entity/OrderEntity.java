package com.outfito.backend.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
public class OrderEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "user_id", nullable = false)
  private User user;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private OrderStatus status;

  @Column(nullable = false, precision = 10, scale = 2)
  private BigDecimal subtotal;

  @Column(name = "shipping_fee", nullable = false, precision = 10, scale = 2)
  private BigDecimal shippingFee;

  @Column(nullable = false, precision = 10, scale = 2)
  private BigDecimal total;

  @Column(name = "payment_status", nullable = false, length = 20)
  private String paymentStatus;

  @Column(name = "payment_reference", length = 100)
  private String paymentReference;

  @Column(name = "ship_full_name", nullable = false, length = 100)
  private String shipFullName;

  @Column(name = "ship_mobile", nullable = false, length = 10)
  private String shipMobile;

  @Column(name = "ship_address_line", nullable = false, length = 255)
  private String shipAddressLine;

  @Column(name = "ship_city", nullable = false, length = 100)
  private String shipCity;

  @Column(name = "ship_state", nullable = false, length = 100)
  private String shipState;

  @Column(name = "ship_postal_code", nullable = false, length = 6)
  private String shipPostalCode;

  @Column(name = "created_at", nullable = false)
  // LEARNING NOTE: Instant is an absolute timestamp that maps to PostgreSQL TIMESTAMPTZ.
  private Instant createdAt = Instant.now();

  @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<OrderItemEntity> items = new ArrayList<>();

  protected OrderEntity() {}

  public OrderEntity(
      User user,
      OrderStatus status,
      BigDecimal subtotal,
      BigDecimal shippingFee,
      BigDecimal total,
      Address address) {
    this.user = user;
    this.status = status;
    this.subtotal = subtotal;
    this.shippingFee = shippingFee;
    this.total = total;
    this.paymentStatus = "PENDING";
    this.shipFullName = address.fullName();
    this.shipMobile = address.mobile();
    this.shipAddressLine = address.addressLine();
    this.shipCity = address.city();
    this.shipState = address.state();
    this.shipPostalCode = address.postalCode();
  }

  public void addItem(OrderItemEntity item) {
    items.add(item);
    item.setOrder(this);
  }

  public void markPaid(String ref) {
    paymentStatus = "PAID";
    paymentReference = ref;
  }

  public void cancel() {
    status = OrderStatus.CANCELLED;
    paymentStatus = "REFUNDED";
    items.forEach(item -> item.setTrackingStatus(OrderItemEntity.TrackingStatus.CANCELLED));
  }

  public void setStatus(OrderStatus status) {
    this.status = status;
    OrderItemEntity.TrackingStatus itemStatus =
        OrderItemEntity.TrackingStatus.valueOf(status.name());
    items.forEach(item -> item.setTrackingStatus(itemStatus));
  }

  public void updateStatusFromItems() {
    if (!items.isEmpty()
        && items.stream()
            .allMatch(i -> i.getTrackingStatus() == OrderItemEntity.TrackingStatus.CANCELLED)) {
      status = OrderStatus.CANCELLED;
    } else if (!items.isEmpty()
        && items.stream()
            .allMatch(i -> i.getTrackingStatus() == OrderItemEntity.TrackingStatus.DELIVERED)) {
      status = OrderStatus.DELIVERED;
    } else if (items.stream()
        .anyMatch(
            i ->
                i.getTrackingStatus() == OrderItemEntity.TrackingStatus.SHIPPED
                    || i.getTrackingStatus() == OrderItemEntity.TrackingStatus.DELIVERED)) {
      status = OrderStatus.SHIPPED;
    } else {
      status = OrderStatus.CONFIRMED;
    }
  }

  public Long getId() {
    return id;
  }

  public User getUser() {
    return user;
  }

  public OrderStatus getStatus() {
    return status;
  }

  public BigDecimal getSubtotal() {
    return subtotal;
  }

  public BigDecimal getShippingFee() {
    return shippingFee;
  }

  public BigDecimal getTotal() {
    return total;
  }

  public String getPaymentStatus() {
    return paymentStatus;
  }

  public String getPaymentReference() {
    return paymentReference;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public List<OrderItemEntity> getItems() {
    return items;
  }

  public Address getAddress() {
    return new Address(
        shipFullName, shipMobile, shipAddressLine, shipCity, shipState, shipPostalCode);
  }

  public enum OrderStatus {
    CONFIRMED,
    SHIPPED,
    DELIVERED,
    CANCELLED
  }

  public record Address(
      String fullName,
      String mobile,
      String addressLine,
      String city,
      String state,
      String postalCode) {}
}
