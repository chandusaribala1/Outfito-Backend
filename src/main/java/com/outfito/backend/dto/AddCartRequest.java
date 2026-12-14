package com.outfito.backend.dto;

import jakarta.validation.constraints.*;

public record AddCartRequest(
    @NotBlank String productId, @NotBlank String size, @Min(1) @Max(10) int quantity) {}
