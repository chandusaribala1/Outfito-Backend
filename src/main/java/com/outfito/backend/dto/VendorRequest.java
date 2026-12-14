package com.outfito.backend.dto;

import jakarta.validation.constraints.*;
import java.util.List;

public record VendorRequest(
    @NotBlank @Size(min = 2, max = 100) String fullName,
    @NotBlank @Email @Size(max = 150) String email,
    @NotBlank @Pattern(regexp = "^[6-9]\\d{9}$") String mobile,
    String password,
    @NotEmpty List<@NotBlank @Size(max = 100) String> sellingProducts,
    @NotBlank @Pattern(regexp = "PENDING|APPROVED|REJECTED") String status) {}
