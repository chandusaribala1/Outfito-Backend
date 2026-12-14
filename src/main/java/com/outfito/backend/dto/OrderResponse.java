package com.outfito.backend.dto;

import com.outfito.backend.entity.OrderEntity;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
    Long id,
    Long userId,
    Instant createdAt,
    String status,
    AddressRequest address,
    List<OrderItemResponse> items,
    BigDecimal total,
    BigDecimal subtotal,
    BigDecimal shippingFee,
    String paymentStatus) {
  public static OrderResponse from(OrderEntity o) {
    var a = o.getAddress();
    var address =
        new AddressRequest(
            a.fullName(), a.mobile(), a.addressLine(), a.city(), a.state(), a.postalCode());
    return new OrderResponse(
        o.getId(),
        o.getUser().getId(),
        o.getCreatedAt(),
        label(o.getStatus()),
        address,
        o.getItems().stream().map(OrderItemResponse::from).toList(),
        o.getTotal(),
        o.getSubtotal(),
        o.getShippingFee(),
        o.getPaymentStatus());
  }

  private static String label(OrderEntity.OrderStatus status) {
    return switch (status) {
      case CONFIRMED -> "Confirmed";
      case SHIPPED -> "Shipped";
      case DELIVERED -> "Delivered";
      case CANCELLED -> "Cancelled";
    };
  }
}
