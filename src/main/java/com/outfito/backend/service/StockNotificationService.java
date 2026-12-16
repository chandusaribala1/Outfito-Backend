package com.outfito.backend.service;

import com.outfito.backend.dto.StockNotificationResponse;
import com.outfito.backend.entity.Product;
import com.outfito.backend.entity.StockNotification;
import com.outfito.backend.exception.BadRequestException;
import com.outfito.backend.exception.ResourceNotFoundException;
import com.outfito.backend.repository.ProductRepository;
import com.outfito.backend.repository.StockNotificationRepository;
import com.outfito.backend.repository.UserRepository;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class StockNotificationService {
  private final StockNotificationRepository notifications;
  private final ProductRepository products;
  private final UserRepository users;

  @Transactional
  public String subscribe(String email, String productId) {
    var product = products.findByIdForUpdate(productId)
        .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
    if (product.getStockQuantity() > 0) throw new BadRequestException("This product is already available.");
    var user = users.findByEmail(email)
        .orElseThrow(() -> new ResourceNotFoundException("User not found."));
    var existing = notifications.findByUserEmailAndProduct_Id(email, productId);
    if (existing.isPresent()) {
      if (existing.get().getNotifiedAt() != null) existing.get().reset();
      else return "You are already subscribed for this product.";
    } else notifications.save(new StockNotification(user, product));
    return "We’ll notify you when this product is back in stock.";
  }

  @Transactional(readOnly = true)
  public List<StockNotificationResponse> unread(String email) {
    return notifications.findByUserEmailAndNotifiedAtIsNotNullAndReadAtIsNullOrderByNotifiedAtDesc(email)
        .stream().map(StockNotificationResponse::from).toList();
  }

  @Transactional
  public void markRead(String email, Long id) {
    var item = notifications.findByIdAndUserEmail(id, email)
        .orElseThrow(() -> new ResourceNotFoundException("Stock notification not found."));
    item.markRead(Instant.now());
  }

  @Transactional
  public void publishIfAvailable(Product product) {
    if (product.getStockQuantity() < 1) return;
    Instant now = Instant.now();
    notifications.findByProduct_IdAndNotifiedAtIsNull(product.getId())
        .forEach(item -> item.publish(now));
  }
}
