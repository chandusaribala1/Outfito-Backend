package com.outfito.backend.controller;

import com.outfito.backend.client.PincodeClient;
import com.outfito.backend.dto.PincodeResponse;
import com.outfito.backend.exception.ResourceNotFoundException;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@RequestMapping("/api/pincode")
public class PincodeController {
  private final PincodeClient client;

  public PincodeController(PincodeClient client) {
    this.client = client;
  }

  @GetMapping("/{pin}")
  public ResponseEntity<PincodeResponse> lookup(
      @PathVariable @Pattern(regexp = "^\\d{6}$", message = "Postal code must contain 6 digits.")
          String pin) {
    return ResponseEntity.ok(
        client
            .lookup(pin)
            .orElseThrow(
                () -> new ResourceNotFoundException("We could not find that postal code.")));
  }
}
