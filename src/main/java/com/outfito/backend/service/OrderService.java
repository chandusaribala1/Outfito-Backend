package com.outfito.backend.service;

import com.outfito.backend.client.PaymentClient;
import com.outfito.backend.config.AppProperties;
import com.outfito.backend.dto.*;
import com.outfito.backend.entity.*;
import com.outfito.backend.exception.*;
import com.outfito.backend.repository.*;
import java.math.BigDecimal;
import java.util.List;
import java.time.LocalDate;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;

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
  private final StockNotificationService stockNotifications;
  private final ReturnRepository returns;
  private final ReplacementRepository replacements;
  @PersistenceContext private EntityManager entityManager;

  // One transaction keeps the order, payment state, stock and cart changes together.
  @Transactional
  public OrderResponse placeOrder(String email, PlaceOrderRequest request) throws InsufficientStockException {
    User user =
        users
            .findByEmail(email)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));
    List<CartItemEntity> rows = cart.entities(email);
    if (rows.isEmpty())
      throw new BadRequestException(
          "Your bag is empty."); //List.getFirst() is a Java 21 SequencedCollection
    // method; the empty bag was rejected above.
    var lockedProducts = new java.util.LinkedHashMap<String, Product>();
    var requiredStock = rows.stream().collect(java.util.stream.Collectors.groupingBy(
        row -> row.getProduct().getId(), java.util.TreeMap::new,
        java.util.stream.Collectors.summingInt(CartItemEntity::getQuantity)));
    for (var requirement : requiredStock.entrySet()) {
      Product locked = products.findByIdForUpdate(requirement.getKey())
          .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
      if (entityManager != null) entityManager.refresh(locked, LockModeType.PESSIMISTIC_WRITE);
      lockedProducts.put(locked.getId(), locked);
      if (locked.getStockQuantity() < requirement.getValue())
        throw new InsufficientStockException(
            "Only "
                + locked.getStockQuantity()
                + " left for "
                + locked.getName()
                + ".");
    }
    String firstProductName = lockedProducts.values().stream().findFirst()
        .map(Product::getName).orElseThrow(() -> new BadRequestException("Your bag is empty."));
    // map + reduce adds item totals with BigDecimal precision.
    BigDecimal subtotal =
        rows.stream()
            .map(
                row -> lockedProducts.get(row.getProduct().getId()).getSalePrice()
                    .multiply(BigDecimal.valueOf(row.getQuantity())))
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
      var p = lockedProducts.get(row.getProduct().getId());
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
      order.getItems().getLast().setExpectedDeliveryDate(
          LocalDate.now(ZoneId.of("Asia/Kolkata")).plusDays(Math.max(1, p.getDeliveryDays()) - 1L));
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
    requiredStock.forEach((productId, quantity) -> lockedProducts.get(productId).reduceStock(quantity));
    cart.clear(email);
    OrderEntity saved = orders.save(order);
    log.info("Order placed: {} (first item: {})", saved.getId(), firstProductName);
    return OrderResponse.from(saved);
  }

  @Transactional(readOnly = true)
  public List<OrderResponse> list(String email) {
    return orderResponses(orders.findByUserEmailOrderByCreatedAtDesc(email));
  }

  @Transactional(readOnly = true)
  public OrderResponse get(String email, Long id) {
    return orders
        .findByIdAndUserEmail(id, email)
        .map(this::orderResponse)
        .orElseThrow(() -> new ResourceNotFoundException("Order not found."));
  }

  private OrderResponse orderResponse(OrderEntity order) {
    return orderResponses(List.of(order)).getFirst();
  }

  private List<OrderResponse> orderResponses(List<OrderEntity> source) {
    var returnStatuses = new java.util.HashMap<Long, String>();
    var replacementStatuses = new java.util.HashMap<Long, String>();
    var itemIds = source.stream().flatMap(order -> order.getItems().stream())
        .map(OrderItemEntity::getId).filter(java.util.Objects::nonNull).toList();
    if (!itemIds.isEmpty()) {
      returns.findAllByItem_IdIn(itemIds).forEach(request -> returnStatuses.put(request.getItem().getId(), request.getStatus()));
      replacements.findAllByItem_IdIn(itemIds).forEach(request -> replacementStatuses.put(request.getItem().getId(), request.getStatus()));
    }
    return source.stream().map(order -> OrderResponse.from(order, returnStatuses, replacementStatuses)).toList();
  }

  @Transactional
  public OrderResponse cancelOrder(String email, Long id) {
    OrderEntity order =
        orders
            .findByIdForUpdate(id)
            .filter(candidate -> candidate.getUser().getEmail().equals(email))
            .orElseThrow(() -> new ResourceNotFoundException("Order not found."));
    if (order.getStatus() != OrderEntity.OrderStatus.CONFIRMED
        || order.getItems().stream()
            .anyMatch(item -> item.getTrackingStatus() != OrderItemEntity.TrackingStatus.CONFIRMED))
      throw new BadRequestException("An order cannot be cancelled after an item has shipped.");
    order.cancel();
    for (OrderItemEntity item : order.getItems())
      products.findByIdForUpdate(item.getProductId()).ifPresent(p -> {
        int before = p.getStockQuantity();
        p.restoreStock(item.getQuantity());
        if (before == 0 && stockNotifications != null) stockNotifications.publishIfAvailable(p);
      });
    log.info("Order cancelled: {}", id);
    return OrderResponse.from(order);
  }

  @Transactional
  public OrderResponse updateStatus(Long id, String requested) {
    OrderEntity order =
        orders.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Order not found."));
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
    if (next == OrderEntity.OrderStatus.DELIVERED) {
      LocalDate deliveredDate = LocalDate.now(ZoneId.of("Asia/Kolkata"));
      order.getItems().forEach(item -> item.setDeliveredAt(deliveredDate));
    }
    return OrderResponse.from(order);
  }

  @Transactional
  public ItemServiceRequestResponse requestReturn(String email, Long orderId, Long itemId) {
    return requestItemService(email, orderId, itemId, false);
  }

  @Transactional
  public ItemServiceRequestResponse requestReplacement(String email, Long orderId, Long itemId) {
    return requestItemService(email, orderId, itemId, true);
  }

  private ItemServiceRequestResponse requestItemService(String email, Long orderId, Long itemId,
      boolean replacement) {
    OrderEntity order = orders.findByIdForUpdate(orderId)
        .filter(candidate -> candidate.getUser().getEmail().equals(email))
        .orElseThrow(() -> new ResourceNotFoundException("Order not found."));
    OrderItemEntity item = order.getItems().stream().filter(row -> row.getId().equals(itemId))
        .findFirst().orElseThrow(() -> new ResourceNotFoundException("Order item not found."));
    LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
    LocalDate deliveredAt = item.getDeliveredAt();
    if (item.getTrackingStatus() != OrderItemEntity.TrackingStatus.DELIVERED || deliveredAt == null
        || today.isBefore(deliveredAt) || today.isAfter(deliveredAt.plusDays(7)))
      throw new BadRequestException("Returns and replacements are available within 7 days after delivery.");
    if (returns.existsByItem_Id(itemId) || replacements.existsByItem_Id(itemId))
      throw new BadRequestException("A return or replacement request already exists for this item.");
    if (replacement) {
      ReplacementRecord saved = replacements.save(new ReplacementRecord(order, item, order.getUser()));
      return new ItemServiceRequestResponse(saved.getId(), orderId, itemId, "REPLACEMENT", saved.getStatus(), saved.getCreatedAt());
    }
    ReturnRecord saved = returns.save(new ReturnRecord(order, item, order.getUser()));
    return new ItemServiceRequestResponse(saved.getId(), orderId, itemId, "RETURN", saved.getStatus(), saved.getCreatedAt());
  }
}
