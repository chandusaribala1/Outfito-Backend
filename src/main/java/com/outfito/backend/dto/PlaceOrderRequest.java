package com.outfito.backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record PlaceOrderRequest(@NotNull @Valid AddressRequest address) {}
