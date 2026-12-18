package com.outfito.backend.controller;

import com.outfito.backend.service.AnalyticsService;
import com.outfito.backend.service.AnalyticsService.Summary;
import java.time.LocalDate;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AnalyticsController {
  private final AnalyticsService analytics;

  public AnalyticsController(AnalyticsService analytics) {
    this.analytics = analytics;
  }

  @GetMapping("/api/admin/analytics")
  public Summary admin(@RequestParam LocalDate from, @RequestParam LocalDate to) {
    return analytics.admin(from, to);
  }

  @GetMapping("/api/vendor/analytics")
  public Summary vendor(Authentication auth, @RequestParam LocalDate from, @RequestParam LocalDate to) {
    return analytics.vendor(auth.getName(), from, to);
  }
}
