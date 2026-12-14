package com.outfito.backend.dto;

import com.outfito.backend.entity.CartItemEntity;
import java.math.BigDecimal;

public record CartItemResponse(
    Long id,
    String productId,
    String name,
    String brand,
    String category,
    String image,
    BigDecimal price,
    BigDecimal salePrice,
    String size,
    int quantity) {
  public static CartItemResponse from(CartItemEntity c) {
    var p = c.getProduct();
    return new CartItemResponse(
        c.getId(),
        p.getId(),
        p.getName(),
        p.getBrand(),
        p.getCategory(),
        p.getImage(),
        p.getPrice(),
        p.getSalePrice(),
        c.getSize(),
        c.getQuantity());
  }
}
