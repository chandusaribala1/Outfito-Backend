package com.outfito.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import com.outfito.backend.entity.Product;
import com.outfito.backend.entity.User;
import com.outfito.backend.repository.*;
import java.math.BigDecimal;
import java.time.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {
  @Mock UserRepository users;
  @Mock ProductRepository products;
  @Mock OrderRepository orders;
  @Mock LoginEventRepository logins;
  @Mock ReturnRepository returns;
  @Mock ReplacementRepository replacements;
  @Mock CartItemRepository cartItems;
  @Mock PasswordEncoder encoder;

  @Test
  void report_usesKolkataDayBoundsAndIncludesAllDailyCounts() {
    var service =
        new AdminService(
            users,
            products,
            orders,
            logins,
            returns,
            replacements,
            cartItems,
            encoder,
            Clock.fixed(Instant.parse("2026-12-12T20:00:00Z"), ZoneId.of("Asia/Kolkata")));
    Instant start = Instant.parse("2026-12-11T18:30:00Z");
    Instant end = Instant.parse("2026-12-12T18:30:00Z");
    when(orders.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(start, end)).thenReturn(8L);
    when(logins.countDistinctCustomersBetween(start, end, User.Role.CUSTOMER)).thenReturn(5L);
    when(users.countByRoleAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            User.Role.VENDOR, start, end))
        .thenReturn(2L);
    when(returns.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(start, end)).thenReturn(1L);
    when(replacements.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(start, end))
        .thenReturn(3L);
    when(orders.sumPaidBetween(start, end)).thenReturn(new BigDecimal("1249.50"));

    var report = service.report(LocalDate.of(2026, 12, 12));

    assertThat(report.ordersPlaced()).isEqualTo(8);
    assertThat(report.customersLoggedIn()).isEqualTo(5);
    assertThat(report.vendorsJoined()).isEqualTo(2);
    assertThat(report.returns()).isEqualTo(1);
    assertThat(report.replacements()).isEqualTo(3);
    assertThat(report.paymentsReceived()).isEqualByComparingTo("1249.50");
    verify(logins).countDistinctCustomersBetween(start, end, User.Role.CUSTOMER);
  }

  @Test
  void dashboard_countsVendorsProductsAndPaidOrdersForKolkataToday() {
    var service =
        new AdminService(
            users,
            products,
            orders,
            logins,
            returns,
            replacements,
            cartItems,
            encoder,
            Clock.fixed(Instant.parse("2026-12-12T20:00:00Z"), ZoneId.of("Asia/Kolkata")));
    Instant start = Instant.parse("2026-12-12T18:30:00Z");
    Instant end = Instant.parse("2026-12-13T18:30:00Z");
    when(users.countByRole(User.Role.VENDOR)).thenReturn(4L);
    when(products.count()).thenReturn(30L);
    when(orders.sumPaidBetween(start, end)).thenReturn(new BigDecimal("499.00"));

    var result = service.dashboard();

    assertThat(result.totalVendors()).isEqualTo(4);
    assertThat(result.totalProducts()).isEqualTo(30);
    assertThat(result.paymentsReceivedToday()).isEqualByComparingTo("499.00");
  }

  @Test
  void deleteVendorRemovesProductsAndCartReferencesAndKeepsOrderSnapshots() {
    User vendor =
        new User(
            "Seller", "seller@example.com", "9876543210", "hash", java.util.List.of("Clothing"));
    Product product =
        new Product(
            "shirt-1",
            "Cotton shirt",
            "Outfito",
            "Men",
            "Shirts",
            "Cotton",
            new BigDecimal("1000"),
            new BigDecimal("800"),
            BigDecimal.ZERO,
            java.util.List.of("M"),
            "/images/shirt.jpg",
            false,
            false,
            10);
    when(users.findById(7L)).thenReturn(java.util.Optional.of(vendor));
    when(products.findByVendor_IdOrderByCreatedAtDesc(7L)).thenReturn(java.util.List.of(product));
    var service =
        new AdminService(
            users,
            products,
            orders,
            logins,
            returns,
            replacements,
            cartItems,
            encoder,
            Clock.systemUTC());

    service.deleteVendor(7L);

    verify(orders).clearVendorFromOrderItems(7L);
    verify(cartItems).deleteAllByProduct_Id("shirt-1");
    verify(products).delete(product);
    verify(users).delete(vendor);
  }
}
