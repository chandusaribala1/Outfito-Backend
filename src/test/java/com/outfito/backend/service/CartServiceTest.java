package com.outfito.backend.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.outfito.backend.dto.AddCartRequest;
import com.outfito.backend.entity.*;
import com.outfito.backend.exception.*;
import com.outfito.backend.repository.*;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {
  @Mock CartItemRepository cart;
  @Mock UserRepository users;
  @Mock ProductRepository products;
  @InjectMocks CartService service;
  User user;
  Product product;

  @BeforeEach
  void setUp() {
    user = new User("Shopper", "shopper@example.com", "9876543210", "hash", User.Role.CUSTOMER);
    product =
        new Product(
            "tee",
            "Tee",
            "Brand",
            "Men",
            "T-shirts",
            "Desc",
            new BigDecimal("1000"),
            new BigDecimal("800"),
            new BigDecimal("4.0"),
            List.of("S", "M"),
            "/images/tee.jpg",
            false,
            false,
            5);
  }

  @Test
  @DisplayName("add_newRow_savesCartItem")
  void add_newRow_savesCartItem() {
    when(users.findByEmail("shopper@example.com")).thenReturn(Optional.of(user));
    when(products.findById("tee")).thenReturn(Optional.of(product));
    when(cart.findByUserEmailAndProductIdAndSize("shopper@example.com", "tee", "M"))
        .thenReturn(Optional.empty());
    when(cart.save(any())).thenAnswer(call -> call.getArgument(0));
    var response = service.add("shopper@example.com", new AddCartRequest("tee", "M", 1));
    assertThat(response.quantity()).isEqualTo(1);
    verify(cart).save(any(CartItemEntity.class));
  }

  @Test
  @DisplayName("add_sameProductAndSize_mergesQuantity")
  void add_sameProductAndSize_mergesQuantity() {
    var existing = new CartItemEntity(user, product, "M", 2);
    when(users.findByEmail("shopper@example.com")).thenReturn(Optional.of(user));
    when(products.findById("tee")).thenReturn(Optional.of(product));
    when(cart.findByUserEmailAndProductIdAndSize("shopper@example.com", "tee", "M"))
        .thenReturn(Optional.of(existing));
    when(cart.save(existing)).thenReturn(existing);
    var response = service.add("shopper@example.com", new AddCartRequest("tee", "M", 3));
    assertThat(response.quantity()).isEqualTo(5);
  }

  @Test
  @DisplayName("add_invalidSize_throwsBadRequest")
  void add_invalidSize_throwsBadRequest() {
    when(users.findByEmail("shopper@example.com")).thenReturn(Optional.of(user));
    when(products.findById("tee")).thenReturn(Optional.of(product));
    assertThatThrownBy(
            () -> service.add("shopper@example.com", new AddCartRequest("tee", "XXL", 1)))
        .isInstanceOf(BadRequestException.class);
  }

  @Test
  @DisplayName("add_quantityOverLimit_throwsBadRequest")
  void add_quantityOverLimit_throwsBadRequest() {
    assertThatThrownBy(() -> service.add("shopper@example.com", new AddCartRequest("tee", "M", 11)))
        .isInstanceOf(BadRequestException.class);
  }

  @Test
  @DisplayName("update_validQuantity_updatesOwnedRow")
  void update_validQuantity_updatesOwnedRow() {
    var row = new CartItemEntity(user, product, "M", 1);
    when(cart.findByIdAndUserEmail(5L, "shopper@example.com")).thenReturn(Optional.of(row));
    assertThat(service.update("shopper@example.com", 5L, 4).quantity()).isEqualTo(4);
  }

  @Test
  @DisplayName("remove_otherUsersRow_throwsNotFound")
  void remove_otherUsersRow_throwsNotFound() {
    when(cart.findByIdAndUserEmail(5L, "shopper@example.com")).thenReturn(Optional.empty());
    assertThatThrownBy(() -> service.remove("shopper@example.com", 5L))
        .isInstanceOf(ResourceNotFoundException.class);
  }
}
