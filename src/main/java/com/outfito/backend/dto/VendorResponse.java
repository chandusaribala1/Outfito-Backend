package com.outfito.backend.dto;

import com.outfito.backend.entity.User;
import java.time.Instant;
import java.util.List;

public record VendorResponse(
    Long id,
    String fullName,
    String email,
    String mobile,
    List<String> sellingProducts,
    String status,
    Instant createdAt) {
  public static VendorResponse from(User user) {
    return new VendorResponse(
        user.getId(),
        user.getFullName(),
        user.getEmail(),
        user.getMobile(),
        List.copyOf(user.getSellingProducts()),
        user.getVendorStatus(),
        user.getCreatedAt());
  }
}
