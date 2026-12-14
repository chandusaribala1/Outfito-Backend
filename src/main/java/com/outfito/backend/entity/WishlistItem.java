package com.outfito.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "wishlist_items",
    uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "product_id"}))
public class WishlistItem {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "user_id", nullable = false)
  private User user;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "product_id", nullable = false)
  private Product product;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  protected WishlistItem() {}

  public WishlistItem(User user, Product product) {
    this.user = user;
    this.product = product;
  }

  public Long getId() {
    return id;
  }

  public Product getProduct() {
    return product;
  }
}
