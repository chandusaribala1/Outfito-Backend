package com.outfito.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.outfito.backend.dto.VendorProductRequest;
import com.outfito.backend.entity.Product;
import com.outfito.backend.entity.User;
import com.outfito.backend.repository.CartItemRepository;
import com.outfito.backend.repository.OrderRepository;
import com.outfito.backend.repository.ProductRepository;
import com.outfito.backend.repository.ReturnRepository;
import com.outfito.backend.repository.ReplacementRepository;
import com.outfito.backend.repository.UserRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class VendorServiceTest {
  @Mock UserRepository users;
  @Mock ProductRepository products;
  @Mock OrderRepository orders;
  @Mock CartItemRepository cartItems;
  @Mock ProductImageStorageService images;
  @Mock StockNotificationService stockNotifications;
  @Mock ReturnRepository returns;
  @Mock ReplacementRepository replacements;

  @Test
  void searchUsesAuthenticatedVendorForProductsAndOrders() {
    var vendor = new User("Seller", "seller@example.com", "9876543210", "hash", List.of("Clothing"));
    vendor.setVendorStatus("APPROVED");
    org.springframework.test.util.ReflectionTestUtils.setField(vendor, "id", 42L);
    when(users.findByEmail(vendor.getEmail())).thenReturn(Optional.of(vendor));
    var service = new VendorService(users, products, orders, cartItems, images, stockNotifications,
        returns, replacements);
    when(orders.searchVendor(eq(42L), eq("return 8"), any()))
        .thenReturn(org.springframework.data.domain.Page.empty());
    service.products(vendor.getEmail(), "pants");
    service.orders(vendor.getEmail(), org.springframework.data.domain.PageRequest.of(0, 10), "return 8");
    verify(products).findByVendor_IdOrderByCreatedAtDesc(42L);
    verify(orders).searchVendor(eq(42L), eq("return 8"), any());
    verify(orders, never()).searchAdmin(any(), any());
    verify(products, never()).inventoryCandidates();
  }

  @Test
  void pendingVendorCannotUseProductPortal() {
    User vendor =
        new User("Seller", "seller@example.com", "9876543210", "hash", List.of("Clothing"));
    when(users.findByEmail(vendor.getEmail())).thenReturn(Optional.of(vendor));
    VendorService service =
        new VendorService(users, products, orders, cartItems, images, stockNotifications, returns, replacements);

    assertThatThrownBy(() -> service.products(vendor.getEmail()))
        .isInstanceOf(AccessDeniedException.class);
    verifyNoInteractions(products);
  }

  @Test
  void approvedVendorCreatesProductUnderTheirOwnership() {
    User vendor =
        new User("Seller", "seller@example.com", "9876543210", "hash", List.of("Clothing"));
    vendor.setVendorStatus("APPROVED");
    when(users.findByEmail(vendor.getEmail())).thenReturn(Optional.of(vendor));
    when(products.existsById("shirt-1")).thenReturn(false);
    when(products.save(any(Product.class))).thenAnswer(call -> call.getArgument(0));
    VendorProductRequest request =
        new VendorProductRequest(
            "shirt-1",
            "Cotton shirt",
            "Outfito",
            "Men",
            "Shirts",
            "Cotton",
            new BigDecimal("1000"),
            new BigDecimal("800"),
            List.of("M", "L"),
            "/images/shirt.jpg",
            10);
    VendorService service =
        new VendorService(users, products, orders, cartItems, images, stockNotifications, returns, replacements);

    var result = service.createProduct(vendor.getEmail(), request);

    ArgumentCaptor<Product> saved = ArgumentCaptor.forClass(Product.class);
    verify(products).save(saved.capture());
    assertThat(saved.getValue().getVendor()).isSameAs(vendor);
    assertThat(result.id()).isEqualTo("shirt-1");
  }
}
