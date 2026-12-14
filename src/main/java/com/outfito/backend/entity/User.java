package com.outfito.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "users")
public class User {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "full_name", nullable = false, length = 100)
  private String fullName;

  @Column(nullable = false, unique = true, length = 150)
  private String email;

  @Column(nullable = false, length = 10)
  private String mobile;

  @Column(name = "password_hash", nullable = false, length = 100)
  private String passwordHash;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private Role role = Role.CUSTOMER;

  @Column(name = "vendor_status", length = 20)
  private String vendorStatus;

  @ElementCollection
  @CollectionTable(name = "vendor_products", joinColumns = @JoinColumn(name = "vendor_id"))
  @Column(name = "product_name", nullable = false, length = 100)
  private List<String> sellingProducts = new ArrayList<>();

  @Column(name = "created_at", nullable = false)
  // LEARNING NOTE: Instant is an absolute timestamp that maps to PostgreSQL TIMESTAMPTZ.
  private Instant createdAt = Instant.now();

  protected User() {}

  public User(String fullName, String email, String mobile, String passwordHash, Role role) {
    this.fullName = fullName;
    this.email = email;
    this.mobile = mobile;
    this.passwordHash = passwordHash;
    this.role = role;
    if (role == Role.VENDOR) this.vendorStatus = "PENDING";
  }

  public User(
      String fullName,
      String email,
      String mobile,
      String passwordHash,
      List<String> sellingProducts) {
    this(fullName, email, mobile, passwordHash, Role.VENDOR);
    this.sellingProducts = new ArrayList<>(sellingProducts);
  }

  public void updateVendor(String fullName, String email, String mobile, List<String> products) {
    this.fullName = fullName;
    this.email = email;
    this.mobile = mobile;
    this.sellingProducts = new ArrayList<>(products);
  }

  public void setVendorStatus(String vendorStatus) {
    this.vendorStatus = vendorStatus;
  }

  public void setPasswordHash(String passwordHash) {
    this.passwordHash = passwordHash;
  }

  public Long getId() {
    return id;
  }

  public String getFullName() {
    return fullName;
  }

  public String getEmail() {
    return email;
  }

  public String getMobile() {
    return mobile;
  }

  public String getPasswordHash() {
    return passwordHash;
  }

  public Role getRole() {
    return role;
  }

  public String getVendorStatus() {
    return vendorStatus;
  }

  public List<String> getSellingProducts() {
    return sellingProducts;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public enum Role {
    CUSTOMER,
    VENDOR,
    ADMIN
  }
}
