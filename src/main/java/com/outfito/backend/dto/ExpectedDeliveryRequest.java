package com.outfito.backend.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record ExpectedDeliveryRequest(@NotNull LocalDate date) {}
