package com.outfito.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

// LEARNING NOTE: A record makes the grouped application settings immutable and constructor-bound.
@ConfigurationProperties(prefix = "app")
public record AppProperties(
    Cors cors, Shipping shipping, Payment payment, Pincode pincode, Admin admin) {
  public record Cors(String allowedOrigins) {
//    compact constructor-validate the CORS config before creating the Cors object
    public Cors {
      if (allowedOrigins == null || allowedOrigins.isBlank() || allowedOrigins.contains("*")) {
        throw new IllegalArgumentException("CORS origins must be explicit and cannot use *.");
      }
    }
  }

  public record Shipping(java.math.BigDecimal freeThreshold, java.math.BigDecimal fee) {}

  public record Payment(String baseUrl, java.math.BigDecimal mockMaxAmount) {}

  public record Pincode(String baseUrl) {}

  public record Admin(String email, String password) {}
}
