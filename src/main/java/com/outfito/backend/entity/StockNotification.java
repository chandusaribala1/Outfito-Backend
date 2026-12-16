package com.outfito.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "stock_notifications", uniqueConstraints =
    @UniqueConstraint(columnNames = {"user_id", "product_id"}))
public class StockNotification {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;
  @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "user_id", nullable = false)
  private User user;
  @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "product_id", nullable = false)
  private Product product;
  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();
  @Column(name = "notified_at") private Instant notifiedAt;
  @Column(name = "read_at") private Instant readAt;

  protected StockNotification() {}
  public StockNotification(User user, Product product) { this.user = user; this.product = product; }
  public Long getId() { return id; }
  public User getUser() { return user; }
  public Product getProduct() { return product; }
  public Instant getNotifiedAt() { return notifiedAt; }
  public Instant getReadAt() { return readAt; }
  public void publish(Instant at) { notifiedAt = at; readAt = null; }
  public void reset() { notifiedAt = null; readAt = null; createdAt = Instant.now(); }
  public void markRead(Instant at) { readAt = at; }
}
