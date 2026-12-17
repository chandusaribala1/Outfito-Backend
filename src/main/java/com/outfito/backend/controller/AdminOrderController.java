package com.outfito.backend.controller;

import com.outfito.backend.dto.*;
import com.outfito.backend.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/orders")
public class AdminOrderController {
  private final OrderService orders;
  private final com.outfito.backend.service.AdminService admin;

  public AdminOrderController(OrderService orders, com.outfito.backend.service.AdminService admin) {
    this.orders = orders;
    this.admin = admin;
  }

  @GetMapping
  public org.springframework.data.domain.Page<OrderResponse> list(
      org.springframework.data.domain.Pageable pageable, @RequestParam(defaultValue = "") String search) {
    return admin.orders(pageable, search);
  }

  @PutMapping("/{id}/status")
  public ResponseEntity<OrderResponse> update(
      @PathVariable Long id, @Valid @RequestBody OrderStatusRequest request) {
    return ResponseEntity.ok(orders.updateStatus(id, request.status()));
  }
}
