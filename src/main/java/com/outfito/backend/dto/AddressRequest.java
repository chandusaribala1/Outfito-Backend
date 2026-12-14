package com.outfito.backend.dto;

import jakarta.validation.constraints.*;

public record AddressRequest(
    @NotBlank @Size(min = 2, max = 100) String fullName,
    @NotBlank @Pattern(regexp = "^[6-9]\\d{9}$") String mobile,
    @NotBlank @Size(min = 8, max = 255) String addressLine,
    @NotBlank @Size(max = 100) String city,
    @NotBlank @Size(max = 100) String state,
    @NotBlank @Pattern(regexp = "^\\d{6}$") String postalCode) {}
