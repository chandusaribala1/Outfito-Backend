package com.outfito.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailyReportResponse(
    LocalDate date,
    long ordersPlaced,
    long customersLoggedIn,
    long vendorsJoined,
    long returns,
    long replacements,
    BigDecimal paymentsReceived) {}
