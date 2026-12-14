package com.outfito.backend.dto;

import com.outfito.backend.entity.User;

public record UserResponse(
    Long id, String fullName, String email, String mobile, String role, String vendorStatus) {
  public UserResponse(Long id, String fullName, String email, String mobile) {
    this(id, fullName, email, mobile, "CUSTOMER", null);
  }

  public static UserResponse from(User u) {
    return new UserResponse(
        u.getId(),
        u.getFullName(),
        u.getEmail(),
        u.getMobile(),
        u.getRole().name(),
        u.getVendorStatus());
  }
}
