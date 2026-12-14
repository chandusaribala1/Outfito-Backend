package com.outfito.backend.client;

import com.outfito.backend.config.AppProperties;
import com.outfito.backend.entity.PaymentResult;
import java.math.BigDecimal;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
public class PaymentClient {
  private final WebClient webClient;
  private final AppProperties properties;

  public PaymentClient(WebClient paymentWebClient, AppProperties properties) {
    this.webClient = paymentWebClient.mutate().baseUrl(properties.payment().baseUrl()).build();
    this.properties = properties;
  }

  // block() is used once at this boundary so the ordinary MVC service can await the
  // mock charge.
  public PaymentResult charge(String reference, BigDecimal amount) {
    try {
      PaymentReply reply =
          webClient
              .post()
              .uri("/internal/mock-payment/charge")
              .contentType(MediaType.APPLICATION_JSON)
              .bodyValue(new ChargeRequest(reference, amount))
              .retrieve()
              .bodyToMono(PaymentReply.class)
              .block();
      if (reply != null && "SUCCESS".equals(reply.status()))
        return new PaymentResult.Success(reply.transactionId());
      return new PaymentResult.Failure("Payment was declined.");
    } catch (RuntimeException ex) {
      return new PaymentResult.Failure("Payment service is unavailable.");
    }
  }

  public record ChargeRequest(String reference, BigDecimal amount) {}

  public record PaymentReply(String status, String transactionId) {}
}
