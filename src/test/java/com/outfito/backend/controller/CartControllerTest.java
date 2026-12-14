package com.outfito.backend.controller;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.outfito.backend.dto.*;
import com.outfito.backend.service.CartService;
import java.math.BigDecimal;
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

@WebMvcTest(value = CartController.class)
@AutoConfigureMockMvc(addFilters = false)
class CartControllerTest {
  private UsernamePasswordAuthenticationToken principal() {
    return new UsernamePasswordAuthenticationToken("test@outfito.com", "", List.of());
  }

  @Autowired MockMvc mvc;
  @MockitoBean CartService cart;

  @Test
  @WithMockUser(username = "test@outfito.com")
  @DisplayName("add_validCartItem_returns201")
  void add_validCartItem_returns201() throws Exception {
    when(cart.add("test@outfito.com", new AddCartRequest("tee", "M", 1)))
        .thenReturn(
            new CartItemResponse(
                1L,
                "tee",
                "Tee",
                "Brand",
                "Men",
                "/images/tee.jpg",
                BigDecimal.TEN,
                BigDecimal.ONE,
                "M",
                1));
    mvc.perform(
            post("/api/cart")
                .principal(principal())
                .contentType("application/json")
                .content(
                    """
                    {"productId":"tee","size":"M","quantity":1}
                    """))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.productId").value("tee"));
  }

  @Test
  @WithMockUser(username = "test@outfito.com")
  @DisplayName("remove_ownedItem_returns204")
  void remove_ownedItem_returns204() throws Exception {
    mvc.perform(delete("/api/cart/4").principal(principal())).andExpect(status().isNoContent());
    verify(cart).remove("test@outfito.com", 4L);
  }
}
