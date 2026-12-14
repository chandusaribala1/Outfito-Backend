package com.outfito.backend.client;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import com.outfito.backend.config.AppProperties;
import org.junit.jupiter.api.*;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

class PincodeClientTest {
  private RestTemplate rest;
  private MockRestServiceServer server;
  private PincodeClient client;

  @BeforeEach
  void setUp() {
    rest = new RestTemplateBuilder().build();
    server = MockRestServiceServer.bindTo(rest).build();
    var p =
        new AppProperties(
            new AppProperties.Cors("http://localhost:4200"),
            new AppProperties.Shipping(
                java.math.BigDecimal.valueOf(1999), java.math.BigDecimal.valueOf(99)),
            new AppProperties.Payment(
                "http://localhost:8080", java.math.BigDecimal.valueOf(100000)),
            new AppProperties.Pincode("https://api.postalpincode.in"),
            new AppProperties.Admin("", ""));
    client = new PincodeClient(rest, p);
  }

  @Test
  @DisplayName("lookup_knownPin_returnsPostalAddress")
  void lookup_knownPin_returnsPostalAddress() {
    server
        .expect(requestTo("https://api.postalpincode.in/pincode/110001"))
        .andRespond(
            withSuccess(
"""
[{"Status":"Success","Message":"","PostOffice":[{"District":"New Delhi","State":"Delhi"}]}]
""",
                MediaType.APPLICATION_JSON));
    assertThat(client.lookup("110001"))
        .hasValueSatisfying(
            a -> {
              assertThat(a.city()).isEqualTo("New Delhi");
              assertThat(a.state()).isEqualTo("Delhi");
            });
    server.verify();
  }

  @Test
  @DisplayName("lookup_externalError_returnsEmptyOptional")
  void lookup_externalError_returnsEmptyOptional() {
    server
        .expect(requestTo("https://api.postalpincode.in/pincode/000000"))
        .andRespond(withServerError());
    assertThat(client.lookup("000000")).isEmpty();
    server.verify();
  }
}
