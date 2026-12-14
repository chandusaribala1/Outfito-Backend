package com.outfito.backend.dto;

import java.math.BigDecimal;

public record AdminStatsResponse(
    long totalVendors, long totalProducts, BigDecimal paymentsReceivedToday) {}
