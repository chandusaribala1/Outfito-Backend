package com.outfito.backend.dto;

import com.outfito.backend.entity.OrderItemEntity;
import java.math.BigDecimal;
import java.time.LocalDate;

public record OrderItemResponse(
    Long id,
    String productId,
    String name,
    String brand,
    String category,
    String image,
    BigDecimal price,
    BigDecimal salePrice,
    String size,
    int quantity,
    String trackingStatus,
    LocalDate expectedDeliveryDate,
    LocalDate deliveredAt,
    String returnRequestStatus,
    String replacementRequestStatus,
    Integer currentStock) {
  public OrderItemResponse(Long id, String productId, String name, String brand, String category,
      String image, BigDecimal price, BigDecimal salePrice, String size, int quantity,
      String trackingStatus, LocalDate expectedDeliveryDate, LocalDate deliveredAt) {
    this(id, productId, name, brand, category, image, price, salePrice, size, quantity,
        trackingStatus, expectedDeliveryDate, deliveredAt, null, null, null);
  }
  public OrderItemResponse(Long id, String productId, String name, String brand, String category,
      String image, BigDecimal price, BigDecimal salePrice, String size, int quantity,
      String trackingStatus, LocalDate expectedDeliveryDate, LocalDate deliveredAt,
      String returnRequestStatus, String replacementRequestStatus) {
    this(id, productId, name, brand, category, image, price, salePrice, size, quantity,
        trackingStatus, expectedDeliveryDate, deliveredAt, returnRequestStatus,
        replacementRequestStatus, null);
  }
  public static OrderItemResponse from(OrderItemEntity i) {
    return new OrderItemResponse(
        i.getId(),
        i.getProductId(),
        i.getName(),
        i.getBrand(),
        i.getCategory(),
        i.getImage(),
        i.getPrice(),
        i.getSalePrice(),
        i.getSize(),
        i.getQuantity(),
        i.getTrackingStatus().name(),
        i.getExpectedDeliveryDate(),
        i.getDeliveredAt(), null, null, null);
  }

  public static OrderItemResponse from(OrderItemEntity i, String returnStatus, String replacementStatus) {
    return from(i, returnStatus, replacementStatus, null);
  }

  public static OrderItemResponse from(OrderItemEntity i, String returnStatus,
      String replacementStatus, Integer currentStock) {
    return new OrderItemResponse(i.getId(), i.getProductId(), i.getName(), i.getBrand(),
        i.getCategory(), i.getImage(), i.getPrice(), i.getSalePrice(), i.getSize(), i.getQuantity(),
        i.getTrackingStatus().name(), i.getExpectedDeliveryDate(), i.getDeliveredAt(),
        returnStatus, replacementStatus, currentStock);
  }
}
