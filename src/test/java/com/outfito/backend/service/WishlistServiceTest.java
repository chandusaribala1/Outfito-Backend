package com.outfito.backend.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.outfito.backend.entity.*;
import com.outfito.backend.repository.*;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WishlistServiceTest {
  @Mock WishlistRepository wishlist;
  @Mock ProductRepository products;
  @Mock UserRepository users;
  @InjectMocks WishlistService service;
  User user = new User("Shopper", "shopper@example.com", "9876543210", "hash", User.Role.CUSTOMER);
  Product product =
      new Product(
          "tee",
          "Tee",
          "Brand",
          "Men",
          "T-shirts",
          "Desc",
          BigDecimal.TEN,
          BigDecimal.ONE,
          new BigDecimal("4.0"),
          List.of("M"),
          "/images/tee.jpg",
          false,
          true,
          5);

  @Test
  @DisplayName("add_existingProduct_isIdempotent")
  void add_existingProduct_isIdempotent() {
    when(products.findById("tee")).thenReturn(Optional.of(product));
    when(wishlist.findByUserEmailAndProductId("shopper@example.com", "tee"))
        .thenReturn(Optional.of(new WishlistItem(user, product)));
    assertThat(service.add("shopper@example.com", "tee").id()).isEqualTo("tee");
    verify(wishlist, never()).save(any());
  }

  @Test
  @DisplayName("remove_product_deletesWishlistRow")
  void remove_product_deletesWishlistRow() {
    service.remove("shopper@example.com", "tee");
    verify(wishlist).deleteByUserEmailAndProductId("shopper@example.com", "tee");
  }

  @Test
  @DisplayName("list_savedRows_returnsProducts")
  void list_savedRows_returnsProducts() {
    when(wishlist.findByUserEmailOrderByIdAsc("shopper@example.com"))
        .thenReturn(List.of(new WishlistItem(user, product)));
    assertThat(service.list("shopper@example.com")).extracting("id").containsExactly("tee");
  }
}
