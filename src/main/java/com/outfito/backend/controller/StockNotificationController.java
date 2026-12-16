package com.outfito.backend.controller;

import com.outfito.backend.dto.StockNotificationResponse;
import com.outfito.backend.service.StockNotificationService;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/stock-notifications")
public class StockNotificationController {
  private final StockNotificationService notifications;
  public StockNotificationController(StockNotificationService notifications) { this.notifications = notifications; }

  @GetMapping
  public List<StockNotificationResponse> unread(Authentication auth) { return notifications.unread(auth.getName()); }

  @PatchMapping("/{id}/read")
  public void read(Authentication auth, @PathVariable Long id) { notifications.markRead(auth.getName(), id); }
}
