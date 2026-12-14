package com.outfito.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record TrackingStatusRequest(
    @NotBlank @Pattern(regexp = "SHIPPED|DELIVERED") String status) {}
