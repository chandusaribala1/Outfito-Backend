package com.outfito.backend.controller;

import com.outfito.backend.dto.*;
import com.outfito.backend.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;

@RestController
@RequestMapping("/api/admin/products")
public class AdminProductController {
  private final ProductService products;

  public AdminProductController(ProductService products) {
    this.products = products;
  }

  @GetMapping(params = "page")
  public Page<ProductResponse> inventory(
      @RequestParam(defaultValue = "") String search,
      @RequestParam(defaultValue = "") String category, Pageable pageable) {
    return products.inventory(search, category, pageable);
  }

  @GetMapping(params = "!page")
  public List<ProductResponse> list() {
    return products.list(null, null, null, null, null, null);
  }

  @PostMapping
  public ResponseEntity<ProductResponse> create(@Valid @RequestBody AdminProductRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(products.create(request));
  }

  @PutMapping("/{id}")
  public ResponseEntity<ProductResponse> update(
      @PathVariable String id, @Valid @RequestBody AdminProductRequest request) {
    //200 successful req
    return ResponseEntity.ok(products.update(id, request));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(@PathVariable String id) {
    products.delete(id);
    //204
    return ResponseEntity.noContent().build();
  }
}
