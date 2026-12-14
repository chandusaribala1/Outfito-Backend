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

  public AdminOrderController(OrderService orders) {
    this.orders = orders;
  }

  @PutMapping("/{id}/status")
  public ResponseEntity<OrderResponse> update(
      @PathVariable Long id, @Valid @RequestBody OrderStatusRequest request) {
    return ResponseEntity.ok(orders.updateStatus(id, request.status()));
  }
}
