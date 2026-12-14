package com.outfito.backend.dto;

import com.outfito.backend.entity.OrderItemEntity;
import java.math.BigDecimal;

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
    String trackingStatus) {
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
        i.getTrackingStatus().name());
  }
}
