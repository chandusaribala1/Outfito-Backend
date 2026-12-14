package com.outfito.backend.dto;

import java.math.BigDecimal;

public record VendorDashboardResponse(
    long totalProducts, long ordersReceived, BigDecimal salesAmount) {}
