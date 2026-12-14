package com.outfito.backend.controller;

import com.outfito.backend.dto.ProductResponse;
import com.outfito.backend.service.WishlistService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/wishlist")
public class WishlistController {
  private final WishlistService wishlist;

  public WishlistController(WishlistService wishlist) {
    this.wishlist = wishlist;
  }

  @GetMapping
  public ResponseEntity<List<ProductResponse>> list(Authentication auth) {
    return ResponseEntity.ok(wishlist.list(auth.getName()));
  }

  @PostMapping("/{productId}")
  public ResponseEntity<ProductResponse> add(Authentication auth, @PathVariable String productId) {
    return ResponseEntity.ok(wishlist.add(auth.getName(), productId));
  }

  @DeleteMapping("/{productId}")
  public ResponseEntity<Void> remove(Authentication auth, @PathVariable String productId) {
    wishlist.remove(auth.getName(), productId);
    return ResponseEntity.noContent().build();
  }
}
