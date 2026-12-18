package com.outfito.backend.controller;

import com.outfito.backend.dto.ProductResponse;
import com.outfito.backend.service.ProductService;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/products")
public class ProductController {
  private final ProductService products;
  private final com.outfito.backend.service.StockNotificationService stockNotifications;

  @Autowired
  public ProductController(ProductService products,
      com.outfito.backend.service.StockNotificationService stockNotifications) {
    this.products = products;
    this.stockNotifications = stockNotifications;
  }

  public ProductController(ProductService products) { this.products = products; this.stockNotifications = null; }

  @PostMapping("/{productId}/stock-notifications")
  public org.springframework.http.ResponseEntity<java.util.Map<String, String>> subscribe(
      Authentication auth, @PathVariable String productId) {
    return org.springframework.http.ResponseEntity.status(HttpStatus.CREATED)
        .body(java.util.Map.of("message", stockNotifications.subscribe(auth.getName(), productId)));
  }

  // Request parameters become service inputs and ResponseEntity supplies the HTTP
  // response.
  @GetMapping
  public ResponseEntity<List<ProductResponse>> list(
      @RequestParam(required = false) String category,
      @RequestParam(required = false) String subcategory,
      @RequestParam(required = false) String search,
      @RequestParam(required = false) String size,
      @RequestParam(required = false) BigDecimal maxPrice,
      @RequestParam(required = false) String sort) {
    return ResponseEntity.ok(products.list(category, subcategory, search, size, maxPrice, sort));
  }

  @GetMapping("/search/suggestions")
  public List<String> suggestions(@RequestParam String search) {
    return new com.outfito.backend.service.ProductSearch(search).suggestions();
  }

  @GetMapping("/{id}")
  public ResponseEntity<ProductResponse> get(@PathVariable String id) {
    return ResponseEntity.ok(products.get(id));
  }
}
