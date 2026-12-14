package com.outfito.backend.controller;

import com.outfito.backend.dto.ProductResponse;
import com.outfito.backend.service.ProductService;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/products")
public class ProductController {
  private final ProductService products;

  public ProductController(ProductService products) {
    this.products = products;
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

  @GetMapping("/{id}")
  public ResponseEntity<ProductResponse> get(@PathVariable String id) {
    return ResponseEntity.ok(products.get(id));
  }
}
