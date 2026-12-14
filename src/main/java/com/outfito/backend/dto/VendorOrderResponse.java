package com.outfito.backend.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record VendorOrderResponse(
    Long id,
    Instant createdAt,
    String status,
    AddressRequest address,
    List<OrderItemResponse> items,
    BigDecimal salesAmount) {}
