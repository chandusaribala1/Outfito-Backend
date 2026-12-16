package com.outfito.backend.controller;

import com.outfito.backend.dto.*;
import com.outfito.backend.service.OrderService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
  private final OrderService orders;

  public OrderController(OrderService orders) {
    this.orders = orders;
  }

  @PostMapping
  public ResponseEntity<OrderResponse> place(
      Authentication auth, @Valid @RequestBody PlaceOrderRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(orders.placeOrder(auth.getName(), request));
  }

  @GetMapping
  public ResponseEntity<List<OrderResponse>> list(Authentication auth) {
    return ResponseEntity.ok(orders.list(auth.getName()));
  }

  @GetMapping("/{id}")
  public ResponseEntity<OrderResponse> get(Authentication auth, @PathVariable Long id) {
    return ResponseEntity.ok(orders.get(auth.getName(), id));
  }

  @PutMapping("/{id}/cancel")
  public ResponseEntity<OrderResponse> cancel(Authentication auth, @PathVariable Long id) {
    return ResponseEntity.ok(orders.cancelOrder(auth.getName(), id));
  }

  @PostMapping("/{orderId}/items/{itemId}/return")
  public ResponseEntity<ItemServiceRequestResponse> requestReturn(Authentication auth,
      @PathVariable Long orderId, @PathVariable Long itemId) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(orders.requestReturn(auth.getName(), orderId, itemId));
  }

  @PostMapping("/{orderId}/items/{itemId}/replacement")
  public ResponseEntity<ItemServiceRequestResponse> requestReplacement(Authentication auth,
      @PathVariable Long orderId, @PathVariable Long itemId) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(orders.requestReplacement(auth.getName(), orderId, itemId));
  }
}
