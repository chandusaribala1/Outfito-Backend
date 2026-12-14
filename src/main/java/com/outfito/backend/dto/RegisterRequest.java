package com.outfito.backend.dto;

import jakarta.validation.constraints.*;

public record RegisterRequest(
    @NotBlank @Size(min = 2, max = 100) String fullName,
    @NotBlank @Email @Size(max = 150) String email,
    @NotBlank
        @Pattern(regexp = "^[6-9]\\d{9}$", message = "Mobile must be a valid 10 digit number.")
        String mobile,
    @NotBlank @Size(min = 8, max = 100) String password,
    String role,
    java.util.List<@NotBlank @Size(max = 100) String> sellingProducts) {
  public RegisterRequest(String fullName, String email, String mobile, String password) {
    this(fullName, email, mobile, password, "CUSTOMER", java.util.List.of());
  }
}
