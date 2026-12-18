package com.outfito.backend.service;

import com.outfito.backend.dto.*;
import com.outfito.backend.entity.User;
import com.outfito.backend.dto.OrderResponse;
import com.outfito.backend.exception.ResourceNotFoundException;
import com.outfito.backend.repository.*;
import java.time.*;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminService {
  private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Kolkata");
  private final UserRepository users;
  private final ProductRepository products;
  private final OrderRepository orders;
  private final LoginEventRepository logins;
  private final ReturnRepository returns;
  private final ReplacementRepository replacements;
  private final CartItemRepository cartItems;
  private final PasswordEncoder encoder;
  private final Clock clock;
//reading data from the transaction not modifying
  @Transactional(readOnly = true)
  public AdminStatsResponse dashboard() {
    var bounds = bounds(LocalDate.now(clock.withZone(BUSINESS_ZONE)));
    return new AdminStatsResponse(
        users.countByRole(User.Role.VENDOR),
        products.count(),
        orders.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(bounds[0], bounds[1]),
        orders.sumPaidBetween(bounds[0], bounds[1]));
  }

  @Transactional(readOnly = true)
  public org.springframework.data.domain.Page<OrderResponse> orders(
      Pageable pageable, String search) {
    Pageable sortedPageable = PageRequest.of(
        pageable.getPageNumber(),
        pageable.getPageSize(),
        Sort.by(
            Sort.Order.desc("createdAt"),
            Sort.Order.desc("id")
        )
    );
    String term = search.strip().replaceFirst("^#(?=[0-9])", "");
    var page = term.isEmpty() ? orders.findAll(sortedPageable) : orders.searchAdmin(term, sortedPageable);
    var itemIds = page.stream().flatMap(order -> order.getItems().stream())
        .map(item -> item.getId()).toList();
    if (itemIds.isEmpty()) return page.map(OrderResponse::from);
    var returnStatuses = new java.util.HashMap<Long, String>();
    var replacementStatuses = new java.util.HashMap<Long, String>();
    returns.findAllByItem_IdIn(itemIds)
        .forEach(r -> returnStatuses.put(r.getItem().getId(), r.getStatus()));
    replacements.findAllByItem_IdIn(itemIds)
        .forEach(r -> replacementStatuses.put(r.getItem().getId(), r.getStatus()));
    return page.map(order -> OrderResponse.from(order, returnStatuses, replacementStatuses));
  }

  @Transactional(readOnly = true)
  public DailyReportResponse report(LocalDate date) {
    var bounds = bounds(date);
    return new DailyReportResponse(
        date,
        orders.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(bounds[0], bounds[1]),
        logins.countDistinctCustomersBetween(bounds[0], bounds[1], User.Role.CUSTOMER),
        users.countByRoleAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            User.Role.VENDOR, bounds[0], bounds[1]),
        returns.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(bounds[0], bounds[1]),
        replacements.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(bounds[0], bounds[1]),
        orders.sumPaidBetween(bounds[0], bounds[1]));
  }

  @Transactional(readOnly = true)
  public List<VendorResponse> vendors() {
    return users.findAllByRoleOrderByCreatedAtDesc(User.Role.VENDOR).stream()
        .map(VendorResponse::from)
        .toList();
  }

  @Transactional(readOnly = true)
  public VendorResponse vendor(Long id) {
    return VendorResponse.from(findVendor(id));
  }

  @Transactional
  public VendorResponse createVendor(VendorRequest request) {
    String email = normalize(request.email());
    if (users.findByEmail(email).isPresent())
      throw new IllegalArgumentException("An account with this email already exists.");
    if (request.password() == null || request.password().length() < 8)
      throw new IllegalArgumentException("Password must have at least 8 characters.");
    User user =
        new User(
            request.fullName().trim(),
            email,
            request.mobile(),
            encoder.encode(request.password()),
            request.sellingProducts());
    user.setVendorStatus(request.status());
    return VendorResponse.from(users.save(user));
  }

  @Transactional
  public VendorResponse updateVendor(Long id, VendorRequest request) {
    User vendor = findVendor(id);
    String email = normalize(request.email());
    users
        .findByEmail(email)
        .filter(existing -> !existing.getId().equals(id))
        .ifPresent(
            existing -> {
              throw new IllegalArgumentException("An account with this email already exists.");
            });
    vendor.updateVendor(
        request.fullName().trim(), email, request.mobile(), request.sellingProducts());
    vendor.setVendorStatus(request.status());
    if (request.password() != null && !request.password().isBlank()) {
      if (request.password().length() < 8)
        throw new IllegalArgumentException("Password must have at least 8 characters.");
      vendor.setPasswordHash(encoder.encode(request.password()));
    }
    return VendorResponse.from(vendor);
  }

  @Transactional
  public void deleteVendor(Long id) {
    User vendor = findVendor(id);
    orders.clearVendorFromOrderItems(id);
    for (var product : products.findByVendor_IdOrderByCreatedAtDesc(id)) {
      cartItems.deleteAllByProduct_Id(product.getId());
      products.delete(product);
    }
    users.delete(vendor);
  }

  @Transactional
  public VendorResponse updateVendorStatus(Long id, String status) {
    if (status == null || !List.of("PENDING", "APPROVED", "REJECTED").contains(status))
      throw new IllegalArgumentException("Status must be PENDING, APPROVED, or REJECTED.");
    User vendor = findVendor(id);
    vendor.setVendorStatus(status);
    return VendorResponse.from(vendor);
  }

  private User findVendor(Long id) {
    return users
        .findById(id)
        .filter(user -> user.getRole() == User.Role.VENDOR)
        .orElseThrow(() -> new ResourceNotFoundException("Vendor not found."));
  }

  private Instant[] bounds(LocalDate date) {
    return new Instant[] {
      date.atStartOfDay(BUSINESS_ZONE).toInstant(),
      date.plusDays(1).atStartOfDay(BUSINESS_ZONE).toInstant()
    };
  }

  private String normalize(String email) {
    return email.trim().toLowerCase(Locale.ROOT);
  }
}
