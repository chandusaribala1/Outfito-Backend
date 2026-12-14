package com.outfito.backend.controller;

import com.outfito.backend.dto.*;
import com.outfito.backend.service.AdminService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
  private final AdminService admin;

  public AdminController(AdminService admin) {
    this.admin = admin;
  }

  @GetMapping("/dashboard")
  public AdminStatsResponse dashboard() {
    return admin.dashboard();
  }

  @GetMapping("/reports/daily")
  public DailyReportResponse report(@RequestParam LocalDate date) {
    return admin.report(date);
  }

  @GetMapping("/vendors")
  public List<VendorResponse> vendors() {
    return admin.vendors();
  }

  @GetMapping("/vendors/{id}")
  public VendorResponse vendor(@PathVariable Long id) {
    return admin.vendor(id);
  }

  @PostMapping("/vendors")
  public ResponseEntity<VendorResponse> create(@Valid @RequestBody VendorRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(admin.createVendor(request));
  }

  @PutMapping("/vendors/{id}")
  public VendorResponse update(@PathVariable Long id, @Valid @RequestBody VendorRequest request) {
    return admin.updateVendor(id, request);
  }

  @PatchMapping("/vendors/{id}/status")
  public VendorResponse status(
      @PathVariable Long id, @RequestBody java.util.Map<String, String> request) {
    return admin.updateVendorStatus(id, request.get("status"));
  }

  @DeleteMapping("/vendors/{id}")
  //no response body
  public ResponseEntity<Void> delete(@PathVariable Long id) {
    admin.deleteVendor(id);
    return ResponseEntity.noContent().build();
  }
}
