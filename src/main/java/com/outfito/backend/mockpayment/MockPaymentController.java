package com.outfito.backend.mockpayment;

import com.outfito.backend.client.PaymentClient;
import com.outfito.backend.config.AppProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/mock-payment")
public class MockPaymentController {
  private final AppProperties properties;

  public MockPaymentController(AppProperties properties) {
    this.properties = properties;
  }

  @PostMapping("/charge")
  public ResponseEntity<PaymentClient.PaymentReply> charge(
      @Valid @RequestBody ChargeRequest request) {
    boolean success = request.amount().compareTo(properties.payment().mockMaxAmount()) <= 0;
    return ResponseEntity.ok(
        new PaymentClient.PaymentReply(
            success ? "SUCCESS" : "FAILED", success ? UUID.randomUUID().toString() : null));
  }

  // A real gateway such as Razorpay or Stripe would replace this mock payment endpoint.
  public record ChargeRequest(@NotBlank String reference, @NotNull BigDecimal amount) {}
}
