package com.outfito.backend.controller;

import com.outfito.backend.dto.*;
import com.outfito.backend.service.VendorService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/vendor")
public class VendorController {
  private final VendorService vendors;

  public VendorController(VendorService vendors) {
    this.vendors = vendors;
  }

  @GetMapping("/status")
  public UserResponse status(Authentication auth) {
    return vendors.status(auth.getName());
  }

  @GetMapping("/dashboard")
  public VendorDashboardResponse dashboard(Authentication auth) {
    return vendors.dashboard(auth.getName());
  }

  @GetMapping("/reports/daily")
  public VendorReportResponse report(Authentication auth, @RequestParam LocalDate date) {
    return vendors.report(auth.getName(), date);
  }

  @GetMapping("/products")
  public List<VendorProductResponse> products(
      Authentication auth, @RequestParam(defaultValue = "") String search,
      @RequestParam(defaultValue = "") String category) {
    return vendors.products(auth.getName(), search, category);
  }

  @PostMapping(value = "/products", consumes = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<VendorProductResponse> createProduct(
      Authentication auth, @Valid @RequestBody VendorProductRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(vendors.createProduct(auth.getName(), request));
  }

  @PostMapping(value = "/products", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<VendorProductResponse> createProductWithImage(
      Authentication auth,
      @Valid @RequestPart("product") VendorProductRequest request,
      @RequestPart("image") MultipartFile image) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(vendors.createProduct(auth.getName(), request, image));
  }

  @PutMapping(value = "/products/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
  public VendorProductResponse updateProduct(
      Authentication auth,
      @PathVariable String id,
      @Valid @RequestBody VendorProductRequest request) {
    return vendors.updateProduct(auth.getName(), id, request);
  }

  @PutMapping(value = "/products/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public VendorProductResponse updateProductWithImage(
      Authentication auth,
      @PathVariable String id,
      @Valid @RequestPart("product") VendorProductRequest request,
      @RequestPart(value = "image", required = false) MultipartFile image) {
    return vendors.updateProduct(auth.getName(), id, request, image);
  }

  @DeleteMapping("/products/{id}")
  public ResponseEntity<Void> deleteProduct(Authentication auth, @PathVariable String id) {
    vendors.deleteProduct(auth.getName(), id);
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/orders")
  public org.springframework.data.domain.Page<VendorOrderResponse> orders(
      Authentication auth, @RequestParam(defaultValue = "") String search, org.springframework.data.domain.Pageable pageable) {
    return vendors.orders(auth.getName(), pageable, search);
  }

  @PatchMapping("/orders/{orderId}/items/{itemId}/tracking")
  public VendorOrderResponse tracking(
      Authentication auth,
      @PathVariable Long orderId,
      @PathVariable Long itemId,
      @Valid @RequestBody TrackingStatusRequest request) {
    return vendors.updateTracking(auth.getName(), orderId, itemId, request.status());
  }

  @PatchMapping("/orders/{orderId}/items/{itemId}/delivery-date")
  public VendorOrderResponse deliveryDate(Authentication auth, @PathVariable Long orderId,
      @PathVariable Long itemId, @Valid @RequestBody ExpectedDeliveryRequest request) {
    return vendors.updateExpectedDelivery(auth.getName(), orderId, itemId, request.date());
  }
}
