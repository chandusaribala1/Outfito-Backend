package com.outfito.backend.controller;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.outfito.backend.dto.ProductResponse;
import com.outfito.backend.exception.ResourceNotFoundException;
import com.outfito.backend.service.ProductService;
import com.outfito.backend.service.StockNotificationService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(value = ProductController.class)
@AutoConfigureMockMvc(addFilters = false)
class ProductControllerTest {
  @Autowired MockMvc mvc;
  @MockitoBean ProductService products;
  @MockitoBean StockNotificationService stockNotifications;

  @Test
  @DisplayName("list_products_returnsPlainArray")
  void list_products_returnsPlainArray() throws Exception {
    when(products.list(null, null, null, null, null, null))
        .thenReturn(
            List.of(
                new ProductResponse(
                    "tee",
                    "Tee",
                    "Brand",
                    "Men",
                    "T-shirts",
                    "Description",
                    BigDecimal.TEN,
                    BigDecimal.ONE,
                    new BigDecimal("4.0"),
                    List.of("M"),
                    "/images/tee.jpg",
                    true,
                    false,
                    5,
                    60)));
    mvc.perform(get("/api/products"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].id").value("tee"))
        .andExpect(jsonPath("$[0].stockQuantity").value(60));
  }

  @Test
  @DisplayName("get_missingProduct_returns404ErrorShape")
  void get_missingProduct_returns404ErrorShape() throws Exception {
    when(products.get("missing")).thenThrow(new ResourceNotFoundException("Product not found."));
    mvc.perform(get("/api/products/missing"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.status").value(404))
        .andExpect(jsonPath("$.message").value("Product not found."))
        .andExpect(jsonPath("$.path").value("/api/products/missing"));
  }
}
