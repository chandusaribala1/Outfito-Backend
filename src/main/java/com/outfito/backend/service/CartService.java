package com.outfito.backend.service;

import com.outfito.backend.dto.*;
import com.outfito.backend.entity.*;
import com.outfito.backend.exception.BadRequestException;
import com.outfito.backend.exception.ResourceNotFoundException;
import com.outfito.backend.repository.*;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CartService {
  private final CartItemRepository cart;
  private final UserRepository users;
  private final ProductRepository products;

  @Transactional(readOnly = true)
  public List<CartItemResponse> list(String email) {
    return cart.findByUserEmailOrderByIdAsc(email).stream()
      .map(CartItemResponse::from)
      .toList();
  }

  @Transactional
  public CartItemResponse add(String email, AddCartRequest r) {
    if (r.quantity() < 1 || r.quantity() > 10)
      throw new BadRequestException("Quantity must be between 1 and 10.");
    User user = user(email);
    Product product = product(r.productId());
    if (product.getStockQuantity() == 0)
      throw new BadRequestException("This product is out of stock.");
    if (!product.getSizes().contains(r.size()))
      throw new BadRequestException("Choose a valid size for this product.");
    var existing = cart.findByUserEmailAndProductIdAndSize(email, product.getId(), r.size());
    CartItemEntity item = existing.orElseGet(() -> new CartItemEntity(user, product, r.size(), 0));
    if (existing.isPresent()) item.addQuantity(r.quantity());
    else item.setQuantity(r.quantity());
    if (item.getQuantity() > 10)
      throw new BadRequestException("Quantity must be between 1 and 10.");
    if (item.getQuantity() > product.getStockQuantity())
      throw new BadRequestException("Only " + product.getStockQuantity() + " item(s) are available.");
    return CartItemResponse.from(cart.save(item));
  }

  @Transactional
  public CartItemResponse update(String email, Long id, int quantity) {
    if (quantity < 1 || quantity > 10)
      throw new BadRequestException("Quantity must be between 1 and 10.");
    CartItemEntity row = owned(email, id);
    if (quantity > row.getProduct().getStockQuantity())
      throw new BadRequestException("Only " + row.getProduct().getStockQuantity() + " item(s) are available.");
    row.setQuantity(quantity);
    return CartItemResponse.from(row);
  }

  @Transactional
  public void remove(String email, Long id) {
    cart.delete(owned(email, id));
  }

  @Transactional
  public void clear(String email) {
    cart.deleteByUserEmail(email);
  }

  @Transactional(readOnly = true)
  public List<CartItemEntity> entities(String email) {
    return cart.findByUserEmailOrderByIdAsc(email);
  }

  private CartItemEntity owned(String email, Long id) {
    return cart.findByIdAndUserEmail(id, email)
        .orElseThrow(() -> new ResourceNotFoundException("Cart item not found."));
  }

  private User user(String email) {
    return users
        .findByEmail(email)
        .orElseThrow(() -> new ResourceNotFoundException("User not found."));
  }

  private Product product(String id) {
    return products
        .findById(id)
        .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
  }
}
