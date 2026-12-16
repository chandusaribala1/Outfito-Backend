package com.outfito.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "replacements")
public class ReplacementRecord {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "order_id", nullable = false)
  private OrderEntity order;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "user_id", nullable = false)
  private User user;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "order_item_id")
  private OrderItemEntity item;

  @Column(nullable = false, length = 20)
  private String status;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  protected ReplacementRecord() {}

  public ReplacementRecord(OrderEntity order, OrderItemEntity item, User user) {
    this.order = order;
    this.item = item;
    this.user = user;
    this.status = "REQUESTED";
  }

  public Long getId() { return id; }
  public OrderItemEntity getItem() { return item; }
  public String getStatus() { return status; }
  public Instant getCreatedAt() { return createdAt; }
}
