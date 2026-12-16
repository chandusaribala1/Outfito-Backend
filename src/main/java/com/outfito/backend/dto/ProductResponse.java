package com.outfito.backend.dto;

import com.outfito.backend.entity.Product;
import java.math.BigDecimal;
import java.util.List;

public record ProductResponse(
    String id,
    String name,
    String brand,
    String category,
    String subcategory,
    String description,
    BigDecimal price,
    BigDecimal salePrice,
    BigDecimal rating,
    List<String> sizes,
    String image,
    boolean isNew,
    boolean featured,
    int deliveryDays,
    int stockQuantity) {
  public ProductResponse(String id, String name, String brand, String category,
      String subcategory, String description, BigDecimal price, BigDecimal salePrice,
      BigDecimal rating, List<String> sizes, String image, boolean isNew, boolean featured,
      int deliveryDays) {
    this(id, name, brand, category, subcategory, description, price, salePrice, rating, sizes,
        image, isNew, featured, deliveryDays, 0);
  }
  public ProductResponse(String id, String name, String brand, String category,
      String subcategory, String description, BigDecimal price, BigDecimal salePrice,
      BigDecimal rating, List<String> sizes, String image, boolean isNew, boolean featured) {
    this(id, name, brand, category, subcategory, description, price, salePrice, rating, sizes,
        image, isNew, featured, 5, 0);
  }
  // LEARNING NOTE: This method reference is used by stream.map to keep entity-to-DTO mapping
  // consistent.
  public static ProductResponse from(Product p) {
    return new ProductResponse(
        p.getId(),
        p.getName(),
        p.getBrand(),
        p.getCategory(),
        p.getSubcategory(),
        p.getDescription(),
        p.getPrice(),
        p.getSalePrice(),
        p.getRating(),
        List.copyOf(p.getSizes()),
        p.getImage(),
        p.isNewArrival(),
        p.isFeatured(),
        p.getDeliveryDays(),
        p.getStockQuantity());
  }
}
