package com.outfito.backend.controller;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.outfito.backend.dto.*;
import com.outfito.backend.exception.BadRequestException;
import com.outfito.backend.exception.InsufficientStockException;
import com.outfito.backend.service.OrderService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(value = OrderController.class)
@AutoConfigureMockMvc(addFilters = false)
class OrderControllerTest {
  private UsernamePasswordAuthenticationToken principal() {
    return new UsernamePasswordAuthenticationToken("test@outfito.com", "", List.of());
  }

  @Autowired MockMvc mvc;
  @MockitoBean OrderService orders;

  private OrderResponse response() {
    var a =
        new AddressRequest("Shopper", "9876543210", "12 Market Street", "Delhi", "Delhi", "110001");
    return new OrderResponse(
        5L,
        1L,
        Instant.parse("2026-01-01T00:00:00Z"),
        "Confirmed",
        a,
        List.<OrderItemResponse>of(),
        BigDecimal.ONE,
        BigDecimal.ONE,
        BigDecimal.ZERO,
        "PAID");
  }

  private String address() {
    return
"""
{"address":{"fullName":"Shopper","mobile":"9876543210","addressLine":"12 Market Street","city":"Delhi","state":"Delhi","postalCode":"110001"}}
""";
  }

  @Test
  @WithMockUser(username = "test@outfito.com")
  @DisplayName("place_validAddress_returns201")
  void place_validAddress_returns201() throws Exception {
    when(orders.placeOrder(eq("test@outfito.com"), any())).thenReturn(response());
    mvc.perform(
            post("/api/orders")
                .principal(principal())
                .contentType("application/json")
                .content(address()))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(5))
        .andExpect(jsonPath("$.subtotal").value(1));
  }

  @Test
  @WithMockUser(username = "test@outfito.com")
  @DisplayName("place_emptyBag_returns400")
  void place_emptyBag_returns400() throws Exception {
    when(orders.placeOrder(eq("test@outfito.com"), any()))
        .thenThrow(new BadRequestException("Your bag is empty."));
    mvc.perform(
            post("/api/orders")
                .principal(principal())
                .contentType("application/json")
                .content(address()))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Your bag is empty."));
  }

  @Test
  @WithMockUser(username = "test@outfito.com")
  @DisplayName("place_outOfStock_returns409")
  void place_outOfStock_returns409() throws Exception {
    when(orders.placeOrder(eq("test@outfito.com"), any()))
        .thenThrow(new InsufficientStockException("Only 0 left for Tee."));
    mvc.perform(
            post("/api/orders")
                .principal(principal())
                .contentType("application/json")
                .content(address()))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.status").value(409));
  }
}
