package com.outfito.backend.dto;

import com.outfito.backend.entity.Product;
import java.math.BigDecimal;
import java.util.List;

public record VendorProductResponse(
    String id,
    String name,
    String brand,
    String category,
    String subcategory,
    String description,
    BigDecimal price,
    BigDecimal salePrice,
    List<String> sizes,
    String image,
    int stockQuantity,
    int deliveryDays) {
  public static VendorProductResponse from(Product product) {
    return new VendorProductResponse(
        product.getId(),
        product.getName(),
        product.getBrand(),
        product.getCategory(),
        product.getSubcategory(),
        product.getDescription(),
        product.getPrice(),
        product.getSalePrice(),
        List.copyOf(product.getSizes()),
        product.getImage(),
        product.getStockQuantity(),
        product.getDeliveryDays());
  }
}
