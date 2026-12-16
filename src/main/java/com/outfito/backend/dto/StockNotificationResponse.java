package com.outfito.backend.dto;

import com.outfito.backend.entity.StockNotification;
import java.time.Instant;

public record StockNotificationResponse(Long id, String productId, String productName, Instant notifiedAt) {
  public static StockNotificationResponse from(StockNotification item) {
    return new StockNotificationResponse(item.getId(), item.getProduct().getId(),
        item.getProduct().getName(), item.getNotifiedAt());
  }
}
