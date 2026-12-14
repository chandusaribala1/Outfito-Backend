package com.outfito.backend.service;

import com.outfito.backend.client.PaymentClient;
import com.outfito.backend.config.AppProperties;
import com.outfito.backend.dto.*;
import com.outfito.backend.entity.*;
import com.outfito.backend.exception.*;
import com.outfito.backend.repository.*;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderService {
  private static final Logger log = LoggerFactory.getLogger(OrderService.class);
  private final OrderRepository orders;
  private final CartService cart;
  private final UserRepository users;
  private final ProductRepository products;
  private final AppProperties properties;
  private final PaymentClient payment;

  // One transaction keeps the order, payment state, stock and cart changes together.
  @Transactional
  public OrderResponse placeOrder(String email, PlaceOrderRequest request) {
    User user =
        users
            .findByEmail(email)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));
    List<CartItemEntity> rows = cart.entities(email);
    if (rows.isEmpty())
      throw new BadRequestException(
          "Your bag is empty."); //List.getFirst() is a Java 21 SequencedCollection
    // method; the empty bag was rejected above.
    String firstProductName = rows.getFirst().getProduct().getName();
    for (CartItemEntity row : rows) {
      if (row.getProduct().getStockQuantity() < row.getQuantity())
        throw new InsufficientStockException(
            "Only "
                + row.getProduct().getStockQuantity()
                + " left for "
                + row.getProduct().getName()
                + ".");
    }
    // map + reduce adds item totals with BigDecimal precision.
    BigDecimal subtotal =
        rows.stream()
            .map(
                row ->
                    row.getProduct().getSalePrice().multiply(BigDecimal.valueOf(row.getQuantity())))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal fee =
        subtotal.compareTo(properties.shipping().freeThreshold()) >= 0
            ? BigDecimal.ZERO
            : properties.shipping().fee();
    BigDecimal total = subtotal.add(fee);
    var a = request.address();
    var address =
        new OrderEntity.Address(
            a.fullName(), a.mobile(), a.addressLine(), a.city(), a.state(), a.postalCode());
    OrderEntity order =
        new OrderEntity(user, OrderEntity.OrderStatus.CONFIRMED, subtotal, fee, total, address);
    for (CartItemEntity row : rows) {
      var p = row.getProduct();
      order.addItem(
          new OrderItemEntity(
              p.getId(),
              p.getName(),
              p.getBrand(),
              p.getCategory(),
              p.getImage(),
              p.getPrice(),
              p.getSalePrice(),
              row.getSize(),
              row.getQuantity()));
      order.getItems().getLast().setVendor(p.getVendor());
    }
    order = orders.saveAndFlush(order);
    PaymentResult result = payment.charge("outfito-order-" + order.getId(), total);
    // LEARNING NOTE: Java 21 pattern matching selects the matching sealed payment record.
    switch (result) {
      case PaymentResult.Success success -> order.markPaid(success.transactionId());
      case PaymentResult.Failure failure -> {
        log.warn(
            "Payment failed for order {}",
            order
                .getId()); /* Throwing rolls back the order, inventory and cart changes in this transaction. */
        throw new PaymentFailedException(failure.message());
      }
    }
    for (CartItemEntity row : rows) row.getProduct().reduceStock(row.getQuantity());
    cart.clear(email);
    OrderEntity saved = orders.save(order);
    log.info("Order placed: {} (first item: {})", saved.getId(), firstProductName);
    return OrderResponse.from(saved);
  }

  @Transactional(readOnly = true)
  public List<OrderResponse> list(String email) {
    return orders.findByUserEmailOrderByCreatedAtDesc(email).stream()
        .map(OrderResponse::from)
        .toList();
  }

  @Transactional(readOnly = true)
  public OrderResponse get(String email, Long id) {
    return orders
        .findByIdAndUserEmail(id, email)
        .map(OrderResponse::from)
        .orElseThrow(() -> new ResourceNotFoundException("Order not found."));
  }

  @Transactional
  public OrderResponse cancelOrder(String email, Long id) {
    OrderEntity order =
        orders
            .findByIdAndUserEmail(id, email)
            .orElseThrow(() -> new ResourceNotFoundException("Order not found."));
    if (order.getStatus() != OrderEntity.OrderStatus.CONFIRMED
        || order.getItems().stream()
            .anyMatch(item -> item.getTrackingStatus() != OrderItemEntity.TrackingStatus.CONFIRMED))
      throw new BadRequestException("An order cannot be cancelled after an item has shipped.");
    order.cancel();
    for (OrderItemEntity item : order.getItems())
      products.findById(item.getProductId()).ifPresent(p -> p.restoreStock(item.getQuantity()));
    log.info("Order cancelled: {}", id);
    return OrderResponse.from(order);
  }

  @Transactional
  public OrderResponse updateStatus(Long id, String requested) {
    OrderEntity order =
        orders.findById(id).orElseThrow(() -> new ResourceNotFoundException("Order not found."));
    OrderEntity.OrderStatus next;
    try {
      next = OrderEntity.OrderStatus.valueOf(requested.toUpperCase());
    } catch (IllegalArgumentException ex) {
      throw new BadRequestException("Invalid order status.");
    }
    // A switch expression keeps the allowed order-status transitions visible.
    boolean allowed =
        switch (order.getStatus()) {
          case CONFIRMED -> next == OrderEntity.OrderStatus.SHIPPED;
          case SHIPPED -> next == OrderEntity.OrderStatus.DELIVERED;
          case DELIVERED, CANCELLED -> false;
        };
    if (!allowed) throw new BadRequestException("That order status transition is not allowed.");
    order.setStatus(next);
    return OrderResponse.from(order);
  }
}
