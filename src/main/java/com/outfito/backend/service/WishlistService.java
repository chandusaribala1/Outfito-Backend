package com.outfito.backend.service;

import com.outfito.backend.dto.ProductResponse;
import com.outfito.backend.entity.WishlistItem;
import com.outfito.backend.exception.ResourceNotFoundException;
import com.outfito.backend.repository.*;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WishlistService {
  private final WishlistRepository wishlist;
  private final ProductRepository products;
  private final UserRepository users;

  @Transactional(readOnly = true)
  public List<ProductResponse> list(String email) {
    return wishlist.findByUserEmailOrderByIdAsc(email).stream()
        .map(row -> ProductResponse.from(row.getProduct()))
        .toList();
  }

  @Transactional
  public ProductResponse add(String email, String productId) {
    var product =
        products
            .findById(productId)
            .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
    if (wishlist.findByUserEmailAndProductId(email, productId).isEmpty()) {
      var user =
          users
              .findByEmail(email)
              .orElseThrow(() -> new ResourceNotFoundException("User not found."));
      wishlist.save(new WishlistItem(user, product));
    }
    return ProductResponse.from(product);
  }

  @Transactional
  public void remove(String email, String productId) {
    wishlist.deleteByUserEmailAndProductId(email, productId);
  }
}
