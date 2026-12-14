package com.outfito.backend.dto;

import jakarta.validation.constraints.*;

public record QuantityRequest(@Min(1) @Max(10) int quantity) {}
