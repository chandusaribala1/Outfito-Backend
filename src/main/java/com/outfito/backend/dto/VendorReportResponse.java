package com.outfito.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record VendorReportResponse(LocalDate date, long dailyOrders, BigDecimal dailySales) {}
