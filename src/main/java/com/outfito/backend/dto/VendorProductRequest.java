package com.outfito.backend.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public record VendorProductRequest(
    @NotBlank @Size(max = 50) String id,
    @NotBlank @Size(max = 150) String name,
    @NotBlank @Size(max = 100) String brand,
    @NotBlank @Pattern(regexp = "Men|Women|Kids") String category,
    @NotBlank @Size(max = 50) String subcategory,
    @NotBlank String description,
    @NotNull @Positive BigDecimal price,
    @NotNull @Positive BigDecimal salePrice,
    @NotEmpty List<@NotBlank String> sizes,
    @NotBlank @Size(max = 255) String image,
    @NotNull @PositiveOrZero Integer stockQuantity) {
  @AssertTrue(message = "salePrice must be less than or equal to price")
  public boolean isSalePriceValid() {
    return price == null || salePrice == null || salePrice.compareTo(price) <= 0;
  }
}
