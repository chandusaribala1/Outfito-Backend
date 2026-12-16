package com.outfito.backend.dto;

import java.math.BigDecimal;

public record AdminStatsResponse(long totalVendors, long totalProducts,
    long ordersToday, BigDecimal paymentsReceivedToday) {
  public AdminStatsResponse(long totalVendors, long totalProducts, BigDecimal paymentsReceivedToday) {
    this(totalVendors, totalProducts, 0, paymentsReceivedToday);
  }
}
