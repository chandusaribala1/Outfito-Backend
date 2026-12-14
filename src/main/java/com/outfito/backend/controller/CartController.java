package com.outfito.backend.controller;

import com.outfito.backend.dto.*;
import com.outfito.backend.service.CartService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
public class CartController {
  private final CartService cart;

  public CartController(CartService cart) {
    this.cart = cart;
  }

  @GetMapping
  public ResponseEntity<List<CartItemResponse>> list(Authentication auth) {
    return ResponseEntity.ok(cart.list(auth.getName()));
  }

  @PostMapping
  public ResponseEntity<CartItemResponse> add(
      Authentication auth, @Valid @RequestBody AddCartRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(cart.add(auth.getName(), request));
  }

  @PatchMapping("/{id}")
  public ResponseEntity<CartItemResponse> update(
      Authentication auth, @PathVariable Long id, @Valid @RequestBody QuantityRequest request) {
    return ResponseEntity.ok(cart.update(auth.getName(), id, request.quantity()));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> remove(Authentication auth, @PathVariable Long id) {
    cart.remove(auth.getName(), id);
    return ResponseEntity.noContent().build();
  }

  @DeleteMapping
  public ResponseEntity<Void> clear(Authentication auth) {
    cart.clear(auth.getName());
    return ResponseEntity.noContent().build();
  }
}
