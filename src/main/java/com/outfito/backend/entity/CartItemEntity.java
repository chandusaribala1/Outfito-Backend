package com.outfito.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "cart_items",
    uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "product_id", "size"}))
public class CartItemEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "user_id", nullable = false)
  private User user;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "product_id", nullable = false)
  private Product product;

  @Column(nullable = false, length = 20)
  private String size;

  @Column(nullable = false)
  private int quantity;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  protected CartItemEntity() {}

  public CartItemEntity(User user, Product product, String size, int quantity) {
    this.user = user;
    this.product = product;
    this.size = size;
    this.quantity = quantity;
  }

  public void addQuantity(int value) {
    quantity += value;
  }

  public void setQuantity(int value) {
    quantity = value;
  }

  public Long getId() {
    return id;
  }

  public User getUser() {
    return user;
  }

  public Product getProduct() {
    return product;
  }

  public String getSize() {
    return size;
  }

  public int getQuantity() {
    return quantity;
  }
}
