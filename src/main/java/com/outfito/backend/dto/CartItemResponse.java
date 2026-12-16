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
    int quantity,
    int stockQuantity) {
  public CartItemResponse(Long id, String productId, String name, String brand, String category,
      String image, BigDecimal price, BigDecimal salePrice, String size, int quantity) {
    this(id, productId, name, brand, category, image, price, salePrice, size, quantity, 0);
  }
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
        c.getQuantity(),
        p.getStockQuantity());
  }
}
