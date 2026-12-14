package com.outfito.backend.client;

import static org.assertj.core.api.Assertions.*;

import com.outfito.backend.config.AppProperties;
import com.outfito.backend.entity.PaymentResult;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

class PaymentClientTest {
  private AppProperties properties() {
    return new AppProperties(
        new AppProperties.Cors("http://localhost:4200"),
        new AppProperties.Shipping(BigDecimal.valueOf(1999), BigDecimal.valueOf(99)),
        new AppProperties.Payment("http://localhost:8080", BigDecimal.valueOf(100000)),
        new AppProperties.Pincode("https://api.postalpincode.in"),
        new AppProperties.Admin("", ""));
  }

  private PaymentClient client(String body) {
    WebClient web =
        WebClient.builder()
            .exchangeFunction(
                request ->
                    Mono.just(
                        org.springframework.web.reactive.function.client.ClientResponse.create(
                                HttpStatus.OK)
                            .header("Content-Type", "application/json")
                            .body(body)
                            .build()))
            .build();
    return new PaymentClient(web, properties());
  }

  @Test
  @DisplayName("charge_successResponse_returnsSuccess")
  void charge_successResponse_returnsSuccess() {
    assertThat(
            client(
                    """
                    {"status":"SUCCESS","transactionId":"txn-1"}
                    """)
                .charge("order-1", BigDecimal.TEN))
        .isEqualTo(new PaymentResult.Success("txn-1"));
  }

  @Test
  @DisplayName("charge_failedResponse_returnsFailure")
  void charge_failedResponse_returnsFailure() {
    assertThat(
            client(
                    """
                    {"status":"FAILED","transactionId":null}
                    """)
                .charge("order-1", BigDecimal.TEN))
        .isInstanceOf(PaymentResult.Failure.class);
  }

  @Test
  @DisplayName("charge_connectionError_returnsFailure")
  void charge_connectionError_returnsFailure() {
    WebClient web =
        WebClient.builder()
            .exchangeFunction(
                request -> Mono.error(new IllegalStateException("connection refused")))
            .build();
    assertThat(new PaymentClient(web, properties()).charge("order-1", BigDecimal.TEN))
        .isInstanceOf(PaymentResult.Failure.class);
  }
}
